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

package controllers.finalvalidations

import controllers.actions.*
import models.finalvalidation.*
import models.JourneyNamespace.SubcontractorFinalValidation
import navigation.finalvalidation.FinalValidationNavigator
import pages.finalvalidation.*
import queries.CisIdQuery
import play.api.Logging
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import repositories.SessionRepository
import services.finalvalidation.FinalValidationDraftService
import services.FinalValidationSubcontractorService
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import uk.gov.hmrc.play.http.HeaderCarrierConverter

import java.util.UUID
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class FinalValidationChangeController @Inject() (
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  requireCisId: CisIdRequiredAction,
  multiTabAction: MultiTabAction,
  finalValidationDraftService: FinalValidationDraftService,
  finalValidationSubcontractorService: FinalValidationSubcontractorService,
  finalValidationNavigator: FinalValidationNavigator,
  sessionRepository: SessionRepository,
  val controllerComponents: MessagesControllerComponents
)(using ec: ExecutionContext)
    extends FrontendBaseController
    with Logging {

  def onPageLoad(
    subcontractorId: Long,
    fieldKey: String,
    targetKey: String
  ): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen requireCisId).async { implicit request =>

      implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)

      request.userAnswers.get(FinalValidationDraftIdPage) match {

        case Some(draftId) =>
          finalValidationDraftService
            .get(request.cisId, draftId)
            .flatMap { draft =>

              val payload =
                for {
                  subcontractor <- draft.subcontractor(subcontractorId)
                  if subcontractor.readiness == FinalValidationReadiness.Incomplete
                  issue         <- subcontractor.issues.find(_.fieldKey == fieldKey)
                  field         <- FinalValidationField.fromKey(issue.fieldKey)
                  target        <- FinalValidationChangeTarget.fromKey(targetKey)
                } yield FinalValidationHandoffPayload(
                  draftId = draftId,
                  instanceId = request.cisId,
                  subcontractorId = subcontractor.subcontractorId,
                  subbieResourceRef = subcontractor.subbieResourceRef,
                  field = field,
                  changeTarget = target
                )

              payload match {

                case Some(finalValidationPayload) =>
                  draft.subcontractor(subcontractorId) match {

                    case Some(subcontractor) =>
                      val updatedAnswers =
                        for {
                          populated   <- finalValidationSubcontractorService.populateFinalValidationUserAnswers(
                                           request.userAnswers,
                                           request.cisId,
                                           subcontractor,
                                           finalValidationPayload.changeTarget
                                         )
                          withPayload <- populated.set(VerifyFinalValidationPayloadPage, finalValidationPayload)
                          withContext <-
                            withPayload.set(FinalValidationContextPage, FinalValidationContext.VerifySubcontractor)
                        } yield withContext

                      Future.fromTry(updatedAnswers).flatMap { answers =>
                        val nextPage =
                          finalValidationNavigator.startPage(finalValidationPayload.changeTarget, answers)

                        sessionRepository.set(answers).map { _ =>
                          Redirect(nextPage)
                        }
                      }

                    case None =>
                      logger.error("[FinalValidationChangeController][onPageLoad] - subcontractor missing from draft")
                      Future.successful(
                        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
                      )
                  }

                case None =>
                  logger.error("[FinalValidationChangeController][onPageLoad] - payload not found in draft")
                  Future.successful(
                    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
                  )
              }
            }
            .recover { case exception =>
              logger.error(
                s"[onPageLoad] Unable to start FinalValidation correction for subcontractorId=$subcontractorId",
                exception
              )
              Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
            }

        case None =>
          logger.error("[FinalValidationChangeController][onPageLoad] - FinalValidationDraftIdPage missing")
          Future.successful(
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          )
      }
    }

  // Multi-tab
  def onPageLoadWithId(
    flowId: UUID,
    subcontractorId: Long,
    fieldKey: String,
    targetKey: String
  ): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen
      multiTabAction.forJourney(flowId, SubcontractorFinalValidation)).async { implicit request =>

      val id = flowId.toString

      (
        request.userAnswers.get(CisIdQuery(id, SubcontractorFinalValidation)),
        request.userAnswers.get(FinalValidationDraftIdPage(id))
      ) match {

        case (Some(cisId), Some(draftId)) =>
          finalValidationDraftService
            .get(cisId, draftId)
            .flatMap { draft =>

              val payload =
                for {
                  subcontractor <- draft.subcontractor(subcontractorId)
                  if subcontractor.readiness == FinalValidationReadiness.Incomplete
                  issue         <- subcontractor.issues.find(_.fieldKey == fieldKey)
                  field         <- FinalValidationField.fromKey(issue.fieldKey)
                  target        <- FinalValidationChangeTarget.fromKey(targetKey)
                } yield FinalValidationHandoffPayload(
                  draftId = draftId,
                  instanceId = cisId,
                  subcontractorId = subcontractor.subcontractorId,
                  subbieResourceRef = subcontractor.subbieResourceRef,
                  field = field,
                  changeTarget = target,
                  flowId = Some(id)
                )

              payload match {

                case Some(finalValidationPayload) =>
                  draft.subcontractor(subcontractorId) match {

                    case Some(subcontractor) =>
                      val updatedAnswers =
                        for {
                          populated   <- finalValidationSubcontractorService.populateFinalValidationUserAnswers(
                                           request.userAnswers,
                                           cisId,
                                           subcontractor,
                                           finalValidationPayload.changeTarget,
                                           id
                                         )
                          withPayload <- populated.set(VerifyFinalValidationPayloadPage(id), finalValidationPayload)
                          withContext <-
                            withPayload.set(FinalValidationContextPage(id), FinalValidationContext.VerifySubcontractor)
                        } yield withContext

                      Future.fromTry(updatedAnswers).flatMap { answers =>
                        val nextPage =
                          finalValidationNavigator.startPage(finalValidationPayload.changeTarget, answers, id)

                        sessionRepository.set(answers).map { _ =>
                          Redirect(nextPage)
                        }
                      }

                    case None =>
                      logger.error(
                        "[FinalValidationChangeController][onPageLoadWithId] - subcontractor missing from draft"
                      )
                      Future.successful(
                        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
                      )
                  }

                case None =>
                  logger.error("[FinalValidationChangeController][onPageLoadWithId] - payload not found in draft")
                  Future.successful(
                    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
                  )
              }
            }
            .recover { case exception =>
              logger.error(
                s"[onPageLoadWithId] Unable to start FinalValidation correction for subcontractorId=$subcontractorId",
                exception
              )
              Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
            }

        case _ =>
          logger.error("[FinalValidationChangeController][onPageLoadWithId] - required session data missing")
          Future.successful(
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          )
      }
    }
}
