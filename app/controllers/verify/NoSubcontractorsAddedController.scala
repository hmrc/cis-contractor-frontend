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

import config.FrontendAppConfig
import controllers.actions.*
import models.NormalMode
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Request, Result}
import models.UserAnswers
import queries.{CisIdQuery, VerifyCisIdQuery}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.verify.NoSubcontractorsAddedView

import java.util.UUID
import javax.inject.Inject

class NoSubcontractorsAddedController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  multiTabAction: MultiTabAction,
  val controllerComponents: MessagesControllerComponents,
  view: NoSubcontractorsAddedView
)(implicit appConfig: FrontendAppConfig)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad: Action[AnyContent] = (identify andThen getData andThen requireData) { implicit request =>
    renderPage(request.userAnswers, None)
  }

  def onPageLoadWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)) { implicit request =>
      renderPage(request.userAnswers, Some(flowId))
    }

  private def renderPage(userAnswers: UserAnswers, flowId: Option[UUID])(implicit request: Request[?]): Result = {
    val cisId =
      flowId
        .map(id => userAnswers.get(VerifyCisIdQuery(id.toString)))
        .getOrElse(userAnswers.get(CisIdQuery))

    cisId match {
      case Some(value) =>
        val addSubcontractorsUrl =
          if (appConfig.multiTabEnabled) {
            controllers.add.routes.TypeOfSubcontractorController.onPageLoadStart(value, NormalMode).url
          } else {
            controllers.add.routes.TypeOfSubcontractorController.onPageLoad(NormalMode).url
          }

        Ok(view(addSubcontractorsUrl, s"${appConfig.manageSubcontractorsUrl}/$value"))

      case None =>
        logger.error("[NoSubcontractorsAddedController][onPageLoad] - CisIdQuery missing from userAnswers")
        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
    }
  }
}
