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

package navigation.verify

import base.SpecBase
import controllers.routes
import models.response.GetNewestVerificationBatchResponse
import models.verify.{ContractorEmailConfirmationStored, SelectedSubcontractors}
import models.{AmendMode, CheckMode, Mode, NormalMode, Subcontractor, SubcontractorViewModel, UserAnswers}
import pages.Page
import pages.insufficient.{ProceedInsufficientSubcontractorNameYesNoForFlowPage, ProceedInsufficientSubcontractorNameYesNoPage}
import pages.unmatched.ProceedSubcontractorVerifyRequestPage
import pages.verify.*

import java.util.UUID

class VerifyNavigatorSpec extends SpecBase {

  private val navigator = new VerifyNavigator()

  private lazy val journeyRecovery =
    routes.JourneyRecoveryController.onPageLoad()

  private lazy val cya =
    controllers.verify.routes.VerifyCheckYourAnswersController.onPageLoad()

  private def currentVerificationBatch(mode: Mode) =
    controllers.verify.routes.CurrentVerificationBatchController.onPageLoad(mode)

  private lazy val noSubcontractorsSelectedWarningCheckMode =
    controllers.verify.routes.NoSubcontractorsSelectedWarningController.onPageLoadCheckMode()

  // ---- scoped (flowId) helpers -------------------------------------------------------------
  private val flowId   = UUID.fromString("11111111-1111-1111-1111-111111111111")
  private val scopedId = flowId.toString

  private lazy val scopedCya =
    controllers.verify.routes.VerifyCheckYourAnswersController.onPageLoadWithId(flowId)

  private lazy val scopedReviewInsufficient =
    controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController.onPageLoadWithId(flowId)

  private def scopedCurrentVerificationBatch(mode: Mode) =
    controllers.verify.routes.CurrentVerificationBatchController.onPageLoadWithId(flowId, mode)

  private def scopedEmailAddress(mode: Mode) =
    controllers.verify.routes.EmailAddressController.onPageLoadWithId(flowId, mode)

  private def scopedSelectSubcontractorsToReverify(mode: Mode) =
    controllers.verify.routes.SelectSubcontractorsToReverifyController.onPageLoadWithId(flowId, mode)

  private def scopedReverifyExistingYesNo(mode: Mode) =
    controllers.verify.routes.ReverifyExistingSubcontractorsYesNoController.onPageLoadWithId(flowId, mode)

  private def scopedCheckReadiness(mode: Mode) =
    controllers.verify.routes.CheckVerificationBatchReadinessController
      .checkVerificationBatchReadinessWithId(flowId, mode)

  private val someSelectedSubcontractors =
    Set(SubcontractorViewModel("1", "Test Subcontractor"))

  private val someReverifySubcontractors =
    Set(SelectedSubcontractors("2", "Reverify Subcontractor"))

  private def newestBatchWithVerified(verified: String): GetNewestVerificationBatchResponse =
    GetNewestVerificationBatchResponse(
      scheme = None,
      subcontractors = Seq(
        Subcontractor(
          subcontractorId = 1L,
          firstName = None,
          secondName = None,
          surname = None,
          tradingName = None,
          partnershipTradingName = None,
          verified = Some(verified),
          verificationNumber = None,
          taxTreatment = None,
          verificationDate = None,
          lastMonthlyReturnDate = None,
          createDate = None,
          subcontractorType = None,
          subbieResourceRef = None,
          utr = None,
          partnerUtr = None,
          crn = None,
          nino = None
        )
      ),
      verificationBatch = None,
      verifications = Seq.empty,
      submission = None,
      monthlyReturn = None,
      monthlyReturnSubmission = None
    )

  "VerifyNavigator" - {

    "in Normal mode" - {

      "must go from a page that doesn't exist in the route map to JourneyRecovery" in {
        case object UnknownPage extends Page

        navigator.nextPage(UnknownPage, NormalMode, UserAnswers("id")) mustBe journeyRecovery
      }

      "ContractorEmailConfirmationNotStoredPage" - {

        "must go to EmailAddressController when answer is true" in {
          val ua = emptyUserAnswers.setOrException(ContractorEmailConfirmationNotStoredPage, true)
          navigator.nextPage(ContractorEmailConfirmationNotStoredPage, NormalMode, ua) mustBe
            controllers.verify.routes.EmailAddressController.onPageLoad(NormalMode)
        }

        "must go to VerifyCheckYourAnswerController when answer is false" in {
          val ua = emptyUserAnswers.setOrException(ContractorEmailConfirmationNotStoredPage, false)

          navigator.nextPage(
            ContractorEmailConfirmationNotStoredPage,
            NormalMode,
            ua
          ) mustBe cya
        }

        "must go to JourneyRecovery when answer is not present" in {
          navigator.nextPage(
            ContractorEmailConfirmationNotStoredPage,
            NormalMode,
            emptyUserAnswers
          ) mustBe journeyRecovery
        }
      }

      "SelectSubcontractorPage" - {

        "must go to ReverifyExistingSubcontractorsYesNoController in NormalMode when there are verified subcontractors" in {

          val ua = emptyUserAnswers
            .set(
              NewestVerificationBatchResponsePage,
              GetNewestVerificationBatchResponse(
                scheme = None,
                subcontractors = Seq(
                  Subcontractor(
                    subcontractorId = 1L,
                    firstName = None,
                    secondName = None,
                    surname = None,
                    tradingName = None,
                    partnershipTradingName = None,
                    verified = Some("Y"),
                    verificationNumber = None,
                    taxTreatment = None,
                    verificationDate = None,
                    lastMonthlyReturnDate = None,
                    createDate = None,
                    subcontractorType = None,
                    subbieResourceRef = None,
                    utr = None,
                    partnerUtr = None,
                    crn = None,
                    nino = None
                  )
                ),
                verificationBatch = None,
                verifications = Seq.empty,
                submission = None,
                monthlyReturn = None,
                monthlyReturnSubmission = None
              )
            )
            .success
            .value

          navigator.nextPage(SelectSubcontractorPage, NormalMode, ua) mustBe
            controllers.verify.routes.ReverifyExistingSubcontractorsYesNoController.onPageLoad(NormalMode)
        }

        "must go to CurrentVerificationBatchController in NormalMode when there are no verified subcontractors" in {

          val ua = emptyUserAnswers
            .set(
              NewestVerificationBatchResponsePage,
              GetNewestVerificationBatchResponse(
                scheme = None,
                subcontractors = Seq(
                  Subcontractor(
                    subcontractorId = 1L,
                    firstName = None,
                    secondName = None,
                    surname = None,
                    tradingName = None,
                    partnershipTradingName = None,
                    verified = Some("N"),
                    verificationNumber = None,
                    taxTreatment = None,
                    verificationDate = None,
                    lastMonthlyReturnDate = None,
                    createDate = None,
                    subcontractorType = None,
                    subbieResourceRef = None,
                    utr = None,
                    partnerUtr = None,
                    crn = None,
                    nino = None
                  )
                ),
                verificationBatch = None,
                verifications = Seq.empty,
                submission = None,
                monthlyReturn = None,
                monthlyReturnSubmission = None
              )
            )
            .success
            .value

          navigator.nextPage(SelectSubcontractorPage, NormalMode, ua) mustBe
            currentVerificationBatch(NormalMode)
        }

        "must go to CheckVerificationBatchReadinessController in CheckMode when selections exist" in {
          val ua =
            emptyUserAnswers
              .set(
                SelectSubcontractorPage,
                Set(SubcontractorViewModel("1", "Test Subcontractor"))
              )
              .success
              .value

          navigator.nextPage(SelectSubcontractorPage, CheckMode, ua) mustBe
            controllers.verify.routes.CurrentVerificationBatchController
              .onPageLoad(CheckMode)
        }

        "must go to ReverifyExistingSubcontractorsYesNoController in CheckMode when rebuildVerificationFromWarning is true" in {
          val ua =
            emptyUserAnswers
              .set(
                SelectSubcontractorPage,
                Set(SubcontractorViewModel("1", "Test Subcontractor"))
              )
              .success
              .value
              .set(RebuildVerificationFromWarningPage, true)
              .success
              .value

          navigator.nextPage(SelectSubcontractorPage, CheckMode, ua) mustBe
            controllers.verify.routes.ReverifyExistingSubcontractorsYesNoController.onPageLoad(CheckMode)
        }

        "must go to NoSubcontractorsSelectedWarningController in CheckMode when no selections exist" in {
          navigator.nextPage(SelectSubcontractorPage, CheckMode, emptyUserAnswers) mustBe
            noSubcontractorsSelectedWarningCheckMode
        }

        "must go to NoSubcontractorsSelectedWarningController with the uuid in CheckMode when no selections exist" in {
          val flowId = java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
          navigator.nextPage(SelectSubcontractorPage(flowId.toString), CheckMode, emptyUserAnswers) mustBe
            controllers.verify.routes.NoSubcontractorsSelectedWarningController.onPageLoadCheckModeWithId(flowId)
        }
      }

      "ReverifyExistingSubcontractorsYesNoPage" - {

        "must go to SelectSubcontractorsToReverifyController when answer is true (NormalMode)" in {

          val ua =
            emptyUserAnswers
              .set(ReverifyExistingSubcontractorsYesNoPage, true)
              .success
              .value

          navigator.nextPage(ReverifyExistingSubcontractorsYesNoPage, NormalMode, ua) mustBe
            controllers.verify.routes.SelectSubcontractorsToReverifyController.onPageLoad(NormalMode)
        }

        "must go to CurrentVerificationBatchController when answer is false and selections exist (NormalMode)" in {

          val ua =
            emptyUserAnswers
              .set(ReverifyExistingSubcontractorsYesNoPage, false)
              .success
              .value
              .set(
                SelectSubcontractorPage,
                Set(SubcontractorViewModel("1", "Test Subcontractor"))
              )
              .success
              .value

          navigator.nextPage(ReverifyExistingSubcontractorsYesNoPage, NormalMode, ua) mustBe
            currentVerificationBatch(NormalMode)
        }

        "must go to NoSubcontractorsSelectedWarningController when answer is false and no selections exist (NormalMode)" in {

          val ua =
            emptyUserAnswers
              .set(ReverifyExistingSubcontractorsYesNoPage, false)
              .success
              .value

          navigator.nextPage(ReverifyExistingSubcontractorsYesNoPage, NormalMode, ua) mustBe
            controllers.verify.routes.NoSubcontractorsSelectedWarningController.onPageLoad()
        }
      }

      "VerifyYourSubcontractorsYesNoPage" - {

        "must go to SelectSubcontractorsToReverifyController when answer is true in NormalMode" in {

          val ua =
            emptyUserAnswers
              .set(VerifyYourSubcontractorsYesNoPage, true)
              .success
              .value

          navigator.nextPage(VerifyYourSubcontractorsYesNoPage, NormalMode, ua) mustBe
            controllers.verify.routes.SelectSubcontractorsToReverifyController.onPageLoad(NormalMode)
        }

        "must go to IndexController when answer is false in NormalMode" in {

          val ua =
            emptyUserAnswers
              .set(VerifyYourSubcontractorsYesNoPage, false)
              .success
              .value

          navigator.nextPage(VerifyYourSubcontractorsYesNoPage, NormalMode, ua) mustBe
            controllers.routes.IndexController.onPageLoad()
        }
      }

      "ContractorEmailConfirmationStoredPage" - {

        "must go to VerifyCheckYourAnswersController when answer is CurrentEmail" in {
          val ua = emptyUserAnswers.setOrException(
            ContractorEmailConfirmationStoredPage,
            ContractorEmailConfirmationStored.CurrentEmail
          )

          navigator.nextPage(
            ContractorEmailConfirmationStoredPage,
            NormalMode,
            ua
          ) mustBe cya
        }

        "must go to EmailAddressController when answer is DifferentEmail" in {
          val ua = emptyUserAnswers.setOrException(
            ContractorEmailConfirmationStoredPage,
            ContractorEmailConfirmationStored.DifferentEmail
          )
          navigator.nextPage(ContractorEmailConfirmationStoredPage, NormalMode, ua) mustBe
            controllers.verify.routes.EmailAddressController.onPageLoad(NormalMode)
        }

        "must go to VerifyCheckYourAnswersController when answer is DoNotSend" in {
          val ua = emptyUserAnswers.setOrException(
            ContractorEmailConfirmationStoredPage,
            ContractorEmailConfirmationStored.DoNotSend
          )

          navigator.nextPage(
            ContractorEmailConfirmationStoredPage,
            NormalMode,
            ua
          ) mustBe cya
        }

        "must go to JourneyRecovery when answer is not present" in {
          navigator.nextPage(ContractorEmailConfirmationStoredPage, NormalMode, emptyUserAnswers) mustBe journeyRecovery
        }
      }

      "SelectSubcontractorsToReverifyPage" - {

        "must go to CurrentVerificationBatchController when selections exist in SelectSubcontractorPage (NormalMode)" in {

          val ua =
            emptyUserAnswers
              .set(
                SelectSubcontractorPage,
                Set(SubcontractorViewModel("1", "Test Subcontractor"))
              )
              .success
              .value

          navigator.nextPage(SelectSubcontractorsToReverifyPage, NormalMode, ua) mustBe
            currentVerificationBatch(NormalMode)
        }

        "must go to CurrentVerificationBatchController when selections exist in SelectSubcontractorsToReverifyPage (NormalMode)" in {

          val ua =
            emptyUserAnswers
              .set(
                SelectSubcontractorsToReverifyPage,
                Set(SelectedSubcontractors("2", "Reverify Subcontractor"))
              )
              .success
              .value

          navigator.nextPage(SelectSubcontractorsToReverifyPage, NormalMode, ua) mustBe
            currentVerificationBatch(NormalMode)
        }

        "must go to NoSubcontractorsSelectedWarningController when no selections exist (NormalMode)" in {

          navigator.nextPage(
            SelectSubcontractorsToReverifyPage,
            NormalMode,
            emptyUserAnswers
          ) mustBe controllers.verify.routes.NoSubcontractorsSelectedWarningController.onPageLoad()
        }
      }

      "must go to VerifyCheckYourAnswers from EmailAddressPage in NormalMode" in {
        val ua = emptyUserAnswers.setOrException(EmailAddressPage, "test@test.com")

        navigator.nextPage(
          EmailAddressPage,
          NormalMode,
          ua
        ) mustBe cya
      }

      "ProceedInsufficientSubcontractorNameYesNoPage" - {

        "must go to ProceedInsufficientSubcontractorNameYesNoPage when answer is true" in {

          val ua = emptyUserAnswers
            .set(ProceedInsufficientSubcontractorNameYesNoPage("10"), true)
            .success
            .value

          navigator.nextPage(ProceedInsufficientSubcontractorNameYesNoPage("10"), NormalMode, ua) mustBe
            controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
              .onPageLoad()
        }

        "must go to ProceedInsufficientSubcontractorNameYesNoPage when answer is false" in {

          val ua = emptyUserAnswers
            .set(ProceedInsufficientSubcontractorNameYesNoPage("10"), false)
            .success
            .value

          navigator.nextPage(ProceedInsufficientSubcontractorNameYesNoPage("10"), NormalMode, ua) mustBe
            controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
              .onPageLoad()
        }
      }

      "ProceedSubcontractorVerifyRequestPage" - {

        "must go to ProceedSubcontractorVerifyRequestPage when answer is true" in {

          val ua = emptyUserAnswers
            .set(ProceedSubcontractorVerifyRequestPage("10"), true)
            .success
            .value

          navigator.nextPage(ProceedSubcontractorVerifyRequestPage("10"), NormalMode, ua) mustBe
            controllers.verify.routes.ReviewUnmatchedSubcontractorsController
              .onPageLoad()
        }

        "must go to ProceedSubcontractorVerifyRequestPage when answer is false" in {

          val ua = emptyUserAnswers
            .set(ProceedSubcontractorVerifyRequestPage("10"), false)
            .success
            .value

          navigator.nextPage(ProceedSubcontractorVerifyRequestPage("10"), NormalMode, ua) mustBe
            controllers.verify.routes.ReviewUnmatchedSubcontractorsController
              .onPageLoad()
        }
      }
    }

    "in Amend mode" - {

      "must go from any page to JourneyRecovery" in {
        case object UnknownPage extends Page
        navigator.nextPage(UnknownPage, AmendMode, UserAnswers("id")) mustBe journeyRecovery
      }

      "must go from SelectSubcontractorPage to JourneyRecovery" in {
        navigator.nextPage(SelectSubcontractorPage, AmendMode, emptyUserAnswers) mustBe journeyRecovery
      }
    }

    "in Check mode" - {

      "must go from a page that doesn't exist in the route map to JourneyRecovery" in {
        case object UnknownPage extends Page

        navigator.nextPage(UnknownPage, CheckMode, UserAnswers("id")) mustBe journeyRecovery
      }

      "ContractorEmailConfirmationNotStoredPage" - {

        "must go to EmailAddressController in CheckMode when answer is true" in {
          val ua = emptyUserAnswers.setOrException(ContractorEmailConfirmationNotStoredPage, true)
          navigator.nextPage(ContractorEmailConfirmationNotStoredPage, CheckMode, ua) mustBe
            controllers.verify.routes.EmailAddressController.onPageLoad(CheckMode)
        }

        "must go to VerifyCheckYourAnswersController when answer is false" in {
          val ua = emptyUserAnswers.setOrException(ContractorEmailConfirmationNotStoredPage, false)

          navigator.nextPage(
            ContractorEmailConfirmationNotStoredPage,
            CheckMode,
            ua
          ) mustBe cya
        }

        "must go to JourneyRecovery when answer is not present" in {
          navigator.nextPage(
            ContractorEmailConfirmationNotStoredPage,
            CheckMode,
            emptyUserAnswers
          ) mustBe journeyRecovery
        }
      }

      "SelectSubcontractorPage" - {

        "must go to CurrentVerificationBatchController in CheckMode when selections exist" in {
          val ua =
            emptyUserAnswers
              .set(
                SelectSubcontractorPage,
                Set(SubcontractorViewModel("1", "Test Subcontractor"))
              )
              .success
              .value

          navigator.nextPage(
            SelectSubcontractorPage,
            CheckMode,
            ua
          ) mustBe
            currentVerificationBatch(CheckMode)
        }

        "must go to NoSubcontractorsSelectedWarningController in CheckMode when no selections exist" in {
          navigator.nextPage(
            SelectSubcontractorPage,
            CheckMode,
            emptyUserAnswers
          ) mustBe
            noSubcontractorsSelectedWarningCheckMode
        }

        "must go to CurrentVerificationBatchController in CheckMode when no new subcontractors are selected but reverify selections exist" in {
          val ua =
            emptyUserAnswers
              .set(
                SelectSubcontractorsToReverifyPage,
                Set(SelectedSubcontractors("1", "Test Subcontractor"))
              )
              .success
              .value

          navigator.nextPage(
            SelectSubcontractorPage,
            CheckMode,
            ua
          ) mustBe
            currentVerificationBatch(CheckMode)
        }

        "must go to ReverifyExistingSubcontractorsYesNoController in CheckMode when subcontractor is coming through the warning" in {
          val ua =
            emptyUserAnswers
              .set(
                RebuildVerificationFromWarningPage,
                true
              )
              .success
              .value

          navigator.nextPage(
            SelectSubcontractorPage,
            CheckMode,
            ua
          ) mustBe
            controllers.verify.routes.ReverifyExistingSubcontractorsYesNoController
              .onPageLoad(CheckMode)
        }
      }

      "ReverifyExistingSubcontractorsYesNoPage" - {

        "must go to CheckVerificationBatchReadinessController when answer is true and reverify selections exist (CheckMode)" in {

          val ua =
            emptyUserAnswers
              .set(ReverifyExistingSubcontractorsYesNoPage, true)
              .success
              .value
              .set(
                SelectSubcontractorsToReverifyPage,
                Set(SelectedSubcontractors("1", "Test Subcontractor"))
              )
              .success
              .value

          navigator.nextPage(
            ReverifyExistingSubcontractorsYesNoPage,
            CheckMode,
            ua
          ) mustBe
            controllers.verify.routes.CheckVerificationBatchReadinessController
              .checkVerificationBatchReadiness(CheckMode)
        }

        "must go to SelectSubcontractorsToReverifyController when answer is true and no reverify selections exist (CheckMode)" in {

          val ua =
            emptyUserAnswers
              .set(ReverifyExistingSubcontractorsYesNoPage, true)
              .success
              .value

          navigator.nextPage(
            ReverifyExistingSubcontractorsYesNoPage,
            CheckMode,
            ua
          ) mustBe
            controllers.verify.routes.SelectSubcontractorsToReverifyController
              .onPageLoad(CheckMode)
        }

        "must go to NoSubcontractorsSelectedWarningController when answer is false and no selections exist (CheckMode)" in {

          val ua =
            emptyUserAnswers
              .set(ReverifyExistingSubcontractorsYesNoPage, false)
              .success
              .value

          navigator.nextPage(
            ReverifyExistingSubcontractorsYesNoPage,
            CheckMode,
            ua
          ) mustBe
            noSubcontractorsSelectedWarningCheckMode
        }

        "must go to CurrentVerificationBatchController when answer is false and selections exist (CheckMode)" in {

          val ua =
            emptyUserAnswers
              .set(ReverifyExistingSubcontractorsYesNoPage, false)
              .success
              .value
              .set(
                SelectSubcontractorPage,
                Set(SubcontractorViewModel("1", "Test Subcontractor"))
              )
              .success
              .value

          navigator.nextPage(
            ReverifyExistingSubcontractorsYesNoPage,
            CheckMode,
            ua
          ) mustBe
            controllers.verify.routes.CurrentVerificationBatchController
              .onPageLoad(CheckMode)
        }
      }

      "must go to VerifyCheckYourAnswers from EmailAddressPage in CheckMode" in {
        val ua = emptyUserAnswers.setOrException(EmailAddressPage, "test@test.com")

        navigator.nextPage(
          EmailAddressPage,
          CheckMode,
          ua
        ) mustBe cya
      }

      "must go to VerifyCheckYourAnswers from VerificationDeclarationPage in CheckMode" in {
        navigator.nextPage(
          VerificationDeclarationPage,
          CheckMode,
          emptyUserAnswers
        ) mustBe cya
      }

      "VerifyYourSubcontractorsYesNoPage" - {

        "must go to SelectSubcontractorsToReverifyController when answer is true in CheckMode" in {

          val ua =
            emptyUserAnswers
              .set(VerifyYourSubcontractorsYesNoPage, true)
              .success
              .value

          navigator.nextPage(VerifyYourSubcontractorsYesNoPage, CheckMode, ua) mustBe
            controllers.verify.routes.SelectSubcontractorsToReverifyController.onPageLoad(CheckMode)
        }

        "must go to NoSubcontractorsSelectedWarningController when answer is false in CheckMode" in {

          val ua =
            emptyUserAnswers
              .set(VerifyYourSubcontractorsYesNoPage, false)
              .success
              .value

          navigator.nextPage(VerifyYourSubcontractorsYesNoPage, CheckMode, ua) mustBe
            noSubcontractorsSelectedWarningCheckMode
        }
      }

      "ContractorEmailConfirmationStoredPage" - {

        "must go to VerifyCheckYourAnswersController when answer is CurrentEmail" in {
          val ua = emptyUserAnswers.setOrException(
            ContractorEmailConfirmationStoredPage,
            ContractorEmailConfirmationStored.CurrentEmail
          )

          navigator.nextPage(
            ContractorEmailConfirmationStoredPage,
            CheckMode,
            ua
          ) mustBe cya
        }

        "must go to EmailAddressController in CheckMode when answer is DifferentEmail" in {
          val ua = emptyUserAnswers.setOrException(
            ContractorEmailConfirmationStoredPage,
            ContractorEmailConfirmationStored.DifferentEmail
          )
          navigator.nextPage(ContractorEmailConfirmationStoredPage, CheckMode, ua) mustBe
            controllers.verify.routes.EmailAddressController.onPageLoad(CheckMode)
        }

        "must go to VerifyCheckYourAnswersController when answer is DoNotSend" in {
          val ua = emptyUserAnswers.setOrException(
            ContractorEmailConfirmationStoredPage,
            ContractorEmailConfirmationStored.DoNotSend
          )

          navigator.nextPage(
            ContractorEmailConfirmationStoredPage,
            CheckMode,
            ua
          ) mustBe cya
        }

        "must go to JourneyRecovery when answer is not present" in {
          navigator.nextPage(ContractorEmailConfirmationStoredPage, CheckMode, emptyUserAnswers) mustBe journeyRecovery
        }
      }

      "SelectSubcontractorsToReverifyPage" - {

        "must go to CurrentVerificationBatchController when selections exist in SelectSubcontractorsToReverifyPage (CheckMode)" in {

          val ua =
            emptyUserAnswers
              .set(
                SelectSubcontractorsToReverifyPage,
                Set(SelectedSubcontractors("1", "Test Subcontractor"))
              )
              .success
              .value

          navigator.nextPage(
            SelectSubcontractorsToReverifyPage,
            CheckMode,
            ua
          ) mustBe
            controllers.verify.routes.CurrentVerificationBatchController
              .onPageLoad(CheckMode)
        }

        "must go to CurrentVerificationBatchController when selections exist in SelectSubcontractorPage (CheckMode)" in {

          val ua =
            emptyUserAnswers
              .set(
                SelectSubcontractorPage,
                Set(SubcontractorViewModel("1", "Test Subcontractor"))
              )
              .success
              .value

          navigator.nextPage(
            SelectSubcontractorsToReverifyPage,
            CheckMode,
            ua
          ) mustBe
            controllers.verify.routes.CurrentVerificationBatchController
              .onPageLoad(CheckMode)
        }

        "must go to NoSubcontractorsSelectedWarningController when no selections exist in either page (CheckMode)" in {

          navigator.nextPage(
            SelectSubcontractorsToReverifyPage,
            CheckMode,
            emptyUserAnswers
          ) mustBe
            noSubcontractorsSelectedWarningCheckMode
        }
      }
    }

    "with a flow id" - {

      "in Normal mode" - {

        "ContractorEmailConfirmationNotStoredPage" - {

          "must go to the scoped EmailAddressController when answer is true" in {
            val ua = emptyUserAnswers.setOrException(ContractorEmailConfirmationNotStoredPage(scopedId), true)

            navigator.nextPage(ContractorEmailConfirmationNotStoredPage(scopedId), NormalMode, ua) mustBe
              scopedEmailAddress(NormalMode)
          }

          "must go to the scoped VerifyCheckYourAnswersController when answer is false" in {
            val ua = emptyUserAnswers.setOrException(ContractorEmailConfirmationNotStoredPage(scopedId), false)

            navigator.nextPage(ContractorEmailConfirmationNotStoredPage(scopedId), NormalMode, ua) mustBe
              scopedCya
          }

          "must go to JourneyRecovery when the scoped answer is not present" in {
            navigator.nextPage(
              ContractorEmailConfirmationNotStoredPage(scopedId),
              NormalMode,
              emptyUserAnswers
            ) mustBe journeyRecovery
          }

          "must not use the legacy answer" in {
            val ua = emptyUserAnswers.setOrException(ContractorEmailConfirmationNotStoredPage, true)

            navigator.nextPage(ContractorEmailConfirmationNotStoredPage(scopedId), NormalMode, ua) mustBe
              journeyRecovery
          }
        }

        "SelectSubcontractorPage" - {

          "must go to the scoped ReverifyExistingSubcontractorsYesNoController when there are verified subcontractors" in {
            val ua = emptyUserAnswers.setOrException(
              NewestVerificationBatchResponsePage(scopedId),
              newestBatchWithVerified("Y")
            )

            navigator.nextPage(SelectSubcontractorPage(scopedId), NormalMode, ua) mustBe
              scopedReverifyExistingYesNo(NormalMode)
          }

          "must go to the scoped CurrentVerificationBatchController when there are no verified subcontractors" in {
            val ua = emptyUserAnswers.setOrException(
              NewestVerificationBatchResponsePage(scopedId),
              newestBatchWithVerified("N")
            )

            navigator.nextPage(SelectSubcontractorPage(scopedId), NormalMode, ua) mustBe
              scopedCurrentVerificationBatch(NormalMode)
          }

          "must not use a legacy newest batch containing verified subcontractors" in {
            val ua = emptyUserAnswers.setOrException(
              NewestVerificationBatchResponsePage,
              newestBatchWithVerified("Y")
            )

            navigator.nextPage(SelectSubcontractorPage(scopedId), NormalMode, ua) mustBe
              scopedCurrentVerificationBatch(NormalMode)
          }
        }

        "ReverifyExistingSubcontractorsYesNoPage" - {

          "must go to the scoped SelectSubcontractorsToReverifyController when answer is true" in {
            val ua = emptyUserAnswers.setOrException(ReverifyExistingSubcontractorsYesNoPage(scopedId), true)

            navigator.nextPage(ReverifyExistingSubcontractorsYesNoPage(scopedId), NormalMode, ua) mustBe
              scopedSelectSubcontractorsToReverify(NormalMode)
          }

          "must go to the scoped CurrentVerificationBatchController when answer is false and scoped selections exist" in {
            val ua =
              emptyUserAnswers
                .setOrException(ReverifyExistingSubcontractorsYesNoPage(scopedId), false)
                .setOrException(SelectSubcontractorPage(scopedId), someSelectedSubcontractors)

            navigator.nextPage(ReverifyExistingSubcontractorsYesNoPage(scopedId), NormalMode, ua) mustBe
              scopedCurrentVerificationBatch(NormalMode)
          }

          "must go to NoSubcontractorsSelectedWarningController when answer is false and no scoped selections exist" in {
            val ua = emptyUserAnswers.setOrException(ReverifyExistingSubcontractorsYesNoPage(scopedId), false)

            navigator.nextPage(ReverifyExistingSubcontractorsYesNoPage(scopedId), NormalMode, ua) mustBe
              controllers.verify.routes.NoSubcontractorsSelectedWarningController.onPageLoadWithId(flowId)
          }

          "must not use legacy selections" in {
            val ua =
              emptyUserAnswers
                .setOrException(ReverifyExistingSubcontractorsYesNoPage(scopedId), false)
                .setOrException(SelectSubcontractorPage, someSelectedSubcontractors)

            navigator.nextPage(ReverifyExistingSubcontractorsYesNoPage(scopedId), NormalMode, ua) mustBe
              controllers.verify.routes.NoSubcontractorsSelectedWarningController.onPageLoadWithId(flowId)
          }
        }

        "VerifyYourSubcontractorsYesNoPage" - {

          "must go to the scoped SelectSubcontractorsToReverifyController when answer is true" in {
            val ua = emptyUserAnswers.setOrException(VerifyYourSubcontractorsYesNoPage(scopedId), true)

            navigator.nextPage(VerifyYourSubcontractorsYesNoPage(scopedId), NormalMode, ua) mustBe
              scopedSelectSubcontractorsToReverify(NormalMode)
          }

          "must go to IndexController when answer is false" in {
            val ua = emptyUserAnswers.setOrException(VerifyYourSubcontractorsYesNoPage(scopedId), false)

            navigator.nextPage(VerifyYourSubcontractorsYesNoPage(scopedId), NormalMode, ua) mustBe
              controllers.routes.IndexController.onPageLoad()
          }
        }

        "ContractorEmailConfirmationStoredPage" - {

          "must go to the scoped VerifyCheckYourAnswersController when answer is CurrentEmail" in {
            val ua = emptyUserAnswers.setOrException(
              ContractorEmailConfirmationStoredPage(scopedId),
              ContractorEmailConfirmationStored.CurrentEmail
            )

            navigator.nextPage(ContractorEmailConfirmationStoredPage(scopedId), NormalMode, ua) mustBe scopedCya
          }

          "must go to the scoped EmailAddressController when answer is DifferentEmail" in {
            val ua = emptyUserAnswers.setOrException(
              ContractorEmailConfirmationStoredPage(scopedId),
              ContractorEmailConfirmationStored.DifferentEmail
            )

            navigator.nextPage(ContractorEmailConfirmationStoredPage(scopedId), NormalMode, ua) mustBe
              scopedEmailAddress(NormalMode)
          }

          "must go to the scoped VerifyCheckYourAnswersController when answer is DoNotSend" in {
            val ua = emptyUserAnswers.setOrException(
              ContractorEmailConfirmationStoredPage(scopedId),
              ContractorEmailConfirmationStored.DoNotSend
            )

            navigator.nextPage(ContractorEmailConfirmationStoredPage(scopedId), NormalMode, ua) mustBe scopedCya
          }

          "must go to JourneyRecovery when the scoped answer is not present" in {
            navigator.nextPage(
              ContractorEmailConfirmationStoredPage(scopedId),
              NormalMode,
              emptyUserAnswers
            ) mustBe journeyRecovery
          }
        }

        "SelectSubcontractorsToReverifyPage" - {

          "must go to the scoped CurrentVerificationBatchController when scoped selections exist in SelectSubcontractorPage" in {
            val ua = emptyUserAnswers.setOrException(SelectSubcontractorPage(scopedId), someSelectedSubcontractors)

            navigator.nextPage(SelectSubcontractorsToReverifyPage(scopedId), NormalMode, ua) mustBe
              scopedCurrentVerificationBatch(NormalMode)
          }

          "must go to the scoped CurrentVerificationBatchController when scoped selections exist in SelectSubcontractorsToReverifyPage" in {
            val ua =
              emptyUserAnswers.setOrException(SelectSubcontractorsToReverifyPage(scopedId), someReverifySubcontractors)

            navigator.nextPage(SelectSubcontractorsToReverifyPage(scopedId), NormalMode, ua) mustBe
              scopedCurrentVerificationBatch(NormalMode)
          }

          "must go to NoSubcontractorsSelectedWarningController when no scoped selections exist" in {
            navigator.nextPage(
              SelectSubcontractorsToReverifyPage(scopedId),
              NormalMode,
              emptyUserAnswers
            ) mustBe controllers.verify.routes.NoSubcontractorsSelectedWarningController.onPageLoadWithId(flowId)
          }

          "must not use legacy selections" in {
            val ua = emptyUserAnswers.setOrException(SelectSubcontractorPage, someSelectedSubcontractors)

            navigator.nextPage(SelectSubcontractorsToReverifyPage(scopedId), NormalMode, ua) mustBe
              controllers.verify.routes.NoSubcontractorsSelectedWarningController.onPageLoadWithId(flowId)
          }
        }

        "must go to the scoped VerifyCheckYourAnswers from EmailAddressPage" in {
          val ua = emptyUserAnswers.setOrException(EmailAddressPage(scopedId), "test@test.com")

          navigator.nextPage(EmailAddressPage(scopedId), NormalMode, ua) mustBe scopedCya
        }

        "ProceedInsufficientSubcontractorNameYesNoForFlowPage" - {

          "must go to the scoped ReviewInsufficientInfoSubcontractorsController when answer is true" in {
            val page = ProceedInsufficientSubcontractorNameYesNoForFlowPage(scopedId, "10")
            val ua   = emptyUserAnswers.setOrException(page, true)

            navigator.nextPage(page, NormalMode, ua) mustBe scopedReviewInsufficient
          }

          "must go to the scoped ReviewInsufficientInfoSubcontractorsController when answer is false" in {
            val page = ProceedInsufficientSubcontractorNameYesNoForFlowPage(scopedId, "10")
            val ua   = emptyUserAnswers.setOrException(page, false)

            navigator.nextPage(page, NormalMode, ua) mustBe scopedReviewInsufficient
          }
        }
      }

      "in Amend mode" - {

        "must go from SelectSubcontractorPage to JourneyRecovery" in {
          navigator.nextPage(SelectSubcontractorPage(scopedId), AmendMode, emptyUserAnswers) mustBe journeyRecovery
        }
      }

      "in Check mode" - {

        "ContractorEmailConfirmationNotStoredPage" - {

          "must go to the scoped EmailAddressController in CheckMode when answer is true" in {
            val ua = emptyUserAnswers.setOrException(ContractorEmailConfirmationNotStoredPage(scopedId), true)

            navigator.nextPage(ContractorEmailConfirmationNotStoredPage(scopedId), CheckMode, ua) mustBe
              scopedEmailAddress(CheckMode)
          }

          "must go to the scoped VerifyCheckYourAnswersController when answer is false" in {
            val ua = emptyUserAnswers.setOrException(ContractorEmailConfirmationNotStoredPage(scopedId), false)

            navigator.nextPage(ContractorEmailConfirmationNotStoredPage(scopedId), CheckMode, ua) mustBe scopedCya
          }

          "must go to JourneyRecovery when the scoped answer is not present" in {
            navigator.nextPage(
              ContractorEmailConfirmationNotStoredPage(scopedId),
              CheckMode,
              emptyUserAnswers
            ) mustBe journeyRecovery
          }
        }

        "SelectSubcontractorPage" - {

          "must go to the scoped CurrentVerificationBatchController in CheckMode when scoped selections exist" in {
            val ua = emptyUserAnswers.setOrException(SelectSubcontractorPage(scopedId), someSelectedSubcontractors)

            navigator.nextPage(SelectSubcontractorPage(scopedId), CheckMode, ua) mustBe
              scopedCurrentVerificationBatch(CheckMode)
          }

          "must go to the scoped CurrentVerificationBatchController in CheckMode when only scoped reverify selections exist" in {
            val ua =
              emptyUserAnswers.setOrException(SelectSubcontractorsToReverifyPage(scopedId), someReverifySubcontractors)

            navigator.nextPage(SelectSubcontractorPage(scopedId), CheckMode, ua) mustBe
              scopedCurrentVerificationBatch(CheckMode)
          }

          "must go to NoSubcontractorsSelectedWarningController in CheckMode when no scoped selections exist" in {
            navigator.nextPage(SelectSubcontractorPage(scopedId), CheckMode, emptyUserAnswers) mustBe
              controllers.verify.routes.NoSubcontractorsSelectedWarningController.onPageLoadCheckModeWithId(flowId)
          }

          "must go to the scoped ReverifyExistingSubcontractorsYesNoController in CheckMode when the scoped rebuild flag is true" in {
            val ua = emptyUserAnswers.setOrException(RebuildVerificationFromWarningPage(scopedId), true)

            navigator.nextPage(SelectSubcontractorPage(scopedId), CheckMode, ua) mustBe
              scopedReverifyExistingYesNo(CheckMode)
          }

          "must not use a legacy rebuild flag" in {
            val ua =
              emptyUserAnswers
                .setOrException(SelectSubcontractorPage(scopedId), someSelectedSubcontractors)
                .setOrException(RebuildVerificationFromWarningPage, true)

            navigator.nextPage(SelectSubcontractorPage(scopedId), CheckMode, ua) mustBe
              scopedCurrentVerificationBatch(CheckMode)
          }
        }

        "ReverifyExistingSubcontractorsYesNoPage" - {

          "must go to the scoped CheckVerificationBatchReadinessController when answer is true and scoped reverify selections exist" in {
            val ua =
              emptyUserAnswers
                .setOrException(ReverifyExistingSubcontractorsYesNoPage(scopedId), true)
                .setOrException(SelectSubcontractorsToReverifyPage(scopedId), someReverifySubcontractors)

            navigator.nextPage(ReverifyExistingSubcontractorsYesNoPage(scopedId), CheckMode, ua) mustBe
              scopedCheckReadiness(CheckMode)
          }

          "must go to the scoped SelectSubcontractorsToReverifyController when answer is true and no scoped reverify selections exist" in {
            val ua = emptyUserAnswers.setOrException(ReverifyExistingSubcontractorsYesNoPage(scopedId), true)

            navigator.nextPage(ReverifyExistingSubcontractorsYesNoPage(scopedId), CheckMode, ua) mustBe
              scopedSelectSubcontractorsToReverify(CheckMode)
          }

          "must go to NoSubcontractorsSelectedWarningController when answer is false and no scoped selections exist" in {
            val ua = emptyUserAnswers.setOrException(ReverifyExistingSubcontractorsYesNoPage(scopedId), false)

            navigator.nextPage(ReverifyExistingSubcontractorsYesNoPage(scopedId), CheckMode, ua) mustBe
              controllers.verify.routes.NoSubcontractorsSelectedWarningController.onPageLoadCheckModeWithId(flowId)
          }

          "must go to the scoped CurrentVerificationBatchController when answer is false and scoped selections exist" in {
            val ua =
              emptyUserAnswers
                .setOrException(ReverifyExistingSubcontractorsYesNoPage(scopedId), false)
                .setOrException(SelectSubcontractorPage(scopedId), someSelectedSubcontractors)

            navigator.nextPage(ReverifyExistingSubcontractorsYesNoPage(scopedId), CheckMode, ua) mustBe
              scopedCurrentVerificationBatch(CheckMode)
          }
        }

        "must go to the scoped VerifyCheckYourAnswers from EmailAddressPage in CheckMode" in {
          val ua = emptyUserAnswers.setOrException(EmailAddressPage(scopedId), "test@test.com")

          navigator.nextPage(EmailAddressPage(scopedId), CheckMode, ua) mustBe scopedCya
        }

        "VerifyYourSubcontractorsYesNoPage" - {

          "must go to the scoped SelectSubcontractorsToReverifyController when answer is true in CheckMode" in {
            val ua = emptyUserAnswers.setOrException(VerifyYourSubcontractorsYesNoPage(scopedId), true)

            navigator.nextPage(VerifyYourSubcontractorsYesNoPage(scopedId), CheckMode, ua) mustBe
              scopedSelectSubcontractorsToReverify(CheckMode)
          }

          "must go to NoSubcontractorsSelectedWarningController when answer is false in CheckMode" in {
            val ua = emptyUserAnswers.setOrException(VerifyYourSubcontractorsYesNoPage(scopedId), false)

            navigator.nextPage(VerifyYourSubcontractorsYesNoPage(scopedId), CheckMode, ua) mustBe
              controllers.verify.routes.NoSubcontractorsSelectedWarningController.onPageLoadCheckModeWithId(flowId)
          }
        }

        "ContractorEmailConfirmationStoredPage" - {

          "must go to the scoped VerifyCheckYourAnswersController when answer is CurrentEmail" in {
            val ua = emptyUserAnswers.setOrException(
              ContractorEmailConfirmationStoredPage(scopedId),
              ContractorEmailConfirmationStored.CurrentEmail
            )

            navigator.nextPage(ContractorEmailConfirmationStoredPage(scopedId), CheckMode, ua) mustBe scopedCya
          }

          "must go to the scoped EmailAddressController in CheckMode when answer is DifferentEmail" in {
            val ua = emptyUserAnswers.setOrException(
              ContractorEmailConfirmationStoredPage(scopedId),
              ContractorEmailConfirmationStored.DifferentEmail
            )

            navigator.nextPage(ContractorEmailConfirmationStoredPage(scopedId), CheckMode, ua) mustBe
              scopedEmailAddress(CheckMode)
          }

          "must go to the scoped VerifyCheckYourAnswersController when answer is DoNotSend" in {
            val ua = emptyUserAnswers.setOrException(
              ContractorEmailConfirmationStoredPage(scopedId),
              ContractorEmailConfirmationStored.DoNotSend
            )

            navigator.nextPage(ContractorEmailConfirmationStoredPage(scopedId), CheckMode, ua) mustBe scopedCya
          }

          "must go to JourneyRecovery when the scoped answer is not present" in {
            navigator.nextPage(
              ContractorEmailConfirmationStoredPage(scopedId),
              CheckMode,
              emptyUserAnswers
            ) mustBe journeyRecovery
          }
        }

        "SelectSubcontractorsToReverifyPage" - {

          "must go to the scoped CurrentVerificationBatchController when scoped selections exist in SelectSubcontractorsToReverifyPage" in {
            val ua =
              emptyUserAnswers.setOrException(SelectSubcontractorsToReverifyPage(scopedId), someReverifySubcontractors)

            navigator.nextPage(SelectSubcontractorsToReverifyPage(scopedId), CheckMode, ua) mustBe
              scopedCurrentVerificationBatch(CheckMode)
          }

          "must go to the scoped CurrentVerificationBatchController when scoped selections exist in SelectSubcontractorPage" in {
            val ua = emptyUserAnswers.setOrException(SelectSubcontractorPage(scopedId), someSelectedSubcontractors)

            navigator.nextPage(SelectSubcontractorsToReverifyPage(scopedId), CheckMode, ua) mustBe
              scopedCurrentVerificationBatch(CheckMode)
          }

          "must go to NoSubcontractorsSelectedWarningController when no scoped selections exist in either page" in {
            navigator.nextPage(
              SelectSubcontractorsToReverifyPage(scopedId),
              CheckMode,
              emptyUserAnswers
            ) mustBe controllers.verify.routes.NoSubcontractorsSelectedWarningController
              .onPageLoadCheckModeWithId(flowId)
          }
        }
      }
    }
  }
}
