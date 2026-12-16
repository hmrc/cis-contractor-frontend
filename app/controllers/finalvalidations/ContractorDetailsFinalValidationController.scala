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

package controllers.finalvalidations

import config.FrontendAppConfig
import controllers.AgentClientChecks
import controllers.actions.*
import models.NormalMode
import models.UserAnswers
import models.requests.DataRequest
import models.contractordetails.ContractorDetailsValidationTarget
import models.contractordetails.ContractorDetailsValidationTarget.*
import pages.contractordetails.ContractorDetailsValidationTargetPage
import queries.ContractorDetailsCisIdQuery
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import repositories.SessionRepository
import services.{CisManageService, ContractorDetailsFinalValidationService}
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.finalvalidations.ReviewContractorDetailsView
import viewmodels.contractordetails.{ContractorDetailsTaskViewModel, ReviewContractorDetailsViewModel}

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class ContractorDetailsFinalValidationController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  multiTabAction: MultiTabAction,
  val controllerComponents: MessagesControllerComponents,
  finalValidationService: ContractorDetailsFinalValidationService,
  override protected val cisManageService: CisManageService,
  override protected val sessionRepository: SessionRepository,
  view: ReviewContractorDetailsView
)(implicit ec: ExecutionContext, appConfig: FrontendAppConfig)
    extends FrontendBaseController
    with I18nSupport
    with AgentClientChecks
    with Logging {

  def startFileMonthlyReturn(): Action[AnyContent] =
    start(FileMonthlyReturn)

  def startFileNilReturn(): Action[AnyContent] =
    start(FileNilReturn)

  def startVerifySubcontractors(): Action[AnyContent] =
    start(VerifySubcontractors)

  // Multi-tab
  def startFileMonthlyReturnWithId(cisId: String): Action[AnyContent] =
    startWithId(cisId, FileMonthlyReturn)

  def startFileNilReturnWithId(cisId: String): Action[AnyContent] =
    startWithId(cisId, FileNilReturn)

  def startVerifySubcontractorsWithId(cisId: String): Action[AnyContent] =
    startWithId(cisId, VerifySubcontractors)

  private def start(target: ContractorDetailsValidationTarget): Action[AnyContent] =
    (identify andThen getData).async { implicit request =>
      val userAnswers = request.userAnswers.getOrElse(UserAnswers(request.userId))

      withAgentClientChecks(request.userId, request.isAgent, userAnswers)
        .flatMap {
          case Left(redirect)        =>
            Future.successful(redirect)
          case Right(checkedAnswers) =>
            finalValidationService
              .refreshAndValidate(checkedAnswers, target)
              .map { case (_, validation) =>
                if (validation.allComplete) {
                  redirectToTarget(target, None)
                } else {
                  Redirect(routes.ContractorDetailsFinalValidationController.onPageLoad())
                }
              }
        }
        .recover { case t =>
          logger.error("[ContractorDetailsFinalValidationController.start] Failed final contractor validation", t)
          Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }
    }

  private def startWithId(
    cisId: String,
    target: ContractorDetailsValidationTarget
  ): Action[AnyContent] =
    (identify andThen multiTabAction.forStart(cisId) andThen getData).async { implicit request =>
      val userAnswers = request.userAnswers.getOrElse(UserAnswers(request.userId))

      val flowId = UUID.randomUUID()
      val id     = flowId.toString

      Future
        .fromTry(userAnswers.set(ContractorDetailsCisIdQuery(id), cisId))
        .flatMap { updatedAnswers =>
          finalValidationService
            .refreshAndValidateWithId(updatedAnswers, target, flowId)
            .map { case (validatedAnswers, validation) =>
              if (validation.allComplete) {
                redirectToTargetWithId(target, validatedAnswers, flowId)
              } else {
                Redirect(routes.ContractorDetailsFinalValidationController.onPageLoadWithId(flowId))
              }
            }
        }
        .recover { case t =>
          logger.error(
            "[ContractorDetailsFinalValidationController.startWithId] Failed final contractor validation",
            t
          )
          Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }
    }

  def onPageLoad(): Action[AnyContent] =
    (identify andThen getData andThen requireData) { implicit request =>
      load(request.userAnswers, None)
    }

  def onContinue(): Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>
      continue(request.userAnswers, None)
    }

  private def load(userAnswers: UserAnswers, flowId: Option[UUID])(implicit request: DataRequest[?]): Result =
    userAnswers.get(ContractorDetailsValidationTargetPage) match {
      case Some(target) =>
        Ok(
          view(viewModel(finalValidationService.validate(userAnswers), target, flowId), appConfig.cisReturnDashboardUrl)
        )

      case None =>
        logger.error("[ContractorDetailsFinalValidationController][load] - validation target missing")
        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
    }

  private def continue(userAnswers: UserAnswers, flowId: Option[UUID])(implicit hc: HeaderCarrier): Future[Result] =
    userAnswers.get(ContractorDetailsValidationTargetPage) match {
      case Some(target) if finalValidationService.validate(userAnswers).allComplete =>
        finalValidationService
          .updateSchemeFromAnswers(userAnswers)
          .map(_ => redirectToTarget(target, flowId))
          .recover { case t =>
            logger.error(
              "[ContractorDetailsFinalValidationController.continue] Failed to update final contractor details",
              t
            )
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          }

      case Some(_) =>
        Future.successful(
          Redirect(
            flowId
              .map(id => routes.ContractorDetailsFinalValidationController.onPageLoadWithId(id))
              .getOrElse(routes.ContractorDetailsFinalValidationController.onPageLoad())
          )
        )

      case None =>
        logger.error("[ContractorDetailsFinalValidationController][continue] - validation target missing")
        Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
    }

  private def viewModel(
    validation: models.contractordetails.ContractorDetailsFinalValidation,
    target: ContractorDetailsValidationTarget,
    flowId: Option[UUID]
  ): ReviewContractorDetailsViewModel =
    ReviewContractorDetailsViewModel(
      tasks = Seq(
        ContractorDetailsTaskViewModel(
          titleKey = "finalValidations.reviewContractorDetails.task.utr",
          statusKey = statusKey(validation.utrComplete),
          href = Option.when(!validation.utrComplete)(
            controllers.contractordetails.routes.ContractorUtrController.onPageLoad(NormalMode).url
          ),
          id = "contractor-utr"
        ),
        ContractorDetailsTaskViewModel(
          titleKey = "finalValidations.reviewContractorDetails.task.schemeName",
          statusKey = statusKey(validation.schemeNameComplete),
          href = Option.when(!validation.schemeNameComplete)(
            "/construction-industry-scheme/contractor-details/enter-contractors-scheme-name"
          ),
          id = "scheme-name"
        ),
        ContractorDetailsTaskViewModel(
          titleKey = "finalValidations.reviewContractorDetails.task.email",
          statusKey = statusKey(validation.emailComplete),
          href = Option.when(!validation.emailComplete)(
            controllers.contractordetails.routes.EnterContractorEmailAddressController
              .onPageLoad(NormalMode)
              .url
          ),
          id = "contractor-email"
        )
      ),
      finalTask = ContractorDetailsTaskViewModel(
        titleKey = finalTaskTitleKey(target),
        statusKey =
          if (validation.allComplete)
            "finalValidations.reviewContractorDetails.status.incomplete"
          else
            "finalValidations.reviewContractorDetails.status.cannotStart",
        href = Option.when(validation.allComplete)(
          flowId
            .map(id => routes.ContractorDetailsFinalValidationController.onContinueWithId(id).url)
            .getOrElse(routes.ContractorDetailsFinalValidationController.onContinue().url)
        ),
        id = "final-action"
      ),
      paragraphKey = paragraphKey(target)
    )

  private def statusKey(complete: Boolean): String =
    if (complete) "finalValidations.reviewContractorDetails.status.complete"
    else "finalValidations.reviewContractorDetails.status.incomplete"

  private def finalTaskTitleKey(target: ContractorDetailsValidationTarget): String =
    target match {
      case FileMonthlyReturn | FileNilReturn                    =>
        "finalValidations.reviewContractorDetails.task.fileReturn"
      case VerifySubcontractors | ReviewUnmatchedSubcontractors =>
        "finalValidations.reviewContractorDetails.task.verifySubcontractors"
    }

  private def paragraphKey(target: ContractorDetailsValidationTarget): String =
    target match {
      case FileMonthlyReturn | FileNilReturn =>
        "finalValidations.reviewContractorDetails.paragraph.fileReturn"

      case VerifySubcontractors | ReviewUnmatchedSubcontractors =>
        "finalValidations.reviewContractorDetails.paragraph.verifySubcontractors"
    }

  private def redirectToTarget(target: ContractorDetailsValidationTarget, flowId: Option[UUID]): Result =
    target match {
      case FileMonthlyReturn             =>
        Redirect(appConfig.fileStandardReturnUrl)
      case FileNilReturn                 =>
        Redirect(appConfig.fileNilReturnUrl)
      case VerifySubcontractors          =>
        Redirect(controllers.verify.routes.NewestVerificationBatchController.onPageLoad())
      case ReviewUnmatchedSubcontractors =>
        Redirect(
          flowId
            .map(id => controllers.verify.routes.ReviewUnmatchedSubcontractorsRoutingController.onPageLoadWithId(id))
            .getOrElse(controllers.verify.routes.ReviewUnmatchedSubcontractorsRoutingController.onPageLoad())
        )
    }

  // Multi-tab
  private def redirectToTargetWithId(
    target: ContractorDetailsValidationTarget,
    userAnswers: UserAnswers,
    flowId: UUID
  ): Result =
    (target, userAnswers.get(ContractorDetailsCisIdQuery(flowId.toString))) match {
      case (ReviewUnmatchedSubcontractors, _)  =>
        redirectToTarget(target, Some(flowId))
      case (FileMonthlyReturn, Some(cisId))    =>
        Redirect(s"${appConfig.fileStandardReturnUrl}/$cisId")
      case (FileNilReturn, Some(cisId))        =>
        Redirect(s"${appConfig.fileNilReturnUrl}/$cisId")
      case (VerifySubcontractors, Some(cisId)) =>
        Redirect(controllers.verify.routes.NewestVerificationBatchController.onPageLoadStart(cisId))
      case (_, None)                           =>
        logger.error("[ContractorDetailsFinalValidationController][redirectToTargetWithId] - scoped CIS ID missing")
        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
    }

  def onPageLoadWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forContractorDetailsJourney(flowId)) {
      implicit request =>
        val id = flowId.toString

        (
          request.userAnswers.get(ContractorDetailsValidationTargetPage(id)),
          request.userAnswers.get(ContractorDetailsCisIdQuery(id))
        ) match {
          case (Some(target), Some(cisId)) =>
            val validation =
              finalValidationService.validateWithId(request.userAnswers, flowId)

            val cisAccountUrl =
              if request.isAgent then s"${appConfig.constructionIndustryAgentAccountUrl}$cisId"
              else appConfig.constructionIndustryOrgAccountUrl

            Ok(view(viewModelWithId(validation, target, flowId), cisAccountUrl))

          case _ =>
            logger.error(
              "[ContractorDetailsFinalValidationController][onPageLoadWithId] - validation target or scoped CIS ID missing"
            )
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }
    }

  def onContinueWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forContractorDetailsJourney(flowId)).async {
      implicit request =>
        request.userAnswers.get(ContractorDetailsValidationTargetPage(flowId.toString)) match {
          case Some(target) if finalValidationService.validateWithId(request.userAnswers, flowId).allComplete =>
            finalValidationService
              .updateSchemeFromAnswersWithId(request.userAnswers, flowId)
              .map(_ => redirectToTargetWithId(target, request.userAnswers, flowId))
              .recover { case t =>
                logger.error(
                  "[ContractorDetailsFinalValidationController][onContinueWithId] Failed to update final contractor details",
                  t
                )
                Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
              }

          case Some(_) =>
            Future.successful(Redirect(routes.ContractorDetailsFinalValidationController.onPageLoadWithId(flowId)))

          case None =>
            logger.error("[ContractorDetailsFinalValidationController][onContinueWithId] - validation target missing")
            Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
        }
    }

  private def viewModelWithId(
    validation: models.contractordetails.ContractorDetailsFinalValidation,
    target: ContractorDetailsValidationTarget,
    flowId: UUID
  ): ReviewContractorDetailsViewModel =
    ReviewContractorDetailsViewModel(
      tasks = Seq(
        ContractorDetailsTaskViewModel(
          titleKey = "finalValidations.reviewContractorDetails.task.utr",
          statusKey = statusKey(validation.utrComplete),
          href = Option.when(!validation.utrComplete)(
            controllers.contractordetails.routes.ContractorUtrController
              .onPageLoadWithId(flowId, NormalMode)
              .url
          ),
          id = "contractor-utr"
        ),
        ContractorDetailsTaskViewModel(
          titleKey = "finalValidations.reviewContractorDetails.task.schemeName",
          statusKey = statusKey(validation.schemeNameComplete),
          href = Option.when(!validation.schemeNameComplete)(
            controllers.contractordetails.routes.SchemeNameController
              .onPageLoadWithId(flowId, NormalMode)
              .url
          ),
          id = "scheme-name"
        ),
        ContractorDetailsTaskViewModel(
          titleKey = "finalValidations.reviewContractorDetails.task.email",
          statusKey = statusKey(validation.emailComplete),
          href = Option.when(!validation.emailComplete)(
            controllers.contractordetails.routes.EnterContractorEmailAddressController
              .onPageLoadWithId(flowId, NormalMode)
              .url
          ),
          id = "contractor-email"
        )
      ),
      finalTask = ContractorDetailsTaskViewModel(
        titleKey = finalTaskTitleKey(target),
        statusKey =
          if (validation.allComplete)
            "finalValidations.reviewContractorDetails.status.incomplete"
          else
            "finalValidations.reviewContractorDetails.status.cannotStart",
        href = Option.when(validation.allComplete)(
          routes.ContractorDetailsFinalValidationController.onContinueWithId(flowId).url
        ),
        id = "final-action"
      ),
      paragraphKey = paragraphKey(target)
    )
}
