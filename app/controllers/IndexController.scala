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

package controllers

import config.FrontendAppConfig
import controllers.actions.DataRetrievalAction
import controllers.actions.IdentifierAction
import models.{NormalMode, UserAnswers}
import play.api.Logging
import play.api.i18n.I18nSupport
import play.api.mvc.Results.Redirect
import play.api.mvc.{Action, AnyContent, Call, MessagesControllerComponents}
import queries.CisIdQuery
import repositories.SessionRepository
import services.CisManageService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import controllers.add.routes as addSubcontractorRoutes
import utils.DefaultSubcontractorCleanupService

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

class IndexController @Inject() (
  val controllerComponents: MessagesControllerComponents,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  subcontractorCleanupService: DefaultSubcontractorCleanupService,
  override protected val sessionRepository: SessionRepository,
  override protected val cisManageService: CisManageService,
  frontendAppConfig: FrontendAppConfig
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with AgentClientChecks
    with Logging {

  def onPageLoad(): Action[AnyContent] = (identify andThen getData).async { implicit request =>

    val userAnswers = request.userAnswers match {
      case Some(existingAnswers) =>
        Future.fromTry(subcontractorCleanupService.clean(existingAnswers))
      case None                  =>
        Future.successful(UserAnswers(request.userId))
    }

    userAnswers
      .flatMap(answers => withAgentClientChecks(request.userId, request.isAgent, answers))
      .map {
        case Left(redirect) => redirect
        case Right(answers) => Redirect(addStart(answers))
      }
      .recover { case NonFatal(e) =>
        logger.error("[IndexController] onPageLoad failed", e)
        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
      }
  }

  private def addStart(answers: UserAnswers): Call = {
    val oldStart = addSubcontractorRoutes.TypeOfSubcontractorController.onPageLoad(NormalMode)
    if frontendAppConfig.multiTabEnabled then
      answers.get(CisIdQuery) match {
        case Some(cisId) =>
          addSubcontractorRoutes.TypeOfSubcontractorController.onPageLoadStart(cisId, NormalMode)
        case None        =>
          oldStart
      }
    else oldStart
  }

}
