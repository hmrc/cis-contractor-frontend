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
import models.UserAnswers
import models.contractordetails.{ContractorDetailsFinalValidation, ContractorDetailsValidationTarget}
import models.finalvalidation.{FinalValidationContext, VerifyFinalValidationSource}
import models.response.GetCurrentVerificationBatchResponse
import models.*
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify as mockVerify, when}
import org.scalatestplus.mockito.MockitoSugar.mock
import org.jsoup.Jsoup
import pages.finalvalidation.{FinalValidationContextPage, VerifyFinalValidationSourcePage}
import pages.verify.*
import queries.VerifyCisIdQuery
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.{ContractorDetailsFinalValidationService, ReviewInsufficientInfoService}
import uk.gov.hmrc.http.HeaderCarrier
import views.html.verify.ReviewInsufficientInfoSubcontractorsView

import scala.concurrent.Future
import java.util.UUID

class ReviewInsufficientInfoSubcontractorsControllerSpec extends WithFakeCisTaxpayer {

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
  }

  // Multi-tab
  private val flowId  = UUID.fromString("11111111-1111-1111-1111-111111111111")
  private val id      = flowId.toString
  private val otherId = "22222222-2222-2222-2222-222222222222"

  // TODO DTR-9569: Restore when the scoped GET tests are enabled.
  // private lazy val scopedEndpointUrl =
  //   controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onPageLoadWithId(flowId).url

  private lazy val scopedSubmitAction =
    controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onSubmitWithId(flowId)

  private def scopedUserAnswers: UserAnswers =
    emptyUserAnswers
      .set(VerifyCisIdQuery(id), "AB12")
      .success
      .value

  // TODO DTR-9569: Restore when the scoped contractor final validation service is available.
  /*
  private def applicationWithScopedFinalValidation(
    userAnswers: UserAnswers,
    validation: ContractorDetailsFinalValidation = ContractorDetailsFinalValidation(true, true, true)
  ) = {
    val mockFinalValidationService = mock[ContractorDetailsFinalValidationService]

    when(
      mockFinalValidationService.refreshAndValidate(
        any[UserAnswers],
        any[ContractorDetailsValidationTarget],
        any[Option[String]]
      )(any[HeaderCarrier])
    ).thenReturn(
      Future.successful((userAnswers, validation))
    )

    applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(bind[ContractorDetailsFinalValidationService].toInstance(mockFinalValidationService))
  }
   */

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

    // Multi-tab

    "must render the scoped ready batch and save readiness without modifying other journeys" in {
      // TODO DTR-9569: Restore scoped GET and readiness isolation tests.
      pending

      /*
      val userAnswers = scopedUserAnswers
        .setOrException(CurrentVerificationBatchResponsePage(id), batchOf(readySub))
        .setOrException(CurrentVerificationBatchResponsePage, batchOf(missingSub))
        .setOrException(CurrentVerificationBatchResponsePage(otherId), batchOf(missingSub))
        .setOrException(VerificationBatchReadinessPage, false)
        .setOrException(VerificationBatchReadinessPage(otherId), false)

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))

      val application = applicationWithScopedFinalValidation(userAnswers)
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedEndpointUrl)).value

        status(result) mustEqual OK

        val document = Jsoup.parse(contentAsString(result))

        document.getElementById("ready-table").text() must include("Acme Ltd")
        document.getElementById("missing-information-table") mustBe null

        document.select("form[method=POST]").attr("action") mustBe scopedSubmitAction.url

        val savedAnswers = savedAnswersCaptor.getValue

        savedAnswers.get(VerificationBatchReadinessPage(id)) mustBe Some(true)
        savedAnswers.get(VerificationBatchReadinessPage) mustBe Some(false)
        savedAnswers.get(VerificationBatchReadinessPage(otherId)) mustBe Some(false)
      }
       */
    }

    "must save scoped readiness as false when the scoped batch contains missing information" in {
      // TODO DTR-9569: Restore scoped GET and missing-information readiness tests.
      pending

      /*
      val userAnswers = scopedUserAnswers
        .setOrException(CurrentVerificationBatchResponsePage(id), batchOf(missingSub, readySub))
        .setOrException(CurrentVerificationBatchResponsePage, batchOf(readySub))
        .setOrException(VerificationBatchReadinessPage, true)
        .setOrException(VerificationBatchReadinessPage(otherId), true)

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))

      val application = applicationWithScopedFinalValidation(userAnswers)
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedEndpointUrl)).value

        status(result) mustEqual OK

        val document = Jsoup.parse(contentAsString(result))

        document.getElementById("missing-information-table").text() must include("Brody, Martin")
        document.getElementById("ready-table").text() must include("Acme Ltd")

        document.select(s"form[action='${scopedSubmitAction.url}']").size() mustBe 0

        val savedAnswers = savedAnswersCaptor.getValue

        savedAnswers.get(VerificationBatchReadinessPage(id)) mustBe Some(false)
        savedAnswers.get(VerificationBatchReadinessPage) mustBe Some(true)
        savedAnswers.get(VerificationBatchReadinessPage(otherId)) mustBe Some(true)
      }
       */
    }

    "must redirect to scoped review contractor details when final contractor validations fail" in {
      // TODO DTR-9569: Restore scoped Contractor Final Validation navigation and service integration.
      pending

      /*
      val userAnswers = scopedUserAnswers
        .setOrException(CurrentVerificationBatchResponsePage(id), batchOf(readySub))

      val application = applicationWithScopedFinalValidation(
        userAnswers,
        ContractorDetailsFinalValidation(
          utrComplete = false,
          schemeNameComplete = true,
          emailComplete = true
        )
      ).build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedEndpointUrl)).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          controllers.finalvalidations.routes.ContractorDetailsFinalValidationController
            .onPageLoadWithId(flowId).url
      }
       */
    }

    "must redirect to Journey Recovery when the scoped current batch is missing but a legacy batch exists" in {
      // TODO DTR-9569: Restore the scoped missing-batch test when the real scoped GET is available.
      pending

      /*
      val userAnswers = scopedUserAnswers
        .setOrException(CurrentVerificationBatchResponsePage, batchOf(readySub))
        .setOrException(CurrentVerificationBatchResponsePage(otherId), batchOf(readySub))

      val mockSessionRepository = mock[SessionRepository]

      val application = applicationWithScopedFinalValidation(userAnswers)
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val result = route(application, FakeRequest(GET, scopedEndpointUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

        mockVerify(mockSessionRepository, never()).set(any[UserAnswers])
      }
       */
    }

    "must save scoped final validation metadata and continue without modifying other journeys" in {
      val userAnswers = scopedUserAnswers
        .setOrException(CurrentVerificationBatchResponsePage(id), batchOf(readySub))
        .setOrException(FinalValidationContextPage, FinalValidationContext.MonthlyReturn)
        .setOrException(
          VerifyFinalValidationSourcePage,
          VerifyFinalValidationSource.SelectSubcontractor
        )
        .setOrException(FinalValidationContextPage(otherId), FinalValidationContext.VerifySubcontractor)
        .setOrException(
          VerifyFinalValidationSourcePage(otherId),
          VerifyFinalValidationSource.ReviewUnmatchedSubcontractors
        )

      val mockSessionRepository = mock[SessionRepository]
      val savedAnswersCaptor    = ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val result = route(application, FakeRequest(POST, scopedSubmitAction.url)).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          controllers.verify.routes.ContinueVerificationSubmissionController
            .onSubmitWithId(flowId)
            .url

        val savedAnswers = savedAnswersCaptor.getValue

        savedAnswers.get(FinalValidationContextPage(id)) mustBe
          Some(FinalValidationContext.VerifySubcontractor)

        savedAnswers.get(VerifyFinalValidationSourcePage(id)) mustBe
          Some(VerifyFinalValidationSource.ReviewInsufficientInfoSubcontractors)

        savedAnswers.get(FinalValidationContextPage) mustBe
          Some(FinalValidationContext.MonthlyReturn)

        savedAnswers.get(VerifyFinalValidationSourcePage) mustBe
          Some(VerifyFinalValidationSource.SelectSubcontractor)

        savedAnswers.get(FinalValidationContextPage(otherId)) mustBe
          Some(FinalValidationContext.VerifySubcontractor)

        savedAnswers.get(VerifyFinalValidationSourcePage(otherId)) mustBe
          Some(VerifyFinalValidationSource.ReviewUnmatchedSubcontractors)
      }
    }

    "must redirect to Journey Recovery without saving final validation metadata when the scoped CIS ID is missing" in {
      val userAnswers = emptyUserAnswers
        .setOrException(CurrentVerificationBatchResponsePage(id), batchOf(readySub))

      val mockSessionRepository = mock[SessionRepository]

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val result = route(application, FakeRequest(POST, scopedSubmitAction.url)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

        mockVerify(mockSessionRepository, never()).set(any[UserAnswers])
      }
    }
  }
}
