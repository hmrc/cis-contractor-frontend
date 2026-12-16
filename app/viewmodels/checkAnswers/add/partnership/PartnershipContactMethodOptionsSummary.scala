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
import models.contact.ContactMethodOptions
import models.info.partnership.PartnershipAnswers
import models.{CheckMode, Mode, UserAnswers}
import pages.add.partnership.PartnershipContactMethodOptionsPage
import play.api.i18n.Messages
import play.twirl.api.HtmlFormat
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.HtmlContent
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.checkAnswers.verify.ValueViewModelHelper
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*

object PartnershipContactMethodOptionsSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(PartnershipContactMethodOptionsPage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(PartnershipContactMethodOptionsPage))
      .map { selectedMethods =>
        val options =
          ContactMethodOptions
            .ordered(selectedMethods)
            .map(m => HtmlFormat.escape(messages(s"partnershipContactMethodOptions.$m")).toString)
        SummaryListRowViewModel(
          key = "partnershipContactMethodOptions.checkYourAnswersLabel",
          value = ValueViewModelHelper
            .makeGovukBulletList(options, false)
            .getOrElse(ValueViewModel(HtmlContent(""))),
          actions = Seq(
            ActionItemViewModel(
              "site.change",
              changeUrl.getOrElse(
                controllers.add.partnership.routes.PartnershipContactMethodOptionsController.onPageLoad(mode).url
              )
            )
              .withVisuallyHiddenText(messages("partnershipContactMethodOptions.change.hidden"))
              .withAttribute("id" -> "partnership-methods-of-contact")
          )
        )
      }

  def row(
    answers: PartnershipAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    Option.when(answers.partnershipContactMethodOptions.nonEmpty) {

      val options =
        ContactMethodOptions
          .ordered(answers.partnershipContactMethodOptions)
          .map(m =>
            HtmlFormat
              .escape(messages(s"partnershipContactMethodOptions.$m"))
              .toString
          )

      SummaryListRowViewModel(
        key = "partnershipContactMethodOptions.checkYourAnswersLabel",
        value = ValueViewModelHelper
          .makeGovukBulletList(options, false)
          .getOrElse(ValueViewModel(HtmlContent(""))),
        actions = Seq.empty
      )
    }
}
