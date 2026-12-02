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

package controllers.add

import controllers.actions.*
import forms.add.WorksReferenceNumberFormProvider
import models.Mode
import models.requests.DataRequest
import navigation.Navigator
import pages.add.{WorksReferenceNumberPage, WorksReferenceNumberYesNoPage}
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.YesOrNoPageGuardService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.SubcontractorNameExtractor
import views.html.add.WorksReferenceNumberView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class WorksReferenceNumberController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  formProvider: WorksReferenceNumberFormProvider,
  subcontractorNameExtractor: SubcontractorNameExtractor,
  multiTabAction: MultiTabAction,
  val controllerComponents: MessagesControllerComponents,
  yesOrNoPageGuardService: YesOrNoPageGuardService,
  view: WorksReferenceNumberView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  private val form = formProvider()

  private def recoveryRedirect =
    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())

  private def preparedForm(implicit request: DataRequest[?]) =
    request.userAnswers.get(WorksReferenceNumberPage).fold(form)(form.fill)

  def onPageLoad(mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData) { implicit request =>

      val yesOrNoPage       = WorksReferenceNumberYesNoPage
      val yesOrNoPageOption = request.userAnswers.get(WorksReferenceNumberYesNoPage)

      subcontractorNameExtractor
        .getSubcontractorName(request.userAnswers, mode)
        .fold {
          logger.error("[WorksReferenceNumberController][onPageLoad] - subcontractor name missing or invalid")
          recoveryRedirect
        } { subcontractorName =>
          val result =
            Ok(view(preparedForm, mode, subcontractorName, routes.WorksReferenceNumberController.onSubmit(mode)))
          yesOrNoPageGuardService.yesOrNoPageRoute(result, yesOrNoPageOption, yesOrNoPage, mode)
        }
    }

  def onSubmit(mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>
      subcontractorNameExtractor
        .getSubcontractorName(request.userAnswers, mode)
        .fold {
          logger.error("[WorksReferenceNumberController][onSubmit] - subcontractor name missing or invalid")
          Future.successful(recoveryRedirect)
        } { subcontractorName =>
          form
            .bindFromRequest()
            .fold(
              formWithErrors =>
                Future.successful(
                  BadRequest(
                    view(formWithErrors, mode, subcontractorName, routes.WorksReferenceNumberController.onSubmit(mode))
                  )
                ),
              value =>
                for {
                  updatedAnswers <- Future.fromTry(request.userAnswers.set(WorksReferenceNumberPage, value))
                  _              <- sessionRepository.set(updatedAnswers)
                } yield Redirect(navigator.nextPage(WorksReferenceNumberPage, mode, updatedAnswers))
            )
        }
    }

  def onPageLoadWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forJourney(flowId)) { implicit request =>
      val id           = flowId.toString
      val submitAction = routes.WorksReferenceNumberController.onSubmitWithId(flowId, mode)
      val yesOrNoPage  = WorksReferenceNumberYesNoPage(id)

      yesOrNoPageGuardService
        .redirectIfNotYes(request.userAnswers.get(yesOrNoPage), yesOrNoPage, mode)
        .getOrElse {
          subcontractorNameExtractor
            .getSubcontractorName(request.userAnswers, mode, id)
            .fold {
              logger.error("[WorksReferenceNumberController][onPageLoadWithId] - subcontractor name missing or invalid")
              recoveryRedirect
            } { subcontractorName =>
              val filledForm = request.userAnswers.get(WorksReferenceNumberPage(id)).fold(form)(form.fill)
              Ok(view(filledForm, mode, subcontractorName, submitAction))
            }
        }
    }

  def onSubmitWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forJourney(flowId)).async { implicit request =>
      val id           = flowId.toString
      val submitAction = routes.WorksReferenceNumberController.onSubmitWithId(flowId, mode)
      val yesOrNoPage  = WorksReferenceNumberYesNoPage(id)

      yesOrNoPageGuardService
        .redirectIfNotYes(request.userAnswers.get(yesOrNoPage), yesOrNoPage, mode)
        .fold {
          subcontractorNameExtractor
            .getSubcontractorName(request.userAnswers, mode, id)
            .fold {
              logger.error("[WorksReferenceNumberController][onSubmitWithId] - subcontractor name missing or invalid")
              Future.successful(recoveryRedirect)
            } { subcontractorName =>
              form
                .bindFromRequest()
                .fold(
                  formWithErrors =>
                    Future.successful(BadRequest(view(formWithErrors, mode, subcontractorName, submitAction))),
                  value =>
                    for {
                      updatedAnswers <- Future.fromTry(request.userAnswers.set(WorksReferenceNumberPage(id), value))
                      _              <- sessionRepository.set(updatedAnswers)
                    } yield Redirect(navigator.nextPage(WorksReferenceNumberPage(id), mode, updatedAnswers))
                )
            }
        }(Future.successful)
    }
}
