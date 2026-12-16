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
import models.amend.AmendIndividualRemoveDetail
import models.info.IndividualAnswers
import models.{AmendMode, CheckMode, UserAnswers}
import org.scalatest.OptionValues.convertOptionToValuable
import org.scalatest.TryValues.convertTryToSuccessOrFailure
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.should.Matchers
import pages.add.AddIndividualContactMethodsYesNoPage
import models.JourneyNamespace.AmendSubcontractor
import play.api.i18n.Messages
import play.api.test.Helpers.stubMessages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.*
import java.util.UUID

class AddIndividualContactMethodsYesNoSummarySpec extends AnyFreeSpec with Matchers {

  implicit val messages: Messages = stubMessages()

  "AddIndividualContactMethodsYesNoSummary.row" - {

    "must return a SummaryListRow with 'Yes' when the answer is true" in {
      val answers = UserAnswers("test-id")
        .set(AddIndividualContactMethodsYesNoPage, true)
        .success
        .value

      val maybeRow: Option[SummaryListRow] = AddIndividualContactMethodsYesNoSummary.row(answers)
      maybeRow shouldBe defined

      val row =
        maybeRow.value

      val expectedKeyText = messages("addIndividualContactMethodsYesNo.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      val expectedValue = messages("site.yes")
      row.value.content.asHtml.toString should include(expectedValue)

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       = routes.AddIndividualContactMethodsYesNoController.onPageLoad(CheckMode).url
      val expectedHiddenText = messages("addIndividualContactMethodsYesNo.change.hidden")

      changeAction.content.asHtml.toString    should include(expectedChangeText)
      changeAction.href                     shouldBe expectedHref
      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
      changeAction.attributes                 should contain("id" -> "add-individual-contact-details")
    }

    "must return a SummaryListRow with 'Yes' when the answer is true in AmendMode" in {
      val answers = UserAnswers("test-id")
        .set(AddIndividualContactMethodsYesNoPage, true)
        .success
        .value

      val maybeRow: Option[SummaryListRow] = AddIndividualContactMethodsYesNoSummary.row(answers, AmendMode)
      maybeRow shouldBe defined

      val row =
        maybeRow.value

      val expectedKeyText = messages("addIndividualContactMethodsYesNo.checkYourAnswersLabel")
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
          .onPageLoad(AmendIndividualRemoveDetail.ContactDetails.key)
          .url
      val expectedHiddenText = messages("addIndividualContactMethodsYesNo.change.hidden")

      changeAction.content.asHtml.toString    should include(expectedChangeText)
      changeAction.href                     shouldBe expectedHref
      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
      changeAction.attributes                 should contain("id" -> "add-individual-contact-details")
    }

    "must return a SummaryListRow with 'No' when the answer is false" in {
      val answers = UserAnswers("test-id")
        .set(AddIndividualContactMethodsYesNoPage, false)
        .success
        .value

      val maybeRow: Option[SummaryListRow] = AddIndividualContactMethodsYesNoSummary.row(answers)
      maybeRow shouldBe defined

      val row           = maybeRow.value
      val expectedValue = messages("site.no")
      row.value.content.asHtml.toString should include(expectedValue)
    }

    "must return None when the answer does not exist" in {
      val answers = UserAnswers("test-id")
      AddIndividualContactMethodsYesNoSummary.row(answers) shouldBe None
    }
  }

  "AddIndividualContactMethodsYesNoSummary.row with id" - {
    val flowId = UUID.randomUUID()
    val id     = flowId.toString

    "must return a SummaryListRow with 'Yes' when the answer is true" in {
      val answers = UserAnswers("test-id")
        .set(AddIndividualContactMethodsYesNoPage(id, AmendSubcontractor), true)
        .success
        .value

      val maybeRow: Option[SummaryListRow] = AddIndividualContactMethodsYesNoSummary.row(
        answers,
        subJourneyId = Some(id),
        namespace = Some(AmendSubcontractor)
      )
      maybeRow shouldBe defined

      val row =
        maybeRow.value

      val expectedKeyText = messages("addIndividualContactMethodsYesNo.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      val expectedValue = messages("site.yes")
      row.value.content.asHtml.toString should include(expectedValue)

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       =
        routes.AddIndividualContactMethodsYesNoController.onPageLoadWithId(flowId, CheckMode).url
      val expectedHiddenText = messages("addIndividualContactMethodsYesNo.change.hidden")

      changeAction.content.asHtml.toString    should include(expectedChangeText)
      changeAction.href                     shouldBe expectedHref
      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
      changeAction.attributes                 should contain("id" -> "add-individual-contact-details")
    }

    "must return a SummaryListRow with 'Yes' when the answer is true in AmendMode" in {
      val answers = UserAnswers("test-id")
        .set(AddIndividualContactMethodsYesNoPage(id, AmendSubcontractor), true)
        .success
        .value

      val maybeRow: Option[SummaryListRow] = AddIndividualContactMethodsYesNoSummary.row(
        answers,
        AmendMode,
        subJourneyId = Some(id),
        namespace = Some(AmendSubcontractor)
      )
      maybeRow shouldBe defined

      val row =
        maybeRow.value

      val expectedKeyText = messages("addIndividualContactMethodsYesNo.checkYourAnswersLabel")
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
          .onPageLoadWithId(flowId, AmendIndividualRemoveDetail.ContactDetails.key)
          .url
      val expectedHiddenText = messages("addIndividualContactMethodsYesNo.change.hidden")

      changeAction.content.asHtml.toString    should include(expectedChangeText)
      changeAction.href                     shouldBe expectedHref
      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
      changeAction.attributes                 should contain("id" -> "add-individual-contact-details")
    }

    "must return a SummaryListRow with 'No' when the answer is false" in {
      val answers = UserAnswers("test-id")
        .set(AddIndividualContactMethodsYesNoPage(id, AmendSubcontractor), false)
        .success
        .value

      val maybeRow: Option[SummaryListRow] = AddIndividualContactMethodsYesNoSummary.row(
        answers,
        subJourneyId = Some(id),
        namespace = Some(AmendSubcontractor)
      )
      maybeRow shouldBe defined

      val row           = maybeRow.value
      val expectedValue = messages("site.no")
      row.value.content.asHtml.toString should include(expectedValue)
    }

    "must return None when the answer does not exist" in {
      val answers = UserAnswers("test-id")
      AddIndividualContactMethodsYesNoSummary.row(
        answers,
        subJourneyId = Some(id),
        namespace = Some(AmendSubcontractor)
      ) shouldBe None
    }
  }

  "ViewOnly - AddIndividualContactMethodsYesNoSummary.row" - {

    def viewOnlyAnswers(
      contactMethodsYesNo: Option[Boolean]
    ): IndividualAnswers =
      IndividualAnswers(
        subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
        showVerificationDetails = false,
        individualNamesOptions = Set.empty,
        tradingName = None,
        subcontractorName = None,
        addressYesNo = None,
        address = None,
        individualContactMethodsYesNo = contactMethodsYesNo,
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

    "must return a SummaryListRow with 'Yes' for ViewOnlyIndividualAnswers" in {

      val answers = viewOnlyAnswers(Some(true))

      val maybeRow =
        AddIndividualContactMethodsYesNoSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      row.key.content.asHtml.toString should include(
        messages("addIndividualContactMethodsYesNo.checkYourAnswersLabel")
      )

      row.value.content.asHtml.toString should include(
        messages("site.yes")
      )

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }

    "must return a SummaryListRow with 'No' for ViewOnlyIndividualAnswers" in {

      val answers = viewOnlyAnswers(Some(false))

      val maybeRow =
        AddIndividualContactMethodsYesNoSummary.row(answers)

      maybeRow shouldBe defined

      val row = maybeRow.value

      row.value.content.asHtml.toString should include(
        messages("site.no")
      )

      row.actions             shouldBe defined
      row.actions.value.items shouldBe empty
    }

    "must return None when individualContactMethodsYesNo is missing in ViewOnlyIndividualAnswers" in {

      val answers = viewOnlyAnswers(None)

      AddIndividualContactMethodsYesNoSummary.row(answers) shouldBe None
    }
  }

}
