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

package viewmodels.checkAnswers.add

import controllers.add.routes
import helpers.CyaEncodingSpecHelper
import models.JourneyNamespace.AddSubcontractor
import models.info.IndividualAnswers
import models.{AmendMode, CheckMode, UserAnswers}
import org.scalatest.OptionValues.convertOptionToValuable
import org.scalatest.TryValues.convertTryToSuccessOrFailure
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.should.Matchers
import pages.add.IndividualPhoneNumberPage
import play.api.i18n.Messages
import play.api.test.Helpers.stubMessages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.*

import java.util.UUID

class IndividualPhoneNumberSummarySpec extends AnyFreeSpec with Matchers with CyaEncodingSpecHelper {
  implicit val messages: Messages = stubMessages()

  "IndividualPhoneNumberSummary.row" - {

    "must return a Summary List Row when the answer exists" in {
      val answers =
        UserAnswers("test-id")
          .set(IndividualPhoneNumberPage, "0987456231")
          .success
          .value

      val maybeRow = IndividualPhoneNumberSummary.row(answers)
      maybeRow shouldBe defined

      val row = maybeRow.value

      val expectedKeyText = messages("individualPhoneNumber.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      row.value.content.asHtml.toString should include("0987456231")

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       = routes.IndividualPhoneNumberController.onPageLoad(CheckMode).url
      val expectedHiddenText = messages("individualPhoneNumber.change.hidden")

      changeAction.content.asHtml.toString should include(expectedChangeText)
      changeAction.href                  shouldBe expectedHref

      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return a Summary List Row when the answer exists in AmendMode" in {
      val answers =
        UserAnswers("test-id")
          .set(IndividualPhoneNumberPage, "0987456231")
          .success
          .value

      val maybeRow = IndividualPhoneNumberSummary.row(answers, AmendMode)
      maybeRow shouldBe defined

      val row = maybeRow.value

      val expectedKeyText = messages("individualPhoneNumber.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      row.value.content.asHtml.toString should include("0987456231")

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       = routes.IndividualPhoneNumberController.onPageLoad(AmendMode).url
      val expectedHiddenText = messages("individualPhoneNumber.change.hidden")

      changeAction.content.asHtml.toString should include(expectedChangeText)
      changeAction.href                  shouldBe expectedHref

      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return None when the answer does not exist" in {
      val answers = UserAnswers("test-id")
      IndividualPhoneNumberSummary.row(answers) shouldBe None
    }

    "must HTML-escape special characters correctly (single encoding only)" in {

      val phone = "020 7946 0958 & ext'78"

      val answers =
        UserAnswers("id")
          .set(IndividualPhoneNumberPage, phone)
          .success
          .value

      val row = IndividualPhoneNumberSummary.row(answers).value

      val html = extractHtml(row)

      assertEscaped(html, "020 7946 0958 &amp; ext&#x27;78")
      assertNoDoubleEncoding(html)
    }
  }

  "IndividualPhoneNumberSummary.row with id" - {
    val flowId = UUID.randomUUID()
    val id     = flowId.toString

    "must return a Summary List Row when the answer exists" in {
      val answers =
        UserAnswers("test-id")
          .set(IndividualPhoneNumberPage(id, AddSubcontractor), "0987456231")
          .success
          .value

      val maybeRow =
        IndividualPhoneNumberSummary.row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor))
      maybeRow shouldBe defined

      val row = maybeRow.value

      val expectedKeyText = messages("individualPhoneNumber.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      row.value.content.asHtml.toString should include("0987456231")

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       =
        routes.IndividualPhoneNumberController.onPageLoadWithId(flowId, CheckMode).url
      val expectedHiddenText = messages("individualPhoneNumber.change.hidden")

      changeAction.content.asHtml.toString should include(expectedChangeText)
      changeAction.href                  shouldBe expectedHref

      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return a Summary List Row when the answer exists in AmendMode" in {
      val answers =
        UserAnswers("test-id")
          .set(IndividualPhoneNumberPage(id, AddSubcontractor), "0987456231")
          .success
          .value

      val maybeRow = IndividualPhoneNumberSummary.row(
        answers,
        AmendMode,
        subJourneyId = Some(id),
        namespace = Some(AddSubcontractor)
      )
      maybeRow shouldBe defined

      val row = maybeRow.value

      val expectedKeyText = messages("individualPhoneNumber.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      row.value.content.asHtml.toString should include("0987456231")

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       =
        routes.IndividualPhoneNumberController.onPageLoadWithId(flowId, AmendMode).url
      val expectedHiddenText = messages("individualPhoneNumber.change.hidden")

      changeAction.content.asHtml.toString should include(expectedChangeText)
      changeAction.href                  shouldBe expectedHref

      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must return None when the answer does not exist" in {
      val answers = UserAnswers("test-id")
      IndividualPhoneNumberSummary.row(
        answers,
        subJourneyId = Some(id),
        namespace = Some(AddSubcontractor)
      ) shouldBe None
    }

    "must HTML-escape special characters correctly (single encoding only)" in {

      val phone = "020 7946 0958 & ext'78"

      val answers =
        UserAnswers("id")
          .set(IndividualPhoneNumberPage(id, AddSubcontractor), phone)
          .success
          .value

      val row =
        IndividualPhoneNumberSummary.row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor)).value

      val html = extractHtml(row)

      assertEscaped(html, "020 7946 0958 &amp; ext&#x27;78")
      assertNoDoubleEncoding(html)
    }
  }

  "ViewOnly - IndividualPhoneNumberSummary.row" - {

    "must return a SummaryListRow when phone number exists" in {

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
          phone = Some("0987456231"),
          mobile = None,
          utrYesNo = None,
          utr = None,
          ninoYesNo = None,
          nino = None,
          worksReferenceYesNo = None,
          worksReference = None,
          verificationNumber = None
        )

      val maybeRow =
        IndividualPhoneNumberSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      val expectedKeyText =
        messages("individualPhoneNumber.checkYourAnswersLabel")

      row.key.content.asHtml.toString should include(expectedKeyText)

      row.value.content.asHtml.toString should include("0987456231")

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }

    "must return None when phone number does not exist" in {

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

      IndividualPhoneNumberSummary.row(answers) shouldBe None
    }

    "must HTML-escape special characters correctly" in {

      val phone = "020 7946 0958 & ext'78"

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
          phone = Some(phone),
          mobile = None,
          utrYesNo = None,
          utr = None,
          ninoYesNo = None,
          nino = None,
          worksReferenceYesNo = None,
          worksReference = None,
          verificationNumber = None
        )

      val maybeRow =
        IndividualPhoneNumberSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      val html = extractHtml(row)

      assertEscaped(html, "020 7946 0958 &amp; ext&#x27;78")
      assertNoDoubleEncoding(html)

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }
  }
}
