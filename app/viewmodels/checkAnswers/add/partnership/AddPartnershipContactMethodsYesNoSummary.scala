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
import pages.add.partnership.AddPartnershipContactMethodsYesNoPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import viewmodels.checkAnswers.add.SummaryChangeLink

object AddPartnershipContactMethodsYesNoSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(AddPartnershipContactMethodsYesNoPage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(AddPartnershipContactMethodsYesNoPage))
      .map { answer =>

        val value = if (answer) "site.yes" else "site.no"

        SummaryListRowViewModel(
          key = "addPartnershipContactMethodsYesNo.checkYourAnswersLabel",
          value = ValueViewModel(value),
          actions = Seq(
            ActionItemViewModel(
              "site.change",
              SummaryChangeLink.url(
                subJourneyId,
                changeUrl,
                if answer && mode == AmendMode then
                  controllers.amend.partnership.routes.AmendPartnershipRemoveDetailYesNoController
                    .onPageLoad(AmendPartnershipRemoveDetail.ContactDetails.key)
                else controllers.add.partnership.routes.AddPartnershipContactMethodsYesNoController.onPageLoad(mode),
                flowId =>
                  if answer && mode == AmendMode then
                    controllers.amend.partnership.routes.AmendPartnershipRemoveDetailYesNoController
                      .onPageLoadWithId(flowId, AmendPartnershipRemoveDetail.ContactDetails.key)
                  else
                    controllers.add.partnership.routes.AddPartnershipContactMethodsYesNoController
                      .onPageLoadWithId(flowId, mode)
              )
            )
              .withVisuallyHiddenText(messages("addPartnershipContactMethodsYesNo.change.hidden"))
              .withAttribute("id" -> "add-partnership-contact-details")
          )
        )
      }

  def row(
    answers: PartnershipAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.partnershipContactMethodsYesNo.map { answer =>

      val value = if (answer) "site.yes" else "site.no"

      SummaryListRowViewModel(
        "addPartnershipContactMethodsYesNo.checkYourAnswersLabel",
        ValueViewModel(value),
        Seq.empty
      )
    }
}
