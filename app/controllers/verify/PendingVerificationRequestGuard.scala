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

package controllers.verify

import models.UserAnswers
import models.verify.VerificationBatchStatus
import pages.verify.NewestVerificationBatchResponsePage
import play.api.mvc.{Result, Results}
import services.{CheckLatestSubmissionStatusService, SubmissionStatusCheckResult}

trait PendingVerificationRequestGuard extends Results {

  protected def redirectIfVerificationRequestInProgress(
    userAnswers: UserAnswers,
    subJourneyId: Option[String] = None
  ): Option[Result] = {
    val page =
      subJourneyId.map(NewestVerificationBatchResponsePage.apply).getOrElse(NewestVerificationBatchResponsePage)
    userAnswers
      .get(page)
      .flatMap(_.verificationBatch.flatMap(_.status))
      .flatMap(VerificationBatchStatus.from)
      .map(status => CheckLatestSubmissionStatusService.check(Some(status)))
      .collect { case SubmissionStatusCheckResult.ShowPendingVerificationWarning =>
        Redirect(
          subJourneyId
            .map(id =>
              // TODO DTR-9464: Restore scoped VerificationRequestInProgressController.onPageLoadWithId
              controllers.routes.JourneyRecoveryController.onPageLoad()
            )
            .getOrElse(controllers.verify.routes.VerificationRequestInProgressController.onPageLoad())
        )
      }
  }
}
