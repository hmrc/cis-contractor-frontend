/*
 * Copyright 2025 HM Revenue & Customs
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

package viewmodels.checkAnswers.add

import controllers.add.routes
import models.JourneyNamespace.AddSubcontractor
import models.amend.AmendIndividualRemoveDetail
import models.{AmendMode, CheckMode, UserAnswers}
import org.scalatest.OptionValues.convertOptionToValuable
import org.scalatest.TryValues.convertTryToSuccessOrFailure
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatest.matchers.should.Matchers.{should, shouldBe}
import pages.add.UniqueTaxpayerReferenceYesNoPage
import play.api.i18n.Messages
import play.api.test.Helpers.stubMessages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import models.info.IndividualAnswers

import java.util.UUID

class UniqueTaxpayerReferenceYesNoSummarySpec extends AnyFreeSpec with Matchers {

  implicit val messages: Messages = stubMessages()

  "UniqueTaxpayerReferenceYesNoSummary.row" - {

    "must return a SummaryListRow with 'Yes' when the answer is true" in {
      val answers = UserAnswers("test-id")
        .set(UniqueTaxpayerReferenceYesNoPage, true)
        .success
        .value

      val maybeRow: Option[SummaryListRow] = UniqueTaxpayerReferenceYesNoSummary.row(answers)
      maybeRow shouldBe defined

      val row =
        maybeRow.value

      val expectedKeyText = messages("uniqueTaxpayerReferenceYesNo.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      val expectedValue = messages("site.yes")
      row.value.content.asHtml.toString should include(expectedValue)

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       = routes.UniqueTaxpayerReferenceYesNoController.onPageLoad(CheckMode).url
      val expectedHiddenText = messages("uniqueTaxpayerReferenceYesNo.change.hidden")

      changeAction.content.asHtml.toString    should include(expectedChangeText)
      changeAction.href                     shouldBe expectedHref
      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return a SummaryListRow with 'Yes' when the answer is true in amend journey" in {
      val answers = UserAnswers("test-id")
        .set(UniqueTaxpayerReferenceYesNoPage, true)
        .success
        .value

      val maybeRow: Option[SummaryListRow] = UniqueTaxpayerReferenceYesNoSummary.row(answers, AmendMode)
      maybeRow shouldBe defined

      val row =
        maybeRow.value

      val expectedKeyText = messages("uniqueTaxpayerReferenceYesNo.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      val expectedValue = messages("site.yes")
      row.value.content.asHtml.toString should include(expectedValue)

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       = controllers.amend.routes.AmendIndividualRemoveDetailYesNoController
        .onPageLoad(AmendIndividualRemoveDetail.Utr.key)
        .url
      val expectedHiddenText = messages("uniqueTaxpayerReferenceYesNo.change.hidden")

      changeAction.content.asHtml.toString    should include(expectedChangeText)
      changeAction.href                     shouldBe expectedHref
      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return a SummaryListRow with 'No' when the answer is false" in {
      val answers = UserAnswers("test-id")
        .set(UniqueTaxpayerReferenceYesNoPage, false)
        .success
        .value

      val maybeRow: Option[SummaryListRow] = UniqueTaxpayerReferenceYesNoSummary.row(answers)
      maybeRow shouldBe defined

      val row           = maybeRow.value
      val expectedValue = messages("site.no")
      row.value.content.asHtml.toString should include(expectedValue)
    }

    "must return None when the answer does not exist" in {
      val answers = UserAnswers("test-id")
      UniqueTaxpayerReferenceYesNoSummary.row(answers) shouldBe None
    }
  }

  "UniqueTaxpayerReferenceYesNoSummary.row with id" - {
    val flowId = UUID.randomUUID()
    val id     = flowId.toString

    "must return a SummaryListRow with 'Yes' when the answer is true" in {
      val answers = UserAnswers("test-id")
        .set(UniqueTaxpayerReferenceYesNoPage(id, AddSubcontractor), true)
        .success
        .value

      val maybeRow: Option[SummaryListRow] =
        UniqueTaxpayerReferenceYesNoSummary.row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor))
      maybeRow shouldBe defined

      val row =
        maybeRow.value

      val expectedKeyText = messages("uniqueTaxpayerReferenceYesNo.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      val expectedValue = messages("site.yes")
      row.value.content.asHtml.toString should include(expectedValue)

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       =
        routes.UniqueTaxpayerReferenceYesNoController.onPageLoadWithId(flowId, CheckMode).url
      val expectedHiddenText = messages("uniqueTaxpayerReferenceYesNo.change.hidden")

      changeAction.content.asHtml.toString    should include(expectedChangeText)
      changeAction.href                     shouldBe expectedHref
      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return a SummaryListRow with 'Yes' when the answer is true in amend journey" in {
      val answers = UserAnswers("test-id")
        .set(UniqueTaxpayerReferenceYesNoPage(id, AddSubcontractor), true)
        .success
        .value

      val maybeRow: Option[SummaryListRow] = UniqueTaxpayerReferenceYesNoSummary.row(
        answers,
        AmendMode,
        subJourneyId = Some(id),
        namespace = Some(AddSubcontractor)
      )
      maybeRow shouldBe defined

      val row =
        maybeRow.value

      val expectedKeyText = messages("uniqueTaxpayerReferenceYesNo.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      val expectedValue = messages("site.yes")
      row.value.content.asHtml.toString should include(expectedValue)

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       =
        controllers.amend.routes.AmendIndividualRemoveDetailYesNoController
          .onPageLoadWithId(flowId, AmendIndividualRemoveDetail.Utr.key)
          .url
      val expectedHiddenText = messages("uniqueTaxpayerReferenceYesNo.change.hidden")

      changeAction.content.asHtml.toString    should include(expectedChangeText)
      changeAction.href                     shouldBe expectedHref
      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return a SummaryListRow with 'No' when the answer is false" in {
      val answers = UserAnswers("test-id")
        .set(UniqueTaxpayerReferenceYesNoPage(id, AddSubcontractor), false)
        .success
        .value

      val maybeRow: Option[SummaryListRow] =
        UniqueTaxpayerReferenceYesNoSummary.row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor))
      maybeRow shouldBe defined

      val row           = maybeRow.value
      val expectedValue = messages("site.no")
      row.value.content.asHtml.toString should include(expectedValue)
    }

    "must return None when the answer does not exist" in {
      val answers = UserAnswers("test-id")
      UniqueTaxpayerReferenceYesNoSummary.row(
        answers,
        subJourneyId = Some(id),
        namespace = Some(AddSubcontractor)
      ) shouldBe None
    }
  }

  "ViewOnly - UniqueTaxpayerReferenceYesNoSummary.row" - {

    "must return a SummaryListRow with 'Yes' when utrYesNo is true" in {

      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set.empty,
          tradingName = None,
          subcontractorName = None,
          addressYesNo = None,
          address = None,
          individualContactMethodsYesNo = None,
          individualContactMethod = Set.empty,
          email = None,
          phone = None,
          mobile = None,
          utrYesNo = Some(true),
          utr = Some("1234567890"),
          ninoYesNo = None,
          nino = None,
          worksReferenceYesNo = None,
          worksReference = None,
          verificationNumber = None
        )

      val maybeRow =
        UniqueTaxpayerReferenceYesNoSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      row.key.content.asHtml.toString should include(
        messages("uniqueTaxpayerReferenceYesNo.checkYourAnswersLabel")
      )

      row.value.content.asHtml.toString should include(
        messages("site.yes")
      )

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }

    "must return a SummaryListRow with 'No' when utrYesNo is false" in {

      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set.empty,
          tradingName = None,
          subcontractorName = None,
          addressYesNo = None,
          address = None,
          individualContactMethodsYesNo = None,
          individualContactMethod = Set.empty,
          email = None,
          phone = None,
          mobile = None,
          utrYesNo = Some(false),
          utr = None,
          ninoYesNo = None,
          nino = None,
          worksReferenceYesNo = None,
          worksReference = None,
          verificationNumber = None
        )

      val maybeRow =
        UniqueTaxpayerReferenceYesNoSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      row.value.content.asHtml.toString should include(
        messages("site.no")
      )

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }

    "must return None when utrYesNo is not set" in {

      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set.empty,
          tradingName = None,
          subcontractorName = None,
          addressYesNo = None,
          address = None,
          individualContactMethodsYesNo = None,
          individualContactMethod = Set.empty,
          email = None,
          phone = None,
          mobile = None,
          utrYesNo = None,
          utr = None,
          ninoYesNo = None,
          nino = None,
          worksReferenceYesNo = None,
          worksReference = None,
          verificationNumber = None
        )

      UniqueTaxpayerReferenceYesNoSummary.row(answers) shouldBe None
    }
  }
}
