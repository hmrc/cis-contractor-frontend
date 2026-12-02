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

package navigation.add

import base.SpecBase
import controllers.routes
import models.contact.ContactMethodOptions
import models.add.{IndividualNamesOptions, SubcontractorName}
import models.{AmendMode, CheckMode, NormalMode, UserAnswers}
import pages.Page
import pages.QuestionPage
import pages.add.*
import play.api.libs.json.JsPath

class IndividualNavigatorSpec extends SpecBase {

  val navigator                    = new IndividualNavigator
  private lazy val journeyRecovery = routes.JourneyRecoveryController.onPageLoad()
  private lazy val CYA             = controllers.add.routes.CheckYourAnswersController.onPageLoad()
  private lazy val AmendCYA        = controllers.amend.routes.AmendIndividualCheckYourAnswersController.onPageLoad()

  "IndividualNavigator" - {

    "in Normal mode" - {

      "must go from a page that doesn't exist in the route map to Index" in {

        case object UnknownPage extends Page
        navigator.nextPage(UnknownPage, NormalMode, UserAnswers("id")) mustBe routes.IndexController.onPageLoad()
      }

      "must go from IndividualNamesOptionsPage" - {

        "to SubcontractorName when only SubcontractorName is selected in IndividualNamesOptions" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName)
              )
          ) mustBe controllers.add.routes.SubcontractorNameController
            .onPageLoad(NormalMode)
        }

        "to SubcontractorName when SubcontractorName and TradingName is selected in IndividualNamesOptions" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )
          ) mustBe controllers.add.routes.SubcontractorNameController
            .onPageLoad(NormalMode)
        }

        "to TradingNameOfSubcontractor when only TradingName is selected in IndividualNamesOptions" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.TradingName)
              )
          ) mustBe controllers.add.routes.TradingNameOfSubcontractorController
            .onPageLoad(NormalMode)
        }

        "to SubcontractorName WithId when only SubcontractorName is selected" in {
          val id = "11111111-1111-1111-1111-111111111111"
          navigator.nextPage(
            IndividualNamesOptionsPage(id),
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage(id),
                Set(IndividualNamesOptions.SubcontractorName)
              )
          ) mustBe controllers.add.routes.SubcontractorNameController
            .onPageLoadWithId(java.util.UUID.fromString(id), NormalMode)
        }

        "to SubcontractorName WithId when SubcontractorName and TradingName are selected" in {
          val id = "11111111-1111-1111-1111-111111111111"
          navigator.nextPage(
            IndividualNamesOptionsPage(id),
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage(id),
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )
          ) mustBe controllers.add.routes.SubcontractorNameController
            .onPageLoadWithId(java.util.UUID.fromString(id), NormalMode)
        }

        "to TradingName WithId when only TradingName is selected" in {
          val id = "11111111-1111-1111-1111-111111111111"
          navigator.nextPage(
            IndividualNamesOptionsPage(id),
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage(id),
                Set(IndividualNamesOptions.TradingName)
              )
          ) mustBe controllers.add.routes.TradingNameOfSubcontractorController
            .onPageLoadWithId(java.util.UUID.fromString(id), NormalMode)
        }

        "to JourneyRecoveryPage Page when IndividualContactMethodOptions answer is not present" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            NormalMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }
      }

      "must go from SubcontractorNamePage" - {

        "to SubAddressYesNoPage when only SubcontractorName is selected in IndividualNamesOptions" in {
          navigator.nextPage(
            SubcontractorNamePage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName)
              )
          ) mustBe controllers.add.routes.SubAddressYesNoController
            .onPageLoad(NormalMode)
        }

        "to TradingNameOfSubcontractor when SubcontractorName and TradingName is selected in IndividualNamesOptions" in {
          navigator.nextPage(
            SubcontractorNamePage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )
          ) mustBe controllers.add.routes.TradingNameOfSubcontractorController
            .onPageLoad(NormalMode)
        }

        "to JourneyRecoveryPage Page when IndividualContactMethodOptions answer is not present" in {
          navigator.nextPage(
            SubcontractorNamePage,
            NormalMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }
      }

      "must go from a TradingNameOfSubcontractorPage to SubAddressYesNoPage" in {
        navigator.nextPage(
          TradingNameOfSubcontractorPage,
          NormalMode,
          UserAnswers("id")
        ) mustBe controllers.add.routes.SubAddressYesNoController.onPageLoad(NormalMode)
      }

      "must go from a SubAddressYesNoPage to AddressOfSubcontractorPage when true" in {
        navigator.nextPage(
          SubAddressYesNoPage,
          NormalMode,
          emptyUserAnswers.setOrException(SubAddressYesNoPage, true)
        ) mustBe controllers.add.routes.AddressOfSubcontractorController
          .redirectToAddressLookup(NormalMode, None)
      }

      "must go from a SubAddressYesNoPage to AddIndividualContactMethodsYesNoController when false" in {
        navigator.nextPage(
          SubAddressYesNoPage,
          NormalMode,
          emptyUserAnswers.setOrException(SubAddressYesNoPage, false)
        ) mustBe controllers.add.routes.AddIndividualContactMethodsYesNoController.onPageLoad(NormalMode)
      }

      "must go from a SubAddressYesNoPage to journey recovery when incomplete info provided" in {
        navigator.nextPage(
          SubAddressYesNoPage,
          NormalMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from a NationalInsuranceNumberYesNoPage to SubNationalInsuranceNumberPage when true" in {
        navigator.nextPage(
          NationalInsuranceNumberYesNoPage,
          NormalMode,
          emptyUserAnswers.setOrException(NationalInsuranceNumberYesNoPage, true)
        ) mustBe controllers.add.routes.SubNationalInsuranceNumberController.onPageLoad(NormalMode)
      }

      "must go from a NationalInsuranceNumberYesNoPage to WorksReferenceNumberYesNoPage when false" in {
        navigator.nextPage(
          NationalInsuranceNumberYesNoPage,
          NormalMode,
          emptyUserAnswers.setOrException(NationalInsuranceNumberYesNoPage, false)
        ) mustBe controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoad(NormalMode)
      }

      "must go from a NationalInsuranceNumberYesNoPage to journey recovery when incomplete info provided" in {
        navigator.nextPage(
          NationalInsuranceNumberYesNoPage,
          NormalMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from a SubNationalInsuranceNumberPage to WorksReferenceNumberYesNoPage" in {
        navigator.nextPage(
          SubNationalInsuranceNumberPage,
          NormalMode,
          UserAnswers("id")
        ) mustBe controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoad(NormalMode)
      }

      "must go from a UniqueTaxpayerReferenceYesNoPage to SubcontractorsUniqueTaxpayerReferencePage when true" in {
        navigator.nextPage(
          UniqueTaxpayerReferenceYesNoPage,
          NormalMode,
          emptyUserAnswers.setOrException(UniqueTaxpayerReferenceYesNoPage, true)
        ) mustBe controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onPageLoad(NormalMode)
      }

      "must go from a UniqueTaxpayerReferenceYesNoPage to NationalInsuranceNumberYesNoPage when false" in {
        navigator.nextPage(
          UniqueTaxpayerReferenceYesNoPage,
          NormalMode,
          emptyUserAnswers.setOrException(UniqueTaxpayerReferenceYesNoPage, false)
        ) mustBe controllers.add.routes.NationalInsuranceNumberYesNoController.onPageLoad(NormalMode)
      }

      "must go from a UniqueTaxpayerReferenceYesNoPage to journey recovery when incomplete info provided" in {
        navigator.nextPage(
          UniqueTaxpayerReferenceYesNoPage,
          NormalMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from a SubcontractorsUniqueTaxpayerReferencePage to NationalInsuranceNumberYesNoController" in {
        navigator.nextPage(
          SubcontractorsUniqueTaxpayerReferencePage,
          NormalMode,
          UserAnswers("id")
        ) mustBe controllers.add.routes.NationalInsuranceNumberYesNoController.onPageLoad(NormalMode)
      }

      "must go from a WorksReferenceNumberYesNoPage to WorksReferenceNumberPage when true" in {
        navigator.nextPage(
          WorksReferenceNumberYesNoPage,
          NormalMode,
          emptyUserAnswers.setOrException(WorksReferenceNumberYesNoPage, true)
        ) mustBe controllers.add.routes.WorksReferenceNumberController.onPageLoad(NormalMode)
      }

      "must go from a WorksReferenceNumberYesNoPage to CYA when false" in {
        val ua =
          emptyUserAnswers
            .setOrException(WorksReferenceNumberYesNoPage, false)

        val navigator = new IndividualNavigator
        navigator.nextPage(
          WorksReferenceNumberYesNoPage,
          NormalMode,
          ua
        ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
      }

      "must go from a WorksReferenceNumberYesNoPage to journey recovery when incomplete info provided" in {
        navigator.nextPage(
          WorksReferenceNumberYesNoPage,
          NormalMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from a WorksReferenceNumberPage to CYA" in {
        navigator.nextPage(
          WorksReferenceNumberPage,
          NormalMode,
          UserAnswers("id")
        ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
      }

      "must go from IndividualEmailAddressPage" - {

        "to IndividualPhoneNumberPage when Phone is selected in IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
          ) mustBe controllers.add.routes.IndividualPhoneNumberController
            .onPageLoad(NormalMode)
        }

        "to IndividualMobileNumberPage when Mobile is selected in IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Mobile)
              )
          ) mustBe controllers.add.routes.IndividualMobileNumberController
            .onPageLoad(NormalMode)
        }

        "to UniqueTaxpayerReferenceYesNoPage Page when only Email is selected in IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email)
              )
          ) mustBe controllers.add.routes.UniqueTaxpayerReferenceYesNoController
            .onPageLoad(NormalMode)
        }

        "to JourneyRecoveryPage Page when IndividualContactMethodOptions answer is not present" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            NormalMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }

        "to JourneyRecoveryPage when Email is not in the selected IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
          ) mustBe journeyRecovery
        }

      }

      "must go from IndividualPhoneNumberPage" - {
        "to IndividualMobileNumberPage when Mobile is selected in IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
          ) mustBe controllers.add.routes.IndividualMobileNumberController
            .onPageLoad(NormalMode)
        }

        "to UniqueTaxpayerReferenceYesNoController Page when Mobile is not selected in IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone)
              )
          ) mustBe controllers.add.routes.UniqueTaxpayerReferenceYesNoController
            .onPageLoad(NormalMode)
        }

        "to JourneyRecoveryPage Page when IndividualContactMethodOptions answer is not present" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            NormalMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }

        "to JourneyRecoveryPage when Phone is not in the selected IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Mobile)
              )
          ) mustBe journeyRecovery
        }
      }

      "must go from IndividualMobileNumberPage" - {
        "to IndividualHasUtrYesNo Page when PIndividualContactMethodOptions is present" in {
          navigator.nextPage(
            IndividualMobileNumberPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
          ) mustBe controllers.add.routes.UniqueTaxpayerReferenceYesNoController
            .onPageLoad(NormalMode)
        }

        "to JourneyRecoveryPage Page when IndividualContactMethodOptions answer is not present" in {
          navigator.nextPage(
            IndividualMobileNumberPage,
            NormalMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }

        "to JourneyRecoveryPage when Mobile is not in the selected IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualMobileNumberPage,
            NormalMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone)
              )
          ) mustBe journeyRecovery
        }
      }
    }

    "in Amend mode" - {

      "must go from a page that doesn't exist in the edit route map to CheckYourAnswers" in {
        case object UnknownPage extends Page
        navigator.nextPage(
          UnknownPage,
          AmendMode,
          UserAnswers("id")
        ) mustBe AmendCYA
      }

      val name        = SubcontractorName("John", Some("Paul"), "Smith")
      val tradingName = "ABC Ltd"

      "must go from IndividualNamesOptions" - {

        "to AmendIndividualRemoveDetailYesNo Page (trading-name) when answer is SubcontractorName and SubcontractorName and TradingName are answered" in {
          val ua =
            emptyUserAnswers
              .set(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName)
              )
              .success
              .value
              .set(SubcontractorNamePage, name)
              .success
              .value
              .set(TradingNameOfSubcontractorPage, tradingName)
              .success
              .value

          navigator.nextPage(
            IndividualNamesOptionsPage,
            AmendMode,
            ua
          ) mustBe controllers.amend.routes.AmendIndividualRemoveDetailYesNoController.onPageLoad("trading-name")
        }

        "to AmendIndividualRemoveDetailYesNo Page (subcontractor-name) when answer is TradingName and SubcontractorName and TradingName are answered" in {
          val ua =
            emptyUserAnswers
              .set(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.TradingName)
              )
              .success
              .value
              .set(SubcontractorNamePage, name)
              .success
              .value
              .set(TradingNameOfSubcontractorPage, tradingName)
              .success
              .value

          navigator.nextPage(
            IndividualNamesOptionsPage,
            AmendMode,
            ua
          ) mustBe controllers.amend.routes.AmendIndividualRemoveDetailYesNoController.onPageLoad("subcontractor-name")
        }

        "to Amend CYA when answer is SubcontractorName and subcontractor name already answered" in {
          val ua =
            emptyUserAnswers
              .set(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName)
              )
              .success
              .value
              .set(SubcontractorNamePage, name)
              .success
              .value

          navigator.nextPage(
            IndividualNamesOptionsPage,
            AmendMode,
            ua
          ) mustBe AmendCYA
        }

        "to Amend CYA when answer is TradingName and trading name already answered" in {
          val ua =
            emptyUserAnswers
              .set(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.TradingName)
              )
              .success
              .value
              .set(TradingNameOfSubcontractorPage, tradingName)
              .success
              .value

          navigator.nextPage(
            IndividualNamesOptionsPage,
            AmendMode,
            ua
          ) mustBe AmendCYA
        }

        "to SubcontractorNamePage when answer is SubcontractorName and subcontractor name is not answered" in {
          val ua =
            emptyUserAnswers
              .set(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName)
              )
              .success
              .value

          navigator.nextPage(
            IndividualNamesOptionsPage,
            AmendMode,
            ua
          ) mustBe controllers.add.routes.SubcontractorNameController.onPageLoad(AmendMode)
        }

        "to SubcontractorNamePage when both name options are selected and subcontractor name is not answered" in {
          val ua =
            emptyUserAnswers
              .set(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )
              .success
              .value

          navigator.nextPage(
            IndividualNamesOptionsPage,
            AmendMode,
            ua
          ) mustBe controllers.add.routes.SubcontractorNameController.onPageLoad(AmendMode)
        }

        "to TradingNameOfSubcontractor when answer is TradingName and trading name is not answered" in {
          val ua =
            emptyUserAnswers
              .set(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.TradingName)
              )
              .success
              .value

          navigator.nextPage(
            IndividualNamesOptionsPage,
            AmendMode,
            ua
          ) mustBe controllers.add.routes.TradingNameOfSubcontractorController
            .onPageLoad(AmendMode)
        }

        "to JourneyRecovery when IndividualNamesOptionsPage answer is missing" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            AmendMode,
            emptyUserAnswers
          ) mustBe journeyRecovery
        }
      }

      "must go from SubcontractorNamePage" - {
        "to Amend CYA when IndividualNamesOptionsPage only selected SubcontractorName" in {
          navigator.nextPage(
            SubcontractorNamePage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName)
              )
          ) mustBe AmendCYA
        }

        "to Amend CYA when both name options are selected in IndividualNamesOptionsPage and trading name is answered" in {
          navigator.nextPage(
            SubcontractorNamePage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )
              .setOrException(
                TradingNameOfSubcontractorPage,
                tradingName
              )
          ) mustBe AmendCYA
        }

        "to TradingNameOfSubcontractor page when both name options are selected in IndividualNamesOptionsPage and trading name is not answered" in {
          navigator.nextPage(
            SubcontractorNamePage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )
          ) mustBe controllers.add.routes.TradingNameOfSubcontractorController
            .onPageLoad(AmendMode)
        }

        "to JourneyRecovery when IndividualNamesOptionsPage answer is missing" in {
          navigator.nextPage(
            SubcontractorNamePage,
            AmendMode,
            emptyUserAnswers
          ) mustBe journeyRecovery
        }
      }

      "must go from TradingNameOfSubcontractor to Amend CYA" in {
        navigator.nextPage(
          TradingNameOfSubcontractorPage,
          AmendMode,
          emptyUserAnswers
        ) mustBe AmendCYA
      }

      "must go from WorksReferenceNumberYesNoPage to WorksReferenceNumberPage when true and no work reference number exists" in {
        val ua =
          emptyUserAnswers.setOrException(WorksReferenceNumberYesNoPage, true)

        navigator.nextPage(
          WorksReferenceNumberYesNoPage,
          AmendMode,
          ua
        ) mustBe controllers.add.routes.WorksReferenceNumberController.onPageLoad(AmendMode)
      }

      "must go from WorksReferenceNumberYesNoPage to amend CYA page when true and work reference number already exists" in {
        val ua =
          emptyUserAnswers
            .setOrException(WorksReferenceNumberYesNoPage, true)
            .setOrException(WorksReferenceNumberPage, "wrn-1")

        navigator.nextPage(
          WorksReferenceNumberYesNoPage,
          AmendMode,
          ua
        ) mustBe AmendCYA
      }

      "must go from WorksReferenceNumberYesNoPage to amend CYA page when false" in {
        val ua =
          emptyUserAnswers.setOrException(WorksReferenceNumberYesNoPage, false)

        navigator.nextPage(
          WorksReferenceNumberYesNoPage,
          AmendMode,
          ua
        ) mustBe AmendCYA
      }

      "must go from WorksReferenceNumberYesNoPage to JourneyRecovery when answer is missing" in {
        navigator.nextPage(
          WorksReferenceNumberYesNoPage,
          AmendMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from AddIndividualContactMethodsYesNoPage to amend CYA when answer is No" in {
        val answers = emptyUserAnswers.set(AddIndividualContactMethodsYesNoPage, false).success.value

        navigator.nextPage(
          AddIndividualContactMethodsYesNoPage,
          AmendMode,
          answers
        ) mustBe AmendCYA
      }

      "to IndividualContactMethodOptions page when answer is Yes and IndividualContactMethodOptions not yet answered" in {
        val answers = emptyUserAnswers.setOrException(AddIndividualContactMethodsYesNoPage, true)

        navigator.nextPage(
          AddIndividualContactMethodsYesNoPage,
          AmendMode,
          answers
        ) mustBe controllers.add.routes.IndividualContactMethodOptionsController.onPageLoad(AmendMode)
      }

      "to amend CYA when answer is Yes and IndividualContactMethodOptions already answered" in {
        val answers = emptyUserAnswers
          .setOrException(AddIndividualContactMethodsYesNoPage, true)
          .setOrException(
            IndividualContactMethodOptionsPage,
            Set(ContactMethodOptions.Email, ContactMethodOptions.Phone)
          )

        navigator.nextPage(
          AddIndividualContactMethodsYesNoPage,
          AmendMode,
          answers
        ) mustBe AmendCYA
      }

      "must go from IndividualEmailAddressPage to amend CYA when contact methods is email and email is provided" in {
        navigator.nextPage(
          IndividualEmailAddressPage,
          AmendMode,
          emptyUserAnswers
            .setOrException(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Email)
            )
            .setOrException(
              IndividualEmailAddressPage,
              "test@test.com"
            )
        ) mustBe AmendCYA
      }

      "must go from IndividualEmailAddressPage to journey recovery for empty answers" in {
        navigator.nextPage(
          IndividualEmailAddressPage,
          AmendMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from IndividualMobileNumberPage to amend cya when contact method is Mobile, and mobile number exists" in {
        navigator.nextPage(
          IndividualMobileNumberPage,
          AmendMode,
          emptyUserAnswers
            .setOrException(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Mobile)
            )
            .setOrException(
              IndividualMobileNumberPage,
              "07123456789"
            )
        ) mustBe AmendCYA
      }

      "to CYA when answer is No" in {
        val answers = emptyUserAnswers.set(AddIndividualContactMethodsYesNoPage, false).success.value

        navigator.nextPage(
          AddIndividualContactMethodsYesNoPage,
          AmendMode,
          answers
        ) mustBe AmendCYA
      }

      "to JourneyRecovery when answer is not present" in {
        navigator.nextPage(
          AddIndividualContactMethodsYesNoPage,
          AmendMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from IndividualContactMethodOptions" - {
        "to IndividualEmailAddressPage when Email is selected and Email answer not exist" in {
          val answers = emptyUserAnswers
            .set(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Email)
            )
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            AmendMode,
            answers
          ) mustBe controllers.add.routes.IndividualEmailAddressController.onPageLoad(AmendMode)
        }

        "to IndividualEmailAddressPage when Email, Phone and Mobile are selected and no Email answer not exist" in {
          val answers = emptyUserAnswers
            .set(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
            )
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            AmendMode,
            answers
          ) mustBe controllers.add.routes.IndividualEmailAddressController.onPageLoad(AmendMode)
        }

        "to CYA when only Email is selected and Email answer exists" in {
          val answers = emptyUserAnswers
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email))
            .success
            .value
            .set(IndividualEmailAddressPage, "test@test.com")
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            AmendMode,
            answers
          ) mustBe AmendCYA
        }

        "to IndividualPhoneNumberPage when Phone is selected (Email is not selected) and Phone answer not exists" in {
          val answers = emptyUserAnswers
            .set(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Phone)
            )
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            AmendMode,
            answers
          ) mustBe controllers.add.routes.IndividualPhoneNumberController.onPageLoad(AmendMode)
        }

        "to CYA when only Phone is selected and Phone answer exists" in {
          val answers = emptyUserAnswers
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Phone))
            .success
            .value
            .set(IndividualPhoneNumberPage, "01234567890")
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            AmendMode,
            answers
          ) mustBe AmendCYA
        }

        "to CYA when only Mobile is selected and Mobile answer exists" in {
          val answers = emptyUserAnswers
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Mobile))
            .success
            .value
            .set(IndividualMobileNumberPage, "01234567890")
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            AmendMode,
            answers
          ) mustBe AmendCYA
        }

        "to IndividualPhoneNumberPage when Email and Phone are selected and Email answer exists, Phone answer not exists" in {
          val answers = emptyUserAnswers
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email, ContactMethodOptions.Phone))
            .success
            .value
            .set(IndividualEmailAddressPage, "test@test.com")
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            AmendMode,
            answers
          ) mustBe controllers.add.routes.IndividualPhoneNumberController.onPageLoad(AmendMode)
        }

        "to IndividualMobileNumberPage when Email, Phone and Mobile are selected and Email and Phone answer exists, Mobile answer not exists" in {
          val answers = emptyUserAnswers
            .set(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
            )
            .success
            .value
            .set(IndividualEmailAddressPage, "test@test.com")
            .success
            .value
            .set(IndividualPhoneNumberPage, "01234567890")
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            AmendMode,
            answers
          ) mustBe controllers.add.routes.IndividualMobileNumberController.onPageLoad(AmendMode)
        }

        "to JourneyRecovery when answer is not present" in {
          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            AmendMode,
            emptyUserAnswers
          ) mustBe journeyRecovery
        }
      }

      "must go from AddIndividualContactMethodsYesNo" - {
        "to IndividualContactMethodOptionsController page when answer is Yes" in {
          val answers = emptyUserAnswers.set(AddIndividualContactMethodsYesNoPage, true).success.value

          navigator.nextPage(
            AddIndividualContactMethodsYesNoPage,
            AmendMode,
            answers
          ) mustBe controllers.add.routes.IndividualContactMethodOptionsController
            .onPageLoad(AmendMode)
        }

        "to CYA when answer is No" in {
          val answers = emptyUserAnswers.set(AddIndividualContactMethodsYesNoPage, false).success.value

          navigator.nextPage(
            AddIndividualContactMethodsYesNoPage,
            AmendMode,
            answers
          ) mustBe AmendCYA
        }

        "to JourneyRecovery when answer is not present" in {
          navigator.nextPage(
            AddIndividualContactMethodsYesNoPage,
            AmendMode,
            emptyUserAnswers
          ) mustBe journeyRecovery
        }
      }
      "must go from IndividualEmailAddressPage" - {

        "to IndividualCheckYourAnswers when no missing ContactMethodOptions answer" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualPhoneNumberPage, "1234567")
              .setOrException(IndividualMobileNumberPage, "1234567")
          ) mustBe AmendCYA
        }

        "to IndividualPhoneNumberPage when IndividualPhoneNumber is missing from ContactMethodOptions answer" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualMobileNumberPage, "1234567")
          ) mustBe controllers.add.routes.IndividualPhoneNumberController.onPageLoad(AmendMode)
        }

        "to IndividualMobileNumberPage when IndividualMobileNumber is missing from ContactMethodOptions answer" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualPhoneNumberPage, "1234567")
          ) mustBe controllers.add.routes.IndividualMobileNumberController.onPageLoad(AmendMode)
        }

        "to JourneyRecovery when IndividualContactMethodOptions answer is not present" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            AmendMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }

        "to JourneyRecovery when Email is not in the selected IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
          ) mustBe journeyRecovery
        }
      }

      "must go from IndividualPhoneNumberPage" - {

        "to CheckYourAnswers when no missing ContactMethodOptions answer" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualPhoneNumberPage, "1234567")
              .setOrException(IndividualMobileNumberPage, "1234567")
          ) mustBe AmendCYA
        }

        "to IndividualMobileNumberPage when IndividualMobileNumber is missing from ContactMethodOptions answer" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualPhoneNumberPage, "1234567")
          ) mustBe controllers.add.routes.IndividualMobileNumberController.onPageLoad(AmendMode)
        }

        "to JourneyRecovery when IndividualContactMethodOptions answer is not present" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            AmendMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }

        "to JourneyRecovery when Phone is not in the selected IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Mobile)
              )
          ) mustBe journeyRecovery
        }
      }

      "must go from IndividualMobileNumberPage" - {

        "to CheckYourAnswers" in {
          navigator.nextPage(
            IndividualMobileNumberPage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualPhoneNumberPage, "1234567")
              .setOrException(IndividualMobileNumberPage, "1234567")
          ) mustBe AmendCYA
        }

        "to JourneyRecovery when IndividualContactMethodOptions answer is not present" in {
          navigator.nextPage(
            IndividualMobileNumberPage,
            AmendMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }

        "to JourneyRecovery when Mobile is not in the selected IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualMobileNumberPage,
            AmendMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone)
              )
          ) mustBe journeyRecovery
        }
      }

      "must go from a SubAddressYesNoPage to CYA page when false" in {
        navigator.nextPage(
          SubAddressYesNoPage,
          AmendMode,
          emptyUserAnswers.setOrException(SubAddressYesNoPage, false)
        ) mustBe AmendCYA
      }

      "to the address lookup on-ramp when answer is Yes and AddressOfSubcontractorPage is not answered before" in {
        val answers = emptyUserAnswers.set(SubAddressYesNoPage, true).success.value

        navigator.nextPage(
          SubAddressYesNoPage,
          AmendMode,
          answers
        ) mustBe controllers.add.routes.AddressOfSubcontractorController.redirectToAmendAddressLookup()

      }

      "must go from SubAddressYesNoPage to journeyRecovery when true and AddressOfSubcontractorPage is already answered" in {
        val addressSample = models.address.Address(
          addressLine1 = "10 Example Street",
          addressLine2 = Some("Suite 2"),
          addressLine3 = Some("Newcastle"),
          addressLine4 = Some("Tyne & Wear"),
          postcode = Some("NE1 1AA"),
          country = Some(models.address.Country(Some("GB"), Some("United Kingdom")))
        )

        val ua     =
          emptyUserAnswers
            .set(SubAddressYesNoPage, true)
            .success
            .value
            .set(AddressOfSubcontractorPage, addressSample)
            .success
            .value
        val result = navigator.nextPage(SubAddressYesNoPage, AmendMode, ua)
        result mustBe controllers.add.routes.AddressOfSubcontractorController.redirectToAmendAddressLookup()
      }

      "must go from a SubAddressYesNoPage to journey recovery page when incomplete info provided" in {
        navigator.nextPage(
          SubAddressYesNoPage,
          AmendMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }
      "must go from a NationalInsuranceNumberYesNoPage to CYA page when false" in {
        navigator.nextPage(
          NationalInsuranceNumberYesNoPage,
          AmendMode,
          emptyUserAnswers.setOrException(NationalInsuranceNumberYesNoPage, false)
        ) mustBe AmendCYA
      }

      "must go from a NationalInsuranceNumberYesNoPage to journey recovery page when incomplete info provided" in {
        navigator.nextPage(
          NationalInsuranceNumberYesNoPage,
          AmendMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from a NationalInsuranceNumberYesNoPage to next page when true" in {
        navigator.nextPage(
          NationalInsuranceNumberYesNoPage,
          AmendMode,
          emptyUserAnswers.setOrException(NationalInsuranceNumberYesNoPage, true)
        ) mustBe controllers.add.routes.SubNationalInsuranceNumberController.onPageLoad(AmendMode)
      }

      "must go from SubNationalInsuranceNumberPage to Amend CYA" in {
        navigator.nextPage(
          SubNationalInsuranceNumberPage,
          AmendMode,
          emptyUserAnswers.setOrException(
            SubNationalInsuranceNumberPage,
            "AB123456C"
          )
        ) mustBe AmendCYA
      }

      "must go from UniqueTaxpayerReferenceYesNoPage to SubcontractorsUniqueTaxpayerReferencePage when true and no utr exists" in {
        val ua =
          emptyUserAnswers.setOrException(UniqueTaxpayerReferenceYesNoPage, true)

        navigator.nextPage(
          UniqueTaxpayerReferenceYesNoPage,
          AmendMode,
          ua
        ) mustBe controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onPageLoad(AmendMode)
      }

      "must go from UniqueTaxpayerReferenceYesNoPage to JourneyRecovery when true and utr already exists" in {
        val ua =
          emptyUserAnswers
            .setOrException(UniqueTaxpayerReferenceYesNoPage, true)
            .setOrException(SubcontractorsUniqueTaxpayerReferencePage, "utr-1")

        navigator.nextPage(
          UniqueTaxpayerReferenceYesNoPage,
          AmendMode,
          ua
        ) mustBe AmendCYA
      }

      "must go from UniqueTaxpayerReferenceYesNoPage to JourneyRecovery when false" in {
        val ua =
          emptyUserAnswers.setOrException(UniqueTaxpayerReferenceYesNoPage, false)

        navigator.nextPage(
          UniqueTaxpayerReferenceYesNoPage,
          AmendMode,
          ua
        ) mustBe AmendCYA
      }

      "must go from UniqueTaxpayerReferenceYesNoPage to JourneyRecovery when answer is missing" in {
        navigator.nextPage(
          UniqueTaxpayerReferenceYesNoPage,
          AmendMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from a SubcontractorsUniqueTaxpayerReferencePage to journey recovery page" in {
        navigator.nextPage(
          SubcontractorsUniqueTaxpayerReferencePage,
          AmendMode,
          UserAnswers("id")
        ) mustBe AmendCYA
      }
    }

    "in Check mode" - {

      val subcontractorName = SubcontractorName(
        firstName = "John",
        middleName = Some("Paul"),
        lastName = "Smith"
      )

      val tradingName = "Test Trading"

      "must go from a page that doesn't exist in the edit route map to CheckYourAnswers" in {

        case object UnknownPage extends Page
        navigator.nextPage(
          UnknownPage,
          CheckMode,
          UserAnswers("id")
        ) mustBe controllers.add.routes.CheckYourAnswersController
          .onPageLoad()
      }

      "must go from IndividualNamesOptionsPage" - {

        "to redirect to CYA in when all selected name options already have answers" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )
              .setOrException(SubcontractorNamePage, subcontractorName)
              .setOrException(TradingNameOfSubcontractorPage, tradingName)
          ) mustBe CYA
        }

        "to redirect to CYA in when SubcontractorName option is selected and SubcontractorName is answered" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName)
              )
              .setOrException(SubcontractorNamePage, subcontractorName)
          ) mustBe CYA
        }

        "to redirect to CYA in when tradingName option is selected and TradingNameOfSubcontractor is answered" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.TradingName)
              )
              .setOrException(TradingNameOfSubcontractorPage, tradingName)
          ) mustBe CYA
        }

        "must redirect to the SubcontractorName page when SubcontractorName has no answer and Subcontractor option is selected" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName)
              )
          ) mustBe controllers.add.routes.SubcontractorNameController.onPageLoad(CheckMode)
        }

        "must redirect to the SubcontractorName page when both options are selected, SubcontractorName is not answered" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )
          ) mustBe controllers.add.routes.SubcontractorNameController.onPageLoad(CheckMode)
        }

        "must redirect to the TradingNameOfSubcontractor page when both options are selected, SubcontractorName is answered, TradingName is not" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )
              .setOrException(SubcontractorNamePage, subcontractorName)
          ) mustBe controllers.add.routes.TradingNameOfSubcontractorController.onPageLoad(CheckMode)
        }

        "must redirect to the TradingNameOfSubcontractor page when TradingNameOfSubcontractor has no answer and TradingName option is selected" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.TradingName)
              )
          ) mustBe controllers.add.routes.TradingNameOfSubcontractorController.onPageLoad(CheckMode)
        }

        "to JourneyRecovery when IndividualNamesOptions answer is not present" in {
          navigator.nextPage(
            IndividualNamesOptionsPage,
            CheckMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }
      }

      "must go from SubcontractorNamePage" - {

        "to redirect to CYA in when only SubcontractorName is selected in IndividualNamesOptionsPage" in {
          navigator.nextPage(
            SubcontractorNamePage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName)
              )
          ) mustBe CYA
        }

        "to redirect to CYA in when both name options are selected in IndividualNamesOptionsPage, TradingName is answered" in {
          navigator.nextPage(
            SubcontractorNamePage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )
              .setOrException(TradingNameOfSubcontractorPage, tradingName)
          ) mustBe CYA
        }

        "to redirect to TradingNameOfSubcontractorPage in when both name options are selected in IndividualNamesOptionsPage, TradingName is not answered" in {
          navigator.nextPage(
            SubcontractorNamePage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )
          ) mustBe controllers.add.routes.TradingNameOfSubcontractorController.onPageLoad(CheckMode)
        }

        "to JourneyRecovery when IndividualNamesOptions answer is not present" in {
          navigator.nextPage(
            SubcontractorNamePage,
            CheckMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }
      }

      "must go from TradingNameOfSubcontractorPage to CYA in CheckMode" in {
        navigator.nextPage(
          TradingNameOfSubcontractorPage,
          CheckMode,
          UserAnswers("id")
        ) mustBe CYA
      }

      "must go from a SubAddressYesNoPage to next page when true" in {
        navigator.nextPage(
          SubAddressYesNoPage,
          CheckMode,
          emptyUserAnswers.setOrException(SubAddressYesNoPage, true)
        ) mustBe controllers.add.routes.AddressOfSubcontractorController
          .redirectToAddressLookup(NormalMode, Some(CheckMode.toString))
      }

      "must go from a SubAddressYesNoPage to CYA page when false" in {
        navigator.nextPage(
          SubAddressYesNoPage,
          CheckMode,
          emptyUserAnswers.setOrException(SubAddressYesNoPage, false)
        ) mustBe CYA
      }

      "must go from a SubAddressYesNoPage to journey recovery page when incomplete info provided" in {
        navigator.nextPage(
          SubAddressYesNoPage,
          CheckMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from a UniqueTaxpayerReferenceYesNoPage to next page when true" in {
        navigator.nextPage(
          UniqueTaxpayerReferenceYesNoPage,
          CheckMode,
          emptyUserAnswers.setOrException(UniqueTaxpayerReferenceYesNoPage, true)
        ) mustBe controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onPageLoad(CheckMode)
      }

      "must go from a UniqueTaxpayerReferenceYesNoPage to CYA page when false" in {
        navigator.nextPage(
          UniqueTaxpayerReferenceYesNoPage,
          CheckMode,
          emptyUserAnswers.setOrException(UniqueTaxpayerReferenceYesNoPage, false)
        ) mustBe CYA
      }

      "must go from a AddressOfSubcontractorPage to CYA" in {
        navigator.nextPage(
          AddressOfSubcontractorPage,
          CheckMode,
          UserAnswers("id")
        ) mustBe CYA
      }

      "must go from SubNationalInsuranceNumberPage to CYA in CheckMode" in {
        navigator.nextPage(
          SubNationalInsuranceNumberPage,
          CheckMode,
          UserAnswers("id")
        ) mustBe CYA
      }

      "must go from SubcontractorsUniqueTaxpayerReferencePage to CYA in CheckMode" in {
        navigator.nextPage(
          SubcontractorsUniqueTaxpayerReferencePage,
          CheckMode,
          UserAnswers("id")
        ) mustBe CYA
      }

      "must go from a UniqueTaxpayerReferenceYesNoPage to journey recovery when incomplete info provided" in {
        navigator.nextPage(
          UniqueTaxpayerReferenceYesNoPage,
          CheckMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from a NationalInsuranceNumberYesNoPage to next page when true" in {
        navigator.nextPage(
          NationalInsuranceNumberYesNoPage,
          CheckMode,
          emptyUserAnswers.setOrException(NationalInsuranceNumberYesNoPage, true)
        ) mustBe controllers.add.routes.SubNationalInsuranceNumberController.onPageLoad(CheckMode)
      }

      "must go from a NationalInsuranceNumberYesNoPage to CYA page when false" in {
        navigator.nextPage(
          NationalInsuranceNumberYesNoPage,
          CheckMode,
          emptyUserAnswers.setOrException(NationalInsuranceNumberYesNoPage, false)
        ) mustBe CYA
      }

      "must go from a NationalInsuranceNumberYesNoPage to journey recovery page when incomplete info provided" in {
        navigator.nextPage(
          NationalInsuranceNumberYesNoPage,
          CheckMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }
      "must go from a WorksReferenceNumberPage  to next page in check mode" in {
        navigator.nextPage(
          WorksReferenceNumberPage,
          CheckMode,
          UserAnswers("id")
        ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
      }

      "must go from a WorksReferenceNumberYesNoPage to next page when true" in {
        navigator.nextPage(
          WorksReferenceNumberYesNoPage,
          CheckMode,
          emptyUserAnswers.setOrException(WorksReferenceNumberYesNoPage, true)
        ) mustBe controllers.add.routes.WorksReferenceNumberController.onPageLoad(CheckMode)
      }

      "must go from a WorksReferenceNumberYesNoPage to CYA page when false" in {
        navigator.nextPage(
          WorksReferenceNumberYesNoPage,
          CheckMode,
          emptyUserAnswers.setOrException(WorksReferenceNumberYesNoPage, false)
        ) mustBe CYA
      }

      "must go from a WorksReferenceNumberYesNoPage to journey recovery page when incomplete info provided" in {
        navigator.nextPage(
          WorksReferenceNumberYesNoPage,
          CheckMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "to IndividualContactMethodOptions page when answer is Yes and IndividualContactMethodOptions not yet answered" in {
        val answers = emptyUserAnswers.setOrException(AddIndividualContactMethodsYesNoPage, true)

        navigator.nextPage(
          AddIndividualContactMethodsYesNoPage,
          CheckMode,
          answers
        ) mustBe controllers.add.routes.IndividualContactMethodOptionsController.onPageLoad(CheckMode)
      }

      "to CYA when answer is No" in {
        val answers = emptyUserAnswers.set(AddIndividualContactMethodsYesNoPage, false).success.value

        navigator.nextPage(
          AddIndividualContactMethodsYesNoPage,
          CheckMode,
          answers
        ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
      }

      "to JourneyRecovery when answer is not present" in {
        navigator.nextPage(
          AddIndividualContactMethodsYesNoPage,
          CheckMode,
          emptyUserAnswers
        ) mustBe journeyRecovery
      }

      "must go from IndividualContactMethodOptions" - {
        "to IndividualEmailAddressPage when Email is selected and Email answer not exist" in {
          val answers = emptyUserAnswers
            .set(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Email)
            )
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            CheckMode,
            answers
          ) mustBe controllers.add.routes.IndividualEmailAddressController.onPageLoad(CheckMode)
        }

        "to IndividualEmailAddressPage when Email, Phone and Mobile are selected and no Email answer not exist" in {
          val answers = emptyUserAnswers
            .set(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
            )
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            CheckMode,
            answers
          ) mustBe controllers.add.routes.IndividualEmailAddressController.onPageLoad(CheckMode)
        }

        "to CYA when only Email is selected and Email answer exists" in {
          val answers = emptyUserAnswers
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email))
            .success
            .value
            .set(IndividualEmailAddressPage, "test@test.com")
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            CheckMode,
            answers
          ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
        }

        "to IndividualPhoneNumberPage when Phone is selected (Email is not selected) and Phone answer not exists" in {
          val answers = emptyUserAnswers
            .set(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Phone)
            )
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            CheckMode,
            answers
          ) mustBe controllers.add.routes.IndividualPhoneNumberController.onPageLoad(CheckMode)
        }

        "to CYA when only Phone is selected and Phone answer exists" in {
          val answers = emptyUserAnswers
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Phone))
            .success
            .value
            .set(IndividualPhoneNumberPage, "01234567890")
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            CheckMode,
            answers
          ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
        }

        "to CYA when only Mobile is selected and Mobile answer exists" in {
          val answers = emptyUserAnswers
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Mobile))
            .success
            .value
            .set(IndividualMobileNumberPage, "01234567890")
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            CheckMode,
            answers
          ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
        }

        "to IndividualPhoneNumberPage when Email and Phone are selected and Email answer exists, Phone answer not exists" in {
          val answers = emptyUserAnswers
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email, ContactMethodOptions.Phone))
            .success
            .value
            .set(IndividualEmailAddressPage, "test@test.com")
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            CheckMode,
            answers
          ) mustBe controllers.add.routes.IndividualPhoneNumberController.onPageLoad(CheckMode)
        }

        "to IndividualMobileNumberPage when Email, Phone and Mobile are selected and Email and Phone answer exists, Mobile answer not exists" in {
          val answers = emptyUserAnswers
            .set(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
            )
            .success
            .value
            .set(IndividualEmailAddressPage, "test@test.com")
            .success
            .value
            .set(IndividualPhoneNumberPage, "01234567890")
            .success
            .value

          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            CheckMode,
            answers
          ) mustBe controllers.add.routes.IndividualMobileNumberController.onPageLoad(CheckMode)
        }

        "to JourneyRecovery when answer is not present" in {
          navigator.nextPage(
            IndividualContactMethodOptionsPage,
            CheckMode,
            emptyUserAnswers
          ) mustBe journeyRecovery
        }
      }

      "must go from AddIndividualContactMethodsYesNo" - {
        "to IndividualContactMethodOptionsController page when answer is Yes" in {
          val answers = emptyUserAnswers.set(AddIndividualContactMethodsYesNoPage, true).success.value

          navigator.nextPage(
            AddIndividualContactMethodsYesNoPage,
            CheckMode,
            answers
          ) mustBe controllers.add.routes.IndividualContactMethodOptionsController
            .onPageLoad(CheckMode)
        }

        "to CYA when answer is No" in {
          val answers = emptyUserAnswers.set(AddIndividualContactMethodsYesNoPage, false).success.value

          navigator.nextPage(
            AddIndividualContactMethodsYesNoPage,
            CheckMode,
            answers
          ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
        }

        "to JourneyRecovery when answer is not present" in {
          navigator.nextPage(
            AddIndividualContactMethodsYesNoPage,
            CheckMode,
            emptyUserAnswers
          ) mustBe journeyRecovery
        }
      }
      "must go from IndividualEmailAddressPage" - {

        "to IndividualCheckYourAnswers when no missing ContactMethodOptions answer" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualPhoneNumberPage, "1234567")
              .setOrException(IndividualMobileNumberPage, "1234567")
          ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
        }

        "to IndividualPhoneNumberPage when IndividualPhoneNumber is missing from ContactMethodOptions answer" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualMobileNumberPage, "1234567")
          ) mustBe controllers.add.routes.IndividualPhoneNumberController.onPageLoad(CheckMode)
        }

        "to IndividualMobileNumberPage when IndividualMobileNumber is missing from ContactMethodOptions answer" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualPhoneNumberPage, "1234567")
          ) mustBe controllers.add.routes.IndividualMobileNumberController.onPageLoad(CheckMode)
        }

        "to JourneyRecovery when IndividualContactMethodOptions answer is not present" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            CheckMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }

        "to JourneyRecovery when Email is not in the selected IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualEmailAddressPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
          ) mustBe journeyRecovery
        }
      }

      "must go from IndividualPhoneNumberPage" - {

        "to CheckYourAnswers when no missing ContactMethodOptions answer" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualPhoneNumberPage, "1234567")
              .setOrException(IndividualMobileNumberPage, "1234567")
          ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
        }

        "to IndividualMobileNumberPage when IndividualMobileNumber is missing from ContactMethodOptions answer" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualPhoneNumberPage, "1234567")
          ) mustBe controllers.add.routes.IndividualMobileNumberController.onPageLoad(CheckMode)
        }

        "to JourneyRecovery when IndividualContactMethodOptions answer is not present" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            CheckMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }

        "to JourneyRecovery when Phone is not in the selected IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualPhoneNumberPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Mobile)
              )
          ) mustBe journeyRecovery
        }
      }

      "must go from IndividualMobileNumberPage" - {

        "to CheckYourAnswers" in {
          navigator.nextPage(
            IndividualMobileNumberPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
              )
              .setOrException(IndividualEmailAddressPage, "test@test.com")
              .setOrException(IndividualPhoneNumberPage, "1234567")
              .setOrException(IndividualMobileNumberPage, "1234567")
          ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
        }

        "to JourneyRecovery when IndividualContactMethodOptions answer is not present" in {
          navigator.nextPage(
            IndividualMobileNumberPage,
            CheckMode,
            UserAnswers("id")
          ) mustBe journeyRecovery
        }

        "to JourneyRecovery when Mobile is not in the selected IndividualContactMethodOptions" in {
          navigator.nextPage(
            IndividualMobileNumberPage,
            CheckMode,
            emptyUserAnswers
              .setOrException(
                IndividualContactMethodOptionsPage,
                Set(ContactMethodOptions.Email, ContactMethodOptions.Phone)
              )
          ) mustBe journeyRecovery
        }
      }

      "must go to CheckYourAnswersController for an unknown page in CheckMode (default case _)" in {
        case object UnknownPage extends QuestionPage[String] {
          override def path: JsPath = JsPath \ "unknown-page"
        }

        navigator.nextPage(
          UnknownPage,
          CheckMode,
          emptyUserAnswers
        ) mustBe controllers.add.routes.CheckYourAnswersController.onPageLoad()
      }

      "must go from SubAddressYesNoPage to CYA when true and AddressOfSubcontractorPage is already answered" in {
        val addressSample = models.address.Address(
          addressLine1 = "10 Example Street",
          addressLine2 = Some("Suite 2"),
          addressLine3 = Some("Newcastle"),
          addressLine4 = Some("Tyne & Wear"),
          postcode = Some("NE1 1AA"),
          country = Some(models.address.Country(Some("GB"), Some("United Kingdom")))
        )

        val ua     =
          emptyUserAnswers
            .set(SubAddressYesNoPage, true)
            .success
            .value
            .set(AddressOfSubcontractorPage, addressSample)
            .success
            .value
        val result = navigator.nextPage(SubAddressYesNoPage, CheckMode, ua)
        result mustBe CYA
      }

      "must go from NationalInsuranceNumberYesNoPage to CYA when true and SubNationalInsuranceNumberPage is already answered" in {
        val ua =
          emptyUserAnswers
            .set(NationalInsuranceNumberYesNoPage, true)
            .success
            .value
            .set(SubNationalInsuranceNumberPage, "AB123456C")
            .success
            .value // sample valid NINO

        val result = navigator.nextPage(NationalInsuranceNumberYesNoPage, CheckMode, ua)
        result mustBe CYA
      }

      "must go from UniqueTaxpayerReferenceYesNoPage to CYA when true and SubcontractorsUniqueTaxpayerReferencePage is already answered" in {
        val ua =
          emptyUserAnswers
            .set(UniqueTaxpayerReferenceYesNoPage, true)
            .success
            .value
            .set(SubcontractorsUniqueTaxpayerReferencePage, "1234567890")
            .success
            .value

        val result = navigator.nextPage(UniqueTaxpayerReferenceYesNoPage, CheckMode, ua)
        result mustBe CYA
      }

      "must go from WorksReferenceNumberYesNoPage to CYA when true and WorksReferenceNumberPage is already answered" in {
        val ua =
          emptyUserAnswers
            .set(WorksReferenceNumberYesNoPage, true)
            .success
            .value
            .set(WorksReferenceNumberPage, "WRN-001")
            .success
            .value // sample WRN

        val result = navigator.nextPage(WorksReferenceNumberYesNoPage, CheckMode, ua)
        result mustBe CYA
      }
    }

    "in multi-tab journey" - {

      val flowId         = java.util.UUID.fromString("22222222-2222-2222-2222-222222222222")
      val id             = flowId.toString
      lazy val cyaWithId = controllers.add.routes.CheckYourAnswersController.onPageLoadWithId(flowId)

      def withContactOptions(options: ContactMethodOptions*): UserAnswers =
        emptyUserAnswers.setOrException(IndividualContactMethodOptionsPage(id), options.toSet)

      "in Normal mode" - {

        "must go from SubAddressYesNoPage to the tab's address lookup when true" in {
          navigator.nextPage(
            SubAddressYesNoPage(id),
            NormalMode,
            emptyUserAnswers.setOrException(SubAddressYesNoPage(id), true)
          ) mustBe controllers.add.routes.AddressOfSubcontractorController.redirectToAddressLookupWithId(flowId, None)
        }

        "must go from SubAddressYesNoPage to the tab's add contact details question when false" in {
          navigator.nextPage(
            SubAddressYesNoPage(id),
            NormalMode,
            emptyUserAnswers.setOrException(SubAddressYesNoPage(id), false)
          ) mustBe controllers.add.routes.AddIndividualContactMethodsYesNoController
            .onPageLoadWithId(flowId, NormalMode)
        }

        "must go from AddIndividualContactMethodsYesNoPage to the tab's contact options when true" in {
          navigator.nextPage(
            AddIndividualContactMethodsYesNoPage(id),
            NormalMode,
            emptyUserAnswers.setOrException(AddIndividualContactMethodsYesNoPage(id), true)
          ) mustBe controllers.add.routes.IndividualContactMethodOptionsController.onPageLoadWithId(flowId, NormalMode)
        }

        "must go from AddIndividualContactMethodsYesNoPage to the tab's UTR question when false" in {
          navigator.nextPage(
            AddIndividualContactMethodsYesNoPage(id),
            NormalMode,
            emptyUserAnswers.setOrException(AddIndividualContactMethodsYesNoPage(id), false)
          ) mustBe controllers.add.routes.UniqueTaxpayerReferenceYesNoController.onPageLoadWithId(flowId, NormalMode)
        }

        "must go from AddIndividualContactMethodsYesNoPage to journey recovery when unanswered" in {
          navigator.nextPage(AddIndividualContactMethodsYesNoPage(id), NormalMode, emptyUserAnswers) mustBe
            journeyRecovery
        }

        "must go from IndividualContactMethodOptionsPage to the tab's first selected contact page" in {
          navigator.nextPage(
            IndividualContactMethodOptionsPage(id),
            NormalMode,
            withContactOptions(ContactMethodOptions.Mobile, ContactMethodOptions.Email)
          ) mustBe controllers.add.routes.IndividualEmailAddressController.onPageLoadWithId(flowId, NormalMode)
        }

        "must go from IndividualEmailAddressPage to the tab's phone page when Phone is selected" in {
          navigator.nextPage(
            IndividualEmailAddressPage(id),
            NormalMode,
            withContactOptions(ContactMethodOptions.Email, ContactMethodOptions.Phone)
          ) mustBe controllers.add.routes.IndividualPhoneNumberController.onPageLoadWithId(flowId, NormalMode)
        }

        "must go from IndividualPhoneNumberPage to the tab's mobile page when Mobile is selected" in {
          navigator.nextPage(
            IndividualPhoneNumberPage(id),
            NormalMode,
            withContactOptions(ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
          ) mustBe controllers.add.routes.IndividualMobileNumberController.onPageLoadWithId(flowId, NormalMode)
        }

        "must go from IndividualMobileNumberPage to the tab's UTR question" in {
          navigator.nextPage(
            IndividualMobileNumberPage(id),
            NormalMode,
            withContactOptions(ContactMethodOptions.Mobile)
          ) mustBe controllers.add.routes.UniqueTaxpayerReferenceYesNoController.onPageLoadWithId(flowId, NormalMode)
        }

        "must go from a contact page to journey recovery when that method is not selected for the tab" in {
          navigator.nextPage(
            IndividualEmailAddressPage(id),
            NormalMode,
            withContactOptions(ContactMethodOptions.Phone)
          ) mustBe journeyRecovery
        }

        "must go from a contact page to journey recovery when the tab has no contact options" in {
          navigator.nextPage(IndividualPhoneNumberPage(id), NormalMode, emptyUserAnswers) mustBe journeyRecovery
        }

        "must go from SubcontractorsUniqueTaxpayerReferencePage to the tab's NINO question" in {
          navigator.nextPage(
            SubcontractorsUniqueTaxpayerReferencePage(id),
            NormalMode,
            emptyUserAnswers
          ) mustBe controllers.add.routes.NationalInsuranceNumberYesNoController.onPageLoadWithId(flowId, NormalMode)
        }

        "must go from NationalInsuranceNumberYesNoPage to the tab's NINO page when true" in {
          navigator.nextPage(
            NationalInsuranceNumberYesNoPage(id),
            NormalMode,
            emptyUserAnswers.setOrException(NationalInsuranceNumberYesNoPage(id), true)
          ) mustBe controllers.add.routes.SubNationalInsuranceNumberController.onPageLoadWithId(flowId, NormalMode)
        }

        "must go from NationalInsuranceNumberYesNoPage to the tab's works reference question when false" in {
          navigator.nextPage(
            NationalInsuranceNumberYesNoPage(id),
            NormalMode,
            emptyUserAnswers.setOrException(NationalInsuranceNumberYesNoPage(id), false)
          ) mustBe controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoadWithId(flowId, NormalMode)
        }

        "must go from NationalInsuranceNumberYesNoPage to journey recovery when unanswered" in {
          navigator.nextPage(NationalInsuranceNumberYesNoPage(id), NormalMode, emptyUserAnswers) mustBe
            journeyRecovery
        }

        "must go from SubNationalInsuranceNumberPage to the tab's works reference question" in {
          navigator.nextPage(
            SubNationalInsuranceNumberPage(id),
            NormalMode,
            emptyUserAnswers
          ) mustBe controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoadWithId(flowId, NormalMode)
        }

        "must go from WorksReferenceNumberYesNoPage to the tab's works reference page when true" in {
          navigator.nextPage(
            WorksReferenceNumberYesNoPage(id),
            NormalMode,
            emptyUserAnswers.setOrException(WorksReferenceNumberYesNoPage(id), true)
          ) mustBe controllers.add.routes.WorksReferenceNumberController.onPageLoadWithId(flowId, NormalMode)
        }

        "must go from WorksReferenceNumberYesNoPage to the tab's check your answers when false" in {
          navigator.nextPage(
            WorksReferenceNumberYesNoPage(id),
            NormalMode,
            emptyUserAnswers.setOrException(WorksReferenceNumberYesNoPage(id), false)
          ) mustBe cyaWithId
        }

        "must go from WorksReferenceNumberYesNoPage to journey recovery when unanswered" in {
          navigator.nextPage(WorksReferenceNumberYesNoPage(id), NormalMode, emptyUserAnswers) mustBe journeyRecovery
        }

        "must go from WorksReferenceNumberPage to the tab's check your answers" in {
          navigator.nextPage(WorksReferenceNumberPage(id), NormalMode, emptyUserAnswers) mustBe cyaWithId
        }
      }

      "in Check mode" - {

        "must go from SubAddressYesNoPage to the tab's address lookup change journey when true and no address" in {
          navigator.nextPage(
            SubAddressYesNoPage(id),
            CheckMode,
            emptyUserAnswers.setOrException(SubAddressYesNoPage(id), true)
          ) mustBe controllers.add.routes.AddressOfSubcontractorController
            .redirectToAddressLookupWithId(flowId, Some(CheckMode.toString))
        }

        "must go from SubAddressYesNoPage to the tab's check your answers when false" in {
          navigator.nextPage(
            SubAddressYesNoPage(id),
            CheckMode,
            emptyUserAnswers.setOrException(SubAddressYesNoPage(id), false)
          ) mustBe cyaWithId
        }

        "must go from AddIndividualContactMethodsYesNoPage to the tab's contact options when true and none chosen" in {
          navigator.nextPage(
            AddIndividualContactMethodsYesNoPage(id),
            CheckMode,
            emptyUserAnswers.setOrException(AddIndividualContactMethodsYesNoPage(id), true)
          ) mustBe controllers.add.routes.IndividualContactMethodOptionsController.onPageLoadWithId(flowId, CheckMode)
        }

        "must go from AddIndividualContactMethodsYesNoPage to the tab's check your answers when options exist" in {
          navigator.nextPage(
            AddIndividualContactMethodsYesNoPage(id),
            CheckMode,
            withContactOptions(ContactMethodOptions.Email)
              .setOrException(AddIndividualContactMethodsYesNoPage(id), true)
          ) mustBe cyaWithId
        }

        "must go from AddIndividualContactMethodsYesNoPage to the tab's check your answers when false" in {
          navigator.nextPage(
            AddIndividualContactMethodsYesNoPage(id),
            CheckMode,
            emptyUserAnswers.setOrException(AddIndividualContactMethodsYesNoPage(id), false)
          ) mustBe cyaWithId
        }

        "must go from IndividualContactMethodOptionsPage to the tab's first unanswered contact page" in {
          navigator.nextPage(
            IndividualContactMethodOptionsPage(id),
            CheckMode,
            withContactOptions(ContactMethodOptions.Email, ContactMethodOptions.Phone)
              .setOrException(IndividualEmailAddressPage(id), "test@test.com")
          ) mustBe controllers.add.routes.IndividualPhoneNumberController.onPageLoadWithId(flowId, CheckMode)
        }

        "must go from IndividualContactMethodOptionsPage to the tab's check your answers when all are answered" in {
          navigator.nextPage(
            IndividualContactMethodOptionsPage(id),
            CheckMode,
            withContactOptions(ContactMethodOptions.Mobile)
              .setOrException(IndividualMobileNumberPage(id), "07123456789")
          ) mustBe cyaWithId
        }

        "must go from IndividualEmailAddressPage to the tab's next unanswered contact page" in {
          navigator.nextPage(
            IndividualEmailAddressPage(id),
            CheckMode,
            withContactOptions(ContactMethodOptions.Email, ContactMethodOptions.Mobile)
              .setOrException(IndividualEmailAddressPage(id), "test@test.com")
          ) mustBe controllers.add.routes.IndividualMobileNumberController.onPageLoadWithId(flowId, CheckMode)
        }

        "must go from IndividualPhoneNumberPage to the tab's check your answers when nothing else is missing" in {
          navigator.nextPage(
            IndividualPhoneNumberPage(id),
            CheckMode,
            withContactOptions(ContactMethodOptions.Phone)
              .setOrException(IndividualPhoneNumberPage(id), "0123456789")
          ) mustBe cyaWithId
        }

        "must go from IndividualMobileNumberPage to the tab's check your answers when nothing else is missing" in {
          navigator.nextPage(
            IndividualMobileNumberPage(id),
            CheckMode,
            withContactOptions(ContactMethodOptions.Mobile)
              .setOrException(IndividualMobileNumberPage(id), "07123456789")
          ) mustBe cyaWithId
        }

        "must go from UniqueTaxpayerReferenceYesNoPage to the tab's check your answers when false" in {
          navigator.nextPage(
            UniqueTaxpayerReferenceYesNoPage(id),
            CheckMode,
            emptyUserAnswers.setOrException(UniqueTaxpayerReferenceYesNoPage(id), false)
          ) mustBe cyaWithId
        }

        "must go from UniqueTaxpayerReferenceYesNoPage to the tab's check your answers when the UTR exists" in {
          navigator.nextPage(
            UniqueTaxpayerReferenceYesNoPage(id),
            CheckMode,
            emptyUserAnswers
              .setOrException(UniqueTaxpayerReferenceYesNoPage(id), true)
              .setOrException(SubcontractorsUniqueTaxpayerReferencePage(id), "1234567890")
          ) mustBe cyaWithId
        }

        "must go from NationalInsuranceNumberYesNoPage to the tab's NINO page when true and no NINO" in {
          navigator.nextPage(
            NationalInsuranceNumberYesNoPage(id),
            CheckMode,
            emptyUserAnswers.setOrException(NationalInsuranceNumberYesNoPage(id), true)
          ) mustBe controllers.add.routes.SubNationalInsuranceNumberController.onPageLoadWithId(flowId, CheckMode)
        }

        "must go from NationalInsuranceNumberYesNoPage to the tab's check your answers when the NINO exists" in {
          navigator.nextPage(
            NationalInsuranceNumberYesNoPage(id),
            CheckMode,
            emptyUserAnswers
              .setOrException(NationalInsuranceNumberYesNoPage(id), true)
              .setOrException(SubNationalInsuranceNumberPage(id), "AA123456A")
          ) mustBe cyaWithId
        }

        "must go from NationalInsuranceNumberYesNoPage to the tab's check your answers when false" in {
          navigator.nextPage(
            NationalInsuranceNumberYesNoPage(id),
            CheckMode,
            emptyUserAnswers.setOrException(NationalInsuranceNumberYesNoPage(id), false)
          ) mustBe cyaWithId
        }

        "must go from WorksReferenceNumberYesNoPage to the tab's works reference page when true and no reference" in {
          navigator.nextPage(
            WorksReferenceNumberYesNoPage(id),
            CheckMode,
            emptyUserAnswers.setOrException(WorksReferenceNumberYesNoPage(id), true)
          ) mustBe controllers.add.routes.WorksReferenceNumberController.onPageLoadWithId(flowId, CheckMode)
        }

        "must go from WorksReferenceNumberYesNoPage to the tab's check your answers when the reference exists" in {
          navigator.nextPage(
            WorksReferenceNumberYesNoPage(id),
            CheckMode,
            emptyUserAnswers
              .setOrException(WorksReferenceNumberYesNoPage(id), true)
              .setOrException(WorksReferenceNumberPage(id), "WRN-001")
          ) mustBe cyaWithId
        }

        "must go from WorksReferenceNumberYesNoPage to journey recovery when unanswered" in {
          navigator.nextPage(WorksReferenceNumberYesNoPage(id), CheckMode, emptyUserAnswers) mustBe journeyRecovery
        }

        "must go from each value page to the tab's check your answers" in {
          Seq(
            TradingNameOfSubcontractorPage(id),
            SubcontractorsUniqueTaxpayerReferencePage(id),
            SubNationalInsuranceNumberPage(id),
            WorksReferenceNumberPage(id)
          ).foreach { page =>
            navigator.nextPage(page, CheckMode, emptyUserAnswers) mustBe cyaWithId
          }
        }
      }
    }
  }
}
