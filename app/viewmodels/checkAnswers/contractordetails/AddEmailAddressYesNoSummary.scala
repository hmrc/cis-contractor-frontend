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

package viewmodels.checkAnswers.contractordetails

import models.{CheckMode, UserAnswers}
import pages.contractordetails.{AddEmailAddressYesNoPage, ContractorSchemePage}
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import java.util.UUID
import viewmodels.implicits.*

object AddEmailAddressYesNoSummary {

  def row(
           answers: UserAnswers,
           id: Option[String] = None,
           target: Option[String] = None
         )(implicit messages: Messages): Option[SummaryListRow] = {

    val answer =
      id.map(tabId => answers.get(AddEmailAddressYesNoPage(tabId)))
        .getOrElse(answers.get(AddEmailAddressYesNoPage))

    val contractorScheme =
      id.map(tabId => answers.get(ContractorSchemePage(tabId)))
        .getOrElse(answers.get(ContractorSchemePage))

    answer.map { value =>

      val yesNoText = if (value) messages("site.yes") else messages("site.no")

      val changeUrl =
        if (value && contractorScheme.exists(_.utr.exists(_.trim.nonEmpty))) {
          id.map(tabId =>
            controllers.contractordetails.routes.RemoveDetailYesNoController
              .onPageLoadWithId(UUID.fromString(tabId), "email-address", target)
              .url
          ).getOrElse(
            controllers.contractordetails.routes.RemoveDetailYesNoController
              .onPageLoad("email-address")
              .url
          )
        } else {
          id.map(tabId =>
            controllers.contractordetails.routes.AddEmailAddressYesNoController
              .onPageLoadWithId(UUID.fromString(tabId), CheckMode)
              .url
          ).getOrElse(
            controllers.contractordetails.routes.AddEmailAddressYesNoController
              .onPageLoad(CheckMode)
              .url
          )
        }

      SummaryListRowViewModel(
        key = "contractordetails.addEmailAddressYesNo.checkYourAnswersLabel",
        value = ValueViewModel(yesNoText),
        actions = Seq(
          ActionItemViewModel(
            "site.change",
            changeUrl
          )
            .withVisuallyHiddenText(
              messages("contractordetails.addEmailAddressYesNo.change.hidden")
            )
            .withAttribute("id" -> "add-email-address-yes-no")
        )
      )
    }
  }
}
