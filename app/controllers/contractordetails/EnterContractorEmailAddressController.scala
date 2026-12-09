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

package controllers.contractordetails

import controllers.actions.*
import forms.contractordetails.EnterContractorEmailAddressFormProvider
import models.Mode
import navigation.Navigator
import pages.contractordetails.{AddEmailAddressYesNoPage, EnterContractorEmailAddressPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.contractordetails.EnterContractorEmailAddressView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class EnterContractorEmailAddressController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  multiTabAction: MultiTabAction,
  formProvider: EnterContractorEmailAddressFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: EnterContractorEmailAddressView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form: Form[String] = formProvider()

  def onPageLoad(mode: Mode): Action[AnyContent] = (identify andThen getData andThen requireData) { implicit request =>
    if (!request.userAnswers.get(AddEmailAddressYesNoPage).contains(true)) {
      Redirect(controllers.contractordetails.routes.AddEmailAddressYesNoController.onPageLoad(mode))
    } else {
      val preparedForm = request.userAnswers.get(EnterContractorEmailAddressPage) match {
        case None        => form
        case Some(value) => form.fill(value)
      }

      Ok(
        view(
          preparedForm,
          mode,
          controllers.contractordetails.routes.EnterContractorEmailAddressController.onSubmit(mode)
        )
      )
    }
  }

  def onSubmit(mode: Mode): Action[AnyContent] = (identify andThen getData andThen requireData).async {
    implicit request =>
      form
        .bindFromRequest()
        .fold(
          formWithErrors =>
            Future.successful(
              BadRequest(
                view(
                  formWithErrors,
                  mode,
                  controllers.contractordetails.routes.EnterContractorEmailAddressController.onSubmit(mode)
                )
              )
            ),
          value =>
            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(EnterContractorEmailAddressPage, value))
              _              <- sessionRepository.set(updatedAnswers)
            } yield Redirect(navigator.nextPage(EnterContractorEmailAddressPage, mode, updatedAnswers))
        )
  }

  def onPageLoadWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forContractorDetailsJourney(flowId)) {
      implicit request =>
        val id = flowId.toString

        if (!request.userAnswers.get(AddEmailAddressYesNoPage(id)).contains(true)) {
          Redirect(
            controllers.contractordetails.routes.AddEmailAddressYesNoController.onPageLoadWithId(flowId, mode)
          )
        } else {
          val page         = EnterContractorEmailAddressPage(id)
          val preparedForm = request.userAnswers.get(page).fold(form)(form.fill)

          Ok(
            view(
              preparedForm,
              mode,
              controllers.contractordetails.routes.EnterContractorEmailAddressController
                .onSubmitWithId(flowId, mode)
            )
          )
        }
    }

  def onSubmitWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forContractorDetailsJourney(flowId)).async {
      implicit request =>
        val id   = flowId.toString
        val page = EnterContractorEmailAddressPage(id)

        form
          .bindFromRequest()
          .fold(
            formWithErrors =>
              Future.successful(
                BadRequest(
                  view(
                    formWithErrors,
                    mode,
                    controllers.contractordetails.routes.EnterContractorEmailAddressController
                      .onSubmitWithId(flowId, mode)
                  )
                )
              ),
            value =>
              for {
                updatedAnswers <- Future.fromTry(request.userAnswers.set(page, value))
                _              <- sessionRepository.set(updatedAnswers)
              } yield Redirect(navigator.nextPage(page, mode, updatedAnswers))
          )
    }
}
