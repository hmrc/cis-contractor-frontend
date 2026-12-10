/*
 * Copyright 2025 HM Revenue & Customs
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

import models.{CheckMode, JourneyNamespace, Mode, UserAnswers}
import pages.add.TradingNameOfSubcontractorPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.Text
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import models.info.IndividualAnswers

object TradingNameOfSubcontractorSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None,
    namespace: Option[JourneyNamespace] = None
  )(implicit messages: Messages): Option[SummaryListRow] = {

    val tradingNameOfSubcontractorPage = (subJourneyId, namespace) match {
      case (Some(id), Some(namespace)) => answers.get(TradingNameOfSubcontractorPage(id, namespace))
      case _                           => answers.get(TradingNameOfSubcontractorPage)
    }

    tradingNameOfSubcontractorPage.map { answer =>
      SummaryListRowViewModel(
        key = "tradingNameOfSubcontractor.checkYourAnswersLabel",
        value = ValueViewModel(Text(answer)),
        actions = Seq(
          ActionItemViewModel(
            "site.change",
            SummaryChangeLink.url(
              subJourneyId,
              changeUrl,
              controllers.add.routes.TradingNameOfSubcontractorController.onPageLoad(mode),
              flowId => controllers.add.routes.TradingNameOfSubcontractorController.onPageLoadWithId(flowId, mode)
            )
          )
            .withVisuallyHiddenText(messages("tradingNameOfSubcontractor.change.hidden"))
            .withAttribute("id" -> "trading-name-of-subcontractor")
        )
      )
    }
  }

  def row(
    answers: IndividualAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.tradingName.map { answer =>
      SummaryListRowViewModel(
        key = "tradingNameOfSubcontractor.checkYourAnswersLabel",
        value = ValueViewModel(Text(answer)),
        actions = Seq.empty
      )
    }
}
