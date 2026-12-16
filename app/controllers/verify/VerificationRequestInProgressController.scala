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
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import queries.{CisIdQuery, VerifyCisIdQuery}
import services.VerificationService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.verify.VerificationRequestInProgressView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class VerificationRequestInProgressController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  multiTabAction: MultiTabAction,
  verificationService: VerificationService,
  val controllerComponents: MessagesControllerComponents,
  view: VerificationRequestInProgressView
)(implicit appConfig: FrontendAppConfig, ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad: Action[AnyContent] = (identify andThen getData andThen requireData).async { implicit request =>
    request.userAnswers.get(CisIdQuery) match {
      case Some(cisId) =>
        val manageSubcontractorsUrl =
          s"${appConfig.manageSubcontractorsUrl}/$cisId"
        verificationService.resetUserAnswers(request.userAnswers).map(_ => Ok(view(manageSubcontractorsUrl)))

      case None =>
        logger.error(
          "[VerificationRequestInProgressController][onPageLoad] - CisIdQuery missing from userAnswers"
        )
        Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
    }
  }

  def onPageLoadWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)).async {
      implicit request =>
        request.userAnswers.get(VerifyCisIdQuery(flowId.toString)) match {
          case Some(cisId) =>
            val manageSubcontractorsUrl =
              s"${appConfig.manageSubcontractorsUrl}/$cisId"
            verificationService
              .resetUserAnswers(request.userAnswers, Some(flowId.toString))
              .map(_ => Ok(view(manageSubcontractorsUrl)))

          case None =>
            logger.error(
              "[VerificationRequestInProgressController][onPageLoadWithId] - VerifyCisIdQuery missing from userAnswers"
            )
            Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
        }
    }
}
