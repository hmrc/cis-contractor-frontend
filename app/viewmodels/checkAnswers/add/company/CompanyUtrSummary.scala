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

package viewmodels.checkAnswers.add.company

import models.{CheckMode, Mode, UserAnswers}
import models.JourneyNamespace
import pages.add.company.CompanyUtrPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import models.info.company.CompanyAnswers
import viewmodels.checkAnswers.UtrViewModel

object CompanyUtrSummary {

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
      .map(id => answers.get(CompanyUtrPage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(CompanyUtrPage))
      .map { answer =>
        val value = UtrViewModel(answer)
        if (showActions) {
          val actions = Seq(
            ActionItemViewModel(
              "site.change",
              changeUrl.getOrElse(
                controllers.add.company.routes.CompanyUtrController.onPageLoad(mode).url
              )
            )
              .withVisuallyHiddenText(messages("companyUtr.change.hidden"))
              .withAttribute("id" -> "company-utr")
          )
          SummaryListRowViewModel(
            key = "companyUtr.checkYourAnswersLabel",
            value = value,
            actions = actions
          )
        } else {
          SummaryListRowViewModel(
            key = "companyUtr.verified.checkYourAnswersLabel",
            value = value,
            actions = Seq.empty
          )
        }
      }

  def row(
    answers: CompanyAnswers,
    isVerified: Boolean
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.utr.map { answer =>
      SummaryListRowViewModel(
        key = if (isVerified) {
          "companyUtr.verified.checkYourAnswersLabel"
        } else {
          "companyUtr.checkYourAnswersLabel"
        },
        value = UtrViewModel(answer),
        actions = Seq.empty
      )
    }
}
