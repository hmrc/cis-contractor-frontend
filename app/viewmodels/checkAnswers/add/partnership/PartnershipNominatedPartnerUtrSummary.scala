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

package viewmodels.checkAnswers.add.partnership

import models.JourneyNamespace
import models.info.partnership.PartnershipAnswers
import controllers.add.partnership.routes
import models.{CheckMode, Mode, UserAnswers}
import pages.add.partnership.PartnershipNominatedPartnerUtrPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.checkAnswers.UtrViewModel
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*

object PartnershipNominatedPartnerUtrSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    showActions: Boolean = true,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit
    messages: Messages
  ): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(PartnershipNominatedPartnerUtrPage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(PartnershipNominatedPartnerUtrPage))
      .map { answer =>
        val value = UtrViewModel(answer)
        if (showActions) {
          val actions = Seq(
            ActionItemViewModel(
              "site.change",
              changeUrl.getOrElse(routes.PartnershipNominatedPartnerUtrController.onPageLoad(mode).url)
            )
              .withVisuallyHiddenText(messages("partnershipNominatedPartnerUtr.change.hidden"))
              .withAttribute("id" -> "nominated-partner-utr")
          )
          SummaryListRowViewModel(
            key = "partnershipNominatedPartnerUtr.checkYourAnswersLabel",
            value = value,
            actions = actions
          )
        } else {
          SummaryListRowViewModel(
            key = "partnershipNominatedPartnerUtr.verified.checkYourAnswersLabel",
            value = value,
            actions = Seq.empty
          )
        }
      }

  def row(
    answers: PartnershipAnswers,
    isVerified: Boolean
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.nominatedPartnerUtr.map { answer =>
      SummaryListRowViewModel(
        key = if (isVerified) {
          "partnershipNominatedPartnerUtr.verified.checkYourAnswersLabel"
        } else {
          "partnershipNominatedPartnerUtr.checkYourAnswersLabel"
        },
        value = UtrViewModel(answer),
        actions = Seq.empty
      )
    }
}
