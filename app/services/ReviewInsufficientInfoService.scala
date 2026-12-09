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

package services

import models.TypeOfSubcontractor.*
import models.amend.AmendJourneyType
import models.response.GetCurrentVerificationBatchResponse
import models.verify.VerificationBatchReadiness
import models.{SubcontractorCurrentVerification, TypeOfSubcontractor, VerificationCurrentVerification}
import play.api.Logging
import play.api.i18n.Messages
import viewmodels.verify.*

import java.util.UUID
import javax.inject.{Inject, Singleton}
import scala.util.{Failure, Success, Try}

@Singleton
class ReviewInsufficientInfoService @Inject() extends Logging {

  def buildViewModel(
    batch: GetCurrentVerificationBatchResponse
  )(implicit messages: Messages): Try[ReviewInsufficientInfoViewModel] = buildViewModel(batch, None)

  def buildViewModel(
    batch: GetCurrentVerificationBatchResponse,
    subjourneyId: Option[String]
  )(implicit messages: Messages): Try[ReviewInsufficientInfoViewModel] = {

    val batchSubs =
      batch.verifications.flatMap { verification =>
        batch.subcontractors
          .find(sub => verification.subcontractorId.contains(sub.subcontractorId))
          .map(sub => (sub, verification))
      }

    val (readySubs, missingSubs) =
      batchSubs.partition { case (sub, verification) =>
        VerificationBatchReadiness.isSubcontractorReady(sub, Some(verification))
      }

    missingSubs
      .collectFirst {
        case (sub, _) if sub.subbieResourceRef.isEmpty =>
          Failure(
            new IllegalStateException(
              s"Missing subbieResourceRef for subcontractorId=${sub.subcontractorId}"
            )
          )
      }
      .getOrElse {
        Success(
          ReviewInsufficientInfoViewModel(
            missing = missingSubs.map { case (sub, verification) =>
              toMissingRow(sub, verification, subjourneyId)
            },
            ready = readySubs.map { case (sub, _) =>
              toReadyRow(sub, subjourneyId)
            }
          )
        )
      }
  }

  private def toMissingRow(
                            sub: SubcontractorCurrentVerification,
                            verification: VerificationCurrentVerification,
                            subjourneyId: Option[String]
                          )(implicit messages: Messages): MissingSubcontractorRow = {

    val flowId = subjourneyId.map(UUID.fromString)

    val name = displayName(sub)

    val nameUrl =
      flowId
        .map(id =>
          controllers.info.routes.SubcontractorController
            .onPageLoadWithId(
              sub.subbieResourceRef.get,
              AmendJourneyType.InsufficientInfo.routeValue,
              id
            )
        )
        .getOrElse(
          controllers.info.routes.SubcontractorController
            .onPageLoad(
              sub.subbieResourceRef.get,
              AmendJourneyType.InsufficientInfo.routeValue
            )
        )
        .url

    val removeUrl =
      verification.verificationResourceRef
        .map { ref =>
          flowId
            .map(id =>
              controllers.insufficient.routes.RemoveInsufficientSubcontractorNameYesNoController
                .onPageLoadWithId(id, ref)
            )
            .getOrElse(
              controllers.insufficient.routes.RemoveInsufficientSubcontractorNameYesNoController
                .onPageLoad(ref)
            )
            .url
        }
        .getOrElse("#")

    val proceedUrl =
      flowId
        .map(id =>
          controllers.insufficient.routes.ProceedInsufficientSubcontractorNameYesNoController
            .onPageLoadWithId(id, sub.subcontractorId)
        )
        .getOrElse(
          controllers.insufficient.routes.ProceedInsufficientSubcontractorNameYesNoController
            .onPageLoad(sub.subcontractorId)
        )
        .url

    MissingSubcontractorRow(
      name = name,
      nameLink = LinkViewModel(nameUrl),
      utr = utrDisplay(sub),
      editLink = LinkViewModel(
        flowId.fold(
          controllers.amend.routes.AmendSubcontractorController
            .onPageLoad(
              sub.subbieResourceRef.get,
              AmendJourneyType.InsufficientInfo.routeValue
            )
            .url
        )(id =>
          controllers.amend.routes.AmendSubcontractorController
            .onPageLoadStart(
              subbieResourceRef = sub.subbieResourceRef.get,
              journeyType = AmendJourneyType.InsufficientInfo.routeValue,
              cisId = None,
              parentFlowId = Some(id)
            )
            .url
        )
      ),
      proceedLink = LinkViewModel(proceedUrl),
      removeLink = LinkViewModel(removeUrl)
    )
  }

  private def toReadyRow(sub: SubcontractorCurrentVerification, subjourneyId: Option[String])(implicit
    messages: Messages
  ): ReadySubcontractorRow = {
    val flowId  = subjourneyId.map(UUID.fromString)
    val name    = displayName(sub)
    val nameUrl =
      flowId
        .map(id =>
          controllers.info.routes.SubcontractorController
            .onPageLoadWithId(sub.subbieResourceRef.get, AmendJourneyType.InsufficientInfo.routeValue, id)
        )
        .getOrElse(
          controllers.info.routes.SubcontractorController
            .onPageLoad(sub.subbieResourceRef.get, AmendJourneyType.InsufficientInfo.routeValue)
        )
        .url

    ReadySubcontractorRow(
      name = name,
      nameLink = LinkViewModel(nameUrl),
      utr = utrDisplay(sub)
    )
  }

  private def utrDisplay(sub: SubcontractorCurrentVerification)(implicit messages: Messages): String =
    sub.utr
      .map(_.trim)
      .filter(_.nonEmpty)
      .getOrElse(messages("verify.reviewInsufficientInfo.noneProvided"))

  private def displayName(sub: SubcontractorCurrentVerification)(implicit messages: Messages): String =
    nameFor(sub).getOrElse(messages("verify.noName"))

  private def nameFor(sub: SubcontractorCurrentVerification): Option[String] = {
    val first              = sub.firstName.map(_.trim).filter(_.nonEmpty)
    val surname            = sub.surname.map(_.trim).filter(_.nonEmpty)
    val trading            = sub.tradingName.map(_.trim).filter(_.nonEmpty)
    val partnershipTrading = sub.partnershipTradingName.map(_.trim).filter(_.nonEmpty)

    val individualName = surname.map { s =>
      first.map(f => s"$s, $f").getOrElse(s)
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
