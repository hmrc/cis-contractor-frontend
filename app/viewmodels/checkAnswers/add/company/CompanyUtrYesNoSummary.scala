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

import models.amend.company.AmendCompanyRemoveDetail
import models.{AmendMode, CheckMode, Mode, UserAnswers}
import models.JourneyNamespace
import pages.add.company.CompanyUtrYesNoPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import viewmodels.checkAnswers.add.SummaryChangeLink
import models.info.company.CompanyAnswers

object CompanyUtrYesNoSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(CompanyUtrYesNoPage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(CompanyUtrYesNoPage))
      .map { answer =>

        val value = if (answer) "site.yes" else "site.no"

        SummaryListRowViewModel(
          key = "companyUtrYesNo.checkYourAnswersLabel",
          value = ValueViewModel(value),
          actions = Seq(
            ActionItemViewModel(
              "site.change",
              SummaryChangeLink.url(
                subJourneyId,
                changeUrl,
                if answer && mode == AmendMode then
                  controllers.amend.company.routes.AmendCompanyRemoveDetailYesNoController
                    .onPageLoad(AmendCompanyRemoveDetail.Utr.key)
                else controllers.add.company.routes.CompanyUtrYesNoController.onPageLoad(mode),
                flowId =>
                  if answer && mode == AmendMode then
                    controllers.amend.company.routes.AmendCompanyRemoveDetailYesNoController
                      .onPageLoadWithId(flowId, AmendCompanyRemoveDetail.Utr.key)
                  else
                    controllers.add.company.routes.CompanyUtrYesNoController
                      .onPageLoadWithId(flowId, mode)
              )
            )
              .withVisuallyHiddenText(messages("companyUtrYesNo.change.hidden"))
              .withAttribute("id" -> "add-company-utr")
          )
        )
      }

  def row(
    answers: CompanyAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.utrYesNo.map { answer =>

      val value = if (answer) "site.yes" else "site.no"

      SummaryListRowViewModel(
        key = "companyUtrYesNo.checkYourAnswersLabel",
        value = ValueViewModel(value),
        actions = Seq.empty
      )
    }
}
