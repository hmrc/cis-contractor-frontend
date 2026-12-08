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

package viewmodels.checkAnswers.add

import models.contact.ContactMethodOptions
import models.{CheckMode, JourneyNamespace, Mode, UserAnswers}
import pages.add.IndividualContactMethodOptionsPage
import play.api.i18n.Messages
import play.twirl.api.HtmlFormat
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.HtmlContent
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.checkAnswers.verify.ValueViewModelHelper
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import models.info.IndividualAnswers

object IndividualContactMethodOptionsSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None,
    namespace: Option[JourneyNamespace] = None
  )(implicit messages: Messages): Option[SummaryListRow] =

    val individualContactMethodOptionsPage = (subJourneyId, namespace) match {
      case (Some(id), Some(namespace)) => answers.get(IndividualContactMethodOptionsPage(id, namespace))
      case _                           => answers.get(IndividualContactMethodOptionsPage)
    }

    individualContactMethodOptionsPage.map { selectedMethods =>
      val options =
        ContactMethodOptions
          .ordered(selectedMethods)
          .map(m => HtmlFormat.escape(messages(s"individualContactMethodOptions.$m")).toString)
      SummaryListRowViewModel(
        key = "individualContactMethodOptions.checkYourAnswersLabel",
        value = ValueViewModelHelper
          .makeGovukBulletList(options, false)
          .getOrElse(ValueViewModel(HtmlContent(""))),
        actions = Seq(
          ActionItemViewModel(
            "site.change",
            SummaryChangeLink.url(
              subJourneyId,
              changeUrl,
              controllers.add.routes.IndividualContactMethodOptionsController.onPageLoad(mode),
              flowId => controllers.add.routes.IndividualContactMethodOptionsController.onPageLoadWithId(flowId, mode)
            )
          )
            .withVisuallyHiddenText(messages("individualContactMethodOptions.change.hidden"))
            .withAttribute("id" -> "individual-methods-of-contact")
        )
      )
    }

  def row(
    answers: IndividualAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    Option.when(answers.individualContactMethod.nonEmpty) {

      val options =
        ContactMethodOptions
          .ordered(answers.individualContactMethod)
          .map(m =>
            HtmlFormat
              .escape(messages(s"individualContactMethodOptions.$m"))
              .toString
          )

      SummaryListRowViewModel(
        key = "individualContactMethodOptions.checkYourAnswersLabel",
        value = ValueViewModelHelper
          .makeGovukBulletList(options, false)
          .getOrElse(ValueViewModel(HtmlContent(""))),
        actions = Seq.empty
      )
    }
}
