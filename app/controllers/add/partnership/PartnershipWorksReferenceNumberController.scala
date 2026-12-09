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

package controllers.add.partnership

import controllers.actions.*
import controllers.helpers.SubcontractorNameDisplayHelper
import forms.add.partnership.PartnershipWorksReferenceNumberFormProvider
import models.Mode
import navigation.Navigator
import pages.add.partnership.{PartnershipWorksReferenceNumberPage, PartnershipWorksReferenceNumberYesNoPage}
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.YesOrNoPageGuardService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.add.partnership.PartnershipWorksReferenceNumberView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class PartnershipWorksReferenceNumberController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  sharedSubcontractorJourneyAction: SharedSubcontractorJourneyAction,
  formProvider: PartnershipWorksReferenceNumberFormProvider,
  val controllerComponents: MessagesControllerComponents,
  yesOrNoPageGuardService: YesOrNoPageGuardService,
  view: PartnershipWorksReferenceNumberView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  val form = formProvider()

  def onPageLoad(mode: Mode): Action[AnyContent] = (identify andThen getData andThen requireData) { implicit request =>
    val yesOrNoPage       = PartnershipWorksReferenceNumberYesNoPage
    val yesOrNoPageOption = request.userAnswers.get(PartnershipWorksReferenceNumberYesNoPage)
    val submitAction      = routes.PartnershipWorksReferenceNumberController.onSubmit(mode)

    SubcontractorNameDisplayHelper
      .getPartnershipDisplayName(request.userAnswers, mode)
      .map { partnershipName =>
        val preparedForm = request.userAnswers.get(PartnershipWorksReferenceNumberPage) match {
          case None        => form
          case Some(value) => form.fill(value)
        }
        val result       = Ok(view(preparedForm, mode, partnershipName, submitAction))
        yesOrNoPageGuardService.yesOrNoPageRoute(result, yesOrNoPageOption, yesOrNoPage, mode)
      }
      .getOrElse {
        logger.error(
          s"[PartnershipWorksReferenceNumberController][onPageLoad] - PartnershipNamePage missing from userAnswers"
        )
        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
      }
  }

  def onSubmit(mode: Mode): Action[AnyContent] = (identify andThen getData andThen requireData).async {
    implicit request =>
      val submitAction = routes.PartnershipWorksReferenceNumberController.onSubmit(mode)
      SubcontractorNameDisplayHelper
        .getPartnershipDisplayName(request.userAnswers, mode)
        .map { partnershipName =>
          form
            .bindFromRequest()
            .fold(
              formWithErrors =>
                Future.successful(BadRequest(view(formWithErrors, mode, partnershipName, submitAction))),
              value =>
                for {
                  updatedAnswers <- Future.fromTry(request.userAnswers.set(PartnershipWorksReferenceNumberPage, value))
                  _              <- sessionRepository.set(updatedAnswers)
                } yield Redirect(navigator.nextPage(PartnershipWorksReferenceNumberPage, mode, updatedAnswers))
            )
        }
        .getOrElse {
          logger.error(
            s"[PartnershipWorksReferenceNumberController][onSubmit] - PartnershipNamePage missing from userAnswers"
          )
          Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
        }
  }

  def onPageLoadWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    sharedSubcontractorJourneyAction(flowId, mode) { namespace => implicit request =>
      val id                = flowId.toString
      val yesOrNoPage       = PartnershipWorksReferenceNumberYesNoPage(id, namespace)
      val yesOrNoPageOption = request.userAnswers.get(yesOrNoPage)

      if (!yesOrNoPageOption.contains(true)) {
        yesOrNoPageGuardService.yesOrNoPageRoute(
          Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()),
          yesOrNoPageOption,
          yesOrNoPage,
          mode
        )
      } else {
        SubcontractorNameDisplayHelper
          .getPartnershipDisplayName(request.userAnswers, mode, id, namespace)
          .map { partnershipName =>
            val page         = PartnershipWorksReferenceNumberPage(id, namespace)
            val preparedForm = request.userAnswers.get(page).fold(form)(form.fill)
            Ok(
              view(
                preparedForm,
                mode,
                partnershipName,
                routes.PartnershipWorksReferenceNumberController.onSubmitWithId(flowId, mode)
              )
            )
          }
          .getOrElse {
            logger.error(
              s"[PartnershipWorksReferenceNumberController][onPageLoadWithId] - PartnershipNamePage missing from userAnswers"
            )
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          }
      }
    }

  def onSubmitWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    sharedSubcontractorJourneyAction.async(flowId, mode) { namespace => implicit request =>
      val id                = flowId.toString
      val submitAction      = routes.PartnershipWorksReferenceNumberController.onSubmitWithId(flowId, mode)
      val yesOrNoPage       = PartnershipWorksReferenceNumberYesNoPage(id, namespace)
      val yesOrNoPageOption = request.userAnswers.get(yesOrNoPage)

      if (!yesOrNoPageOption.contains(true)) {
        Future.successful(
          yesOrNoPageGuardService.yesOrNoPageRoute(
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()),
            yesOrNoPageOption,
            yesOrNoPage,
            mode
          )
        )
      } else {
        SubcontractorNameDisplayHelper
          .getPartnershipDisplayName(request.userAnswers, mode, id, namespace)
          .map { partnershipName =>
            form
              .bindFromRequest()
              .fold(
                formWithErrors =>
                  Future.successful(BadRequest(view(formWithErrors, mode, partnershipName, submitAction))),
                value =>
                  for {
                    updatedAnswers <-
                      Future.fromTry(
                        request.userAnswers.set(PartnershipWorksReferenceNumberPage(id, namespace), value)
                      )
                    _              <- sessionRepository.set(updatedAnswers)
                  } yield Redirect(
                    navigator.nextPage(PartnershipWorksReferenceNumberPage(id, namespace), mode, updatedAnswers)
                  )
              )
          }
          .getOrElse {
            logger.error(
              s"[PartnershipWorksReferenceNumberController][onSubmitWithId] - PartnershipNamePage missing from userAnswers"
            )
            Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
          }
      }
    }
}
