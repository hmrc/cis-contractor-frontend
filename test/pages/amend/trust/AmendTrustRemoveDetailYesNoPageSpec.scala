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

package pages.amend.trust

import models.address.{Address, Country}
import models.amend.trust.AmendTrustRemoveDetail
import models.contact.ContactMethodOptions
import models.JourneyNamespace.AmendSubcontractor
import pages.add.trust.*
import pages.behaviours.PageBehaviours

class AmendTrustRemoveDetailYesNoPageSpec extends PageBehaviours {
  "AmendTrustRemoveDetailYesNoPage" - {

    val amendTrustRemoveDetailYesNoPage = AmendTrustRemoveDetailYesNoPage(AmendTrustRemoveDetail.Address)

    beRetrievable[Boolean](amendTrustRemoveDetailYesNoPage)

    beSettable[Boolean](amendTrustRemoveDetailYesNoPage)

    beRemovable[Boolean](amendTrustRemoveDetailYesNoPage)

    val address = Address(
      addressLine1 = "line 1",
      addressLine2 = Some("line 2"),
      addressLine3 = Some("line 3"),
      addressLine4 = Some("line 4"),
      postcode = Some("NX1 1AA"),
      country = Some(Country(Some("GB"), Some("United Kingdom")))
    )

    "cleanup: must remove TrustAddressPage userAnswers and set TrustAddressYesNoPage to No when Yes is selected" in {
      val userAnswers = emptyUserAnswers
        .set(TrustAddressPage, address)
        .success
        .value
        .set(TrustAddressYesNoPage, true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers.set(AmendTrustRemoveDetailYesNoPage(AmendTrustRemoveDetail.Address), true).success.value

      updatedUserAnswers.get(TrustAddressPage) mustBe None
      updatedUserAnswers.get(TrustAddressYesNoPage) mustBe Some(false)
    }

    "cleanup: must retain TrustAddressPage userAnswers and keep TrustAddressYesNoPage as Yes when No is selected" in {
      val userAnswers = emptyUserAnswers
        .set(TrustAddressPage, address)
        .success
        .value
        .set(TrustAddressYesNoPage, true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers.set(AmendTrustRemoveDetailYesNoPage(AmendTrustRemoveDetail.Address), false).success.value

      updatedUserAnswers.get(TrustAddressPage) mustBe Some(address)
      updatedUserAnswers.get(TrustAddressYesNoPage) mustBe Some(true)
    }

    "cleanup: must remove all methods of contact userAnswers and set AddTrustContactMethodsYesNoPage to No when Yes is selected" in {
      val userAnswers = emptyUserAnswers
        .set(
          TrustContactMethodOptionsPage,
          Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
        )
        .success
        .value
        .set(TrustEmailAddressPage, "old@email.com")
        .success
        .value
        .set(TrustPhoneNumberPage, "01234567890")
        .success
        .value
        .set(TrustMobileNumberPage, "01234567890")
        .success
        .value
        .set(AddTrustContactMethodsYesNoPage, true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers.set(AmendTrustRemoveDetailYesNoPage(AmendTrustRemoveDetail.ContactDetails), true).success.value

      updatedUserAnswers.get(TrustContactMethodOptionsPage) mustBe None
      updatedUserAnswers.get(TrustEmailAddressPage) mustBe None
      updatedUserAnswers.get(TrustPhoneNumberPage) mustBe None
      updatedUserAnswers.get(TrustMobileNumberPage) mustBe None
      updatedUserAnswers.get(AddTrustContactMethodsYesNoPage) mustBe Some(false)
    }

    "cleanup: must retain all methods of contact userAnswers and keep AddTrustContactMethodsYesNoPage as Yes when No is selected" in {
      val userAnswers = emptyUserAnswers
        .set(
          TrustContactMethodOptionsPage,
          Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
        )
        .success
        .value
        .set(TrustEmailAddressPage, "old@email.com")
        .success
        .value
        .set(TrustPhoneNumberPage, "01234567890")
        .success
        .value
        .set(TrustMobileNumberPage, "01234567890")
        .success
        .value
        .set(AddTrustContactMethodsYesNoPage, true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers.set(AmendTrustRemoveDetailYesNoPage(AmendTrustRemoveDetail.ContactDetails), false).success.value

      updatedUserAnswers.get(TrustContactMethodOptionsPage) mustBe Some(
        Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
      )
      updatedUserAnswers.get(TrustEmailAddressPage) mustBe Some("old@email.com")
      updatedUserAnswers.get(TrustPhoneNumberPage) mustBe Some("01234567890")
      updatedUserAnswers.get(TrustMobileNumberPage) mustBe Some("01234567890")
      updatedUserAnswers.get(AddTrustContactMethodsYesNoPage) mustBe Some(true)
    }

    Seq(
      ("utr", TrustUtrPage, TrustUtrYesNoPage, AmendTrustRemoveDetail.Utr, "7777777777"),
      (
        "works-reference-number",
        TrustWorksReferencePage,
        TrustWorksReferenceYesNoPage,
        AmendTrustRemoveDetail.WorksReferenceNumber,
        "WR-001"
      )
    ).foreach { case (contractorDetail, selectedDetailPage, screenerPage, amendTrustRemoveDetail, dummyDetail) =>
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
            userAnswers.set(AmendTrustRemoveDetailYesNoPage(amendTrustRemoveDetail), true).success.value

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
            userAnswers.set(AmendTrustRemoveDetailYesNoPage(amendTrustRemoveDetail), false).success.value

          updatedUserAnswers.get(selectedDetailPage) mustBe Some(dummyDetail)
          updatedUserAnswers.get(screenerPage) mustBe Some(true)
        }
      }
    }
  }

  "AmendTrustRemoveDetailYesNoPage with id" - {
    val id               = "testId"
    val journeyNamespace = AmendSubcontractor

    val amendTrustRemoveDetailYesNoPage =
      AmendTrustRemoveDetailYesNoPage(AmendTrustRemoveDetail.Address, Some(id))

    beRetrievable[Boolean](amendTrustRemoveDetailYesNoPage)

    beSettable[Boolean](amendTrustRemoveDetailYesNoPage)

    beRemovable[Boolean](amendTrustRemoveDetailYesNoPage)

    val address = Address(
      addressLine1 = "line 1",
      addressLine2 = Some("line 2"),
      addressLine3 = Some("line 3"),
      addressLine4 = Some("line 4"),
      postcode = Some("NX1 1AA"),
      country = Some(Country(Some("GB"), Some("United Kingdom")))
    )

    "cleanup: must remove TrustAddressPage userAnswers and set TrustAddressYesNoPage to No when Yes is selected" in {
      val userAnswers = emptyUserAnswers
        .set(TrustAddressPage(id, journeyNamespace), address)
        .success
        .value
        .set(TrustAddressYesNoPage(id, journeyNamespace), true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers.set(AmendTrustRemoveDetailYesNoPage(AmendTrustRemoveDetail.Address, Some(id)), true).success.value

      updatedUserAnswers.get(TrustAddressPage(id, journeyNamespace)) mustBe None
      updatedUserAnswers.get(TrustAddressYesNoPage(id, journeyNamespace)) mustBe Some(false)
    }

    "cleanup: must retain TrustAddressPage userAnswers and keep TrustAddressYesNoPage as Yes when No is selected" in {
      val userAnswers = emptyUserAnswers
        .set(TrustAddressPage(id, journeyNamespace), address)
        .success
        .value
        .set(TrustAddressYesNoPage(id, journeyNamespace), true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers.set(AmendTrustRemoveDetailYesNoPage(AmendTrustRemoveDetail.Address, Some(id)), false).success.value

      updatedUserAnswers.get(TrustAddressPage(id, journeyNamespace)) mustBe Some(address)
      updatedUserAnswers.get(TrustAddressYesNoPage(id, journeyNamespace)) mustBe Some(true)
    }

    "cleanup: must remove all methods of contact userAnswers and set AddTrustContactMethodsYesNoPage to No when Yes is selected" in {
      val userAnswers = emptyUserAnswers
        .set(
          TrustContactMethodOptionsPage(id, journeyNamespace),
          Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
        )
        .success
        .value
        .set(TrustEmailAddressPage(id, journeyNamespace), "old@email.com")
        .success
        .value
        .set(TrustPhoneNumberPage(id, journeyNamespace), "01234567890")
        .success
        .value
        .set(TrustMobileNumberPage(id, journeyNamespace), "01234567890")
        .success
        .value
        .set(AddTrustContactMethodsYesNoPage(id, journeyNamespace), true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers
          .set(AmendTrustRemoveDetailYesNoPage(AmendTrustRemoveDetail.ContactDetails, Some(id)), true)
          .success
          .value

      updatedUserAnswers.get(TrustContactMethodOptionsPage(id, journeyNamespace)) mustBe None
      updatedUserAnswers.get(TrustEmailAddressPage(id, journeyNamespace)) mustBe None
      updatedUserAnswers.get(TrustPhoneNumberPage(id, journeyNamespace)) mustBe None
      updatedUserAnswers.get(TrustMobileNumberPage(id, journeyNamespace)) mustBe None
      updatedUserAnswers.get(AddTrustContactMethodsYesNoPage(id, journeyNamespace)) mustBe Some(false)
    }

    "cleanup: must retain all methods of contact userAnswers and keep AddTrustContactMethodsYesNoPage as Yes when No is selected" in {
      val userAnswers = emptyUserAnswers
        .set(
          TrustContactMethodOptionsPage(id, journeyNamespace),
          Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
        )
        .success
        .value
        .set(TrustEmailAddressPage(id, journeyNamespace), "old@email.com")
        .success
        .value
        .set(TrustPhoneNumberPage(id, journeyNamespace), "01234567890")
        .success
        .value
        .set(TrustMobileNumberPage(id, journeyNamespace), "01234567890")
        .success
        .value
        .set(AddTrustContactMethodsYesNoPage(id, journeyNamespace), true)
        .success
        .value

      val updatedUserAnswers =
        userAnswers
          .set(AmendTrustRemoveDetailYesNoPage(AmendTrustRemoveDetail.ContactDetails, Some(id)), false)
          .success
          .value

      updatedUserAnswers.get(TrustContactMethodOptionsPage(id, journeyNamespace)) mustBe Some(
        Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
      )
      updatedUserAnswers.get(TrustEmailAddressPage(id, journeyNamespace)) mustBe Some("old@email.com")
      updatedUserAnswers.get(TrustPhoneNumberPage(id, journeyNamespace)) mustBe Some("01234567890")
      updatedUserAnswers.get(TrustMobileNumberPage(id, journeyNamespace)) mustBe Some("01234567890")
      updatedUserAnswers.get(AddTrustContactMethodsYesNoPage(id, journeyNamespace)) mustBe Some(true)
    }

    Seq(
      (
        "utr",
        TrustUtrPage(id, journeyNamespace),
        TrustUtrYesNoPage(id, journeyNamespace),
        AmendTrustRemoveDetail.Utr,
        "7777777777"
      ),
      (
        "works-reference-number",
        TrustWorksReferencePage(id, journeyNamespace),
        TrustWorksReferenceYesNoPage(id, journeyNamespace),
        AmendTrustRemoveDetail.WorksReferenceNumber,
        "WR-001"
      )
    ).foreach { case (contractorDetail, selectedDetailPage, screenerPage, amendTrustRemoveDetail, dummyDetail) =>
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
            userAnswers.set(AmendTrustRemoveDetailYesNoPage(amendTrustRemoveDetail, Some(id)), true).success.value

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
            userAnswers.set(AmendTrustRemoveDetailYesNoPage(amendTrustRemoveDetail, Some(id)), false).success.value

          updatedUserAnswers.get(selectedDetailPage) mustBe Some(dummyDetail)
          updatedUserAnswers.get(screenerPage) mustBe Some(true)
        }
      }
    }
  }
}
