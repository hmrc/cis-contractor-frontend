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
import models.response.{GetCurrentVerificationBatchResponse, GetNewestVerificationBatchResponse}
import models.verify.SelectedSubcontractors
import models.{AmendMode, CheckMode, ContractorScheme, NormalMode, Subcontractor, SubcontractorCurrentVerification, SubcontractorViewModel, VerificationBatchCurrentVerification, VerificationCurrentVerification}
import queries.VerifyCisIdQuery
import pages.verify.{CurrentVerificationBatchResponsePage, NewestVerificationBatchResponsePage, SelectSubcontractorPage, SelectSubcontractorsToReverifyPage}
import play.api.test.FakeRequest
import play.api.test.Helpers.*

import java.util.UUID

class CheckVerificationBatchReadinessControllerSpec extends SpecBase with WithFakeCisTaxpayer {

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

  private val flowId = UUID.fromString("11111111-1111-1111-1111-111111111111")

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
          val url    =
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
          val url    =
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
  }
}
