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
import models.response.GetNewestVerificationBatchResponse
import models.{EmployerReference, MonthlyReturn, MonthlyReturnSubmission, NormalMode, Subcontractor, Submission, UserAnswers, Verification}
import models.verify.ReverificationDecision
import generators.ModelGenerators
import models.agent.AgentClientData
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, verify, verifyNoMoreInteractions, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.verify.{NewestVerificationBatchResponsePage, ReverificationDecisionsPage, UnverifiedSubcontractorsPage}
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.{VerifyCisIdQuery, VerifyEmployerReferenceQuery}
import repositories.SessionRepository
import services.CisManageService
import services.VerificationService
import uk.gov.hmrc.http.HeaderCarrier

import java.time.{Clock, LocalDateTime, ZoneOffset}
import scala.concurrent.Future

class NewestVerificationBatchControllerSpec
    extends SpecBase
    with MockitoSugar
    with ModelGenerators
    with WithFakeCisTaxpayer {

  private val endpointUrl = "/subcontractor/verify/newest"

  private val verifiedSubcontractor: Subcontractor =
    arbitrarySubcontractor.arbitrary.sample.value.copy(
      subcontractorId = 1L,
      verified = Some("Y")
    )

  private val unverifiedSubcontractor: Subcontractor =
    arbitrarySubcontractor.arbitrary.sample.value.copy(
      subcontractorId = 2L,
      verified = Some("N")
    )

  private val verificationResourceRef = 1001L

  private val associatedUnverifiedSubcontractor =
    unverifiedSubcontractor.copy(
      subbieResourceRef = Some(verificationResourceRef)
    )

  private def unmatchedVerification(
    resourceRef: Long
  ): Verification =
    Verification(
      verificationId = 1L,
      matched = Some("N"),
      verificationNumber = Some("V0000000001"),
      taxTreatment = None,
      verificationBatchId = Some(1L),
      subcontractorId = Some(associatedUnverifiedSubcontractor.subcontractorId),
      actionIndicator = Some("VERIFY"),
      verificationResourceRef = Some(resourceRef)
    )

  private def newestBatchResponse(
    subcontractors: Seq[Subcontractor],
    verifications: Seq[Verification] = Seq.empty,
    submission: Option[Submission] = None,
    monthlyReturn: Option[MonthlyReturn] = None,
    monthlyReturnSubmission: Option[MonthlyReturnSubmission] = None,
    status: Option[String] = None
  ) =
    GetNewestVerificationBatchResponse(
      scheme = None,
      subcontractors = subcontractors,
      verificationBatch = Some(
        models.VerificationBatch(
          verificationBatchId = 1L,
          status = status,
          verificationNumber = Some("VB123")
        )
      ),
      verifications = verifications,
      submission = submission,
      monthlyReturn = monthlyReturn,
      monthlyReturnSubmission = monthlyReturnSubmission
    )

  private val activeMonthlyReturn   = MonthlyReturn(monthlyReturnId = 1L, decNoMoreSubPayments = Some("N"))
  private val inactiveMonthlyReturn = MonthlyReturn(monthlyReturnId = 1L, decNoMoreSubPayments = Some("Y"))

  private val fixedNow = LocalDateTime.of(2026, 6, 30, 12, 0)

  private val fixedClock: Clock = Clock.fixed(fixedNow.toInstant(ZoneOffset.UTC), ZoneOffset.UTC)

  private val withinSixMonthsDateTime  = fixedNow.minusMonths(6).plusDays(1)
  private val outsideSixMonthsDateTime = fixedNow.minusMonths(6).minusDays(1)

  // Builds the test application with the shared agent/client checks stubbed for the (default)
  // non-agent path, so the request proceeds through to refreshNewestVerificationBatch.
  private def appBuilder(
    mockService: VerificationService,
    mockSessionRepository: SessionRepository = mock[SessionRepository]
  ): GuiceApplicationBuilder = {
    val mockCisManagerService = mock[CisManageService]

    when(mockCisManagerService.ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier]))
      .thenReturn(Future.successful(emptyUserAnswers))
    when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

    applicationBuilder(userAnswers = Some(emptyUserAnswers))
      .overrides(
        bind[VerificationService].toInstance(mockService),
        bind[CisManageService].toInstance(mockCisManagerService),
        bind[SessionRepository].toInstance(mockSessionRepository),
        bind[Clock].toInstance(fixedClock)
      )
  }

  private def submittedUserAnswers(
    batchStatus: String,
    verificationRef: Long
  ): UserAnswers =
    emptyUserAnswers
      .set(
        NewestVerificationBatchResponsePage,
        newestBatchResponse(
          subcontractors = Seq(associatedUnverifiedSubcontractor),
          verifications = Seq(unmatchedVerification(verificationRef)),
          monthlyReturn = Some(activeMonthlyReturn),
          status = Some(batchStatus)
        )
      )
      .flatMap(
        _.set(
          UnverifiedSubcontractorsPage,
          Seq(associatedUnverifiedSubcontractor)
        )
      )
      .success
      .value

  private def userAnswersForStatus(batchStatus: String): UserAnswers =
    emptyUserAnswers
      .set(
        NewestVerificationBatchResponsePage,
        newestBatchResponse(
          subcontractors = Seq(unverifiedSubcontractor),
          monthlyReturn = Some(activeMonthlyReturn),
          status = Some(batchStatus)
        )
      )
      .flatMap(
        _.set(
          UnverifiedSubcontractorsPage,
          Seq(unverifiedSubcontractor)
        )
      )
      .success
      .value

  "NewestVerificationBatchController" - {

    "must redirect to NoSubcontractorsAdded when no subcontractors exist" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(subcontractors = Seq.empty, monthlyReturn = Some(activeMonthlyReturn))
          )
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.NoSubcontractorsAddedController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to VerifyYourSubcontractorsYesNo when all subcontractors are verified" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(subcontractors = Seq(verifiedSubcontractor), monthlyReturn = Some(activeMonthlyReturn))
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq.empty))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.VerifyYourSubcontractorsYesNoController.onPageLoad.url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to SelectSubcontractor when unverified subcontractors exist" in {
      val mockService = mock[VerificationService]

      val unverified = unverifiedSubcontractor

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(subcontractors = Seq(unverified), monthlyReturn = Some(activeMonthlyReturn))
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq(unverified)))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.verify.routes.SelectSubcontractorController
            .onPageLoad(NormalMode)
            .url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to InactiveSchemeWarning when inactivity declared within 6 months and no subcontractors exist" in {
      val mockService = mock[VerificationService]

      val monthlyReturnSubmission = MonthlyReturnSubmission(
        submissionId = 1L,
        submissionRequestDate = Some(withinSixMonthsDateTime)
      )

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq.empty,
              monthlyReturn = Some(inactiveMonthlyReturn),
              monthlyReturnSubmission = Some(monthlyReturnSubmission)
            )
          )
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.InactiveSchemeWarningController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to InactiveSchemeWarning when inactivity declared and within 6 months, even when all subcontractors are verified" in {
      val mockService = mock[VerificationService]

      val monthlyReturnSubmission = MonthlyReturnSubmission(
        submissionId = 1L,
        submissionRequestDate = Some(withinSixMonthsDateTime)
      )

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq(verifiedSubcontractor),
              monthlyReturn = Some(inactiveMonthlyReturn),
              monthlyReturnSubmission = Some(monthlyReturnSubmission)
            )
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq.empty))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.InactiveSchemeWarningController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to InactiveSchemeWarning when inactivity declared and within 6 months" in {
      val mockService = mock[VerificationService]

      val monthlyReturnSubmission = MonthlyReturnSubmission(
        submissionId = 1L,
        submissionRequestDate = Some(withinSixMonthsDateTime)
      )

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq(unverifiedSubcontractor),
              monthlyReturn = Some(inactiveMonthlyReturn),
              monthlyReturnSubmission = Some(monthlyReturnSubmission)
            )
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq(unverifiedSubcontractor)))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.InactiveSchemeWarningController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to SelectSubcontractor when inactivity declared but more than 6 months ago" in {
      val mockService = mock[VerificationService]

      val monthlyReturnSubmission = MonthlyReturnSubmission(
        submissionId = 1L,
        submissionRequestDate = Some(outsideSixMonthsDateTime)
      )

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq(unverifiedSubcontractor),
              monthlyReturn = Some(inactiveMonthlyReturn),
              monthlyReturnSubmission = Some(monthlyReturnSubmission)
            )
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq(unverifiedSubcontractor)))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.SelectSubcontractorController.onPageLoad(NormalMode).url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to JourneyRecovery when inactivity declared but submissionRequestDate is missing" in {
      val mockService = mock[VerificationService]

      val monthlyReturnSubmission = MonthlyReturnSubmission(
        submissionId = 1L,
        submissionRequestDate = None
      )

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq(unverifiedSubcontractor),
              monthlyReturn = Some(inactiveMonthlyReturn),
              monthlyReturnSubmission = Some(monthlyReturnSubmission)
            )
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq(unverifiedSubcontractor)))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.routes.JourneyRecoveryController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must treat scheme as active and redirect to SelectSubcontractor when no monthly return has been submitted" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(Seq(unverifiedSubcontractor), monthlyReturn = None)
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq(unverifiedSubcontractor)))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.SelectSubcontractorController.onPageLoad(NormalMode).url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to JourneyRecovery when inactivity declared but monthlyReturnSubmission is missing" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              Seq(unverifiedSubcontractor),
              monthlyReturn = Some(inactiveMonthlyReturn),
              monthlyReturnSubmission = None
            )
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq(unverifiedSubcontractor)))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.routes.JourneyRecoveryController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to VerificationRequestInProgress when status is PENDING" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq(unverifiedSubcontractor),
              monthlyReturn = Some(activeMonthlyReturn),
              status = Some("PENDING")
            )
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq(unverifiedSubcontractor)))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.verify.routes.VerificationRequestInProgressController
            .onPageLoad()
            .url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    Seq("STARTED", "VALIDATED").foreach { batchStatus =>
      s"must continue to F4 when status is $batchStatus" in {
        val mockService = mock[VerificationService]

        when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
          .thenReturn(Future.successful(userAnswersForStatus(batchStatus)))

        val application = appBuilder(mockService).build()

        running(application) {
          val result = route(application, FakeRequest(GET, endpointUrl)).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe
            controllers.verify.routes.SelectSubcontractorController
              .onPageLoad(NormalMode)
              .url

          verify(mockService)
            .refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
          verifyNoMoreInteractions(mockService)
        }
      }
    }

    "must treat an unrecognised status as Continue (redirects based on subcontractors)" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              Seq.empty,
              monthlyReturn = Some(activeMonthlyReturn),
              status = Some("WAT")
            )
          )
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.NoSubcontractorsAddedController.onPageLoad().url
      }
    }

    "must redirect to JourneyRecovery when NewestVerificationBatchResponsePage is missing" in {
      val mockService = mock[VerificationService]

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(emptyUserAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          routes.JourneyRecoveryController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to JourneyRecovery when refreshNewestVerificationBatch fails" in {
      val mockService = mock[VerificationService]

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("boom")))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val request = FakeRequest(GET, endpointUrl)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must bootstrap user answers via the checks and proceed to refresh when no existing session data exists" in {
      val mockService           = mock[VerificationService]
      val mockCisManagerService = mock[CisManageService]
      val mockSessionRepository = mock[SessionRepository]

      when(mockCisManagerService.ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(emptyUserAnswers))
      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(subcontractors = Seq.empty, monthlyReturn = Some(activeMonthlyReturn))
          )
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        applicationBuilder(userAnswers = None)
          .overrides(
            bind[VerificationService].toInstance(mockService),
            bind[CisManageService].toInstance(mockCisManagerService),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.NoSubcontractorsAddedController.onPageLoad().url

        verify(mockCisManagerService).ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier])
        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to JourneyRecovery when the user is an agent with missing agent client data" in {
      val mockService           = mock[VerificationService]
      val mockCisManagerService = mock[CisManageService]

      when(mockCisManagerService.getAgentClient(any[String])(any[HeaderCarrier]))
        .thenReturn(Future.successful(None))

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers), isAgent = true)
          .overrides(
            bind[VerificationService].toInstance(mockService),
            bind[CisManageService].toInstance(mockCisManagerService)
          )
          .build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.JourneyRecoveryController.onPageLoad().url

        verify(mockService, never()).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to JourneyRecovery when the user is an agent that is not authorised for the client" in {
      val mockService           = mock[VerificationService]
      val mockCisManagerService = mock[CisManageService]

      val ton = "taxOfficeNumber"
      val tor = "taxOfficeReference"

      when(mockCisManagerService.getAgentClient(any[String])(any[HeaderCarrier]))
        .thenReturn(
          Future.successful(
            Some(
              AgentClientData(
                uniqueId = "unique-id",
                taxOfficeNumber = ton,
                taxOfficeReference = tor,
                schemeName = None
              )
            )
          )
        )
      when(mockCisManagerService.hasClient(eqTo(ton.trim), eqTo(tor.trim))(any[HeaderCarrier]))
        .thenReturn(Future.successful(false))

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers), isAgent = true)
          .overrides(
            bind[VerificationService].toInstance(mockService),
            bind[CisManageService].toInstance(mockCisManagerService)
          )
          .build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.JourneyRecoveryController.onPageLoad().url

        verify(mockService, never()).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must proceed to refresh the newest verification batch when the user is an agent authorised for the client" in {
      val mockService           = mock[VerificationService]
      val mockCisManagerService = mock[CisManageService]
      val mockSessionRepository = mock[SessionRepository]

      val ton = "taxOfficeNumber"
      val tor = "taxOfficeReference"

      when(mockCisManagerService.getAgentClient(any[String])(any[HeaderCarrier]))
        .thenReturn(
          Future.successful(
            Some(
              AgentClientData(
                uniqueId = "unique-id",
                taxOfficeNumber = ton,
                taxOfficeReference = tor,
                schemeName = None
              )
            )
          )
        )
      when(mockCisManagerService.hasClient(eqTo(ton.trim), eqTo(tor.trim))(any[HeaderCarrier]))
        .thenReturn(Future.successful(true))
      when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(subcontractors = Seq.empty, monthlyReturn = Some(activeMonthlyReturn))
          )
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers), isAgent = true)
          .overrides(
            bind[VerificationService].toInstance(mockService),
            bind[CisManageService].toInstance(mockCisManagerService),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.NoSubcontractorsAddedController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to CS-12 when SUBMITTED has an associated unmatched verification" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        submittedUserAnswers(
          batchStatus = "SUBMITTED",
          verificationRef = verificationResourceRef
        )

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application = appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          routes.UnmatchedSubcontractorsController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to CS-12 when SUBMITTED_NO_RECEIPT has an associated unmatched verification" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        submittedUserAnswers(
          batchStatus = "SUBMITTED_NO_RECEIPT",
          verificationRef = verificationResourceRef
        )

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application = appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          routes.UnmatchedSubcontractorsController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must continue to F4 when SUBMITTED_NO_RECEIPT has no associated unmatched verification" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        submittedUserAnswers(
          batchStatus = "SUBMITTED_NO_RECEIPT",
          verificationRef = verificationResourceRef + 1
        )

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application = appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.SelectSubcontractorController
            .onPageLoad(NormalMode)
            .url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to VerificationRequestInProgress when status is ACCEPTED" in {
      val mockService = mock[VerificationService]

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(userAnswersForStatus("ACCEPTED")))

      val application = appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.VerificationRequestInProgressController
            .onPageLoad()
            .url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    Seq("FATAL_ERROR", "DEPARTMENTAL_ERROR").foreach { batchStatus =>
      s"must continue to F4 when status is $batchStatus" in {
        val mockService = mock[VerificationService]

        when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
          .thenReturn(Future.successful(userAnswersForStatus(batchStatus)))

        val application = appBuilder(mockService).build()

        running(application) {
          val result = route(application, FakeRequest(GET, endpointUrl)).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe
            controllers.verify.routes.SelectSubcontractorController
              .onPageLoad(NormalMode)
              .url

          verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
          verifyNoMoreInteractions(mockService)
        }
      }
    }

    "must treat an unrecognised status as Continue and redirect to SelectSubcontractor" in {
      val mockService = mock[VerificationService]

      when(
        mockService
          .refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
      ).thenReturn(
        Future.successful(userAnswersForStatus("UNRECOGNISED_STATUS"))
      )

      val application = appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, endpointUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.SelectSubcontractorController
            .onPageLoad(NormalMode)
            .url

        verify(mockService)
          .refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }
  }

  "NewestVerificationBatchController.onContinue" - {

    val continueUrl = "/subcontractor/verify/inactive-scheme-warning/continue"

    "must redirect to NoSubcontractorsAdded when no subcontractors exist" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(subcontractors = Seq.empty, monthlyReturn = Some(activeMonthlyReturn))
          )
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.NoSubcontractorsAddedController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to NoSubcontractorsAdded when scheme is inactive and no subcontractors exist" in {

      val mockService = mock[VerificationService]

      val monthlyReturnSubmission = MonthlyReturnSubmission(
        submissionId = 1L,
        submissionRequestDate = Some(withinSixMonthsDateTime)
      )

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq.empty,
              monthlyReturn = Some(inactiveMonthlyReturn),
              monthlyReturnSubmission = Some(monthlyReturnSubmission)
            )
          )
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.verify.routes.NoSubcontractorsAddedController.onPageLoad().url
      }
    }

    "must redirect to SelectSubcontractor when scheme is inactive and unverified subcontractors exist" in {

      val mockService = mock[VerificationService]

      val monthlyReturnSubmission = MonthlyReturnSubmission(
        submissionId = 1L,
        submissionRequestDate = Some(withinSixMonthsDateTime)
      )

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq(unverifiedSubcontractor),
              monthlyReturn = Some(inactiveMonthlyReturn),
              monthlyReturnSubmission = Some(monthlyReturnSubmission)
            )
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq(unverifiedSubcontractor)))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.verify.routes.SelectSubcontractorController
            .onPageLoad(NormalMode)
            .url
      }
    }

    "must redirect to VerifyYourSubcontractorsYesNo when all subcontractors are verified" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(subcontractors = Seq(verifiedSubcontractor), monthlyReturn = Some(activeMonthlyReturn))
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq.empty))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.VerifyYourSubcontractorsYesNoController.onPageLoad.url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to SelectSubcontractor when unverified subcontractors exist" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq(unverifiedSubcontractor),
              monthlyReturn = Some(activeMonthlyReturn)
            )
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq(unverifiedSubcontractor)))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.SelectSubcontractorController.onPageLoad(NormalMode).url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to VerificationRequestInProgress when status is PENDING" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq(unverifiedSubcontractor),
              monthlyReturn = Some(activeMonthlyReturn),
              status = Some("PENDING")
            )
          )
          .flatMap(_.set(UnverifiedSubcontractorsPage, Seq(unverifiedSubcontractor)))
          .success
          .value

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.VerificationRequestInProgressController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    Seq("STARTED", "VALIDATED").foreach { batchStatus =>
      s"must continue to F4 when status is $batchStatus" in {
        val mockService = mock[VerificationService]

        when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
          .thenReturn(Future.successful(userAnswersForStatus(batchStatus)))

        val application = appBuilder(mockService).build()

        running(application) {
          val result = route(application, FakeRequest(GET, continueUrl)).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe
            controllers.verify.routes.SelectSubcontractorController
              .onPageLoad(NormalMode)
              .url

          verify(mockService)
            .refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
          verifyNoMoreInteractions(mockService)
        }
      }
    }

    "must redirect to JourneyRecovery when NewestVerificationBatchResponsePage is missing" in {
      val mockService = mock[VerificationService]

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(emptyUserAnswers))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          routes.JourneyRecoveryController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to JourneyRecovery when refreshNewestVerificationBatch fails" in {
      val mockService = mock[VerificationService]

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("boom")))

      val application =
        appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to JourneyRecovery when no existing data is found (requireData fails)" in {
      val mockService = mock[VerificationService]

      val application =
        applicationBuilder(userAnswers = None)
          .overrides(bind[VerificationService].toInstance(mockService))
          .build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url

        verify(mockService, never()).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to CS-12 when SUBMITTED_NO_RECEIPT has an associated unmatched verification" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        submittedUserAnswers(
          batchStatus = "SUBMITTED_NO_RECEIPT",
          verificationRef = verificationResourceRef
        )

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application = appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          routes.UnmatchedSubcontractorsController.onPageLoad().url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must continue to F4 when SUBMITTED has no associated unmatched verification" in {
      val mockService = mock[VerificationService]

      val updatedAnswers =
        submittedUserAnswers(
          batchStatus = "SUBMITTED",
          verificationRef = verificationResourceRef + 1
        )

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedAnswers))

      val application = appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.SelectSubcontractorController
            .onPageLoad(NormalMode)
            .url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    "must redirect to VerificationRequestInProgress when status is ACCEPTED" in {
      val mockService = mock[VerificationService]

      when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(userAnswersForStatus("ACCEPTED")))

      val application = appBuilder(mockService).build()

      running(application) {
        val result = route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.VerificationRequestInProgressController
            .onPageLoad()
            .url

        verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
        verifyNoMoreInteractions(mockService)
      }
    }

    Seq("FATAL_ERROR", "DEPARTMENTAL_ERROR").foreach { batchStatus =>
      s"must continue to F4 when status is $batchStatus" in {
        val mockService = mock[VerificationService]

        when(mockService.refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier]))
          .thenReturn(Future.successful(userAnswersForStatus(batchStatus)))

        val application = appBuilder(mockService).build()

        running(application) {
          val result = route(application, FakeRequest(GET, continueUrl)).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe
            controllers.verify.routes.SelectSubcontractorController
              .onPageLoad(NormalMode)
              .url

          verify(mockService).refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
          verifyNoMoreInteractions(mockService)
        }
      }
    }

    "must persist every reverification decision before redirecting to CS-12" in {
      val mockService           = mock[VerificationService]
      val mockSessionRepository = mock[SessionRepository]

      val eligibleVerification =
        unmatchedVerification(verificationResourceRef)

      val ineligibleVerification =
        unmatchedVerification(verificationResourceRef).copy(
          verificationId = 2L,
          matched = Some("Y")
        )

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq(associatedUnverifiedSubcontractor),
              verifications = Seq(
                eligibleVerification,
                ineligibleVerification
              ),
              monthlyReturn = Some(activeMonthlyReturn),
              status = Some("SUBMITTED")
            )
          )
          .flatMap(
            _.set(
              UnverifiedSubcontractorsPage,
              Seq(associatedUnverifiedSubcontractor)
            )
          )
          .success
          .value

      when(
        mockService
          .refreshNewestVerificationBatch(any[UserAnswers])(
            any[HeaderCarrier]
          )
      ).thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(
          mockService,
          mockSessionRepository
        ).build()

      running(application) {
        val result =
          route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          routes.UnmatchedSubcontractorsController.onPageLoad().url

        val captor: ArgumentCaptor[UserAnswers] =
          ArgumentCaptor.forClass(classOf[UserAnswers])

        verify(mockSessionRepository).set(captor.capture())

        captor.getValue.get(ReverificationDecisionsPage) mustBe Some(
          Seq(
            ReverificationDecision(
              verificationId = 1L,
              subcontractorId = Some(associatedUnverifiedSubcontractor.subcontractorId),
              isUnmatched = true,
              considerForReverification = true
            ),
            ReverificationDecision(
              verificationId = 2L,
              subcontractorId = Some(associatedUnverifiedSubcontractor.subcontractorId),
              isUnmatched = false,
              considerForReverification = false
            )
          )
        )
      }
    }

    "must persist ineligible decisions and continue to F4 when no verification can be reconsidered" in {
      val mockService           = mock[VerificationService]
      val mockSessionRepository = mock[SessionRepository]

      val ineligibleVerification =
        unmatchedVerification(verificationResourceRef).copy(
          verificationNumber = Some("V0000000001"),
          actionIndicator = Some("VERIFY"),
          matched = Some("Y")
        )

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq(associatedUnverifiedSubcontractor),
              verifications = Seq(ineligibleVerification),
              monthlyReturn = Some(activeMonthlyReturn),
              status = Some("SUBMITTED")
            )
          )
          .flatMap(
            _.set(
              UnverifiedSubcontractorsPage,
              Seq(associatedUnverifiedSubcontractor)
            )
          )
          .success
          .value

      when(
        mockService
          .refreshNewestVerificationBatch(any[UserAnswers])(
            any[HeaderCarrier]
          )
      ).thenReturn(Future.successful(updatedAnswers))

      val application =
        appBuilder(
          mockService,
          mockSessionRepository
        ).build()

      running(application) {
        val result =
          route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.verify.routes.SelectSubcontractorController
            .onPageLoad(NormalMode)
            .url

        val captor =
          ArgumentCaptor.forClass(classOf[UserAnswers])

        verify(mockSessionRepository).set(captor.capture())

        captor.getValue
          .get(ReverificationDecisionsPage)
          .value mustBe Seq(
          ReverificationDecision(
            verificationId = ineligibleVerification.verificationId,
            subcontractorId = Some(associatedUnverifiedSubcontractor.subcontractorId),
            isUnmatched = false,
            considerForReverification = false
          )
        )
      }
    }

    "must redirect to JourneyRecovery when persisting reverification decisions fails" in {
      val mockService           = mock[VerificationService]
      val mockSessionRepository = mock[SessionRepository]

      val eligibleVerification =
        unmatchedVerification(verificationResourceRef)

      val updatedAnswers =
        emptyUserAnswers
          .set(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              subcontractors = Seq(associatedUnverifiedSubcontractor),
              verifications = Seq(eligibleVerification),
              monthlyReturn = Some(activeMonthlyReturn),
              status = Some("SUBMITTED")
            )
          )
          .flatMap(
            _.set(
              UnverifiedSubcontractorsPage,
              Seq(associatedUnverifiedSubcontractor)
            )
          )
          .success
          .value

      when(
        mockService
          .refreshNewestVerificationBatch(any[UserAnswers])(
            any[HeaderCarrier]
          )
      ).thenReturn(Future.successful(updatedAnswers))

      val builder =
        appBuilder(
          mockService,
          mockSessionRepository
        )

      when(mockSessionRepository.set(any()))
        .thenReturn(Future.failed(new RuntimeException("Unable to save decisions")))

      val application = builder.build()

      running(application) {
        val result =
          route(application, FakeRequest(GET, continueUrl)).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          routes.JourneyRecoveryController.onPageLoad().url

        verify(mockSessionRepository).set(any())
        verify(mockService)
          .refreshNewestVerificationBatch(any[UserAnswers])(
            any[HeaderCarrier]
          )
      }
    }

    "on start" - {

      val startCisId = "AB12"
      val startUrl   = s"/subcontractor/verify/newest/start/$startCisId"

      "must create a uuid nest and redirect to select subcontractors when unverified subcontractors exist" in {
        val mockService = mock[VerificationService]

        when(mockService.refreshNewestVerificationBatch(any(), any())(any()))
          .thenAnswer { invocation =>
            val answers = invocation.getArgument[UserAnswers](0)
            val id      = invocation.getArgument[Option[String]](1).get
            answers.get(VerifyCisIdQuery(id)) mustBe Some(startCisId)
            answers.get(VerifyEmployerReferenceQuery(id)) mustBe Some(
              EmployerReference("taxOfficeNumber", "taxOfficeReference")
            )
            Future.successful(
              answers
                .set(
                  NewestVerificationBatchResponsePage(id),
                  newestBatchResponse(
                    subcontractors = Seq(unverifiedSubcontractor),
                    monthlyReturn = Some(activeMonthlyReturn)
                  )
                )
                .flatMap(_.set(UnverifiedSubcontractorsPage(id), Seq(unverifiedSubcontractor)))
                .success
                .value
            )
          }

        val application = appBuilder(mockService).build()

        running(application) {
          val result = route(application, FakeRequest(GET, startUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include(
            "/subcontractor/verify/select-subcontractors-to-verify/"
          )
          redirectLocation(result).value must not include "/subcontractor/verify/select-subcontractors-to-verify?"
        }
      }

      "must redirect to unmatched subcontractors with id when SUBMITTED has an associated unmatched verification" in {
        val mockService = mock[VerificationService]

        when(mockService.refreshNewestVerificationBatch(any(), any())(any()))
          .thenAnswer { invocation =>
            val answers = invocation.getArgument[UserAnswers](0)
            val id      = invocation.getArgument[Option[String]](1).get
            Future.successful(
              answers
                .set(
                  NewestVerificationBatchResponsePage(id),
                  newestBatchResponse(
                    subcontractors = Seq(associatedUnverifiedSubcontractor),
                    verifications = Seq(unmatchedVerification(verificationResourceRef)),
                    monthlyReturn = Some(activeMonthlyReturn),
                    status = Some("SUBMITTED")
                  )
                )
                .flatMap(_.set(UnverifiedSubcontractorsPage(id), Seq(associatedUnverifiedSubcontractor)))
                .success
                .value
            )
          }

        val application = appBuilder(mockService).build()

        running(application) {
          val result = route(application, FakeRequest(GET, startUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/subcontractor/verify/unmatched-subcontractors-exist/")
          redirectLocation(result).value must not include "/subcontractor/verify/unmatched-subcontractors-exist?"
        }
      }

      "must redirect to Journey Recovery when the organisation is not authorised for the cisId" in {
        val mockService = mock[VerificationService]
        val application = appBuilder(mockService).build()

        running(application) {
          val result =
            route(
              application,
              FakeRequest(GET, "/subcontractor/verify/newest/start/other")
            ).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to inactive scheme warning with the uuid when the scheme is inactive" in {
        val mockService = mock[VerificationService]

        when(mockService.refreshNewestVerificationBatch(any(), any())(any()))
          .thenAnswer { invocation =>
            val answers = invocation.getArgument[UserAnswers](0)
            val id      = invocation.getArgument[Option[String]](1).get
            Future.successful(
              answers
                .set(
                  NewestVerificationBatchResponsePage(id),
                  newestBatchResponse(
                    subcontractors = Seq.empty,
                    monthlyReturn = Some(inactiveMonthlyReturn),
                    monthlyReturnSubmission = Some(
                      MonthlyReturnSubmission(
                        submissionId = 1L,
                        submissionRequestDate = Some(withinSixMonthsDateTime)
                      )
                    )
                  )
                )
                .success
                .value
            )
          }

        val application = appBuilder(mockService).build()

        running(application) {
          val result = route(application, FakeRequest(GET, startUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/subcontractor/verify/inactive-scheme-warning/")
          redirectLocation(result).value must not include "/continue"
        }
      }

      "must redirect to unmatched subcontractors with the uuid when unmatched verifications exist" in {
        val mockService = mock[VerificationService]

        when(mockService.refreshNewestVerificationBatch(any(), any())(any()))
          .thenAnswer { invocation =>
            val answers = invocation.getArgument[UserAnswers](0)
            val id      = invocation.getArgument[Option[String]](1).get
            Future.successful(
              answers
                .set(
                  NewestVerificationBatchResponsePage(id),
                  newestBatchResponse(
                    subcontractors = Seq(associatedUnverifiedSubcontractor),
                    verifications = Seq(unmatchedVerification(verificationResourceRef)),
                    monthlyReturn = Some(activeMonthlyReturn),
                    status = Some("SUBMITTED")
                  )
                )
                .flatMap(_.set(UnverifiedSubcontractorsPage(id), Seq(associatedUnverifiedSubcontractor)))
                .success
                .value
            )
          }

        val application = appBuilder(mockService).build()

        running(application) {
          val result = route(application, FakeRequest(GET, startUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/subcontractor/verify/unmatched-subcontractors-exist/")
        }
      }

      "must redirect to no subcontractors added with the uuid when there are no subcontractors" in {
        val mockService = mock[VerificationService]

        when(mockService.refreshNewestVerificationBatch(any(), any())(any()))
          .thenAnswer { invocation =>
            val answers = invocation.getArgument[UserAnswers](0)
            val id      = invocation.getArgument[Option[String]](1).get
            Future.successful(
              answers
                .set(
                  NewestVerificationBatchResponsePage(id),
                  newestBatchResponse(
                    subcontractors = Seq.empty,
                    monthlyReturn = Some(activeMonthlyReturn)
                  )
                )
                .success
                .value
            )
          }

        val application = appBuilder(mockService).build()

        running(application) {
          val result = route(application, FakeRequest(GET, startUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/subcontractor/verify/no-subcontractors-added/")
        }
      }

      "must nest the tax office for the cisId even when a different client is currently selected" in {
        val mockService           = mock[VerificationService]
        val mockCisManagerService = mock[CisManageService]
        val mockSessionRepository = mock[SessionRepository]
        val tabEmployerRef        = EmployerReference("123", "AB456")

        when(mockCisManagerService.getAgentClient(any[String])(any[HeaderCarrier]))
          .thenReturn(
            Future.successful(
              Some(
                AgentClientData(
                  uniqueId = "800",
                  taxOfficeNumber = "754",
                  taxOfficeReference = "EZ10800",
                  schemeName = None
                )
              )
            )
          )
        when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

        when(mockService.refreshNewestVerificationBatch(any(), any())(any()))
          .thenAnswer { invocation =>
            val answers = invocation.getArgument[UserAnswers](0)
            val id      = invocation.getArgument[Option[String]](1).get
            answers.get(VerifyCisIdQuery(id)) mustBe Some(startCisId)
            answers.get(VerifyEmployerReferenceQuery(id)) mustBe Some(tabEmployerRef)
            Future.successful(
              answers
                .set(
                  NewestVerificationBatchResponsePage(id),
                  newestBatchResponse(
                    subcontractors = Seq(unverifiedSubcontractor),
                    monthlyReturn = Some(activeMonthlyReturn)
                  )
                )
                .flatMap(_.set(UnverifiedSubcontractorsPage(id), Seq(unverifiedSubcontractor)))
                .success
                .value
            )
          }

        val application =
          applicationBuilder(userAnswers = Some(emptyUserAnswers), isAgent = true)
            .overrides(
              bind[VerificationService].toInstance(mockService),
              bind[CisManageService].toInstance(mockCisManagerService),
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[Clock].toInstance(fixedClock)
            )
            .build()

        running(application) {
          val result = route(application, FakeRequest(GET, startUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/subcontractor/verify/select-subcontractors-to-verify/")
          verify(mockCisManagerService, never()).getAgentClient(any[String])(any[HeaderCarrier])
        }
      }
    }
  }
}
