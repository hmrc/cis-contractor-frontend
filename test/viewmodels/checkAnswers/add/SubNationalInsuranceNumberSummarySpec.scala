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
import helpers.CyaEncodingSpecHelper
import models.JourneyNamespace.AddSubcontractor
import models.{AmendMode, CheckMode, UserAnswers}
import org.scalatest.OptionValues.convertOptionToValuable
import org.scalatest.TryValues.convertTryToSuccessOrFailure
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.should.Matchers
import pages.add.SubNationalInsuranceNumberPage
import play.api.i18n.Messages
import play.api.test.Helpers.stubMessages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.*
import models.info.IndividualAnswers

import java.util.UUID

class SubNationalInsuranceNumberSummarySpec extends AnyFreeSpec with Matchers with CyaEncodingSpecHelper {

  implicit val messages: Messages = stubMessages()

  "SubNationalInsuranceNumberSummary.row" - {

    "must return a SummaryListRow when the answer exists" in {
      val answers =
        UserAnswers("test-id")
          .set(SubNationalInsuranceNumberPage, "AA123456A")
          .success
          .value

      val maybeRow = SubNationalInsuranceNumberSummary.row(answers)
      maybeRow shouldBe defined

      val row = maybeRow.value

      val expectedKeyText = messages("subNationalInsuranceNumber.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      row.value.content.asHtml.toString should include("AA123456A")

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       = routes.SubNationalInsuranceNumberController.onPageLoad(CheckMode).url
      val expectedHiddenText = messages("subNationalInsuranceNumber.change.hidden")

      changeAction.content.asHtml.toString should include(expectedChangeText)
      changeAction.href                  shouldBe expectedHref

      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return a SummaryListRow when the answer exists in amend journey" in {
      val answers =
        UserAnswers("test-id")
          .set(SubNationalInsuranceNumberPage, "AA123456A")
          .success
          .value

      val maybeRow = SubNationalInsuranceNumberSummary.row(answers, AmendMode)
      maybeRow shouldBe defined

      val row = maybeRow.value

      val expectedKeyText = messages("subNationalInsuranceNumber.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      row.value.content.asHtml.toString should include("AA123456A")

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       = routes.SubNationalInsuranceNumberController.onPageLoad(AmendMode).url
      val expectedHiddenText = messages("subNationalInsuranceNumber.change.hidden")

      changeAction.content.asHtml.toString should include(expectedChangeText)
      changeAction.href                  shouldBe expectedHref

      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return None when the answer does not exist" in {
      val answers = UserAnswers("test-id")
      SubNationalInsuranceNumberSummary.row(answers) shouldBe None
    }

    "must HTML-escape special characters correctly (single encoding only)" in {

      val nino = "AB123456C & Ref'01"

      val answers =
        UserAnswers("id")
          .set(SubNationalInsuranceNumberPage, nino)
          .success
          .value

      val row = SubNationalInsuranceNumberSummary.row(answers).value

      val html = extractHtml(row)

      assertEscaped(html, "AB123456C &amp; Ref&#x27;01")
      assertNoDoubleEncoding(html)
    }
  }

  "SubNationalInsuranceNumberSummary.row with id" - {
    val flowId = UUID.randomUUID()
    val id     = flowId.toString

    "must return a SummaryListRow when the answer exists" in {
      val answers =
        UserAnswers("test-id")
          .set(SubNationalInsuranceNumberPage(id, AddSubcontractor), "AA123456A")
          .success
          .value

      val maybeRow =
        SubNationalInsuranceNumberSummary.row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor))
      maybeRow shouldBe defined

      val row = maybeRow.value

      val expectedKeyText = messages("subNationalInsuranceNumber.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      row.value.content.asHtml.toString should include("AA123456A")

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       =
        routes.SubNationalInsuranceNumberController.onPageLoadWithId(flowId, CheckMode).url
      val expectedHiddenText = messages("subNationalInsuranceNumber.change.hidden")

      changeAction.content.asHtml.toString should include(expectedChangeText)
      changeAction.href                  shouldBe expectedHref

      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return a SummaryListRow when the answer exists in amend journey" in {
      val answers =
        UserAnswers("test-id")
          .set(SubNationalInsuranceNumberPage(id, AddSubcontractor), "AA123456A")
          .success
          .value

      val maybeRow = SubNationalInsuranceNumberSummary.row(
        answers,
        AmendMode,
        subJourneyId = Some(id),
        namespace = Some(AddSubcontractor)
      )
      maybeRow shouldBe defined

      val row = maybeRow.value

      val expectedKeyText = messages("subNationalInsuranceNumber.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      row.value.content.asHtml.toString should include("AA123456A")

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       =
        routes.SubNationalInsuranceNumberController.onPageLoadWithId(flowId, AmendMode).url
      val expectedHiddenText = messages("subNationalInsuranceNumber.change.hidden")

      changeAction.content.asHtml.toString should include(expectedChangeText)
      changeAction.href                  shouldBe expectedHref

      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return None when the answer does not exist" in {
      val answers = UserAnswers("test-id")
      SubNationalInsuranceNumberSummary.row(
        answers,
        subJourneyId = Some(id),
        namespace = Some(AddSubcontractor)
      ) shouldBe None
    }

    "must HTML-escape special characters correctly (single encoding only)" in {

      val nino = "AB123456C & Ref'01"

      val answers =
        UserAnswers("id")
          .set(SubNationalInsuranceNumberPage(id, AddSubcontractor), nino)
          .success
          .value

      val row = SubNationalInsuranceNumberSummary
        .row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor))
        .value

      val html = extractHtml(row)

      assertEscaped(html, "AB123456C &amp; Ref&#x27;01")
      assertNoDoubleEncoding(html)
    }
  }

  "ViewOnly - SubNationalInsuranceNumberSummary.row" - {

    "must return a SummaryListRow when NINO exists" in {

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
          ninoYesNo = Some(true),
          nino = Some("AA123456A"),
          worksReferenceYesNo = None,
          worksReference = None,
          verificationNumber = None
        )

      val maybeRow =
        SubNationalInsuranceNumberSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      row.key.content.asHtml.toString should include(
        messages("subNationalInsuranceNumber.checkYourAnswersLabel")
      )

      row.value.content.asHtml.toString should include("AA123456A")

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }

    "must return None when NINO does not exist" in {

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

      SubNationalInsuranceNumberSummary.row(answers) shouldBe None
    }

    "must HTML-escape special characters correctly for ViewOnly NINO" in {

      val nino = "AB123456C & Ref'01"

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
          ninoYesNo = Some(true),
          nino = Some(nino),
          worksReferenceYesNo = None,
          worksReference = None,
          verificationNumber = None
        )

      val maybeRow =
        SubNationalInsuranceNumberSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      val html = extractHtml(row)

      assertEscaped(html, "AB123456C &amp; Ref&#x27;01")
      assertNoDoubleEncoding(html)

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }
  }
}
