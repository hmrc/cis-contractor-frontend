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
import forms.add.IndividualNamesOptionsFormProvider
import models.JourneyNamespace.AmendSubcontractor
import models.add.IndividualNamesOptions
import models.{AmendMode, Mode}
import navigation.Navigator
import pages.QuestionPage
import pages.add.{IndividualNamesOptionsPage, SubcontractorNamePage, TradingNameOfSubcontractorPage}
import pages.amend.IndividualNamesOptionsAmendPage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.add.IndividualNamesOptionsView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class IndividualNamesOptionsController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  sharedSubcontractorJourneyAction: SharedSubcontractorJourneyAction,
  formProvider: IndividualNamesOptionsFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: IndividualNamesOptionsView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form = formProvider()

  def onPageLoad(mode: Mode): Action[AnyContent] = (identify andThen getData andThen requireData) { implicit request =>

    val preparedForm = request.userAnswers.get(IndividualNamesOptionsPage) match {
      case None        => form
      case Some(value) => form.fill(value)
    }

    Ok(view(preparedForm, mode))
  }

  def onSubmit(mode: Mode): Action[AnyContent] = (identify andThen getData andThen requireData).async {
    implicit request =>
      form
        .bindFromRequest()
        .fold(
          formWithErrors => Future.successful(BadRequest(view(formWithErrors, mode))),
          value =>

            val ua = request.userAnswers

            val pageToUpdate: QuestionPage[Set[IndividualNamesOptions]] =
              (mode, ua.get(SubcontractorNamePage), ua.get(TradingNameOfSubcontractorPage)) match {
                case (AmendMode, Some(_), Some(_)) if value.size == 1 => IndividualNamesOptionsAmendPage
                case _                                                =>
                  IndividualNamesOptionsPage
              }

            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(pageToUpdate, value))
              _              <- sessionRepository.set(updatedAnswers)
            } yield Redirect(navigator.nextPage(IndividualNamesOptionsPage, mode, updatedAnswers))
        )
  }

  // Multi-tab
  def onPageLoadWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    sharedSubcontractorJourneyAction(flowId, mode) { namespace => implicit request =>

      val id   = flowId.toString
      val page = IndividualNamesOptionsPage(id, namespace)

      val preparedForm = request.userAnswers.get(page) match {
        case None        => form
        case Some(value) => form.fill(value)
      }

      Ok(view(preparedForm, mode, Some(flowId)))
    }

  def onSubmitWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    sharedSubcontractorJourneyAction.async(flowId, mode) { namespace => implicit request =>

      val id = flowId.toString

      form
        .bindFromRequest()
        .fold(
          formWithErrors => Future.successful(BadRequest(view(formWithErrors, mode, Some(flowId)))),
          value =>
            val pageToUpdate: QuestionPage[Set[IndividualNamesOptions]] =
              (
                mode,
                request.userAnswers.get(SubcontractorNamePage(id, namespace)),
                request.userAnswers.get(TradingNameOfSubcontractorPage(id, namespace))
              ) match {
                case (AmendMode, Some(_), Some(_)) if value.size == 1 =>
                  IndividualNamesOptionsAmendPage(id, AmendSubcontractor)
                case _                                                =>
                  IndividualNamesOptionsPage(id, namespace)
              }

            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(pageToUpdate, value))
              _              <- sessionRepository.set(updatedAnswers)
            } yield Redirect(navigator.nextPage(pageToUpdate, mode, updatedAnswers))
        )
    }
}
