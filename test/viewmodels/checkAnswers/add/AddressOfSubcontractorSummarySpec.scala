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
import models.address.{Address, Country}
import models.info.IndividualAnswers
import models.{AmendMode, NormalMode, UserAnswers}
import org.scalatest.OptionValues.convertOptionToValuable
import org.scalatest.TryValues.convertTryToSuccessOrFailure
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers
import pages.add.AddressOfSubcontractorPage
import models.JourneyNamespace.AddSubcontractor
import play.api.i18n.Messages
import play.api.test.Helpers.stubMessages
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.HtmlContent

import java.util.UUID

class AddressOfSubcontractorSummarySpec extends AnyWordSpec with Matchers with CyaEncodingSpecHelper {

  implicit val messages: Messages = stubMessages()

  "AddressOfSubcontractorSummary.row" should {

    "return a SummaryListRow when AddressOfSubcontractorPage has an answer" in {

      val address = Address(
        addressLine1 = "10 Downing Street",
        addressLine2 = Some("Westminster"),
        addressLine3 = Some("London"),
        addressLine4 = Some("Greater London"),
        postcode = Some("SW1A 2AA"),
        country = Some(Country(Some("GB"), Some("United Kingdom")))
      )

      val userAnswers =
        UserAnswers("id")
          .set(AddressOfSubcontractorPage, address)
          .success
          .value

      val result = AddressOfSubcontractorSummary.row(userAnswers)

      result shouldBe defined

      val row = result.value

      row.key.content.asHtml.toString should include(
        messages("addressOfSubcontractor.checkYourAnswersLabel")
      )

      row.value.content shouldBe HtmlContent(
        "10 Downing Street<br/>" +
          "Westminster<br/>" +
          "London<br/>" +
          "Greater London<br/>" +
          "SW1A 2AA<br/>" +
          "United Kingdom"
      )

      val action = row.actions.value.items.head

      action.href shouldBe
        routes.AddressOfSubcontractorController
          .redirectToAddressLookup(NormalMode, Some("change"))
          .url

      action.visuallyHiddenText.value shouldBe
        messages("addressOfSubcontractor.change.hidden")

      action.attributes should contain("id" -> "address-of-subcontractor")
    }

    "return a SummaryListRow when AddressOfSubcontractorPage has an answer in Amend journey" in {

      val address = Address(
        addressLine1 = "10 Downing Street",
        addressLine2 = Some("Westminster"),
        addressLine3 = Some("London"),
        addressLine4 = Some("Greater London"),
        postcode = Some("SW1A 2AA"),
        country = Some(Country(Some("GB"), Some("United Kingdom")))
      )

      val userAnswers =
        UserAnswers("id")
          .set(AddressOfSubcontractorPage, address)
          .success
          .value

      val result = AddressOfSubcontractorSummary.row(userAnswers, AmendMode)

      result shouldBe defined

      val row = result.value

      row.key.content.asHtml.toString should include(
        messages("addressOfSubcontractor.checkYourAnswersLabel")
      )

      row.value.content shouldBe HtmlContent(
        "10 Downing Street<br/>" +
          "Westminster<br/>" +
          "London<br/>" +
          "Greater London<br/>" +
          "SW1A 2AA<br/>" +
          "United Kingdom"
      )

      val action = row.actions.value.items.head

      action.href shouldBe
        routes.AddressOfSubcontractorController
          .redirectToAmendAddressLookup()
          .url

      action.visuallyHiddenText.value shouldBe
        messages("addressOfSubcontractor.change.hidden")

      action.attributes should contain("id" -> "address-of-subcontractor")
    }

    "return None when AddressOfSubcontractorPage has no answer" in {

      val userAnswers = UserAnswers("id")

      AddressOfSubcontractorSummary.row(userAnswers) shouldBe None
    }

    "render the address without a country line when country is None" in {

      val address = Address(
        addressLine1 = "10 Downing Street",
        addressLine2 = Some("Westminster"),
        addressLine3 = Some("London"),
        addressLine4 = None,
        postcode = Some("SW1A 2AA"),
        country = None
      )

      val userAnswers =
        UserAnswers("id")
          .set(AddressOfSubcontractorPage, address)
          .success
          .value

      val row = AddressOfSubcontractorSummary.row(userAnswers).value

      row.value.content shouldBe HtmlContent(
        "10 Downing Street<br/>" +
          "Westminster<br/>" +
          "London<br/>" +
          "SW1A 2AA"
      )
    }

    "render the address without a country line when the country name is None" in {

      val address = Address(
        addressLine1 = "10 Downing Street",
        addressLine2 = None,
        addressLine3 = None,
        addressLine4 = None,
        postcode = Some("SW1A 2AA"),
        country = Some(Country(code = Some("GB"), name = None))
      )

      val userAnswers =
        UserAnswers("id")
          .set(AddressOfSubcontractorPage, address)
          .success
          .value

      val row = AddressOfSubcontractorSummary.row(userAnswers).value

      row.value.content shouldBe HtmlContent(
        "10 Downing Street<br/>" +
          "SW1A 2AA"
      )
    }

    "must render address safely without double encoding and preserve line breaks" in {

      val address = Address(
        addressLine1 = "10 O'Reilly & Co",
        addressLine2 = Some("Building & Sons"),
        addressLine3 = Some("Main Street"),
        addressLine4 = Some("London"),
        postcode = Some("AB1 2CD"),
        country = Some(Country(Some("GB"), Some("UK")))
      )

      val answers =
        UserAnswers("id")
          .set(AddressOfSubcontractorPage, address)
          .success
          .value

      val row = AddressOfSubcontractorSummary.row(answers).value

      val html = extractHtml(row)

      assertRaw(html, "10 O&#x27;Reilly &amp; Co")
      assertRaw(html, "Building &amp; Sons")

      assertHasBreaks(html)

      assertNoDoubleEncoding(html)
    }
  }

  "AddressOfSubcontractorSummary.row with id" should {
    val flowId = UUID.randomUUID()
    val id     = flowId.toString

    "return a SummaryListRow when AddressOfSubcontractorPage has an answer" in {

      val address = Address(
        addressLine1 = "10 Downing Street",
        addressLine2 = Some("Westminster"),
        addressLine3 = Some("London"),
        addressLine4 = Some("Greater London"),
        postcode = Some("SW1A 2AA"),
        country = Some(Country(Some("GB"), Some("United Kingdom")))
      )

      val userAnswers =
        UserAnswers("id")
          .set(AddressOfSubcontractorPage(id, AddSubcontractor), address)
          .success
          .value

      val result =
        AddressOfSubcontractorSummary.row(userAnswers, subJourneyId = Some(id), namespace = Some(AddSubcontractor))

      result shouldBe defined

      val row = result.value

      row.key.content.asHtml.toString should include(
        messages("addressOfSubcontractor.checkYourAnswersLabel")
      )

      row.value.content shouldBe HtmlContent(
        "10 Downing Street<br/>" +
          "Westminster<br/>" +
          "London<br/>" +
          "Greater London<br/>" +
          "SW1A 2AA<br/>" +
          "United Kingdom"
      )

      val action = row.actions.value.items.head

      action.href shouldBe
        routes.AddressOfSubcontractorController
          .redirectToAddressLookupWithId(flowId, NormalMode, Some("change"))
          .url

      action.visuallyHiddenText.value shouldBe
        messages("addressOfSubcontractor.change.hidden")

      action.attributes should contain("id" -> "address-of-subcontractor")
    }

    "return a SummaryListRow when AddressOfSubcontractorPage has an answer in Amend journey" in {

      val address = Address(
        addressLine1 = "10 Downing Street",
        addressLine2 = Some("Westminster"),
        addressLine3 = Some("London"),
        addressLine4 = Some("Greater London"),
        postcode = Some("SW1A 2AA"),
        country = Some(Country(Some("GB"), Some("United Kingdom")))
      )

      val userAnswers =
        UserAnswers("id")
          .set(AddressOfSubcontractorPage(id, AddSubcontractor), address)
          .success
          .value

      val result = AddressOfSubcontractorSummary.row(
        userAnswers,
        AmendMode,
        subJourneyId = Some(id),
        namespace = Some(AddSubcontractor)
      )

      result shouldBe defined

      val row = result.value

      row.key.content.asHtml.toString should include(
        messages("addressOfSubcontractor.checkYourAnswersLabel")
      )

      row.value.content shouldBe HtmlContent(
        "10 Downing Street<br/>" +
          "Westminster<br/>" +
          "London<br/>" +
          "Greater London<br/>" +
          "SW1A 2AA<br/>" +
          "United Kingdom"
      )

      val action = row.actions.value.items.head

      action.href shouldBe
        routes.AddressOfSubcontractorController.redirectToAmendAddressLookupWithId(flowId).url

      action.visuallyHiddenText.value shouldBe
        messages("addressOfSubcontractor.change.hidden")

      action.attributes should contain("id" -> "address-of-subcontractor")
    }

    "return None when AddressOfSubcontractorPage has no answer" in {

      val userAnswers = UserAnswers("id")

      AddressOfSubcontractorSummary.row(
        userAnswers,
        subJourneyId = Some(id),
        namespace = Some(AddSubcontractor)
      ) shouldBe None
    }

    "render the address without a country line when country is None" in {

      val address = Address(
        addressLine1 = "10 Downing Street",
        addressLine2 = Some("Westminster"),
        addressLine3 = Some("London"),
        addressLine4 = None,
        postcode = Some("SW1A 2AA"),
        country = None
      )

      val userAnswers =
        UserAnswers("id")
          .set(AddressOfSubcontractorPage(id, AddSubcontractor), address)
          .success
          .value

      val row = AddressOfSubcontractorSummary
        .row(userAnswers, subJourneyId = Some(id), namespace = Some(AddSubcontractor))
        .value

      row.value.content shouldBe HtmlContent(
        "10 Downing Street<br/>" +
          "Westminster<br/>" +
          "London<br/>" +
          "SW1A 2AA"
      )
    }

    "render the address without a country line when the country name is None" in {

      val address = Address(
        addressLine1 = "10 Downing Street",
        addressLine2 = None,
        addressLine3 = None,
        addressLine4 = None,
        postcode = Some("SW1A 2AA"),
        country = Some(Country(code = Some("GB"), name = None))
      )

      val userAnswers =
        UserAnswers("id")
          .set(AddressOfSubcontractorPage(id, AddSubcontractor), address)
          .success
          .value

      val row = AddressOfSubcontractorSummary
        .row(userAnswers, subJourneyId = Some(id), namespace = Some(AddSubcontractor))
        .value

      row.value.content shouldBe HtmlContent(
        "10 Downing Street<br/>" +
          "SW1A 2AA"
      )
    }

    "must render address safely without double encoding and preserve line breaks" in {

      val address = Address(
        addressLine1 = "10 O'Reilly & Co",
        addressLine2 = Some("Building & Sons"),
        addressLine3 = Some("Main Street"),
        addressLine4 = Some("London"),
        postcode = Some("AB1 2CD"),
        country = Some(Country(Some("GB"), Some("UK")))
      )

      val answers =
        UserAnswers("id")
          .set(AddressOfSubcontractorPage(id, AddSubcontractor), address)
          .success
          .value

      val row =
        AddressOfSubcontractorSummary.row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor)).value

      val html = extractHtml(row)

      assertRaw(html, "10 O&#x27;Reilly &amp; Co")
      assertRaw(html, "Building &amp; Sons")

      assertHasBreaks(html)

      assertNoDoubleEncoding(html)
    }
  }

  "ViewOnly - AddressOfSubcontractorSummary.row" should {

    "return a SummaryListRow when address is present" in {

      val address = Address(
        addressLine1 = "10 Downing Street",
        addressLine2 = Some("Westminster"),
        addressLine3 = Some("London"),
        addressLine4 = Some("Greater London"),
        postcode = Some("SW1A 2AA"),
        country = Some(Country(Some("GB"), Some("United Kingdom")))
      )

      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set.empty,
          tradingName = None,
          subcontractorName = None,
          addressYesNo = Some(true),
          address = Some(address),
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

      val result =
        AddressOfSubcontractorSummary.row(answers)

      result shouldBe defined

      val row = result.value

      row.key.content.asHtml.toString should include(
        messages("addressOfSubcontractor.checkYourAnswersLabel")
      )

      row.value.content shouldBe HtmlContent(
        "10 Downing Street<br/>" +
          "Westminster<br/>" +
          "London<br/>" +
          "Greater London<br/>" +
          "SW1A 2AA<br/>" +
          "United Kingdom"
      )

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }

    "return None when address is missing" in {

      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set.empty,
          tradingName = None,
          subcontractorName = None,
          addressYesNo = Some(false),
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

      AddressOfSubcontractorSummary.row(answers) shouldBe None
    }

    "render the address without a country line when country is None" in {

      val address = Address(
        addressLine1 = "10 Downing Street",
        addressLine2 = Some("Westminster"),
        addressLine3 = Some("London"),
        addressLine4 = None,
        postcode = Some("SW1A 2AA"),
        country = None
      )

      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set.empty,
          tradingName = None,
          subcontractorName = None,
          addressYesNo = Some(true),
          address = Some(address),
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
        AddressOfSubcontractorSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      row.value.content shouldBe HtmlContent(
        "10 Downing Street<br/>" +
          "Westminster<br/>" +
          "London<br/>" +
          "SW1A 2AA"
      )

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }
  }
}
