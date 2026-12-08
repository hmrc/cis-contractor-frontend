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

import models.amend.AmendIndividualRemoveDetail
import models.{AmendMode, CheckMode, JourneyNamespace, Mode, UserAnswers}
import pages.add.SubAddressYesNoPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import models.info.IndividualAnswers

object SubAddressYesNoSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None,
    namespace: Option[JourneyNamespace] = None
  )(implicit messages: Messages): Option[SummaryListRow] = {

    val subAddressYesNoPage = (subJourneyId, namespace) match {
      case (Some(id), Some(namespace)) => answers.get(SubAddressYesNoPage(id, namespace))
      case _                           => answers.get(SubAddressYesNoPage)
    }

    subAddressYesNoPage.map { answer =>

      val value = if (answer) "site.yes" else "site.no"

      SummaryListRowViewModel(
        key = "subAddressYesNo.checkYourAnswersLabel",
        value = ValueViewModel(value),
        actions = Seq(
          ActionItemViewModel(
            "site.change",
            SummaryChangeLink.url(
              subJourneyId,
              changeUrl,
              if answer && mode == AmendMode then
                controllers.amend.routes.AmendIndividualRemoveDetailYesNoController
                  .onPageLoad(AmendIndividualRemoveDetail.Address.key)
              else controllers.add.routes.SubAddressYesNoController.onPageLoad(mode),
              flowId =>
                if answer && mode == AmendMode then
                  controllers.amend.routes.AmendIndividualRemoveDetailYesNoController
                    .onPageLoadWithId(flowId, AmendIndividualRemoveDetail.Address.key)
                else controllers.add.routes.SubAddressYesNoController.onPageLoadWithId(flowId, mode)
            )
          )
            .withVisuallyHiddenText(messages("subAddressYesNo.change.hidden"))
            .withAttribute("id" -> "sub-address-yes-no")
        )
      )
    }
  }

  def row(
    answers: IndividualAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.addressYesNo.map { answer =>

      val value = if (answer) "site.yes" else "site.no"

      SummaryListRowViewModel(
        key = "subAddressYesNo.checkYourAnswersLabel",
        value = ValueViewModel(value),
        actions = Seq.empty
      )
    }
}
