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
import models.UserAnswers
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Request, Result}
import queries.{CisIdQuery, VerifyCisIdQuery}
import services.VerificationService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.verify.VerificationNotSubmittedWarningView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class VerificationNotSubmittedWarningController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  verificationService: VerificationService,
  multiTabAction: MultiTabAction,
  val controllerComponents: MessagesControllerComponents,
  view: VerificationNotSubmittedWarningView,
  appConfig: FrontendAppConfig
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad: Action[AnyContent] = (identify andThen getData andThen requireData).async { implicit request =>
    show(request.userAnswers, None)
  }

  def onPageLoadWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)).async {
      implicit request =>
        show(request.userAnswers, Some(flowId))
    }

  private def show(userAnswers: UserAnswers, flowId: Option[UUID])(implicit request: Request[?]): Future[Result] =
    cisId(userAnswers, flowId) match {
      case Some(value) =>
        val manageSubcontractorsUrl = s"${appConfig.manageSubcontractorsUrl}/$value"
        reset(userAnswers, flowId).map(_ => Ok(view(manageSubcontractorsUrl, appConfig.cisGeneralEnquiries)))

      case None =>
        logger.error(
          "[VerificationNotSubmittedWarningController][onPageLoad] - CisIdQuery missing from userAnswers"
        )
        Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
    }

  private def cisId(userAnswers: UserAnswers, flowId: Option[UUID]): Option[String] =
    flowId match {
      case Some(id) => userAnswers.get(VerifyCisIdQuery(id.toString))
      case None     => userAnswers.get(CisIdQuery)
    }

  private def reset(userAnswers: UserAnswers, flowId: Option[UUID]): Future[Unit] =
    flowId match {
      case Some(id) => verificationService.resetUserAnswers(userAnswers, Some(id.toString))
      case None     => verificationService.resetUserAnswers(userAnswers)
    }
}
