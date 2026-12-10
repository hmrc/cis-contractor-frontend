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
import models.add.SubcontractorName
import models.info.IndividualAnswers
import models.{AmendMode, CheckMode, UserAnswers}
import org.scalatest.OptionValues.convertOptionToValuable
import org.scalatest.TryValues.convertTryToSuccessOrFailure
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.should.Matchers
import pages.add.SubcontractorNamePage
import play.api.i18n.Messages
import play.api.test.Helpers.stubMessages

import java.util.UUID

class SubcontractorNameSummarySpec extends AnyFreeSpec with Matchers with CyaEncodingSpecHelper {

  implicit val messages: Messages = stubMessages()

  "SubcontractorNameSummary.row" - {

    "must return a SummaryListRow when the answer exists" in {

      val subcontractorName = SubcontractorName(
        firstName = "John",
        middleName = Some("F."),
        lastName = "Doe"
      )

      val answers =
        UserAnswers("test-id")
          .set(SubcontractorNamePage, subcontractorName)
          .success
          .value

      val row = SubcontractorNameSummary.row(answers).value

      row.key.content.asHtml.toString should include(
        messages("subcontractorName.checkYourAnswersLabel")
      )

      val expectedFullName =
        Seq(Some("John"), Some("F."), Some("Doe")).flatten.mkString(" ")

      row.value.content.asHtml.toString should include(expectedFullName)

      row.actions.value.items should have size 1

      val action = row.actions.value.items.head

      action.href shouldBe
        routes.SubcontractorNameController
          .onPageLoad(CheckMode)
          .url

      action.content.asHtml.toString should include(messages("site.change"))

      action.visuallyHiddenText.value shouldBe
        messages("subcontractorName.change.hidden")

      action.attributes should contain("id" -> "subcontractor-name")
    }

    "must return a SummaryListRow when the answer exists in AmendMode" in {

      val subcontractorName = SubcontractorName(
        firstName = "John",
        middleName = Some("F."),
        lastName = "Doe"
      )

      val answers =
        UserAnswers("test-id")
          .set(SubcontractorNamePage, subcontractorName)
          .success
          .value

      val row = SubcontractorNameSummary.row(answers, AmendMode).value

      row.key.content.asHtml.toString should include(
        messages("subcontractorName.checkYourAnswersLabel")
      )

      val expectedFullName =
        Seq(Some("John"), Some("F."), Some("Doe")).flatten.mkString(" ")

      row.value.content.asHtml.toString should include(expectedFullName)

      row.actions.value.items should have size 1

      val action = row.actions.value.items.head

      action.href shouldBe
        routes.SubcontractorNameController
          .onPageLoad(AmendMode)
          .url

      action.content.asHtml.toString should include(messages("site.change"))

      action.visuallyHiddenText.value shouldBe
        messages("subcontractorName.change.hidden")

      action.attributes should contain("id" -> "subcontractor-name")
    }

    "must return None when the answer does not exist" in {

      val answers = UserAnswers("test-id")

      SubcontractorNameSummary.row(answers) shouldBe None
    }

    "must HTML-escape special characters correctly (single encoding only)" in {

      val subcontractorName = SubcontractorName(
        firstName = "O'Reilly",
        middleName = Some("A&B"),
        lastName = "Smith & Co"
      )

      val answers =
        UserAnswers("id")
          .set(SubcontractorNamePage, subcontractorName)
          .success
          .value

      val row = SubcontractorNameSummary.row(answers).value

      val html = extractHtml(row)

      assertEscaped(html, "O&#x27;Reilly A&amp;B Smith &amp; Co")
      assertNoDoubleEncoding(html)
    }
  }

  "SubcontractorNameSummary.row with id" - {
    val flowId = UUID.randomUUID()
    val id     = flowId.toString

    "must return a SummaryListRow when the answer exists" in {

      val subcontractorName = SubcontractorName(
        firstName = "John",
        middleName = Some("F."),
        lastName = "Doe"
      )

      val answers =
        UserAnswers("test-id")
          .set(SubcontractorNamePage(id, AddSubcontractor), subcontractorName)
          .success
          .value

      val row = SubcontractorNameSummary.row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor)).value

      row.key.content.asHtml.toString should include(
        messages("subcontractorName.checkYourAnswersLabel")
      )

      val expectedFullName =
        Seq(Some("John"), Some("F."), Some("Doe")).flatten.mkString(" ")

      row.value.content.asHtml.toString should include(expectedFullName)

      row.actions.value.items should have size 1

      val action = row.actions.value.items.head

      action.href shouldBe
        routes.SubcontractorNameController
          .onPageLoadWithId(flowId, CheckMode)
          .url

      action.content.asHtml.toString should include(messages("site.change"))

      action.visuallyHiddenText.value shouldBe
        messages("subcontractorName.change.hidden")

      action.attributes should contain("id" -> "subcontractor-name")
    }

    "must return a SummaryListRow when the answer exists in AmendMode" in {

      val subcontractorName = SubcontractorName(
        firstName = "John",
        middleName = Some("F."),
        lastName = "Doe"
      )

      val answers =
        UserAnswers("test-id")
          .set(SubcontractorNamePage(id, AddSubcontractor), subcontractorName)
          .success
          .value

      val row = SubcontractorNameSummary
        .row(answers, AmendMode, subJourneyId = Some(id), namespace = Some(AddSubcontractor))
        .value

      row.key.content.asHtml.toString should include(
        messages("subcontractorName.checkYourAnswersLabel")
      )

      val expectedFullName =
        Seq(Some("John"), Some("F."), Some("Doe")).flatten.mkString(" ")

      row.value.content.asHtml.toString should include(expectedFullName)

      row.actions.value.items should have size 1

      val action = row.actions.value.items.head

      action.href shouldBe
        routes.SubcontractorNameController
          .onPageLoadWithId(flowId, AmendMode)
          .url

      action.content.asHtml.toString should include(messages("site.change"))

      action.visuallyHiddenText.value shouldBe
        messages("subcontractorName.change.hidden")

      action.attributes should contain("id" -> "subcontractor-name")
    }

    "must return None when the answer does not exist" in {

      val answers = UserAnswers("test-id")

      SubcontractorNameSummary.row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor)) shouldBe None
    }

    "must HTML-escape special characters correctly (single encoding only)" in {

      val subcontractorName = SubcontractorName(
        firstName = "O'Reilly",
        middleName = Some("A&B"),
        lastName = "Smith & Co"
      )

      val answers =
        UserAnswers("id")
          .set(SubcontractorNamePage(id, AddSubcontractor), subcontractorName)
          .success
          .value

      val row = SubcontractorNameSummary.row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor)).value

      val html = extractHtml(row)

      assertEscaped(html, "O&#x27;Reilly A&amp;B Smith &amp; Co")
      assertNoDoubleEncoding(html)
    }
  }

  "ViewOnly - SubcontractorNameSummary.row" - {

    "must return a SummaryListRow when subcontractor name exists" in {

      val subcontractorName = SubcontractorName(
        firstName = "John",
        middleName = Some("F."),
        lastName = "Doe"
      )

      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set.empty,
          tradingName = None,
          subcontractorName = Some(subcontractorName),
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

      val maybeRow =
        SubcontractorNameSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      row.key.content.asHtml.toString should include(
        messages("subcontractorName.checkYourAnswersLabel")
      )

      val expectedFullName =
        Seq(Some("John"), Some("F."), Some("Doe")).flatten.mkString(" ")

      row.value.content.asHtml.toString should include(expectedFullName)

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }

    "must return a SummaryListRow when subcontractor name has no middle name" in {

      val subcontractorName = SubcontractorName(
        firstName = "John",
        middleName = None,
        lastName = "Doe"
      )

      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set.empty,
          tradingName = None,
          subcontractorName = Some(subcontractorName),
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

      val maybeRow =
        SubcontractorNameSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      row.value.content.asHtml.toString should include("John Doe")
      row.value.content.asHtml.toString should not include "John  Doe"

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }

    "must return None when subcontractor name does not exist" in {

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

      SubcontractorNameSummary.row(answers) shouldBe None
    }

    "must HTML-escape special characters correctly" in {

      val subcontractorName = SubcontractorName(
        firstName = "O'Reilly",
        middleName = Some("A&B"),
        lastName = "Smith & Co"
      )

      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set.empty,
          tradingName = None,
          subcontractorName = Some(subcontractorName),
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

      val maybeRow =
        SubcontractorNameSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      val html = extractHtml(row)

      assertEscaped(
        html,
        "O&#x27;Reilly A&amp;B Smith &amp; Co"
      )

      assertNoDoubleEncoding(html)

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }
  }
}
