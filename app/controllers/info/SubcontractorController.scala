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

package controllers.info

import controllers.actions.*
import controllers.helpers.info.SubcontractorPopulator
import models.TypeOfSubcontractor.{Individualorsoletrader, Limitedcompany, Partnership, Trust}
import models.response.SubcontractorResponse
import models.{TypeOfSubcontractor, UserAnswers}
import play.api.Logging
import play.api.mvc.*
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import services.SubcontractorService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}
import scala.util.Try

class SubcontractorController @Inject() (
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  requireData: DataRequiredAction,
  subcontractorService: SubcontractorService,
  sessionRepository: SessionRepository,
  multiTabAction: MultiTabAction,
  val controllerComponents: MessagesControllerComponents
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with Logging {

  def onPageLoad(
    subbieResourceRef: Long,
    journeyType: String
  ): Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>
      val userAnswers = request.userAnswers

      userAnswers.get(CisIdQuery) match {

        case None =>
          logger.error(
            "[SubcontractorController] CIS ID missing from UserAnswers"
          )

          Future.successful(recovery)

        case Some(cisId) =>
          subcontractorService
            .getSubcontractor(
              cisId,
              subbieResourceRef
            )
            .flatMap { response =>
              response.subcontractor match {

                case None =>
                  logger.error(
                    s"[SubcontractorController] No subcontractor returned " +
                      s"for cisId=$cisId, subbieResourceRef=$subbieResourceRef"
                  )

                  Future.successful(recovery)

                case Some(subcontractor) =>
                  subcontractor.subcontractorType
                    .flatMap(TypeOfSubcontractor.fromString)
                    .fold[Future[Result]] {
                      logger.error(
                        s"[SubcontractorController] Unsupported subcontractor type. " +
                          s"type=${subcontractor.subcontractorType.getOrElse("missing")}, " +
                          s"cisId=$cisId, subbieResourceRef=$subbieResourceRef"
                      )

                      Future.successful(recovery)
                    } { subcontractorType =>
                      handleSubcontractor(
                        subcontractorType = subcontractorType,
                        userAnswers = userAnswers,
                        subcontractor = subcontractor,
                        journeyType = journeyType
                      )
                    }
              }
            }
            .recover { case error =>
              logger.error(
                s"[SubcontractorController] Failed to retrieve subcontractor. " +
                  s"cisId=$cisId, subbieResourceRef=$subbieResourceRef",
                error
              )

              recovery
            }
      }
    }

  def onPageLoadWithId(
    subbieResourceRef: Long,
    journeyType: String,
    flowId: UUID
  ): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forVerifyJourney(flowId)).async {
      implicit request =>
        val id          = flowId.toString
        val userAnswers = request.userAnswers

        userAnswers.get(VerifyCisIdQuery(id)) match {

          case None =>
            logger.error(
              "[SubcontractorController.onPageLoadWithId] CIS ID missing from UserAnswers"
            )

            Future.successful(recovery)

          case Some(cisId) =>
            subcontractorService
              .getSubcontractor(
                cisId,
                subbieResourceRef
              )
              .flatMap { response =>
                response.subcontractor match {

                  case None =>
                    logger.error(
                      s"[SubcontractorController.onPageLoadWithId] No subcontractor returned " +
                        s"for cisId=$cisId, subbieResourceRef=$subbieResourceRef"
                    )

                    Future.successful(recovery)

                  case Some(subcontractor) =>
                    subcontractor.subcontractorType
                      .flatMap(TypeOfSubcontractor.fromString)
                      .fold[Future[Result]] {
                        logger.error(
                          s"[SubcontractorController.onPageLoadWithId] Unsupported subcontractor type. " +
                            s"type=${subcontractor.subcontractorType.getOrElse("missing")}, " +
                            s"cisId=$cisId, subbieResourceRef=$subbieResourceRef"
                        )

                        Future.successful(recovery)
                      } { subcontractorType =>
                        handleSubcontractor(
                          subcontractorType = subcontractorType,
                          userAnswers = userAnswers,
                          subcontractor = subcontractor,
                          journeyType = journeyType,
                          subjourneyId = Some(id),
                          subbieResourceRef = Some(subbieResourceRef)
                        )
                      }
                }
              }
              .recover { case error =>
                logger.error(
                  s"[SubcontractorController.onPageLoadWithId] Failed to retrieve subcontractor. " +
                    s"cisId=$cisId, subbieResourceRef=$subbieResourceRef",
                  error
                )

                recovery
              }
        }
    }

  private def handleSubcontractor(
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    subcontractor: SubcontractorResponse,
    journeyType: String
  ): Future[Result] = handleSubcontractor(subcontractorType, userAnswers, subcontractor, journeyType, None, None)

  private def handleSubcontractor(
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    subcontractor: SubcontractorResponse,
    journeyType: String,
    subjourneyId: Option[String],
    subbieResourceRef: Option[Long]
  ): Future[Result] =
    populateUserAnswers(
      subcontractorType,
      userAnswers,
      subcontractor,
      subjourneyId
    ).fold(
      error => {
        logger.error(
          s"[SubcontractorController] Failed to populate view-only UserAnswers " +
            s"for type=$subcontractorType",
          error
        )

        Future.successful(recovery)
      },
      updatedAnswers =>
        sessionRepository
          .set(updatedAnswers)
          .map { _ =>
            Redirect(
              onwardRoute(
                subcontractorType,
                journeyType,
                subjourneyId,
                subbieResourceRef
              )
            )
          }
          .recover { case error =>
            logger.error(
              s"[SubcontractorController] Failed to persist view-only UserAnswers " +
                s"for type=$subcontractorType, sessionId=${userAnswers.id}",
              error
            )

            recovery
          }
    )

  private def populateUserAnswers(
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    subcontractor: SubcontractorResponse,
    subjourneyId: Option[String]
  ): Try[UserAnswers] =
    SubcontractorPopulator.populate(
      userAnswers,
      subcontractorType,
      subcontractor,
      subjourneyId
    )

  private def onwardRoute(
    subcontractorType: TypeOfSubcontractor,
    journeyType: String
  ): Call = onwardRoute(subcontractorType, journeyType, None, None)

  private def onwardRoute(
    subcontractorType: TypeOfSubcontractor,
    journeyType: String,
    subjourneyId: Option[String],
    subbieResourceRef: Option[Long]
  ): Call =
    val flowId = subjourneyId.map(UUID.fromString)
    subcontractorType match {

      case Individualorsoletrader =>
        flowId
          .flatMap(id =>
            subbieResourceRef.map(ref =>
              controllers.info.routes.IndividualCheckYourAnswersController
                .onPageLoadWithId(id, ref, journeyType)
            )
          )
          .getOrElse(
            controllers.info.routes.IndividualCheckYourAnswersController.onPageLoad(journeyType)
          )

      case Limitedcompany =>
        flowId
          .flatMap(id =>
            subbieResourceRef.map(ref =>
              controllers.info.company.routes.CompanyCheckYourAnswersController
                .onPageLoadWithId(id, ref, journeyType)
            )
          )
          .getOrElse(
            controllers.info.company.routes.CompanyCheckYourAnswersController.onPageLoad(journeyType)
          )

      case Partnership =>
        flowId
          .flatMap(id =>
            subbieResourceRef.map(ref =>
              controllers.info.partnership.routes.PartnershipCheckYourAnswersController
                .onPageLoadWithId(id, ref, journeyType)
            )
          )
          .getOrElse(
            controllers.info.partnership.routes.PartnershipCheckYourAnswersController.onPageLoad(journeyType)
          )

      case Trust =>
        flowId
          .flatMap(id =>
            subbieResourceRef.map(ref =>
              controllers.info.trust.routes.TrustCheckYourAnswersController
                .onPageLoadWithId(id, ref, journeyType)
            )
          )
          .getOrElse(
            controllers.info.trust.routes.TrustCheckYourAnswersController.onPageLoad(journeyType)
          )
    }

  private def recovery: Result =
    Redirect(
      controllers.routes.JourneyRecoveryController.onPageLoad()
    )
}
