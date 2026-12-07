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

package controllers.insufficient

import controllers.actions.*
import forms.insufficient.ProceedInsufficientSubcontractorNameYesNoFormProvider
import models.Mode
import models.requests.DataRequest
import navigation.verify.VerifyNavigator
import pages.insufficient.{ProceedInsufficientSubcontractorNameYesNoForFlowPage, ProceedInsufficientSubcontractorNameYesNoPage}
import pages.verify.CurrentVerificationBatchResponsePage
import play.api.Logging
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import services.VerificationService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.insufficient.ProceedInsufficientSubcontractorNameYesNoView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class ProceedInsufficientSubcontractorNameYesNoController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: VerifyNavigator,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  formProvider: ProceedInsufficientSubcontractorNameYesNoFormProvider,
  verificationBatchService: VerificationService,
  multiTabAction: MultiTabAction,
  val controllerComponents: MessagesControllerComponents,
  view: ProceedInsufficientSubcontractorNameYesNoView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  private val form: Form[Boolean] = formProvider()

  private def recoveryRedirect =
    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())

  def onPageLoad(subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData) { implicit request =>
      loadPage(subcontractorId, mode, None)
    }

  def onSubmit(subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>
      submitPage(subcontractorId, mode, None)
    }

  //  DTR-9569: MultiTab
  def onPageLoadWithId(flowId: UUID, subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)) { implicit request =>
      loadPage(subcontractorId, mode, Some(flowId))
    }

  private def loadPage(
    subcontractorId: Long,
    mode: Mode,
    flowId: Option[UUID]
  )(implicit request: DataRequest[?]): play.api.mvc.Result = {

    val id = flowId.map(_.toString)

    val page =
      id.map(ProceedInsufficientSubcontractorNameYesNoForFlowPage(_, subcontractorId.toString))
        .getOrElse(ProceedInsufficientSubcontractorNameYesNoPage(subcontractorId.toString))

    val batchPage =
      id.map(CurrentVerificationBatchResponsePage.apply)
        .getOrElse(CurrentVerificationBatchResponsePage)

    val formAction =
      flowId.map(fid => routes.ProceedInsufficientSubcontractorNameYesNoController.onSubmitWithId(fid, subcontractorId))

    request.userAnswers
      .get(batchPage)
      .flatMap { batch =>
        batch.subcontractors
          .find(_.subcontractorId == subcontractorId)
          .map { subcontractor =>

            val verification =
              batch.verifications.find(
                _.subcontractorId.contains(subcontractorId)
              )

            if (verification.exists(_.proceed.exists(_.trim.equalsIgnoreCase("Y")))) {
              Redirect(
                navigator.nextPage(page, mode, request.userAnswers)
              )
            } else {
              val preparedForm =
                request.userAnswers.get(page).fold(form)(form.fill)

              Ok(
                view(
                  preparedForm,
                  mode,
                  subcontractor.displayName,
                  subcontractorId,
                  formAction
                )
              )
            }
          }
      }
      .getOrElse {
        logger.error(
          s"[ProceedInsufficientSubcontractorNameYesNoController][loadPage] - CurrentVerificationBatchResponsePage missing or subcontractor not in batch, subcontractorId=$subcontractorId"
        )
        recoveryRedirect
      }
  }

  def onSubmitWithId(flowId: UUID, subcontractorId: Long, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)).async {
      implicit request =>
        submitPage(subcontractorId, mode, Some(flowId))
    }

  private def submitPage(
    subcontractorId: Long,
    mode: Mode,
    flowId: Option[UUID]
  )(implicit request: DataRequest[AnyContent]): Future[play.api.mvc.Result] = {

    val id = flowId.map(_.toString)

    val page =
      id.map(ProceedInsufficientSubcontractorNameYesNoForFlowPage(_, subcontractorId.toString))
        .getOrElse(ProceedInsufficientSubcontractorNameYesNoPage(subcontractorId.toString))

    val batchPage =
      id.map(CurrentVerificationBatchResponsePage.apply)
        .getOrElse(CurrentVerificationBatchResponsePage)

    val cisId =
      id match {
        case Some(value) => request.userAnswers.get(VerifyCisIdQuery(value))
        case None        => request.userAnswers.get(CisIdQuery)
      }

    val formAction =
      flowId.map(fid => routes.ProceedInsufficientSubcontractorNameYesNoController.onSubmitWithId(fid, subcontractorId))

    val result =
      (cisId, request.userAnswers.get(batchPage)) match {
        case (Some(cisId), Some(batch)) =>
          batch.subcontractors
            .find(_.subcontractorId == subcontractorId)
            .map { subcontractor =>
              form
                .bindFromRequest()
                .fold(
                  formWithErrors =>
                    Future.successful(
                      BadRequest(
                        view(
                          formWithErrors,
                          mode,
                          subcontractor.displayName,
                          subcontractorId,
                          formAction
                        )
                      )
                    ),
                  value =>
                    if (value) {
                      for {
                        _ <- verificationBatchService.proceedInsufficientVerification(
                               cisId,
                               subcontractorId,
                               batch
                             )

                        updatedAnswers <- Future.fromTry(
                                            request.userAnswers.set(page, value)
                                          )

                        uaWithUpdatedCurrentBatch <-
                          verificationBatchService.getCurrentVerificationBatch(
                            updatedAnswers,
                            id
                          )

                        uaWithNewestBatch <-
                          verificationBatchService.refreshNewestVerificationBatch(
                            uaWithUpdatedCurrentBatch,
                            id
                          )

                        _ <- sessionRepository.set(uaWithNewestBatch)
                      } yield Redirect(
                        navigator.nextPage(page, mode, uaWithNewestBatch)
                      )
                    } else {
                      for {
                        updatedAnswers <- Future.fromTry(
                                            request.userAnswers.set(page, value)
                                          )

                        _ <- sessionRepository.set(updatedAnswers)
                      } yield Redirect(
                        navigator.nextPage(page, mode, updatedAnswers)
                      )
                    }
                )
            }
            .getOrElse {
              logger.error(
                s"[ProceedInsufficientSubcontractorNameYesNoController][submitPage] - subcontractor not in batch, subcontractorId=$subcontractorId"
              )
              Future.successful(recoveryRedirect)
            }

        case _ =>
          logger.error(
            "[ProceedInsufficientSubcontractorNameYesNoController][submitPage] - CIS ID or CurrentVerificationBatchResponsePage missing"
          )
          Future.successful(recoveryRedirect)
      }

    result.recover { case ex =>
      logger.error(
        s"[ProceedInsufficientSubcontractorNameYesNoController][submitPage] Failed for subcontractorId=$subcontractorId",
        ex
      )
      recoveryRedirect
    }
  }

}
