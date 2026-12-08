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
import pages.contractordetails.{AddSchemeNameYesNoPage, ContractorSchemePage}
import play.api.i18n.Messages
import java.util.UUID
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*

object AddSchemeNameYesNoSummary {

  def row(
           answers: UserAnswers,
           subJourneyId: Option[String] = None,
           target: Option[String] = None
         )(implicit messages: Messages): Option[SummaryListRow] = {

    val answer =
      subJourneyId
        .map(id => answers.get(AddSchemeNameYesNoPage(id)))
        .getOrElse(answers.get(AddSchemeNameYesNoPage))

    val contractorScheme =
      subJourneyId
        .map(id => answers.get(ContractorSchemePage(id)))
        .getOrElse(answers.get(ContractorSchemePage))

    answer.map { value =>

      val yesNoText = if (value) messages("site.yes") else messages("site.no")

      val hasExistingUtr = contractorScheme.flatMap(_.utr).exists(_.trim.nonEmpty)

      val changeUrl =
        if (value && hasExistingUtr) {
          subJourneyId
            .map(id =>
              controllers.contractordetails.routes.RemoveDetailYesNoController
                .onPageLoadWithId(UUID.fromString(id), "scheme-name", target)
                .url
            )
            .getOrElse(
              controllers.contractordetails.routes.RemoveDetailYesNoController
                .onPageLoad("scheme-name")
                .url
            )
        } else {
          subJourneyId
            .map(id =>
              controllers.contractordetails.routes.AddSchemeNameYesNoController
                .onPageLoadWithId(UUID.fromString(id), CheckMode)
                .url
            )
            .getOrElse(
              controllers.contractordetails.routes.AddSchemeNameYesNoController
                .onPageLoad(CheckMode)
                .url
            )
        }

      SummaryListRowViewModel(
        key = "contractordetails.addSchemeNameYesNo.checkYourAnswersLabel",
        value = ValueViewModel(yesNoText),
        actions = Seq(
          ActionItemViewModel(
            "site.change",
            changeUrl
          )
            .withVisuallyHiddenText(
              messages("contractordetails.addSchemeNameYesNo.change.hidden")
            )
            .withAttribute("id" -> "add-scheme-name-yes-no")
        )
      )
    }
  }
}
