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

import base.{SpecBase, WithFakeCisTaxpayer}
import controllers.routes
import models.UserAnswers
import models.contractordetails.{ContractorDetailsFinalValidation, ContractorDetailsValidationTarget}
import models.finalvalidation.{FinalValidationContext, VerifyFinalValidationSource}
import models.response.GetCurrentVerificationBatchResponse
import models.*
import models.requests.RequestUserType
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar.mock
import pages.finalvalidation.{FinalValidationContextPage, VerifyFinalValidationSourcePage}
import pages.verify.{CurrentVerificationBatchResponsePage, VerificationBatchReadinessPage}
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import services.{ContractorDetailsFinalValidationService, ReviewInsufficientInfoService, VerificationService}
import uk.gov.hmrc.http.HeaderCarrier
import views.html.verify.ReviewInsufficientInfoSubcontractorsView

import java.util.UUID
import scala.concurrent.Future

class ReviewInsufficientInfoSubcontractorsControllerSpec extends SpecBase with WithFakeCisTaxpayer {

  private lazy val endpointUrl =
    controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onPageLoad().url

  private def mkSub(
    id: Long,
    firstName: Option[String] = None,
    surname: Option[String] = None,
    tradingName: Option[String] = None,
    subcontractorType: Option[String] = None,
    utr: Option[String] = None
  ): SubcontractorCurrentVerification =
    SubcontractorCurrentVerification(
      subcontractorId = id,
      subbieResourceRef = Some(1L),
      firstName = firstName,
      secondName = None,
      surname = surname,
      tradingName = tradingName,
      utr = utr,
      nino = None,
      crn = None,
      partnerUtr = None,
      partnershipTradingName = None,
      subcontractorType = subcontractorType,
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

  private def mkVerification(subcontractorId: Long): VerificationCurrentVerification =
    VerificationCurrentVerification(
      verificationId = subcontractorId,
      verificationBatchId = None,
      subcontractorId = Some(subcontractorId),
      verificationResourceRef = None,
      subcontractorName = None,
      verificationNumber = None,
      taxTreatment = None,
      actionIndicator = None,
      proceed = None,
      matched = None
    )

  private def batchOf(subs: SubcontractorCurrentVerification*): GetCurrentVerificationBatchResponse =
    GetCurrentVerificationBatchResponse(
      subcontractors = subs,
      verificationBatch = None,
      verifications = subs.map(sub => mkVerification(sub.subcontractorId))
    )

  private val missingSub =
    mkSub(
      id = 1L,
      surname = Some("Brody"),
      firstName = Some("Martin"),
      subcontractorType = Some("soletrader"),
      utr = None
    )

  private val readySub =
    mkSub(id = 2L, tradingName = Some("Acme Ltd"), subcontractorType = Some("company"), utr = Some("1234567890"))

  /** The page re-fetches the current batch from the backend; by default the backend matches the session. */
  private def verificationServiceReturning(
    refreshed: Option[UserAnswers] => UserAnswers => UserAnswers = _ => identity
  )(answers: Option[UserAnswers]): VerificationService = {
    val mockVerificationService = mock[VerificationService]
    when(mockVerificationService.getCurrentVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
      .thenAnswer(inv => Future.successful(refreshed(answers)(inv.getArgument[UserAnswers](0))))
    when(mockVerificationService.getCurrentVerificationBatch(any[UserAnswers], any[Option[String]])(any[HeaderCarrier]))
      .thenAnswer(inv => Future.successful(refreshed(answers)(inv.getArgument[UserAnswers](0))))
    mockVerificationService
  }

  private def applicationWithFinalValidation(
    userAnswers: Option[UserAnswers],
    validation: ContractorDetailsFinalValidation = ContractorDetailsFinalValidation(true, true, true)
  ) = {
    val mockFinalValidationService =
      mock[ContractorDetailsFinalValidationService]

    userAnswers.foreach { answers =>
      when(
        mockFinalValidationService.refreshAndValidate(
          any[UserAnswers],
          any[ContractorDetailsValidationTarget]
        )(any[HeaderCarrier])
      ).thenReturn(
        Future.successful((answers, validation))
      )
    }

    applicationBuilder(userAnswers = userAnswers)
      .overrides(bind[ContractorDetailsFinalValidationService].toInstance(mockFinalValidationService))
      .overrides(bind[VerificationService].toInstance(verificationServiceReturning()(userAnswers)))
  }

  // ---- scoped (flowId) helpers -------------------------------------------------------------

  private val flowId   = UUID.fromString("11111111-1111-1111-1111-111111111111")
  private val scopedId = flowId.toString
  private val cisId    = "AB12"

  private lazy val scopedPageUrl =
    controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onPageLoadWithId(flowId).url

  private lazy val scopedSubmitUrl =
    controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onSubmitWithId(flowId).url

  private def answersWithVerifyCisId: UserAnswers =
    emptyUserAnswers.set(VerifyCisIdQuery(scopedId), cisId).success.value

  private def scopedAnswers(batch: GetCurrentVerificationBatchResponse): UserAnswers =
    answersWithVerifyCisId.set(CurrentVerificationBatchResponsePage(scopedId), batch).success.value

  private def applicationWithScopedFinalValidation(
    userAnswers: Option[UserAnswers],
    validation: ContractorDetailsFinalValidation = ContractorDetailsFinalValidation(true, true, true),
    mockFinalValidationService: ContractorDetailsFinalValidationService = mock[ContractorDetailsFinalValidationService],
    backendAnswers: Option[UserAnswers] => UserAnswers => UserAnswers = _ => identity
  ) = {
    userAnswers.foreach { answers =>
      when(
        mockFinalValidationService.refreshAndValidate(
          any[UserAnswers],
          any[ContractorDetailsValidationTarget],
          any[Option[String]]
        )(any[HeaderCarrier])
      ).thenReturn(
        Future.successful((answers, validation))
      )
    }

    applicationBuilder(userAnswers = userAnswers)
      .overrides(bind[ContractorDetailsFinalValidationService].toInstance(mockFinalValidationService))
      .overrides(bind[VerificationService].toInstance(verificationServiceReturning(backendAnswers)(userAnswers)))
  }

  "ReviewInsufficientInfoSubcontractorsController" - {

    "must return OK and the correct view for a GET" in {

      val userAnswers =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage, batchOf(missingSub, readySub))
          .success
          .value

      val application = applicationWithFinalValidation(Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, endpointUrl)

        val result = route(application, request).value

        val service   = application.injector.instanceOf[ReviewInsufficientInfoService]
        val view      = application.injector.instanceOf[ReviewInsufficientInfoSubcontractorsView]
        val viewModel = service.buildViewModel(batchOf(missingSub, readySub))(messages(application)).get

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(viewModel)(request, messages(application)).toString
      }
    }

    "must return OK and the correct view for a GET when batch is ready for verification" in {

      val userAnswers =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage, batchOf(readySub))
          .success
          .value

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val application = applicationWithFinalValidation(Some(userAnswers))
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val request = FakeRequest(GET, endpointUrl)

        val result = route(application, request).value

        val service   = application.injector.instanceOf[ReviewInsufficientInfoService]
        val view      = application.injector.instanceOf[ReviewInsufficientInfoSubcontractorsView]
        val viewModel = service.buildViewModel(batchOf(readySub))(messages(application)).get

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(viewModel)(request, messages(application)).toString
      }
    }

    "must show the missing subcontractor, the ready subcontractor and 'None provided'" in {

      val userAnswers =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage, batchOf(missingSub, readySub))
          .success
          .value

      val application = applicationWithFinalValidation(Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, endpointUrl)
        val result  = route(application, request).value

        status(result) mustEqual OK

        val body = contentAsString(result)
        body must include("Brody, Martin")
        body must include("Acme Ltd")
        body must include("1234567890")
        body must include(messages(application)("verify.reviewInsufficientInfo.noneProvided"))
      }
    }

    "must redirect to Journey Recovery when CurrentVerificationBatchResponsePage is missing" in {

      val application = applicationWithFinalValidation(Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, endpointUrl)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery when the batch has no missing or ready subcontractors" in {

      val userAnswers =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage, batchOf())
          .success
          .value

      val application = applicationWithFinalValidation(Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, endpointUrl)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery when no user answers are found" in {

      val application = applicationWithFinalValidation(None).build()

      running(application) {
        val request = FakeRequest(GET, endpointUrl)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to review contractor details when final contractor validations fail" in {

      val userAnswers =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage, batchOf(missingSub, readySub))
          .success
          .value

      val application = applicationWithFinalValidation(
        Some(userAnswers),
        ContractorDetailsFinalValidation(utrComplete = false, schemeNameComplete = true, emailComplete = true)
      ).build()

      running(application) {
        val request = FakeRequest(GET, endpointUrl)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.finalvalidations.routes.ContractorDetailsFinalValidationController.onPageLoad().url
      }
    }

    "must set the final validation source and context in session and redirect to ContinueVerificationSubmissionController when the user continues" in {

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor    = ArgumentCaptor.forClass(classOf[UserAnswers])
      when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {

        val request =
          FakeRequest(
            POST,
            controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
              .onSubmit()
              .url
          )

        val result =
          route(application, request).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.verify.routes.ContinueVerificationSubmissionController
            .onSubmit()
            .url

        val savedAnswers = savedAnswersCaptor.getValue
        savedAnswers
          .get(VerifyFinalValidationSourcePage)
          .value mustEqual VerifyFinalValidationSource.ReviewInsufficientInfoSubcontractors
        savedAnswers.get(FinalValidationContextPage).value mustEqual FinalValidationContext.VerifySubcontractor
      }
    }
  }

  "ReviewInsufficientInfoSubcontractorsController.onPageLoadWithId" - {

    "must return OK and the correct view for a GET" in {

      val application =
        applicationWithScopedFinalValidation(Some(scopedAnswers(batchOf(missingSub, readySub)))).build()

      running(application) {
        val request = FakeRequest(GET, scopedPageUrl)

        val result = route(application, request).value

        val service   = application.injector.instanceOf[ReviewInsufficientInfoService]
        val view      = application.injector.instanceOf[ReviewInsufficientInfoSubcontractorsView]
        val viewModel = service.buildViewModel(batchOf(missingSub, readySub), Some(scopedId))(messages(application)).get

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(viewModel)(
            request.addAttr(RequestUserType.CisIdKey, cisId),
            messages(application)
          ).toString
      }
    }

    "must show the missing subcontractor, the ready subcontractor and 'None provided'" in {

      val application =
        applicationWithScopedFinalValidation(Some(scopedAnswers(batchOf(missingSub, readySub)))).build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedPageUrl)).value

        status(result) mustEqual OK

        val body = contentAsString(result)
        body must include("Brody, Martin")
        body must include("Acme Ltd")
        body must include("1234567890")
        body must include(messages(application)("verify.reviewInsufficientInfo.noneProvided"))
      }
    }

    "must pass the flow id to refreshAndValidate" in {

      val mockFinalValidationService = mock[ContractorDetailsFinalValidationService]

      val application =
        applicationWithScopedFinalValidation(
          Some(scopedAnswers(batchOf(missingSub, readySub))),
          mockFinalValidationService = mockFinalValidationService
        ).build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedPageUrl)).value

        status(result) mustEqual OK

        verify(mockFinalValidationService).refreshAndValidate(
          any[UserAnswers],
          eqTo(ContractorDetailsValidationTarget.VerifySubcontractors),
          eqTo(Some(scopedId))
        )(any[HeaderCarrier])
      }
    }

    "must show the batch currently held by the backend, not a stale copy from this tab" in {

      val stale   = scopedAnswers(batchOf(missingSub))
      val current = scopedAnswers(batchOf(readySub, missingSub.copy(subcontractorId = 3L)))

      val application =
        applicationWithScopedFinalValidation(Some(stale), backendAnswers = _ => _ => current).build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedPageUrl)).value

        status(result) mustEqual OK
        val viewModel =
          application.injector
            .instanceOf[ReviewInsufficientInfoService]
            .buildViewModel(batchOf(readySub, missingSub.copy(subcontractorId = 3L)), Some(scopedId))(
              messages(application)
            )
            .get
        contentAsString(result) mustEqual
          application.injector
            .instanceOf[views.html.verify.ReviewInsufficientInfoSubcontractorsView]
            .apply(
              viewModel,
              Some(controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onSubmitWithId(flowId))
            )(FakeRequest(GET, scopedPageUrl).addAttr(RequestUserType.CisIdKey, cisId), messages(application))
            .toString
      }
    }

    "must save batch readiness against the scoped page only" in {

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor    = ArgumentCaptor.forClass(classOf[UserAnswers])
      when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))

      val application =
        applicationWithScopedFinalValidation(Some(scopedAnswers(batchOf(readySub))))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedPageUrl)).value

        status(result) mustEqual OK

        val service   = application.injector.instanceOf[ReviewInsufficientInfoService]
        val viewModel = service.buildViewModel(batchOf(readySub))(messages(application)).get

        val savedAnswers = savedAnswersCaptor.getValue
        savedAnswers.get(VerificationBatchReadinessPage(scopedId)).value mustEqual viewModel.allReady
        savedAnswers.get(VerificationBatchReadinessPage) mustBe None
      }
    }

    "must redirect to Journey Recovery when only the legacy CurrentVerificationBatchResponsePage is present" in {

      val userAnswers =
        answersWithVerifyCisId
          .set(CurrentVerificationBatchResponsePage, batchOf(missingSub, readySub))
          .success
          .value

      val application = applicationWithScopedFinalValidation(Some(userAnswers)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedPageUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery when the scoped batch has no missing or ready subcontractors" in {

      val application = applicationWithScopedFinalValidation(Some(scopedAnswers(batchOf()))).build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedPageUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery when no user answers are found" in {

      val application = applicationWithScopedFinalValidation(None).build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedPageUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to scoped ContractorDetailsFinalValidations when final contractor validations fail" in {

      val application = applicationWithScopedFinalValidation(
        Some(scopedAnswers(batchOf(missingSub, readySub))),
        ContractorDetailsFinalValidation(utrComplete = false, schemeNameComplete = true, emailComplete = true)
      ).build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedPageUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.finalvalidations.routes.ContractorDetailsFinalValidationController.onPageLoadWithId(flowId).url
      }
    }

    "must redirect to Journey Recovery and not call refreshAndValidate when the verify cisId is missing for the flow id" in {

      val mockFinalValidationService = mock[ContractorDetailsFinalValidationService]

      val userAnswers =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage(scopedId), batchOf(missingSub, readySub))
          .success
          .value

      val application =
        applicationWithScopedFinalValidation(
          Some(userAnswers),
          mockFinalValidationService = mockFinalValidationService
        ).build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedPageUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

        verify(mockFinalValidationService, never()).refreshAndValidate(
          any[UserAnswers],
          any[ContractorDetailsValidationTarget],
          any[Option[String]]
        )(any[HeaderCarrier])
      }
    }

    "must redirect to Journey Recovery and not call refreshAndValidate when only the add journey cisId is present for the flow id" in {

      val mockFinalValidationService = mock[ContractorDetailsFinalValidationService]

      val userAnswers =
        emptyUserAnswers
          .set(CisIdQuery(scopedId, JourneyNamespace.AddSubcontractor), cisId)
          .success
          .value
          .set(CurrentVerificationBatchResponsePage(scopedId), batchOf(missingSub, readySub))
          .success
          .value

      val application =
        applicationWithScopedFinalValidation(
          Some(userAnswers),
          mockFinalValidationService = mockFinalValidationService
        ).build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedPageUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

        verify(mockFinalValidationService, never()).refreshAndValidate(
          any[UserAnswers],
          any[ContractorDetailsValidationTarget],
          any[Option[String]]
        )(any[HeaderCarrier])
      }
    }
  }

  "ReviewInsufficientInfoSubcontractorsController.onSubmitWithId" - {

    "must set the scoped final validation source and context in session and redirect" in {

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor    = ArgumentCaptor.forClass(classOf[UserAnswers])
      when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(answersWithVerifyCisId))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val result = route(application, FakeRequest(POST, scopedSubmitUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.ContinueVerificationSubmissionController.onSubmitWithId(flowId).url

        val savedAnswers = savedAnswersCaptor.getValue

        savedAnswers
          .get(VerifyFinalValidationSourcePage(scopedId))
          .value mustEqual VerifyFinalValidationSource.ReviewInsufficientInfoSubcontractors
        savedAnswers
          .get(FinalValidationContextPage(scopedId))
          .value mustEqual FinalValidationContext.VerifySubcontractor

        savedAnswers.get(VerifyFinalValidationSourcePage) mustBe None
        savedAnswers.get(FinalValidationContextPage) mustBe None
      }
    }

    "must redirect to Journey Recovery and not save when the verify cisId is missing for the flow id" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any[UserAnswers])).thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val result = route(application, FakeRequest(POST, scopedSubmitUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.JourneyRecoveryController.onPageLoad().url

        verify(mockSessionRepository, never()).set(any[UserAnswers])
      }
    }

    "must redirect to Journey Recovery and not save when only the add journey cisId is present for the flow id" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any[UserAnswers])).thenReturn(Future.successful(true))

      val userAnswers =
        emptyUserAnswers.set(CisIdQuery(scopedId, JourneyNamespace.AddSubcontractor), cisId).success.value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val result = route(application, FakeRequest(POST, scopedSubmitUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.JourneyRecoveryController.onPageLoad().url

        verify(mockSessionRepository, never()).set(any[UserAnswers])
      }
    }
  }
}
