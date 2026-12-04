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

package utils

import jakarta.inject.Singleton
import models.JourneyNamespace.AmendSubcontractor
import models.UserAnswers
import pages.add.CheckYourAnswersSubmittedPage
import pages.amend.{AmendCheckYourAnswersSubmittedPage, ShowVerificationDetailsPage}
import queries.{OriginalCompanyAnswersQuery, OriginalIndividualAnswersQuery, OriginalPartnershipAnswersQuery, OriginalTrustAnswersQuery}
import utils.SubcontractorCleanup.removeAllSubcontractor

import scala.util.Try

trait SubcontractorCleanupService {
  def clean(ua: UserAnswers): Try[UserAnswers]
  def clean(ua: UserAnswers, subJourneyId: String): Try[UserAnswers]
  def cleanAmend(ua: UserAnswers): Try[UserAnswers]
  def cleanAmend(ua: UserAnswers, subJourneyId: String): Try[UserAnswers]
}

@Singleton
class DefaultSubcontractorCleanupService extends SubcontractorCleanupService {
  override def clean(ua: UserAnswers): Try[UserAnswers] =
    removeAllSubcontractor(ua).flatMap(_.set(CheckYourAnswersSubmittedPage, false))

  override def clean(ua: UserAnswers, subJourneyId: String): Try[UserAnswers] =
    removeAllSubcontractor(ua, subJourneyId, AmendSubcontractor).flatMap(
      _.set(CheckYourAnswersSubmittedPage(subJourneyId), false)
    )

  override def cleanAmend(ua: UserAnswers): Try[UserAnswers] =
    removeAllSubcontractor(ua)
      .flatMap(_.remove(OriginalIndividualAnswersQuery))
      .flatMap(_.remove(OriginalCompanyAnswersQuery))
      .flatMap(_.remove(OriginalPartnershipAnswersQuery))
      .flatMap(_.remove(OriginalTrustAnswersQuery))
      .flatMap(_.remove(ShowVerificationDetailsPage))
      .flatMap(_.set(AmendCheckYourAnswersSubmittedPage, false))

  override def cleanAmend(
    ua: UserAnswers,
    subJourneyId: String
  ): Try[UserAnswers] =
    removeAllSubcontractor(ua, subJourneyId, AmendSubcontractor)
      .flatMap(_.remove(OriginalIndividualAnswersQuery(subJourneyId, AmendSubcontractor)))
      .flatMap(_.remove(OriginalCompanyAnswersQuery(subJourneyId, AmendSubcontractor)))
      .flatMap(_.remove(OriginalPartnershipAnswersQuery(subJourneyId, AmendSubcontractor)))
      .flatMap(_.remove(OriginalTrustAnswersQuery(subJourneyId, AmendSubcontractor)))
      .flatMap(_.remove(ShowVerificationDetailsPage(subJourneyId, AmendSubcontractor)))
      .flatMap(_.set(AmendCheckYourAnswersSubmittedPage(subJourneyId, AmendSubcontractor), false))
}
