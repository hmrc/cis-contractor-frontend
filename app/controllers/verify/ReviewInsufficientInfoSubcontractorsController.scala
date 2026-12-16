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

import controllers.actions.*
import models.contractordetails.ContractorDetailsValidationTarget
import models.finalvalidation.{FinalValidationContext, VerifyFinalValidationSource}
import pages.finalvalidation.{FinalValidationContextPage, VerifyFinalValidationSourcePage}
import pages.verify.{CurrentVerificationBatchResponsePage, VerificationBatchReadinessPage}
import play.api.Logging
import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.{ContractorDetailsFinalValidationService, ReviewInsufficientInfoService, VerificationService}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.verify.ReviewInsufficientInfoSubcontractorsView

import java.util.UUID
import scala.util.{Failure, Success}
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class ReviewInsufficientInfoSubcontractorsController @Inject() (
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  reviewInsufficientInfoService: ReviewInsufficientInfoService,
  verificationService: VerificationService,
  contractorDetailsFinalValidationService: ContractorDetailsFinalValidationService,
  val controllerComponents: MessagesControllerComponents,
  sessionRepository: SessionRepository,
  view: ReviewInsufficientInfoSubcontractorsView,
  multiTabAction: MultiTabAction
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad: Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>
      contractorDetailsFinalValidationService
        .refreshAndValidate(request.userAnswers, ContractorDetailsValidationTarget.VerifySubcontractors)
        .flatMap { case (staleAnswers, validation) =>
          if (!validation.allComplete) {
            Future.successful(
              Redirect(controllers.finalvalidations.routes.ContractorDetailsFinalValidationController.onPageLoad())
            )
          } else {
            // Refresh from the backend: another tab may have changed the shared batch since this tab last loaded it.
            verificationService.getCurrentVerificationBatch(staleAnswers).flatMap { validatedAnswers =>
              validatedAnswers.get(CurrentVerificationBatchResponsePage) match {

                case Some(batch) =>
                  reviewInsufficientInfoService.buildViewModel(batch) match {

                    case Success(viewModel) =>
                      if (viewModel.hasMissing || viewModel.hasReady) {
                        for {
                          updatedAnswers <-
                            Future.fromTry(
                              validatedAnswers.set(
                                VerificationBatchReadinessPage,
                                viewModel.allReady
                              )
                            )
                          _              <- sessionRepository.set(updatedAnswers)
                        } yield Ok(view(viewModel))
                      } else {
                        logger.error(
                          "[ReviewInsufficientInfoSubcontractorsController][onPageLoad] - no missing or ready subcontractors in view model"
                        )
                        Future.successful(
                          Redirect(
                            controllers.routes.JourneyRecoveryController.onPageLoad()
                          )
                        )
                      }

                    case Failure(error) =>
                      logger.error(
                        "[ReviewInsufficientInfoSubcontractorsController.onPageLoad] Failed to build view model",
                        error
                      )

                      Future.successful(
                        Redirect(
                          controllers.routes.JourneyRecoveryController.onPageLoad()
                        )
                      )
                  }

                case None =>
                  logger.error(
                    "[ReviewInsufficientInfoSubcontractorsController][onPageLoad] - CurrentVerificationBatchResponsePage missing from userAnswers"
                  )
                  Future.successful(
                    Redirect(
                      controllers.routes.JourneyRecoveryController.onPageLoad()
                    )
                  )
              }
            }
          }
        }
        .recover { case t =>
          logger.error(
            "[ReviewInsufficientInfoSubcontractorsController.onPageLoad] Failed final contractor validation",
            t
          )
          Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }
    }

  def onSubmit(): Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>
      for {
        withContext <- Future.fromTry(
                         request.userAnswers.set(
                           FinalValidationContextPage,
                           FinalValidationContext.VerifySubcontractor
                         )
                       )
        withSource  <- Future.fromTry(
                         withContext.set(
                           VerifyFinalValidationSourcePage,
                           VerifyFinalValidationSource.ReviewInsufficientInfoSubcontractors
                         )
                       )
        _           <- sessionRepository.set(withSource)
      } yield Redirect(
        controllers.verify.routes.ContinueVerificationSubmissionController.onSubmit()
      )
    }

  def onPageLoadWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)).async {
      implicit request =>
        val id = flowId.toString
        contractorDetailsFinalValidationService
          .refreshAndValidate(
            request.userAnswers,
            ContractorDetailsValidationTarget.VerifySubcontractors,
            Some(id)
          )
          .flatMap { case (staleAnswers, validation) =>
            if (!validation.allComplete) {
              Future.successful(
                Redirect(
                  controllers.finalvalidations.routes.ContractorDetailsFinalValidationController
                    .onPageLoadWithId(flowId)
                )
              )
            } else {
              // Refresh from the backend: another tab may have changed the shared batch since this tab last loaded it.
              verificationService.getCurrentVerificationBatch(staleAnswers, Some(id)).flatMap { validatedAnswers =>
                validatedAnswers.get(CurrentVerificationBatchResponsePage(id)) match {

                  case Some(batch) =>
                    reviewInsufficientInfoService.buildViewModel(batch, Some(id)) match {

                      case Success(viewModel) =>
                        if (viewModel.hasMissing || viewModel.hasReady) {
                          for {
                            updatedAnswers <-
                              Future.fromTry(
                                validatedAnswers.set(
                                  VerificationBatchReadinessPage(id),
                                  viewModel.allReady
                                )
                              )
                            _              <- sessionRepository.set(updatedAnswers)
                          } yield Ok(
                            view(
                              viewModel,
                              Some(
                                controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
                                  .onSubmitWithId(flowId)
                              )
                            )
                          )
                        } else {
                          logger.error(
                            "[ReviewInsufficientInfoSubcontractorsController][onPageLoadWithId] - no missing or ready subcontractors in view model"
                          )
                          Future.successful(
                            Redirect(
                              controllers.routes.JourneyRecoveryController.onPageLoad()
                            )
                          )
                        }

                      case Failure(error) =>
                        logger.error(
                          "[ReviewInsufficientInfoSubcontractorsController.onPageLoadWithId] Failed to build view model",
                          error
                        )

                        Future.successful(
                          Redirect(
                            controllers.routes.JourneyRecoveryController.onPageLoad()
                          )
                        )
                    }

                  case None =>
                    logger.error(
                      "[ReviewInsufficientInfoSubcontractorsController][onPageLoadWithId] - CurrentVerificationBatchResponsePage missing from userAnswers"
                    )
                    Future.successful(
                      Redirect(
                        controllers.routes.JourneyRecoveryController.onPageLoad()
                      )
                    )
                }
              }
            }
          }
          .recover { case t =>
            logger.error(
              "[ReviewInsufficientInfoSubcontractorsController.onPageLoadWithId] Failed final contractor validation",
              t
            )
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          }
    }

  def onSubmitWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)).async {
      implicit request =>
        val id = flowId.toString
        for {
          withContext <- Future.fromTry(
                           request.userAnswers.set(
                             FinalValidationContextPage(id),
                             FinalValidationContext.VerifySubcontractor
                           )
                         )
          withSource  <- Future.fromTry(
                           withContext.set(
                             VerifyFinalValidationSourcePage(id),
                             VerifyFinalValidationSource.ReviewInsufficientInfoSubcontractors
                           )
                         )
          _           <- sessionRepository.set(withSource)
        } yield Redirect(
          controllers.verify.routes.ContinueVerificationSubmissionController.onSubmitWithId(flowId)
        )
    }

}
