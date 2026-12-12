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
import controllers.routes
import forms.verify.ContractorEmailConfirmationNotStoredFormProvider
import models.{CheckMode, NormalMode, UserAnswers}
import models.JourneyNamespace.SubcontractorFinalValidation
import models.finalvalidation.*
import models.verify.ContractorEmailConfirmationStored
import models.response.GetNewestVerificationBatchResponse
import models.requests.RequestUserType
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.{never, verify, verifyNoInteractions, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.finalvalidation.*
import pages.verify.*
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import services.VerifyFinalValidationService
import services.finalvalidation.FinalValidationDraftService
import uk.gov.hmrc.http.HeaderCarrier
import views.html.verify.ContractorEmailConfirmationNotStoredView

import java.util.UUID
import scala.concurrent.Future
import scala.util.Success

class ContractorEmailConfirmationNotStoredControllerSpec extends WithFakeCisTaxpayer with MockitoSugar {

  private def onwardRoute = Call("GET", "/foo")

  private val formProvider = new ContractorEmailConfirmationNotStoredFormProvider()
  private val form         = formProvider()

  private val cisId = "123"

  private val routeUrl                        = "/subcontractor/verify/confirmation-email-not-stored"
  private val finalValidationCompleteRouteUrl =
    "/subcontractor/verify/confirmation-email-not-stored/final-validation-complete"
  private val submitAction: Call              = Call("POST", routeUrl)

  private def newestResponse(email: Option[String]): GetNewestVerificationBatchResponse =
    GetNewestVerificationBatchResponse(
      scheme = Some(
        models.ContractorScheme(
          accountsOfficeReference = None,
          utr = None,
          name = None,
          emailAddress = email
        )
      ),
      subcontractors = Nil,
      verificationBatch = None,
      verifications = Nil,
      submission = None,
      monthlyReturn = None,
      monthlyReturnSubmission = None
    )

  private def verifyFinalValidationServiceWithNoErrors(): VerifyFinalValidationService = {
    val mockVerifyFinalValidationService = mock[VerifyFinalValidationService]
    val validationResult                 = VerifyFinalValidationResult(subcontractors = Seq.empty, failures = Seq.empty)

    when(mockVerifyFinalValidationService.validate(any[String], any[UserAnswers])(any[HeaderCarrier]))
      .thenReturn(Future.successful(validationResult))

    mockVerifyFinalValidationService
  }

  "ContractorEmailConfirmationNotStored Controller" - {

    "must redirect to ContractorEmailConfirmationStoredController on GET when stored email exists" in {

      val ua = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value
        .set(NewestVerificationBatchResponsePage, newestResponse(Some("stored@test.com")))
        .success
        .value

      val mockVerifyFinalValidationService = mock[VerifyFinalValidationService]

      val application = applicationBuilder(userAnswers = Some(ua))
        .overrides(
          bind[VerifyFinalValidationService].toInstance(mockVerifyFinalValidationService)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, routeUrl)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.ContractorEmailConfirmationStoredController.onPageLoad(NormalMode).url

        verifyNoInteractions(mockVerifyFinalValidationService)
      }
    }

    "must redirect to ContractorEmailConfirmationStoredController on POST when stored email exists" in {

      val ua = emptyUserAnswers
        .set(NewestVerificationBatchResponsePage, newestResponse(Some("stored@test.com")))
        .success
        .value

      val mockSessionRepository = mock[SessionRepository]

      val application = applicationBuilder(userAnswers = Some(ua))
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val request = FakeRequest(POST, routeUrl).withFormUrlEncodedBody("value" -> "true")
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.ContractorEmailConfirmationStoredController.onPageLoad(NormalMode).url

        verify(mockSessionRepository, never()).set(any())
      }
    }

    "must return OK and the correct view for a GET when no stored email exists and Final Validation has no errors" in {

      val ua = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value
        .set(NewestVerificationBatchResponsePage, newestResponse(None))
        .success
        .value

      val mockVerifyFinalValidationService = verifyFinalValidationServiceWithNoErrors()

      val application = applicationBuilder(userAnswers = Some(ua))
        .overrides(
          bind[VerifyFinalValidationService].toInstance(mockVerifyFinalValidationService)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, routeUrl)
        val result  = route(application, request).value
        val view    = application.injector.instanceOf[ContractorEmailConfirmationNotStoredView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(form, NormalMode, submitAction)(
            request.addAttr(RequestUserType.CisIdKey, "123"),
            messages(application)
          ).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered and Final Validation has no errors" in {

      val ua = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value
        .set(NewestVerificationBatchResponsePage, newestResponse(None))
        .success
        .value
        .set(ContractorEmailConfirmationNotStoredPage, true)
        .success
        .value

      val mockVerifyFinalValidationService = verifyFinalValidationServiceWithNoErrors()

      val application = applicationBuilder(userAnswers = Some(ua))
        .overrides(
          bind[VerifyFinalValidationService].toInstance(mockVerifyFinalValidationService)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, routeUrl)
        val view    = application.injector.instanceOf[ContractorEmailConfirmationNotStoredView]
        val result  = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(form.fill(true), NormalMode, submitAction)(
            request.addAttr(RequestUserType.CisIdKey, "123"),
            messages(application)
          ).toString
      }
    }

    "must return OK and the correct view after Final Validation when no stored email exists" in {

      val ua = emptyUserAnswers
        .set(NewestVerificationBatchResponsePage, newestResponse(None))
        .success
        .value
        .set(
          VerifyFinalValidationContinuationPage,
          VerifyFinalValidationContinuation.ContractorEmailConfirmationNotStored
        )
        .success
        .value

      val mockSessionRepository               = mock[SessionRepository]
      val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(captor.capture())).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(ua))
        .overrides(
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, finalValidationCompleteRouteUrl)
        val result  = route(application, request).value
        val view    = application.injector.instanceOf[ContractorEmailConfirmationNotStoredView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(form, NormalMode, submitAction)(request, messages(application)).toString

        val savedAnswers = captor.getValue
        savedAnswers.get(VerifyFinalValidationContinuationPage) mustEqual None
      }
    }

    "must populate the view correctly after Final Validation when the question has previously been answered" in {

      val ua = emptyUserAnswers
        .set(NewestVerificationBatchResponsePage, newestResponse(None))
        .success
        .value
        .set(ContractorEmailConfirmationNotStoredPage, true)
        .success
        .value
        .set(
          VerifyFinalValidationContinuationPage,
          VerifyFinalValidationContinuation.ContractorEmailConfirmationNotStored
        )
        .success
        .value

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(ua))
        .overrides(
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, finalValidationCompleteRouteUrl)
        val view    = application.injector.instanceOf[ContractorEmailConfirmationNotStoredView]
        val result  = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(form.fill(true), NormalMode, submitAction)(request, messages(application)).toString
      }
    }

    "must redirect to ContractorEmailConfirmationStoredController after Final Validation when stored email exists" in {

      val ua = emptyUserAnswers
        .set(NewestVerificationBatchResponsePage, newestResponse(Some("stored@test.com")))
        .success
        .value
        .set(
          VerifyFinalValidationContinuationPage,
          VerifyFinalValidationContinuation.ContractorEmailConfirmationNotStored
        )
        .success
        .value

      val mockSessionRepository = mock[SessionRepository]

      val application = applicationBuilder(userAnswers = Some(ua))
        .overrides(
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, finalValidationCompleteRouteUrl)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.ContractorEmailConfirmationStoredController
            .onPageLoadAfterFinalValidation(NormalMode)
            .url

        verify(mockSessionRepository, never()).set(any())
      }
    }

    "must redirect to the next page when valid data is submitted (no stored email)" in {

      val ua = emptyUserAnswers
        .set(NewestVerificationBatchResponsePage, newestResponse(None))
        .success
        .value

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(ua))
        .overrides(
          bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

      running(application) {
        val request = FakeRequest(POST, routeUrl).withFormUrlEncodedBody(("value", "true"))
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must remove ContractorEmailConfirmationStoredPage from user answers when submitting (no stored email, stored already set)" in {

      val ua = emptyUserAnswers
        .set(NewestVerificationBatchResponsePage, newestResponse(None))
        .success
        .value
        .set(ContractorEmailConfirmationStoredPage, ContractorEmailConfirmationStored.CurrentEmail)
        .success
        .value

      val mockSessionRepository               = mock[SessionRepository]
      val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
      when(mockSessionRepository.set(captor.capture())).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(ua))
        .overrides(
          bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

      running(application) {
        val request = FakeRequest(POST, routeUrl).withFormUrlEncodedBody(("value", "true"))
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url

        val savedAnswers = captor.getValue
        savedAnswers.get(ContractorEmailConfirmationStoredPage) mustEqual None
      }
    }

    "must return a Bad Request and errors when invalid data is submitted (no stored email)" in {

      val ua = emptyUserAnswers
        .set(NewestVerificationBatchResponsePage, newestResponse(None))
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(ua)).build()

      running(application) {
        val request   = FakeRequest(POST, routeUrl).withFormUrlEncodedBody(("value", ""))
        val boundForm = form.bind(Map("value" -> ""))
        val view      = application.injector.instanceOf[ContractorEmailConfirmationNotStoredView]
        val result    = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual
          view(boundForm, NormalMode, submitAction)(request, messages(application)).toString
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, routeUrl)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(POST, routeUrl).withFormUrlEncodedBody(("value", "true"))
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }
  }

  // Multi-tab
  private val scopedCisId   = "AB12"
  private val scopedDraftId = "scoped-draft-id"
  private val flowId        = UUID.fromString("11111111-1111-1111-1111-111111111111")
  private val id            = flowId.toString
  private val otherId       = "22222222-2222-2222-2222-222222222222"

  private def scopedUserAnswers: UserAnswers =
    emptyUserAnswers
      .set(CisIdQuery, cisId)
      .success
      .value
      .set(NewestVerificationBatchResponsePage, newestResponse(Some("legacy@test.com")))
      .success
      .value
      .set(VerifyCisIdQuery(id), scopedCisId)
      .success
      .value
      .set(NewestVerificationBatchResponsePage(id), newestResponse(None))
      .success
      .value
      .setOrException(VerifyFinalValidationSourcePage(id), VerifyFinalValidationSource.SelectSubcontractor)

  private def scopedRoute =
    controllers.verify.routes.ContractorEmailConfirmationNotStoredController.onPageLoadWithId(flowId, NormalMode).url

  private def scopedAfterFinalValidationRoute =
    controllers.verify.routes.ContractorEmailConfirmationNotStoredController
      .onPageLoadAfterFinalValidationWithId(flowId, NormalMode)
      .url

  private def scopedSubmitAction =
    controllers.verify.routes.ContractorEmailConfirmationNotStoredController.onSubmitWithId(flowId, NormalMode)

  "ContractorEmailConfirmationNotStoredController.onPageLoadWithId" - {

    "must render the scoped email confirmation page when Final Validation has no errors" in {

      val validationService = mock[VerifyFinalValidationService]
      val draftService      = mock[FinalValidationDraftService]
      val answers           = scopedUserAnswers

      when(validationService.validate(any[String], any[UserAnswers], any[Option[String]])(any[HeaderCarrier]))
        .thenReturn(Future.successful(VerifyFinalValidationResult(Seq.empty, Seq.empty)))

      val application = applicationBuilder(userAnswers = Some(answers))
        .overrides(
          bind[VerifyFinalValidationService].toInstance(validationService),
          bind[FinalValidationDraftService].toInstance(draftService)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, scopedRoute)
        val result  = route(application, request).value
        val view    = application.injector.instanceOf[ContractorEmailConfirmationNotStoredView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(form, NormalMode, scopedSubmitAction)(
            request.addAttr(RequestUserType.CisIdKey, scopedCisId),
            messages(application)
          ).toString

        verifyNoInteractions(draftService)
      }
    }

    "must create a scoped Final Validation draft and redirect to scoped Review Subcontractor Details when validation fails" in {

      val validationService = mock[VerifyFinalValidationService]
      val draftService      = mock[FinalValidationDraftService]
      val draftBuilder      = mock[FinalValidationDraftRequestBuilder]
      val sessionRepository = mock[SessionRepository]

      val answers = scopedUserAnswers
        .setOrException(FinalValidationDraftIdPage, "legacy-draft-id")
        .setOrException(FinalValidationDraftIdPage(otherId), "other-draft-id")

      val validation = VerifyFinalValidationResult(
        subcontractors = Seq.empty,
        failures = Seq(
          SubcontractorFinalValidationFailure(
            subcontractorId = 1L,
            issues = Seq(FinalValidationIssue(FinalValidationField.Utr, Some("1234567890"))),
            subbieResourceRef = Some(100L)
          )
        )
      )

      val createRequest = CreateFinalValidationDraftRequest(
        instanceId = scopedCisId,
        context = "VerifySubcontractor",
        subcontractors = Seq(
          CreateFinalValidationDraftSubcontractor(
            subcontractorId = 1L,
            subbieResourceRef = 100L,
            baseVersion = Some(1),
            subcontractorType = Some("Individual"),
            displayName = "John Smith",
            details = FinalValidationSubcontractorDetails(utr = Some("1234567890")),
            issues = Seq(FinalValidationDraftIssue("utr", Some("1234567890")))
          )
        )
      )

      when(validationService.validate(any[String], any[UserAnswers], any[Option[String]])(any[HeaderCarrier]))
        .thenReturn(Future.successful(validation))

      when(draftBuilder.build(scopedCisId, validation)).thenReturn(Success(createRequest))

      when(draftService.create(any[CreateFinalValidationDraftRequest])(any[HeaderCarrier]))
        .thenReturn(Future.successful(scopedDraftId))

      when(sessionRepository.set(any[UserAnswers])).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(answers))
        .overrides(
          bind[VerifyFinalValidationService].toInstance(validationService),
          bind[FinalValidationDraftService].toInstance(draftService),
          bind[FinalValidationDraftRequestBuilder].toInstance(draftBuilder),
          bind[SessionRepository].toInstance(sessionRepository)
        )
        .build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.finalvalidations.routes.ReviewSubcontractorDetailsController.onPageLoadWithId(flowId).url

        verify(draftBuilder).build(scopedCisId, validation)

        val requestCaptor = ArgumentCaptor.forClass(classOf[CreateFinalValidationDraftRequest])
        verify(draftService).create(requestCaptor.capture())(any[HeaderCarrier])
        requestCaptor.getValue mustEqual createRequest

        val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(sessionRepository).set(captor.capture())

        val savedAnswers = captor.getValue

        savedAnswers.get(CisIdQuery(id, SubcontractorFinalValidation)) mustEqual Some(scopedCisId)
        savedAnswers.get(FinalValidationDraftIdPage(id)) mustEqual Some(scopedDraftId)
        savedAnswers.get(VerifyFinalValidationModePage(id)) mustEqual Some("NormalMode")
        savedAnswers.get(FinalValidationContextPage(id)) mustEqual Some(FinalValidationContext.VerifySubcontractor)
        savedAnswers.get(VerifyFinalValidationContinuationPage(id)) mustEqual
          Some(VerifyFinalValidationContinuation.ContractorEmailConfirmationNotStored)

        savedAnswers.get(VerifyFinalValidationSourcePage(id)) mustEqual
          Some(VerifyFinalValidationSource.SelectSubcontractor)

        savedAnswers.get(VerifyCisIdQuery(id)) mustEqual Some(scopedCisId)
        savedAnswers.get(FinalValidationDraftIdPage) mustEqual Some("legacy-draft-id")
        savedAnswers.get(FinalValidationDraftIdPage(otherId)) mustEqual Some("other-draft-id")
        savedAnswers.get(VerifyFinalValidationContinuationPage) mustEqual None
      }
    }
  }

  "ContractorEmailConfirmationNotStoredController.onPageLoadAfterFinalValidationWithId" - {

    "must render the scoped email confirmation page without rerunning Final Validation" in {

      val validationService = mock[VerifyFinalValidationService]
      val draftService      = mock[FinalValidationDraftService]
      val sessionRepository = mock[SessionRepository]

      val answers = scopedUserAnswers
        .setOrException(ContractorEmailConfirmationNotStoredPage(id), true)
        .setOrException(
          VerifyFinalValidationContinuationPage,
          VerifyFinalValidationContinuation.ContractorEmailConfirmationStored
        )
        .setOrException(
          VerifyFinalValidationContinuationPage(otherId),
          VerifyFinalValidationContinuation.ContractorEmailConfirmationNotStored
        )

      when(sessionRepository.set(any[UserAnswers])).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(answers))
        .overrides(
          bind[VerifyFinalValidationService].toInstance(validationService),
          bind[FinalValidationDraftService].toInstance(draftService),
          bind[SessionRepository].toInstance(sessionRepository)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, scopedAfterFinalValidationRoute)
        val result  = route(application, request).value
        val view    = application.injector.instanceOf[ContractorEmailConfirmationNotStoredView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(form.fill(true), NormalMode, scopedSubmitAction)(
            request.addAttr(RequestUserType.CisIdKey, scopedCisId),
            messages(application)
          ).toString

        val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(sessionRepository).set(captor.capture())

        val savedAnswers = captor.getValue

        savedAnswers.get(VerifyFinalValidationContinuationPage(id)) mustEqual None
        savedAnswers.get(VerifyFinalValidationContinuationPage) mustEqual
          Some(VerifyFinalValidationContinuation.ContractorEmailConfirmationStored)
        savedAnswers.get(VerifyFinalValidationContinuationPage(otherId)) mustEqual
          Some(VerifyFinalValidationContinuation.ContractorEmailConfirmationNotStored)

        verifyNoInteractions(validationService, draftService)
      }
    }

    "must redirect to scoped email stored after Final Validation when a stored email exists" in {

      val validationService = mock[VerifyFinalValidationService]
      val draftService      = mock[FinalValidationDraftService]
      val sessionRepository = mock[SessionRepository]

      val answers = scopedUserAnswers
        .set(NewestVerificationBatchResponsePage(id), newestResponse(Some("stored@test.com")))
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(answers))
        .overrides(
          bind[VerifyFinalValidationService].toInstance(validationService),
          bind[FinalValidationDraftService].toInstance(draftService),
          bind[SessionRepository].toInstance(sessionRepository)
        )
        .build()

      running(application) {
        val request = FakeRequest(
          GET,
          controllers.verify.routes.ContractorEmailConfirmationNotStoredController
            .onPageLoadAfterFinalValidationWithId(flowId, CheckMode)
            .url
        )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.ContractorEmailConfirmationStoredController
            .onPageLoadAfterFinalValidationWithId(flowId, CheckMode)
            .url

        verifyNoInteractions(validationService, draftService, sessionRepository)
      }
    }
  }

  "ContractorEmailConfirmationNotStoredController.onSubmitWithId" - {

    "must save the scoped answer and remove only the scoped stored email confirmation answer" in {

      val sessionRepository = mock[SessionRepository]

      val answers = scopedUserAnswers
        .setOrException(ContractorEmailConfirmationStoredPage, ContractorEmailConfirmationStored.CurrentEmail)
        .setOrException(ContractorEmailConfirmationStoredPage(id), ContractorEmailConfirmationStored.CurrentEmail)
        .setOrException(
          ContractorEmailConfirmationStoredPage(otherId),
          ContractorEmailConfirmationStored.DifferentEmail
        )

      when(sessionRepository.set(any[UserAnswers])).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(answers))
        .overrides(
          bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
          bind[SessionRepository].toInstance(sessionRepository)
        )
        .build()

      running(application) {
        val request = FakeRequest(POST, scopedSubmitAction.url).withFormUrlEncodedBody("value" -> "true")
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url

        val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(sessionRepository).set(captor.capture())

        val savedAnswers = captor.getValue

        savedAnswers.get(ContractorEmailConfirmationNotStoredPage(id)) mustEqual Some(true)
        savedAnswers.get(ContractorEmailConfirmationStoredPage(id)) mustEqual None
        savedAnswers.get(ContractorEmailConfirmationNotStoredPage) mustEqual None

        savedAnswers.get(ContractorEmailConfirmationStoredPage) mustEqual
          Some(ContractorEmailConfirmationStored.CurrentEmail)

        savedAnswers.get(ContractorEmailConfirmationStoredPage(otherId)) mustEqual
          Some(ContractorEmailConfirmationStored.DifferentEmail)
      }
    }
  }

  "ContractorEmailConfirmationNotStoredController scoped batch recovery" - {

    val endpoints: Seq[(String, String, () => String)] = Seq(
      ("onPageLoadWithId", GET, () => scopedRoute),
      ("onSubmitWithId", POST, () => scopedSubmitAction.url),
      ("onPageLoadAfterFinalValidationWithId", GET, () => scopedAfterFinalValidationRoute)
    )

    endpoints.foreach { case (endpoint, method, url) =>
      s"$endpoint must redirect to Journey Recovery when the scoped batch is missing but a legacy batch exists" in {

        val validationService = mock[VerifyFinalValidationService]
        val draftService      = mock[FinalValidationDraftService]
        val sessionRepository = mock[SessionRepository]

        val answers = scopedUserAnswers.remove(NewestVerificationBatchResponsePage(id)).success.value

        val application = applicationBuilder(userAnswers = Some(answers))
          .overrides(
            bind[VerifyFinalValidationService].toInstance(validationService),
            bind[FinalValidationDraftService].toInstance(draftService),
            bind[SessionRepository].toInstance(sessionRepository)
          )
          .build()

        running(application) {
          val request = FakeRequest(method, url())
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

          verifyNoInteractions(validationService, draftService, sessionRepository)
        }
      }
    }
  }
}
