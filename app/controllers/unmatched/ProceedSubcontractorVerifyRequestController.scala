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

package controllers.unmatched

import controllers.actions.*
import forms.unmatched.ProceedSubcontractorVerifyRequestFormProvider
import models.{Mode, UserAnswers}
import navigation.verify.VerifyNavigator
import pages.unmatched.ProceedSubcontractorVerifyRequestPage
import pages.verify.CurrentVerificationBatchResponsePage
import play.api.Logging
import play.api.i18n.{I18nSupport, Messages, MessagesApi}
import play.api.mvc.{Action, AnyContent, Call, MessagesControllerComponents, Request, Result}
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import services.VerificationService
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.unmatched.ProceedSubcontractorVerifyRequestView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class ProceedSubcontractorVerifyRequestController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: VerifyNavigator,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  multiTabAction: MultiTabAction,
  formProvider: ProceedSubcontractorVerifyRequestFormProvider,
  verificationBatchService: VerificationService,
  val controllerComponents: MessagesControllerComponents,
  view: ProceedSubcontractorVerifyRequestView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  private val form = formProvider()

  private def recoveryRedirect =
    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())

  def onPageLoad(subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData) { implicit request =>
      render(subcontractorId, mode, request.userAnswers, None)
    }

  def onPageLoadWithId(flowId: UUID, subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)) { implicit request =>
      render(subcontractorId, mode, request.userAnswers, Some(flowId))
    }

  def onSubmit(subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>
      submit(subcontractorId, mode, request.userAnswers, None)
    }

  def onSubmitWithId(flowId: UUID, subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)).async {
      implicit request =>
        submit(subcontractorId, mode, request.userAnswers, Some(flowId))
    }

  private def render(subcontractorId: Long, mode: Mode, userAnswers: UserAnswers, flowId: Option[UUID])(implicit
    request: Request[?],
    messages: Messages
  ): Result = {
    val action = if flowId.isDefined then "onPageLoadWithId" else "onPageLoad"
    val page   = ProceedSubcontractorVerifyRequestPage(subcontractorId.toString)

    userAnswers.get(batchPage(flowId)) match {
      case Some(batch) =>
        batch.subcontractors.find(_.subcontractorId == subcontractorId) match {
          case Some(subcontractor) =>
            val verification =
              batch.verifications.find(_.subcontractorId.contains(subcontractorId))

            if (verification.exists(_.proceed.exists(_.trim.equalsIgnoreCase("Y")))) {
              Redirect(nextCall(flowId, page, mode, userAnswers))
            } else {
              val preparedForm =
                userAnswers.get(page).fold(form)(form.fill)

              Ok(view(preparedForm, subcontractor.displayName, subcontractorId, flowId))
            }

          case None =>
            logger.error(
              s"[ProceedSubcontractorVerifyRequestController][$action] - " +
                s"CurrentVerificationBatchResponsePage missing or subcontractor not in batch, subcontractorId=$subcontractorId"
            )
            recoveryRedirect
        }

      case None =>
        logger.error(
          s"[ProceedSubcontractorVerifyRequestController][$action] - " +
            s"CurrentVerificationBatchResponsePage missing or subcontractor not in batch, subcontractorId=$subcontractorId"
        )
        recoveryRedirect
    }
  }

  private def submit(subcontractorId: Long, mode: Mode, userAnswers: UserAnswers, flowId: Option[UUID])(implicit
    request: Request[AnyContent],
    hc: HeaderCarrier
  ): Future[Result] = {
    val action = if flowId.isDefined then "onSubmitWithId" else "onSubmit"
    val page   = ProceedSubcontractorVerifyRequestPage(subcontractorId.toString)
    val result =
      (cisId(userAnswers, flowId), userAnswers.get(batchPage(flowId))) match {
        case (Some(id), Some(batch)) =>
          batch.subcontractors.find(_.subcontractorId == subcontractorId) match {
            case Some(subcontractor) =>
              form
                .bindFromRequest()
                .fold(
                  formWithErrors =>
                    Future.successful(
                      BadRequest(view(formWithErrors, subcontractor.displayName, subcontractorId, flowId))
                    ),
                  value =>
                    if (value) {
                      for {
                        _                         <-
                          verificationBatchService.proceedUnmatchedVerification(id, subcontractorId, batch)
                        updatedAnswers            <-
                          Future.fromTry(userAnswers.set(page, value))
                        uaWithUpdatedCurrentBatch <-
                          refreshCurrentBatch(updatedAnswers, flowId)
                        uaWithNewestBatch         <-
                          refreshNewestBatch(uaWithUpdatedCurrentBatch, flowId)
                        _                         <- sessionRepository.set(uaWithNewestBatch)
                      } yield Redirect(nextCall(flowId, page, mode, uaWithNewestBatch))
                    } else {
                      for {
                        updatedAnswers <- Future.fromTry(userAnswers.set(page, value))
                        _              <- sessionRepository.set(updatedAnswers)
                      } yield Redirect(nextCall(flowId, page, mode, updatedAnswers))
                    }
                )

            case None =>
              logger.error(
                s"[ProceedSubcontractorVerifyRequestController][$action] - " +
                  s"subcontractor not in CurrentVerificationBatchResponsePage, subcontractorId=$subcontractorId"
              )
              Future.successful(recoveryRedirect)
          }

        case _ =>
          logger.error(
            s"[ProceedSubcontractorVerifyRequestController][$action] - " +
              missingSessionMessage(flowId)
          )
          Future.successful(recoveryRedirect)
      }

    result.recover { case ex =>
      logger.error(
        s"[ProceedSubcontractorVerifyRequestController][$action] Failed to submit unmatched verification for subcontractorId=$subcontractorId",
        ex
      )
      recoveryRedirect
    }
  }

  private def refreshCurrentBatch(userAnswers: UserAnswers, flowId: Option[UUID])(implicit hc: HeaderCarrier) =
    flowId match {
      case Some(id) =>
        verificationBatchService.getCurrentVerificationBatch(userAnswers, Some(id.toString))
      case None     =>
        verificationBatchService.getCurrentVerificationBatch(userAnswers)
    }

  private def refreshNewestBatch(userAnswers: UserAnswers, flowId: Option[UUID])(implicit hc: HeaderCarrier) =
    flowId match {
      case Some(id) =>
        verificationBatchService.refreshNewestVerificationBatch(userAnswers, Some(id.toString))
      case None     =>
        verificationBatchService.refreshNewestVerificationBatch(userAnswers)
    }

  private def cisId(userAnswers: UserAnswers, flowId: Option[UUID]): Option[String] =
    flowId match {
      case Some(id) => userAnswers.get(VerifyCisIdQuery(id.toString))
      case None     => userAnswers.get(CisIdQuery)
    }

  private def batchPage(flowId: Option[UUID]) =
    flowId
      .map(id => CurrentVerificationBatchResponsePage(id.toString))
      .getOrElse(CurrentVerificationBatchResponsePage)

  private def nextCall(
    flowId: Option[UUID],
    page: ProceedSubcontractorVerifyRequestPage,
    mode: Mode,
    userAnswers: UserAnswers
  ): Call =
    flowId.fold(
      navigator.nextPage(page, mode, userAnswers)
    )(id => controllers.verify.routes.ReviewUnmatchedSubcontractorsController.onPageLoadWithId(id))

  private def missingSessionMessage(flowId: Option[UUID]): String =
    if flowId.isDefined then "VerifyCisIdQuery or CurrentVerificationBatchResponsePage missing from userAnswers"
    else "CisIdQuery or CurrentVerificationBatchResponsePage missing from userAnswers"
}
