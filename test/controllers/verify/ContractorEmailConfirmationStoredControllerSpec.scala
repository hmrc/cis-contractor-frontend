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
import forms.verify.ContractorEmailConfirmationStoredFormProvider
import models.JourneyNamespace.SubcontractorFinalValidation
import models.finalvalidation.*
import models.verify.ContractorEmailConfirmationStored
import models.{CheckMode, ContractorScheme, NormalMode, UserAnswers}
import models.response.GetNewestVerificationBatchResponse
import models.requests.RequestUserType
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.{verify, verifyNoInteractions, when}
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
import views.html.verify.ContractorEmailConfirmationStoredView

import java.util.UUID
import scala.concurrent.Future
import scala.util.Success

class ContractorEmailConfirmationStoredControllerSpec extends WithFakeCisTaxpayer with MockitoSugar {

  def onwardRoute: Call = Call("GET", "/foo")

  val formProvider      = new ContractorEmailConfirmationStoredFormProvider()
  private val form      = formProvider()
  private val testEmail = "test@example.com"
  private val cisId     = "123"

  private val contractorEmailConfirmationStoredRoute                     =
    "/subcontractor/verify/confirmation-email-stored"
  private val contractorEmailConfirmationStoredAfterFinalValidationRoute =
    "/subcontractor/verify/confirmation-email-stored/final-validation-complete"
  private val submitAction: Call                                         = Call("POST", contractorEmailConfirmationStoredRoute)

  private val testScheme = ContractorScheme(
    accountsOfficeReference = Some("123PA12345678"),
    utr = Some("123"),
    name = Some("peter"),
    emailAddress = Some(testEmail)
  )

  private val testResponse = GetNewestVerificationBatchResponse(
    scheme = Some(testScheme),
    subcontractors = Seq.empty,
    verificationBatch = None,
    verifications = Seq.empty,
    submission = None,
    monthlyReturn = None,
    monthlyReturnSubmission = None
  )

  private def userAnswersWithEmail: UserAnswers =
    emptyUserAnswers
      .set(CisIdQuery, cisId)
      .success
      .value
      .set(NewestVerificationBatchResponsePage, testResponse)
      .success
      .value

  private def verifyFinalValidationServiceWithNoErrors(): VerifyFinalValidationService = {
    val mockVerifyFinalValidationService = mock[VerifyFinalValidationService]

    when(mockVerifyFinalValidationService.validate(any(), any())(any()))
      .thenReturn(
        Future.successful(
          VerifyFinalValidationResult(subcontractors = Seq.empty, failures = Seq.empty)
        )
      )

    mockVerifyFinalValidationService
  }

  "ContractorEmailConfirmationStored Controller" - {

    "must return OK and the correct view for a GET when Final Validation has no errors" in {

      val mockVerifyFinalValidationService = verifyFinalValidationServiceWithNoErrors()

      val application = applicationBuilder(userAnswers = Some(userAnswersWithEmail))
        .overrides(
          bind[VerifyFinalValidationService].toInstance(mockVerifyFinalValidationService)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, contractorEmailConfirmationStoredRoute)
        val result  = route(application, request).value
        val view    = application.injector.instanceOf[ContractorEmailConfirmationStoredView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form, NormalMode, testEmail, submitAction)(
          request.addAttr(RequestUserType.CisIdKey, "123"),
          messages(application)
        ).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered and Final Validation has no errors" in {

      val userAnswers = userAnswersWithEmail
        .set(ContractorEmailConfirmationStoredPage, ContractorEmailConfirmationStored.CurrentEmail)
        .success
        .value

      val mockVerifyFinalValidationService = verifyFinalValidationServiceWithNoErrors()

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(
          bind[VerifyFinalValidationService].toInstance(mockVerifyFinalValidationService)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, contractorEmailConfirmationStoredRoute)
        val result  = route(application, request).value
        val view    = application.injector.instanceOf[ContractorEmailConfirmationStoredView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form.fill(ContractorEmailConfirmationStored.CurrentEmail),
          NormalMode,
          testEmail,
          submitAction
        )(request.addAttr(RequestUserType.CisIdKey, "123"), messages(application)).toString
      }
    }

    "must redirect to ContractorEmailConfirmationNotStored for a GET when the email address is absent from the scheme" in {

      val responseWithNoEmail = testResponse.copy(scheme = Some(testScheme.copy(emailAddress = None)))
      val userAnswers         = emptyUserAnswers
        .set(CisIdQuery, cisId)
        .success
        .value
        .set(NewestVerificationBatchResponsePage, responseWithNoEmail)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, contractorEmailConfirmationStoredRoute)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.ContractorEmailConfirmationNotStoredController.onPageLoad(NormalMode).url
      }
    }

    "must redirect to Journey Recovery for a GET when no batch response is stored" in {

      val userAnswers = emptyUserAnswers.set(CisIdQuery, cisId).success.value
      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, contractorEmailConfirmationStoredRoute)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, contractorEmailConfirmationStoredRoute)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must return OK and the correct view after Final Validation" in {

      val userAnswers = userAnswersWithEmail
        .set(
          VerifyFinalValidationContinuationPage,
          VerifyFinalValidationContinuation.ContractorEmailConfirmationStored
        )
        .success
        .value

      val mockSessionRepository               = mock[SessionRepository]
      val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(captor.capture())).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, contractorEmailConfirmationStoredAfterFinalValidationRoute)
        val result  = route(application, request).value
        val view    = application.injector.instanceOf[ContractorEmailConfirmationStoredView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form, NormalMode, testEmail, submitAction)(
          request,
          messages(application)
        ).toString

        val savedAnswers = captor.getValue
        savedAnswers.get(VerifyFinalValidationContinuationPage) mustEqual None
      }
    }

    "must populate the view correctly after Final Validation when the question has previously been answered" in {

      val userAnswers = userAnswersWithEmail
        .set(ContractorEmailConfirmationStoredPage, ContractorEmailConfirmationStored.CurrentEmail)
        .success
        .value
        .set(
          VerifyFinalValidationContinuationPage,
          VerifyFinalValidationContinuation.ContractorEmailConfirmationStored
        )
        .success
        .value

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, contractorEmailConfirmationStoredAfterFinalValidationRoute)
        val result  = route(application, request).value
        val view    = application.injector.instanceOf[ContractorEmailConfirmationStoredView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form.fill(ContractorEmailConfirmationStored.CurrentEmail),
          NormalMode,
          testEmail,
          submitAction
        )(request, messages(application)).toString
      }
    }

    "must redirect to ContractorEmailConfirmationNotStored after Final Validation when the email address is absent from the scheme" in {

      val responseWithNoEmail = testResponse.copy(scheme = Some(testScheme.copy(emailAddress = None)))

      val userAnswers = emptyUserAnswers
        .set(NewestVerificationBatchResponsePage, responseWithNoEmail)
        .success
        .value
        .set(
          VerifyFinalValidationContinuationPage,
          VerifyFinalValidationContinuation.ContractorEmailConfirmationStored
        )
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, contractorEmailConfirmationStoredAfterFinalValidationRoute)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.ContractorEmailConfirmationNotStoredController
            .onPageLoadAfterFinalValidation(NormalMode)
            .url
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(userAnswersWithEmail))
        .overrides(
          bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
          bind[SessionRepository].toInstance(mockSessionRepository)
        )
        .build()

      running(application) {
        val request = FakeRequest(POST, contractorEmailConfirmationStoredRoute)
          .withFormUrlEncodedBody(("value", "currentEmail"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must remove ContractorEmailConfirmationNotStoredPage from user answers when submitting" in {

      val ua = userAnswersWithEmail.set(ContractorEmailConfirmationNotStoredPage, true).success.value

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
        val request = FakeRequest(POST, contractorEmailConfirmationStoredRoute)
          .withFormUrlEncodedBody(("value", "currentEmail"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url

        val savedAnswers = captor.getValue
        savedAnswers.get(ContractorEmailConfirmationNotStoredPage) mustEqual None
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application = applicationBuilder(userAnswers = Some(userAnswersWithEmail)).build()

      running(application) {
        val request = FakeRequest(POST, contractorEmailConfirmationStoredRoute)
          .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))
        val view      = application.injector.instanceOf[ContractorEmailConfirmationStoredView]
        val result    = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(boundForm, NormalMode, testEmail, submitAction)(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to Journey Recovery for a POST when no batch response is stored" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(POST, contractorEmailConfirmationStoredRoute)
          .withFormUrlEncodedBody(("value", "currentEmail"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST when the email address is absent from the scheme" in {

      val responseWithNoEmail = testResponse.copy(scheme = Some(testScheme.copy(emailAddress = None)))
      val userAnswers         = emptyUserAnswers.set(NewestVerificationBatchResponsePage, responseWithNoEmail).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(POST, contractorEmailConfirmationStoredRoute)
          .withFormUrlEncodedBody(("value", "currentEmail"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(POST, contractorEmailConfirmationStoredRoute)
          .withFormUrlEncodedBody(("value", "currentEmail"))

        val result = route(application, request).value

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
    userAnswersWithEmail
      .set(VerifyCisIdQuery(id), scopedCisId)
      .success
      .value
      .set(NewestVerificationBatchResponsePage(id), testResponse)
      .success
      .value
      .setOrException(VerifyFinalValidationSourcePage(id), VerifyFinalValidationSource.SelectSubcontractor)

  private def scopedStoredRoute =
    controllers.verify.routes.ContractorEmailConfirmationStoredController.onPageLoadWithId(flowId, NormalMode).url

  private def scopedAfterFinalValidationRoute =
    controllers.verify.routes.ContractorEmailConfirmationStoredController
      .onPageLoadAfterFinalValidationWithId(flowId, NormalMode)
      .url

  private def scopedSubmitAction =
    controllers.verify.routes.ContractorEmailConfirmationStoredController.onSubmitWithId(flowId, NormalMode)

  "ContractorEmailConfirmationStoredController.onPageLoadWithId" - {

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
        val request = FakeRequest(GET, scopedStoredRoute)
        val result  = route(application, request).value
        val view    = application.injector.instanceOf[ContractorEmailConfirmationStoredView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form,
          NormalMode,
          testEmail,
          scopedSubmitAction
        )(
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
        val result = route(application, FakeRequest(GET, scopedStoredRoute)).value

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
          Some(VerifyFinalValidationContinuation.ContractorEmailConfirmationStored)

        savedAnswers.get(VerifyFinalValidationSourcePage(id)) mustEqual
          Some(VerifyFinalValidationSource.SelectSubcontractor)

        savedAnswers.get(VerifyCisIdQuery(id)) mustEqual Some(scopedCisId)
        savedAnswers.get(FinalValidationDraftIdPage) mustEqual Some("legacy-draft-id")
        savedAnswers.get(FinalValidationDraftIdPage(otherId)) mustEqual Some("other-draft-id")
        savedAnswers.get(VerifyFinalValidationContinuationPage) mustEqual None
      }
    }
  }

  "ContractorEmailConfirmationStoredController.onPageLoadAfterFinalValidationWithId" - {

    "must render the scoped email confirmation page without rerunning Final Validation" in {

      val validationService = mock[VerifyFinalValidationService]
      val draftService      = mock[FinalValidationDraftService]
      val sessionRepository = mock[SessionRepository]

      val answers = scopedUserAnswers
        .setOrException(
          ContractorEmailConfirmationStoredPage(id),
          ContractorEmailConfirmationStored.CurrentEmail
        )
        .setOrException(
          VerifyFinalValidationContinuationPage,
          VerifyFinalValidationContinuation.ContractorEmailConfirmationNotStored
        )
        .setOrException(
          VerifyFinalValidationContinuationPage(otherId),
          VerifyFinalValidationContinuation.ContractorEmailConfirmationStored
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
        val view    = application.injector.instanceOf[ContractorEmailConfirmationStoredView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form.fill(ContractorEmailConfirmationStored.CurrentEmail),
          NormalMode,
          testEmail,
          scopedSubmitAction
        )(
          request.addAttr(RequestUserType.CisIdKey, scopedCisId),
          messages(application)
        ).toString

        val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(sessionRepository).set(captor.capture())

        val savedAnswers = captor.getValue

        savedAnswers.get(VerifyFinalValidationContinuationPage(id)) mustEqual None
        savedAnswers.get(VerifyFinalValidationContinuationPage) mustEqual
          Some(VerifyFinalValidationContinuation.ContractorEmailConfirmationNotStored)
        savedAnswers.get(VerifyFinalValidationContinuationPage(otherId)) mustEqual
          Some(VerifyFinalValidationContinuation.ContractorEmailConfirmationStored)

        verifyNoInteractions(validationService, draftService)
      }
    }

    "must redirect to scoped email not stored after Final Validation when the email address is absent" in {

      val validationService = mock[VerifyFinalValidationService]
      val draftService      = mock[FinalValidationDraftService]

      val answers = scopedUserAnswers
        .set(
          NewestVerificationBatchResponsePage(id),
          testResponse.copy(scheme = Some(testScheme.copy(emailAddress = None)))
        )
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(answers))
        .overrides(
          bind[VerifyFinalValidationService].toInstance(validationService),
          bind[FinalValidationDraftService].toInstance(draftService)
        )
        .build()

      running(application) {
        val request = FakeRequest(
          GET,
          controllers.verify.routes.ContractorEmailConfirmationStoredController
            .onPageLoadAfterFinalValidationWithId(flowId, CheckMode)
            .url
        )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.ContractorEmailConfirmationNotStoredController
            .onPageLoadAfterFinalValidationWithId(flowId, CheckMode)
            .url

        verifyNoInteractions(validationService, draftService)
      }
    }

    "must redirect to Journey Recovery when the scoped batch is missing but a legacy batch exists" in {

      val validationService = mock[VerifyFinalValidationService]
      val draftService      = mock[FinalValidationDraftService]

      val answers = scopedUserAnswers.remove(NewestVerificationBatchResponsePage(id)).success.value

      val application = applicationBuilder(userAnswers = Some(answers))
        .overrides(
          bind[VerifyFinalValidationService].toInstance(validationService),
          bind[FinalValidationDraftService].toInstance(draftService)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, scopedAfterFinalValidationRoute)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

        verifyNoInteractions(validationService, draftService)
      }
    }
  }
}
