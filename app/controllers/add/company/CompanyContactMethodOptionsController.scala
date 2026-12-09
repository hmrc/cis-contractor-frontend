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

package controllers.add.company

import controllers.actions.*
import forms.add.company.CompanyContactMethodOptionsFormProvider
import models.Mode
import navigation.Navigator
import pages.add.company.{AddCompanyContactMethodsYesNoPage, CompanyContactMethodOptionsPage}
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.YesOrNoPageGuardService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import controllers.helpers.SubcontractorNameDisplayHelper
import views.html.add.company.CompanyContactMethodOptionsView

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class CompanyContactMethodOptionsController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  sharedSubcontractorJourneyAction: SharedSubcontractorJourneyAction,
  formProvider: CompanyContactMethodOptionsFormProvider,
  val controllerComponents: MessagesControllerComponents,
  yesOrNoPageGuardService: YesOrNoPageGuardService,
  view: CompanyContactMethodOptionsView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  val form = formProvider()

  def onPageLoad(mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData) { implicit request =>

      val yesOrNoPage       = AddCompanyContactMethodsYesNoPage
      val yesOrNoPageOption = request.userAnswers.get(AddCompanyContactMethodsYesNoPage)
      val submitAction      = routes.CompanyContactMethodOptionsController.onSubmit(mode)

      SubcontractorNameDisplayHelper
        .getCompanyDisplayName(request.userAnswers, mode)
        .map { companyName =>
          val preparedForm = request.userAnswers.get(CompanyContactMethodOptionsPage) match {
            case None        => form
            case Some(value) => form.fill(value)
          }

          val result = Ok(view(preparedForm, mode, companyName, submitAction))
          yesOrNoPageGuardService.yesOrNoPageRoute(
            result,
            yesOrNoPageOption,
            yesOrNoPage,
            mode
          )
        }
        .getOrElse {
          logger.error(
            "[CompanyContactMethodOptionsController][onPageLoad] - CompanyNamePage missing from userAnswers"
          )
          Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }
    }

  def onSubmit(mode: Mode): Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>

      val submitAction = routes.CompanyContactMethodOptionsController.onSubmit(mode)

      SubcontractorNameDisplayHelper
        .getCompanyDisplayName(request.userAnswers, mode)
        .map { companyName =>
          form
            .bindFromRequest()
            .fold(
              formWithErrors =>
                Future.successful(
                  BadRequest(
                    view(
                      formWithErrors,
                      mode,
                      companyName,
                      submitAction
                    )
                  )
                ),
              value =>
                for {
                  updatedAnswers <-
                    Future.fromTry(
                      request.userAnswers.set(
                        CompanyContactMethodOptionsPage,
                        value
                      )
                    )
                  _              <- sessionRepository.set(updatedAnswers)
                } yield Redirect(
                  navigator.nextPage(
                    CompanyContactMethodOptionsPage,
                    mode,
                    updatedAnswers
                  )
                )
            )
        }
        .getOrElse {
          logger.error(
            "[CompanyContactMethodOptionsController][onSubmit] - CompanyNamePage missing from userAnswers"
          )
          Future.successful(
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          )
        }
    }

  def onPageLoadWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    sharedSubcontractorJourneyAction(flowId, mode) { namespace => implicit request =>
      val id                = flowId.toString
      val yesOrNoPage       = AddCompanyContactMethodsYesNoPage(id, namespace)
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
          .getCompanyDisplayName(request.userAnswers, mode, id, namespace)
          .map { companyName =>
            val page         = CompanyContactMethodOptionsPage(id, namespace)
            val preparedForm = request.userAnswers.get(page).fold(form)(form.fill)

            Ok(
              view(
                preparedForm,
                mode,
                companyName,
                routes.CompanyContactMethodOptionsController.onSubmitWithId(flowId, mode)
              )
            )
          }
          .getOrElse {
            logger.error(
              "[CompanyContactMethodOptionsController][onPageLoadWithId] - CompanyNamePage missing from userAnswers"
            )
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          }
      }
    }

  def onSubmitWithId(flowId: UUID, mode: Mode): Action[AnyContent] =
    sharedSubcontractorJourneyAction.async(flowId, mode) { namespace => implicit request =>

      val id                = flowId.toString
      val submitAction      = routes.CompanyContactMethodOptionsController.onSubmitWithId(flowId, mode)
      val yesOrNoPage       = AddCompanyContactMethodsYesNoPage(id, namespace)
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
          .getCompanyDisplayName(request.userAnswers, mode, id, namespace)
          .map { companyName =>
            form
              .bindFromRequest()
              .fold(
                formWithErrors =>
                  Future.successful(
                    BadRequest(
                      view(
                        formWithErrors,
                        mode,
                        companyName,
                        submitAction
                      )
                    )
                  ),
                value =>
                  for {
                    updatedAnswers <-
                      Future.fromTry(
                        request.userAnswers.set(
                          CompanyContactMethodOptionsPage(id, namespace),
                          value
                        )
                      )
                    _              <- sessionRepository.set(updatedAnswers)
                  } yield Redirect(
                    navigator.nextPage(
                      CompanyContactMethodOptionsPage(id, namespace),
                      mode,
                      updatedAnswers
                    )
                  )
              )
          }
          .getOrElse {
            logger.error(
              "[CompanyContactMethodOptionsController][onSubmitWithId] - CompanyNamePage missing from userAnswers"
            )
            Future.successful(
              Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
            )
          }
      }
    }
}
