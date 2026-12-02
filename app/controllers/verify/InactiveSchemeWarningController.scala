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
import queries.{CisIdQuery, VerifyCisIdQuery}
import pages.verify.NewestVerificationBatchResponsePage
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Request, Result}
import models.UserAnswers
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.verify.InactiveSchemeWarningView

import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject

class InactiveSchemeWarningController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  multiTabAction: MultiTabAction,
  val controllerComponents: MessagesControllerComponents,
  view: InactiveSchemeWarningView
)(implicit appConfig: FrontendAppConfig)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad: Action[AnyContent] = (identify andThen getData andThen requireData) { implicit request =>
    renderWarning(request.userAnswers, None)
  }

  def onPageLoadWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)) { implicit request =>
      renderWarning(request.userAnswers, Some(flowId))
    }

  private def renderWarning(userAnswers: UserAnswers, flowId: Option[UUID])(implicit request: Request[?]): Result = {
    val newestPage  =
      flowId.map(id => NewestVerificationBatchResponsePage(id.toString)).getOrElse(NewestVerificationBatchResponsePage)
    val cisId       = flowId
      .map(id => userAnswers.get(VerifyCisIdQuery(id.toString)))
      .flatten
      .orElse(userAnswers.get(CisIdQuery))
    val continueUrl =
      flowId
        .map(id => controllers.verify.routes.NewestVerificationBatchController.onContinueWithId(id).url)
        .getOrElse(controllers.verify.routes.NewestVerificationBatchController.onContinue.url)

    userAnswers.get(newestPage) match {
      case Some(response) if isSchemeInactive(response) =>
        cisId match {
          case Some(value) =>
            Ok(view(s"${appConfig.manageSubcontractorsUrl}/$value", continueUrl))
          case None        =>
            logger.error(
              "[InactiveSchemeWarningController][onPageLoad] - CisIdQuery missing from userAnswers"
            )
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }

      case _ =>
        logger.error(
          "[InactiveSchemeWarningController][onPageLoad] - NewestVerificationBatchResponsePage missing or scheme not inactive"
        )
        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
    }
  }

  private def isSchemeInactive(
    response: models.response.GetNewestVerificationBatchResponse
  ): Boolean =
    response.monthlyReturn.exists(
      _.decNoMoreSubPayments.contains("Y")
    ) &&
      response.monthlyReturnSubmission
        .flatMap(_.submissionRequestDate)
        .exists { submissionDate =>
          LocalDateTime
            .now()
            .isBefore(
              submissionDate.plusMonths(6)
            )
        }
}
