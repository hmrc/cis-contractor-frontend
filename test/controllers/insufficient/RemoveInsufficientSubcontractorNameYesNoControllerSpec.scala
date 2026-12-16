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
import controllers.verify.CheckVerificationBatchReadinessController
import forms.insufficient.RemoveInsufficientSubcontractorNameYesNoFormProvider
import models.{NormalMode, Subcontractor, SubcontractorCurrentVerification, SubcontractorViewModel, UserAnswers, VerificationBatchCurrentVerification, VerificationCurrentVerification}
import models.response.{DeleteVerificationResponse, GetCurrentVerificationBatchResponse}
import models.verify.SelectedSubcontractors
import models.JourneyNamespace
import models.requests.RequestUserType
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.insufficient.{RemoveInsufficientSubcontractorNameYesNoForFlowPage, RemoveInsufficientSubcontractorNameYesNoPage}
import pages.verify.{CurrentVerificationBatchResponsePage, SelectSubcontractorPage, SelectSubcontractorsToReverifyPage, UnverifiedSubcontractorsPage}
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import services.VerificationService
import uk.gov.hmrc.http.HeaderCarrier
import views.html.insufficient.RemoveInsufficientSubcontractorNameYesNoView

import java.util.UUID
import scala.concurrent.Future

class RemoveInsufficientSubcontractorNameYesNoControllerSpec
    extends SpecBase
    with WithFakeCisTaxpayer
    with MockitoSugar {

  private val formProvider =
    new RemoveInsufficientSubcontractorNameYesNoFormProvider()

  private val form =
    formProvider()

  private val mode =
    NormalMode

  private val subcontractorName =
    "Test Subcontractor"

  private val verificationResourceRef =
    12345L

  private val subcontractorId =
    10L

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
          verificationResourceRef = Some(verificationResourceRef),
          subcontractorName = None,
          verificationNumber = None,
          taxTreatment = None,
          actionIndicator = None,
          proceed = None,
          matched = None
        )
      )
    )

  private val unverifiedSubcontractor =
    Subcontractor(
      subcontractorId = 1L,
      firstName = None,
      secondName = None,
      surname = None,
      tradingName = Some("Subcontractor Ltd"),
      partnershipTradingName = None,
      verified = Some("N"),
      verificationNumber = None,
      taxTreatment = None,
      verificationDate = None,
      lastMonthlyReturnDate = None,
      createDate = None,
      subcontractorType = None,
      subbieResourceRef = Some(1L),
      utr = None,
      partnerUtr = None,
      crn = None,
      nino = None
    )

  private def userAnswersWithCurrentBatch: UserAnswers =
    emptyUserAnswers
      .set(
        CurrentVerificationBatchResponsePage,
        currentBatchResponse
      )
      .success
      .value

  private def getRoute(
    ref: Long = verificationResourceRef
  ): String =
    controllers.insufficient.routes.RemoveInsufficientSubcontractorNameYesNoController
      .onPageLoad(ref)
      .url

  private def postRoute(
    ref: Long = verificationResourceRef
  ): String =
    controllers.insufficient.routes.RemoveInsufficientSubcontractorNameYesNoController
      .onSubmit(ref)
      .url

  // ---- scoped (flowId) helpers -------------------------------------------------------------

  private val flowId   = UUID.fromString("11111111-1111-1111-1111-111111111111")
  private val scopedId = flowId.toString
  private val cisId    = "AB12"

  private def answersWithVerifyCisId: UserAnswers =
    emptyUserAnswers
      .set(VerifyCisIdQuery(scopedId), cisId)
      .success
      .value

  private def scopedAnswersWithCurrentBatch: UserAnswers =
    answersWithVerifyCisId
      .set(CurrentVerificationBatchResponsePage(scopedId), currentBatchResponse)
      .success
      .value

  private def scopedGetRoute(ref: Long = verificationResourceRef): String =
    controllers.insufficient.routes.RemoveInsufficientSubcontractorNameYesNoController
      .onPageLoadWithId(flowId, ref)
      .url

  private def scopedPostRoute(ref: Long = verificationResourceRef): String =
    controllers.insufficient.routes.RemoveInsufficientSubcontractorNameYesNoController
      .onSubmitWithId(flowId, ref)
      .url

  private def scopedFormAction(ref: Long = verificationResourceRef) =
    Some(
      controllers.insufficient.routes.RemoveInsufficientSubcontractorNameYesNoController
        .onSubmitWithId(flowId, ref)
    )

  private lazy val reviewScopedRoute =
    controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
      .onPageLoadWithId(flowId)
      .url

  private lazy val recoveryRoute =
    routes.JourneyRecoveryController.onPageLoad().url

  private lazy val scopedAnswerPage =
    RemoveInsufficientSubcontractorNameYesNoForFlowPage(scopedId, verificationResourceRef)

  private lazy val legacyAnswerPage =
    RemoveInsufficientSubcontractorNameYesNoPage(verificationResourceRef)

  private def stubSessionSet(repository: SessionRepository): Unit =
    when(repository.set(any[UserAnswers])).thenReturn(Future.successful(true))

  private def stubSessionGet(repository: SessionRepository, answers: Option[UserAnswers]): Unit =
    when(repository.get(eqTo(userAnswersId))).thenReturn(Future.successful(answers))

  private def stubScopedDelete(service: VerificationService, count: Option[Long]): Unit =
    when(
      service.deleteVerification(
        any[UserAnswers],
        eqTo(verificationResourceRef),
        eqTo(Some(scopedId))
      )(any[HeaderCarrier])
    ).thenReturn(Future.successful(DeleteVerificationResponse(count)))

  private def stubScopedGetCurrent(service: VerificationService, result: UserAnswers): Unit =
    when(
      service.getCurrentVerificationBatch(any[UserAnswers], eqTo(Some(scopedId)))(any[HeaderCarrier])
    ).thenReturn(Future.successful(result))

  private def stubScopedRefresh(service: VerificationService, result: UserAnswers): Unit =
    when(
      service.refreshNewestVerificationBatch(any[UserAnswers], eqTo(Some(scopedId)))(any[HeaderCarrier])
    ).thenReturn(Future.successful(result))

  private def stubScopedReadiness(
    controller: CheckVerificationBatchReadinessController,
    result: Option[UserAnswers]
  ): Unit =
    when(
      controller.updateVerificationBatchReadiness(any[UserAnswers], eqTo(Some(scopedId)))
    ).thenReturn(Future.successful(result))

  private def scopedApplication(
    userAnswers: Option[UserAnswers],
    sessionRepository: SessionRepository,
    verificationService: VerificationService,
    readinessController: CheckVerificationBatchReadinessController = mock[CheckVerificationBatchReadinessController]
  ) =
    applicationBuilder(userAnswers = userAnswers)
      .overrides(
        bind[SessionRepository].toInstance(sessionRepository),
        bind[VerificationService].toInstance(verificationService),
        bind[CheckVerificationBatchReadinessController].toInstance(readinessController)
      )
      .build()

  private def verifyNoScopedDelete(service: VerificationService): Unit =
    verify(service, never()).deleteVerification(
      any[UserAnswers],
      any[Long],
      any[Option[String]]
    )(any[HeaderCarrier])

  "RemoveInsufficientSubcontractorNameYesNoController" - {

    "onPageLoad" - {

      "must return OK and the correct view when the subcontractor name exists in the current batch" in {

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              getRoute()
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[
                RemoveInsufficientSubcontractorNameYesNoView
              ]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(
              form,
              mode,
              subcontractorName,
              verificationResourceRef
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must populate the form when the question has previously been answered" in {

        val userAnswers =
          userAnswersWithCurrentBatch
            .set(
              RemoveInsufficientSubcontractorNameYesNoPage(
                verificationResourceRef
              ),
              true
            )
            .success
            .value

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswers)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              getRoute()
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[
                RemoveInsufficientSubcontractorNameYesNoView
              ]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(
              form.fill(true),
              mode,
              subcontractorName,
              verificationResourceRef
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must not populate the form with an answer saved for a different verification reference" in {

        val otherVerificationResourceRef =
          67890L

        val userAnswers =
          userAnswersWithCurrentBatch
            .set(
              RemoveInsufficientSubcontractorNameYesNoPage(
                otherVerificationResourceRef
              ),
              false
            )
            .success
            .value

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswers)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              getRoute()
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[
                RemoveInsufficientSubcontractorNameYesNoView
              ]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(
              form,
              mode,
              subcontractorName,
              verificationResourceRef
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must display verify.noName when the current batch is missing" in {

        val application =
          applicationBuilder(
            userAnswers = Some(emptyUserAnswers)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              getRoute()
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[
                RemoveInsufficientSubcontractorNameYesNoView
              ]

          val expectedName =
            messages(application)("verify.noName")

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(
              form,
              mode,
              expectedName,
              verificationResourceRef
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must display verify.noName when the verification reference is not present in the current batch" in {

        val unknownVerificationResourceRef =
          99999L

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              getRoute(unknownVerificationResourceRef)
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[
                RemoveInsufficientSubcontractorNameYesNoView
              ]

          val expectedName =
            messages(application)("verify.noName")

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(
              form,
              mode,
              expectedName,
              unknownVerificationResourceRef
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must display verify.noName when the default negative verification reference is used" in {

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              controllers.insufficient.routes.RemoveInsufficientSubcontractorNameYesNoController
                .onPageLoad()
                .url
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[
                RemoveInsufficientSubcontractorNameYesNoView
              ]

          val expectedName =
            messages(application)("verify.noName")

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(
              form,
              mode,
              expectedName,
              -1L
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must redirect to Journey Recovery when no user answers exist" in {

        val application =
          applicationBuilder(
            userAnswers = None
          ).build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              getRoute()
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

      "must return a Bad Request and display errors when invalid data is submitted" in {

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
            ).withFormUrlEncodedBody(
              "value" -> ""
            )

          val boundForm =
            form.bind(
              Map(
                "value" -> ""
              )
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[
                RemoveInsufficientSubcontractorNameYesNoView
              ]

          status(result) mustEqual BAD_REQUEST

          contentAsString(result) mustEqual
            view(
              boundForm,
              mode,
              subcontractorName,
              verificationResourceRef
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must use verify.noName on an invalid submission when the current batch is missing" in {

        val application =
          applicationBuilder(
            userAnswers = Some(emptyUserAnswers)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
            ).withFormUrlEncodedBody(
              "value" -> ""
            )

          val boundForm =
            form.bind(
              Map(
                "value" -> ""
              )
            )

          val result =
            route(application, request).value

          val view =
            application.injector
              .instanceOf[
                RemoveInsufficientSubcontractorNameYesNoView
              ]

          val expectedName =
            messages(application)("verify.noName")

          status(result) mustEqual BAD_REQUEST

          contentAsString(result) mustEqual
            view(
              boundForm,
              mode,
              expectedName,
              verificationResourceRef
            )(
              request,
              messages(application)
            ).toString
        }
      }

      "must redirect to the insufficient subcontractors review page without deleting when the user selects no" in {

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        when(
          mockSessionRepository.set(any[UserAnswers])
        ).thenReturn(
          Future.successful(true)
        )

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).overrides(
            bind[SessionRepository]
              .toInstance(mockSessionRepository),
            bind[VerificationService]
              .toInstance(mockVerificationService)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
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
          ).deleteVerification(
            any[UserAnswers],
            any[Long]
          )(
            any[HeaderCarrier]
          )

          val savedAnswersCaptor =
            ArgumentCaptor.forClass(
              classOf[UserAnswers]
            )

          verify(mockSessionRepository)
            .set(savedAnswersCaptor.capture())

          savedAnswersCaptor.getValue
            .get(
              RemoveInsufficientSubcontractorNameYesNoPage(
                verificationResourceRef
              )
            ) mustBe None
        }
      }

      "must remove the subcontractor from the verify and reverify selections so the remaining batch can continue" in {

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        val mockReadinessController =
          mock[CheckVerificationBatchReadinessController]

        val removedId =
          subcontractorId.toString

        val retainedSelected =
          SubcontractorViewModel(id = "20", name = "Test Trust")

        val retainedReverify =
          SelectedSubcontractors(id = "30", name = "Another Ltd")

        val userAnswers =
          userAnswersWithCurrentBatch
            .set(
              SelectSubcontractorPage,
              Set(
                SubcontractorViewModel(id = removedId, name = subcontractorName),
                retainedSelected
              )
            )
            .success
            .value
            .set(
              SelectSubcontractorsToReverifyPage,
              Set(
                SelectedSubcontractors(id = removedId, name = subcontractorName),
                retainedReverify
              )
            )
            .success
            .value

        when(
          mockSessionRepository.set(any[UserAnswers])
        ).thenReturn(
          Future.successful(true)
        )

        when(
          mockSessionRepository.get(eqTo(userAnswersId))
        ).thenReturn(
          Future.successful(Some(userAnswers))
        )

        when(
          mockVerificationService.deleteVerification(
            any[UserAnswers],
            eqTo(verificationResourceRef),
            eqTo(None)
          )(
            any[HeaderCarrier]
          )
        ).thenReturn(
          Future.successful(
            DeleteVerificationResponse(Some(1L))
          )
        )

        when(
          mockReadinessController
            .updateVerificationBatchReadiness(
              any[UserAnswers],
              eqTo(None)
            )
        ).thenReturn(
          Future.successful(Some(userAnswers))
        )

        when(
          mockVerificationService
            .refreshNewestVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )
        ).thenReturn(
          Future.successful(userAnswers)
        )

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswers)
          ).overrides(
            bind[SessionRepository]
              .toInstance(mockSessionRepository),
            bind[VerificationService]
              .toInstance(mockVerificationService),
            bind[CheckVerificationBatchReadinessController]
              .toInstance(mockReadinessController)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
            ).withFormUrlEncodedBody(
              "value" -> "true"
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          val savedAnswersCaptor =
            ArgumentCaptor.forClass(
              classOf[UserAnswers]
            )

          verify(mockSessionRepository)
            .set(savedAnswersCaptor.capture())

          savedAnswersCaptor.getValue
            .get(SelectSubcontractorPage)
            .value mustEqual Set(retainedSelected)

          savedAnswersCaptor.getValue
            .get(SelectSubcontractorsToReverifyPage)
            .value mustEqual Set(retainedReverify)
        }
      }

      "must delete the verification and return to the insufficient review page when verifications remain" in {

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        val mockReadinessController =
          mock[CheckVerificationBatchReadinessController]

        val answersAfterReadiness =
          userAnswersWithCurrentBatch

        when(
          mockSessionRepository.set(any[UserAnswers])
        ).thenReturn(
          Future.successful(true)
        )

        when(
          mockSessionRepository.get(eqTo(userAnswersId))
        ).thenReturn(
          Future.successful(
            Some(userAnswersWithCurrentBatch)
          )
        )

        when(
          mockVerificationService.deleteVerification(
            any[UserAnswers],
            eqTo(verificationResourceRef),
            eqTo(None)
          )(
            any[HeaderCarrier]
          )
        ).thenReturn(
          Future.successful(
            DeleteVerificationResponse(Some(1L))
          )
        )

        when(
          mockReadinessController
            .updateVerificationBatchReadiness(
              any[UserAnswers],
              eqTo(None)
            )
        ).thenReturn(
          Future.successful(
            Some(answersAfterReadiness)
          )
        )

        when(
          mockVerificationService
            .refreshNewestVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )
        ).thenReturn(
          Future.successful(answersAfterReadiness)
        )

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).overrides(
            bind[SessionRepository]
              .toInstance(mockSessionRepository),
            bind[VerificationService]
              .toInstance(mockVerificationService),
            bind[CheckVerificationBatchReadinessController]
              .toInstance(mockReadinessController)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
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
            .deleteVerification(
              any[UserAnswers],
              eqTo(verificationResourceRef),
              eqTo(None)
            )(
              any[HeaderCarrier]
            )

          verify(mockReadinessController)
            .updateVerificationBatchReadiness(
              any[UserAnswers],
              eqTo(None)
            )

          verify(mockVerificationService)
            .refreshNewestVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )

          val savedAnswersCaptor =
            ArgumentCaptor.forClass(
              classOf[UserAnswers]
            )

          verify(mockSessionRepository)
            .set(savedAnswersCaptor.capture())

          savedAnswersCaptor.getValue
            .get(
              RemoveInsufficientSubcontractorNameYesNoPage(
                verificationResourceRef
              )
            ) mustBe None
        }
      }

      "must redirect to Journey Recovery when verifications remain but updated session answers cannot be found" in {

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        val mockReadinessController =
          mock[CheckVerificationBatchReadinessController]

        when(
          mockSessionRepository.set(any[UserAnswers])
        ).thenReturn(
          Future.successful(true)
        )

        when(
          mockSessionRepository.get(eqTo(userAnswersId))
        ).thenReturn(
          Future.successful(None)
        )

        when(
          mockVerificationService.deleteVerification(
            any[UserAnswers],
            eqTo(verificationResourceRef),
            eqTo(None)
          )(
            any[HeaderCarrier]
          )
        ).thenReturn(
          Future.successful(
            DeleteVerificationResponse(Some(1L))
          )
        )

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).overrides(
            bind[SessionRepository]
              .toInstance(mockSessionRepository),
            bind[VerificationService]
              .toInstance(mockVerificationService),
            bind[CheckVerificationBatchReadinessController]
              .toInstance(mockReadinessController)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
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

          verify(
            mockReadinessController,
            never()
          ).updateVerificationBatchReadiness(
            any[UserAnswers],
            eqTo(None)
          )

          verify(
            mockVerificationService,
            never()
          ).refreshNewestVerificationBatch(
            any[UserAnswers],
            eqTo(None)
          )(
            any[HeaderCarrier]
          )
        }
      }

      "must redirect to Journey Recovery when the readiness update returns no answers" in {

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        val mockReadinessController =
          mock[CheckVerificationBatchReadinessController]

        when(
          mockSessionRepository.set(any[UserAnswers])
        ).thenReturn(
          Future.successful(true)
        )

        when(
          mockSessionRepository.get(eqTo(userAnswersId))
        ).thenReturn(
          Future.successful(
            Some(userAnswersWithCurrentBatch)
          )
        )

        when(
          mockVerificationService.deleteVerification(
            any[UserAnswers],
            eqTo(verificationResourceRef),
            eqTo(None)
          )(
            any[HeaderCarrier]
          )
        ).thenReturn(
          Future.successful(
            DeleteVerificationResponse(Some(1L))
          )
        )

        when(
          mockReadinessController
            .updateVerificationBatchReadiness(
              any[UserAnswers],
              eqTo(None)
            )
        ).thenReturn(
          Future.successful(None)
        )

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).overrides(
            bind[SessionRepository]
              .toInstance(mockSessionRepository),
            bind[VerificationService]
              .toInstance(mockVerificationService),
            bind[CheckVerificationBatchReadinessController]
              .toInstance(mockReadinessController)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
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

          verify(
            mockVerificationService,
            never()
          ).refreshNewestVerificationBatch(
            any[UserAnswers],
            eqTo(None)
          )(
            any[HeaderCarrier]
          )
        }
      }

      "must redirect to select subcontractors to reverify when no verifications and no unverified subcontractors remain" in {

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        val mockReadinessController =
          mock[CheckVerificationBatchReadinessController]

        val refreshedAnswers =
          emptyUserAnswers
            .set(
              UnverifiedSubcontractorsPage,
              Seq.empty[Subcontractor]
            )
            .success
            .value

        when(
          mockSessionRepository.set(any[UserAnswers])
        ).thenReturn(
          Future.successful(true)
        )

        when(
          mockVerificationService.deleteVerification(
            any[UserAnswers],
            eqTo(verificationResourceRef),
            eqTo(None)
          )(
            any[HeaderCarrier]
          )
        ).thenReturn(
          Future.successful(
            DeleteVerificationResponse(Some(0L))
          )
        )

        when(
          mockVerificationService
            .getCurrentVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )
        ).thenReturn(
          Future.successful(emptyUserAnswers)
        )

        when(
          mockVerificationService
            .refreshNewestVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )
        ).thenReturn(
          Future.successful(refreshedAnswers)
        )

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).overrides(
            bind[SessionRepository]
              .toInstance(mockSessionRepository),
            bind[VerificationService]
              .toInstance(mockVerificationService),
            bind[CheckVerificationBatchReadinessController]
              .toInstance(mockReadinessController)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
            ).withFormUrlEncodedBody(
              "value" -> "true"
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            controllers.verify.routes.SelectSubcontractorsToReverifyController
              .onPageLoad(NormalMode)
              .url

          verify(
            mockReadinessController,
            never()
          ).updateVerificationBatchReadiness(
            any[UserAnswers],
            eqTo(None)
          )

          verify(mockVerificationService)
            .getCurrentVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )

          verify(mockVerificationService)
            .refreshNewestVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )
        }
      }

      "must redirect to select subcontractor when no verifications remain and unverified subcontractors exist" in {

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        val mockReadinessController =
          mock[CheckVerificationBatchReadinessController]

        val refreshedAnswers =
          emptyUserAnswers
            .set(
              UnverifiedSubcontractorsPage,
              Seq(unverifiedSubcontractor)
            )
            .success
            .value

        when(
          mockSessionRepository.set(any[UserAnswers])
        ).thenReturn(
          Future.successful(true)
        )

        when(
          mockVerificationService.deleteVerification(
            any[UserAnswers],
            eqTo(verificationResourceRef),
            eqTo(None)
          )(
            any[HeaderCarrier]
          )
        ).thenReturn(
          Future.successful(
            DeleteVerificationResponse(Some(0L))
          )
        )

        when(
          mockVerificationService
            .getCurrentVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )
        ).thenReturn(
          Future.successful(emptyUserAnswers)
        )

        when(
          mockVerificationService
            .refreshNewestVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )
        ).thenReturn(
          Future.successful(refreshedAnswers)
        )

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).overrides(
            bind[SessionRepository]
              .toInstance(mockSessionRepository),
            bind[VerificationService]
              .toInstance(mockVerificationService),
            bind[CheckVerificationBatchReadinessController]
              .toInstance(mockReadinessController)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
            ).withFormUrlEncodedBody(
              "value" -> "true"
            )

          val result =
            route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            controllers.verify.routes.SelectSubcontractorController
              .onPageLoad(NormalMode)
              .url

          verify(
            mockReadinessController,
            never()
          ).updateVerificationBatchReadiness(
            any[UserAnswers],
            eqTo(None)
          )

          verify(mockVerificationService)
            .getCurrentVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )

          verify(mockVerificationService)
            .refreshNewestVerificationBatch(
              any[UserAnswers],
              eqTo(None)
            )(
              any[HeaderCarrier]
            )
        }
      }

      "must redirect to Journey Recovery when the delete response does not contain a verification count" in {

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        val mockReadinessController =
          mock[CheckVerificationBatchReadinessController]

        when(
          mockSessionRepository.set(any[UserAnswers])
        ).thenReturn(
          Future.successful(true)
        )

        when(
          mockVerificationService.deleteVerification(
            any[UserAnswers],
            eqTo(verificationResourceRef),
            eqTo(None)
          )(
            any[HeaderCarrier]
          )
        ).thenReturn(
          Future.successful(
            DeleteVerificationResponse(None)
          )
        )

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).overrides(
            bind[SessionRepository]
              .toInstance(mockSessionRepository),
            bind[VerificationService]
              .toInstance(mockVerificationService),
            bind[CheckVerificationBatchReadinessController]
              .toInstance(mockReadinessController)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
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

          verify(
            mockReadinessController,
            never()
          ).updateVerificationBatchReadiness(
            any[UserAnswers],
            eqTo(None)
          )

          verify(
            mockVerificationService,
            never()
          ).getCurrentVerificationBatch(
            any[UserAnswers],
            eqTo(None)
          )(
            any[HeaderCarrier]
          )

          verify(
            mockVerificationService,
            never()
          ).refreshNewestVerificationBatch(
            any[UserAnswers],
            eqTo(None)
          )(
            any[HeaderCarrier]
          )
        }
      }

      "must redirect to Journey Recovery when a negative verification reference is submitted" in {

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        when(
          mockSessionRepository.set(any[UserAnswers])
        ).thenReturn(
          Future.successful(true)
        )

        val application =
          applicationBuilder(
            userAnswers = Some(emptyUserAnswers)
          ).overrides(
            bind[SessionRepository]
              .toInstance(mockSessionRepository),
            bind[VerificationService]
              .toInstance(mockVerificationService)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute(-1L)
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

          verify(
            mockVerificationService,
            never()
          ).deleteVerification(
            any[UserAnswers],
            any[Long]
          )(
            any[HeaderCarrier]
          )
        }
      }

      "must redirect to Journey Recovery when deleting the verification fails" in {

        val mockSessionRepository =
          mock[SessionRepository]

        val mockVerificationService =
          mock[VerificationService]

        when(
          mockSessionRepository.set(any[UserAnswers])
        ).thenReturn(
          Future.successful(true)
        )

        when(
          mockVerificationService.deleteVerification(
            any[UserAnswers],
            eqTo(verificationResourceRef),
            eqTo(None)
          )(any[HeaderCarrier])
        ).thenReturn(
          Future.failed(new RuntimeException("Delete failed"))
        )

        val application =
          applicationBuilder(
            userAnswers = Some(userAnswersWithCurrentBatch)
          ).overrides(
            bind[SessionRepository]
              .toInstance(mockSessionRepository),
            bind[VerificationService]
              .toInstance(mockVerificationService)
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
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

      "must redirect to Journey Recovery when no user answers exist" in {

        val application =
          applicationBuilder(
            userAnswers = None
          ).build()

        running(application) {

          val request =
            FakeRequest(
              POST,
              postRoute()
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
    }

    "onPageLoadWithId" - {

      "must return OK and the correct view when the subcontractor name exists in the scoped current batch" in {

        val application =
          applicationBuilder(userAnswers = Some(scopedAnswersWithCurrentBatch)).build()

        running(application) {

          val request = FakeRequest(GET, scopedGetRoute())
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[RemoveInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form, mode, subcontractorName, verificationResourceRef, scopedFormAction())(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must populate the form when the scoped question has previously been answered" in {

        val userAnswers =
          scopedAnswersWithCurrentBatch
            .set(scopedAnswerPage, true)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {

          val request = FakeRequest(GET, scopedGetRoute())
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[RemoveInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form.fill(true), mode, subcontractorName, verificationResourceRef, scopedFormAction())(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must not populate the form from the legacy answer" in {

        val userAnswers =
          scopedAnswersWithCurrentBatch
            .set(legacyAnswerPage, true)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {

          val request = FakeRequest(GET, scopedGetRoute())
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[RemoveInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form, mode, subcontractorName, verificationResourceRef, scopedFormAction())(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must not populate the form with a scoped answer saved for a different verification reference" in {

        val otherVerificationResourceRef = 67890L

        val userAnswers =
          scopedAnswersWithCurrentBatch
            .set(RemoveInsufficientSubcontractorNameYesNoForFlowPage(scopedId, otherVerificationResourceRef), false)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {

          val request = FakeRequest(GET, scopedGetRoute())
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[RemoveInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form, mode, subcontractorName, verificationResourceRef, scopedFormAction())(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must display verify.noName when the scoped current batch is missing" in {

        val application =
          applicationBuilder(userAnswers = Some(answersWithVerifyCisId)).build()

        running(application) {

          val request = FakeRequest(GET, scopedGetRoute())
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[RemoveInsufficientSubcontractorNameYesNoView]

          val expectedName = messages(application)("verify.noName")

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form, mode, expectedName, verificationResourceRef, scopedFormAction())(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must display verify.noName when only the legacy current batch is present" in {

        val userAnswers =
          answersWithVerifyCisId
            .set(CurrentVerificationBatchResponsePage, currentBatchResponse)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {

          val request = FakeRequest(GET, scopedGetRoute())
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[RemoveInsufficientSubcontractorNameYesNoView]

          val expectedName = messages(application)("verify.noName")

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form, mode, expectedName, verificationResourceRef, scopedFormAction())(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must display verify.noName when the verification reference is not present in the scoped current batch" in {

        val unknownVerificationResourceRef = 99999L

        val application =
          applicationBuilder(userAnswers = Some(scopedAnswersWithCurrentBatch)).build()

        running(application) {

          val request = FakeRequest(GET, scopedGetRoute(unknownVerificationResourceRef))
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[RemoveInsufficientSubcontractorNameYesNoView]

          val expectedName = messages(application)("verify.noName")

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(
              form,
              mode,
              expectedName,
              unknownVerificationResourceRef,
              scopedFormAction(unknownVerificationResourceRef)
            )(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must display verify.noName when the default negative verification reference is used" in {

        val application =
          applicationBuilder(userAnswers = Some(scopedAnswersWithCurrentBatch)).build()

        running(application) {

          val request =
            FakeRequest(
              GET,
              controllers.insufficient.routes.RemoveInsufficientSubcontractorNameYesNoController
                .onPageLoadWithId(flowId)
                .url
            )
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[RemoveInsufficientSubcontractorNameYesNoView]

          val expectedName = messages(application)("verify.noName")

          status(result) mustEqual OK

          contentAsString(result) mustEqual
            view(form, mode, expectedName, -1L, scopedFormAction(-1L))(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must redirect to Journey Recovery when no user answers exist" in {

        val application =
          applicationBuilder(userAnswers = None).build()

        running(application) {

          val result = route(application, FakeRequest(GET, scopedGetRoute())).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery when the verify cisId is missing for the flow id" in {

        val userAnswers =
          emptyUserAnswers
            .set(CurrentVerificationBatchResponsePage(scopedId), currentBatchResponse)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {

          val result = route(application, FakeRequest(GET, scopedGetRoute())).value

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
            .set(CurrentVerificationBatchResponsePage(scopedId), currentBatchResponse)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {

          val result = route(application, FakeRequest(GET, scopedGetRoute())).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }
    }

    "onSubmitWithId" - {

      "must return a Bad Request and display errors when invalid data is submitted" in {

        val application =
          applicationBuilder(userAnswers = Some(scopedAnswersWithCurrentBatch)).build()

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "")

          val boundForm = form.bind(Map("value" -> ""))

          val result = route(application, request).value
          val view   = application.injector.instanceOf[RemoveInsufficientSubcontractorNameYesNoView]

          status(result) mustEqual BAD_REQUEST

          contentAsString(result) mustEqual
            view(boundForm, mode, subcontractorName, verificationResourceRef, scopedFormAction())(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must use verify.noName on an invalid submission when the scoped current batch is missing" in {

        val application =
          applicationBuilder(userAnswers = Some(answersWithVerifyCisId)).build()

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "")

          val boundForm = form.bind(Map("value" -> ""))

          val result = route(application, request).value
          val view   = application.injector.instanceOf[RemoveInsufficientSubcontractorNameYesNoView]

          val expectedName = messages(application)("verify.noName")

          status(result) mustEqual BAD_REQUEST

          contentAsString(result) mustEqual
            view(boundForm, mode, expectedName, verificationResourceRef, scopedFormAction())(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }

      "must redirect to the scoped insufficient subcontractors review page without deleting when the user selects no" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]
        val savedAnswersCaptor      = ArgumentCaptor.forClass(classOf[UserAnswers])

        when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))

        val application =
          scopedApplication(Some(scopedAnswersWithCurrentBatch), mockSessionRepository, mockVerificationService)

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "false")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual reviewScopedRoute

          verifyNoScopedDelete(mockVerificationService)

          savedAnswersCaptor.getValue.get(scopedAnswerPage) mustBe None
          savedAnswersCaptor.getValue.get(legacyAnswerPage) mustBe None
        }
      }

      "must remove the subcontractor from the scoped selections only so the remaining batch can continue" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]
        val mockReadinessController = mock[CheckVerificationBatchReadinessController]
        val savedAnswersCaptor      = ArgumentCaptor.forClass(classOf[UserAnswers])

        val removedId = subcontractorId.toString

        val removedSelected  = SubcontractorViewModel(id = removedId, name = subcontractorName)
        val retainedSelected = SubcontractorViewModel(id = "20", name = "Test Trust")
        val removedReverify  = SelectedSubcontractors(id = removedId, name = subcontractorName)
        val retainedReverify = SelectedSubcontractors(id = "30", name = "Another Ltd")

        val userAnswers =
          scopedAnswersWithCurrentBatch
            .set(SelectSubcontractorPage(scopedId), Set(removedSelected, retainedSelected))
            .success
            .value
            .set(SelectSubcontractorsToReverifyPage(scopedId), Set(removedReverify, retainedReverify))
            .success
            .value
            .set(SelectSubcontractorPage, Set(removedSelected, retainedSelected))
            .success
            .value
            .set(SelectSubcontractorsToReverifyPage, Set(removedReverify, retainedReverify))
            .success
            .value

        when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))
        stubSessionGet(mockSessionRepository, Some(userAnswers))
        stubScopedDelete(mockVerificationService, Some(1L))
        stubScopedReadiness(mockReadinessController, Some(userAnswers))
        stubScopedRefresh(mockVerificationService, userAnswers)

        val application =
          scopedApplication(Some(userAnswers), mockSessionRepository, mockVerificationService, mockReadinessController)

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER

          val savedAnswers = savedAnswersCaptor.getValue

          savedAnswers.get(SelectSubcontractorPage(scopedId)).value mustEqual Set(retainedSelected)
          savedAnswers.get(SelectSubcontractorsToReverifyPage(scopedId)).value mustEqual Set(retainedReverify)

          savedAnswers.get(SelectSubcontractorPage).value mustEqual Set(removedSelected, retainedSelected)
          savedAnswers.get(SelectSubcontractorsToReverifyPage).value mustEqual Set(removedReverify, retainedReverify)
        }
      }

      "must delete the verification using the scoped overloads and return to the scoped review page when verifications remain" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]
        val mockReadinessController = mock[CheckVerificationBatchReadinessController]
        val savedAnswersCaptor      = ArgumentCaptor.forClass(classOf[UserAnswers])

        val userAnswers = scopedAnswersWithCurrentBatch

        when(mockSessionRepository.set(savedAnswersCaptor.capture())).thenReturn(Future.successful(true))
        stubSessionGet(mockSessionRepository, Some(userAnswers))
        stubScopedDelete(mockVerificationService, Some(1L))
        stubScopedReadiness(mockReadinessController, Some(userAnswers))
        stubScopedRefresh(mockVerificationService, userAnswers)

        val application =
          scopedApplication(Some(userAnswers), mockSessionRepository, mockVerificationService, mockReadinessController)

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual reviewScopedRoute

          verify(mockVerificationService).deleteVerification(
            any[UserAnswers],
            eqTo(verificationResourceRef),
            eqTo(Some(scopedId))
          )(any[HeaderCarrier])

          verify(mockReadinessController).updateVerificationBatchReadiness(
            any[UserAnswers],
            eqTo(Some(scopedId))
          )

          verify(mockVerificationService).refreshNewestVerificationBatch(
            any[UserAnswers],
            eqTo(Some(scopedId))
          )(any[HeaderCarrier])

          savedAnswersCaptor.getValue.get(scopedAnswerPage) mustBe None
          savedAnswersCaptor.getValue.get(legacyAnswerPage) mustBe None
        }
      }

      "must redirect to Journey Recovery when verifications remain but updated session answers cannot be found" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]
        val mockReadinessController = mock[CheckVerificationBatchReadinessController]

        stubSessionSet(mockSessionRepository)
        stubSessionGet(mockSessionRepository, None)
        stubScopedDelete(mockVerificationService, Some(1L))

        val application =
          scopedApplication(
            Some(scopedAnswersWithCurrentBatch),
            mockSessionRepository,
            mockVerificationService,
            mockReadinessController
          )

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute

          verify(mockReadinessController, never()).updateVerificationBatchReadiness(
            any[UserAnswers],
            any[Option[String]]
          )

          verify(mockVerificationService, never()).refreshNewestVerificationBatch(
            any[UserAnswers],
            any[Option[String]]
          )(any[HeaderCarrier])
        }
      }

      "must redirect to Journey Recovery when the scoped readiness update returns no answers" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]
        val mockReadinessController = mock[CheckVerificationBatchReadinessController]

        stubSessionSet(mockSessionRepository)
        stubSessionGet(mockSessionRepository, Some(scopedAnswersWithCurrentBatch))
        stubScopedDelete(mockVerificationService, Some(1L))
        stubScopedReadiness(mockReadinessController, None)

        val application =
          scopedApplication(
            Some(scopedAnswersWithCurrentBatch),
            mockSessionRepository,
            mockVerificationService,
            mockReadinessController
          )

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute

          verify(mockVerificationService, never()).refreshNewestVerificationBatch(
            any[UserAnswers],
            any[Option[String]]
          )(any[HeaderCarrier])
        }
      }

      "must redirect to scoped select subcontractors to reverify when no verifications and no scoped unverified subcontractors remain" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]
        val mockReadinessController = mock[CheckVerificationBatchReadinessController]

        val refreshedAnswers =
          emptyUserAnswers
            .set(UnverifiedSubcontractorsPage(scopedId), Seq.empty[Subcontractor])
            .success
            .value

        stubSessionSet(mockSessionRepository)
        stubScopedDelete(mockVerificationService, Some(0L))
        stubScopedGetCurrent(mockVerificationService, emptyUserAnswers)
        stubScopedRefresh(mockVerificationService, refreshedAnswers)

        val application =
          scopedApplication(
            Some(scopedAnswersWithCurrentBatch),
            mockSessionRepository,
            mockVerificationService,
            mockReadinessController
          )

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            controllers.verify.routes.SelectSubcontractorsToReverifyController
              .onPageLoadWithId(flowId, NormalMode)
              .url

          verify(mockReadinessController, never()).updateVerificationBatchReadiness(
            any[UserAnswers],
            any[Option[String]]
          )

          verify(mockVerificationService).getCurrentVerificationBatch(
            any[UserAnswers],
            eqTo(Some(scopedId))
          )(any[HeaderCarrier])

          verify(mockVerificationService).refreshNewestVerificationBatch(
            any[UserAnswers],
            eqTo(Some(scopedId))
          )(any[HeaderCarrier])
        }
      }

      "must redirect to scoped select subcontractor when no verifications remain and scoped unverified subcontractors exist" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]
        val mockReadinessController = mock[CheckVerificationBatchReadinessController]

        val refreshedAnswers =
          emptyUserAnswers
            .set(UnverifiedSubcontractorsPage(scopedId), Seq(unverifiedSubcontractor))
            .success
            .value

        stubSessionSet(mockSessionRepository)
        stubScopedDelete(mockVerificationService, Some(0L))
        stubScopedGetCurrent(mockVerificationService, emptyUserAnswers)
        stubScopedRefresh(mockVerificationService, refreshedAnswers)

        val application =
          scopedApplication(
            Some(scopedAnswersWithCurrentBatch),
            mockSessionRepository,
            mockVerificationService,
            mockReadinessController
          )

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            controllers.verify.routes.SelectSubcontractorController
              .onPageLoadWithId(flowId, NormalMode)
              .url
        }
      }

      "must not treat legacy unverified subcontractors as scoped ones when no verifications remain" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]
        val mockReadinessController = mock[CheckVerificationBatchReadinessController]

        val refreshedAnswers =
          emptyUserAnswers
            .set(UnverifiedSubcontractorsPage, Seq(unverifiedSubcontractor))
            .success
            .value
            .set(UnverifiedSubcontractorsPage(scopedId), Seq.empty[Subcontractor])
            .success
            .value

        stubSessionSet(mockSessionRepository)
        stubScopedDelete(mockVerificationService, Some(0L))
        stubScopedGetCurrent(mockVerificationService, emptyUserAnswers)
        stubScopedRefresh(mockVerificationService, refreshedAnswers)

        val application =
          scopedApplication(
            Some(scopedAnswersWithCurrentBatch),
            mockSessionRepository,
            mockVerificationService,
            mockReadinessController
          )

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            controllers.verify.routes.SelectSubcontractorsToReverifyController
              .onPageLoadWithId(flowId, NormalMode)
              .url
        }
      }

      "must redirect to Journey Recovery when the delete response does not contain a verification count" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]
        val mockReadinessController = mock[CheckVerificationBatchReadinessController]

        stubSessionSet(mockSessionRepository)
        stubScopedDelete(mockVerificationService, None)

        val application =
          scopedApplication(
            Some(scopedAnswersWithCurrentBatch),
            mockSessionRepository,
            mockVerificationService,
            mockReadinessController
          )

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute

          verify(mockReadinessController, never()).updateVerificationBatchReadiness(
            any[UserAnswers],
            any[Option[String]]
          )

          verify(mockVerificationService, never()).getCurrentVerificationBatch(
            any[UserAnswers],
            any[Option[String]]
          )(any[HeaderCarrier])

          verify(mockVerificationService, never()).refreshNewestVerificationBatch(
            any[UserAnswers],
            any[Option[String]]
          )(any[HeaderCarrier])
        }
      }

      "must redirect to Journey Recovery when a negative verification reference is submitted" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]

        stubSessionSet(mockSessionRepository)

        val application =
          scopedApplication(Some(answersWithVerifyCisId), mockSessionRepository, mockVerificationService)

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute(-1L))
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute

          verifyNoScopedDelete(mockVerificationService)
        }
      }

      "must redirect to Journey Recovery when deleting the verification fails" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]

        stubSessionSet(mockSessionRepository)

        when(
          mockVerificationService.deleteVerification(
            any[UserAnswers],
            eqTo(verificationResourceRef),
            eqTo(Some(scopedId))
          )(any[HeaderCarrier])
        ).thenReturn(
          Future.failed(new RuntimeException("Delete failed"))
        )

        val application =
          scopedApplication(Some(scopedAnswersWithCurrentBatch), mockSessionRepository, mockVerificationService)

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery when no user answers exist" in {

        val application =
          applicationBuilder(userAnswers = None).build()

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute
        }
      }

      "must redirect to Journey Recovery and not delete when the verify cisId is missing for the flow id" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]

        stubSessionSet(mockSessionRepository)

        val userAnswers =
          emptyUserAnswers
            .set(CurrentVerificationBatchResponsePage(scopedId), currentBatchResponse)
            .success
            .value

        val application =
          scopedApplication(Some(userAnswers), mockSessionRepository, mockVerificationService)

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute

          verifyNoScopedDelete(mockVerificationService)
          verify(mockSessionRepository, never()).set(any[UserAnswers])
        }
      }

      "must redirect to Journey Recovery and not delete when only the add journey cisId is present for the flow id" in {

        val mockSessionRepository   = mock[SessionRepository]
        val mockVerificationService = mock[VerificationService]

        stubSessionSet(mockSessionRepository)

        val userAnswers =
          emptyUserAnswers
            .set(CisIdQuery(scopedId, JourneyNamespace.AddSubcontractor), cisId)
            .success
            .value
            .set(CurrentVerificationBatchResponsePage(scopedId), currentBatchResponse)
            .success
            .value

        val application =
          scopedApplication(Some(userAnswers), mockSessionRepository, mockVerificationService)

        running(application) {

          val request =
            FakeRequest(POST, scopedPostRoute())
              .withFormUrlEncodedBody("value" -> "true")

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual recoveryRoute

          verifyNoScopedDelete(mockVerificationService)
          verify(mockSessionRepository, never()).set(any[UserAnswers])
        }
      }
    }
  }
}
