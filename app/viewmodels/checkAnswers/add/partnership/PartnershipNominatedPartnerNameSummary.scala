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

import controllers.helpers.SubcontractorNameDisplayHelper
import models.info.partnership.PartnershipAnswers
import models.JourneyNamespace
import models.{CheckMode, Mode, UserAnswers}
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*

object PartnershipNominatedPartnerNameSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id =>
        SubcontractorNameDisplayHelper.getPartnerDisplayName(answers, mode, id, JourneyNamespace.summaryNamespace(mode))
      )
      .getOrElse(SubcontractorNameDisplayHelper.getPartnerDisplayName(answers, mode))
      .map { answer =>
        SummaryListRowViewModel(
          key = "partnershipNominatedPartnerName.checkYourAnswersLabel",
          value = ValueViewModel(answer),
          actions = Seq(
            ActionItemViewModel(
              "site.change",
              changeUrl.getOrElse(
                controllers.add.partnership.routes.PartnershipNominatedPartnerNameController.onPageLoad(mode).url
              )
            )
              .withVisuallyHiddenText(messages("partnershipNominatedPartnerName.change.hidden"))
              .withAttribute("id" -> "nominated-partner-name")
          )
        )
      }

  def row(
    answers: PartnershipAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.nominatedPartnerName.map { answer =>
      SummaryListRowViewModel(
        key = "partnershipNominatedPartnerName.checkYourAnswersLabel",
        value = ValueViewModel(answer),
        actions = Seq.empty
      )
    }
}
