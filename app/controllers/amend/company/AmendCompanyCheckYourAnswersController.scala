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

package controllers.amend.company

import config.FrontendAppConfig
import controllers.actions.*
import controllers.amend.AmendControllerUtils
import controllers.routes
import models.JourneyNamespace.AmendSubcontractor
import queries.*
import models.add.company.ValidatedCompany
import models.amend.AmendJourneyType
import models.amend.company.AmendCompanyRemoveDetail
import models.requests.{CisIdDataRequest, DataRequest}
import models.{AmendMode, UserAnswers}
import pages.add.*
import pages.add.company.CompanyNamePage
import pages.amend.{AmendCheckYourAnswersSubmittedPage, AmendJourneyTypePage}
import play.api.Logging
import play.api.i18n.{I18nSupport, Messages, MessagesApi}
import play.api.mvc.*
import repositories.SessionRepository
import services.{AuditService, SubcontractorService}
import uk.gov.hmrc.govukfrontend.views.Aliases.{Text, Value}
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.{Key, SummaryListRow}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.{AmendmentHelper, DefaultSubcontractorCleanupService}
import viewmodels.checkAnswers.add.*
import viewmodels.checkAnswers.add.company.*
import viewmodels.govuk.summarylist.*
import views.html.amend.AmendCheckYourAnswersView

import javax.inject.Inject
import java.util.UUID
import scala.concurrent.{ExecutionContext, Future}
import scala.util.Try

class AmendCompanyCheckYourAnswersController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  multiTabAction: MultiTabAction,
  requireData: DataRequiredAction,
  cisIdRequiredAction: CisIdRequiredAction,
  val controllerComponents: MessagesControllerComponents,
  cleanupService: DefaultSubcontractorCleanupService,
  subcontractorService: SubcontractorService,
  auditService: AuditService,
  sessionRepository: SessionRepository,
  view: AmendCheckYourAnswersView,
  appConfig: FrontendAppConfig
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad(subbieResourceRef: Long = -1L): Action[AnyContent] = (identify andThen getData andThen requireData) {
    implicit request =>
      val ua = request.userAnswers

      ValidatedCompany.buildForAmend(ua) match {
        case Right(_) =>
          val isVerified  = AmendControllerUtils.isVerifiedForAmendJourney(ua)
          val companyName = ua.get(CompanyNamePage).getOrElse(Messages("verify.noName"))

          val subcontractorInformationList =
            SummaryListViewModel(rows = subcontractorInformationRows(ua, isVerified).flatten)

          val detailsList =
            SummaryListViewModel(rows = detailsRows(ua, isVerified).flatten)

          val submitUrl =
            controllers.amend.company.routes.AmendCompanyCheckYourAnswersController.onSubmit(subbieResourceRef)
          val cancelUrl = controllers.amend.company.routes.AmendCompanyCheckYourAnswersController.onCancel()

          Ok(view(subcontractorInformationList, detailsList, companyName, submitUrl, cancelUrl))

        case Left(error) =>
          logger.error(s"[AmendCompanyCheckYourAnswersController.onPageLoad] Failed to load the page: $error")
          Redirect(routes.JourneyRecoveryController.onPageLoad())
      }
  }

  def onPageLoadWithId(flowId: UUID, subbieResourceRef: Long = -1L): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forJourney(flowId, AmendSubcontractor)) {
      implicit request =>

        val subJourneyId = flowId.toString
        val ua           = request.userAnswers

        ValidatedCompany.buildForAmend(ua, Some(subJourneyId)) match {
          case Right(_) =>
            val isVerified  = AmendControllerUtils.isVerifiedForAmendJourney(ua, subJourneyId)
            val companyName = ua
              .get(CompanyNamePage(subJourneyId, AmendSubcontractor))
              .getOrElse(Messages("verify.noName"))

            val subcontractorInformationList =
              SummaryListViewModel(rows = subcontractorInformationRowsWithId(flowId, ua, isVerified).flatten)

            val detailsList =
              SummaryListViewModel(rows = detailsRowsWithId(flowId, ua, isVerified).flatten)

            val submitUrl =
              controllers.amend.company.routes.AmendCompanyCheckYourAnswersController
                .onSubmitWithId(flowId, subbieResourceRef)
            val cancelUrl =
              controllers.amend.company.routes.AmendCompanyCheckYourAnswersController.onCancelWithId(flowId)

            Ok(view(subcontractorInformationList, detailsList, companyName, submitUrl, cancelUrl))

          case Left(error) =>
            logger.error(s"[AmendCompanyCheckYourAnswersController.onPageLoadWithId] Failed to load the page: $error")
            Redirect(routes.JourneyRecoveryController.onPageLoad())
        }
    }

  private def subcontractorInformationRows(
    ua: UserAnswers,
    isVerified: Boolean
  )(implicit messages: Messages): Seq[Option[SummaryListRow]] = {

    val verificationRows =
      if (isVerified) {

        Seq(
          CompanyUtrSummary.row(
            ua,
            AmendMode,
            showActions = false
          ),
          ua.get(OriginalCompanyAnswersQuery)
            .flatMap(_.verificationNumber)
            .filter(_.trim.nonEmpty)
            .map { verificationNumber =>
              SummaryListRowViewModel(
                key = Key(Text(messages("amendCheckYourAnswers.verificationNumber.label"))),
                value = Value(Text(verificationNumber))
              )
            }
        )
      } else {
        Nil
      }

    Seq(
      TypeOfSubcontractorSummary.row(
        ua,
        showActions = false
      )
    ) ++ verificationRows
  }

  private def subcontractorInformationRowsWithId(
    flowId: UUID,
    ua: UserAnswers,
    isVerified: Boolean
  )(implicit messages: Messages): Seq[Option[SummaryListRow]] = {
    val subJourneyId     = flowId.toString
    val verificationRows =
      if (isVerified) {
        Seq(
          CompanyUtrSummary.row(
            ua,
            AmendMode,
            showActions = false,
            Some(controllers.add.company.routes.CompanyUtrController.onPageLoadWithId(flowId, AmendMode).url),
            Some(subJourneyId)
          ),
          ua.get(OriginalCompanyAnswersQuery(subJourneyId, AmendSubcontractor))
            .flatMap(_.verificationNumber)
            .filter(_.trim.nonEmpty)
            .map { verificationNumber =>
              SummaryListRowViewModel(
                key = Key(Text(messages("amendCheckYourAnswers.verificationNumber.label"))),
                value = Value(Text(verificationNumber))
              )
            }
        )
      } else {
        Nil
      }

    Seq(
      ua.get(TypeOfSubcontractorPage(subJourneyId, AmendSubcontractor))
        .flatMap(subcontractorType => TypeOfSubcontractorSummary.row(subcontractorType))
    ) ++ verificationRows
  }

  private def detailsRows(
    ua: UserAnswers,
    isVerified: Boolean
  )(implicit messages: Messages): Seq[Option[SummaryListRow]] = {

    val nameRows =
      if (isVerified) {
        Nil
      } else {
        Seq(CompanyNameSummary.row(ua, AmendMode))
      }

    val utrRows =
      if (isVerified) {
        Nil
      } else {
        Seq(
          CompanyUtrYesNoSummary.row(ua, AmendMode),
          CompanyUtrSummary.row(ua, AmendMode)
        )
      }

    nameRows ++
      Seq(
        CompanyAddressYesNoSummary.row(ua, AmendMode),
        CompanyAddressSummary.row(ua, AmendMode),
        AddCompanyContactMethodsYesNoSummary.row(ua, AmendMode),
        CompanyContactMethodOptionsSummary.row(ua, AmendMode),
        CompanyEmailAddressSummary.row(ua, AmendMode),
        CompanyPhoneNumberSummary.row(ua, AmendMode),
        CompanyMobileNumberSummary.row(ua, AmendMode)
      ) ++
      utrRows ++
      Seq(
        CompanyCrnYesNoSummary.row(ua, AmendMode),
        CompanyCrnSummary.row(ua, AmendMode),
        CompanyWorksReferenceYesNoSummary.row(ua, AmendMode),
        CompanyWorksReferenceSummary.row(ua, AmendMode)
      )
  }

  private def detailsRowsWithId(
    flowId: UUID,
    ua: UserAnswers,
    isVerified: Boolean
  )(implicit messages: Messages): Seq[Option[SummaryListRow]] = {

    val subJourneyId = flowId.toString
    val nameRows     =
      if (isVerified) {
        Nil
      } else {
        Seq(
          CompanyNameSummary.row(
            ua,
            AmendMode,
            Some(controllers.add.company.routes.CompanyNameController.onPageLoadWithId(flowId, AmendMode).url),
            Some(subJourneyId)
          )
        )
      }

    val utrRows =
      if (isVerified) {
        Nil
      } else {
        Seq(
          CompanyUtrYesNoSummary.row(
            ua,
            AmendMode,
            Some(
              controllers.amend.company.routes.AmendCompanyRemoveDetailYesNoController
                .onPageLoadWithId(flowId, AmendCompanyRemoveDetail.Utr.key)
                .url
            ),
            Some(subJourneyId)
          ),
          CompanyUtrSummary.row(
            ua,
            AmendMode,
            true,
            Some(controllers.add.company.routes.CompanyUtrController.onPageLoadWithId(flowId, AmendMode).url),
            Some(subJourneyId)
          )
        )
      }

    nameRows ++
      Seq(
        CompanyAddressYesNoSummary.row(
          ua,
          AmendMode,
          Some(
            controllers.amend.company.routes.AmendCompanyRemoveDetailYesNoController
              .onPageLoadWithId(flowId, AmendCompanyRemoveDetail.Address.key)
              .url
          ),
          Some(subJourneyId)
        ),
        CompanyAddressSummary.row(
          ua,
          AmendMode,
          Some(
            controllers.add.company.routes.CompanyAddressController.redirectToAmendAddressLookupWithId(flowId).url
          ),
          Some(subJourneyId)
        ),
        AddCompanyContactMethodsYesNoSummary.row(
          ua,
          AmendMode,
          Some(
            controllers.amend.company.routes.AmendCompanyRemoveDetailYesNoController
              .onPageLoadWithId(flowId, AmendCompanyRemoveDetail.ContactDetails.key)
              .url
          ),
          Some(subJourneyId)
        ),
        CompanyContactMethodOptionsSummary.row(
          ua,
          AmendMode,
          Some(
            controllers.add.company.routes.CompanyContactMethodOptionsController.onPageLoadWithId(flowId, AmendMode).url
          ),
          Some(subJourneyId)
        ),
        CompanyEmailAddressSummary.row(
          ua,
          AmendMode,
          Some(controllers.add.company.routes.CompanyEmailAddressController.onPageLoadWithId(flowId, AmendMode).url),
          Some(subJourneyId)
        ),
        CompanyPhoneNumberSummary.row(
          ua,
          AmendMode,
          Some(controllers.add.company.routes.CompanyPhoneNumberController.onPageLoadWithId(flowId, AmendMode).url),
          Some(subJourneyId)
        ),
        CompanyMobileNumberSummary.row(
          ua,
          AmendMode,
          Some(controllers.add.company.routes.CompanyMobileNumberController.onPageLoadWithId(flowId, AmendMode).url),
          Some(subJourneyId)
        )
      ) ++
      utrRows ++
      Seq(
        CompanyCrnYesNoSummary.row(
          ua,
          AmendMode,
          Some(
            controllers.amend.company.routes.AmendCompanyRemoveDetailYesNoController
              .onPageLoadWithId(flowId, AmendCompanyRemoveDetail.CompanyRegistrationNumber.key)
              .url
          ),
          Some(subJourneyId)
        ),
        CompanyCrnSummary.row(
          ua,
          AmendMode,
          Some(controllers.add.company.routes.CompanyCrnController.onPageLoadWithId(flowId, AmendMode).url),
          Some(subJourneyId)
        ),
        CompanyWorksReferenceYesNoSummary.row(
          ua,
          AmendMode,
          Some(
            controllers.amend.company.routes.AmendCompanyRemoveDetailYesNoController
              .onPageLoadWithId(flowId, AmendCompanyRemoveDetail.WorksReferenceNumber.key)
              .url
          ),
          Some(subJourneyId)
        ),
        CompanyWorksReferenceSummary.row(
          ua,
          AmendMode,
          Some(
            controllers.add.company.routes.CompanyWorksReferenceController.onPageLoadWithId(flowId, AmendMode).url
          ),
          Some(subJourneyId)
        )
      )
  }

  def onSubmit(subbieResourceRef: Long = -1L): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen cisIdRequiredAction).async { implicit request =>
      ValidatedCompany.buildForAmend(request.userAnswers) match {

        case Left(error) =>
          logger.error(
            s"[AmendCompanyCheckYourAnswersController.onSubmit] Validation failed: $error"
          )

          Future.successful(
            Redirect(routes.JourneyRecoveryController.onPageLoad())
          )

        case Right(_)
            if request.userAnswers
              .get(AmendCheckYourAnswersSubmittedPage)
              .contains(true) =>
          logger.error(
            "[AmendCompanyCheckYourAnswersController.onSubmit] AmendCheckYourAnswersSubmittedPage already submitted"
          )

          Future.successful(
            Redirect(routes.JourneyRecoveryController.onPageLoad())
          )

        case Right(_)
            if !AmendmentHelper.companyHasChanges(
              request.userAnswers
            ) =>
          handleNoChanges()

        case Right(_) =>
          submitAmendJourney(
            request.userAnswers,
            subbieResourceRef
          )
      }
    }

  def onSubmitWithId(flowId: UUID, subbieResourceRef: Long = -1L): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forJourney(flowId, AmendSubcontractor)).async {
      implicit request =>
        val subJourneyId = flowId.toString

        ValidatedCompany.buildForAmend(request.userAnswers, Some(subJourneyId)) match {

          case Left(error) =>
            logger.error(
              s"[AmendCompanyCheckYourAnswersController.onSubmitWithId] Validation failed: $error"
            )

            Future.successful(
              Redirect(routes.JourneyRecoveryController.onPageLoad())
            )

          case Right(_)
              if request.userAnswers
                .get(AmendCheckYourAnswersSubmittedPage(subJourneyId, AmendSubcontractor))
                .contains(true) =>
            logger.error(
              "[AmendCompanyCheckYourAnswersController.onSubmitWithId] AmendCheckYourAnswersSubmittedPage already submitted"
            )

            Future.successful(
              Redirect(routes.JourneyRecoveryController.onPageLoad())
            )

          case Right(_)
              if !AmendmentHelper.companyHasChanges(
                request.userAnswers,
                subJourneyId,
                AmendSubcontractor
              ) =>
            handleNoChangesWithId(flowId)

          case Right(_) =>
            submitAmendJourneyWithId(
              flowId,
              request.userAnswers,
              subbieResourceRef
            )
        }
    }

  private def handleNoChanges()(implicit
    request: CisIdDataRequest[AnyContent]
  ): Future[Result] = {

    val redirectCall =
      noChangesRedirect(
        request.userAnswers,
        request.cisId
      )

    Future
      .fromTry(
        cleanupService.cleanAmend(request.userAnswers)
      )
      .flatMap(sessionRepository.set)
      .map { _ =>
        Redirect(redirectCall)
      }
      .recover { case t =>
        logger.error(
          s"[AmendCompanyCheckYourAnswersController.onSubmit] " +
            s"Failed to clean amend user answers for session ${request.userAnswers.id}",
          t
        )

        Redirect(
          routes.JourneyRecoveryController.onPageLoad()
        )
      }
  }

  private def handleNoChangesWithId(flowId: UUID)(implicit
    request: DataRequest[AnyContent]
  ): Future[Result] =
    request.userAnswers.get(CisIdQuery(flowId.toString, AmendSubcontractor)) match {
      case Some(id: String) =>
        val redirectCall = noChangesRedirectWithId(flowId, request.userAnswers, id)

        Future
          .fromTry(
            cleanupService.cleanAmend(request.userAnswers, flowId.toString)
          )
          .flatMap(sessionRepository.set)
          .map { _ =>
            Redirect(redirectCall)
          }
          .recover { case t =>
            logger.error(
              s"[AmendCompanyCheckYourAnswersController.onSubmit] " +
                s"Failed to clean amend user answers for session ${request.userAnswers.id}",
              t
            )

            Redirect(
              routes.JourneyRecoveryController.onPageLoad()
            )
          }

      case _ =>
        logger.error(s"[AmendCompanyCheckYourAnswersController.handleNoChangesWithId] - No cisId found")
        Future.successful(Redirect(routes.JourneyRecoveryController.onPageLoad()))
    }

  private def noChangesRedirect(
    userAnswers: UserAnswers,
    cisId: String
  ): Call =
    userAnswers.get(AmendJourneyTypePage) match {

      case Some(AmendJourneyType.Standard) =>
        Call(
          "GET",
          appConfig.manageYourSubcontractorsUrl(cisId)
        )

      case Some(AmendJourneyType.InsufficientInfo) =>
        controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
          .onPageLoad()

      case Some(AmendJourneyType.UnmatchedInfo) =>
        controllers.verify.routes.ReviewUnmatchedSubcontractorsRoutingController
          .onPageLoad()

      case None =>
        logger.error(
          "[AmendCompanyCheckYourAnswersController.onSubmit] Missing AmendJourneyTypePage when handling no changes"
        )

        routes.JourneyRecoveryController.onPageLoad()
    }

  private def noChangesRedirectWithId(
    flowId: UUID,
    userAnswers: UserAnswers,
    cisId: String
  ): Call = {
    val subJourneyId = flowId.toString

    val parentFlowId =
      userAnswers
        .get(AmendParentVerificationFlowIdQuery(subJourneyId))
        .flatMap(id => Try(UUID.fromString(id)).toOption)
        .filter(id => userAnswers.get(VerifyCisIdQuery(id.toString)).contains(cisId))

    def missingParentRedirect: Call = {
      logger.error(
        "[AmendCompanyCheckYourAnswersController] Missing or invalid parent verification flow when exiting amend journey"
      )
      routes.JourneyRecoveryController.onPageLoad()
    }

    userAnswers.get(AmendJourneyTypePage(subJourneyId, AmendSubcontractor)) match {

      case Some(AmendJourneyType.Standard) =>
        Call(
          "GET",
          appConfig.retrieveSubcontractorListUrlForInstance(cisId)
        )

      case Some(AmendJourneyType.InsufficientInfo) =>
        parentFlowId
          .map(id => controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onPageLoadWithId(id))
          .getOrElse(missingParentRedirect)

      case Some(AmendJourneyType.UnmatchedInfo) =>
        parentFlowId
          .map(id => controllers.verify.routes.ReviewUnmatchedSubcontractorsRoutingController.onPageLoadWithId(id))
          .getOrElse(missingParentRedirect)

      case None =>
        logger.error("[AmendCompanyCheckYourAnswersController] Missing AmendJourneyTypePage when exiting amend journey")
        routes.JourneyRecoveryController.onPageLoad()
    }
  }

  private def submitAmendJourney(
    userAnswers: UserAnswers,
    subbieResourceRef: Long
  )(implicit request: CisIdDataRequest[AnyContent]): Future[Result] =
    userAnswers
      .get(AmendJourneyTypePage)
      .fold {
        logger.error(
          "[AmendCompanyCheckYourAnswersController.onSubmit] Missing AmendJourneyTypePage"
        )

        Future.successful(
          Redirect(routes.JourneyRecoveryController.onPageLoad())
        )
      } { journeyType =>
        Future
          .fromTry(
            userAnswers.set(
              AmendCheckYourAnswersSubmittedPage,
              true
            )
          )
          .flatMap { updated =>
            sessionRepository
              .set(updated)
              .flatMap { _ =>
                subcontractorService.submitAmendSubcontractor(
                  journeyType,
                  updated,
                  submittedSubbieResourceRef(subbieResourceRef)
                )
              }
              .map { _ =>
                auditService.amendSubcontractorEvent(updated)

                Redirect(
                  controllers.amend.company.routes.AmendCompanyConfirmationController
                    .onPageLoad()
                )
              }
          }
          .recover { case t =>
            logger.error(
              "[AmendCompanyCheckYourAnswersController.onSubmit] Failed to submit amend subcontractor",
              t
            )

            Redirect(
              routes.JourneyRecoveryController.onPageLoad()
            )
          }
      }

  private def submitAmendJourneyWithId(
    flowId: UUID,
    userAnswers: UserAnswers,
    subbieResourceRef: Long
  )(implicit request: DataRequest[AnyContent]): Future[Result] = {
    val subJourneyId = flowId.toString

    userAnswers
      .get(AmendJourneyTypePage(subJourneyId, AmendSubcontractor))
      .fold {
        logger.error(
          "[AmendCompanyCheckYourAnswersController.onSubmitWithId] Missing AmendJourneyTypePage"
        )

        Future.successful(
          Redirect(routes.JourneyRecoveryController.onPageLoad())
        )
      } { journeyType =>
        Future
          .fromTry(
            userAnswers.set(
              AmendCheckYourAnswersSubmittedPage(subJourneyId, AmendSubcontractor),
              true
            )
          )
          .flatMap { updated =>
            sessionRepository
              .set(updated)
              .flatMap { _ =>
                subcontractorService.submitAmendSubcontractor(
                  journeyType,
                  updated,
                  submittedSubbieResourceRef(subbieResourceRef),
                  Some(subJourneyId)
                )
              }
              .map { _ =>
                auditService.amendSubcontractorEvent(updated, subJourneyId)

                Redirect(
                  controllers.amend.company.routes.AmendCompanyConfirmationController
                    .onPageLoadWithId(flowId)
                )
              }
          }
          .recoverWith { case t =>
            logger.error(
              "[AmendCompanyCheckYourAnswersController.onSubmitWithId] Failed to submit amend subcontractor",
              t
            )

            Future
              .fromTry(userAnswers.set(AmendCheckYourAnswersSubmittedPage(subJourneyId, AmendSubcontractor), false))
              .flatMap(sessionRepository.set)
              .recover { case resetError =>
                logger.error("Failed to reset AmendCheckYourAnswersSubmittedPage after submit failure", resetError)
                false
              }
              .map(_ => Redirect(routes.JourneyRecoveryController.onPageLoad()))
          }
      }
  }

  private def submittedSubbieResourceRef(subbieResourceRef: Long): Option[Long] =
    Option.when(subbieResourceRef >= 0L)(subbieResourceRef)

  def onCancel(): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen cisIdRequiredAction).async { implicit request =>

      val redirectCall =
        noChangesRedirect(
          request.userAnswers,
          request.cisId
        )

      Future
        .fromTry(
          cleanupService.cleanAmend(request.userAnswers)
        )
        .flatMap(sessionRepository.set)
        .map { _ =>
          Redirect(redirectCall)
        }
        .recover { case t =>
          logger.error(
            s"[AmendCompanyCheckYourAnswersController.onCancel] " +
              s"Failed to clean amend user answers for session ${request.userAnswers.id}",
            t
          )

          Redirect(
            routes.JourneyRecoveryController.onPageLoad()
          )
        }
    }

  def onCancelWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forJourney(flowId, AmendSubcontractor)).async {
      implicit request =>
        request.userAnswers.get(CisIdQuery(flowId.toString, AmendSubcontractor)) match {
          case Some(id: String) =>
            val redirectCall = noChangesRedirectWithId(flowId, request.userAnswers, id)

            Future
              .fromTry(
                cleanupService.cleanAmend(request.userAnswers, flowId.toString)
              )
              .flatMap(sessionRepository.set)
              .map { _ =>
                Redirect(redirectCall)
              }
              .recover { case t =>
                logger.error(
                  s"[AmendCompanyCheckYourAnswersController.onCancel] " +
                    s"Failed to clean amend user answers for session ${request.userAnswers.id}",
                  t
                )

                Redirect(
                  routes.JourneyRecoveryController.onPageLoad()
                )
              }
          case _                =>
            logger.error(s"[AmendCompanyCheckYourAnswersController.onCancel] - No cisId found")
            Future.successful(Redirect(routes.JourneyRecoveryController.onPageLoad()))
        }
    }
}
