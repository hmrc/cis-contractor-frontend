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

import config.FrontendAppConfig
import controllers.actions.*
import forms.unmatched.RemoveSubcontractorVerifyRequestFormProvider
import models.{Mode, UserAnswers}
import pages.unmatched.RemoveSubcontractorVerifyRequestPage
import pages.verify.CurrentVerificationBatchResponsePage
import play.api.Logging
import play.api.i18n.{I18nSupport, Messages, MessagesApi}
import play.api.mvc.{Action, AnyContent, Call, MessagesControllerComponents, Request, Result}
import queries.VerifyCisIdQuery
import repositories.SessionRepository
import services.{CheckUnmatchedSubcontractorsService, VerificationService}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.unmatched.RemoveSubcontractorVerifyRequestView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class RemoveSubcontractorVerifyRequestController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  requireCisId: CisIdRequiredAction,
  multiTabAction: MultiTabAction,
  formProvider: RemoveSubcontractorVerifyRequestFormProvider,
  verificationService: VerificationService,
  val controllerComponents: MessagesControllerComponents,
  view: RemoveSubcontractorVerifyRequestView
)(implicit ec: ExecutionContext, appConfig: FrontendAppConfig)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  private val form = formProvider()

  private def recoveryRedirect =
    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())

  def onPageLoad(subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData) { implicit request =>
      render(subcontractorId, request.userAnswers, None)
    }

  def onPageLoadWithId(flowId: UUID, subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)) { implicit request =>
      render(subcontractorId, request.userAnswers, Some(flowId))
    }

  def onSubmit(subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen requireCisId).async { implicit request =>
      submit(subcontractorId, request.userAnswers, None)
    }

  def onSubmitWithId(flowId: UUID, subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)).async {
      implicit request =>
        submit(subcontractorId, request.userAnswers, Some(flowId))
    }

  private def render(subcontractorId: Long, userAnswers: UserAnswers, flowId: Option[UUID])(implicit
    request: Request[?],
    messages: Messages
  ): Result = {
    val action = if flowId.isDefined then "onPageLoadWithId" else "onPageLoad"
    userAnswers.get(batchPage(flowId)) match {
      case Some(batch) =>
        batch.verifications.find(_.subcontractorId.contains(subcontractorId)) match {

          case Some(verification) if !CheckUnmatchedSubcontractorsService.isUnmatched(verification) =>
            Redirect(reviewCall(flowId))

          case Some(_) =>
            batch.subcontractors
              .find(_.subcontractorId == subcontractorId)
              .map { subcontractor =>
                val preparedForm =
                  userAnswers
                    .get(RemoveSubcontractorVerifyRequestPage(subcontractorId))
                    .fold(form)(form.fill)

                Ok(view(preparedForm, subcontractor.displayName, subcontractorId, flowId))
              }
              .getOrElse {
                logger.error(
                  s"[RemoveSubcontractorVerifyRequestController][$action] - " +
                    s"subcontractor not found in CurrentVerificationBatchResponsePage, subcontractorId=$subcontractorId"
                )
                recoveryRedirect
              }

          case None =>
            logger.error(
              s"[RemoveSubcontractorVerifyRequestController][$action] - " +
                s"verification not found in CurrentVerificationBatchResponsePage, subcontractorId=$subcontractorId"
            )
            recoveryRedirect
        }

      case None =>
        logger.error(
          s"[RemoveSubcontractorVerifyRequestController][$action] - CurrentVerificationBatchResponsePage missing from userAnswers"
        )
        recoveryRedirect
    }
  }

  private def submit(subcontractorId: Long, userAnswers: UserAnswers, flowId: Option[UUID])(implicit
    request: Request[AnyContent]
  ): Future[Result] = {
    val action = if flowId.isDefined then "onSubmitWithId" else "onSubmit"
    val result =
      userAnswers.get(batchPage(flowId)) match {
        case Some(batch) =>
          batch.subcontractors
            .find(_.subcontractorId == subcontractorId)
            .map { subcontractor =>
              form
                .bindFromRequest()
                .fold(
                  formWithErrors =>
                    Future.successful(
                      BadRequest(view(formWithErrors, subcontractor.displayName, subcontractorId, flowId))
                    ),
                  value =>
                    if (value) {
                      batch.verifications
                        .find(_.subcontractorId.contains(subcontractorId))
                        .flatMap(_.verificationResourceRef) match {
                        case Some(verificationResourceRef) =>
                          for {
                            updatedAnswers <-
                              Future.fromTry(
                                userAnswers.set(RemoveSubcontractorVerifyRequestPage(subcontractorId), value)
                              )
                            deleteResponse <-
                              flowId match {
                                case Some(id) =>
                                  verificationService.deleteVerification(
                                    updatedAnswers,
                                    verificationResourceRef,
                                    Some(id.toString)
                                  )
                                case None     =>
                                  verificationService.deleteVerification(updatedAnswers, verificationResourceRef)
                              }
                          } yield
                            if (deleteResponse.verificationsCounter.exists(_ > 0)) {
                              Redirect(reviewCall(flowId))
                            } else if (deleteResponse.verificationsCounter.contains(0L)) {
                              finishedBatchRedirect(userAnswers, flowId)
                            } else {
                              logger.error(
                                s"[RemoveSubcontractorVerifyRequestController][$action] - " +
                                  s"unexpected verificationsCounter after delete, subcontractorId=$subcontractorId"
                              )
                              recoveryRedirect
                            }

                        case None =>
                          logger.error(
                            s"[RemoveSubcontractorVerifyRequestController][$action] - " +
                              s"verificationResourceRef missing for subcontractorId=$subcontractorId"
                          )
                          Future.successful(recoveryRedirect)
                      }
                    } else {
                      for {
                        updatedAnswers <-
                          Future.fromTry(
                            userAnswers.set(RemoveSubcontractorVerifyRequestPage(subcontractorId), value)
                          )

                        _ <- sessionRepository.set(updatedAnswers)
                      } yield Redirect(reviewCall(flowId))
                    }
                )
            }
            .getOrElse {
              logger.error(
                s"[RemoveSubcontractorVerifyRequestController][$action] - " +
                  s"subcontractor not found in CurrentVerificationBatchResponsePage, subcontractorId=$subcontractorId"
              )
              Future.successful(recoveryRedirect)
            }

        case None =>
          logger.error(
            s"[RemoveSubcontractorVerifyRequestController][$action] - CurrentVerificationBatchResponsePage missing from userAnswers"
          )
          Future.successful(recoveryRedirect)
      }

    result.recover { case ex =>
      logger.error(
        s"[RemoveSubcontractorVerifyRequestController][$action] " +
          s"Failed to remove verification for subcontractorId=$subcontractorId",
        ex
      )

      recoveryRedirect
    }
  }

  private def finishedBatchRedirect(userAnswers: UserAnswers, flowId: Option[UUID]): Result =
    flowId match {
      case None     =>
        Redirect(appConfig.retrieveSubcontractorListUrl)
      case Some(id) =>
        userAnswers.get(VerifyCisIdQuery(id.toString)) match {
          case Some(cisId) =>
            Redirect(appConfig.manageYourSubcontractorsUrl(cisId))
          case None        =>
            logger.error(
              "[RemoveSubcontractorVerifyRequestController][onSubmitWithId] - " +
                "VerifyCisIdQuery missing after removing the last subcontractor"
            )
            recoveryRedirect
        }
    }

  private def batchPage(flowId: Option[UUID]) =
    flowId
      .map(id => CurrentVerificationBatchResponsePage(id.toString))
      .getOrElse(CurrentVerificationBatchResponsePage)

  private def reviewCall(flowId: Option[UUID]): Call =
    flowId.fold(
      controllers.verify.routes.ReviewUnmatchedSubcontractorsController.onPageLoad()
    )(id => controllers.verify.routes.ReviewUnmatchedSubcontractorsController.onPageLoadWithId(id))
}
