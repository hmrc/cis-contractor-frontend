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

import java.util.UUID

import models.{CheckMode, UserAnswers}
import pages.contractordetails.ContractorUtrPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.checkAnswers.UtrViewModel
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*

object ContractorUtrSummary {

  def row(
    answers: UserAnswers,
    showActions: Boolean = true,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(ContractorUtrPage(id)))
      .getOrElse(answers.get(ContractorUtrPage))
      .map { answer =>

        val isEmpty = answer.trim.isEmpty

        val value =
          if (isEmpty) ValueViewModel("")
          else UtrViewModel(answer)

        if (showActions) {
          val actions = Seq(
            ActionItemViewModel(
              messages(
                if (isEmpty) {
                  "contractordetails.contractorDetailsCheckAnswers.table.link.addDetails"
                } else {
                  "site.change"
                }
              ),
              changeUrl.getOrElse(
                subJourneyId
                  .map(id =>
                    controllers.contractordetails.routes.ContractorUtrController
                      .onPageLoadWithId(UUID.fromString(id), CheckMode)
                      .url
                  )
                  .getOrElse(
                    controllers.contractordetails.routes.ContractorUtrController
                      .onPageLoad(CheckMode)
                      .url
                  )
              )
            )
              .withVisuallyHiddenText(
                messages("contractordetails.contractorUtr.change.hidden")
              )
              .withAttribute("id" -> "contractor-utr")
          )

          SummaryListRowViewModel(
            key = messages("contractordetails.contractorUtr.checkYourAnswersLabel"),
            value = value,
            actions = actions
          )
        } else {
          SummaryListRowViewModel(
            key = messages("contractordetails.contractorUtr.checkYourAnswersLabel"),
            value = value,
            actions = Seq.empty
          )
        }
      }
}
