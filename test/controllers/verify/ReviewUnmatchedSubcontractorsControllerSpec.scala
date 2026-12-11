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

import base.WithFakeCisTaxpayer
import models.finalvalidation.{FinalValidationContext, VerifyFinalValidationSource}
import models.response.GetCurrentVerificationBatchResponse
import models.UserAnswers
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.finalvalidation.{FinalValidationContextPage, VerifyFinalValidationSourcePage}
import pages.verify.CurrentVerificationBatchResponsePage
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.VerifyCisIdQuery
import repositories.SessionRepository

import java.util.UUID
import scala.concurrent.Future

class ReviewUnmatchedSubcontractorsControllerSpec extends WithFakeCisTaxpayer with MockitoSugar {

  private val endpointUrl = "/subcontractor/verify/review-unmatched-subcontractors"

  private val currentBatchResponse: GetCurrentVerificationBatchResponse =
    GetCurrentVerificationBatchResponse(
      subcontractors = Nil,
      verificationBatch = None,
      verifications = Nil
    )

  "ReviewUnmatchedSubcontractorsController" - {

    "onPageLoad must render the review unmatched subcontractors view when the current batch is present" in {
      val userAnswers = emptyUserAnswers
        .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustEqual OK
      }
    }

    "onPageLoad must redirect to JourneyRecovery when the current batch is missing" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "onSubmit must set the final validation source and context in session and redirect to the submit unmatched endpoint" in {

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor    = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val result = route(application, FakeRequest(POST, endpointUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.ContinueVerificationSubmissionController.onSubmit().url

        val savedAnswers = savedAnswersCaptor.getValue

        savedAnswers
          .get(VerifyFinalValidationSourcePage)
          .value mustEqual VerifyFinalValidationSource.ReviewUnmatchedSubcontractors

        savedAnswers.get(FinalValidationContextPage).value mustEqual FinalValidationContext.VerifySubcontractor
      }
    }

    // Multi-tab
    "onPageLoad with id must render the review unmatched subcontractors view when the nested current batch is present" in {
      val flowId = UUID.fromString("11111111-1111-1111-1111-111111111111")

      val userAnswers = emptyUserAnswers
        .setOrException(CurrentVerificationBatchResponsePage(flowId.toString), currentBatchResponse)
        .set(VerifyCisIdQuery(flowId.toString), "AB12")
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val result = route(
          application,
          FakeRequest(GET, routes.ReviewUnmatchedSubcontractorsController.onPageLoadWithId(flowId).url)
        ).value

        status(result) mustEqual OK
      }
    }

    "onSubmit with id must set the scoped final validation source and context in session and redirect with id" in {
      val flowId  = UUID.fromString("11111111-1111-1111-1111-111111111111")
      val id      = flowId.toString
      val otherId = "22222222-2222-2222-2222-222222222222"

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor    = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))

      val userAnswers = emptyUserAnswers
        .set(VerifyCisIdQuery(id), "AB12")
        .success
        .value
        .setOrException(CurrentVerificationBatchResponsePage(id), currentBatchResponse)
        .setOrException(FinalValidationContextPage, FinalValidationContext.MonthlyReturn)
        .setOrException(VerifyFinalValidationSourcePage, VerifyFinalValidationSource.SelectSubcontractor)
        .setOrException(FinalValidationContextPage(otherId), FinalValidationContext.MonthlyReturn)
        .setOrException(
          VerifyFinalValidationSourcePage(otherId),
          VerifyFinalValidationSource.SelectSubcontractorsToReverify
        )

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val result = route(
          application,
          FakeRequest(POST, routes.ReviewUnmatchedSubcontractorsController.onSubmitWithId(flowId).url)
        ).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.ContinueVerificationSubmissionController.onSubmitWithId(flowId).url

        val savedAnswers = savedAnswersCaptor.getValue

        savedAnswers.get(FinalValidationContextPage(id)) mustBe
          Some(FinalValidationContext.VerifySubcontractor)

        savedAnswers.get(VerifyFinalValidationSourcePage(id)) mustBe
          Some(VerifyFinalValidationSource.ReviewUnmatchedSubcontractors)

        savedAnswers.get(FinalValidationContextPage) mustBe
          Some(FinalValidationContext.MonthlyReturn)

        savedAnswers.get(VerifyFinalValidationSourcePage) mustBe
          Some(VerifyFinalValidationSource.SelectSubcontractor)

        savedAnswers.get(FinalValidationContextPage(otherId)) mustBe
          Some(FinalValidationContext.MonthlyReturn)

        savedAnswers.get(VerifyFinalValidationSourcePage(otherId)) mustBe
          Some(VerifyFinalValidationSource.SelectSubcontractorsToReverify)
      }
    }

    "onPageLoad with id must redirect to JourneyRecovery when the scoped current batch is missing" in {
      val flowId = UUID.fromString("11111111-1111-1111-1111-111111111111")

      val userAnswers = emptyUserAnswers
        .set(VerifyCisIdQuery(flowId.toString), "AB12")
        .success
        .value
        .setOrException(CurrentVerificationBatchResponsePage, currentBatchResponse)

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val result = route(
          application,
          FakeRequest(GET, routes.ReviewUnmatchedSubcontractorsController.onPageLoadWithId(flowId).url)
        ).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "onSubmit with id must redirect to JourneyRecovery without saving metadata when the scoped CIS ID is missing" in {
      val flowId = UUID.fromString("11111111-1111-1111-1111-111111111111")

      val mockSessionRepository = mock[SessionRepository]

      val userAnswers = emptyUserAnswers
        .setOrException(CurrentVerificationBatchResponsePage(flowId.toString), currentBatchResponse)

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val result = route(
          application,
          FakeRequest(POST, routes.ReviewUnmatchedSubcontractorsController.onSubmitWithId(flowId).url)
        ).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url

        verify(mockSessionRepository, never()).set(any[UserAnswers])
      }
    }
  }
}
