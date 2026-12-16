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

import models.SubcontractorCurrentVerification
import models.VerificationCurrentVerification
import models.amend.AmendJourneyType
import models.response.GetCurrentVerificationBatchResponse
import models.verify.UnmatchedBatchReadiness
import play.api.i18n.Messages
import viewmodels.verify.*

import java.util.UUID
import javax.inject.{Inject, Singleton}
import scala.util.{Failure, Success, Try}

@Singleton
class ReviewUnmatchedSubcontractorsService @Inject() {

  private val noneProvidedKey = "verify.reviewUnmatched.noneProvided"

  def buildViewModel(
    batch: GetCurrentVerificationBatchResponse,
    flowId: Option[UUID] = None
  )(implicit messages: Messages): Try[ReviewUnmatchedViewModel] = {
    val subcontractorsById =
      batch.subcontractors.map(sub => sub.subcontractorId -> sub).toMap

    val currentBatchId = batch.verificationBatch.map(_.verificationBatchId)

    val unmatchedRows =
      batch.verifications
        .filter(v => currentBatchId.forall(id => v.verificationBatchId.contains(id)))
        .filter(CheckUnmatchedSubcontractorsService.isUnmatched)
        .flatMap { verification =>
          verification.subcontractorId
            .flatMap(subcontractorsById.get)
            .map(sub => (sub, verification))
        }

    val (readySubs, unmatchedSubs) =
      unmatchedRows.partition { case (_, verification) =>
        UnmatchedBatchReadiness.isVerificationReady(Some(verification))
      }

    unmatchedSubs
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
          ReviewUnmatchedViewModel(
            unmatched = unmatchedSubs.map { case (sub, verification) =>
              toUnmatchedRow(sub, Some(verification), flowId)
            },
            ready = readySubs.map { case (sub, verification) =>
              toReadyRow(sub, Some(verification), flowId)
            }
          )
        )
      }
  }

  private def toUnmatchedRow(
    sub: SubcontractorCurrentVerification,
    verification: Option[VerificationCurrentVerification],
    flowId: Option[UUID]
  )(implicit messages: Messages): MissingSubcontractorRow = {
    val name = resolveName(sub, verification)
    MissingSubcontractorRow(
      name = name,
      nameLink = nameLink(sub.subbieResourceRef.get, flowId),
      utr = SubcontractorDisplay.utrDisplay(sub, noneProvidedKey),
      proceedLink = LinkViewModel(
        flowId.fold(
          controllers.unmatched.routes.ProceedSubcontractorVerifyRequestController
            .onPageLoad(sub.subcontractorId)
            .url
        )(id =>
          controllers.unmatched.routes.ProceedSubcontractorVerifyRequestController
            .onPageLoadWithId(id, sub.subcontractorId)
            .url
        )
      ),
      editLink = LinkViewModel(
        flowId.fold(
          controllers.amend.routes.AmendSubcontractorController
            .onPageLoad(
              sub.subbieResourceRef.get,
              AmendJourneyType.UnmatchedInfo.routeValue
            )
            .url
        )(id =>
          controllers.amend.routes.AmendSubcontractorController
            .onPageLoadStart(
              subbieResourceRef = sub.subbieResourceRef.get,
              journeyType = AmendJourneyType.UnmatchedInfo.routeValue,
              cisId = None,
              parentFlowId = Some(id)
            )
            .url
        )
      ),
      removeLink = LinkViewModel(
        flowId.fold(
          controllers.unmatched.routes.RemoveSubcontractorVerifyRequestController
            .onPageLoad(sub.subcontractorId)
            .url
        )(id =>
          controllers.unmatched.routes.RemoveSubcontractorVerifyRequestController
            .onPageLoadWithId(id, sub.subcontractorId)
            .url
        )
      )
    )
  }

  private def toReadyRow(
    sub: SubcontractorCurrentVerification,
    verification: Option[VerificationCurrentVerification],
    flowId: Option[UUID]
  )(implicit messages: Messages): ReadySubcontractorRow = {
    val name = resolveName(sub, verification)
    ReadySubcontractorRow(
      name = name,
      nameLink = nameLink(sub.subbieResourceRef.get, flowId),
      utr = SubcontractorDisplay.utrDisplay(sub, noneProvidedKey)
    )
  }

  private def nameLink(subbieResourceRef: Long, flowId: Option[UUID]): LinkViewModel = {
    val journeyType = AmendJourneyType.UnmatchedInfo.routeValue
    LinkViewModel(
      flowId.fold(
        controllers.info.routes.SubcontractorController.onPageLoad(subbieResourceRef, journeyType).url
      )(id => controllers.info.routes.SubcontractorController.onPageLoadWithId(subbieResourceRef, journeyType, id).url)
    )
  }

  // Name maps to VERIFICATION.SUBCONTRACTOR_NAME, falling back to the subcontractor's derived name.
  private def resolveName(
    sub: SubcontractorCurrentVerification,
    verification: Option[VerificationCurrentVerification]
  )(implicit messages: Messages): String =
    verification
      .flatMap(_.subcontractorName)
      .map(_.trim)
      .filter(_.nonEmpty)
      .getOrElse(SubcontractorDisplay.displayName(sub))
}
