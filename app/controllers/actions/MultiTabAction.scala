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

package controllers.actions

import models.JourneyNamespace
import models.requests.{DataRequest, IdentifierRequest, RequestUserType}
import play.api.Logging
import play.api.mvc.{ActionRefiner, Result, Results}
import queries.{CisIdQuery, ContractorDetailsCisIdQuery, Gettable, VerifyCisIdQuery}
import services.CisTaxpayerService

import java.util.UUID
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

@Singleton
class MultiTabAction @Inject() (cisTaxpayerService: CisTaxpayerService)(using ec: ExecutionContext) extends Logging {

  def forStart(cisId: String): ActionRefiner[IdentifierRequest, IdentifierRequest] =
    new ActionRefiner[IdentifierRequest, IdentifierRequest] {

      override protected def executionContext: ExecutionContext = ec

      override protected def refine[A](request: IdentifierRequest[A]): Future[Either[Result, IdentifierRequest[A]]] =
        isAuthorised(cisId)(using request).map {
          case true  => Right(request.copy(request = request.request.addAttr(RequestUserType.CisIdKey, cisId)))
          case false => Left(Results.Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
        }
    }

  def forJourney(flowId: UUID, namespace: JourneyNamespace): ActionRefiner[DataRequest, DataRequest] =
    authorisedJourney(flowId, id => CisIdQuery(id, namespace))

  def forContractorDetailsJourney(flowId: UUID): ActionRefiner[DataRequest, DataRequest] =
    authorisedJourney(flowId, ContractorDetailsCisIdQuery.apply)

  def forVerifyJourney(flowId: UUID): ActionRefiner[DataRequest, DataRequest] =
    authorisedJourney(flowId, VerifyCisIdQuery.apply)

  private def authorisedJourney(
    flowId: UUID,
    cisIdQuery: String => Gettable[String]
  ): ActionRefiner[DataRequest, DataRequest] =
    new ActionRefiner[DataRequest, DataRequest] {

      override protected def executionContext: ExecutionContext = ec

      override protected def refine[A](
        request: DataRequest[A]
      ): Future[Either[Result, DataRequest[A]]] =
        request.userAnswers.get(cisIdQuery(flowId.toString)) match {
          case None        =>
            Future.successful(Left(Results.Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())))
          case Some(cisId) =>
            given IdentifierRequest[A] = request.toIdentifierRequest
            isAuthorised(cisId).map {
              case true  => Right(request.copy(request = request.request.addAttr(RequestUserType.CisIdKey, cisId)))
              case false => Left(Results.Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
            }
        }
    }

  private def isAuthorised(cisId: String)(using request: IdentifierRequest[?]): Future[Boolean] =
    if cisId.isBlank then Future.successful(false)
    else
      val result =
        if request.isAgent then cisTaxpayerService.findForAgent(cisId).map(_.isDefined)
        else cisTaxpayerService.findForOrganisation.map(_.uniqueId == cisId)
      result.recover { case NonFatal(e) =>
        logger.error("[MultiTabAction] Failed to authorise CIS id", e)
        false
      }
}
