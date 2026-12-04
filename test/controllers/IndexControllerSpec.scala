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

package controllers

import base.SpecBase
import models.TypeOfSubcontractor.Individualorsoletrader
import models.{JourneyNamespace, UserAnswers}
import models.agent.AgentClientData
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, times, verify, verifyNoMoreInteractions, when}
import org.mockito.invocation.InvocationOnMock
import org.scalatestplus.mockito.MockitoSugar.mock
import pages.add.{CheckYourAnswersSubmittedPage, TypeOfSubcontractorPage}
import pages.add.company.CompanyNamePage
import pages.verify.VerificationBatchReadinessPage
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.CisIdQuery
import repositories.SessionRepository
import services.CisManageService
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.Future

class IndexControllerSpec extends SpecBase {

  "IndexController" - {

    "must redirect to TypeOfSubcontractor for a GET when user is an Org user" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockCisManagerService = mock[CisManageService]

      val updatedUserAnswers: UserAnswers = emptyUserAnswers

      when(mockCisManagerService.ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedUserAnswers))

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationBuilder(
        userAnswers = None,
        hasAgentRef = false
      ).overrides(
        bind[SessionRepository].toInstance(mockSessionRepository),
        bind[CisManageService].toInstance(mockCisManagerService)
      ).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.TypeOfSubcontractorController
          .onPageLoad(models.NormalMode)
          .url
      }

      verify(mockCisManagerService).ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier])
      verify(mockCisManagerService, never()).getAgentClient(any[String])(any[HeaderCarrier])
      verify(mockCisManagerService, never()).hasClient(any[String], any[String])(any[HeaderCarrier])

      verify(mockSessionRepository).set(eqTo(updatedUserAnswers))

      verifyNoMoreInteractions(mockCisManagerService)
      verifyNoMoreInteractions(mockSessionRepository)
    }

    "must redirect to the new add start when the feature flag is on and a cis id is present" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockCisManagerService = mock[CisManageService]
      val cisId                 = "AB12"
      val updatedUserAnswers    = emptyUserAnswers.set(CisIdQuery, cisId).success.value

      when(mockCisManagerService.ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedUserAnswers))

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationBuilder(
        userAnswers = None,
        hasAgentRef = false
      ).overrides(
        bind[SessionRepository].toInstance(mockSessionRepository),
        bind[CisManageService].toInstance(mockCisManagerService)
      ).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.TypeOfSubcontractorController
          .onPageLoadStart(cisId, models.NormalMode)
          .url
      }

      verify(mockCisManagerService).ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier])
      verify(mockSessionRepository).set(eqTo(updatedUserAnswers))
    }

    "must redirect to the old add start when the feature flag is off" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockCisManagerService = mock[CisManageService]
      val updatedUserAnswers    = emptyUserAnswers.set(CisIdQuery, "AB12").success.value

      when(mockCisManagerService.ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(updatedUserAnswers))

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationBuilder(
        userAnswers = None,
        hasAgentRef = false
      ).configure("features.multi-tab-enabled" -> false)
        .overrides(
          bind[SessionRepository].toInstance(mockSessionRepository),
          bind[CisManageService].toInstance(mockCisManagerService)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.TypeOfSubcontractorController
          .onPageLoad(models.NormalMode)
          .url
      }
    }

    "must redirect to TypeOfSubcontractor for a GET when user is an Agent and the client exists" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockCisManagerService = mock[CisManageService]

      val uniqueId = "unique-id-123"
      val ton      = "taxOfficeNumber"
      val tor      = "taxOfficeReference"

      when(mockCisManagerService.getAgentClient(any[String])(any[HeaderCarrier]))
        .thenReturn(
          Future.successful(
            Some(
              AgentClientData(
                uniqueId = uniqueId,
                taxOfficeNumber = ton,
                taxOfficeReference = tor,
                schemeName = None
              )
            )
          )
        )

      when(mockCisManagerService.hasClient(eqTo(ton.trim), eqTo(tor.trim))(any[HeaderCarrier]))
        .thenReturn(Future.successful(true))

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationBuilder(
        userAnswers = Some(emptyUserAnswers),
        isAgent = true,
        hasEmployeeRef = false
      ).overrides(
        bind[SessionRepository].toInstance(mockSessionRepository),
        bind[CisManageService].toInstance(mockCisManagerService)
      ).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.TypeOfSubcontractorController
          .onPageLoadStart(uniqueId, models.NormalMode)
          .url
      }

      verify(mockCisManagerService, never()).ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier])
      verify(mockCisManagerService).getAgentClient(any[String])(any[HeaderCarrier])
      verify(mockCisManagerService).hasClient(eqTo(ton.trim), eqTo(tor.trim))(any[HeaderCarrier])

      val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
      verify(mockSessionRepository, times(1)).set(captor.capture())
      captor.getValue.get(CisIdQuery).value mustEqual uniqueId

      verifyNoMoreInteractions(mockCisManagerService)
      verifyNoMoreInteractions(mockSessionRepository)
    }

    "must redirect to JourneyRecovery when user is an Agent and agentClient is None" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockCisManagerService = mock[CisManageService]

      when(mockCisManagerService.getAgentClient(any[String])(any[HeaderCarrier]))
        .thenReturn(Future.successful(None))

      val application = applicationBuilder(
        userAnswers = Some(emptyUserAnswers),
        isAgent = true,
        hasEmployeeRef = false
      ).overrides(
        bind[SessionRepository].toInstance(mockSessionRepository),
        bind[CisManageService].toInstance(mockCisManagerService)
      ).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }

      verify(mockCisManagerService).getAgentClient(any[String])(any[HeaderCarrier])
      verify(mockCisManagerService, never()).hasClient(any[String], any[String])(any[HeaderCarrier])
      verify(mockCisManagerService, never()).ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier])

      verify(mockSessionRepository, never()).set(any())

      verifyNoMoreInteractions(mockCisManagerService)
      verifyNoMoreInteractions(mockSessionRepository)
    }

    "must redirect to JourneyRecovery when user is an Agent, agentClient is Some, and hasClient returns false" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockCisManagerService = mock[CisManageService]

      val uniqueId = "unique-id-123"
      val ton      = "taxOfficeNumber"
      val tor      = "taxOfficeReference"

      when(mockCisManagerService.getAgentClient(any[String])(any[HeaderCarrier]))
        .thenReturn(
          Future.successful(
            Some(
              AgentClientData(
                uniqueId = uniqueId,
                taxOfficeNumber = ton,
                taxOfficeReference = tor,
                schemeName = None
              )
            )
          )
        )

      when(mockCisManagerService.hasClient(eqTo(ton.trim), eqTo(tor.trim))(any[HeaderCarrier]))
        .thenReturn(Future.successful(false))

      val application = applicationBuilder(
        userAnswers = Some(emptyUserAnswers),
        isAgent = true,
        hasEmployeeRef = false
      ).overrides(
        bind[SessionRepository].toInstance(mockSessionRepository),
        bind[CisManageService].toInstance(mockCisManagerService)
      ).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }

      verify(mockCisManagerService).getAgentClient(any[String])(any[HeaderCarrier])
      verify(mockCisManagerService).hasClient(eqTo(ton.trim), eqTo(tor.trim))(any[HeaderCarrier])
      verify(mockCisManagerService, never()).ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier])

      verify(mockSessionRepository, never()).set(any())

      verifyNoMoreInteractions(mockCisManagerService)
      verifyNoMoreInteractions(mockSessionRepository)
    }

    "must redirect to JourneyRecovery when user is an Agent, agentClient is Some, and hasClient fails with NonFatal exception" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockCisManagerService = mock[CisManageService]

      val uniqueId = "unique-id-123"
      val ton      = "taxOfficeNumber"
      val tor      = "taxOfficeReference"

      when(mockCisManagerService.getAgentClient(any[String])(any[HeaderCarrier]))
        .thenReturn(
          Future.successful(
            Some(
              AgentClientData(
                uniqueId = uniqueId,
                taxOfficeNumber = ton,
                taxOfficeReference = tor,
                schemeName = None
              )
            )
          )
        )

      when(mockCisManagerService.hasClient(eqTo(ton.trim), eqTo(tor.trim))(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("boom")))

      val application = applicationBuilder(
        userAnswers = Some(emptyUserAnswers),
        isAgent = true,
        hasEmployeeRef = false
      ).overrides(
        bind[SessionRepository].toInstance(mockSessionRepository),
        bind[CisManageService].toInstance(mockCisManagerService)
      ).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }

      verify(mockCisManagerService).getAgentClient(any[String])(any[HeaderCarrier])
      verify(mockCisManagerService).hasClient(eqTo(ton.trim), eqTo(tor.trim))(any[HeaderCarrier])
      verify(mockCisManagerService, never()).ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier])

      verify(mockSessionRepository, never()).set(any())

      verifyNoMoreInteractions(mockCisManagerService)
      verifyNoMoreInteractions(mockSessionRepository)
    }

    "must redirect to JourneyRecovery when user is an Agent and getAgentClient fails with NonFatal exception (outer recover)" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockCisManagerService = mock[CisManageService]

      when(mockCisManagerService.getAgentClient(any[String])(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("boom-getAgentClient")))

      val application = applicationBuilder(
        userAnswers = Some(emptyUserAnswers),
        isAgent = true,
        hasEmployeeRef = false
      ).overrides(
        bind[SessionRepository].toInstance(mockSessionRepository),
        bind[CisManageService].toInstance(mockCisManagerService)
      ).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }

      verify(mockCisManagerService, never()).ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier])
      verify(mockCisManagerService).getAgentClient(any[String])(any[HeaderCarrier])

      verify(mockCisManagerService, never()).hasClient(any[String], any[String])(any[HeaderCarrier])
      verify(mockSessionRepository, never()).set(any())

      verifyNoMoreInteractions(mockCisManagerService)
      verifyNoMoreInteractions(mockSessionRepository)
    }

    "must not carry over session data from a prior view flow when user is an Org user" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockCisManagerService = mock[CisManageService]

      val addFlowId = "add-flow-id"
      val fvFlowId  = "fv-flow-id"

      val viewFlowAnswers = emptyUserAnswers
        .copy(
          data = Json.obj(
            "verify"            -> Json.obj("answer" -> "verify-answer"),
            "contractorDetails" -> Json.obj("answer" -> "contractor-answer"),
            "unrelatedJourney"  -> Json.obj("answer" -> "preserved")
          )
        )
        .set(CisIdQuery, "existing-cis-id")
        .success
        .value
        .set(TypeOfSubcontractorPage, Individualorsoletrader)
        .success
        .value
        .set(CheckYourAnswersSubmittedPage, true)
        .success
        .value
        .set(VerificationBatchReadinessPage, true)
        .success
        .value
        .set(CompanyNamePage(addFlowId, JourneyNamespace.AddSubcontractor), "Add Company")
        .success
        .value
        .set(CompanyNamePage(fvFlowId, JourneyNamespace.SubcontractorFinalValidation), "FV Company")
        .success
        .value

      when(mockCisManagerService.ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier]))
        .thenAnswer((invocation: InvocationOnMock) => Future.successful(invocation.getArgument[UserAnswers](0)))

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationBuilder(
        userAnswers = Some(viewFlowAnswers),
        hasAgentRef = false
      ).overrides(
        bind[SessionRepository].toInstance(mockSessionRepository),
        bind[CisManageService].toInstance(mockCisManagerService)
      ).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad().url)
        val result  = route(application, request).value
        status(result) mustEqual SEE_OTHER
      }

      val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
      verify(mockCisManagerService).ensureCisIdInUserAnswers(captor.capture())(any[HeaderCarrier])
      captor.getValue.get(TypeOfSubcontractorPage) mustBe None

      val savedCaptor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
      verify(mockSessionRepository).set(savedCaptor.capture())

      val savedAnswers = savedCaptor.getValue

      savedAnswers mustBe captor.getValue
      savedAnswers.get(TypeOfSubcontractorPage) mustBe None
      savedAnswers.get(CheckYourAnswersSubmittedPage) mustBe Some(false)
      savedAnswers.get(CisIdQuery) mustBe Some("existing-cis-id")
      savedAnswers.get(VerificationBatchReadinessPage) mustBe Some(true)

      savedAnswers.get(
        CompanyNamePage(addFlowId, JourneyNamespace.AddSubcontractor)
      ) mustBe Some("Add Company")

      savedAnswers.get(
        CompanyNamePage(fvFlowId, JourneyNamespace.SubcontractorFinalValidation)
      ) mustBe Some("FV Company")

      (savedAnswers.data \ "verify" \ "answer").as[String] mustBe "verify-answer"
      (savedAnswers.data \ "contractorDetails" \ "answer").as[String] mustBe "contractor-answer"
      (savedAnswers.data \ "unrelatedJourney" \ "answer").as[String] mustBe "preserved"
    }

    "must not carry over session data from a prior view flow when user is an Agent" in {

      val mockSessionRepository = mock[SessionRepository]
      val mockCisManagerService = mock[CisManageService]

      val uniqueId  = "unique-id-123"
      val ton       = "taxOfficeNumber"
      val tor       = "taxOfficeReference"
      val addFlowId = "add-flow-id"
      val fvFlowId  = "fv-flow-id"

      val viewFlowAnswers = emptyUserAnswers
        .copy(
          data = Json.obj(
            "verify"            -> Json.obj("answer" -> "verify-answer"),
            "contractorDetails" -> Json.obj("answer" -> "contractor-answer"),
            "unrelatedJourney"  -> Json.obj("answer" -> "preserved")
          )
        )
        .set(CisIdQuery, uniqueId)
        .success
        .value
        .set(TypeOfSubcontractorPage, Individualorsoletrader)
        .success
        .value
        .set(CheckYourAnswersSubmittedPage, true)
        .success
        .value
        .set(VerificationBatchReadinessPage, true)
        .success
        .value
        .set(CompanyNamePage(addFlowId, JourneyNamespace.AddSubcontractor), "Add Company")
        .success
        .value
        .set(CompanyNamePage(fvFlowId, JourneyNamespace.SubcontractorFinalValidation), "FV Company")
        .success
        .value

      when(mockCisManagerService.getAgentClient(any[String])(any[HeaderCarrier]))
        .thenReturn(
          Future.successful(
            Some(
              AgentClientData(uniqueId = uniqueId, taxOfficeNumber = ton, taxOfficeReference = tor, schemeName = None)
            )
          )
        )

      when(mockCisManagerService.hasClient(eqTo(ton.trim), eqTo(tor.trim))(any[HeaderCarrier]))
        .thenReturn(Future.successful(true))

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationBuilder(
        userAnswers = Some(viewFlowAnswers),
        isAgent = true,
        hasEmployeeRef = false
      ).overrides(
        bind[SessionRepository].toInstance(mockSessionRepository),
        bind[CisManageService].toInstance(mockCisManagerService)
      ).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad().url)
        val result  = route(application, request).value
        status(result) mustEqual SEE_OTHER
      }

      val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
      verify(mockSessionRepository, times(1)).set(captor.capture())

      val savedAnswers = captor.getValue

      savedAnswers.get(TypeOfSubcontractorPage) mustBe None
      savedAnswers.get(CheckYourAnswersSubmittedPage) mustBe Some(false)
      savedAnswers.get(CisIdQuery).value mustEqual uniqueId
      savedAnswers.get(VerificationBatchReadinessPage) mustBe Some(true)

      savedAnswers.get(
        CompanyNamePage(addFlowId, JourneyNamespace.AddSubcontractor)
      ) mustBe Some("Add Company")

      savedAnswers.get(
        CompanyNamePage(fvFlowId, JourneyNamespace.SubcontractorFinalValidation)
      ) mustBe Some("FV Company")

      (savedAnswers.data \ "verify" \ "answer").as[String] mustBe "verify-answer"
      (savedAnswers.data \ "contractorDetails" \ "answer").as[String] mustBe "contractor-answer"
      (savedAnswers.data \ "unrelatedJourney" \ "answer").as[String] mustBe "preserved"
    }
  }
}
