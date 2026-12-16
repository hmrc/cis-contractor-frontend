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

package controllers.insufficient

import controllers.actions.*
import controllers.verify.CheckVerificationBatchReadinessController
import forms.insufficient.RemoveInsufficientSubcontractorNameYesNoFormProvider
import models.TypeOfSubcontractor.*
import models.requests.DataRequest
import models.{Mode, NormalMode, SubcontractorCurrentVerification, TypeOfSubcontractor, UserAnswers}
import pages.insufficient.{RemoveInsufficientSubcontractorNameYesNoForFlowPage, RemoveInsufficientSubcontractorNameYesNoPage}
import pages.verify.{CurrentVerificationBatchResponsePage, SelectSubcontractorPage, SelectSubcontractorsToReverifyPage, UnverifiedSubcontractorsPage}
import play.api.Logging
import play.api.data.Form
import play.api.i18n.{I18nSupport, Messages, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.VerificationService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.insufficient.RemoveInsufficientSubcontractorNameYesNoView

import java.util.UUID
import scala.util.{Success, Try}
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class RemoveInsufficientSubcontractorNameYesNoController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  verificationService: VerificationService,
  checkVerificationBatchReadinessController: CheckVerificationBatchReadinessController,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  formProvider: RemoveInsufficientSubcontractorNameYesNoFormProvider,
  multiTabAction: MultiTabAction,
  val controllerComponents: MessagesControllerComponents,
  view: RemoveInsufficientSubcontractorNameYesNoView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  private val form: Form[Boolean] = formProvider()

  private def recoveryRedirect =
    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())

  private def preparedForm(
    verificationResourceRef: Long,
    flowId: Option[String] = None
  )(implicit request: DataRequest[?]): Form[Boolean] =
    flowId match {
      case Some(id) =>
        request.userAnswers
          .get(RemoveInsufficientSubcontractorNameYesNoForFlowPage(id, verificationResourceRef))
          .fold(form)(form.fill)

      case None =>
        request.userAnswers
          .get(RemoveInsufficientSubcontractorNameYesNoPage(verificationResourceRef))
          .fold(form)(form.fill)
    }

  def onPageLoad(
    verificationResourceRef: Long = -1L,
    mode: Mode = NormalMode
  ): Action[AnyContent] =
    (identify andThen getData andThen requireData) { implicit request =>

      val subcontractorName =
        getSubcontractorName(request, verificationResourceRef)

      Ok(
        view(
          preparedForm(verificationResourceRef),
          mode,
          subcontractorName,
          verificationResourceRef
        )
      )
    }

  def onSubmit(
    verificationResourceRef: Long = -1L,
    mode: Mode = NormalMode
  ): Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>

      val subcontractorName =
        getSubcontractorName(request, verificationResourceRef)

      form
        .bindFromRequest()
        .fold(
          formWithErrors =>
            Future.successful(
              BadRequest(
                view(
                  formWithErrors,
                  mode,
                  subcontractorName,
                  verificationResourceRef
                )
              )
            ),
          value =>
            val subcontractorIdOpt = for {
              batch        <- request.userAnswers.get(CurrentVerificationBatchResponsePage)
              verification <- batch.verifications.find(_.verificationResourceRef.contains(verificationResourceRef))
              subId        <- verification.subcontractorId
            } yield subId.toString

            for {
              cleanedAnswers <-
                Future.fromTry(
                  if (value) {
                    removeSubcontractorFromSelection(
                      request.userAnswers,
                      verificationResourceRef,
                      subcontractorIdOpt
                    )
                  } else {
                    request.userAnswers.remove(
                      RemoveInsufficientSubcontractorNameYesNoPage(verificationResourceRef)
                    )
                  }
                )

              _ <- sessionRepository.set(cleanedAnswers)

              redirect <-
                if (value) {
                  deleteAndRedirect(cleanedAnswers, verificationResourceRef)
                } else {
                  Future.successful(
                    Redirect(
                      controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
                        .onPageLoad()
                    )
                  )
                }
            } yield redirect
        )
    }

  // DTR-9569 MultiTab onPageLoad
  def onPageLoadWithId(
    flowId: UUID,
    verificationResourceRef: Long = -1L,
    mode: Mode = NormalMode
  ): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)) { implicit request =>
      val id         = flowId.toString
      val formAction =
        Some(routes.RemoveInsufficientSubcontractorNameYesNoController.onSubmitWithId(flowId, verificationResourceRef))

      val subcontractorName =
        getSubcontractorName(request, verificationResourceRef, Some(id))

      Ok(
        view(
          preparedForm(verificationResourceRef, Some(id)),
          mode,
          subcontractorName,
          verificationResourceRef,
          formAction
        )
      )
    }

  def onSubmitWithId(
    flowId: UUID,
    verificationResourceRef: Long = -1L,
    mode: Mode = NormalMode
  ): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)).async {
      implicit request =>
        val id         = flowId.toString
        val formAction =
          Some(
            routes.RemoveInsufficientSubcontractorNameYesNoController.onSubmitWithId(flowId, verificationResourceRef)
          )

        val subcontractorName =
          getSubcontractorName(request, verificationResourceRef, Some(id))

        form
          .bindFromRequest()
          .fold(
            formWithErrors =>
              Future.successful(
                BadRequest(
                  view(
                    formWithErrors,
                    mode,
                    subcontractorName,
                    verificationResourceRef,
                    formAction
                  )
                )
              ),
            value =>
              val subcontractorIdOpt = for {
                batch        <- request.userAnswers.get(CurrentVerificationBatchResponsePage(id))
                verification <- batch.verifications.find(_.verificationResourceRef.contains(verificationResourceRef))
                subId        <- verification.subcontractorId
              } yield subId.toString

              for {
                cleanedAnswers <-
                  Future.fromTry(
                    if (value) {
                      removeSubcontractorFromSelection(
                        request.userAnswers,
                        verificationResourceRef,
                        subcontractorIdOpt,
                        Some(id)
                      )
                    } else {
                      request.userAnswers.remove(
                        RemoveInsufficientSubcontractorNameYesNoForFlowPage(id, verificationResourceRef)
                      )
                    }
                  )

                _ <- sessionRepository.set(cleanedAnswers)

                redirect <-
                  if (value) {
                    deleteAndRedirect(
                      cleanedAnswers,
                      verificationResourceRef,
                      Some(flowId)
                    )
                  } else {
                    Future.successful(
                      Redirect(
                        controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
                          .onPageLoadWithId(flowId)
                      )
                    )
                  }
              } yield redirect
          )
    }

  private def removeSubcontractorFromSelection(
    userAnswers: UserAnswers,
    verificationResourceRef: Long,
    subcontractorId: Option[String],
    flowId: Option[String] = None
  ): Try[UserAnswers] = {

    val selectPage =
      flowId
        .map(SelectSubcontractorPage.apply)
        .getOrElse(SelectSubcontractorPage)

    val reverifyPage =
      flowId
        .map(SelectSubcontractorsToReverifyPage.apply)
        .getOrElse(SelectSubcontractorsToReverifyPage)

    val withSelectionsRemoved =
      subcontractorId.fold[Try[UserAnswers]](Success(userAnswers)) { id =>
        for {
          afterSelect <-
            userAnswers
              .get(selectPage)
              .fold[Try[UserAnswers]](Success(userAnswers)) { selected =>
                userAnswers.set(
                  selectPage,
                  selected.filterNot(_.id == id)
                )
              }

          afterReverify <-
            afterSelect
              .get(reverifyPage)
              .fold[Try[UserAnswers]](Success(afterSelect)) { selected =>
                afterSelect.set(
                  reverifyPage,
                  selected.filterNot(_.id == id)
                )
              }
        } yield afterReverify
      }

    flowId match {
      case Some(id) =>
        withSelectionsRemoved.flatMap(
          _.remove(RemoveInsufficientSubcontractorNameYesNoForFlowPage(id, verificationResourceRef))
        )

      case None =>
        withSelectionsRemoved.flatMap(
          _.remove(RemoveInsufficientSubcontractorNameYesNoPage(verificationResourceRef))
        )
    }
  }

  private def deleteAndRedirect(
    userAnswers: UserAnswers,
    verificationResourceRef: Long,
    flowId: Option[UUID] = None
  )(implicit request: DataRequest[?]): Future[play.api.mvc.Result] =
    if (verificationResourceRef < 0) {
      logger.error(
        s"[RemoveInsufficientSubcontractorNameYesNoController][deleteAndRedirect] - invalid verificationResourceRef=$verificationResourceRef"
      )
      Future.successful(recoveryRedirect)
    } else {
      verificationService
        .deleteVerification(
          userAnswers,
          verificationResourceRef,
          flowId.map(_.toString)
        )
        .flatMap {
          case response if response.verificationsCounter.exists(_ > 0) =>
            checkVerificationBatchReadiness(flowId).flatMap {
              case Some(updatedAnswers) =>
                verificationService
                  .refreshNewestVerificationBatch(
                    updatedAnswers,
                    flowId.map(_.toString)
                  )
                  .map { _ =>
                    val redirect = flowId match {
                      case Some(id) =>
                        controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
                          .onPageLoadWithId(id)

                      case None =>
                        controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
                          .onPageLoad()
                    }

                    Redirect(redirect)
                  }

              case None =>
                logger.error(
                  s"[RemoveInsufficientSubcontractorNameYesNoController][deleteAndRedirect] - batch readiness check failed, verificationResourceRef=$verificationResourceRef"
                )
                Future.successful(recoveryRedirect)
            }

          case response if response.verificationsCounter.contains(0L) =>
            verificationService
              .getCurrentVerificationBatch(
                userAnswers,
                flowId.map(_.toString)
              )
              .flatMap { updatedAnswers =>
                refreshNewestBatchAndRedirectToVerificationSelection(
                  updatedAnswers,
                  flowId
                )
              }

          case _ =>
            logger.error(
              s"[RemoveInsufficientSubcontractorNameYesNoController][deleteAndRedirect] - unexpected verificationsCounter, verificationResourceRef=$verificationResourceRef"
            )
            Future.successful(recoveryRedirect)
        }
        .recover { case e =>
          logger.error(
            s"[RemoveInsufficientSubcontractorNameYesNoController][deleteAndRedirect] Failed to delete verificationResourceRef=$verificationResourceRef",
            e
          )
          recoveryRedirect
        }
    }

  private def checkVerificationBatchReadiness(
    flowId: Option[UUID] = None
  )(implicit request: DataRequest[?]): Future[Option[UserAnswers]] =
    sessionRepository
      .get(request.userId)
      .flatMap {
        case Some(updatedAnswers) =>
          logger.info("Remove Insufficient verification batch readiness check")

          checkVerificationBatchReadinessController
            .updateVerificationBatchReadiness(
              updatedAnswers,
              flowId.map(_.toString)
            )

        case None =>
          Future.successful(None)
      }

  private def refreshNewestBatchAndRedirectToVerificationSelection(
    userAnswers: UserAnswers,
    flowId: Option[UUID] = None
  )(implicit request: DataRequest[?]): Future[play.api.mvc.Result] =
    verificationService
      .refreshNewestVerificationBatch(userAnswers, flowId.map(_.toString))
      .map { updatedAnswers =>

        val hasUnverified = flowId match {
          case Some(id) =>
            updatedAnswers
              .get(UnverifiedSubcontractorsPage(id.toString))
              .exists(_.nonEmpty)

          case None =>
            updatedAnswers
              .get(UnverifiedSubcontractorsPage)
              .exists(_.nonEmpty)
        }

        val redirect = flowId match {
          case Some(id) =>
            if (hasUnverified) {
              controllers.verify.routes.SelectSubcontractorController
                .onPageLoadWithId(id, NormalMode)
            } else {
              controllers.verify.routes.SelectSubcontractorsToReverifyController
                .onPageLoadWithId(id, NormalMode)
            }

          case None =>
            if (hasUnverified) {
              controllers.verify.routes.SelectSubcontractorController
                .onPageLoad(NormalMode)
            } else {
              controllers.verify.routes.SelectSubcontractorsToReverifyController
                .onPageLoad(NormalMode)
            }
        }

        Redirect(redirect)
      }

  private def getSubcontractorName(
    request: DataRequest[?],
    verificationResourceRef: Long,
    flowId: Option[String] = None
  )(implicit messages: Messages): String =
    nameFromCurrentBatch(request, verificationResourceRef, flowId)
      .getOrElse(messages("verify.noName"))

  private def nameFromCurrentBatch(
    request: DataRequest[?],
    verificationResourceRef: Long,
    flowId: Option[String] = None
  ): Option[String] =
    if (verificationResourceRef < 0) {
      None
    } else {
      val page =
        flowId
          .map(CurrentVerificationBatchResponsePage.apply)
          .getOrElse(CurrentVerificationBatchResponsePage)

      for {
        batch         <- request.userAnswers.get(page)
        verification  <- batch.verifications.find(_.verificationResourceRef.contains(verificationResourceRef))
        subId         <- verification.subcontractorId
        subcontractor <- batch.subcontractors.find(_.subcontractorId == subId)
        name          <- displayName(subcontractor)
      } yield name
    }

  private def displayName(sub: SubcontractorCurrentVerification): Option[String] = {
    val first              = sub.firstName.map(_.trim).filter(_.nonEmpty)
    val surname            = sub.surname.map(_.trim).filter(_.nonEmpty)
    val trading            = sub.tradingName.map(_.trim).filter(_.nonEmpty)
    val partnershipTrading = sub.partnershipTradingName.map(_.trim).filter(_.nonEmpty)

    val individualName =
      surname.map { s =>
        first.map(f => s"$f $s").getOrElse(s)
      }

    sub.subcontractorType.flatMap(TypeOfSubcontractor.enumerable.withName) match {
      case Some(Individualorsoletrader) => individualName.orElse(trading)
      case Some(Limitedcompany)         => trading
      case Some(Trust)                  => trading
      case Some(Partnership)            => partnershipTrading.orElse(trading)
      case _                            => partnershipTrading.orElse(trading).orElse(individualName)
    }
  }
}
