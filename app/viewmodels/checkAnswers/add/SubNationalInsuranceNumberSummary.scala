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
import pages.add.SubNationalInsuranceNumberPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import models.info.IndividualAnswers

object SubNationalInsuranceNumberSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None,
    namespace: Option[JourneyNamespace] = None
  )(implicit messages: Messages): Option[SummaryListRow] =

    val subNationalInsuranceNumberPage = (subJourneyId, namespace) match {
      case (Some(id), Some(namespace)) => answers.get(SubNationalInsuranceNumberPage(id, namespace))
      case _                           => answers.get(SubNationalInsuranceNumberPage)
    }

    subNationalInsuranceNumberPage.map { answer =>
      SummaryListRowViewModel(
        key = "subNationalInsuranceNumber.checkYourAnswersLabel",
        value = ValueViewModel(answer),
        actions = Seq(
          ActionItemViewModel(
            "site.change",
            SummaryChangeLink.url(
              subJourneyId,
              changeUrl,
              controllers.add.routes.SubNationalInsuranceNumberController.onPageLoad(mode),
              flowId => controllers.add.routes.SubNationalInsuranceNumberController.onPageLoadWithId(flowId, mode)
            )
          )
            .withVisuallyHiddenText(messages("subNationalInsuranceNumber.change.hidden"))
            .withAttribute("id" -> "sub-national-insurance-number")
        )
      )
    }

  def row(
    answers: IndividualAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.nino.map { answer =>
      SummaryListRowViewModel(
        key = "subNationalInsuranceNumber.checkYourAnswersLabel",
        value = ValueViewModel(answer),
        actions = Seq.empty
      )
    }
}
