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
import models.info.partnership.PartnershipAnswers
import models.{CheckMode, Mode, UserAnswers}
import pages.add.partnership.PartnershipEmailAddressPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*

object PartnershipEmailAddressSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(PartnershipEmailAddressPage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(PartnershipEmailAddressPage))
      .map { answer =>
        SummaryListRowViewModel(
          key = "partnershipEmailAddress.checkYourAnswersLabel",
          value = ValueViewModel(answer),
          actions = Seq(
            ActionItemViewModel(
              "site.change",
              changeUrl.getOrElse(
                controllers.add.partnership.routes.PartnershipEmailAddressController.onPageLoad(mode).url
              )
            )
              .withVisuallyHiddenText(messages("partnershipEmailAddress.change.hidden"))
              .withAttribute("id" -> "partnership-email-address")
          )
        )
      }

  def row(
    answers: PartnershipAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.email.map { answer =>
      SummaryListRowViewModel(
        key = "partnershipEmailAddress.checkYourAnswersLabel",
        value = ValueViewModel(answer),
        actions = Seq.empty
      )
    }
}
