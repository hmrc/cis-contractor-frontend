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

package models.verify

import models.requests.{CreateSubmissionForVerificationRequest, VerificationToUpdate}
import models.response.GetCurrentVerificationBatchResponse
import models.{JourneyNamespace, SubcontractorCurrentVerification, VerificationCurrentVerification}
import pages.verify.CurrentVerificationBatchResponsePage
import play.api.i18n.Messages
import queries.{CisIdQuery, VerifyCisIdQuery}
import utils.VerifyEmailResolver
import viewmodels.verify.SubcontractorDisplay

object CreateSubmissionForVerificationRequestBuilder {

  private val OrganisationAgentId = "-"

  def build(
    ua: models.UserAnswers,
    isAgent: Boolean,
    agentReference: Option[String]
  )(implicit messages: Messages): Either[String, CreateSubmissionForVerificationRequest] =
    build(ua, isAgent, agentReference, None)

  def build(
    ua: models.UserAnswers,
    isAgent: Boolean,
    agentReference: Option[String],
    subJourneyId: Option[String],
    namespace: Option[JourneyNamespace] = None
  )(implicit messages: Messages): Either[String, CreateSubmissionForVerificationRequest] = {
    val cisId = subJourneyId.map(id => ua.get(VerifyCisIdQuery(id))).getOrElse(ua.get(CisIdQuery))

    val currentPage = (subJourneyId, namespace) match {
      case (Some(id), Some(namespace)) => CurrentVerificationBatchResponsePage(id)
      case _                           => CurrentVerificationBatchResponsePage
    }

    for {
      instanceId <- cisId.toRight("CisIdQuery not found")
      current    <- ua.get(currentPage).toRight("CurrentVerificationBatchResponsePage not found")

      batchId       <- current.verificationBatch.map(_.verificationBatchId).toRight("verificationBatchId missing")
      batchRef      <-
        current.verificationBatch.flatMap(_.verifBatchResourceRef).toRight("verificationBatchResourceRef missing")
      agentId       <- resolveAgentId(isAgent, agentReference)
      verifications <- buildVerifications(current)
    } yield {
      val email: Option[String] = VerifyEmailResolver.resolvedEmail(ua, subJourneyId)

      CreateSubmissionForVerificationRequest(
        instanceId = instanceId,
        verificationBatchId = batchId,
        verificationBatchResourceRef = batchRef,
        emailRecipient = email,
        irMarkGenerated = None,
        verifications = verifications,
        agentId = Some(agentId)
      )
    }
  }

  private def buildVerifications(
    current: GetCurrentVerificationBatchResponse
  )(implicit messages: Messages): Either[String, Seq[VerificationToUpdate]] =
    if (current.verifications.isEmpty) {
      Left("No verifications found in current verification batch")
    } else {
      val subsById: Map[Long, SubcontractorCurrentVerification] =
        current.subcontractors.map(s => s.subcontractorId -> s).toMap

      current.verifications
        .foldRight[Either[String, Seq[VerificationToUpdate]]](Right(Seq.empty)) { case (verification, acc) =>
          for {
            ref           <- verification.verificationResourceRef.toRight(
                               s"Missing verificationResourceRef for verificationId: ${verification.verificationId}"
                             )
            verifications <- acc
          } yield VerificationToUpdate(
            subcontractorName = resolveName(verification, verification.subcontractorId.flatMap(subsById.get)),
            verificationResourceRef = ref,
            proceedVerification = proceedFlag(verification)
          ) +: verifications
        }
    }

  private def resolveAgentId(isAgent: Boolean, agentReference: Option[String]): Either[String, String] =
    if (isAgent) {
      agentReference.map(_.trim).filter(_.nonEmpty).toRight("Agent reference missing")
    } else {
      Right(OrganisationAgentId)
    }

  // "Y" when the user chose to proceed without meeting the minimum data requirements (VERIFICATION.PROCEED), else "N".
  private def proceedFlag(verification: VerificationCurrentVerification): String =
    verification.proceed.map(_.trim.toUpperCase).filter(_.nonEmpty).getOrElse("N")

  // Name maps to VERIFICATION.SUBCONTRACTOR_NAME, falling back to the subcontractor's derived name.
  private def resolveName(
    verification: VerificationCurrentVerification,
    sub: Option[SubcontractorCurrentVerification]
  )(implicit messages: Messages): String =
    verification.subcontractorName
      .map(_.trim)
      .filter(_.nonEmpty)
      .orElse(sub.map(SubcontractorDisplay.displayName))
      .getOrElse(messages("verify.noName"))
}
