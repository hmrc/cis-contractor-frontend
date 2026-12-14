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
import forms.verify.SelectSubcontractorFormProvider
import models.finalvalidation.{FinalValidationContext, VerifyFinalValidationSource}
import models.response.GetNewestVerificationBatchResponse
import models.{CheckMode, Mode, NormalMode, Subcontractor, SubcontractorViewModel, UserAnswers, Verification}
import models.requests.RequestUserType
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{verify, verifyNoInteractions, when}
import models.JourneyNamespace
import queries.{CisIdQuery, VerifyCisIdQuery}
import org.scalatestplus.mockito.MockitoSugar
import pages.finalvalidation.{FinalValidationContextPage, VerifyFinalValidationSourcePage}
import pages.verify.{NewestVerificationBatchResponsePage, RebuildVerificationFromWarningPage, SelectSubcontractorPage, UnverifiedSubcontractorsPage}
import play.api.data.Forms.*
import play.api.data.Form
import play.api.i18n.Messages
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.*
import uk.gov.hmrc.http.HeaderCarrier
import views.html.verify.SelectSubcontractorView
import models.agent.AgentClientData

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.Future

class SelectSubcontractorControllerSpec extends SpecBase with WithFakeCisTaxpayer with MockitoSugar {

  implicit val messages: Messages = play.api.i18n.MessagesImpl(
    play.api.i18n.Lang.defaultLang,
    app.injector.instanceOf[play.api.i18n.MessagesApi]
  )

  def onwardRoute: Call = Call("GET", "/foo")

  val formProvider            = new SelectSubcontractorFormProvider()
  val form: Form[Set[String]] = formProvider()
  val paginationService       = new PaginationService()

  def url(page: Int = 1): String =
    controllers.verify.routes.SelectSubcontractorController.onPageLoad(NormalMode, page).url

  def checkModeUrl(page: Int = 1): String =
    controllers.verify.routes.SelectSubcontractorController.onPageLoad(CheckMode, page).url

  private def generateSubcontractors(count: Int): Seq[Subcontractor] =
    (1 to count).map { subcontractorId =>
      Subcontractor(
        subcontractorId = subcontractorId.toLong,
        firstName = None,
        secondName = None,
        surname = None,
        tradingName = Some("ABC Construction Ltd"),
        partnershipTradingName = None,
        verified = None,
        verificationNumber = None,
        taxTreatment = None,
        verificationDate = None,
        lastMonthlyReturnDate = None,
        createDate = None,
        subcontractorType = Some("company"),
        subbieResourceRef = Some(9999L),
        utr = None,
        partnerUtr = None,
        crn = None,
        nino = None
      )
    }

  private val subcontractorCount = 10

  private val subcontractors: Seq[Subcontractor] = generateSubcontractors(subcontractorCount)

  private val getNewestVerificationBatchResponse: GetNewestVerificationBatchResponse =
    GetNewestVerificationBatchResponse(
      scheme = None,
      subcontractors = subcontractors,
      verificationBatch = None,
      verifications = Seq(
        Verification(
          verificationId = 10L,
          matched = None,
          verificationNumber = None,
          taxTreatment = None,
          verificationBatchId = None,
          subcontractorId = None
        )
      ),
      submission = None,
      monthlyReturn = None,
      monthlyReturnSubmission = None
    )

  private def uaWithSubcontractors: UserAnswers =
    userAnswersWithCisId
      .set(NewestVerificationBatchResponsePage, getNewestVerificationBatchResponse)
      .success
      .value
      .set(UnverifiedSubcontractorsPage, subcontractors)
      .success
      .value

  private def uaWithPendingVerificationRequest: UserAnswers =
    userAnswersWithCisId
      .set(
        NewestVerificationBatchResponsePage,
        getNewestVerificationBatchResponse.copy(
          verificationBatch = Some(
            models.VerificationBatch(
              verificationBatchId = 1L,
              status = Some("PENDING"),
              verificationNumber = Some("VB123")
            )
          )
        )
      )
      .success
      .value
      .set(UnverifiedSubcontractorsPage, subcontractors)
      .success
      .value

  private val allSubs          = SubcontractorViewModel.fromSubcontractors(subcontractors)
  private val brodyMartin      = allSubs.head
  private val epsilonCarpentry = allSubs(6)

  // ---- scoped (flowId) helpers -------------------------------------------------------------

  private val flowId   = UUID.fromString("11111111-1111-1111-1111-111111111111")
  private val scopedId = flowId.toString
  private val cisId    = "AB12"

  private def scopedUrl(page: Int = 1, mode: Mode = NormalMode): String =
    controllers.verify.routes.SelectSubcontractorController.onPageLoadWithId(flowId, mode, page).url

  private def scopedSubmitUrl(page: Int = 1, mode: Mode = NormalMode): String =
    controllers.verify.routes.SelectSubcontractorController.onSubmitWithId(flowId, mode, page).url

  private def scopedSubmitAction(mode: Mode = NormalMode, page: Int = 1): Call =
    controllers.verify.routes.SelectSubcontractorController.onSubmitWithId(flowId, mode, page)

  private def answersWithVerifyCisId: UserAnswers =
    emptyUserAnswers
      .set(VerifyCisIdQuery(scopedId), cisId)
      .success
      .value

  private def scopedUaWithSubcontractors: UserAnswers =
    answersWithVerifyCisId
      .set(NewestVerificationBatchResponsePage(scopedId), getNewestVerificationBatchResponse)
      .success
      .value
      .set(UnverifiedSubcontractorsPage(scopedId), subcontractors)
      .success
      .value

  private def scopedUaWithPendingVerificationRequest: UserAnswers =
    answersWithVerifyCisId
      .set(
        NewestVerificationBatchResponsePage(scopedId),
        getNewestVerificationBatchResponse.copy(
          verificationBatch = Some(
            models.VerificationBatch(
              verificationBatchId = 1L,
              status = Some("PENDING"),
              verificationNumber = Some("VB123")
            )
          )
        )
      )
      .success
      .value
      .set(UnverifiedSubcontractorsPage(scopedId), subcontractors)
      .success
      .value

  private val otherFlowId = "22222222-2222-2222-2222-222222222222"

  private def scopedUaWithFinalValidationMetadata: UserAnswers =
    scopedUaWithSubcontractors
      .setOrException(FinalValidationContextPage, FinalValidationContext.MonthlyReturn)
      .setOrException(
        VerifyFinalValidationSourcePage,
        VerifyFinalValidationSource.SelectSubcontractorsToReverify
      )
      .setOrException(
        FinalValidationContextPage(otherFlowId),
        FinalValidationContext.MonthlyReturn
      )
      .setOrException(
        VerifyFinalValidationSourcePage(otherFlowId),
        VerifyFinalValidationSource.ReviewUnmatchedSubcontractors
      )

  private def sessionRepositoryReturningTrue: SessionRepository = {
    val mockSessionRepository = mock[SessionRepository]
    when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))
    mockSessionRepository
  }

  private lazy val recoveryRoute =
    controllers.routes.JourneyRecoveryController.onPageLoad().url

  "SelectSubcontractor Controller" - {

    "must return OK and correct view for GET (page 1)" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any()))
        .thenReturn(Future.successful(true))

      val mockVerificationPreSelectionService =
        mock[VerificationPreSelectionService]

      when(
        mockVerificationPreSelectionService.preSelectedSubcontractorIds(
          any[Seq[Subcontractor]],
          any[UserAnswers],
          any()
        )
      ).thenReturn(Set.empty[String])

      val application =
        applicationBuilder(userAnswers = Some(uaWithSubcontractors))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[VerificationPreSelectionService]
              .toInstance(mockVerificationPreSelectionService)
          )
          .build()

      running(application) {
        val request = FakeRequest(GET, url())
        val result  = route(application, request).value

        val view = application.injector.instanceOf[SelectSubcontractorView]

        val allItems =
          SubcontractorViewModel.checkboxItems(allSubs)

        val paginationResult =
          paginationService.paginateCheckboxItems(allItems, 1)

        status(result) mustEqual OK

        contentAsString(result) mustEqual view(
          form,
          NormalMode,
          paginationResult.paginatedData,
          paginationResult.paginationViewModel,
          1,
          paginationResult.startIndex,
          paginationResult.totalCount,
          paginationResult.totalPages,
          controllers.verify.routes.SelectSubcontractorController.onSubmit(NormalMode, 1)
        )(request, messages(application)).toString

        verify(mockVerificationPreSelectionService)
          .preSelectedSubcontractorIds(
            any[Seq[Subcontractor]],
            any[UserAnswers],
            any()
          )
      }
    }

    "must redirect to verification request in progress when GET is URL hopped during a pending verification" in {
      val application = applicationBuilder(userAnswers = Some(uaWithPendingVerificationRequest)).build()

      running(application) {
        val request = FakeRequest(GET, url())
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.VerificationRequestInProgressController.onPageLoad().url
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val userAnswers =
        uaWithSubcontractors
          .set(SelectSubcontractorPage, allSubs.toSet)
          .success
          .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, url())
        val result  = route(application, request).value

        val view = application.injector.instanceOf[SelectSubcontractorView]

        val allItems         = SubcontractorViewModel.checkboxItems(allSubs)
        val paginationResult = paginationService.paginateCheckboxItems(allItems, 1)

        status(result) mustEqual OK

        contentAsString(result) mustEqual view(
          form.fill(allSubs.map(_.id).toSet),
          NormalMode,
          paginationResult.paginatedData,
          paginationResult.paginationViewModel,
          1,
          paginationResult.startIndex,
          paginationResult.totalCount,
          paginationResult.totalPages,
          controllers.verify.routes.SelectSubcontractorController.onSubmit(NormalMode, 1)
        )(request, messages(application)).toString
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(uaWithSubcontractors))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url
      }
    }

    "must redirect to verification request in progress when POST is URL hopped during a pending verification" in {
      val application = applicationBuilder(userAnswers = Some(uaWithPendingVerificationRequest)).build()

      running(application) {
        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.VerificationRequestInProgressController.onPageLoad().url
      }
    }

    "must return BadRequest with inline error when selection is mandatory and no values are selected" in {

      val application = applicationBuilder(userAnswers = Some(uaWithSubcontractors)).build()

      running(application) {
        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody()

        val view = application.injector.instanceOf[SelectSubcontractorView]

        val allItems         = SubcontractorViewModel.checkboxItems(allSubs)
        val paginationResult = paginationService.paginateCheckboxItems(allItems, 1)

        val result = route(application, request).value

        val expectedForm =
          form
            .fill(Set.empty[String])
            .withError("value", "verify.selectSubcontractor.error.required")

        status(result) mustEqual BAD_REQUEST

        contentAsString(result) mustEqual view(
          expectedForm,
          NormalMode,
          paginationResult.paginatedData,
          paginationResult.paginationViewModel,
          1,
          paginationResult.startIndex,
          paginationResult.totalCount,
          paginationResult.totalPages,
          controllers.verify.routes.SelectSubcontractorController.onSubmit(NormalMode, 1)
        )(request, messages(application)).toString
      }
    }

    "must return BadRequest when more than 100 subcontractors are selected" in {

      val manySubcontractors = generateSubcontractors(201)

      val manySubs =
        SubcontractorViewModel.fromSubcontractors(manySubcontractors)

      val allItems =
        SubcontractorViewModel.checkboxItems(manySubs)

      val firstPage =
        paginationService.paginateCheckboxItems(allItems, 1)

      val currentPageIds: Set[String] =
        firstPage.paginatedData.map(_.value).toSet

      val priorSelections: Set[SubcontractorViewModel] =
        manySubs
          .filterNot(sub => currentPageIds.contains(sub.id))
          .take(100)
          .toSet

      priorSelections.size mustBe 100

      val newlySelectedId =
        firstPage.paginatedData.head.value

      val responseWithManySubcontractors =
        getNewestVerificationBatchResponse.copy(
          subcontractors = manySubcontractors
        )

      val userAnswers =
        userAnswersWithCisId
          .set(
            NewestVerificationBatchResponsePage,
            responseWithManySubcontractors
          )
          .success
          .value
          .set(
            UnverifiedSubcontractorsPage,
            manySubcontractors
          )
          .success
          .value
          .set(
            SelectSubcontractorPage,
            priorSelections
          )
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody(
              "value[0]" -> newlySelectedId
            )

        val result = route(application, request).value

        status(result) mustBe BAD_REQUEST

        val body = contentAsString(result)

        body must include(
          "You can only include up to 100 subcontractors in a verification request"
        )
      }
    }

    "must support pagination (page 2)" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(uaWithSubcontractors))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request = FakeRequest(GET, url(2))
        val result  = route(application, request).value

        status(result) mustEqual OK
      }
    }

    "must render the page for a GET when no existing data is found" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(uaWithSubcontractors))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      val request = FakeRequest(GET, url())
      val result  = route(application, request).value

      status(result) mustBe OK
    }

    "must return BadRequest for POST when no existing data and form has errors" in {

      val application = applicationBuilder(userAnswers = Some(uaWithSubcontractors)).build()

      val request =
        FakeRequest(POST, url())
          .withFormUrlEncodedBody("value" -> "")

      val result = route(application, request).value

      status(result) mustBe BAD_REQUEST
    }

    "must allow gotoPage navigation even when more than 100 subcontractors are selected" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any()))
        .thenReturn(Future.successful(true))

      val manySubcontractors = generateSubcontractors(201)

      val manySubs =
        SubcontractorViewModel.fromSubcontractors(manySubcontractors)

      val allItems =
        SubcontractorViewModel.checkboxItems(manySubs)

      val firstPage =
        paginationService.paginateCheckboxItems(allItems, 1)

      val currentPageIds: Set[String] =
        firstPage.paginatedData.map(_.value).toSet

      val priorSelections: Set[SubcontractorViewModel] =
        manySubs
          .filterNot(sub => currentPageIds.contains(sub.id))
          .take(100)
          .toSet

      val responseWithManySubcontractors =
        getNewestVerificationBatchResponse.copy(
          subcontractors = manySubcontractors
        )

      val userAnswers =
        userAnswersWithCisId
          .set(NewestVerificationBatchResponsePage, responseWithManySubcontractors)
          .success
          .value
          .set(UnverifiedSubcontractorsPage, manySubcontractors)
          .success
          .value
          .set(SelectSubcontractorPage, priorSelections)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val newlySelectedId = firstPage.paginatedData.head.value

        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody(
              "value[0]" -> newlySelectedId,
              "gotoPage" -> "2"
            )

        val result = route(application, request).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustEqual url(2)
      }
    }

    "must initialise verification data and render the page for a GET if no existing data is found" in {

      val mockVerificationService = mock[VerificationService]
      val mockCisManageService    = mock[CisManageService]
      val mockSessionRepository   = mock[SessionRepository]

      when(
        mockCisManageService
          .ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier])
      ).thenReturn(Future.successful(emptyUserAnswers))

      when(mockSessionRepository.set(any()))
        .thenReturn(Future.successful(true))

      when(
        mockVerificationService
          .refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
      ).thenReturn(Future.successful(uaWithSubcontractors))

      val application =
        applicationBuilder(userAnswers = None)
          .overrides(
            bind[VerificationService].toInstance(mockVerificationService),
            bind[CisManageService].toInstance(mockCisManageService),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request = FakeRequest(GET, url())
        val result  = route(application, request).value

        status(result) mustEqual OK

        verify(mockCisManageService)
          .ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier])

        verify(mockVerificationService)
          .refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
      }
    }

    "must not initialise verification data when existing session data is available" in {

      val mockVerificationService = mock[VerificationService]
      val mockCisManageService    = mock[CisManageService]

      val application =
        applicationBuilder(userAnswers = Some(uaWithSubcontractors))
          .overrides(
            bind[VerificationService].toInstance(mockVerificationService),
            bind[CisManageService].toInstance(mockCisManageService)
          )
          .build()

      running(application) {
        val request = FakeRequest(GET, url())
        val result  = route(application, request).value

        status(result) mustEqual OK

        verifyNoInteractions(mockVerificationService)
        verifyNoInteractions(mockCisManageService)
      }
    }

    "must redirect to Journey Recovery when initialising verification data fails" in {

      val mockVerificationService = mock[VerificationService]
      val mockCisManageService    = mock[CisManageService]

      when(
        mockCisManageService
          .ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier])
      ).thenReturn(Future.failed(new RuntimeException("failed to initialise CIS ID")))

      val application =
        applicationBuilder(userAnswers = None)
          .overrides(
            bind[VerificationService].toInstance(mockVerificationService),
            bind[CisManageService].toInstance(mockCisManageService)
          )
          .build()

      running(application) {
        val request = FakeRequest(GET, url())
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must initialise verification data and render the page for an authorised agent with no existing data" in {

      val mockVerificationService = mock[VerificationService]
      val mockCisManageService    = mock[CisManageService]
      val mockSessionRepository   = mock[SessionRepository]

      val ton = "754"
      val tor = "EZ10800"

      when(
        mockCisManageService
          .getAgentClient(any[String])(any[HeaderCarrier])
      ).thenReturn(
        Future.successful(
          Some(
            AgentClientData(
              uniqueId = "client-instance-id",
              taxOfficeNumber = ton,
              taxOfficeReference = tor,
              schemeName = None
            )
          )
        )
      )

      when(
        mockCisManageService
          .hasClient(eqTo(ton), eqTo(tor))(any[HeaderCarrier])
      ).thenReturn(Future.successful(true))

      when(mockSessionRepository.set(any()))
        .thenReturn(Future.successful(true))

      when(
        mockVerificationService
          .refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
      ).thenReturn(Future.successful(uaWithSubcontractors))

      val application =
        applicationBuilder(
          userAnswers = None,
          isAgent = true
        )
          .overrides(
            bind[VerificationService].toInstance(mockVerificationService),
            bind[CisManageService].toInstance(mockCisManageService),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request = FakeRequest(GET, url())
        val result  = route(application, request).value

        status(result) mustEqual OK

        verify(mockCisManageService)
          .getAgentClient(any[String])(any[HeaderCarrier])

        verify(mockCisManageService)
          .hasClient(eqTo(ton), eqTo(tor))(any[HeaderCarrier])

        verify(mockVerificationService)
          .refreshNewestVerificationBatch(any[UserAnswers])(any[HeaderCarrier])
      }
    }

    "must redirect to NoSubcontractorsAdded on GET when subcontractors list is empty" in {

      val getNewestVerificationBatchResponse: GetNewestVerificationBatchResponse =
        GetNewestVerificationBatchResponse(
          scheme = None,
          subcontractors = Seq.empty[Subcontractor],
          verificationBatch = None,
          verifications = Seq(
            Verification(
              verificationId = 10L,
              matched = None,
              verificationNumber = None,
              taxTreatment = None,
              verificationBatchId = None,
              subcontractorId = None
            )
          ),
          submission = None,
          monthlyReturn = None,
          monthlyReturnSubmission = None
        )

      def uaWithNoSubcontractors: UserAnswers =
        emptyUserAnswers
          .set(NewestVerificationBatchResponsePage, getNewestVerificationBatchResponse)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(uaWithNoSubcontractors))
          .build()

      running(application) {
        val request = FakeRequest(GET, url())
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.NoSubcontractorsAddedController.onPageLoad().url
      }
    }

    "must redirect to VerifyYourSubcontractorsYesNo on GET when subcontractors list is not empty, unverifiedSubcontractors is empty" in {

      val subcontractors: Seq[Subcontractor] = Seq.empty[Subcontractor]

      def uaWithNoUnverifiedSubcontractors: UserAnswers =
        uaWithSubcontractors
          .set(UnverifiedSubcontractorsPage, subcontractors)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(uaWithNoUnverifiedSubcontractors))
          .build()

      running(application) {
        val request = FakeRequest(GET, url())
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.verify.routes.VerifyYourSubcontractorsYesNoController.onPageLoad.url
      }
    }

    "must redirect to Journey Recovery on GET when NewestVerificationBatchResponse is not found" in {

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers))
          .build()

      running(application) {
        val request = FakeRequest(GET, url())
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery on GET when UnverifiedSubcontractors is not found" in {

      def uaWithNoUnverifiedSubcontractors: UserAnswers =
        emptyUserAnswers
          .set(NewestVerificationBatchResponsePage, getNewestVerificationBatchResponse)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(uaWithNoUnverifiedSubcontractors))
          .build()

      running(application) {
        val request = FakeRequest(GET, url())
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if no existing data is found" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = None)
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if UnverifiedSubcontractorsPage data is not found" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(userAnswersWithCisId))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if UnverifiedSubcontractors is empty" in {

      val subcontractorCount = 0

      def uaWithNoUnverifiedSubcontractor: UserAnswers =
        userAnswersWithCisId
          .set(UnverifiedSubcontractorsPage, generateSubcontractors(subcontractorCount))
          .success
          .value

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(uaWithNoUnverifiedSubcontractor))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to target page and save selections when gotoPage field is present" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(uaWithSubcontractors))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody(
              "value[0]" -> allSubs.head.id,
              "gotoPage" -> "2"
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual url(2)
      }
    }

    "must redirect when gotoPage is present even if no selections exist anywhere" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(uaWithSubcontractors))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody("gotoPage" -> "2")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual url(2)

        val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(mockSessionRepository).set(captor.capture())
        captor.getValue.get(SelectSubcontractorPage).value mustEqual Set.empty[SubcontractorViewModel]
      }
    }

    "must redirect to target page when gotoPage is present and there are prior selections (even if current page submits none)" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val priorSelection: Set[SubcontractorViewModel] = Set(brodyMartin)
      val userAnswers                                 =
        uaWithSubcontractors
          .set(SelectSubcontractorPage, priorSelection)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody("gotoPage" -> "2")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual url(2)
      }
    }

    "must preserve page 1 selections when submitting page 2 with no selections" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val allItems = SubcontractorViewModel.checkboxItems(allSubs)

      val page1 =
        paginationService.paginateCheckboxItems(allItems, 1)

      val page1Subcontractor =
        allSubs.find(_.id == page1.paginatedData.head.value).value

      val userAnswers =
        uaWithSubcontractors
          .set(SelectSubcontractorPage, Set(page1Subcontractor))
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {

        val request =
          FakeRequest(POST, url(2))
            .withFormUrlEncodedBody()

        val result = route(application, request).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe onwardRoute.url

        val captor: ArgumentCaptor[UserAnswers] =
          ArgumentCaptor.forClass(classOf[UserAnswers])

        verify(mockSessionRepository).set(captor.capture())

        captor.getValue
          .get(SelectSubcontractorPage)
          .value mustBe Set(page1Subcontractor)
      }
    }

    "must clear RebuildVerificationFromWarningPage after it is consumed in CheckMode" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val userAnswers =
        uaWithSubcontractors
          .set(RebuildVerificationFromWarningPage, true)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {

        val request =
          FakeRequest(POST, checkModeUrl())
            .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

        val result =
          route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url

        val captor: ArgumentCaptor[UserAnswers] =
          ArgumentCaptor.forClass(classOf[UserAnswers])

        verify(mockSessionRepository).set(captor.capture())

        captor.getValue.get(SelectSubcontractorPage).value mustEqual Set(allSubs.head)
        captor.getValue.get(RebuildVerificationFromWarningPage) mustEqual None
      }
    }

    "must preserve selections from other pages when submitting from a given page" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val page1Selection: Set[SubcontractorViewModel] = Set(brodyMartin)
      val userAnswers                                 =
        uaWithSubcontractors
          .set(SelectSubcontractorPage, page1Selection)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, url(2))
            .withFormUrlEncodedBody("value[0]" -> epsilonCarpentry.id)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url

        val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(mockSessionRepository).set(captor.capture())
        captor.getValue.get(SelectSubcontractorPage).value mustEqual
          (page1Selection + epsilonCarpentry)
      }
    }

    "must merge newly selected values with otherPageValues when mergedValues is empty and no gotoPage is provided (fold success path)" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val allItems = SubcontractorViewModel.checkboxItems(allSubs)
      val page1    = paginationService.paginateCheckboxItems(allItems, 1)
      val page2    = paginationService.paginateCheckboxItems(allItems, 2)

      val page1Subs: Set[SubcontractorViewModel] =
        page1.paginatedData.flatMap(item => allSubs.find(_.id == item.value)).toSet

      val page2Subs: Set[SubcontractorViewModel] =
        page2.paginatedData.flatMap(item => allSubs.find(_.id == item.value)).toSet

      page2Subs.nonEmpty mustBe true

      val otherPageSelection: Set[SubcontractorViewModel] = Set(page2Subs.head)

      val userAnswers =
        uaWithSubcontractors
          .set(SelectSubcontractorPage, otherPageSelection)
          .success
          .value

      val appWithAnswers =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(appWithAnswers) {

        val newSelectionOnPage1: SubcontractorViewModel =
          page1Subs.diff(otherPageSelection).head

        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody("value[0]" -> newSelectionOnPage1.id)

        val result = route(appWithAnswers, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url

        val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(mockSessionRepository).set(captor.capture())

        captor.getValue.get(SelectSubcontractorPage).value mustEqual
          (otherPageSelection + newSelectionOnPage1)
      }
    }

    "must redirect when form binds but submitted ids match no known subcontractor and selection is not mandatory" in {

      class TestSelectSubcontractorFormProvider @Inject() () extends SelectSubcontractorFormProvider {
        override def apply(): Form[Set[String]] =
          Form(single("value" -> ignored(Set("non-existent-id"))))
      }

      val subcontractorsWithVerifiedInBatch =
        subcontractors.updated(
          0,
          subcontractors.head.copy(verified = Some("Y"))
        )

      val responseWithVerified =
        getNewestVerificationBatchResponse.copy(
          subcontractors = subcontractorsWithVerifiedInBatch
        )

      val userAnswers =
        userAnswersWithCisId
          .set(NewestVerificationBatchResponsePage, responseWithVerified)
          .success
          .value
          .set(UnverifiedSubcontractorsPage, subcontractors)
          .success
          .value

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[SelectSubcontractorFormProvider].to[TestSelectSubcontractorFormProvider]
          )
          .build()

      running(application) {
        val request = FakeRequest(POST, url()).withFormUrlEncodedBody()

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual onwardRoute.url

        val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(mockSessionRepository).set(captor.capture())

        captor.getValue.get(SelectSubcontractorPage).value mustEqual Set.empty[SubcontractorViewModel]
      }
    }

    "must allow empty submission when verified subcontractors exist" in {

      val subcontractorsWithVerified =
        subcontractors.updated(0, subcontractors.head.copy(verified = Some("Y")))

      val responseWithVerified =
        getNewestVerificationBatchResponse.copy(
          subcontractors = subcontractorsWithVerified
        )

      val ua =
        userAnswersWithCisId
          .set(NewestVerificationBatchResponsePage, responseWithVerified)
          .success
          .value
          .set(UnverifiedSubcontractorsPage, subcontractorsWithVerified)
          .success
          .value

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(ua))
          .overrides(
            bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {

        val request =
          FakeRequest(POST, url())
            .withFormUrlEncodedBody()

        val result = route(application, request).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe onwardRoute.url
      }
    }

    "onPageLoadWithId" - {

      "must return OK and the scoped view when only the legacy batch has a pending verification request" in {

        val mockSessionRepository = mock[SessionRepository]

        val answers = scopedUaWithSubcontractors
          .setOrException(
            NewestVerificationBatchResponsePage,
            uaWithPendingVerificationRequest.get(NewestVerificationBatchResponsePage).value
          )
          .setOrException(SelectSubcontractorPage, Set(allSubs.last))
          .setOrException(SelectSubcontractorPage(scopedId), Set(allSubs.head))

        val application = applicationBuilder(userAnswers = Some(answers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

        running(application) {
          val request = FakeRequest(GET, scopedUrl())
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[SelectSubcontractorView]

          val paginationResult =
            paginationService.paginateCheckboxItems(
              SubcontractorViewModel.checkboxItems(allSubs),
              1
            )

          status(result) mustEqual OK

          contentAsString(result) mustEqual view(
            form.fill(Set(allSubs.head.id)),
            NormalMode,
            paginationResult.paginatedData,
            paginationResult.paginationViewModel,
            1,
            paginationResult.startIndex,
            paginationResult.totalCount,
            paginationResult.totalPages,
            scopedSubmitAction()
          )(
            request.addAttr(RequestUserType.CisIdKey, cisId),
            messages(application)
          ).toString

          verifyNoInteractions(mockSessionRepository)
        }
      }

      "must return OK and correct view for GET (page 1)" in {

        val mockVerificationPreSelectionService = mock[VerificationPreSelectionService]

        when(
          mockVerificationPreSelectionService.preSelectedSubcontractorIds(
            any[Seq[Subcontractor]],
            any[UserAnswers],
            any[Option[String]]
          )
        ).thenReturn(Set.empty[String])

        val application =
          applicationBuilder(userAnswers = Some(scopedUaWithSubcontractors))
            .overrides(
              bind[SessionRepository].toInstance(sessionRepositoryReturningTrue),
              bind[VerificationPreSelectionService].toInstance(mockVerificationPreSelectionService)
            )
            .build()

        running(application) {
          val request = FakeRequest(GET, scopedUrl())
          val result  = route(application, request).value

          val view = application.injector.instanceOf[SelectSubcontractorView]

          val allItems         = SubcontractorViewModel.checkboxItems(allSubs)
          val paginationResult = paginationService.paginateCheckboxItems(allItems, 1)

          status(result) mustEqual OK

          contentAsString(result) mustEqual view(
            form,
            NormalMode,
            paginationResult.paginatedData,
            paginationResult.paginationViewModel,
            1,
            paginationResult.startIndex,
            paginationResult.totalCount,
            paginationResult.totalPages,
            scopedSubmitAction()
          )(
            request.addAttr(RequestUserType.CisIdKey, cisId),
            messages(application)
          ).toString

          verify(mockVerificationPreSelectionService)
            .preSelectedSubcontractorIds(
              any[Seq[Subcontractor]],
              any[UserAnswers],
              any[Option[String]]
            )
        }
      }

      "must populate the view correctly on a GET when the scoped question has previously been answered" in {

        val userAnswers =
          scopedUaWithSubcontractors
            .set(SelectSubcontractorPage(scopedId), allSubs.toSet)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request = FakeRequest(GET, scopedUrl())
          val result  = route(application, request).value

          val view = application.injector.instanceOf[SelectSubcontractorView]

          val allItems         = SubcontractorViewModel.checkboxItems(allSubs)
          val paginationResult = paginationService.paginateCheckboxItems(allItems, 1)

          status(result) mustEqual OK

          contentAsString(result) mustEqual view(
            form.fill(allSubs.map(_.id).toSet),
            NormalMode,
            paginationResult.paginatedData,
            paginationResult.paginationViewModel,
            1,
            paginationResult.startIndex,
            paginationResult.totalCount,
            paginationResult.totalPages,
            scopedSubmitAction()
          )(
            request.addAttr(RequestUserType.CisIdKey, cisId),
            messages(application)
          ).toString
        }
      }

      "must not populate the view from legacy selections" in {

        val mockVerificationPreSelectionService = mock[VerificationPreSelectionService]

        when(
          mockVerificationPreSelectionService.preSelectedSubcontractorIds(
            any[Seq[Subcontractor]],
            any[UserAnswers],
            any[Option[String]]
          )
        ).thenReturn(Set.empty[String])

        val userAnswers =
          scopedUaWithSubcontractors
            .set(SelectSubcontractorPage, allSubs.toSet)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[SessionRepository].toInstance(sessionRepositoryReturningTrue),
              bind[VerificationPreSelectionService].toInstance(mockVerificationPreSelectionService)
            )
            .build()

        running(application) {
          val request = FakeRequest(GET, scopedUrl())
          val result  = route(application, request).value

          val view = application.injector.instanceOf[SelectSubcontractorView]

          val allItems         = SubcontractorViewModel.checkboxItems(allSubs)
          val paginationResult = paginationService.paginateCheckboxItems(allItems, 1)

          status(result) mustEqual OK

          contentAsString(result) mustEqual view(
            form,
            NormalMode,
            paginationResult.paginatedData,
            paginationResult.paginationViewModel,
            1,
            paginationResult.startIndex,
            paginationResult.totalCount,
            paginationResult.totalPages,
            scopedSubmitAction()
          )(
            request.addAttr(RequestUserType.CisIdKey, cisId),
            messages(application)
          ).toString
        }
      }

      "must support pagination (page 2) with the scoped submit action for that page" in {

        val application =
          applicationBuilder(userAnswers = Some(scopedUaWithSubcontractors))
            .overrides(bind[SessionRepository].toInstance(sessionRepositoryReturningTrue))
            .build()

        running(application) {
          val request = FakeRequest(GET, scopedUrl(2))
          val result  = route(application, request).value

          status(result) mustEqual OK
          contentAsString(result) must include(scopedSubmitAction(NormalMode, 2).url)
        }
      }

      "must redirect to verification request in progress when GET is URL hopped during a pending verification" in {
        val application = applicationBuilder(userAnswers = Some(scopedUaWithPendingVerificationRequest)).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedUrl())).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.VerificationRequestInProgressController.onPageLoadWithId(flowId).url
        }
      }

      "must redirect to NoSubcontractorsAdded when the scoped subcontractors list is empty" in {

        val userAnswers =
          answersWithVerifyCisId
            .set(
              NewestVerificationBatchResponsePage(scopedId),
              getNewestVerificationBatchResponse.copy(subcontractors = Seq.empty[Subcontractor])
            )
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedUrl())).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.NoSubcontractorsAddedController.onPageLoadWithId(flowId).url
        }
      }

      "must redirect to the scoped VerifyYourSubcontractorsYesNo when subcontractors exist but the scoped unverified list is empty" in {

        val userAnswers =
          scopedUaWithSubcontractors
            .set(UnverifiedSubcontractorsPage(scopedId), Seq.empty[Subcontractor])
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedUrl())).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.VerifyYourSubcontractorsYesNoController.onPageLoadWithId(flowId).url
        }
      }

      "must redirect to Journey Recovery when the scoped NewestVerificationBatchResponse is not found" in {

        val application = applicationBuilder(userAnswers = Some(answersWithVerifyCisId)).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedUrl())).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery when only the legacy NewestVerificationBatchResponse and unverified subcontractors are present" in {

        val userAnswers =
          answersWithVerifyCisId
            .set(NewestVerificationBatchResponsePage, getNewestVerificationBatchResponse)
            .success
            .value
            .set(UnverifiedSubcontractorsPage, subcontractors)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedUrl())).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery when the scoped UnverifiedSubcontractors is not found" in {

        val userAnswers =
          answersWithVerifyCisId
            .set(NewestVerificationBatchResponsePage(scopedId), getNewestVerificationBatchResponse)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedUrl())).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery when no user answers exist" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedUrl())).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery when the verify cisId is missing for the flow id" in {

        val userAnswers =
          emptyUserAnswers
            .set(NewestVerificationBatchResponsePage(scopedId), getNewestVerificationBatchResponse)
            .success
            .value
            .set(UnverifiedSubcontractorsPage(scopedId), subcontractors)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedUrl())).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery when only the add journey cisId is present for the flow id" in {

        val userAnswers =
          emptyUserAnswers
            .set(CisIdQuery(scopedId, JourneyNamespace.AddSubcontractor), cisId)
            .success
            .value
            .set(NewestVerificationBatchResponsePage(scopedId), getNewestVerificationBatchResponse)
            .success
            .value
            .set(UnverifiedSubcontractorsPage(scopedId), subcontractors)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedUrl())).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }
    }

    "onSubmitWithId" - {

      "must redirect to the next page and save the selection against the scoped page only when valid data is submitted" in {

        val mockSessionRepository = sessionRepositoryReturningTrue

        val application =
          applicationBuilder(userAnswers = Some(scopedUaWithSubcontractors))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url

          val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(mockSessionRepository).set(captor.capture())

          captor.getValue.get(SelectSubcontractorPage(scopedId)).value mustEqual Set(allSubs.head)
          captor.getValue.get(SelectSubcontractorPage) mustBe None
        }
      }

      "must save the scoped final validation context and source when valid scoped data is submitted" in {

        val mockSessionRepository = sessionRepositoryReturningTrue

        val application =
          applicationBuilder(userAnswers = Some(scopedUaWithSubcontractors))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER

          val captor: ArgumentCaptor[UserAnswers] =
            ArgumentCaptor.forClass(classOf[UserAnswers])

          verify(mockSessionRepository).set(captor.capture())

          captor.getValue.get(FinalValidationContextPage(scopedId)).value mustEqual
            FinalValidationContext.VerifySubcontractor

          captor.getValue.get(VerifyFinalValidationSourcePage(scopedId)).value mustEqual
            VerifyFinalValidationSource.SelectSubcontractor

          captor.getValue.get(FinalValidationContextPage) mustBe None
          captor.getValue.get(VerifyFinalValidationSourcePage) mustBe None
        }
      }

      "must redirect to verification request in progress when POST is URL hopped during a pending verification" in {
        val application = applicationBuilder(userAnswers = Some(scopedUaWithPendingVerificationRequest)).build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.VerificationRequestInProgressController.onPageLoadWithId(flowId).url
        }
      }

      "must return BadRequest with inline error and the scoped submit action when selection is mandatory and no values are selected" in {

        val application = applicationBuilder(userAnswers = Some(scopedUaWithSubcontractors)).build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody()

          val view = application.injector.instanceOf[SelectSubcontractorView]

          val allItems         = SubcontractorViewModel.checkboxItems(allSubs)
          val paginationResult = paginationService.paginateCheckboxItems(allItems, 1)

          val result = route(application, request).value

          val expectedForm =
            form
              .fill(Set.empty[String])
              .withError("value", "verify.selectSubcontractor.error.required")

          status(result) mustEqual BAD_REQUEST

          contentAsString(result) mustEqual view(
            expectedForm,
            NormalMode,
            paginationResult.paginatedData,
            paginationResult.paginationViewModel,
            1,
            paginationResult.startIndex,
            paginationResult.totalCount,
            paginationResult.totalPages,
            scopedSubmitAction()
          )(
            request.addAttr(RequestUserType.CisIdKey, cisId),
            messages(application)
          ).toString
        }
      }

      "must return BadRequest when more than 100 scoped subcontractors are selected" in {

        val manySubcontractors = generateSubcontractors(201)

        val manySubs =
          SubcontractorViewModel.fromSubcontractors(manySubcontractors)

        val allItems =
          SubcontractorViewModel.checkboxItems(manySubs)

        val firstPage =
          paginationService.paginateCheckboxItems(allItems, 1)

        val currentPageIds: Set[String] =
          firstPage.paginatedData.map(_.value).toSet

        val priorSelections: Set[SubcontractorViewModel] =
          manySubs
            .filterNot(sub => currentPageIds.contains(sub.id))
            .take(100)
            .toSet

        priorSelections.size mustBe 100

        val newlySelectedId = firstPage.paginatedData.head.value

        val userAnswers =
          answersWithVerifyCisId
            .set(
              NewestVerificationBatchResponsePage(scopedId),
              getNewestVerificationBatchResponse.copy(subcontractors = manySubcontractors)
            )
            .success
            .value
            .set(UnverifiedSubcontractorsPage(scopedId), manySubcontractors)
            .success
            .value
            .set(SelectSubcontractorPage(scopedId), priorSelections)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("value[0]" -> newlySelectedId)

          val result = route(application, request).value

          status(result) mustBe BAD_REQUEST

          contentAsString(result) must include(
            "You can only include up to 100 subcontractors in a verification request"
          )
        }
      }

      "must not count legacy selections towards the 100 subcontractor limit" in {

        val manySubcontractors = generateSubcontractors(201)

        val manySubs =
          SubcontractorViewModel.fromSubcontractors(manySubcontractors)

        val allItems =
          SubcontractorViewModel.checkboxItems(manySubs)

        val firstPage =
          paginationService.paginateCheckboxItems(allItems, 1)

        val currentPageIds: Set[String] =
          firstPage.paginatedData.map(_.value).toSet

        val legacySelections: Set[SubcontractorViewModel] =
          manySubs
            .filterNot(sub => currentPageIds.contains(sub.id))
            .take(100)
            .toSet

        val newlySelectedId = firstPage.paginatedData.head.value

        val userAnswers =
          answersWithVerifyCisId
            .set(
              NewestVerificationBatchResponsePage(scopedId),
              getNewestVerificationBatchResponse.copy(subcontractors = manySubcontractors)
            )
            .success
            .value
            .set(UnverifiedSubcontractorsPage(scopedId), manySubcontractors)
            .success
            .value
            .set(SelectSubcontractorPage, legacySelections)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(sessionRepositoryReturningTrue)
            )
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("value[0]" -> newlySelectedId)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url
        }
      }

      "must redirect to the scoped target page and save selections when gotoPage field is present" in {

        val mockSessionRepository = sessionRepositoryReturningTrue

        val application =
          applicationBuilder(userAnswers = Some(scopedUaWithSubcontractors))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody(
                "value[0]" -> allSubs.head.id,
                "gotoPage" -> "2"
              )

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual scopedUrl(2)

          val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(mockSessionRepository).set(captor.capture())

          captor.getValue.get(SelectSubcontractorPage(scopedId)).value mustEqual Set(allSubs.head)
          captor.getValue.get(SelectSubcontractorPage) mustBe None
        }
      }

      "must redirect when gotoPage is present even if no selections exist anywhere" in {

        val mockSessionRepository = sessionRepositoryReturningTrue

        val application =
          applicationBuilder(userAnswers = Some(scopedUaWithSubcontractors))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("gotoPage" -> "2")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual scopedUrl(2)

          val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(mockSessionRepository).set(captor.capture())

          captor.getValue.get(SelectSubcontractorPage(scopedId)).value mustEqual Set.empty[SubcontractorViewModel]
        }
      }

      "must allow gotoPage navigation even when more than 100 scoped subcontractors are selected" in {

        val manySubcontractors = generateSubcontractors(201)

        val manySubs =
          SubcontractorViewModel.fromSubcontractors(manySubcontractors)

        val allItems =
          SubcontractorViewModel.checkboxItems(manySubs)

        val firstPage =
          paginationService.paginateCheckboxItems(allItems, 1)

        val currentPageIds: Set[String] =
          firstPage.paginatedData.map(_.value).toSet

        val priorSelections: Set[SubcontractorViewModel] =
          manySubs
            .filterNot(sub => currentPageIds.contains(sub.id))
            .take(100)
            .toSet

        val userAnswers =
          answersWithVerifyCisId
            .set(
              NewestVerificationBatchResponsePage(scopedId),
              getNewestVerificationBatchResponse.copy(subcontractors = manySubcontractors)
            )
            .success
            .value
            .set(UnverifiedSubcontractorsPage(scopedId), manySubcontractors)
            .success
            .value
            .set(SelectSubcontractorPage(scopedId), priorSelections)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(bind[SessionRepository].toInstance(sessionRepositoryReturningTrue))
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody(
                "value[0]" -> firstPage.paginatedData.head.value,
                "gotoPage" -> "2"
              )

          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustEqual scopedUrl(2)
        }
      }

      "must preserve scoped selections from other pages when submitting from a given page" in {

        val mockSessionRepository = sessionRepositoryReturningTrue

        val page1Selection: Set[SubcontractorViewModel] = Set(brodyMartin)

        val userAnswers =
          scopedUaWithSubcontractors
            .set(SelectSubcontractorPage(scopedId), page1Selection)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl(2))
              .withFormUrlEncodedBody("value[0]" -> epsilonCarpentry.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url

          val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(mockSessionRepository).set(captor.capture())

          captor.getValue.get(SelectSubcontractorPage(scopedId)).value mustEqual
            (page1Selection + epsilonCarpentry)
        }
      }

      "must not merge legacy selections into the scoped selection" in {

        val mockSessionRepository = sessionRepositoryReturningTrue

        val userAnswers =
          scopedUaWithSubcontractors
            .set(SelectSubcontractorPage, Set(brodyMartin))
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl(2))
              .withFormUrlEncodedBody("value[0]" -> epsilonCarpentry.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER

          val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(mockSessionRepository).set(captor.capture())

          captor.getValue.get(SelectSubcontractorPage(scopedId)).value mustEqual Set(epsilonCarpentry)
          captor.getValue.get(SelectSubcontractorPage).value mustEqual Set(brodyMartin)
        }
      }

      "must clear the scoped RebuildVerificationFromWarningPage after it is consumed in CheckMode and leave the legacy flag alone" in {

        val mockSessionRepository = sessionRepositoryReturningTrue

        val userAnswers =
          scopedUaWithSubcontractors
            .set(RebuildVerificationFromWarningPage(scopedId), true)
            .success
            .value
            .set(RebuildVerificationFromWarningPage, true)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl(mode = CheckMode))
              .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url

          val captor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(mockSessionRepository).set(captor.capture())

          captor.getValue.get(SelectSubcontractorPage(scopedId)).value mustEqual Set(allSubs.head)
          captor.getValue.get(RebuildVerificationFromWarningPage(scopedId)) mustEqual None
          captor.getValue.get(RebuildVerificationFromWarningPage).value mustEqual true
        }
      }

      "must allow empty submission when scoped verified subcontractors exist" in {

        val subcontractorsWithVerified =
          subcontractors.updated(0, subcontractors.head.copy(verified = Some("Y")))

        val userAnswers =
          answersWithVerifyCisId
            .set(
              NewestVerificationBatchResponsePage(scopedId),
              getNewestVerificationBatchResponse.copy(subcontractors = subcontractorsWithVerified)
            )
            .success
            .value
            .set(UnverifiedSubcontractorsPage(scopedId), subcontractorsWithVerified)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(sessionRepositoryReturningTrue)
            )
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody()

          val result = route(application, request).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe onwardRoute.url
        }
      }

      "must not treat a legacy verified subcontractor as a scoped one when the selection is empty" in {

        val subcontractorsWithVerified =
          subcontractors.updated(0, subcontractors.head.copy(verified = Some("Y")))

        val userAnswers =
          scopedUaWithSubcontractors
            .set(
              NewestVerificationBatchResponsePage,
              getNewestVerificationBatchResponse.copy(subcontractors = subcontractorsWithVerified)
            )
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody()

          val result = route(application, request).value

          status(result) mustBe BAD_REQUEST
        }
      }

      "must redirect to Journey Recovery when the scoped UnverifiedSubcontractorsPage data is not found" in {

        val application = applicationBuilder(userAnswers = Some(answersWithVerifyCisId)).build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery when only the legacy UnverifiedSubcontractorsPage is present" in {

        val userAnswers =
          answersWithVerifyCisId
            .set(UnverifiedSubcontractorsPage, subcontractors)
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery when the scoped UnverifiedSubcontractors is empty" in {

        val userAnswers =
          answersWithVerifyCisId
            .set(UnverifiedSubcontractorsPage(scopedId), Seq.empty[Subcontractor])
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery when no user answers exist" in {

        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery and not save when the verify cisId is missing for the flow id" in {

        val mockSessionRepository = sessionRepositoryReturningTrue

        val userAnswers =
          emptyUserAnswers
            .set(NewestVerificationBatchResponsePage(scopedId), getNewestVerificationBatchResponse)
            .success
            .value
            .set(UnverifiedSubcontractorsPage(scopedId), subcontractors)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute

          verify(mockSessionRepository, org.mockito.Mockito.never()).set(any[UserAnswers])
        }
      }

      "must redirect to Journey Recovery and not save when only the add journey cisId is present for the flow id" in {

        val mockSessionRepository = sessionRepositoryReturningTrue

        val userAnswers =
          emptyUserAnswers
            .set(CisIdQuery(scopedId, JourneyNamespace.AddSubcontractor), cisId)
            .success
            .value
            .set(NewestVerificationBatchResponsePage(scopedId), getNewestVerificationBatchResponse)
            .success
            .value
            .set(UnverifiedSubcontractorsPage(scopedId), subcontractors)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request =
            FakeRequest(POST, scopedSubmitUrl())
              .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute

          verify(mockSessionRepository, org.mockito.Mockito.never()).set(any[UserAnswers])
        }
      }

      Seq(NormalMode, CheckMode).foreach { mode =>
        s"must save the scoped Final Validation context and source in $mode" in {

          val mockSessionRepository = sessionRepositoryReturningTrue

          val answers = scopedUaWithFinalValidationMetadata
            .setOrException(RebuildVerificationFromWarningPage, true)
            .setOrException(RebuildVerificationFromWarningPage(scopedId), true)
            .setOrException(RebuildVerificationFromWarningPage(otherFlowId), true)

          val application = applicationBuilder(userAnswers = Some(answers))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

          running(application) {
            val request = FakeRequest(POST, scopedSubmitUrl(mode = mode))
              .withFormUrlEncodedBody("value[0]" -> allSubs.head.id)

            val result = route(application, request).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url

            val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
            verify(mockSessionRepository).set(captor.capture())
            val saved  = captor.getValue

            saved.get(SelectSubcontractorPage(scopedId)) mustEqual
              Some(Set(allSubs.head))

            saved.get(FinalValidationContextPage(scopedId)) mustEqual
              Some(FinalValidationContext.VerifySubcontractor)

            saved.get(VerifyFinalValidationSourcePage(scopedId)) mustEqual
              Some(VerifyFinalValidationSource.SelectSubcontractor)

            saved.get(FinalValidationContextPage) mustEqual
              Some(FinalValidationContext.MonthlyReturn)

            saved.get(VerifyFinalValidationSourcePage) mustEqual
              Some(VerifyFinalValidationSource.SelectSubcontractorsToReverify)

            saved.get(FinalValidationContextPage(otherFlowId)) mustEqual
              Some(FinalValidationContext.MonthlyReturn)

            saved.get(VerifyFinalValidationSourcePage(otherFlowId)) mustEqual
              Some(VerifyFinalValidationSource.ReviewUnmatchedSubcontractors)

            saved.get(SelectSubcontractorPage) mustEqual None

            saved.get(RebuildVerificationFromWarningPage) mustEqual Some(true)

            saved.get(RebuildVerificationFromWarningPage(otherFlowId)) mustEqual
              Some(true)

            saved.get(RebuildVerificationFromWarningPage(scopedId)) mustEqual
              (if (mode == CheckMode) None else Some(true))
          }
        }
      }

      "must not initialise Final Validation metadata when paginating" in {

        val mockSessionRepository = sessionRepositoryReturningTrue

        val application = applicationBuilder(
          userAnswers = Some(scopedUaWithFinalValidationMetadata)
        )
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

        running(application) {
          val request = FakeRequest(POST, scopedSubmitUrl())
            .withFormUrlEncodedBody(
              "value[0]" -> allSubs.head.id,
              "gotoPage" -> "2"
            )

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual scopedUrl(2)

          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(mockSessionRepository).set(captor.capture())
          val saved  = captor.getValue

          saved.get(SelectSubcontractorPage(scopedId)) mustEqual
            Some(Set(allSubs.head))

          saved.get(FinalValidationContextPage(scopedId)) mustEqual None
          saved.get(VerifyFinalValidationSourcePage(scopedId)) mustEqual None

          saved.get(FinalValidationContextPage) mustEqual
            Some(FinalValidationContext.MonthlyReturn)

          saved.get(VerifyFinalValidationSourcePage(otherFlowId)) mustEqual
            Some(VerifyFinalValidationSource.ReviewUnmatchedSubcontractors)
        }
      }
    }
  }
}
