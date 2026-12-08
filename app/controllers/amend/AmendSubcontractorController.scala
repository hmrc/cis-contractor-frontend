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

package controllers.amend

import config.FrontendAppConfig
import controllers.AgentClientChecks
import controllers.actions.*
import controllers.helpers.AmendSubcontractorPopulator
import models.JourneyNamespace.AmendSubcontractor
import models.TypeOfSubcontractor.{Individualorsoletrader, Limitedcompany, Partnership, Trust}
import models.amend.AmendJourneyType
import models.{TypeOfSubcontractor, UserAnswers}
import utils.DefaultSubcontractorCleanupService
import models.response.{GetSubcontractorResponse, SubcontractorResponse}
import pages.amend.AmendJourneyTypePage
import play.api.Logging
import play.api.mvc.{Action, AnyContent, Call, MessagesControllerComponents, RequestHeader, Result}
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import services.{CisManageService, SubcontractorService}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController

import javax.inject.Inject
import java.util.UUID
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success, Try}

class AmendSubcontractorController @Inject() (
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  subcontractorService: SubcontractorService,
  cleanupService: DefaultSubcontractorCleanupService,
  val controllerComponents: MessagesControllerComponents,
  override protected val cisManageService: CisManageService,
  override protected val sessionRepository: SessionRepository,
  frontendAppConfig: FrontendAppConfig
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with AgentClientChecks
    with Logging {

  def onPageLoad(
    subbieResourceRef: Long,
    journeyType: String
  ): Action[AnyContent] =
    if (frontendAppConfig.multiTabEnabled) {
      (identify andThen getData) { _ =>
        Redirect(
          routes.AmendSubcontractorController.onPageLoadWithId(
            UUID.randomUUID(),
            subbieResourceRef,
            journeyType
          )
        )
      }
    } else {
      loadExistingJourney(subbieResourceRef, journeyType)
    }

  private def loadExistingJourney(
    subbieResourceRef: Long,
    journeyType: String
  ): Action[AnyContent] =
    (identify andThen getData).async { implicit request =>
      AmendJourneyType.fromString(journeyType) match {
        case None =>
          logger.error(
            s"[AmendSubcontractorController] Invalid journey type: $journeyType"
          )

          Future.successful(recovery)

        case Some(amendJourneyType) =>
          val userAnswers =
            request.userAnswers.getOrElse(
              UserAnswers(request.userId)
            )

          withAgentClientChecks(
            request.userId,
            request.isAgent,
            userAnswers
          ).flatMap {

            case Left(redirect) =>
              Future.successful(redirect)

            case Right(checkedAnswers) =>
              checkedAnswers.get(CisIdQuery) match {

                case None =>
                  logger.error(
                    "[AmendSubcontractorController] CIS ID missing from checked answers"
                  )

                  Future.successful(recovery)

                case Some(validatedCisId) =>
                  subcontractorService
                    .getSubcontractor(
                      validatedCisId,
                      subbieResourceRef
                    )
                    .flatMap(
                      resolveSubcontractor(
                        _,
                        validatedCisId,
                        subbieResourceRef,
                        amendJourneyType,
                        userAnswers
                      )
                    )
                    .recover { case error =>
                      logger.error(
                        s"[AmendSubcontractorController] Failed to resolve subcontractor. " +
                          s"cisId=$validatedCisId, subbieResourceRef=$subbieResourceRef",
                        error
                      )

                      recovery
                    }
              }
          }.recover { case error =>
            logger.error(
              s"[AmendSubcontractorController] Failed to retrieve subcontractor. " +
                s"cisId=${userAnswers.get(CisIdQuery)}, subbieResourceRef=$subbieResourceRef",
              error
            )

            recovery
          }
      }
    }

  def onPageLoadWithId(
    flowId: UUID,
    subbieResourceRef: Long,
    journeyType: String
  ): Action[AnyContent] =
    (identify andThen getData).async { implicit request =>
      val subJourneyId = flowId.toString
      val userAnswers  = request.userAnswers.getOrElse(UserAnswers(request.userId))

      AmendJourneyType.fromString(journeyType) match {
        case None =>
          logger.error(
            s"[AmendSubcontractorController] Invalid journey type: $journeyType"
          )

          Future.successful(recovery)

        case Some(amendJourneyType) =>
          cisIdForStart(request.userId, request.isAgent, userAnswers, subJourneyId)
            .flatMap {
              case Left(redirect) =>
                Future.successful(redirect)

              case Right(validatedCisId) =>
                subcontractorService
                  .getSubcontractor(
                    validatedCisId,
                    subbieResourceRef
                  )
                  .flatMap(
                    resolveSubcontractorWithId(
                      _,
                      validatedCisId,
                      subbieResourceRef,
                      amendJourneyType,
                      userAnswers,
                      flowId
                    )
                  )
                  .recover { case error =>
                    logger.error(
                      s"[AmendSubcontractorController] Failed to resolve subcontractor. " +
                        s"cisId=$validatedCisId, subbieResourceRef=$subbieResourceRef",
                      error
                    )

                    recovery
                  }
            }
            .recover { case error =>
              logger.error(
                s"[AmendSubcontractorController] Failed to retrieve subcontractor. " +
                  s"subbieResourceRef=$subbieResourceRef",
                error
              )

              recovery
            }
      }
    }

  private def cisIdForStart(
    userId: String,
    isAgent: Boolean,
    userAnswers: UserAnswers,
    subJourneyId: String
  )(implicit request: RequestHeader): Future[Either[Result, String]] =
    userAnswers.get(VerifyCisIdQuery(subJourneyId)) match {
      case Some(cisId) =>
        Future.successful(Right(cisId))

      case None =>
        userAnswers.get(CisIdQuery(subJourneyId, AmendSubcontractor)) match {
          case Some(cisId) =>
            Future.successful(Right(cisId))

          case None =>
            withAgentClientChecks(userId, isAgent, userAnswers).map {
              case Left(redirect) =>
                Left(redirect)

              case Right(checkedAnswers) =>
                checkedAnswers.get(CisIdQuery) match {
                  case Some(cisId) =>
                    Right(cisId)

                  case None =>
                    logger.error(
                      "[AmendSubcontractorController] CIS ID missing from checked answers"
                    )
                    Left(recovery)
                }
            }
        }
    }

  private def resolveSubcontractor(
    response: GetSubcontractorResponse,
    cisId: String,
    subbieResourceRef: Long,
    amendJourneyType: AmendJourneyType,
    userAnswers: UserAnswers
  ): Future[Result] =
    response.subcontractor match {
      case Some(subcontractor) =>
        subcontractor.subcontractorType
          .flatMap(TypeOfSubcontractor.fromString)
          .fold[Future[Result]] {
            logger.error(
              s"[AmendSubcontractorController] Unsupported subcontractor type. " +
                s"type=${subcontractor.subcontractorType.getOrElse("missing")}, " +
                s"cisId=$cisId, subbieResourceRef=$subbieResourceRef"
            )
            Future.successful(recovery)
          } { subcontractorType =>
            handleSubcontractor(
              subcontractorType,
              userAnswers,
              cisId,
              subbieResourceRef,
              amendJourneyType,
              subcontractor
            )
          }

      case None =>
        logger.error(
          s"[AmendSubcontractorController] No subcontractor returned " +
            s"for cisId=$cisId, subbieResourceRef=$subbieResourceRef"
        )
        Future.successful(recovery)
    }

  private def resolveSubcontractorWithId(
    response: GetSubcontractorResponse,
    cisId: String,
    subbieResourceRef: Long,
    amendJourneyType: AmendJourneyType,
    userAnswers: UserAnswers,
    flowId: UUID
  ): Future[Result] =
    response.subcontractor match {
      case Some(subcontractor) =>
        subcontractor.subcontractorType
          .flatMap(TypeOfSubcontractor.fromString)
          .fold[Future[Result]] {
            logger.error(
              s"[AmendSubcontractorController] Unsupported subcontractor type. " +
                s"type=${subcontractor.subcontractorType.getOrElse("missing")}, " +
                s"cisId=$cisId, subbieResourceRef=$subbieResourceRef"
            )
            Future.successful(recovery)
          } { subcontractorType =>
            handleSubcontractorWithId(
              subcontractorType,
              userAnswers,
              cisId,
              subbieResourceRef,
              amendJourneyType,
              subcontractor,
              flowId
            )
          }

      case None =>
        logger.error(
          s"[AmendSubcontractorController] No subcontractor returned " +
            s"for cisId=$cisId, subbieResourceRef=$subbieResourceRef"
        )
        Future.successful(recovery)
    }

  private def handleSubcontractor(
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    cisId: String,
    subbieResourceRef: Long,
    amendJourneyType: AmendJourneyType,
    subcontractor: SubcontractorResponse
  ): Future[Result] =
    cleanupService.cleanAmend(userAnswers) match {

      case Success(cleanedUserAnswers) =>
        populateUserAnswers(
          subcontractorType,
          cleanedUserAnswers,
          cisId,
          subcontractor
        ).fold(
          error => {
            logger.error(
              s"[AmendSubcontractorController] Failed to populate UserAnswers " +
                s"for type=$subcontractorType, " +
                s"cisId=$cisId, subbieResourceRef=$subbieResourceRef",
              error
            )

            Future.successful(recovery)
          },
          updatedAnswers =>
            updatedAnswers
              .set(AmendJourneyTypePage, amendJourneyType)
              .fold(
                error => {
                  logger.error(
                    s"[AmendSubcontractorController] Failed to set AmendJourneyTypePage " +
                      s"for cisId=$cisId, subbieResourceRef=$subbieResourceRef",
                    error
                  )

                  Future.successful(recovery)
                },
                updatedAnswersWithJourneyType =>
                  sessionRepository
                    .set(updatedAnswersWithJourneyType)
                    .map(_ =>
                      Redirect(
                        onwardRoute(
                          subcontractorType,
                          subbieResourceRef
                        )
                      )
                    )
              )
        )

      case Failure(error) =>
        logger.error(
          s"[AmendSubcontractorController] Failed to clean amend UserAnswers " +
            s"for cisId=$cisId, subbieResourceRef=$subbieResourceRef",
          error
        )

        Future.successful(recovery)
    }

  private def handleSubcontractorWithId(
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    cisId: String,
    subbieResourceRef: Long,
    amendJourneyType: AmendJourneyType,
    subcontractor: SubcontractorResponse,
    flowId: UUID
  ): Future[Result] = {
    val subJourneyId = flowId.toString

    cleanupService.cleanAmend(userAnswers, subJourneyId) match {

      case Success(cleanedUserAnswers) =>
        populateUserAnswersWithId(
          subcontractorType,
          cleanedUserAnswers,
          cisId,
          subcontractor,
          flowId
        ).fold(
          error => {
            logger.error(
              s"[AmendSubcontractorController] Failed to populate UserAnswers " +
                s"for type=$subcontractorType, " +
                s"cisId=$cisId, subbieResourceRef=$subbieResourceRef",
              error
            )

            Future.successful(recovery)
          },
          updatedAnswers =>
            updatedAnswers
              .set(AmendJourneyTypePage(subJourneyId, AmendSubcontractor), amendJourneyType)
              .fold(
                error => {
                  logger.error(
                    s"[AmendSubcontractorController] Failed to set AmendJourneyTypePage " +
                      s"for cisId=$cisId, subbieResourceRef=$subbieResourceRef",
                    error
                  )

                  Future.successful(recovery)
                },
                updatedAnswersWithJourneyType =>
                  sessionRepository
                    .set(updatedAnswersWithJourneyType)
                    .map(_ =>
                      Redirect(
                        onwardRouteWithId(
                          flowId,
                          subcontractorType,
                          subbieResourceRef
                        )
                      )
                    )
              )
        )

      case Failure(error) =>
        logger.error(
          s"[AmendSubcontractorController] Failed to clean amend UserAnswers " +
            s"for cisId=$cisId, subbieResourceRef=$subbieResourceRef",
          error
        )

        Future.successful(recovery)
    }
  }

  private def populateUserAnswers(
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    cisId: String,
    subcontractor: SubcontractorResponse
  ): Try[UserAnswers] =
    subcontractorType match {
      case Individualorsoletrader =>
        AmendSubcontractorPopulator.IndividualPopulator
          .populate(userAnswers, cisId, subcontractor)

      case Limitedcompany =>
        AmendSubcontractorPopulator.CompanyPopulator
          .populate(userAnswers, cisId, subcontractor)

      case Partnership =>
        AmendSubcontractorPopulator.PartnershipPopulator
          .populate(userAnswers, cisId, subcontractor)

      case Trust =>
        AmendSubcontractorPopulator.TrustPopulator
          .populate(userAnswers, cisId, subcontractor)
    }

  private def populateUserAnswersWithId(
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    cisId: String,
    subcontractor: SubcontractorResponse,
    flowId: UUID
  ): Try[UserAnswers] = {
    val subJourneyId = Some(flowId.toString)

    subcontractorType match {
      case Individualorsoletrader =>
        AmendSubcontractorPopulator.IndividualPopulator
          .populate(userAnswers, cisId, subcontractor, subJourneyId)

      case Limitedcompany =>
        AmendSubcontractorPopulator.CompanyPopulator
          .populate(userAnswers, cisId, subcontractor, subJourneyId)

      case Partnership =>
        AmendSubcontractorPopulator.PartnershipPopulator
          .populate(userAnswers, cisId, subcontractor, subJourneyId)

      case Trust =>
        AmendSubcontractorPopulator.TrustPopulator
          .populate(userAnswers, cisId, subcontractor, subJourneyId)
    }
  }

  private def onwardRoute(subcontractorType: TypeOfSubcontractor, subbieResourceRef: Long): Call =
    subcontractorType match {
      case Individualorsoletrader =>
        controllers.amend.routes.AmendIndividualCheckYourAnswersController
          .onPageLoad(subbieResourceRef)

      case Limitedcompany =>
        controllers.amend.company.routes.AmendCompanyCheckYourAnswersController
          .onPageLoad(subbieResourceRef)

      case Partnership =>
        controllers.amend.partnership.routes.AmendPartnershipCheckYourAnswersController
          .onPageLoad(subbieResourceRef)

      case Trust =>
        controllers.amend.trust.routes.AmendTrustCheckYourAnswersController
          .onPageLoad(subbieResourceRef)
    }

  private def onwardRouteWithId(flowId: UUID, subcontractorType: TypeOfSubcontractor, subbieResourceRef: Long): Call =
    subcontractorType match {
      case Individualorsoletrader =>
        controllers.amend.routes.AmendIndividualCheckYourAnswersController
          .onPageLoadWithId(flowId, subbieResourceRef)

      case Limitedcompany =>
        controllers.amend.company.routes.AmendCompanyCheckYourAnswersController
          .onPageLoadWithId(flowId, subbieResourceRef)

      case Partnership =>
        controllers.amend.partnership.routes.AmendPartnershipCheckYourAnswersController
          .onPageLoadWithId(flowId, subbieResourceRef)

      case Trust =>
        controllers.amend.trust.routes.AmendTrustCheckYourAnswersController
          .onPageLoadWithId(flowId, subbieResourceRef)
    }

  private def recovery: Result =
    Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
}
