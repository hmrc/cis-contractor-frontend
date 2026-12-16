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

package navigation.contractordetails

import base.SpecBase
import controllers.contractordetails.{routes => contractorDetailsRoutes}
import controllers.routes
import models.{AmendMode, CheckMode, NormalMode, UserAnswers}
import models.contractordetails.ContractorDetailsValidationTarget
import pages.Page
import pages.contractordetails.*

class ContractorDetailsNavigatorSpec extends SpecBase {

  val navigator = new ContractorDetailsNavigator

  "ContractorDetailsNavigator" - {

    "in NormalMode" - {

      "must go to IndexController for an unknown page" in {
        case object UnknownPage extends Page
        navigator.nextPage(UnknownPage, NormalMode, UserAnswers("id")) mustEqual
          routes.IndexController.onPageLoad()
      }

      "must go from ContractorUtrPage to AddSchemeNameYesNo" in {
        navigator.nextPage(ContractorUtrPage, NormalMode, emptyUserAnswers) mustEqual
          contractorDetailsRoutes.AddSchemeNameYesNoController.onPageLoad(NormalMode)
      }

      "must go from AddSchemeNameYesNoPage to SchemeName when Yes" in {
        val answers = emptyUserAnswers.set(AddSchemeNameYesNoPage, true).success.value
        navigator.nextPage(AddSchemeNameYesNoPage, NormalMode, answers) mustEqual
          contractorDetailsRoutes.SchemeNameController.onPageLoad(NormalMode)
      }

      "must go from AddSchemeNameYesNoPage to AddEmailAddressYesNo when No" in {
        val answers = emptyUserAnswers.set(AddSchemeNameYesNoPage, false).success.value
        navigator.nextPage(AddSchemeNameYesNoPage, NormalMode, answers) mustEqual
          contractorDetailsRoutes.AddEmailAddressYesNoController.onPageLoad(NormalMode)
      }

      "must go to JourneyRecovery from AddSchemeNameYesNoPage when unanswered" in {
        navigator.nextPage(AddSchemeNameYesNoPage, NormalMode, emptyUserAnswers) mustEqual
          routes.JourneyRecoveryController.onPageLoad()
      }

      "must go from SchemeNamePage to AddEmailAddressYesNo" in {
        navigator.nextPage(SchemeNamePage, NormalMode, emptyUserAnswers) mustEqual
          contractorDetailsRoutes.AddEmailAddressYesNoController.onPageLoad(NormalMode)
      }

      "must go from AddEmailAddressYesNoPage to EnterContractorEmailAddress when Yes" in {
        val answers = emptyUserAnswers.set(AddEmailAddressYesNoPage, true).success.value
        navigator.nextPage(AddEmailAddressYesNoPage, NormalMode, answers) mustEqual
          contractorDetailsRoutes.EnterContractorEmailAddressController.onPageLoad(NormalMode)
      }

      "must go from AddEmailAddressYesNoPage to check answers when No" in {
        val answers = emptyUserAnswers.set(AddEmailAddressYesNoPage, false).success.value
        navigator.nextPage(AddEmailAddressYesNoPage, NormalMode, answers) mustEqual
          contractorDetailsRoutes.ContractorDetailsCheckAnswersController.onPageLoad()
      }

      "must go to JourneyRecovery from AddEmailAddressYesNoPage when unanswered" in {
        navigator.nextPage(AddEmailAddressYesNoPage, NormalMode, emptyUserAnswers) mustEqual
          routes.JourneyRecoveryController.onPageLoad()
      }

      "must go from EnterContractorEmailAddressPage to check answers" in {
        navigator.nextPage(EnterContractorEmailAddressPage, NormalMode, emptyUserAnswers) mustEqual
          contractorDetailsRoutes.ContractorDetailsCheckAnswersController.onPageLoad()
      }

      "must go to review contractor details from ContractorUtrPage when final validations are active" in {
        val userAnswers =
          emptyUserAnswers
            .set(ContractorDetailsValidationTargetPage, ContractorDetailsValidationTarget.FileMonthlyReturn)
            .success
            .value

        navigator.nextPage(ContractorUtrPage, NormalMode, userAnswers) mustBe
          controllers.finalvalidations.routes.ContractorDetailsFinalValidationController.onPageLoad()
      }

      "must ignore a stale flow id when returning to legacy contractor final validation" in {
        val userAnswers =
          emptyUserAnswers
            .setOrException(
              ContractorDetailsValidationTargetPage,
              ContractorDetailsValidationTarget.ReviewUnmatchedSubcontractors
            )
            .setOrException(
              ContractorDetailsValidationFlowIdPage,
              "11111111-1111-1111-1111-111111111111"
            )

        navigator.nextPage(ContractorUtrPage, NormalMode, userAnswers) mustBe
          controllers.finalvalidations.routes.ContractorDetailsFinalValidationController.onPageLoad()
      }

      "must go from ContractorUtrPage with id to AddSchemeNameYesNo" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")

        navigator.nextPage(
          ContractorUtrPage(flowId.toString),
          NormalMode,
          emptyUserAnswers
        ) mustBe contractorDetailsRoutes.AddSchemeNameYesNoController
          .onPageLoadWithId(flowId, NormalMode)
      }

      "must go from AddSchemeNameYesNoPage with id to SchemeName when Yes" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val answers =
          emptyUserAnswers.setOrException(
            AddSchemeNameYesNoPage(id),
            true
          )

        navigator.nextPage(
          AddSchemeNameYesNoPage(id),
          NormalMode,
          answers
        ) mustBe contractorDetailsRoutes.SchemeNameController
          .onPageLoadWithId(flowId, NormalMode)
      }

      "must go from AddSchemeNameYesNoPage with id to AddEmailAddressYesNo when No" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val answers =
          emptyUserAnswers.setOrException(
            AddSchemeNameYesNoPage(id),
            false
          )

        navigator.nextPage(
          AddSchemeNameYesNoPage(id),
          NormalMode,
          answers
        ) mustBe contractorDetailsRoutes.AddEmailAddressYesNoController
          .onPageLoadWithId(flowId, NormalMode)
      }

      "must go to JourneyRecovery from AddSchemeNameYesNoPage with id when unanswered" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        navigator.nextPage(
          AddSchemeNameYesNoPage(id),
          NormalMode,
          emptyUserAnswers
        ) mustBe routes.JourneyRecoveryController.onPageLoad()
      }

      "must go from SchemeNamePage with id to AddEmailAddressYesNo" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        navigator.nextPage(
          SchemeNamePage(id),
          NormalMode,
          emptyUserAnswers
        ) mustBe contractorDetailsRoutes.AddEmailAddressYesNoController
          .onPageLoadWithId(flowId, NormalMode)
      }

      "must go from AddEmailAddressYesNoPage with id to EnterContractorEmailAddress when Yes" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val answers =
          emptyUserAnswers.setOrException(
            AddEmailAddressYesNoPage(id),
            true
          )

        navigator.nextPage(
          AddEmailAddressYesNoPage(id),
          NormalMode,
          answers
        ) mustBe contractorDetailsRoutes.EnterContractorEmailAddressController
          .onPageLoadWithId(flowId, NormalMode)
      }

      "must go from AddEmailAddressYesNoPage with id to check answers when No" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val answers =
          emptyUserAnswers.setOrException(
            AddEmailAddressYesNoPage(id),
            false
          )

        navigator.nextPage(
          AddEmailAddressYesNoPage(id),
          NormalMode,
          answers
        ) mustBe contractorDetailsRoutes.ContractorDetailsCheckAnswersController
          .onPageLoadWithId(flowId)
      }

      "must go to JourneyRecovery from AddEmailAddressYesNoPage with id when unanswered" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        navigator.nextPage(
          AddEmailAddressYesNoPage(id),
          NormalMode,
          emptyUserAnswers
        ) mustBe routes.JourneyRecoveryController.onPageLoad()
      }

      "must go from EnterContractorEmailAddressPage with id to check answers" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        navigator.nextPage(
          EnterContractorEmailAddressPage(id),
          NormalMode,
          emptyUserAnswers
        ) mustBe contractorDetailsRoutes.ContractorDetailsCheckAnswersController
          .onPageLoadWithId(flowId)
      }

      "must go to review contractor details from ContractorUtrPage with id when final validations are active" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val userAnswers =
          emptyUserAnswers.setOrException(
            ContractorDetailsValidationTargetPage(id),
            ContractorDetailsValidationTarget.FileMonthlyReturn
          )

        navigator.nextPage(ContractorUtrPage(id), NormalMode, userAnswers) mustBe
          controllers.finalvalidations.routes.ContractorDetailsFinalValidationController
            .onPageLoadWithId(flowId)
      }

      "must go to review contractor details from SchemeNamePage with id when final validations are active" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val userAnswers =
          emptyUserAnswers.setOrException(
            ContractorDetailsValidationTargetPage(id),
            ContractorDetailsValidationTarget.FileMonthlyReturn
          )

        navigator.nextPage(SchemeNamePage(id), NormalMode, userAnswers) mustBe
          controllers.finalvalidations.routes.ContractorDetailsFinalValidationController
            .onPageLoadWithId(flowId)
      }

      "must go to review contractor details from EnterContractorEmailAddressPage with id when final validations are active" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val userAnswers =
          emptyUserAnswers.setOrException(
            ContractorDetailsValidationTargetPage(id),
            ContractorDetailsValidationTarget.FileMonthlyReturn
          )

        navigator.nextPage(EnterContractorEmailAddressPage(id), NormalMode, userAnswers) mustBe
          controllers.finalvalidations.routes.ContractorDetailsFinalValidationController
            .onPageLoadWithId(flowId)
      }

      "must ignore final validation targets belonging to the legacy journey or another id" in {
        val flowId  =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id      = flowId.toString
        val otherId = "22222222-2222-2222-2222-222222222222"

        val userAnswers =
          emptyUserAnswers
            .setOrException(
              ContractorDetailsValidationTargetPage,
              ContractorDetailsValidationTarget.FileMonthlyReturn
            )
            .setOrException(
              ContractorDetailsValidationTargetPage(otherId),
              ContractorDetailsValidationTarget.FileNilReturn
            )

        navigator.nextPage(ContractorUtrPage(id), NormalMode, userAnswers) mustBe
          contractorDetailsRoutes.AddSchemeNameYesNoController
            .onPageLoadWithId(flowId, NormalMode)
      }

      "must go to review contractor details with id from ContractorUtrPage for unmatched final validation" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val userAnswers =
          emptyUserAnswers.setOrException(
            ContractorDetailsValidationTargetPage(id),
            ContractorDetailsValidationTarget.ReviewUnmatchedSubcontractors
          )

        navigator.nextPage(ContractorUtrPage(id), NormalMode, userAnswers) mustBe
          controllers.finalvalidations.routes.ContractorDetailsFinalValidationController
            .onPageLoadWithId(flowId)
      }
    }

    "in CheckMode" - {

      "must go to IndexController for an unknown page" in {
        case object UnknownPage extends Page
        navigator.nextPage(UnknownPage, CheckMode, UserAnswers("id")) mustEqual
          routes.IndexController.onPageLoad()
      }

      "must go from ContractorUtrPage to check answers" in {
        navigator.nextPage(ContractorUtrPage, CheckMode, emptyUserAnswers) mustEqual
          contractorDetailsRoutes.ContractorDetailsCheckAnswersController.onPageLoad()
      }

      "must go from AddSchemeNameYesNoPage to SchemeName in CheckMode when Yes" in {
        val answers = emptyUserAnswers.set(AddSchemeNameYesNoPage, true).success.value
        navigator.nextPage(AddSchemeNameYesNoPage, CheckMode, answers) mustEqual
          contractorDetailsRoutes.SchemeNameController.onPageLoad(CheckMode)
      }

      "must go from AddSchemeNameYesNoPage to check answers when No" in {
        val answers = emptyUserAnswers.set(AddSchemeNameYesNoPage, false).success.value
        navigator.nextPage(AddSchemeNameYesNoPage, CheckMode, answers) mustEqual
          contractorDetailsRoutes.ContractorDetailsCheckAnswersController.onPageLoad()
      }

      "must go from SchemeNamePage to check answers" in {
        navigator.nextPage(SchemeNamePage, CheckMode, emptyUserAnswers) mustEqual
          contractorDetailsRoutes.ContractorDetailsCheckAnswersController.onPageLoad()
      }

      "must go from AddEmailAddressYesNoPage to EnterContractorEmailAddress in CheckMode when Yes" in {
        val answers = emptyUserAnswers.set(AddEmailAddressYesNoPage, true).success.value
        navigator.nextPage(AddEmailAddressYesNoPage, CheckMode, answers) mustEqual
          contractorDetailsRoutes.EnterContractorEmailAddressController.onPageLoad(CheckMode)
      }

      "must go from AddEmailAddressYesNoPage to check answers when No" in {
        val answers = emptyUserAnswers.set(AddEmailAddressYesNoPage, false).success.value
        navigator.nextPage(AddEmailAddressYesNoPage, CheckMode, answers) mustEqual
          contractorDetailsRoutes.ContractorDetailsCheckAnswersController.onPageLoad()
      }

      "must go from EnterContractorEmailAddressPage to check answers" in {
        navigator.nextPage(EnterContractorEmailAddressPage, CheckMode, emptyUserAnswers) mustEqual
          contractorDetailsRoutes.ContractorDetailsCheckAnswersController.onPageLoad()
      }

      "must go from ContractorUtrPage with id to check answers" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        navigator.nextPage(
          ContractorUtrPage(id),
          CheckMode,
          emptyUserAnswers
        ) mustBe contractorDetailsRoutes.ContractorDetailsCheckAnswersController
          .onPageLoadWithId(flowId)
      }

      "must go from AddSchemeNameYesNoPage with id to SchemeName when Yes" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val answers =
          emptyUserAnswers.setOrException(
            AddSchemeNameYesNoPage(id),
            true
          )

        navigator.nextPage(
          AddSchemeNameYesNoPage(id),
          CheckMode,
          answers
        ) mustBe contractorDetailsRoutes.SchemeNameController
          .onPageLoadWithId(flowId, CheckMode)
      }

      "must go from AddSchemeNameYesNoPage with id to check answers when No" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val answers =
          emptyUserAnswers.setOrException(
            AddSchemeNameYesNoPage(id),
            false
          )

        navigator.nextPage(
          AddSchemeNameYesNoPage(id),
          CheckMode,
          answers
        ) mustBe contractorDetailsRoutes.ContractorDetailsCheckAnswersController
          .onPageLoadWithId(flowId)
      }

      "must go from SchemeNamePage with id to check answers" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        navigator.nextPage(
          SchemeNamePage(id),
          CheckMode,
          emptyUserAnswers
        ) mustBe contractorDetailsRoutes.ContractorDetailsCheckAnswersController
          .onPageLoadWithId(flowId)
      }

      "must go from AddEmailAddressYesNoPage with id to EnterContractorEmailAddress when Yes" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val answers =
          emptyUserAnswers.setOrException(
            AddEmailAddressYesNoPage(id),
            true
          )

        navigator.nextPage(
          AddEmailAddressYesNoPage(id),
          CheckMode,
          answers
        ) mustBe contractorDetailsRoutes.EnterContractorEmailAddressController
          .onPageLoadWithId(flowId, CheckMode)
      }

      "must go from AddEmailAddressYesNoPage with id to check answers when No" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val answers =
          emptyUserAnswers.setOrException(
            AddEmailAddressYesNoPage(id),
            false
          )

        navigator.nextPage(
          AddEmailAddressYesNoPage(id),
          CheckMode,
          answers
        ) mustBe contractorDetailsRoutes.ContractorDetailsCheckAnswersController
          .onPageLoadWithId(flowId)
      }

      "must go from EnterContractorEmailAddressPage with id to check answers" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        navigator.nextPage(
          EnterContractorEmailAddressPage(id),
          CheckMode,
          emptyUserAnswers
        ) mustBe contractorDetailsRoutes.ContractorDetailsCheckAnswersController
          .onPageLoadWithId(flowId)
      }
    }

    "in AmendMode" - {

      "must go from ContractorUtrPage to check answers" in {
        navigator.nextPage(ContractorUtrPage, AmendMode, emptyUserAnswers) mustEqual
          contractorDetailsRoutes.ContractorDetailsCheckAnswersController.onPageLoad()
      }

      "must go from AddSchemeNameYesNoPage to SchemeName in CheckMode when Yes" in {
        val answers = emptyUserAnswers.set(AddSchemeNameYesNoPage, true).success.value
        navigator.nextPage(AddSchemeNameYesNoPage, AmendMode, answers) mustEqual
          contractorDetailsRoutes.SchemeNameController.onPageLoad(CheckMode)
      }

      "must go from ContractorUtrPage with id to check answers" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        navigator.nextPage(
          ContractorUtrPage(id),
          AmendMode,
          emptyUserAnswers
        ) mustBe contractorDetailsRoutes.ContractorDetailsCheckAnswersController
          .onPageLoadWithId(flowId)
      }

      "must go from AddSchemeNameYesNoPage with id to SchemeName in CheckMode when Yes" in {
        val flowId =
          java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
        val id     = flowId.toString

        val answers =
          emptyUserAnswers.setOrException(
            AddSchemeNameYesNoPage(id),
            true
          )

        navigator.nextPage(
          AddSchemeNameYesNoPage(id),
          AmendMode,
          answers
        ) mustBe contractorDetailsRoutes.SchemeNameController
          .onPageLoadWithId(flowId, CheckMode)
      }
    }

    "must implement ContractorDetailsJourney" in {
      ContractorUtrPage mustBe a[ContractorDetailsJourney]
    }
  }
}
