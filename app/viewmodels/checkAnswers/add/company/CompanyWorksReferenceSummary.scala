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
import pages.add.company.CompanyWorksReferencePage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import models.info.company.CompanyAnswers

object CompanyWorksReferenceSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(CompanyWorksReferencePage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(CompanyWorksReferencePage))
      .map { answer =>
        SummaryListRowViewModel(
          key = "companyWorksReference.checkYourAnswersLabel",
          value = ValueViewModel(answer),
          actions = Seq(
            ActionItemViewModel(
              "site.change",
              changeUrl.getOrElse(
                controllers.add.company.routes.CompanyWorksReferenceController.onPageLoad(mode).url
              )
            )
              .withVisuallyHiddenText(messages("companyWorksReference.change.hidden"))
              .withAttribute("id" -> "company-works-reference")
          )
        )
      }

  def row(
    answers: CompanyAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.worksReference.map { answer =>
      SummaryListRowViewModel(
        key = "companyWorksReference.checkYourAnswersLabel",
        value = ValueViewModel(answer),
        actions = Seq.empty
      )
    }
}
