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

package controllers.info.company

import controllers.actions.*
import controllers.routes
import models.TypeOfSubcontractor
import models.amend.AmendJourneyType
import models.info.company.CompanyAnswers
import play.api.Logging
import play.api.i18n.{I18nSupport, Messages}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import queries.info.CompanyAnswersQuery
import uk.gov.hmrc.govukfrontend.views.Aliases.{Key, Text, Value}
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.add.TypeOfSubcontractorSummary
import viewmodels.checkAnswers.add.company.*
import viewmodels.govuk.summarylist.*
import views.html.info.CheckYourAnswersView

import java.util.UUID
import javax.inject.Inject

class CompanyCheckYourAnswersController @Inject() (
                                                    identify: IdentifierAction,
                                                    getData: DataRetrievalAction,
                                                    requireData: DataRequiredAction,
                                                    multiTabAction: MultiTabAction,
                                                    val controllerComponents: MessagesControllerComponents,
                                                    view: CheckYourAnswersView
                                                  ) extends FrontendBaseController
  with I18nSupport
  with Logging {

  def onPageLoad(journeyType: String): Action[AnyContent] =
    (identify andThen getData andThen requireData) { implicit request =>
      renderCya(journeyType, None)
    }

  def onPageLoadWithId(flowId: UUID, journeyType: String): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)) { implicit request =>
      renderCya(journeyType, Some(flowId))
    }

  private def renderCya(journeyType: String, flowId: Option[UUID])(implicit
                                                                   request: models.requests.DataRequest[?]
  ): Result = {
    val id           = flowId.map(_.toString)
    val answersQuery = id.map(CompanyAnswersQuery.apply).getOrElse(CompanyAnswersQuery)

    request.userAnswers.get(answersQuery) match {

      case Some(answers) =>
        val subcontractorInformationList =
          SummaryListViewModel(
            rows = subcontractorInformationRows(answers, id).flatten
          )

        val detailsList =
          SummaryListViewModel(
            rows = detailsRows(answers, id).flatten
          )

        val messages = request.messages

        AmendJourneyType.fromString(journeyType) match {
          case Some(AmendJourneyType.InsufficientInfo) =>
            Ok(
              view(
                subcontractorInformationList,
                detailsList,
                displayName(answers),
                flowId
                  .map(fid => controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onPageLoadWithId(fid))
                  .getOrElse(controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onPageLoad())
                  .url,
                messages("info.CheckYourAnswers.cannotVerifyAllSubcontractors")
              )
            )

          case Some(AmendJourneyType.UnmatchedInfo) =>
            Ok(
              view(
                subcontractorInformationList,
                detailsList,
                displayName(answers),
                controllers.verify.routes.ReviewUnmatchedSubcontractorsController.onPageLoad().url,
                messages("info.CheckYourAnswers.reviewUnmatchedSubcontractors")
              )
            )

          case _ =>
            logger.error(
              "[CompanyCheckYourAnswersController.onPageLoad] " +
                "journeyType is invalid"
            )
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }

      case None =>
        logger.error(
          "[CompanyCheckYourAnswersController.onPageLoad] " +
            "CompanyAnswersQuery is missing"
        )

        Redirect(
          routes.JourneyRecoveryController.onPageLoad()
        )
    }
  }

  private def subcontractorInformationRows(
    answers: CompanyAnswers,
    subJourneyId: Option[String]
  )(implicit messages: Messages): Seq[Option[SummaryListRow]] = {

    val verificationRows =
      if (answers.showVerificationDetails) {
        Seq(
          CompanyUtrSummary.row(answers, true, subJourneyId = subJourneyId),
          answers.verificationNumber.map { verificationNumber =>
            SummaryListRowViewModel(
              key = Key(
                Text(
                  messages("amendCheckYourAnswers.verificationNumber.label")
                )
              ),
              value = Value(
                Text(verificationNumber)
              )
            )
          }
        )
      } else {
        Nil
      }

    Seq(
      TypeOfSubcontractorSummary.row(TypeOfSubcontractor.Limitedcompany, subJourneyId = subJourneyId)
    ) ++ verificationRows
  }

  private def detailsRows(
                           answers: CompanyAnswers,
                           subJourneyId: Option[String]
                         )(implicit messages: Messages): Seq[Option[SummaryListRow]] = {

    val nameRows =
      if (answers.showVerificationDetails) {
        Nil
      } else {
        Seq(
          CompanyNameSummary.row(answers, subJourneyId = subJourneyId)
        )
      }

    val utrRows =
      if (answers.showVerificationDetails) {
        Nil
      } else {
        Seq(
          CompanyUtrYesNoSummary.row(answers, subJourneyId = subJourneyId),
          CompanyUtrSummary.row(answers, false, subJourneyId = subJourneyId)
        )
      }

    nameRows ++
      Seq(
        CompanyAddressYesNoSummary.row(answers, subJourneyId = subJourneyId),
        CompanyAddressSummary.row(answers, subJourneyId = subJourneyId),
        AddCompanyContactMethodsYesNoSummary.row(answers, subJourneyId = subJourneyId),
        CompanyContactMethodOptionsSummary.row(answers, subJourneyId = subJourneyId),
        CompanyEmailAddressSummary.row(answers, subJourneyId = subJourneyId),
        CompanyPhoneNumberSummary.row(answers, subJourneyId = subJourneyId),
        CompanyMobileNumberSummary.row(answers, subJourneyId = subJourneyId)
      ) ++
      utrRows ++
      Seq(
        CompanyCrnYesNoSummary.row(answers, subJourneyId = subJourneyId),
        CompanyCrnSummary.row(answers, subJourneyId = subJourneyId),
        CompanyWorksReferenceYesNoSummary.row(answers, subJourneyId = subJourneyId),
        CompanyWorksReferenceSummary.row(answers, subJourneyId = subJourneyId)
      )
  }

  private def displayName(
                           answers: CompanyAnswers
                         )(implicit messages: Messages): String =
    answers.companyName.map(_.trim).filter(_.nonEmpty).getOrElse(messages("verify.noName"))
}