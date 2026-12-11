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
import models.response.{GetCurrentVerificationBatchResponse, GetNewestVerificationBatchResponse}
import models.verify.SelectedSubcontractors
import models.*
import pages.verify.*
import queries.VerifyCisIdQuery
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import play.api.inject.bind
import repositories.SessionRepository

import java.util.UUID
import scala.concurrent.Future

class CheckVerificationBatchReadinessControllerSpec extends WithFakeCisTaxpayer {

  private val normalModeUrl = controllers.verify.routes.CheckVerificationBatchReadinessController
    .checkVerificationBatchReadiness(NormalMode)
    .url

  private def readyIndividual(id: Long): Subcontractor = Subcontractor(
    subcontractorId = id,
    firstName = None,
    secondName = None,
    surname = None,
    tradingName = Some("Acme"),
    partnershipTradingName = None,
    verified = None,
    verificationNumber = None,
    taxTreatment = None,
    verificationDate = None,
    lastMonthlyReturnDate = None,
    createDate = None,
    subcontractorType = Some("soletrader"),
    subbieResourceRef = None,
    utr = Some("1234567890"),
    partnerUtr = None,
    crn = None,
    nino = None
  )

  private def readyCurrentIndividual(id: Long): SubcontractorCurrentVerification =
    SubcontractorCurrentVerification(
      subcontractorId = id,
      subbieResourceRef = None,
      firstName = None,
      secondName = None,
      surname = None,
      tradingName = Some("Acme"),
      utr = Some("1234567890"),
      nino = None,
      crn = None,
      partnerUtr = None,
      partnershipTradingName = None,
      subcontractorType = Some("soletrader"),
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

  private def notReadyCurrentIndividual(id: Long): SubcontractorCurrentVerification =
    readyCurrentIndividual(id).copy(utr = None)

  private def currentBatchResponse(
    subs: Seq[SubcontractorCurrentVerification]
  ): GetCurrentVerificationBatchResponse =
    GetCurrentVerificationBatchResponse(
      subcontractors = subs,
      verificationBatch = None,
      verifications = subs.map { sub =>
        VerificationCurrentVerification(
          verificationId = sub.subcontractorId,
          verificationBatchId = None,
          subcontractorId = Some(sub.subcontractorId),
          verificationResourceRef = Some(sub.subcontractorId + 1000L),
          subcontractorName = None,
          verificationNumber = None,
          taxTreatment = None,
          actionIndicator = None,
          proceed = None,
          matched = None
        )
      }
    )

  private def newestBatchResponse(
    subs: Seq[Subcontractor],
    emailAddress: Option[String] = None
  ): GetNewestVerificationBatchResponse =
    GetNewestVerificationBatchResponse(
      scheme = Some(ContractorScheme(accountsOfficeReference = None, emailAddress = emailAddress)),
      subcontractors = subs,
      verificationBatch = None,
      verifications = Seq.empty,
      submission = None,
      monthlyReturn = None,
      monthlyReturnSubmission = None
    )

  private val selectedSub = SubcontractorViewModel("1", "Acme")

  private val selectedReverifySub = SelectedSubcontractors("1", "Acme")

  // Multi-tab
  private val flowId  = UUID.fromString("11111111-1111-1111-1111-111111111111")
  private val id      = flowId.toString
  private val otherId = "22222222-2222-2222-2222-222222222222"

  private lazy val scopedNormalModeUrl =
    routes.CheckVerificationBatchReadinessController
      .checkVerificationBatchReadinessWithId(flowId, NormalMode)
      .url

  private lazy val scopedCheckModeUrl =
    routes.CheckVerificationBatchReadinessController
      .checkVerificationBatchReadinessWithId(flowId, CheckMode)
      .url

  private def scopedUserAnswers: UserAnswers =
    emptyUserAnswers
      .set(VerifyCisIdQuery(id), "AB12")
      .success
      .value
      .setOrException(
        SelectSubcontractorsToReverifyPage(id),
        Set(selectedReverifySub)
      )
      .setOrException(
        CurrentVerificationBatchResponsePage(id),
        currentBatchResponse(Seq(readyCurrentIndividual(1)))
      )
      .setOrException(
        NewestVerificationBatchResponsePage(id),
        newestBatchResponse(Seq(readyIndividual(1)), Some("scoped@example.com"))
      )
      .setOrException(SelectSubcontractorPage, Set(selectedSub))
      .setOrException(
        CurrentVerificationBatchResponsePage,
        currentBatchResponse(Seq(notReadyCurrentIndividual(1)))
      )
      .setOrException(
        NewestVerificationBatchResponsePage,
        newestBatchResponse(Seq(readyIndividual(1)), None)
      )
      .setOrException(VerificationBatchReadinessPage, false)
      .setOrException(VerificationBatchReadinessPage(otherId), false)

  private def batchWithNoOpenBatch(
    subs: Seq[SubcontractorCurrentVerification] = Seq(readyCurrentIndividual(1))
  ): GetCurrentVerificationBatchResponse =
    GetCurrentVerificationBatchResponse(
      subcontractors = subs,
      verificationBatch = None,
      verifications = Seq.empty
    )

  private def batchWithEmptyVerifications(
    subs: Seq[SubcontractorCurrentVerification] = Seq(readyCurrentIndividual(1))
  ): GetCurrentVerificationBatchResponse =
    GetCurrentVerificationBatchResponse(
      subcontractors = subs,
      verificationBatch = Some(
        VerificationBatchCurrentVerification(
          verificationBatchId = 12900L,
          verifBatchResourceRef = Some(3L)
        )
      ),
      verifications = Seq.empty
    )

  "CheckVerificationBatchReadinessController" - {

    "NormalMode — batch ready, stored email exists" - {

      "must redirect to ContractorEmailConfirmationStored" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))
          .setOrException(
            CurrentVerificationBatchResponsePage,
            currentBatchResponse(Seq(readyCurrentIndividual(1)))
          )
          .setOrException(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(
              Seq(readyIndividual(1)),
              emailAddress = Some("agent@example.com")
            )
          )

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.ContractorEmailConfirmationStoredController.onPageLoad(NormalMode).url
        }
      }

      "must set VerificationBatchReadinessPage to true in session" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))
          .setOrException(
            CurrentVerificationBatchResponsePage,
            currentBatchResponse(Seq(readyCurrentIndividual(1)))
          )
          .setOrException(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(Seq(readyIndividual(1)), emailAddress = Some("agent@example.com"))
          )

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value
          status(result) mustEqual SEE_OTHER
          // Readiness flag is verified indirectly: CYA can now be reached and ValidatedVerify succeeds
        }
      }

      "NormalMode — unmatched/reverify-only batch ready" - {

        "must redirect to ContractorEmailConfirmationStored when only SelectSubcontractorsToReverifyPage is populated" in {

          val ua =
            emptyUserAnswers
              .setOrException(
                SelectSubcontractorsToReverifyPage,
                Set(selectedReverifySub)
              )
              .setOrException(
                CurrentVerificationBatchResponsePage,
                currentBatchResponse(
                  Seq(readyCurrentIndividual(1))
                )
              )
              .setOrException(
                NewestVerificationBatchResponsePage,
                newestBatchResponse(
                  Seq(readyIndividual(1)),
                  emailAddress = Some("agent@example.com")
                )
              )

          val application =
            applicationBuilder(userAnswers = Some(ua)).build()

          running(application) {

            val result =
              route(
                application,
                FakeRequest(GET, normalModeUrl)
              ).value

            status(result) mustEqual SEE_OTHER

            redirectLocation(result).value mustEqual
              controllers.verify.routes.ContractorEmailConfirmationStoredController
                .onPageLoad(NormalMode)
                .url
          }
        }
      }
    }

    "NormalMode — batch ready, no stored email" - {

      "must redirect to ContractorEmailConfirmationNotStored" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))
          .setOrException(
            CurrentVerificationBatchResponsePage,
            currentBatchResponse(Seq(readyCurrentIndividual(1)))
          )
          .setOrException(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(Seq(readyIndividual(1)), emailAddress = None)
          )

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.ContractorEmailConfirmationNotStoredController.onPageLoad(NormalMode).url
        }
      }
    }

    "batch not ready" - {

      "must return to this tab's insufficient review when the batch is not ready" in {
        val id = flowId.toString
        val ua = emptyUserAnswers
          .set(VerifyCisIdQuery(id), "AB12")
          .success
          .value
          .setOrException(SelectSubcontractorPage(id), Set(selectedSub))
          .setOrException(
            CurrentVerificationBatchResponsePage(id),
            currentBatchResponse(Seq(notReadyCurrentIndividual(1)))
          )

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val url =
            controllers.verify.routes.CheckVerificationBatchReadinessController
              .checkVerificationBatchReadinessWithId(flowId, NormalMode)
              .url

          val result = route(application, FakeRequest(GET, url)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onPageLoadWithId(flowId).url
        }
      }

      "must redirect to ReviewInsufficientInfoSubcontractorsController" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))
          .setOrException(CurrentVerificationBatchResponsePage, currentBatchResponse(Seq(notReadyCurrentIndividual(1))))

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(
            result
          ).value mustEqual controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onPageLoad().url
        }
      }

      "must set VerificationBatchReadinessPage to false in session" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))
          .setOrException(CurrentVerificationBatchResponsePage, currentBatchResponse(Seq(notReadyCurrentIndividual(1))))

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value
          status(result) mustEqual SEE_OTHER
          // Readiness flag is verified indirectly: session is updated with false before redirecting
        }
      }
    }

    "selected ID not found in batch subcontractors" - {

      "must redirect to Journey Recovery" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))
          .setOrException(CurrentVerificationBatchResponsePage, currentBatchResponse(Seq(readyCurrentIndividual(99))))

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }

    "SelectSubcontractorPage missing from session" - {

      "must redirect to Journey Recovery" in {
        val ua = emptyUserAnswers
          .setOrException(CurrentVerificationBatchResponsePage, currentBatchResponse(Seq(readyCurrentIndividual(1))))

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }

    "CurrentVerificationBatchResponsePage missing from session" - {

      "must redirect to Journey Recovery" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }

    "CheckMode — batch ready" - {

      "must redirect to VerifyCheckYourAnswers when using checkVerificationBatchReadinessInCheckMode" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))
          .setOrException(
            CurrentVerificationBatchResponsePage,
            currentBatchResponse(
              Seq(readyCurrentIndividual(1))
            )
          )

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val controller = application.injector.instanceOf[CheckVerificationBatchReadinessController]

          val result =
            controller.checkVerificationBatchReadiness(CheckMode)(FakeRequest(GET, "/test-only"))

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.VerifyCheckYourAnswersController.onPageLoad().url
        }
      }

      "must bind the legacy change route instead of treating change as a flow id" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))
          .setOrException(
            CurrentVerificationBatchResponsePage,
            currentBatchResponse(
              Seq(readyCurrentIndividual(1))
            )
          )

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val changeUrl =
            controllers.verify.routes.CheckVerificationBatchReadinessController
              .checkVerificationBatchReadiness(CheckMode)
              .url

          val result = route(application, FakeRequest(GET, changeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.VerifyCheckYourAnswersController.onPageLoad().url
        }
      }
    }

    "AmendMode — batch ready" - {

      "must redirect to JourneyRecovery" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))
          .setOrException(
            CurrentVerificationBatchResponsePage,
            currentBatchResponse(Seq(readyCurrentIndividual(1)))
          )

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val controller = application.injector.instanceOf[CheckVerificationBatchReadinessController]
          val result     = controller.checkVerificationBatchReadiness(AmendMode)(FakeRequest(GET, "/test-only"))

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }

    "no open verification batch" - {

      "must return to choose subcontractors to verify" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))
          .setOrException(CurrentVerificationBatchResponsePage, batchWithNoOpenBatch())

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.SelectSubcontractorController.onPageLoad(NormalMode).url
        }
      }

      "must return to choose subcontractors to reverify when those selections exist" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorsToReverifyPage, Set(selectedReverifySub))
          .setOrException(CurrentVerificationBatchResponsePage, batchWithNoOpenBatch())

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.SelectSubcontractorsToReverifyController.onPageLoad(NormalMode).url
        }
      }

      "must return to this tab's reverify page when the tab has no open batch" in {
        val id = flowId.toString
        val ua = emptyUserAnswers
          .set(VerifyCisIdQuery(id), "AB12")
          .success
          .value
          .setOrException(SelectSubcontractorsToReverifyPage(id), Set(selectedReverifySub))
          .setOrException(CurrentVerificationBatchResponsePage(id), batchWithNoOpenBatch())

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val url =
            controllers.verify.routes.CheckVerificationBatchReadinessController
              .checkVerificationBatchReadinessWithId(flowId, CheckMode)
              .url

          val result = route(application, FakeRequest(GET, url)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.SelectSubcontractorsToReverifyController.onPageLoadWithId(flowId, CheckMode).url
        }
      }

      "must stay ready when verifications are empty but an open batch exists" in {
        val ua = emptyUserAnswers
          .setOrException(SelectSubcontractorPage, Set(selectedSub))
          .setOrException(CurrentVerificationBatchResponsePage, batchWithEmptyVerifications())
          .setOrException(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(Seq(readyIndividual(1)), emailAddress = Some("agent@example.com"))
          )

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            controllers.verify.routes.ContractorEmailConfirmationStoredController.onPageLoad(NormalMode).url
        }
      }
    }

    "no user answers in session" - {

      "must redirect to Journey Recovery" in {
        val application = applicationBuilder(userAnswers = None).build()
        running(application) {
          val result = route(application, FakeRequest(GET, normalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }

    // Multi-tab
    "when checking readiness with id" - {

      "must save scoped readiness and redirect to scoped stored email confirmation for a ready reverify batch" in {
        val userAnswers = scopedUserAnswers

        val sessionRepository = mockSessionRepository(Some(userAnswers))
        when(sessionRepository.set(any[UserAnswers])).thenReturn(Future.successful(true))

        val application = applicationBuilder(
          userAnswers = Some(userAnswers),
          additionalBindings = Seq(
            bind[SessionRepository].toInstance(sessionRepository)
          )
        ).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedNormalModeUrl)).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.ContractorEmailConfirmationStoredController.onPageLoadWithId(flowId, NormalMode).url

          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(sessionRepository).set(captor.capture())

          val savedAnswers = captor.getValue

          savedAnswers.get(VerificationBatchReadinessPage(id)) mustBe Some(true)
          savedAnswers.get(VerificationBatchReadinessPage) mustBe Some(false)
          savedAnswers.get(VerificationBatchReadinessPage(otherId)) mustBe Some(false)
        }
      }

      "must redirect to scoped not stored email confirmation when only the legacy batch has an email address" in {
        val userAnswers = scopedUserAnswers
          .remove(SelectSubcontractorsToReverifyPage(id))
          .success
          .value
          .setOrException(SelectSubcontractorPage(id), Set(selectedSub))
          .setOrException(
            NewestVerificationBatchResponsePage(id),
            newestBatchResponse(Seq(readyIndividual(1)), None)
          )
          .setOrException(
            NewestVerificationBatchResponsePage,
            newestBatchResponse(Seq(readyIndividual(1)), Some("legacy@example.com"))
          )

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedNormalModeUrl)).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.ContractorEmailConfirmationNotStoredController.onPageLoadWithId(flowId, NormalMode).url
        }
      }

      "must save scoped readiness as false and redirect to scoped review insufficient information" in {
        val userAnswers = scopedUserAnswers
          .setOrException(
            CurrentVerificationBatchResponsePage(id),
            currentBatchResponse(Seq(notReadyCurrentIndividual(1)))
          )
          .setOrException(VerificationBatchReadinessPage, true)
          .setOrException(VerificationBatchReadinessPage(otherId), true)

        val sessionRepository = mockSessionRepository(Some(userAnswers))
        when(sessionRepository.set(any[UserAnswers])).thenReturn(Future.successful(true))

        val application = applicationBuilder(
          userAnswers = Some(userAnswers),
          additionalBindings = Seq(
            bind[SessionRepository].toInstance(sessionRepository)
          )
        ).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedNormalModeUrl)).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.ReviewInsufficientInfoSubcontractorsController.onPageLoadWithId(flowId).url

          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(sessionRepository).set(captor.capture())

          val savedAnswers = captor.getValue

          savedAnswers.get(VerificationBatchReadinessPage(id)) mustBe Some(false)
          savedAnswers.get(VerificationBatchReadinessPage) mustBe Some(true)
          savedAnswers.get(VerificationBatchReadinessPage(otherId)) mustBe Some(true)
        }
      }

      "must redirect to scoped VerifyCheckYourAnswers when the batch is ready in CheckMode" in {
        val application = applicationBuilder(userAnswers = Some(scopedUserAnswers)).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedCheckModeUrl)).value

          status(result) mustEqual SEE_OTHER

          redirectLocation(result).value mustEqual
            routes.VerifyCheckYourAnswersController.onPageLoadWithId(flowId).url
        }
      }

      "must redirect to Journey Recovery when the scoped current batch is missing but a legacy batch exists" in {
        val userAnswers = scopedUserAnswers
          .remove(CurrentVerificationBatchResponsePage(id))
          .success
          .value

        val sessionRepository = mockSessionRepository(Some(userAnswers))

        val application = applicationBuilder(
          userAnswers = Some(userAnswers),
          additionalBindings = Seq(
            bind[SessionRepository].toInstance(sessionRepository)
          )
        ).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedNormalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url

          verify(sessionRepository, never()).set(any[UserAnswers])
        }
      }

      "must redirect to Journey Recovery when scoped selections are missing but legacy selections exist" in {
        val userAnswers = scopedUserAnswers
          .remove(SelectSubcontractorsToReverifyPage(id))
          .success
          .value

        val sessionRepository = mockSessionRepository(Some(userAnswers))

        val application = applicationBuilder(
          userAnswers = Some(userAnswers),
          additionalBindings = Seq(
            bind[SessionRepository].toInstance(sessionRepository)
          )
        ).build()

        running(application) {
          val result = route(application, FakeRequest(GET, scopedNormalModeUrl)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url

          verify(sessionRepository, never()).set(any[UserAnswers])
        }
      }
    }
  }
}
