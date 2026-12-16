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

package viewmodels.checkAnswers.contractordetails

import models.{CheckMode, Scheme, UserAnswers}
import org.scalatest.OptionValues.convertOptionToValuable
import org.scalatest.TryValues.convertTryToSuccessOrFailure
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatest.matchers.should.Matchers.{should, shouldBe}
import pages.contractordetails.{AddEmailAddressYesNoPage, ContractorSchemePage}
import play.api.i18n.Messages
import play.api.test.Helpers.stubMessages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow

class AddEmailAddressYesNoSummarySpec extends AnyFreeSpec with Matchers {

  implicit val messages: Messages = stubMessages()

  private val answersWithExistingUtr = UserAnswers("test-id")
    .set(
      ContractorSchemePage,
      Scheme(
        schemeId = 1,
        instanceId = "cisId",
        accountsOfficeReference = "123 PA 87654321",
        taxOfficeNumber = "123",
        taxOfficeReference = "45678",
        utr = Some("1234567890")
      )
    )
    .success
    .value

  "AddEmailAddressYesNoSummary.row" - {

    "must return a SummaryListRow with 'Yes' when the answer is true" in {
      val answers = UserAnswers("test-id")
        .set(AddEmailAddressYesNoPage, true)
        .success
        .value

      val maybeRow: Option[SummaryListRow] = AddEmailAddressYesNoSummary.row(answers)
      maybeRow shouldBe defined

      val row =
        maybeRow.value

      val expectedKeyText = messages("contractordetails.addEmailAddressYesNo.checkYourAnswersLabel")
      row.key.content.asHtml.toString should include(expectedKeyText)

      val expectedValue = messages("site.yes")
      row.value.content.asHtml.toString should include(expectedValue)

      row.actions shouldBe defined
      val actions = row.actions.value.items
      actions should have size 1

      val changeAction       = actions.head
      val expectedChangeText = messages("site.change")
      val expectedHref       = controllers.contractordetails.routes.AddEmailAddressYesNoController.onPageLoad(CheckMode).url
      val expectedHiddenText = messages("contractordetails.addEmailAddressYesNo.change.hidden")

      changeAction.content.asHtml.toString    should include(expectedChangeText)
      changeAction.href                     shouldBe expectedHref
      changeAction.visuallyHiddenText.value shouldBe expectedHiddenText
    }

    "must link Change to the flow-scoped add page when a flow id is supplied and no UTR exists" in {
      val flowId  = java.util.UUID.randomUUID()
      val answers = UserAnswers("test-id")
        .set(pages.contractordetails.AddEmailAddressYesNoPage(flowId.toString), false)
        .success
        .value

      val row = AddEmailAddressYesNoSummary.row(answers, id = Some(flowId.toString)).value
      row.actions.value.items.head.href shouldBe
        controllers.contractordetails.routes.AddEmailAddressYesNoController
          .onPageLoadWithId(flowId, models.CheckMode)
          .url
    }

    "must link Change to the flow-scoped remove page when a flow id is supplied and a UTR exists" in {
      val flowId  = java.util.UUID.randomUUID()
      val scheme  = models.Scheme(
        schemeId = 1,
        instanceId = "cisId",
        accountsOfficeReference = "123 PA 87654321",
        taxOfficeNumber = "123",
        taxOfficeReference = "45678",
        utr = Some("1234567890")
      )
      val answers = UserAnswers("test-id")
        .set(pages.contractordetails.ContractorSchemePage(flowId.toString), scheme)
        .success
        .value
        .set(pages.contractordetails.AddEmailAddressYesNoPage(flowId.toString), true)
        .success
        .value

      val row = AddEmailAddressYesNoSummary.row(answers, id = Some(flowId.toString)).value
      row.actions.value.items.head.href shouldBe
        controllers.contractordetails.routes.RemoveDetailYesNoController.onPageLoadWithId(flowId, "email-address").url
    }
  }

  "must return a SummaryListRow with 'No' when the answer is false" in {
    val answers = UserAnswers("test-id")
      .set(AddEmailAddressYesNoPage, false)
      .success
      .value

    val maybeRow: Option[SummaryListRow] = AddEmailAddressYesNoSummary.row(answers)
    maybeRow shouldBe defined

    val row           = maybeRow.value
    val expectedValue = messages("site.no")
    row.value.content.asHtml.toString should include(expectedValue)
  }

  "must return None when the answer does not exist" in {
    val answers = UserAnswers("test-id")
    AddEmailAddressYesNoSummary.row(answers) shouldBe None
  }

  "must link Change to the remove email address page when a scheme UTR already exists and the answer is Yes" in {
    val answers = answersWithExistingUtr
      .set(AddEmailAddressYesNoPage, true)
      .success
      .value

    val row = AddEmailAddressYesNoSummary.row(answers).value
    row.actions.value.items.head.href shouldBe
      controllers.contractordetails.routes.RemoveDetailYesNoController.onPageLoad("email-address").url
  }

  "must link Change to the add email address page when a scheme UTR already exists and the answer is No" in {
    val answers = answersWithExistingUtr
      .set(AddEmailAddressYesNoPage, false)
      .success
      .value

    val row = AddEmailAddressYesNoSummary.row(answers).value
    row.actions.value.items.head.href shouldBe
      controllers.contractordetails.routes.AddEmailAddressYesNoController.onPageLoad(CheckMode).url
  }
}
