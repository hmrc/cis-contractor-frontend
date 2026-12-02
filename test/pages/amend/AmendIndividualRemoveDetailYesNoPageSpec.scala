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

package pages.amend

import models.JourneyNamespace.AmendSubcontractor
import models.add.{IndividualNamesOptions, SubcontractorName}
import models.address.{Address, Country}
import models.amend.AmendIndividualRemoveDetail
import models.contact.ContactMethodOptions
import pages.add.*
import pages.behaviours.PageBehaviours

class AmendIndividualRemoveDetailYesNoPageSpec extends PageBehaviours {

  "AmendIndividualRemoveDetailYesNoPage" - {

    val amendIndividualRemoveDetailYesNoPage = AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.Address)

    beRetrievable[Boolean](amendIndividualRemoveDetailYesNoPage)

    beSettable[Boolean](amendIndividualRemoveDetailYesNoPage)

    beRemovable[Boolean](amendIndividualRemoveDetailYesNoPage)

    val address = Address(
      addressLine1 = "line 1",
      addressLine2 = Some("line 2"),
      addressLine3 = Some("line 3"),
      addressLine4 = Some("line 4"),
      postcode = Some("NX1 1AA"),
      country = Some(Country(Some("GB"), Some("United Kingdom")))
    )

    "cleanup: must remove AddressOfSubcontractorPage userAnswers and set SubAddressYesNoPage to No when Yes is selected" in {
      val userAnswers = emptyUserAnswers
        .set(AddressOfSubcontractorPage, address)
        .success
        .value
        .set(SubAddressYesNoPage, true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers.set(AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.Address), true).success.value

      updatedUserAnswers.get(AddressOfSubcontractorPage) mustBe None
      updatedUserAnswers.get(SubAddressYesNoPage) mustBe Some(false)
    }

    "cleanup: must retain AddressOfSubcontractorPage userAnswers and keep SubAddressYesNoPage as Yes when No is selected" in {
      val userAnswers = emptyUserAnswers
        .set(AddressOfSubcontractorPage, address)
        .success
        .value
        .set(SubAddressYesNoPage, true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers.set(AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.Address), false).success.value

      updatedUserAnswers.get(AddressOfSubcontractorPage) mustBe Some(address)
      updatedUserAnswers.get(SubAddressYesNoPage) mustBe Some(true)
    }

    "cleanup: must remove all methods of contact userAnswers and set AddIndividualContactMethodsYesNoPage to No when Yes is selected" in {
      val userAnswers = emptyUserAnswers
        .set(
          IndividualContactMethodOptionsPage,
          Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
        )
        .success
        .value
        .set(IndividualEmailAddressPage, "old@email.com")
        .success
        .value
        .set(IndividualPhoneNumberPage, "01234567890")
        .success
        .value
        .set(IndividualMobileNumberPage, "01234567890")
        .success
        .value
        .set(AddIndividualContactMethodsYesNoPage, true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers
          .set(AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.ContactDetails), true)
          .success
          .value

      updatedUserAnswers.get(IndividualContactMethodOptionsPage) mustBe None
      updatedUserAnswers.get(IndividualEmailAddressPage) mustBe None
      updatedUserAnswers.get(IndividualPhoneNumberPage) mustBe None
      updatedUserAnswers.get(IndividualMobileNumberPage) mustBe None
      updatedUserAnswers.get(AddIndividualContactMethodsYesNoPage) mustBe Some(false)
    }

    "cleanup: must retain all methods of contact userAnswers and keep AddIndividualContactMethodsYesNoPage as Yes when No is selected" in {
      val userAnswers = emptyUserAnswers
        .set(
          IndividualContactMethodOptionsPage,
          Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
        )
        .success
        .value
        .set(IndividualEmailAddressPage, "old@email.com")
        .success
        .value
        .set(IndividualPhoneNumberPage, "01234567890")
        .success
        .value
        .set(IndividualMobileNumberPage, "01234567890")
        .success
        .value
        .set(AddIndividualContactMethodsYesNoPage, true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers
          .set(AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.ContactDetails), false)
          .success
          .value

      updatedUserAnswers.get(IndividualContactMethodOptionsPage) mustBe Some(
        Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
      )
      updatedUserAnswers.get(IndividualEmailAddressPage) mustBe Some("old@email.com")
      updatedUserAnswers.get(IndividualPhoneNumberPage) mustBe Some("01234567890")
      updatedUserAnswers.get(IndividualMobileNumberPage) mustBe Some("01234567890")
      updatedUserAnswers.get(AddIndividualContactMethodsYesNoPage) mustBe Some(true)
    }

    "cleanup: must remove SubcontractorNamePage userAnswers and record name removal when Yes is selected" in {
      val subContractorName = SubcontractorName("John", Some("Paul"), "Smith")

      val userAnswers = emptyUserAnswers
        .set(SubcontractorNamePage, subContractorName)
        .success
        .value

      val updatedUserAnswers =
        userAnswers
          .set(AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.SubcontractorName), true)
          .success
          .value

      updatedUserAnswers.get(SubcontractorNamePage) mustBe None
    }

    "cleanup: must retain SubcontractorNamePage userAnswers and update " +
      "IndividualNamesOptionsPage SubcontractorName and TradingName selected and clear name removal when No is selected" in {
        val subContractorName = SubcontractorName("John", Some("Paul"), "Smith")

        val userAnswers = emptyUserAnswers
          .set(
            IndividualNamesOptionsPage,
            Set(IndividualNamesOptions.TradingName)
          )
          .success
          .value
          .set(SubcontractorNamePage, subContractorName)
          .success
          .value

        val updatedUserAnswers =
          userAnswers
            .set(AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.SubcontractorName), false)
            .success
            .value

        updatedUserAnswers.get(SubcontractorNamePage) mustBe Some(subContractorName)
        updatedUserAnswers.get(IndividualNamesOptionsPage) mustBe Some(
          Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
        )
      }

    Seq(
      (
        "utr",
        SubcontractorsUniqueTaxpayerReferencePage,
        UniqueTaxpayerReferenceYesNoPage,
        AmendIndividualRemoveDetail.Utr,
        "7777777777"
      ),
      (
        "national-insurance-number",
        SubNationalInsuranceNumberPage,
        NationalInsuranceNumberYesNoPage,
        AmendIndividualRemoveDetail.NationalInsuranceNumber,
        "AA123456A"
      ),
      (
        "works-reference-number",
        WorksReferenceNumberPage,
        WorksReferenceNumberYesNoPage,
        AmendIndividualRemoveDetail.WorksReferenceNumber,
        "WR-001"
      )
    ).foreach { case (contractorDetail, selectedDetailPage, screenerPage, amendIndividualRemoveDetail, dummyDetail) =>
      s"when contractorDetail is '$contractorDetail'" - {

        s"cleanup: must remove '$selectedDetailPage' userAnswers and set '$screenerPage' to No when Yes is selected" in {
          val userAnswers = emptyUserAnswers
            .set(selectedDetailPage, dummyDetail)
            .success
            .value
            .set(screenerPage, true)
            .success
            .value

          val updatedUserAnswers =
            userAnswers.set(AmendIndividualRemoveDetailYesNoPage(amendIndividualRemoveDetail), true).success.value

          updatedUserAnswers.get(selectedDetailPage) mustBe None
          updatedUserAnswers.get(screenerPage) mustBe Some(false)
        }

        s"cleanup: must retain '$selectedDetailPage' userAnswers and keep '$screenerPage' as Yes when No is selected" in {
          val userAnswers = emptyUserAnswers
            .set(selectedDetailPage, dummyDetail)
            .success
            .value
            .set(screenerPage, true)
            .success
            .value

          val updatedUserAnswers =
            userAnswers.set(AmendIndividualRemoveDetailYesNoPage(amendIndividualRemoveDetail), false).success.value

          updatedUserAnswers.get(selectedDetailPage) mustBe Some(dummyDetail)
          updatedUserAnswers.get(screenerPage) mustBe Some(true)
        }
      }
    }

    "when contractorDetail is trading-name" - {

      s"cleanup: must remove TradingNameOfSubcontractorPage userAnswers when Yes is selected" in {
        val userAnswers = emptyUserAnswers
          .set(TradingNameOfSubcontractorPage, "Test name")
          .success
          .value

        val updatedUserAnswers =
          userAnswers
            .set(AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.TradingName), true)
            .success
            .value

        updatedUserAnswers.get(TradingNameOfSubcontractorPage) mustBe None
      }

      s"cleanup: must retain TradingNameOfSubcontractorPage and update " +
        s"IndividualNamesOptionsPage SubcontractorName and TradingName selected when No is selected" in {
          val userAnswers = emptyUserAnswers
            .set(
              IndividualNamesOptionsPage,
              Set(IndividualNamesOptions.SubcontractorName)
            )
            .success
            .value
            .set(TradingNameOfSubcontractorPage, "Test name")
            .success
            .value

          val updatedUserAnswers =
            userAnswers
              .set(AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.TradingName), false)
              .success
              .value

          updatedUserAnswers.get(TradingNameOfSubcontractorPage) mustBe Some("Test name")
          updatedUserAnswers.get(IndividualNamesOptionsPage) mustBe Some(
            Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
          )
        }
    }
  }

  "AmendIndividualRemoveDetailYesNoPage with id" - {
    val id = "testId"

    val amendIndividualRemoveDetailYesNoPage =
      AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.Address, id, AmendSubcontractor)

    beRetrievable[Boolean](amendIndividualRemoveDetailYesNoPage)

    beSettable[Boolean](amendIndividualRemoveDetailYesNoPage)

    beRemovable[Boolean](amendIndividualRemoveDetailYesNoPage)

    val address = Address(
      addressLine1 = "line 1",
      addressLine2 = Some("line 2"),
      addressLine3 = Some("line 3"),
      addressLine4 = Some("line 4"),
      postcode = Some("NX1 1AA"),
      country = Some(Country(Some("GB"), Some("United Kingdom")))
    )

    "cleanup: must remove AddressOfSubcontractorPage userAnswers and set SubAddressYesNoPage to No when Yes is selected" in {
      val userAnswers = emptyUserAnswers
        .set(AddressOfSubcontractorPage(id, AmendSubcontractor), address)
        .success
        .value
        .set(SubAddressYesNoPage(id, AmendSubcontractor), true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers
          .set(AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.Address, id, AmendSubcontractor), true)
          .success
          .value

      updatedUserAnswers.get(AddressOfSubcontractorPage) mustBe None
      updatedUserAnswers.get(SubAddressYesNoPage(id, AmendSubcontractor)) mustBe Some(false)
    }

    "cleanup: must retain AddressOfSubcontractorPage userAnswers and keep SubAddressYesNoPage as Yes when No is selected" in {
      val userAnswers = emptyUserAnswers
        .set(AddressOfSubcontractorPage(id, AmendSubcontractor), address)
        .success
        .value
        .set(SubAddressYesNoPage(id, AmendSubcontractor), true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers
          .set(AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.Address, id, AmendSubcontractor), false)
          .success
          .value

      updatedUserAnswers.get(AddressOfSubcontractorPage(id, AmendSubcontractor)) mustBe Some(address)
      updatedUserAnswers.get(SubAddressYesNoPage(id, AmendSubcontractor)) mustBe Some(true)
    }

    "cleanup: must remove all methods of contact userAnswers and set AddIndividualContactMethodsYesNoPage to No when Yes is selected" in {
      val userAnswers = emptyUserAnswers
        .set(
          IndividualContactMethodOptionsPage,
          Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
        )
        .success
        .value
        .set(IndividualEmailAddressPage, "old@email.com")
        .success
        .value
        .set(IndividualPhoneNumberPage, "01234567890")
        .success
        .value
        .set(IndividualMobileNumberPage, "01234567890")
        .success
        .value
        .set(AddIndividualContactMethodsYesNoPage, true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers
          .set(
            AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.ContactDetails, id, AmendSubcontractor),
            true
          )
          .success
          .value

      updatedUserAnswers.get(IndividualContactMethodOptionsPage(id, AmendSubcontractor)) mustBe None
      updatedUserAnswers.get(IndividualEmailAddressPage(id, AmendSubcontractor)) mustBe None
      updatedUserAnswers.get(IndividualPhoneNumberPage(id, AmendSubcontractor)) mustBe None
      updatedUserAnswers.get(IndividualMobileNumberPage(id, AmendSubcontractor)) mustBe None
      updatedUserAnswers.get(AddIndividualContactMethodsYesNoPage(id, AmendSubcontractor)) mustBe Some(false)
    }

    "cleanup: must retain all methods of contact userAnswers and keep AddIndividualContactMethodsYesNoPage as Yes when No is selected" in {
      val userAnswers = emptyUserAnswers
        .set(
          IndividualContactMethodOptionsPage(id, AmendSubcontractor),
          Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
        )
        .success
        .value
        .set(IndividualEmailAddressPage(id, AmendSubcontractor), "old@email.com")
        .success
        .value
        .set(IndividualPhoneNumberPage(id, AmendSubcontractor), "01234567890")
        .success
        .value
        .set(IndividualMobileNumberPage(id, AmendSubcontractor), "01234567890")
        .success
        .value
        .set(AddIndividualContactMethodsYesNoPage(id, AmendSubcontractor), true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers
          .set(
            AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.ContactDetails, id, AmendSubcontractor),
            false
          )
          .success
          .value

      updatedUserAnswers.get(IndividualContactMethodOptionsPage(id, AmendSubcontractor)) mustBe Some(
        Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
      )
      updatedUserAnswers.get(IndividualEmailAddressPage(id, AmendSubcontractor)) mustBe Some("old@email.com")
      updatedUserAnswers.get(IndividualPhoneNumberPage(id, AmendSubcontractor)) mustBe Some("01234567890")
      updatedUserAnswers.get(IndividualMobileNumberPage(id, AmendSubcontractor)) mustBe Some("01234567890")
      updatedUserAnswers.get(AddIndividualContactMethodsYesNoPage(id, AmendSubcontractor)) mustBe Some(true)
    }

    "cleanup: must remove SubcontractorNamePage userAnswers and record name removal when Yes is selected" in {
      val subContractorName = SubcontractorName("John", Some("Paul"), "Smith")

      val userAnswers = emptyUserAnswers
        .set(SubcontractorNamePage(id, AmendSubcontractor), subContractorName)
        .success
        .value

      val updatedUserAnswers =
        userAnswers
          .set(
            AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.SubcontractorName, id, AmendSubcontractor),
            true
          )
          .success
          .value

      updatedUserAnswers.get(SubcontractorNamePage(id, AmendSubcontractor)) mustBe None
    }

    "cleanup: must retain SubcontractorNamePage userAnswers and update " +
      "IndividualNamesOptionsPage SubcontractorName and TradingName selected and clear name removal when No is selected" in {
        val subContractorName = SubcontractorName("John", Some("Paul"), "Smith")

        val userAnswers = emptyUserAnswers
          .set(
            IndividualNamesOptionsPage(id, AmendSubcontractor),
            Set(IndividualNamesOptions.TradingName)
          )
          .success
          .value
          .set(SubcontractorNamePage(id, AmendSubcontractor), subContractorName)
          .success
          .value

        val updatedUserAnswers =
          userAnswers
            .set(
              AmendIndividualRemoveDetailYesNoPage(
                AmendIndividualRemoveDetail.SubcontractorName,
                id,
                AmendSubcontractor
              ),
              false
            )
            .success
            .value

        updatedUserAnswers.get(SubcontractorNamePage(id, AmendSubcontractor)) mustBe Some(subContractorName)
        updatedUserAnswers.get(IndividualNamesOptionsPage(id, AmendSubcontractor)) mustBe Some(
          Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
        )
      }

    Seq(
      (
        "utr",
        SubcontractorsUniqueTaxpayerReferencePage(id, AmendSubcontractor),
        UniqueTaxpayerReferenceYesNoPage(id, AmendSubcontractor),
        AmendIndividualRemoveDetail.Utr,
        "7777777777"
      ),
      (
        "national-insurance-number",
        SubNationalInsuranceNumberPage(id, AmendSubcontractor),
        NationalInsuranceNumberYesNoPage(id, AmendSubcontractor),
        AmendIndividualRemoveDetail.NationalInsuranceNumber,
        "AA123456A"
      ),
      (
        "works-reference-number",
        WorksReferenceNumberPage(id, AmendSubcontractor),
        WorksReferenceNumberYesNoPage(id, AmendSubcontractor),
        AmendIndividualRemoveDetail.WorksReferenceNumber,
        "WR-001"
      )
    ).foreach { case (contractorDetail, selectedDetailPage, screenerPage, amendIndividualRemoveDetail, dummyDetail) =>
      s"when contractorDetail is '$contractorDetail'" - {

        s"cleanup: must remove '$selectedDetailPage' userAnswers and set '$screenerPage' to No when Yes is selected" in {
          val userAnswers = emptyUserAnswers
            .set(selectedDetailPage(id, AmendSubcontractor), dummyDetail)
            .success
            .value
            .set(screenerPage(id, AmendSubcontractor), true)
            .success
            .value

          val updatedUserAnswers =
            userAnswers
              .set(AmendIndividualRemoveDetailYesNoPage(amendIndividualRemoveDetail, id, AmendSubcontractor), true)
              .success
              .value

          updatedUserAnswers.get(selectedDetailPage(id, AmendSubcontractor)) mustBe None
          updatedUserAnswers.get(screenerPage(id, AmendSubcontractor)) mustBe Some(false)
        }

        s"cleanup: must retain '$selectedDetailPage' userAnswers and keep '$screenerPage' as Yes when No is selected" in {
          val userAnswers = emptyUserAnswers
            .set(selectedDetailPage(id, AmendSubcontractor), dummyDetail)
            .success
            .value
            .set(screenerPage(id, AmendSubcontractor), true)
            .success
            .value

          val updatedUserAnswers =
            userAnswers
              .set(AmendIndividualRemoveDetailYesNoPage(amendIndividualRemoveDetail, id, AmendSubcontractor), false)
              .success
              .value

          updatedUserAnswers.get(selectedDetailPage(id, AmendSubcontractor)) mustBe Some(dummyDetail)
          updatedUserAnswers.get(screenerPage(id, AmendSubcontractor)) mustBe Some(true)
        }
      }
    }

    "when contractorDetail is trading-name" - {

      s"cleanup: must remove TradingNameOfSubcontractorPage userAnswers when Yes is selected" in {
        val userAnswers = emptyUserAnswers
          .set(TradingNameOfSubcontractorPage(id, AmendSubcontractor), "Test name")
          .success
          .value

        val updatedUserAnswers =
          userAnswers
            .set(
              AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.TradingName, id, AmendSubcontractor),
              true
            )
            .success
            .value

        updatedUserAnswers.get(TradingNameOfSubcontractorPage(id, AmendSubcontractor)) mustBe None
      }

      s"cleanup: must retain TradingNameOfSubcontractorPage and update " +
        s"IndividualNamesOptionsPage SubcontractorName and TradingName selected when No is selected" in {
          val userAnswers = emptyUserAnswers
            .set(
              IndividualNamesOptionsPage(id, AmendSubcontractor),
              Set(IndividualNamesOptions.SubcontractorName)
            )
            .success
            .value
            .set(TradingNameOfSubcontractorPage(id, AmendSubcontractor), "Test name")
            .success
            .value

          val updatedUserAnswers =
            userAnswers
              .set(
                AmendIndividualRemoveDetailYesNoPage(AmendIndividualRemoveDetail.TradingName, id, AmendSubcontractor),
                false
              )
              .success
              .value

          updatedUserAnswers.get(TradingNameOfSubcontractorPage(id, AmendSubcontractor)) mustBe Some("Test name")
          updatedUserAnswers.get(IndividualNamesOptionsPage(id, AmendSubcontractor)) mustBe Some(
            Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
          )
        }
    }
  }
}
