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

package controllers.add

import com.google.inject.Inject
import controllers.actions.{DataRequiredAction, DataRetrievalAction, IdentifierAction, MultiTabAction}
import models.CheckMode
import models.JourneyNamespace.AddSubcontractor
import models.add.ValidatedSubcontractor
import pages.add.{CheckYourAnswersSubmittedPage, SubcontractorsUniqueTaxpayerReferencePage}
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.{AuditService, SubcontractorService}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.add.*
import viewmodels.govuk.summarylist.*
import views.html.add.CheckYourAnswersView

import java.util.UUID
import scala.concurrent.{ExecutionContext, Future}

class CheckYourAnswersController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  multiTabAction: MultiTabAction,
  val controllerComponents: MessagesControllerComponents,
  subcontractorService: SubcontractorService,
  sessionRepository: SessionRepository,
  auditService: AuditService,
  view: CheckYourAnswersView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(): Action[AnyContent] = (identify andThen getData andThen requireData) { implicit request =>
    val ua = request.userAnswers
    ValidatedSubcontractor.build(ua) match {
      case Right(_)    =>
        val list = SummaryListViewModel(
          rows = Seq(
            TypeOfSubcontractorSummary.row(ua),
            IndividualNamesOptionsSummary.row(ua),
            SubcontractorNameSummary.row(ua),
            TradingNameOfSubcontractorSummary.row(ua),
            SubAddressYesNoSummary.row(ua),
            AddressOfSubcontractorSummary.row(ua),
            AddIndividualContactMethodsYesNoSummary.row(ua),
            IndividualContactMethodOptionsSummary.row(ua),
            IndividualEmailAddressSummary.row(ua),
            IndividualPhoneNumberSummary.row(ua),
            IndividualMobileNumberSummary.row(ua),
            UniqueTaxpayerReferenceYesNoSummary.row(ua),
            SubcontractorsUniqueTaxpayerReferenceSummary.row(ua),
            NationalInsuranceNumberYesNoSummary.row(ua),
            SubNationalInsuranceNumberSummary.row(ua),
            WorksReferenceNumberYesNoSummary.row(ua),
            WorksReferenceNumberSummary.row(ua)
          ).flatten
        )

        Ok(view(list))
      case Left(error) =>
        logger.error(s"[CheckYourAnswersController.onPageLoad] Failed to load the page: $error")
        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
    }
  }

  def onSubmit(): Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>
      if (request.userAnswers.get(CheckYourAnswersSubmittedPage).contains(true)) {
        logger.error(
          "[CheckYourAnswersController][onSubmit] - CheckYourAnswersSubmittedPage is true, resubmission blocked"
        )
        Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
      } else {
        ValidatedSubcontractor.build(request.userAnswers) match {

          case Right(_) =>
            subcontractorService
              .createAndUpdateSubcontractor(request.userAnswers)
              .flatMap { _ =>
                auditService.addSubcontractorEvent(request.userAnswers)
                Future
                  .fromTry(request.userAnswers.set(CheckYourAnswersSubmittedPage, true))
                  .flatMap(updated => sessionRepository.set(updated).map(_ => ()))
                  .map(_ =>
                    Redirect(controllers.add.routes.SubcontractorAddedController.individualSubcontractorAdded())
                  )
              }
              .recover { case t =>
                logger.error("[CheckYourAnswersController.onSubmit] Failed to create/update subcontractor", t)
                Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
              }

          case Left(error) =>
            logger.error(s"[CheckYourAnswersController.onSubmit] Validation failed: $error")
            Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
        }
      }
    }

  def onPageLoadWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forJourney(flowId, AddSubcontractor)) {
      implicit request =>
        val namespace = Some(AddSubcontractor)
        val id        = flowId.toString
        val ua        = request.userAnswers
        ValidatedSubcontractor.build(ua, id, AddSubcontractor) match {
          case Right(_)    =>
            val list = SummaryListViewModel(
              rows = Seq(
                TypeOfSubcontractorSummary.row(
                  ua,
                  subJourneyId = Some(id),
                  changeUrl = Some(routes.TypeOfSubcontractorController.onPageLoadWithId(flowId, CheckMode).url)
                ),
                IndividualNamesOptionsSummary.row(
                  ua,
                  changeUrl = Some(routes.IndividualNamesOptionsController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                SubcontractorNameSummary.row(
                  ua,
                  changeUrl = Some(routes.SubcontractorNameController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                TradingNameOfSubcontractorSummary.row(
                  ua,
                  changeUrl = Some(routes.TradingNameOfSubcontractorController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                SubAddressYesNoSummary.row(
                  ua,
                  changeUrl = Some(routes.SubAddressYesNoController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                AddressOfSubcontractorSummary.row(
                  ua,
                  changeUrl = Some(
                    routes.AddressOfSubcontractorController
                      .redirectToAddressLookupWithId(flowId, models.NormalMode, Some("change"))
                  ),
                  subJourneyId = Some(id),
                  namespace
                ),
                AddIndividualContactMethodsYesNoSummary.row(
                  ua,
                  changeUrl =
                    Some(routes.AddIndividualContactMethodsYesNoController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                IndividualContactMethodOptionsSummary.row(
                  ua,
                  changeUrl =
                    Some(routes.IndividualContactMethodOptionsController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                IndividualEmailAddressSummary.row(
                  ua,
                  changeUrl = Some(routes.IndividualEmailAddressController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                IndividualPhoneNumberSummary.row(
                  ua,
                  changeUrl = Some(routes.IndividualPhoneNumberController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                IndividualMobileNumberSummary.row(
                  ua,
                  changeUrl = Some(routes.IndividualMobileNumberController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                UniqueTaxpayerReferenceYesNoSummary.row(
                  ua,
                  changeUrl =
                    Some(routes.UniqueTaxpayerReferenceYesNoController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                SubcontractorsUniqueTaxpayerReferenceSummary.row(
                  ua,
                  changeUrl = Some(
                    routes.SubcontractorsUniqueTaxpayerReferenceController.onPageLoadWithId(flowId, CheckMode).url
                  ),
                  subJourneyId = Some(id),
                  namespace
                ),
                NationalInsuranceNumberYesNoSummary.row(
                  ua,
                  changeUrl =
                    Some(routes.NationalInsuranceNumberYesNoController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                SubNationalInsuranceNumberSummary.row(
                  ua,
                  changeUrl = Some(routes.SubNationalInsuranceNumberController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                WorksReferenceNumberYesNoSummary.row(
                  ua,
                  changeUrl = Some(routes.WorksReferenceNumberYesNoController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                ),
                WorksReferenceNumberSummary.row(
                  ua,
                  changeUrl = Some(routes.WorksReferenceNumberController.onPageLoadWithId(flowId, CheckMode).url),
                  subJourneyId = Some(id),
                  namespace
                )
              ).flatten
            )

            Ok(view(list, routes.CheckYourAnswersController.onSubmitWithId(flowId)))
          case Left(error) =>
            logger.error(s"[CheckYourAnswersController.onPageLoadWithId] Failed to load the page: $error")
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }
    }

  def onSubmitWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forJourney(flowId, AddSubcontractor)).async {
      implicit request =>
        val id = flowId.toString
        if (request.userAnswers.get(CheckYourAnswersSubmittedPage(id)).contains(true)) {
          logger.error(
            "[CheckYourAnswersController][onSubmitWithId] - CheckYourAnswersSubmittedPage already true"
          )
          Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
        } else {
          ValidatedSubcontractor.build(request.userAnswers, id, AddSubcontractor) match {
            case Right(_) =>
              val duplicateUtr =
                request.userAnswers.get(SubcontractorsUniqueTaxpayerReferencePage(id, AddSubcontractor)) match {
                  case Some(utr) =>
                    subcontractorService.isDuplicateUTR(request.userAnswers, utr, id, AddSubcontractor)
                  case None      => Future.successful(false)
                }

              duplicateUtr
                .flatMap {
                  case true  =>
                    logger.error("[CheckYourAnswersController][onSubmitWithId] - duplicate UTR")
                    Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
                  case false =>
                    subcontractorService
                      .createAndUpdateSubcontractor(request.userAnswers, id, AddSubcontractor)
                      .flatMap { _ =>
                        auditService.addSubcontractorEvent(request.userAnswers, id)
                        Future
                          .fromTry(request.userAnswers.set(CheckYourAnswersSubmittedPage(id), true))
                          .flatMap(updated => sessionRepository.set(updated).map(_ => ()))
                          .map { _ =>
                            Redirect(routes.SubcontractorAddedController.individualSubcontractorAddedWithId(flowId))
                          }
                      }
                      .recover { case t =>
                        logger.error(
                          "[CheckYourAnswersController.onSubmitWithId] Failed to create/update subcontractor",
                          t
                        )
                        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
                      }
                }
                .recover { case t =>
                  logger.error("[CheckYourAnswersController.onSubmitWithId] Failed duplicate UTR check", t)
                  Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
                }

            case Left(error) =>
              logger.error(s"[CheckYourAnswersController.onSubmitWithId] Validation failed: $error")
              Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
          }
        }
    }

}
