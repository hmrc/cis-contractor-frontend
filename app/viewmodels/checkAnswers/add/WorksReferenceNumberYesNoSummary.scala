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
import pages.add.WorksReferenceNumberYesNoPage
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryListRow
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*
import models.info.IndividualAnswers

object WorksReferenceNumberYesNoSummary {

  def row(
    answers: UserAnswers,
    mode: Mode = CheckMode,
    changeUrl: Option[String] = None,
    subJourneyId: Option[String] = None,
    namespace: Option[JourneyNamespace] = None
  )(implicit messages: Messages): Option[SummaryListRow] =

    val worksReferenceNumberYesNoPage = (subJourneyId, namespace) match {
      case (Some(id), Some(namespace)) => answers.get(WorksReferenceNumberYesNoPage(id, namespace))
      case _                           => answers.get(WorksReferenceNumberYesNoPage)
    }

    worksReferenceNumberYesNoPage.map { answer =>

      val value = if (answer) "site.yes" else "site.no"

      SummaryListRowViewModel(
        key = "worksReferenceNumberYesNo.checkYourAnswersLabel",
        value = ValueViewModel(value),
        actions = Seq(
          ActionItemViewModel(
            "site.change",
            SummaryChangeLink.url(
              subJourneyId,
              changeUrl,
              if answer && mode == AmendMode then
                controllers.amend.routes.AmendIndividualRemoveDetailYesNoController
                  .onPageLoad(AmendIndividualRemoveDetail.WorksReferenceNumber.key)
              else controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoad(mode),
              flowId =>
                if answer && mode == AmendMode then
                  controllers.amend.routes.AmendIndividualRemoveDetailYesNoController
                    .onPageLoadWithId(flowId, AmendIndividualRemoveDetail.WorksReferenceNumber.key)
                else
                  controllers.add.routes.WorksReferenceNumberYesNoController
                    .onPageLoadWithId(flowId, mode)
            )
          )
            .withVisuallyHiddenText(messages("worksReferenceNumberYesNo.change.hidden"))
            .withAttribute("id" -> "works-reference-number-yes-no")
        )
      )
    }

  def row(
    answers: IndividualAnswers
  )(implicit messages: Messages): Option[SummaryListRow] =
    answers.worksReferenceYesNo.map { answer =>

      val value = if (answer) "site.yes" else "site.no"

      SummaryListRowViewModel(
        key = "worksReferenceNumberYesNo.checkYourAnswersLabel",
        value = ValueViewModel(value),
        actions = Seq.empty
      )
    }
}
