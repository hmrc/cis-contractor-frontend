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

import controllers.contractordetails.routes
import models.{CheckMode, Mode, UserAnswers}
import pages.contractordetails.EnterContractorEmailAddressPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import java.util.UUID
import viewmodels.implicits.*

object EnterContractorEmailAddressSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(EnterContractorEmailAddressPage(id)))
      .getOrElse(answers.get(EnterContractorEmailAddressPage))
      .map { answer =>
        val isEmpty = answer.trim.isEmpty

        SummaryListRowViewModel(
          key = messages("contractordetails.enterContractorEmailAddress.checkYourAnswersLabel"),
          value = ValueViewModel(if (isEmpty) "" else answer),
          actions = Seq(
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
                    routes.EnterContractorEmailAddressController.onPageLoadWithId(UUID.fromString(id), mode).url
                  )
                  .getOrElse(
                    routes.EnterContractorEmailAddressController.onPageLoad(mode).url
                  )
              )
            )
              .withVisuallyHiddenText(
                messages("contractordetails.enterContractorEmailAddress.change.hidden")
              )
              .withAttribute("id" -> "contractor-email-address")
          )
        )
      }
}
