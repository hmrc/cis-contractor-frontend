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
import pages.add.partnership.{PartnershipHasUtrYesNoPage, PartnershipNamePage}
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.Aliases.Text
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import viewmodels.checkAnswers.add.SummaryChangeLink

object PartnershipHasUtrYesNoSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Option[SummaryListRow] =
    subJourneyId
      .map(id => answers.get(PartnershipHasUtrYesNoPage(id, JourneyNamespace.summaryNamespace(mode))))
      .getOrElse(answers.get(PartnershipHasUtrYesNoPage))
      .map { answer =>
        val partnershipName =
          subJourneyId
            .map(id => answers.get(PartnershipNamePage(id, JourneyNamespace.summaryNamespace(mode))))
            .getOrElse(answers.get(PartnershipNamePage)) match {
            case Some(name)                => name.trim
            case None if mode == AmendMode =>
              messages("verify.noName")
            case None                      =>
              throw MissingRequiredAnswer("PartnershipNamePage")
          }

        val yesNoText = if (answer) messages("site.yes") else messages("site.no")

        SummaryListRowViewModel(
          key = KeyViewModel(
            Text(messages("partnershipHasUtrYesNo.checkYourAnswersLabel", partnershipName))
          ),
          value = ValueViewModel(yesNoText),
          actions = Seq(
            ActionItemViewModel(
              content = messages("site.change"),
              href = SummaryChangeLink.url(
                subJourneyId,
                changeUrl,
                if answer && mode == AmendMode then
                  controllers.amend.partnership.routes.AmendPartnershipRemoveDetailYesNoController
                    .onPageLoad(AmendPartnershipRemoveDetail.Utr.key)
                else
                  controllers.add.partnership.routes.PartnershipHasUtrYesNoController
                    .onPageLoad(mode)
                ,
                flowId =>
                  if answer && mode == AmendMode then
                    controllers.amend.partnership.routes.AmendPartnershipRemoveDetailYesNoController
                      .onPageLoadWithId(flowId, AmendPartnershipRemoveDetail.Utr.key)
                  else
                    controllers.add.partnership.routes.PartnershipHasUtrYesNoController
                      .onPageLoadWithId(flowId, mode)
              )
            ).withVisuallyHiddenText(
              messages("partnershipHasUtrYesNo.change.hidden")
            ).withAttribute("id" -> "add-partnership-utr")
          )
        )
      }

  def row(
    answers: PartnershipAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.hasUtrYesNo.map { answer =>

      val partnershipName =
        answers.partnershipName.getOrElse("")

      val yesNoText =
        if (answer) messages("site.yes")
        else messages("site.no")

      SummaryListRowViewModel(
        key = KeyViewModel(
          Text(
            messages(
              "partnershipHasUtrYesNo.checkYourAnswersLabel",
              partnershipName
            )
          )
        ),
        value = ValueViewModel(yesNoText),
        actions = Seq.empty
      )
    }
}
final case class MissingRequiredAnswer(page: String) extends RuntimeException(page)
