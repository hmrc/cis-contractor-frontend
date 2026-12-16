/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package controllers.verify

import config.FrontendAppConfig
import controllers.actions.*
import models.verify.SubmissionStatus
import models.verify.SubmissionStatus.*
import models.response.{ChrisPollResponse, ChrisSubmissionResponse}
import models.verify.GovTalkErrorStatus.{DepartmentalError, FatalError}
import pages.verify.VerificationSubmissionDetailsPage
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, Call, MessagesControllerComponents, Request, Result}
import queries.VerifyCisIdQuery
import services.{MissingOpenVerificationBatchException, VerificationService}
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import views.html.verify.SubmissionSendingView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class SubmissionSendingController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  multiTabAction: MultiTabAction,
  reconcileFormpRds: FormpRdsReconcileAction,
  val controllerComponents: MessagesControllerComponents,
  appConfig: FrontendAppConfig,
  view: SubmissionSendingView,
  verificationService: VerificationService
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  private val SubmitAgainErrorCodes = Set("3000", "1000", "2005")

  private def recovery: Result =
    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())

  def onPageLoad: Action[AnyContent] =
    (identify andThen getData andThen requireData andThen reconcileFormpRds).async { implicit request =>
      startSubmission(None)
    }

  def onPageLoadWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(
      flowId
    ) andThen reconcileFormpRds.forVerifyJourney(flowId)).async { implicit request =>
      startSubmission(Some(flowId))
    }

  private def startSubmission(flowId: Option[UUID])(implicit request: models.requests.DataRequest[AnyContent]) = {
    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)
    val id                         = flowId.map(_.toString)
    val detailsPage                =
      id.map(VerificationSubmissionDetailsPage.apply).getOrElse(VerificationSubmissionDetailsPage)

    if (request.userAnswers.get(detailsPage).isDefined) {
      logger.warn(
        "[SubmissionSendingController.onPageLoad] Submission already sent for this journey; redirecting to poll"
      )
      Future.successful(redirectToPoll(flowId))
    } else {
      id
        .fold(verificationService.createSubmitAndPersistVerificationSubmission)(nestedId =>
          verificationService.createSubmitAndPersistVerificationSubmission(Some(nestedId))
        )
        .flatMap(redirectForInitialSubmissionResponse(_, flowId))
        .recover {
          case _: MissingOpenVerificationBatchException =>
            redirectWhenVerificationBatchMissing(request.userAnswers, flowId)
          case ex                                       =>
            logger.error(
              "[SubmissionSendingController.onPageLoad] Failed to create submission",
              ex
            )
            recovery
        }
    }
  }

  def onPollAndRedirect: Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>
      pollAndRedirect(None)
    }

  def onPollAndRedirectWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)).async {
      implicit request =>
        pollAndRedirect(Some(flowId))
    }

  private def pollAndRedirect(flowId: Option[UUID])(implicit request: models.requests.DataRequest[AnyContent]) = {
    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)
    val id                         = flowId.map(_.toString)
    val detailsPage                =
      id.map(VerificationSubmissionDetailsPage.apply).getOrElse(VerificationSubmissionDetailsPage)

    request.userAnswers.get(detailsPage) match {
      case None =>
        logger.error(
          "[SubmissionSendingController][onPollAndRedirect] - VerificationSubmissionDetailsPage missing from userAnswers"
        )
        Future.successful(recovery)

      case Some(submissionDetails) =>
        val gatePollInterval =
          submissionDetails.pollIntervalSeconds
            .getOrElse(appConfig.submissionPollDefaultIntervalSeconds)
        // Fixed page-refresh cadence, independent of the ChRIS poll interval used for the gate.
        val refreshInterval  = appConfig.submissionPollDefaultIntervalSeconds

        if (!verificationService.isPollDue(submissionDetails, gatePollInterval)) {
          Future.successful(
            Ok(view())
              .withHeaders("Refresh" -> refreshInterval.toString)
          )
        } else {
          id
            .fold(verificationService.pollStatusAndPersist(request.userAnswers, submissionDetails))(nestedId =>
              verificationService.pollStatusAndPersist(request.userAnswers, submissionDetails, Some(nestedId))
            )
            .flatMap { response =>
              redirectForPollSubmissionResponse(response, refreshInterval, flowId)
            }
            .recover { case ex =>
              logger.error(
                "[SubmissionSendingController.onPollAndRedirect] Verification poll failed",
                ex
              )
              recovery
            }
        }
    }
  }

  private def redirectForErrorStatus(
    status: SubmissionStatus,
    govTalkErrorStatus: Option[models.verify.GovTalkErrorStatus],
    flowId: Option[UUID]
  ): Result =
    status match {

      case DEPARTMENTAL_ERROR if isSubmitAgainError(govTalkErrorStatus) =>
        Redirect(departmentalSubmitAgain(flowId))

      case DEPARTMENTAL_ERROR =>
        Redirect(departmentalError(flowId))

      case FATAL_ERROR if isSubmitAgainError(govTalkErrorStatus) =>
        Redirect(departmentalSubmitAgain(flowId))

      case FATAL_ERROR =>
        Redirect(notSubmitted(flowId))

      case unexpectedStatus =>
        logger.error(
          "[SubmissionSendingController][redirectForErrorStatus] - " +
            s"unexpected submission status=${unexpectedStatus.value}"
        )
        recovery
    }

  private def departmentalSubmitAgain(flowId: Option[UUID]): Call =
    flowId
      .map(id => controllers.verify.routes.VerifyDepartmentalErrorSubmitAgainController.onPageLoadWithId(id))
      .getOrElse(controllers.verify.routes.VerifyDepartmentalErrorSubmitAgainController.onPageLoad())

  private def departmentalError(flowId: Option[UUID]): Call =
    flowId
      .map(id => controllers.verify.routes.VerifyDepartmentalErrorController.onPageLoadWithId(id))
      .getOrElse(controllers.verify.routes.VerifyDepartmentalErrorController.onPageLoad())

  private def notSubmitted(flowId: Option[UUID]): Call =
    flowId
      .map(id => controllers.verify.routes.VerificationNotSubmittedWarningController.onPageLoadWithId(id))
      .getOrElse(controllers.verify.routes.VerificationNotSubmittedWarningController.onPageLoad())

  private def sendError(flowId: Option[UUID]): Call =
    flowId
      .map(id => controllers.verify.routes.VerifySendErrorController.onPageLoadWithId(id))
      .getOrElse(controllers.verify.routes.VerifySendErrorController.onPageLoad())

  // The open batch is gone (e.g. another tab already submitted). This tab's saved copy of the newest batch is
  // stale, so restart from the newest-batch lookup, which refetches it and shows "Verification in progress"
  // when a request is pending, rather than letting the user pick subcontractors and create another batch.
  private def redirectWhenVerificationBatchMissing(
    userAnswers: models.UserAnswers,
    flowId: Option[UUID]
  ): Result =
    flowId match {
      case None     =>
        logger.warn(
          "[SubmissionSendingController.onPageLoad] Verification batch not found; restarting from newest verification batch"
        )
        Redirect(controllers.verify.routes.NewestVerificationBatchController.onPageLoad())
      case Some(id) =>
        userAnswers.get(VerifyCisIdQuery(id.toString)) match {
          case Some(cisId) =>
            logger.warn(
              "[SubmissionSendingController.onPageLoad] Verification batch not found; restarting from newest verification batch"
            )
            Redirect(controllers.verify.routes.NewestVerificationBatchController.onPageLoadStart(cisId))
          case None        =>
            logger.error("[SubmissionSendingController.onPageLoad] Verification batch not found and cisId missing")
            recovery
        }
    }

  private def redirectToPoll(flowId: Option[UUID]): Result =
    Redirect(
      flowId
        .map(fid => controllers.verify.routes.SubmissionSendingController.onPollAndRedirectWithId(fid))
        .getOrElse(controllers.verify.routes.SubmissionSendingController.onPollAndRedirect)
    )

  private def redirectToConfirmation(flowId: Option[UUID]): Result =
    Redirect(
      flowId
        .map(fid => controllers.verify.routes.VerificationRequestSubmittedController.onPageLoadWithId(fid))
        .getOrElse(controllers.verify.routes.VerificationRequestSubmittedController.onPageLoad())
    )

  private def redirectForInitialSubmissionResponse(
    response: ChrisSubmissionResponse,
    flowId: Option[UUID]
  ): Future[Result] =
    SubmissionStatus.fromString(response.status) match {

      case SubmissionStatus.PENDING | SubmissionStatus.ACCEPTED =>
        Future.successful(redirectToPoll(flowId))

      case SUBMITTED_NO_RECEIPT =>
        Future.successful(redirectToConfirmation(flowId))

      case status @ (DEPARTMENTAL_ERROR | FATAL_ERROR) =>
        logger.error(
          "[SubmissionSendingController][redirectForInitialSubmissionResponse] - " +
            s"terminal error status=${status.value}, correlationId=${response.correlationId.getOrElse("none")}"
        )
        Future.successful(redirectForErrorStatus(status, response.govTalkErrorStatus, flowId))

      case unexpectedStatus =>
        logger.error(
          "[SubmissionSendingController][redirectForInitialSubmissionResponse] - " +
            s"unexpected submission status=${unexpectedStatus.value}, correlationId=${response.correlationId.getOrElse("none")}"
        )
        Future.successful(recovery)
    }

  private def redirectForPollSubmissionResponse(
    response: ChrisPollResponse,
    refreshInterval: Int,
    flowId: Option[UUID]
  )(implicit request: Request[_]): Future[Result] =
    response.status match {
      case SubmissionStatus.PENDING | SubmissionStatus.ACCEPTED =>
        Future.successful(
          Ok(view())
            .withHeaders("Refresh" -> refreshInterval.toString)
        )

      case SUBMITTED =>
        Future.successful(redirectToConfirmation(flowId))

      case SUBMITTED_NO_RECEIPT =>
        Future.successful(redirectToConfirmation(flowId))

      case status @ (DEPARTMENTAL_ERROR | FATAL_ERROR) =>
        logger.error(
          "[SubmissionSendingController][redirectForPollSubmissionResponse] - " +
            s"terminal error status=${status.value}, correlationId=${response.correlationId}"
        )
        Future.successful(redirectForErrorStatus(status, response.govTalkErrorStatus, flowId))

      case SEND_ERROR =>
        logger.error(
          s"[SubmissionSendingController][redirectForPollSubmissionResponse] - SEND_ERROR, correlationId=${response.correlationId}"
        )
        Future.successful(Redirect(sendError(flowId)))

      case TIMED_OUT =>
        logger.error(
          s"[SubmissionSendingController][redirectForPollSubmissionResponse] - TIMED_OUT, correlationId=${response.correlationId}"
        )
        Future.successful(Redirect(sendError(flowId)))

      case unexpectedStatus =>
        logger.error(
          "[SubmissionSendingController][redirectForPollSubmissionResponse] - " +
            s"unexpected poll status=${unexpectedStatus.value}, correlationId=${response.correlationId}"
        )
        Future.successful(recovery)
    }

  private def isSubmitAgainError(
    govTalkErrorStatus: Option[models.verify.GovTalkErrorStatus]
  ): Boolean =
    govTalkErrorStatus.exists {
      case FatalError(errorCode, _) =>
        SubmitAgainErrorCodes.contains(errorCode)

      case DepartmentalError(Some(errorCode), _) =>
        SubmitAgainErrorCodes.contains(errorCode)

      case _ =>
        false
    }
}
