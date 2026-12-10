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
import models.amend.partnership.AmendPartnershipRemoveDetail
import models.info.partnership.PartnershipAnswers
import models.{AmendMode, CheckMode, Mode, UserAnswers}
import pages.add.partnership.PartnershipNominatedPartnerUtrYesNoPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import viewmodels.checkAnswers.add.SummaryChangeLink

object PartnershipNominatedPartnerUtrYesNoSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(PartnershipNominatedPartnerUtrYesNoPage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(PartnershipNominatedPartnerUtrYesNoPage))
      .map { answer =>

        val value = if (answer) "site.yes" else "site.no"

        SummaryListRowViewModel(
          key = "partnershipNominatedPartnerUtrYesNo.checkYourAnswersLabel",
          value = ValueViewModel(value),
          actions = Seq(
            ActionItemViewModel(
              "site.change",
              SummaryChangeLink.url(
                subJourneyId,
                changeUrl,
                if answer && mode == AmendMode then
                  controllers.amend.partnership.routes.AmendPartnershipRemoveDetailYesNoController
                    .onPageLoad(AmendPartnershipRemoveDetail.NominatedPartnerUtr.key)
                else controllers.add.partnership.routes.PartnershipNominatedPartnerUtrYesNoController.onPageLoad(mode),
                flowId =>
                  if answer && mode == AmendMode then
                    controllers.amend.partnership.routes.AmendPartnershipRemoveDetailYesNoController
                      .onPageLoadWithId(flowId, AmendPartnershipRemoveDetail.NominatedPartnerUtr.key)
                  else
                    controllers.add.partnership.routes.PartnershipNominatedPartnerUtrYesNoController
                      .onPageLoadWithId(flowId, mode)
              )
            )
              .withVisuallyHiddenText(messages("partnershipNominatedPartnerUtrYesNo.change.hidden"))
              .withAttribute("id" -> "add-nominated-partner-utr")
          )
        )
      }

  def row(
    answers: PartnershipAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.nominatedPartnerUtrYesNo.map { answer =>

      val value = if (answer) "site.yes" else "site.no"

      SummaryListRowViewModel(
        key = "partnershipNominatedPartnerUtrYesNo.checkYourAnswersLabel",
        value = ValueViewModel(value),
        actions = Seq.empty
      )
    }
}
