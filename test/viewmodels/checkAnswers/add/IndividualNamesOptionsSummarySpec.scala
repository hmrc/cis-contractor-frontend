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

import base.SpecBase
import models.JourneyNamespace.AddSubcontractor
import models.add.IndividualNamesOptions
import models.{AmendMode, CheckMode, UserAnswers}
import models.info.IndividualAnswers
import org.scalatest.matchers.must.Matchers
import pages.add.IndividualNamesOptionsPage
import play.api.test.Helpers.stubMessages
import play.api.i18n.Messages

import java.util.UUID

class IndividualNamesOptionsSummarySpec extends SpecBase with Matchers {

  implicit val messages: Messages = stubMessages()

  "IndividualNamesOptionsSummary.row" - {

    "must return a row with multiple selected options" in {

      val answers: UserAnswers =
        UserAnswers("test-id")
          .set(
            IndividualNamesOptionsPage,
            Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
          )
          .success
          .value

      val result = IndividualNamesOptionsSummary.row(answers)

      result mustBe defined

      val row = result.value

      row.key.content.asHtml.toString must include(messages("individualNamesOptions.checkYourAnswersLabel"))

      val valueHtml = row.value.content.asHtml.toString

      valueHtml must include(messages("individualNamesOptions.subcontractorName"))
      valueHtml must include(messages("individualNamesOptions.tradingName"))
      valueHtml must not include "<br>"
      valueHtml must include("govuk-list--bullet")

      row.actions mustBe defined

      val actions = row.actions.value.items
      actions must have size 1

      val action = actions.head

      action.href mustBe controllers.add.routes.IndividualNamesOptionsController
        .onPageLoad(CheckMode)
        .url

      action.content.asHtml.toString must include(messages("site.change"))

      action.visuallyHiddenText mustBe Some(
        messages("individualNamesOptions.change.hidden")
      )

      action.attributes must contain("id" -> "individual-names-options")
    }

    "must return a row with multiple selected options in amend journey" in {

      val answers: UserAnswers =
        UserAnswers("test-id")
          .set(
            IndividualNamesOptionsPage,
            Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
          )
          .success
          .value

      val result = IndividualNamesOptionsSummary.row(answers, AmendMode)

      result mustBe defined

      val row = result.value

      row.key.content.asHtml.toString must include(messages("individualNamesOptions.checkYourAnswersLabel"))

      val valueHtml = row.value.content.asHtml.toString

      valueHtml must include(messages("individualNamesOptions.subcontractorName"))
      valueHtml must include(messages("individualNamesOptions.tradingName"))
      valueHtml must not include "<br>"
      valueHtml must include("govuk-list--bullet")

      row.actions mustBe defined

      val actions = row.actions.value.items
      actions must have size 1

      val action = actions.head

      action.href mustBe controllers.add.routes.IndividualNamesOptionsController
        .onPageLoad(AmendMode)
        .url

      action.content.asHtml.toString must include(messages("site.change"))

      action.visuallyHiddenText mustBe Some(
        messages("individualNamesOptions.change.hidden")
      )

      action.attributes must contain("id" -> "individual-names-options")
    }

    "must return a row with a single selected option" in {

      val answers: UserAnswers =
        emptyUserAnswers
          .set(IndividualNamesOptionsPage, Set(IndividualNamesOptions.SubcontractorName))
          .success
          .value

      val result = IndividualNamesOptionsSummary.row(answers)

      result mustBe defined

      val valueHtml = result.value.value.content.asHtml.toString

      valueHtml must include(messages("individualNamesOptions.subcontractorName"))
      valueHtml must not include "<br>"
      valueHtml must not include "govuk-list--bullet"
    }

    "must return a row with a single selected option in amend journey" in {

      val answers: UserAnswers =
        emptyUserAnswers
          .set(IndividualNamesOptionsPage, Set(IndividualNamesOptions.SubcontractorName))
          .success
          .value

      val result = IndividualNamesOptionsSummary.row(answers, AmendMode)

      result mustBe defined

      val valueHtml = result.value.value.content.asHtml.toString

      valueHtml must include(messages("individualNamesOptions.subcontractorName"))
      valueHtml must not include "<br>"
      valueHtml must not include "govuk-list--bullet"
    }
  }

  "IndividualNamesOptionsSummary.row with id" - {
    val flowId = UUID.randomUUID()
    val id     = flowId.toString

    "must return a row with multiple selected options" in {

      val answers: UserAnswers =
        UserAnswers("test-id")
          .set(
            IndividualNamesOptionsPage(id, AddSubcontractor),
            Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
          )
          .success
          .value

      val result =
        IndividualNamesOptionsSummary.row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor))

      result mustBe defined

      val row = result.value

      row.key.content.asHtml.toString must include(messages("individualNamesOptions.checkYourAnswersLabel"))

      val valueHtml = row.value.content.asHtml.toString

      valueHtml must include(messages("individualNamesOptions.subcontractorName"))
      valueHtml must include(messages("individualNamesOptions.tradingName"))
      valueHtml must not include "<br>"
      valueHtml must include("govuk-list--bullet")

      row.actions mustBe defined

      val actions = row.actions.value.items
      actions must have size 1

      val action = actions.head

      action.href mustBe controllers.add.routes.IndividualNamesOptionsController
        .onPageLoadWithId(flowId, CheckMode)
        .url

      action.content.asHtml.toString must include(messages("site.change"))

      action.visuallyHiddenText mustBe Some(
        messages("individualNamesOptions.change.hidden")
      )

      action.attributes must contain("id" -> "individual-names-options")
    }

    "must return a row with multiple selected options in amend journey" in {

      val answers: UserAnswers =
        UserAnswers("test-id")
          .set(
            IndividualNamesOptionsPage(id, AddSubcontractor),
            Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
          )
          .success
          .value

      val result = IndividualNamesOptionsSummary.row(
        answers,
        AmendMode,
        subJourneyId = Some(id),
        namespace = Some(AddSubcontractor)
      )

      result mustBe defined

      val row = result.value

      row.key.content.asHtml.toString must include(messages("individualNamesOptions.checkYourAnswersLabel"))

      val valueHtml = row.value.content.asHtml.toString

      valueHtml must include(messages("individualNamesOptions.subcontractorName"))
      valueHtml must include(messages("individualNamesOptions.tradingName"))
      valueHtml must not include "<br>"
      valueHtml must include("govuk-list--bullet")

      row.actions mustBe defined

      val actions = row.actions.value.items
      actions must have size 1

      val action = actions.head

      action.href mustBe controllers.add.routes.IndividualNamesOptionsController
        .onPageLoadWithId(flowId, AmendMode)
        .url

      action.content.asHtml.toString must include(messages("site.change"))

      action.visuallyHiddenText mustBe Some(
        messages("individualNamesOptions.change.hidden")
      )

      action.attributes must contain("id" -> "individual-names-options")
    }

    "must return a row with a single selected option" in {

      val answers: UserAnswers =
        emptyUserAnswers
          .set(IndividualNamesOptionsPage(id, AddSubcontractor), Set(IndividualNamesOptions.SubcontractorName))
          .success
          .value

      val result =
        IndividualNamesOptionsSummary.row(answers, subJourneyId = Some(id), namespace = Some(AddSubcontractor))

      result mustBe defined

      val valueHtml = result.value.value.content.asHtml.toString

      valueHtml must include(messages("individualNamesOptions.subcontractorName"))
      valueHtml must not include "<br>"
      valueHtml must not include "govuk-list--bullet"
    }

    "must return a row with a single selected option in amend journey" in {

      val answers: UserAnswers =
        emptyUserAnswers
          .set(IndividualNamesOptionsPage(id, AddSubcontractor), Set(IndividualNamesOptions.SubcontractorName))
          .success
          .value

      val result = IndividualNamesOptionsSummary.row(
        answers,
        AmendMode,
        subJourneyId = Some(id),
        namespace = Some(AddSubcontractor)
      )

      result mustBe defined

      val valueHtml = result.value.value.content.asHtml.toString

      valueHtml must include(messages("individualNamesOptions.subcontractorName"))
      valueHtml must not include "<br>"
      valueHtml must not include "govuk-list--bullet"
    }
  }

  "ViewOnly - IndividualNamesOptionsSummary.row" - {
    "must return a row with both names options selected" in {
      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName),
          tradingName = None,
          subcontractorName = None,
          addressYesNo = None,
          address = None,
          individualContactMethodsYesNo = Some(false),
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
        IndividualNamesOptionsSummary.row(answers)

      result mustBe defined

      val row = result.value

      row.key.content.asHtml.toString must include(
        messages("individualNamesOptions.checkYourAnswersLabel")
      )

      val valueHtml = row.value.content.asHtml.toString

      valueHtml must include(messages("individualNamesOptions.subcontractorName"))
      valueHtml must include(messages("individualNamesOptions.tradingName"))
      valueHtml must not include "<br>"
      valueHtml must include("govuk-list--bullet")

      row.actions mustBe defined
      row.actions.value.items mustBe empty
    }

    "must return a row with a single selected option" in {
      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set(IndividualNamesOptions.SubcontractorName),
          tradingName = None,
          subcontractorName = None,
          addressYesNo = None,
          address = None,
          individualContactMethodsYesNo = Some(false),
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
        IndividualNamesOptionsSummary.row(answers)

      result mustBe defined

      val row = result.value

      row.key.content.asHtml.toString must include(
        messages("individualNamesOptions.checkYourAnswersLabel")
      )

      val valueHtml = row.value.content.asHtml.toString

      valueHtml must include(messages("individualNamesOptions.subcontractorName"))
      valueHtml must not include "<br>"
      valueHtml must not include "govuk-list--bullet"

      row.actions mustBe defined
      row.actions.value.items mustBe empty
    }

    "must return None selected when no contact methods are selected" in {
      val answers =
        IndividualAnswers(
          subcontractorType = models.TypeOfSubcontractor.Individualorsoletrader,
          showVerificationDetails = false,
          individualNamesOptions = Set.empty,
          tradingName = None,
          subcontractorName = None,
          addressYesNo = None,
          address = None,
          individualContactMethodsYesNo = Some(false),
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
        IndividualNamesOptionsSummary.row(answers)

      result mustBe defined

      val row = result.value

      row.key.content.asHtml.toString must include(
        messages("individualNamesOptions.checkYourAnswersLabel")
      )

      val valueHtml = row.value.content.asHtml.toString

      valueHtml must include("individualNamesOptions.noSelection")
      valueHtml must not include "<br>"
      valueHtml must not include "govuk-list--bullet"

      row.actions mustBe defined
      row.actions.value.items mustBe empty
    }
  }

  "return None when the answer is not set" in {
    IndividualNamesOptionsSummary.row(emptyUserAnswers) mustBe None
  }
}
