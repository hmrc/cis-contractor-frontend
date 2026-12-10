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

package controllers.info

import controllers.actions.*
import controllers.routes
import models.TypeOfSubcontractor
import models.amend.AmendJourneyType
import models.info.IndividualAnswers
import play.api.Logging
import play.api.i18n.{I18nSupport, Messages}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import queries.info.IndividualAnswersQuery
import uk.gov.hmrc.govukfrontend.views.Aliases.{Key, Text, Value}
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.checkAnswers.add.*
import viewmodels.govuk.summarylist.*
import views.html.info.CheckYourAnswersView

import java.util.UUID
import javax.inject.Inject

class IndividualCheckYourAnswersController @Inject() (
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

  def onPageLoadWithId(flowId: UUID, subbieRef: Long, journeyType: String): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)) { implicit request =>
      renderCya(journeyType, Some(flowId -> subbieRef))
    }

  private def renderCya(journeyType: String, scope: Option[(UUID, Long)])(implicit
    request: models.requests.DataRequest[?]
  ): Result = {
    val flowId       = scope.map(_._1)
    val id           = flowId.map(_.toString)
    val answersQuery =
      scope.map { case (fid, ref) => IndividualAnswersQuery(fid.toString, ref) }.getOrElse(IndividualAnswersQuery)

    request.userAnswers.get(answersQuery) match {

      case Some(answers) =>
        val subcontractorInformationList =
          SummaryListViewModel(
            rows = subcontractorInformationRows(answers).flatten
          )

        val detailsList =
          SummaryListViewModel(
            rows = detailsRows(answers).flatten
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
                  .map(fid =>
                    controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onPageLoadWithId(fid)
                  )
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
                flowId
                  .map(fid => controllers.verify.routes.ReviewUnmatchedSubcontractorsController.onPageLoadWithId(fid))
                  .getOrElse(controllers.verify.routes.ReviewUnmatchedSubcontractorsController.onPageLoad())
                  .url,
                messages("info.CheckYourAnswers.reviewUnmatchedSubcontractors")
              )
            )

          case _ =>
            logger.error(
              "[IndividualCheckYourAnswersController.onPageLoad] " +
                "journeyType is invalid"
            )
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }

      case Some(_) | None =>
        logger.error(
          "[IndividualCheckYourAnswersController.onPageLoad] " +
            "IndividualAnswersQuery is missing or invalid"
        )

        Redirect(
          routes.JourneyRecoveryController.onPageLoad()
        )
    }
  }

  private def subcontractorInformationRows(
    answers: IndividualAnswers
  )(implicit messages: Messages): Seq[Option[SummaryListRow]] = {

    val verificationRows =
      if (answers.showVerificationDetails) {
        Seq(
          SubcontractorsUniqueTaxpayerReferenceSummary.row(answers),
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
      TypeOfSubcontractorSummary.row(
        TypeOfSubcontractor.Individualorsoletrader
      )
    ) ++ verificationRows
  }

  private def detailsRows(
    answers: IndividualAnswers
  )(implicit messages: Messages): Seq[Option[SummaryListRow]] = {

    val nameRows =
      if (!answers.showVerificationDetails) {
        Seq(
          IndividualNamesOptionsSummary.row(answers),
          SubcontractorNameSummary.row(answers),
          TradingNameOfSubcontractorSummary.row(answers)
        )
      } else {
        Nil
      }

    val addressRows =
      Seq(
        SubAddressYesNoSummary.row(answers),
        AddressOfSubcontractorSummary.row(answers)
      )

    val utrRows =
      if (!answers.showVerificationDetails) {
        Seq(
          UniqueTaxpayerReferenceYesNoSummary.row(answers),
          SubcontractorsUniqueTaxpayerReferenceSummary.row(answers)
        )
      } else {
        Nil
      }

    val contactRows =
      Seq(
        AddIndividualContactMethodsYesNoSummary.row(answers),
        IndividualContactMethodOptionsSummary.row(answers),
        IndividualEmailAddressSummary.row(answers),
        IndividualPhoneNumberSummary.row(answers),
        IndividualMobileNumberSummary.row(answers)
      )

    val additionalRows =
      Seq(
        NationalInsuranceNumberYesNoSummary.row(answers),
        SubNationalInsuranceNumberSummary.row(answers),
        WorksReferenceNumberYesNoSummary.row(answers),
        WorksReferenceNumberSummary.row(answers)
      )

    nameRows ++
      addressRows ++
      contactRows ++
      utrRows ++
      additionalRows
  }

  private def displayName(
    answers: IndividualAnswers
  )(implicit messages: Messages): String =
    answers.subcontractorName
      .flatMap { name =>
        val firstName = name.firstName.trim
        val lastName  = name.lastName.trim

        (firstName.nonEmpty, lastName.nonEmpty) match {
          case (true, true)  => Some(s"$firstName $lastName")
          case (false, true) => Some(lastName)
          case _             => None
        }
      }
      .orElse(answers.tradingName.map(_.trim).filter(_.nonEmpty))
      .getOrElse(messages("verify.noName"))
}
