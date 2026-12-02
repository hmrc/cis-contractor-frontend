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
import forms.add.IndividualPhoneNumberFormProvider
import models.{FinalValidationMode, Mode}
import models.contact.ContactMethodOptions
import navigation.Navigator
import pages.add.{IndividualContactMethodOptionsPage, IndividualPhoneNumberPage}
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.add.IndividualPhoneNumberView
import utils.SubcontractorNameExtractor

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class IndividualPhoneNumberController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  formProvider: IndividualPhoneNumberFormProvider,
  subcontractorNameExtractor: SubcontractorNameExtractor,
  multiTabAction: MultiTabAction,
  val controllerComponents: MessagesControllerComponents,
  view: IndividualPhoneNumberView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  val form = formProvider()

  def onPageLoad(mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData) { implicit request =>

      val contactOption     = request.userAnswers.get(IndividualContactMethodOptionsPage)
      val subcontractorName = subcontractorNameExtractor.getSubcontractorName(request.userAnswers, mode)

      val phoneIsAvailable =
        mode == FinalValidationMode ||
          contactOption.exists(_.contains(ContactMethodOptions.Phone))

      (subcontractorName, phoneIsAvailable) match {
        case (Some(subcontractorName), true) =>
          val preparedForm = request.userAnswers.get(IndividualPhoneNumberPage) match {
            case None        => form
            case Some(value) => form.fill(value)
          }
          Ok(
            view(
              preparedForm,
              mode,
              subcontractorName,
              controllers.add.routes.IndividualPhoneNumberController.onSubmit(mode)
            )
          )

        case (Some(_), false) =>
          Redirect(controllers.add.routes.IndividualContactMethodOptionsController.onPageLoad(mode))
        case _                =>
          logger.error("[IndividualPhoneNumberController][onPageLoad] - subcontractor name missing from userAnswers")
          Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
      }
    }

  def onSubmit(mode: Mode): Action[AnyContent] = (identify andThen getData andThen requireData).async {
    implicit request =>

      val contactOption     = request.userAnswers.get(IndividualContactMethodOptionsPage)
      val subcontractorName = subcontractorNameExtractor.getSubcontractorName(request.userAnswers, mode)

      val phoneIsAvailable =
        mode == FinalValidationMode ||
          contactOption.exists(_.contains(ContactMethodOptions.Phone))

      (for {
        subcontractorName <- subcontractorName
        if phoneIsAvailable
      } yield form
        .bindFromRequest()
        .fold(
          formWithErrors =>
            Future.successful(
              BadRequest(
                view(
                  formWithErrors,
                  mode,
                  subcontractorName,
                  controllers.add.routes.IndividualPhoneNumberController.onSubmit(mode)
                )
              )
            ),
          value =>
            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(IndividualPhoneNumberPage, value))
              _              <- sessionRepository.set(updatedAnswers)
            } yield Redirect(navigator.nextPage(IndividualPhoneNumberPage, mode, updatedAnswers))
        ))
        .getOrElse {
          logger.error(
            "[IndividualPhoneNumberController][onSubmit] - subcontractor name missing or phone not selected"
          )
          Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
        }
  }

  def onPageLoadWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forJourney(flowId)) { implicit request =>
      val id                = flowId.toString
      val contactOption     = request.userAnswers.get(IndividualContactMethodOptionsPage(id))
      val subcontractorName = subcontractorNameExtractor.getSubcontractorName(request.userAnswers, mode, id)
      val phoneIsAvailable  = contactOption.exists(_.contains(ContactMethodOptions.Phone))

      (subcontractorName, phoneIsAvailable) match {
        case (Some(name), true) =>
          val page         = IndividualPhoneNumberPage(id)
          val preparedForm = request.userAnswers.get(page).fold(form)(form.fill)
          Ok(
            view(
              preparedForm,
              mode,
              name,
              controllers.add.routes.IndividualPhoneNumberController.onSubmitWithId(flowId, mode)
            )
          )
        case (Some(_), false)   =>
          Redirect(controllers.add.routes.IndividualContactMethodOptionsController.onPageLoadWithId(flowId, mode))
        case _                  =>
          logger.error(
            "[IndividualPhoneNumberController][onPageLoadWithId] - subcontractor name missing from userAnswers"
          )
          Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
      }
    }

  def onSubmitWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forJourney(flowId)).async { implicit request =>
      val id                = flowId.toString
      val submitAction      = controllers.add.routes.IndividualPhoneNumberController.onSubmitWithId(flowId, mode)
      val contactOption     = request.userAnswers.get(IndividualContactMethodOptionsPage(id))
      val subcontractorName = subcontractorNameExtractor.getSubcontractorName(request.userAnswers, mode, id)
      val phoneIsAvailable  = contactOption.exists(_.contains(ContactMethodOptions.Phone))

      (for {
        name <- subcontractorName
        if phoneIsAvailable
      } yield form
        .bindFromRequest()
        .fold(
          formWithErrors => Future.successful(BadRequest(view(formWithErrors, mode, name, submitAction))),
          value =>
            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(IndividualPhoneNumberPage(id), value))
              _              <- sessionRepository.set(updatedAnswers)
            } yield Redirect(navigator.nextPage(IndividualPhoneNumberPage(id), mode, updatedAnswers))
        ))
        .getOrElse {
          logger.error(
            "[IndividualPhoneNumberController][onSubmitWithId] - subcontractor name missing or phone not selected"
          )
          Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
        }
    }
}
