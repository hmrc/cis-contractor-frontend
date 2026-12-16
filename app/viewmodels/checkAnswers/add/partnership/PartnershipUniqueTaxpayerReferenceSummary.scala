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
import controllers.add.partnership.routes
import models.{CheckMode, Mode, UserAnswers}
import pages.add.partnership.PartnershipUniqueTaxpayerReferencePage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import models.info.partnership.PartnershipAnswers
import viewmodels.checkAnswers.UtrViewModel

object PartnershipUniqueTaxpayerReferenceSummary {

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
      .map(id => answers.get(PartnershipUniqueTaxpayerReferencePage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(PartnershipUniqueTaxpayerReferencePage))
      .map { answer =>
        val value = UtrViewModel(answer)
        if (showActions) {
          val actions = Seq(
            ActionItemViewModel(
              "site.change",
              changeUrl.getOrElse(routes.PartnershipUniqueTaxpayerReferenceController.onPageLoad(mode).url)
            )
              .withVisuallyHiddenText(messages("partnershipUniqueTaxpayerReference.change.hidden"))
              .withAttribute("id" -> "partnership-unique-taxpayer-reference")
          )
          SummaryListRowViewModel(
            key = "partnershipUniqueTaxpayerReference.checkYourAnswersLabel",
            value = value,
            actions = actions
          )
        } else {
          SummaryListRowViewModel(
            key = "partnershipUniqueTaxpayerReference.verified.checkYourAnswersLabel",
            value = value,
            actions = Seq.empty
          )
        }

      }

  def row(
    answers: PartnershipAnswers,
    isVerified: Boolean
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.utr.map { answer =>
      SummaryListRowViewModel(
        key = if (isVerified) {
          "partnershipUniqueTaxpayerReference.verified.checkYourAnswersLabel"
        } else {
          "partnershipUniqueTaxpayerReference.checkYourAnswersLabel"
        },
        value = UtrViewModel(answer),
        actions = Seq.empty
      )
    }
}
