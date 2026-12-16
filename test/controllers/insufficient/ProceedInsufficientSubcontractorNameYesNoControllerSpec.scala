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

package controllers.insufficient

import base.{SpecBase, WithFakeCisTaxpayer}
import controllers.routes
import controllers.insufficient.routes as insufficientRoutes
import forms.insufficient.ProceedInsufficientSubcontractorNameYesNoFormProvider
import models.response.GetCurrentVerificationBatchResponse
import models.{NormalMode, SubcontractorCurrentVerification, UserAnswers, VerificationBatchCurrentVerification, VerificationCurrentVerification}
import models.requests.RequestUserType
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.insufficient.{ProceedInsufficientSubcontractorNameYesNoForFlowPage, ProceedInsufficientSubcontractorNameYesNoPage}
import pages.verify.CurrentVerificationBatchResponsePage
import models.JourneyNamespace
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import services.VerificationService
import uk.gov.hmrc.http.HeaderCarrier
import views.html.insufficient.ProceedInsufficientSubcontractorNameYesNoView

import java.util.UUID
import scala.concurrent.Future

class ProceedInsufficientSubcontractorNameYesNoControllerSpec
    extends SpecBase
    with WithFakeCisTaxpayer
    with MockitoSugar {

  private val formProvider =
    new ProceedInsufficientSubcontractorNameYesNoFormProvider()

  private val form: Form[Boolean] =
    formProvider()

  private val subcontractorName =
    "Test Subcontractor"

  private val subcontractorId: Long =
    10L

  private val unmappedSubcontractorId: Long =
    999999L

  private val mode =
    NormalMode

  private lazy val proceedInsufficientSubcontractorNameYesNoRoute =
    insufficientRoutes.ProceedInsufficientSubcontractorNameYesNoController
      .onPageLoad(subcontractorId)
      .url

  private lazy val proceedInsufficientSubcontractorNameYesNoUnmappedSubcontractorIdRoute =
    insufficientRoutes.ProceedInsufficientSubcontractorNameYesNoController
      .onPageLoad(unmappedSubcontractorId)
      .url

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

  private def currentBatchResponseWithProceed(
    proceed: Option[String]
  ): GetCurrentVerificationBatchResponse =
    currentBatchResponse.copy(
      verifications = currentBatchResponse.verifications.map(
        _.copy(proceed = proceed)
      )
    )

  private def userAnswersWithCurrentBatch(
    response: GetCurrentVerificationBatchResponse = currentBatchResponse
  ): UserAnswers =
    emptyUserAnswers
      .set(CurrentVerificationBatchResponsePage, response)
      .success
      .value

  private def userAnswersWithCisIdAndCurrentBatch(
    response: GetCurrentVerificationBatchResponse = currentBatchResponse
  ): UserAnswers =
    emptyUserAnswers
      .set(CisIdQuery, "1")
      .success
      .value
      .set(CurrentVerificationBatchResponsePage, response)
      .success
      .value

  // ---- scoped (flowId) helpers -------------------------------------------------------------

  private val flowId   = UUID.fromString("11111111-1111-1111-1111-111111111111")
  private val scopedId = flowId.toString
  private val cisId    = "AB12"

  private lazy val scopedPageRoute =
    insufficientRoutes.ProceedInsufficientSubcontractorNameYesNoController
      .onPageLoadWithId(flowId, subcontractorId)
      .url

  private lazy val scopedUnmappedPageRoute =
    insufficientRoutes.ProceedInsufficientSubcontractorNameYesNoController
      .onPageLoadWithId(flowId, unmappedSubcontractorId)
      .url

  private lazy val scopedSubmitRoute =
    insufficientRoutes.ProceedInsufficientSubcontractorNameYesNoController
      .onSubmitWithId(flowId, subcontractorId)
      .url

  private lazy val scopedUnmappedSubmitRoute =
    insufficientRoutes.ProceedInsufficientSubcontractorNameYesNoController
      .onSubmitWithId(flowId, unmappedSubcontractorId)
      .url

  private lazy val scopedFormAction =
    Some(
      insufficientRoutes.ProceedInsufficientSubcontractorNameYesNoController
        .onSubmitWithId(flowId, subcontractorId)
    )

  private lazy val reviewScopedRoute =
    controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
      .onPageLoadWithId(flowId)
      .url

  private lazy val scopedAnswerPage =
    ProceedInsufficientSubcontractorNameYesNoForFlowPage(scopedId, subcontractorId.toString)

  private lazy val legacyAnswerPage =
    ProceedInsufficientSubcontractorNameYesNoPage(subcontractorId.toString)

  private def scopedAnswersWithCurrentBatch(
    response: GetCurrentVerificationBatchResponse = currentBatchResponse
  ): UserAnswers =
    emptyUserAnswers
      .set(VerifyCisIdQuery(scopedId), cisId)
      .success
      .value
      .set(CurrentVerificationBatchResponsePage(scopedId), response)
      .success
      .value

  private def stubProceedSucceeds(mockService: VerificationService): Unit =
    when(
      mockService.proceedInsufficientVerification(
        any[String],
        any[Long],
        any[GetCurrentVerificationBatchResponse]
      )(any[HeaderCarrier])
    ).thenReturn(Future.successful(()))

  private def stubScopedRefreshesReturnArgument(mockService: VerificationService): Unit = {
    when(
      mockService.getCurrentVerificationBatch(any[UserAnswers], any[Option[String]])(any[HeaderCarrier])
    ).thenAnswer { invocation =>
      Future.successful(invocation.getArgument[UserAnswers](0))
    }

    when(
      mockService.refreshNewestVerificationBatch(any[UserAnswers], any[Option[String]])(any[HeaderCarrier])
    ).thenAnswer { invocation =>
      Future.successful(invocation.getArgument[UserAnswers](0))
    }
  }

  "ProceedInsufficientSubcontractorNameYesNo Controller" - {

    "onPageLoad" - {

      "must return OK and the correct view when the question has not previously been answered" in {

        val userAnswers =
          userAnswersWithCurrentBatch()

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              proceedInsufficientSubcontractorNameYesNoRoute
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[ProceedInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(
              form,
              mode,
              subcontractorName,
              subcontractorId
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must populate the view when the question has previously been answered NO" in {

        val userAnswers =
          userAnswersWithCurrentBatch()
            .set(
              ProceedInsufficientSubcontractorNameYesNoPage(
                subcontractorId.toString
              ),
              false
            )
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              proceedInsufficientSubcontractorNameYesNoRoute
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[ProceedInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(
              form.fill(false),
              mode,
              subcontractorName,
              subcontractorId
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must populate the view when the stored answer is YES but the verification has not proceeded" in {

        val response =
          currentBatchResponseWithProceed(None)

        val userAnswers =
          userAnswersWithCurrentBatch(response)
            .set(
              ProceedInsufficientSubcontractorNameYesNoPage(
                subcontractorId.toString
              ),
              true
            )
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              proceedInsufficientSubcontractorNameYesNoRoute
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[ProceedInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(
              form.fill(true),
              mode,
              subcontractorName,
              subcontractorId
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must return OK when the verification proceed value is N" in {

        val response =
          currentBatchResponseWithProceed(Some("N"))

        val userAnswers =
          userAnswersWithCurrentBatch(response)

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              proceedInsufficientSubcontractorNameYesNoRoute
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[ProceedInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(
              form,
              mode,
              subcontractorName,
              subcontractorId
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must redirect to Review Insufficient Information Subcontractors when the verification has already proceeded" in {

        val response =
          currentBatchResponseWithProceed(Some("Y"))

        val userAnswers =
          userAnswersWithCurrentBatch(response)

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              proceedInsufficientSubcontractorNameYesNoRoute
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
              .onPageLoad()
              .url
        }
      }

      "must redirect to Journey Recovery when the current verification batch is missing" in {

        val application =
          applicationBuilder(userAnswers = Some(emptyUserAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              proceedInsufficientSubcontractorNameYesNoRoute
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.JourneyRecoveryController
              .onPageLoad()
              .url
        }
      }

      "must redirect to Journey Recovery when the subcontractor ID is not found" in {

        val userAnswers =
          userAnswersWithCurrentBatch()

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              proceedInsufficientSubcontractorNameYesNoUnmappedSubcontractorIdRoute
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.JourneyRecoveryController
              .onPageLoad()
              .url
        }
      }
    }

    "onSubmit" - {

      "must save the answer, proceed with the verification and redirect when YES is submitted" in {

        val userAnswers =
          userAnswersWithCisIdAndCurrentBatch()

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        when(
          mockVerificationService
            .proceedInsufficientVerification(
              any(),
              any(),
              any()
            )(
              any()
            )
        ).thenReturn(Future.successful(()))

        when(
          mockVerificationService
            .getCurrentVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )
        ).thenReturn(Future.successful(userAnswers))

        when(
          mockVerificationService
            .refreshNewestVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )
        ).thenReturn(Future.successful(userAnswers))

        when(
          mockSessionRepository.set(
            any[UserAnswers]
          )
        ).thenReturn(Future.successful(true))

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[SessionRepository]
                .toInstance(mockSessionRepository),
              bind[VerificationService]
                .toInstance(mockVerificationService)
            )
            .build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              proceedInsufficientSubcontractorNameYesNoRoute
            ).withFormUrlEncodedBody(
              "value" -> "true"
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
              .onPageLoad()
              .url

          verify(mockVerificationService)
            .proceedInsufficientVerification(
              any(),
              any(),
              any()
            )(
              any()
            )

          verify(mockSessionRepository)
            .set(any[UserAnswers])
        }
      }

      "must save the answer and redirect without proceeding the verification when NO is submitted" in {

        val userAnswers =
          userAnswersWithCisIdAndCurrentBatch()

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        when(
          mockSessionRepository.set(
            any[UserAnswers]
          )
        ).thenReturn(Future.successful(true))

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[SessionRepository]
                .toInstance(mockSessionRepository),
              bind[VerificationService]
                .toInstance(mockVerificationService)
            )
            .build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              proceedInsufficientSubcontractorNameYesNoRoute
            ).withFormUrlEncodedBody(
              "value" -> "false"
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
              .onPageLoad()
              .url

          verify(
            mockVerificationService,
            never()
          ).proceedInsufficientVerification(
            any(),
            any(),
            any()
          )(
            any()
          )

          verify(mockSessionRepository)
            .set(any[UserAnswers])
        }
      }

      "must return Bad Request and display form errors when invalid data is submitted" in {

        val userAnswers =
          userAnswersWithCisIdAndCurrentBatch()

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              proceedInsufficientSubcontractorNameYesNoRoute
            ).withFormUrlEncodedBody(
              "value" -> ""
            )

          val boundForm =
            form.bind(
              Map("value" -> "")
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[ProceedInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual BAD_REQUEST

          contentAsString(result) mustEqual
            view(
              boundForm,
              mode,
              subcontractorName,
              subcontractorId
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must redirect to Journey Recovery when the current verification batch is missing" in {

        val userAnswers =
          emptyUserAnswers
            .set(CisIdQuery, "1")
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              proceedInsufficientSubcontractorNameYesNoRoute
            ).withFormUrlEncodedBody(
              "value" -> "true"
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.JourneyRecoveryController
              .onPageLoad()
              .url
        }
      }

      "must redirect to Journey Recovery when the CIS ID is missing and YES is submitted" in {

        val userAnswers =
          userAnswersWithCurrentBatch()

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              proceedInsufficientSubcontractorNameYesNoRoute
            ).withFormUrlEncodedBody(
              "value" -> "true"
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.JourneyRecoveryController
              .onPageLoad()
              .url
        }
      }

      "must redirect to Journey Recovery when the subcontractor ID is not found" in {

        val userAnswers =
          userAnswersWithCisIdAndCurrentBatch()

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              proceedInsufficientSubcontractorNameYesNoUnmappedSubcontractorIdRoute
            ).withFormUrlEncodedBody(
              "value" -> "true"
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.JourneyRecoveryController
              .onPageLoad()
              .url
        }
      }

      "must redirect to Journey Recovery when proceeding the insufficient verification fails" in {

        val userAnswers =
          userAnswersWithCisIdAndCurrentBatch()

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        when(
          mockVerificationService
            .proceedInsufficientVerification(
              any(),
              any(),
              any()
            )(
              any()
            )
        ).thenReturn(
          Future.failed(
            new RuntimeException("API failure")
          )
        )

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[SessionRepository]
                .toInstance(mockSessionRepository),
              bind[VerificationService]
                .toInstance(mockVerificationService)
            )
            .build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              proceedInsufficientSubcontractorNameYesNoRoute
            ).withFormUrlEncodedBody(
              "value" -> "true"
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.JourneyRecoveryController
              .onPageLoad()
              .url
        }
      }

      "must redirect to Journey Recovery when saving the updated UserAnswers fails after YES is submitted" in {

        val userAnswers =
          userAnswersWithCisIdAndCurrentBatch()

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        when(
          mockVerificationService
            .proceedInsufficientVerification(
              any(),
              any(),
              any()
            )(
              any()
            )
        ).thenReturn(Future.successful(()))

        when(
          mockVerificationService
            .getCurrentVerificationBatch(
              any[UserAnswers]
            )(
              any[HeaderCarrier]
            )
        ).thenReturn(Future.successful(userAnswers))

        when(
          mockVerificationService
            .refreshNewestVerificationBatch(
              any[UserAnswers]
            )(
              any[HeaderCarrier]
            )
        ).thenReturn(Future.successful(userAnswers))

        when(
          mockSessionRepository.set(
            any[UserAnswers]
          )
        ).thenReturn(
          Future.failed(
            new RuntimeException("Repository failure")
          )
        )

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[SessionRepository]
                .toInstance(mockSessionRepository),
              bind[VerificationService]
                .toInstance(mockVerificationService)
            )
            .build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              proceedInsufficientSubcontractorNameYesNoRoute
            ).withFormUrlEncodedBody(
              "value" -> "true"
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.JourneyRecoveryController
              .onPageLoad()
              .url
        }
      }

      "must redirect to Journey Recovery when saving the updated UserAnswers fails after NO is submitted" in {

        val userAnswers =
          userAnswersWithCisIdAndCurrentBatch()

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        when(
          mockSessionRepository.set(
            any[UserAnswers]
          )
        ).thenReturn(
          Future.failed(
            new RuntimeException("Repository failure")
          )
        )

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[SessionRepository]
                .toInstance(mockSessionRepository),
              bind[VerificationService]
                .toInstance(mockVerificationService)
            )
            .build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              proceedInsufficientSubcontractorNameYesNoRoute
            ).withFormUrlEncodedBody(
              "value" -> "false"
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.JourneyRecoveryController
              .onPageLoad()
              .url

          verify(
            mockVerificationService,
            never()
          ).proceedInsufficientVerification(
            any(),
            any(),
            any()
          )(
            any()
          )
        }
      }
    }

    "onPageLoadWithId" - {

      "must return OK and the correct view when the question has not previously been answered" in {

        val application =
          applicationBuilder(userAnswers = Some(scopedAnswersWithCurrentBatch()))
            .build()

        running(application) {

          val request = FakeRequest(GET, scopedPageRoute)
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[ProceedInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form, mode, subcontractorName, subcontractorId, scopedFormAction)(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must populate the view when the scoped question has previously been answered NO" in {

        val userAnswers =
          scopedAnswersWithCurrentBatch()
            .set(scopedAnswerPage, false)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request = FakeRequest(GET, scopedPageRoute)
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[ProceedInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form.fill(false), mode, subcontractorName, subcontractorId, scopedFormAction)(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must populate the view when the scoped stored answer is YES but the verification has not proceeded" in {

        val userAnswers =
          scopedAnswersWithCurrentBatch(currentBatchResponseWithProceed(None))
            .set(scopedAnswerPage, true)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request = FakeRequest(GET, scopedPageRoute)
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[ProceedInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form.fill(true), mode, subcontractorName, subcontractorId, scopedFormAction)(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must not populate the view from the legacy answer" in {

        val userAnswers =
          scopedAnswersWithCurrentBatch()
            .set(legacyAnswerPage, false)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request = FakeRequest(GET, scopedPageRoute)
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[ProceedInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form, mode, subcontractorName, subcontractorId, scopedFormAction)(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must return OK when the verification proceed value is N" in {

        val userAnswers =
          scopedAnswersWithCurrentBatch(currentBatchResponseWithProceed(Some("N")))

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request = FakeRequest(GET, scopedPageRoute)
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[ProceedInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form, mode, subcontractorName, subcontractorId, scopedFormAction)(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must redirect to the scoped Review Insufficient Information Subcontractors page when the verification has already proceeded" in {

        val userAnswers =
          scopedAnswersWithCurrentBatch(currentBatchResponseWithProceed(Some("Y")))

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val result = route(application, FakeRequest(GET, scopedPageRoute)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual reviewScopedRoute
        }
      }

      "must redirect to Journey Recovery when the scoped current verification batch is missing" in {

        val userAnswers =
          emptyUserAnswers
            .set(VerifyCisIdQuery(scopedId), cisId)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val result = route(application, FakeRequest(GET, scopedPageRoute)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when only the legacy current verification batch is present" in {

        val userAnswers =
          emptyUserAnswers
            .set(VerifyCisIdQuery(scopedId), cisId)
            .success
            .value
            .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val result = route(application, FakeRequest(GET, scopedPageRoute)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when the subcontractor ID is not found" in {

        val application =
          applicationBuilder(userAnswers = Some(scopedAnswersWithCurrentBatch()))
            .build()

        running(application) {

          val result = route(application, FakeRequest(GET, scopedUnmappedPageRoute)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when the verify cisId is missing for the flow id" in {

        val userAnswers =
          emptyUserAnswers
            .set(CurrentVerificationBatchResponsePage(scopedId), currentBatchResponse)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val result = route(application, FakeRequest(GET, scopedPageRoute)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when only the add journey cisId is present for the flow id" in {

        val userAnswers =
          emptyUserAnswers
            .set(CisIdQuery(scopedId, JourneyNamespace.AddSubcontractor), cisId)
            .success
            .value
            .set(CurrentVerificationBatchResponsePage(scopedId), currentBatchResponse)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val result = route(application, FakeRequest(GET, scopedPageRoute)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }

    "onSubmitWithId" - {

      "must save the scoped answer, proceed with the verification using the scoped cisId and redirect when YES is submitted" in {

        val userAnswers =
          scopedAnswersWithCurrentBatch()

        val mockSessionRepository = mock[SessionRepository]
        val savedAnswersCaptor    = ArgumentCaptor.forClass(classOf[UserAnswers])
        when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))

        val mockVerificationService = mock[VerificationService]
        stubProceedSucceeds(mockVerificationService)
        stubScopedRefreshesReturnArgument(mockVerificationService)

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[VerificationService].toInstance(mockVerificationService)
            )
            .build()

        running(application) {

          val request =
            FakeRequest(POST, scopedSubmitRoute)
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual reviewScopedRoute

          verify(mockVerificationService).proceedInsufficientVerification(
            eqTo(cisId),
            eqTo(subcontractorId),
            any[GetCurrentVerificationBatchResponse]
          )(any[HeaderCarrier])

          verify(mockVerificationService).getCurrentVerificationBatch(
            any[UserAnswers],
            eqTo(Some(scopedId))
          )(any[HeaderCarrier])

          verify(mockVerificationService).refreshNewestVerificationBatch(
            any[UserAnswers],
            eqTo(Some(scopedId))
          )(any[HeaderCarrier])

          val savedAnswers = savedAnswersCaptor.getValue
          savedAnswers.get(scopedAnswerPage).value mustEqual true
          savedAnswers.get(legacyAnswerPage) mustBe None
        }
      }

      "must save the scoped answer and redirect without proceeding the verification when NO is submitted" in {

        val userAnswers =
          scopedAnswersWithCurrentBatch()

        val mockSessionRepository = mock[SessionRepository]
        val savedAnswersCaptor    = ArgumentCaptor.forClass(classOf[UserAnswers])
        when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))

        val mockVerificationService = mock[VerificationService]

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[VerificationService].toInstance(mockVerificationService)
            )
            .build()

        running(application) {

          val request =
            FakeRequest(POST, scopedSubmitRoute)
              .withFormUrlEncodedBody("value" -> "false")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual reviewScopedRoute

          verify(mockVerificationService, never()).proceedInsufficientVerification(
            any[String],
            any[Long],
            any[GetCurrentVerificationBatchResponse]
          )(any[HeaderCarrier])

          val savedAnswers = savedAnswersCaptor.getValue
          savedAnswers.get(scopedAnswerPage).value mustEqual false
          savedAnswers.get(legacyAnswerPage) mustBe None
        }
      }

      "must return Bad Request and display form errors when invalid data is submitted" in {

        val application =
          applicationBuilder(userAnswers = Some(scopedAnswersWithCurrentBatch()))
            .build()

        running(application) {

          val request =
            FakeRequest(POST, scopedSubmitRoute)
              .withFormUrlEncodedBody("value" -> "")

          val boundForm = form.bind(Map("value" -> ""))

          val result = route(application, request).value
          val view   = application.injector.instanceOf[ProceedInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual BAD_REQUEST

          contentAsString(result) mustEqual
            view(boundForm, mode, subcontractorName, subcontractorId, scopedFormAction)(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must redirect to Journey Recovery when the scoped current verification batch is missing" in {

        val userAnswers =
          emptyUserAnswers
            .set(VerifyCisIdQuery(scopedId), cisId)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .build()

        running(application) {

          val request =
            FakeRequest(POST, scopedSubmitRoute)
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when only the legacy current verification batch is present" in {

        val userAnswers =
          emptyUserAnswers
            .set(VerifyCisIdQuery(scopedId), cisId)
            .success
            .value
            .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
            .success
            .value

        val mockVerificationService = mock[VerificationService]

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(bind[VerificationService].toInstance(mockVerificationService))
            .build()

        running(application) {

          val request =
            FakeRequest(POST, scopedSubmitRoute)
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

          verify(mockVerificationService, never()).proceedInsufficientVerification(
            any[String],
            any[Long],
            any[GetCurrentVerificationBatchResponse]
          )(any[HeaderCarrier])
        }
      }

      "must redirect to Journey Recovery and not proceed when the verify cisId is missing for the flow id" in {

        val userAnswers =
          emptyUserAnswers
            .set(CurrentVerificationBatchResponsePage(scopedId), currentBatchResponse)
            .success
            .value

        val mockVerificationService = mock[VerificationService]

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(bind[VerificationService].toInstance(mockVerificationService))
            .build()

        running(application) {

          val request =
            FakeRequest(POST, scopedSubmitRoute)
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

          verify(mockVerificationService, never()).proceedInsufficientVerification(
            any[String],
            any[Long],
            any[GetCurrentVerificationBatchResponse]
          )(any[HeaderCarrier])
        }
      }

      "must redirect to Journey Recovery and not proceed when only the add journey cisId is present for the flow id" in {

        val userAnswers =
          emptyUserAnswers
            .set(CisIdQuery(scopedId, JourneyNamespace.AddSubcontractor), cisId)
            .success
            .value
            .set(CurrentVerificationBatchResponsePage(scopedId), currentBatchResponse)
            .success
            .value

        val mockVerificationService = mock[VerificationService]

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(bind[VerificationService].toInstance(mockVerificationService))
            .build()

        running(application) {

          val request =
            FakeRequest(POST, scopedSubmitRoute)
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

          verify(mockVerificationService, never()).proceedInsufficientVerification(
            any[String],
            any[Long],
            any[GetCurrentVerificationBatchResponse]
          )(any[HeaderCarrier])
        }
      }

      "must redirect to Journey Recovery when the subcontractor ID is not found" in {

        val application =
          applicationBuilder(userAnswers = Some(scopedAnswersWithCurrentBatch()))
            .build()

        running(application) {

          val request =
            FakeRequest(POST, scopedUnmappedSubmitRoute)
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when proceeding the insufficient verification fails" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]

        when(
          mockVerificationService.proceedInsufficientVerification(
            any[String],
            any[Long],
            any[GetCurrentVerificationBatchResponse]
          )(any[HeaderCarrier])
        ).thenReturn(Future.failed(new RuntimeException("API failure")))

        val application =
          applicationBuilder(userAnswers = Some(scopedAnswersWithCurrentBatch()))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[VerificationService].toInstance(mockVerificationService)
            )
            .build()

        running(application) {

          val request =
            FakeRequest(POST, scopedSubmitRoute)
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when saving the updated UserAnswers fails after YES is submitted" in {

        val mockSessionRepository = mock[SessionRepository]
        when(mockSessionRepository.set(any[UserAnswers]))
          .thenReturn(Future.failed(new RuntimeException("Repository failure")))

        val mockVerificationService = mock[VerificationService]
        stubProceedSucceeds(mockVerificationService)
        stubScopedRefreshesReturnArgument(mockVerificationService)

        val application =
          applicationBuilder(userAnswers = Some(scopedAnswersWithCurrentBatch()))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[VerificationService].toInstance(mockVerificationService)
            )
            .build()

        running(application) {

          val request =
            FakeRequest(POST, scopedSubmitRoute)
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when saving the updated UserAnswers fails after NO is submitted" in {

        val mockSessionRepository = mock[SessionRepository]
        when(mockSessionRepository.set(any[UserAnswers]))
          .thenReturn(Future.failed(new RuntimeException("Repository failure")))

        val mockVerificationService = mock[VerificationService]

        val application =
          applicationBuilder(userAnswers = Some(scopedAnswersWithCurrentBatch()))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[VerificationService].toInstance(mockVerificationService)
            )
            .build()

        running(application) {

          val request =
            FakeRequest(POST, scopedSubmitRoute)
              .withFormUrlEncodedBody("value" -> "false")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

          verify(mockVerificationService, never()).proceedInsufficientVerification(
            any[String],
            any[Long],
            any[GetCurrentVerificationBatchResponse]
          )(any[HeaderCarrier])
        }
      }
    }
  }
}
