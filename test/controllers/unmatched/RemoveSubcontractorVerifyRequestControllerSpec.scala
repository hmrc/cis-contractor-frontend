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

package controllers.unmatched

import base.{SpecBase, WithFakeCisTaxpayer}
import config.FrontendAppConfig
import controllers.routes
import controllers.unmatched.routes as unmatchedRoutes
import forms.unmatched.RemoveSubcontractorVerifyRequestFormProvider
import models.response.{DeleteVerificationResponse, GetCurrentVerificationBatchResponse}
import models.{SubcontractorCurrentVerification, UserAnswers, VerificationBatchCurrentVerification, VerificationCurrentVerification}
import models.requests.RequestUserType
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import pages.unmatched.RemoveSubcontractorVerifyRequestPage
import pages.verify.CurrentVerificationBatchResponsePage
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import services.VerificationService
import views.html.unmatched.RemoveSubcontractorVerifyRequestView

import scala.concurrent.Future

class RemoveSubcontractorVerifyRequestControllerSpec extends SpecBase with WithFakeCisTaxpayer with MockitoSugar {

  private val cisId = "12345"

  val formProvider = new RemoveSubcontractorVerifyRequestFormProvider()
  private val form = formProvider()

  val subcontractorName       = "Test Subcontractor"
  private val subcontractorId = 10L

  private val unmappedSubcontractorId = 999999L

  private lazy val removeSubcontractorVerifyRequestRoute =
    unmatchedRoutes.RemoveSubcontractorVerifyRequestController.onPageLoad(subcontractorId).url

  private lazy val removeSubcontractorVerifyRequestUnmappedSubcontractorIdRoute =
    unmatchedRoutes.RemoveSubcontractorVerifyRequestController.onPageLoad(unmappedSubcontractorId).url

  private val currentBatchResponse: GetCurrentVerificationBatchResponse =
    GetCurrentVerificationBatchResponse(
      subcontractors = Seq(
        SubcontractorCurrentVerification(
          subcontractorId = subcontractorId,
          subbieResourceRef = Some(1111L),
          firstName = None,
          secondName = None,
          surname = None,
          tradingName = Some(subcontractorName),
          utr = None,
          nino = None,
          crn = None,
          partnerUtr = None,
          partnershipTradingName = None,
          subcontractorType = None,
          addressLine1 = None,
          addressLine2 = None,
          addressLine3 = None,
          addressLine4 = None,
          country = None,
          postcode = None,
          emailAddress = None,
          phoneNumber = None,
          mobilePhoneNumber = None,
          worksReferenceNumber = None,
          matched = None,
          autoVerified = None,
          verified = None,
          verificationNumber = None,
          taxTreatment = None,
          verificationDate = None,
          version = None,
          updatedTaxTreatment = None,
          lastMonthlyReturnDate = None,
          pendingVerifications = None
        )
      ),
      verificationBatch = Some(
        VerificationBatchCurrentVerification(
          verificationBatchId = 999L,
          verifBatchResourceRef = Some(7777L)
        )
      ),
      verifications = Seq(
        VerificationCurrentVerification(
          verificationId = 1L,
          verificationBatchId = Some(999L),
          subcontractorId = Some(subcontractorId),
          verificationResourceRef = Some(1111L),
          subcontractorName = None,
          verificationNumber = None,
          taxTreatment = None,
          actionIndicator = None,
          proceed = None,
          matched = None
        )
      )
    )

  "RemoveSubcontractorVerifyRequest Controller" - {

    "must return OK and the correct view for a GET" in {

      val userAnswers = emptyUserAnswers.set(CurrentVerificationBatchResponsePage, currentBatchResponse).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, removeSubcontractorVerifyRequestRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[RemoveSubcontractorVerifyRequestView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form, subcontractorName, subcontractorId)(
          request,
          messages(application)
        ).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered NO" in {

      val userAnswers = UserAnswers(userAnswersId)
        .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
        .success
        .value
        .set(RemoveSubcontractorVerifyRequestPage(subcontractorId), false)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, removeSubcontractorVerifyRequestRoute)

        val view = application.injector.instanceOf[RemoveSubcontractorVerifyRequestView]

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form.fill(false), subcontractorName, subcontractorId)(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to ReviewUnmatchedSubcontractorsController when the question has previously been answered YES" in {

      val batch = currentBatchResponse.copy(verifications =
        Seq(currentBatchResponse.verifications.head.copy(verificationNumber = Some("V0007771002")))
      )

      val userAnswers = UserAnswers(userAnswersId)
        .set(CurrentVerificationBatchResponsePage, batch)
        .success
        .value
        .set(RemoveSubcontractorVerifyRequestPage(subcontractorId), true)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, removeSubcontractorVerifyRequestRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(
          result
        ).value mustEqual controllers.verify.routes.ReviewUnmatchedSubcontractorsController
          .onPageLoad()
          .url
      }
    }

    "must redirect to the ReviewUnmatchedSubcontractorsController on a POST and delete verification when valid data is submitted and answer = YES" in {
      val userAnswers = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value
        .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
        .success
        .value

      val mockSessionRepository = mock[SessionRepository]

      val mockService = mock[VerificationService]

      when(
        mockService.deleteVerification(any(), any())(any())
      ).thenReturn(Future.successful(DeleteVerificationResponse(verificationsCounter = Some(5L))))

      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[VerificationService].toInstance(mockService)
          )
          .build()

      running(application) {

        val request =
          FakeRequest(POST, removeSubcontractorVerifyRequestRoute).withFormUrlEncodedBody("value" -> "true")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(
          result
        ).value mustEqual controllers.verify.routes.ReviewUnmatchedSubcontractorsController
          .onPageLoad()
          .url
      }
    }

    "must redirect to the ManageSubcontractorList Page on a POST and delete verification when valid data is submitted and answer = YES" in {
      val userAnswers = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value
        .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
        .success
        .value

      val mockSessionRepository = mock[SessionRepository]

      val mockService = mock[VerificationService]

      when(
        mockService.deleteVerification(any(), any())(any())
      ).thenReturn(Future.successful(DeleteVerificationResponse(verificationsCounter = Some(0L))))

      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val mockFrontendAppConfig: FrontendAppConfig = mock[FrontendAppConfig]

      when(mockFrontendAppConfig.retrieveSubcontractorListUrl).thenReturn("some-url")

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[VerificationService].toInstance(mockService),
            bind[FrontendAppConfig].toInstance(mockFrontendAppConfig)
          )
          .build()

      running(application) {

        val request =
          FakeRequest(POST, removeSubcontractorVerifyRequestRoute).withFormUrlEncodedBody("value" -> "true")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual "some-url"
      }
    }

    "must redirect to Journey Recovery for a POST when api failed" in {
      val userAnswers = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value
        .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
        .success
        .value

      val mockSessionRepository = mock[SessionRepository]

      val mockService = mock[VerificationService]

      when(
        mockService.deleteVerification(any(), any())(any())
      ).thenReturn(Future.failed(new RuntimeException("boom")))

      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[VerificationService].toInstance(mockService)
          )
          .build()

      running(application) {

        val request =
          FakeRequest(POST, removeSubcontractorVerifyRequestRoute).withFormUrlEncodedBody("value" -> "true")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.JourneyRecoveryController
            .onPageLoad()
            .url
      }
    }

    "must redirect to the Journey Recovery on a POST when delete verification fails and answer = YES" in {
      val userAnswers = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value
        .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
        .success
        .value

      val mockSessionRepository = mock[SessionRepository]

      val mockService = mock[VerificationService]

      when(
        mockService.deleteVerification(any(), any())(any())
      ).thenReturn(Future.successful(DeleteVerificationResponse(verificationsCounter = None)))

      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[VerificationService].toInstance(mockService)
          )
          .build()

      running(application) {

        val request =
          FakeRequest(POST, removeSubcontractorVerifyRequestRoute).withFormUrlEncodedBody("value" -> "true")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.JourneyRecoveryController
            .onPageLoad()
            .url
      }
    }

    "must redirect to the ReviewUnmatchedSubcontractorsController when valid data is submitted and answer = NO" in {

      val userAnswers = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value
        .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
        .success
        .value

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, removeSubcontractorVerifyRequestRoute)
            .withFormUrlEncodedBody(("value", "false"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(
          result
        ).value mustEqual controllers.verify.routes.ReviewUnmatchedSubcontractorsController
          .onPageLoad()
          .url
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val userAnswers = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value
        .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, removeSubcontractorVerifyRequestRoute)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))

        val view = application.injector.instanceOf[RemoveSubcontractorVerifyRequestView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(boundForm, subcontractorName, subcontractorId)(
          request.addAttr(RequestUserType.CisIdKey, "12345"),
          messages(application)
        ).toString
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, removeSubcontractorVerifyRequestRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a GET if subcontractorId is not found" in {

      val userAnswers = emptyUserAnswers.set(CurrentVerificationBatchResponsePage, currentBatchResponse).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).overrides().build()

      running(application) {

        val request = FakeRequest(GET, removeSubcontractorVerifyRequestUnmappedSubcontractorIdRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if no existing data is found" in {

      val userAnswers = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, removeSubcontractorVerifyRequestRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if subcontractorId is not found" in {
      val userAnswers = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value
        .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {

        val request =
          FakeRequest(POST, removeSubcontractorVerifyRequestUnmappedSubcontractorIdRoute).withFormUrlEncodedBody(
            "value" -> "true"
          )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          routes.JourneyRecoveryController
            .onPageLoad()
            .url
      }
    }

    "must return OK for a GET with id and post back to the same id" in {
      val flowId      = java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
      val userAnswers = emptyUserAnswers
        .set(CurrentVerificationBatchResponsePage(flowId.toString), currentBatchResponse)
        .success
        .value
        .set(VerifyCisIdQuery(flowId.toString), "AB12")
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(
          GET,
          unmatchedRoutes.RemoveSubcontractorVerifyRequestController.onPageLoadWithId(flowId, subcontractorId).url
        )

        val result = route(application, request).value

        val rendered = application.injector.instanceOf[RemoveSubcontractorVerifyRequestView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual rendered(
          form,
          subcontractorName,
          subcontractorId,
          Some(flowId)
        )(
          request.addAttr(RequestUserType.CisIdKey, "AB12"),
          messages(application)
        ).toString
      }
    }

    "must redirect to the review page with id when the answer is No" in {
      val flowId      = java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
      val userAnswers = emptyUserAnswers
        .set(CurrentVerificationBatchResponsePage(flowId.toString), currentBatchResponse)
        .success
        .value
        .set(VerifyCisIdQuery(flowId.toString), "AB12")
        .success
        .value

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val request = FakeRequest(
          POST,
          unmatchedRoutes.RemoveSubcontractorVerifyRequestController.onSubmitWithId(flowId, subcontractorId).url
        ).withFormUrlEncodedBody("value" -> "false")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.verify.routes.ReviewUnmatchedSubcontractorsController
          .onPageLoadWithId(flowId)
          .url
      }
    }

    "must return to this tab's client list when the last subcontractor is removed" in {
      val flowId      = java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
      val thisClient  = "AB12"
      val otherClient = "OTHER"
      val userAnswers = emptyUserAnswers
        .set(CisIdQuery, otherClient)
        .success
        .value
        .set(CurrentVerificationBatchResponsePage(flowId.toString), currentBatchResponse)
        .success
        .value
        .set(VerifyCisIdQuery(flowId.toString), thisClient)
        .success
        .value

      val mockService = mock[VerificationService]
      when(mockService.deleteVerification(any(), any(), any())(any()))
        .thenReturn(Future.successful(DeleteVerificationResponse(verificationsCounter = Some(0L))))

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[VerificationService].toInstance(mockService))
        .build()

      running(application) {
        val request = FakeRequest(
          POST,
          unmatchedRoutes.RemoveSubcontractorVerifyRequestController.onSubmitWithId(flowId, subcontractorId).url
        ).withFormUrlEncodedBody("value" -> "true")

        val result    = route(application, request).value
        val appConfig = application.injector.instanceOf[FrontendAppConfig]

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual appConfig.manageYourSubcontractorsUrl(thisClient)
      }
    }
  }
}
