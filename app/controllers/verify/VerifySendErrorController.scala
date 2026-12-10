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

import controllers.actions.*
import models.UserAnswers
import play.api.Logging
import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Request, Result}
import queries.VerifyCisIdQuery
import services.VerificationService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.verify.VerifySendErrorView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class VerifySendErrorController @Inject() (
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  requireCisId: CisIdRequiredAction,
  multiTabAction: MultiTabAction,
  verificationService: VerificationService,
  val controllerComponents: MessagesControllerComponents,
  view: VerifySendErrorView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad: Action[AnyContent] = (identify andThen getData andThen requireData andThen requireCisId).async {
    implicit request => verificationService.resetUserAnswers(request.userAnswers).map(_ => Ok(view(request.cisId)))
  }

  def onPageLoadWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)).async {
      implicit request =>
        show(request.userAnswers, flowId)
    }

  private def show(userAnswers: UserAnswers, flowId: UUID)(implicit request: Request[?]): Future[Result] =
    userAnswers.get(VerifyCisIdQuery(flowId.toString)) match {
      case Some(cisId) =>
        verificationService
          .resetUserAnswers(userAnswers, Some(flowId.toString))
          .map(_ => Ok(view(cisId)))

      case None =>
        logger.error("[VerifySendErrorController][onPageLoadWithId] - VerifyCisIdQuery missing from userAnswers")
        Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
    }
}
