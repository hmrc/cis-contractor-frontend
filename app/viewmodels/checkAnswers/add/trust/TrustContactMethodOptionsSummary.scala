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

import models.contact.ContactMethodOptions
import models.info.trust.TrustAnswers
import models.{CheckMode, Mode, UserAnswers}
import models.JourneyNamespace
import pages.add.trust.TrustContactMethodOptionsPage
import play.api.i18n.Messages
import play.twirl.api.HtmlFormat
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.HtmlContent
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.checkAnswers.verify.ValueViewModelHelper
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*

object TrustContactMethodOptionsSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(TrustContactMethodOptionsPage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(TrustContactMethodOptionsPage))
      .map { selectedMethods =>
        val options =
          ContactMethodOptions
            .ordered(selectedMethods)
            .map(m => HtmlFormat.escape(messages(s"trustContactMethodOptions.$m")).toString)
        SummaryListRowViewModel(
          key = "trustContactMethodOptions.checkYourAnswersLabel",
          value = ValueViewModelHelper
            .makeGovukBulletList(options, false)
            .getOrElse(ValueViewModel(HtmlContent(""))),
          actions = Seq(
            ActionItemViewModel(
              "site.change",
              changeUrl.getOrElse(controllers.add.trust.routes.TrustContactMethodOptionsController.onPageLoad(mode).url)
            )
              .withVisuallyHiddenText(messages("trustContactMethodOptions.change.hidden"))
              .withAttribute("id" -> "trust-methods-of-contact")
          )
        )
      }

  def row(
    answers: TrustAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    Option.when(answers.trustContactMethod.nonEmpty) {

      val options =
        ContactMethodOptions
          .ordered(answers.trustContactMethod)
          .map(m =>
            HtmlFormat
              .escape(messages(s"trustContactMethodOptions.$m"))
              .toString
          )

      SummaryListRowViewModel(
        key = "trustContactMethodOptions.checkYourAnswersLabel",
        value = ValueViewModelHelper
          .makeGovukBulletList(options, false)
          .getOrElse(ValueViewModel(HtmlContent("")))
      )
    }
}
