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

package viewmodels.checkAnswers.add.trust

import models.info.trust.TrustAnswers
import models.{AmendMode, CheckMode, Mode, UserAnswers}
import models.JourneyNamespace
import pages.add.trust.AddTrustContactMethodsYesNoPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import viewmodels.checkAnswers.add.SummaryChangeLink

object AddTrustContactMethodsYesNoSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(AddTrustContactMethodsYesNoPage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(AddTrustContactMethodsYesNoPage))
      .map { answer =>

        val value = if (answer) "site.yes" else "site.no"

        SummaryListRowViewModel(
          key = "addTrustContactMethodsYesNo.checkYourAnswersLabel",
          value = ValueViewModel(value),
          actions = Seq(
            ActionItemViewModel(
              "site.change",
              SummaryChangeLink.url(
                subJourneyId,
                changeUrl,
                if answer && mode == AmendMode then
                  controllers.amend.trust.routes.AmendTrustRemoveDetailYesNoController.onPageLoad("contact-details")
                else controllers.add.trust.routes.AddTrustContactMethodsYesNoController.onPageLoad(mode),
                flowId =>
                  if answer && mode == AmendMode then
                    controllers.amend.trust.routes.AmendTrustRemoveDetailYesNoController
                      .onPageLoadWithId(flowId, "contact-details")
                  else
                    controllers.add.trust.routes.AddTrustContactMethodsYesNoController
                      .onPageLoadWithId(flowId, mode)
              )
            )
              .withVisuallyHiddenText(messages("addTrustContactMethodsYesNo.change.hidden"))
              .withAttribute("id" -> "add-trust-contact-details")
          )
        )
      }

  def row(
    answers: TrustAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.trustContactMethodsYesNo.map { answer =>

      val value = if (answer) "site.yes" else "site.no"

      SummaryListRowViewModel(
        key = "addTrustContactMethodsYesNo.checkYourAnswersLabel",
        value = ValueViewModel(value)
      )
    }
}
