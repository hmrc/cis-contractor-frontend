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

package controllers.verify

import models.{AmendMode, CheckMode, Mode, UserAnswers}
import pages.verify.{SelectSubcontractorPage, SelectSubcontractorsToReverifyPage}
import play.api.mvc.Call

import java.util.UUID

object ChooseSubcontractors {

  def call(userAnswers: UserAnswers, flowId: Option[UUID], mode: Mode): Option[Call] = {
    val id            = flowId.map(_.toString)
    val reverifyPage  =
      id.map(SelectSubcontractorsToReverifyPage.apply).getOrElse(SelectSubcontractorsToReverifyPage)
    val selectPage    = id.map(SelectSubcontractorPage.apply).getOrElse(SelectSubcontractorPage)
    val selectionMode = if (mode == AmendMode) CheckMode else mode

    if (userAnswers.get(reverifyPage).exists(_.nonEmpty)) {
      Some(reverifyCall(flowId, selectionMode))
    } else if (userAnswers.get(selectPage).exists(_.nonEmpty)) {
      Some(selectCall(flowId, selectionMode))
    } else {
      None
    }
  }

  private def reverifyCall(flowId: Option[UUID], mode: Mode): Call =
    flowId
      .map(id => controllers.verify.routes.SelectSubcontractorsToReverifyController.onPageLoadWithId(id, mode))
      .getOrElse(controllers.verify.routes.SelectSubcontractorsToReverifyController.onPageLoad(mode))

  private def selectCall(flowId: Option[UUID], mode: Mode): Call =
    flowId
      .map(id => controllers.verify.routes.SelectSubcontractorController.onPageLoadWithId(id, mode))
      .getOrElse(controllers.verify.routes.SelectSubcontractorController.onPageLoad(mode))
}
