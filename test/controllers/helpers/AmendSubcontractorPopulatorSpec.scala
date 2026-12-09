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

package controllers.helpers

import base.SpecBase
import models.JourneyNamespace.AmendSubcontractor
import models.TypeOfSubcontractor.{Individualorsoletrader, Limitedcompany, Partnership, Trust}
import models.add.{IndividualNamesOptions, SubcontractorName}
import models.address.{Address, Country}
import models.amend.OriginalIndividualAnswers
import models.amend.company.OriginalCompanyAnswers
import models.amend.partnership.OriginalPartnershipAnswers
import models.amend.trust.OriginalTrustAnswers
import models.contact.ContactMethodOptions.{Email, Mobile, Phone}
import models.response.SubcontractorResponse
import pages.add.*
import pages.add.company.*
import pages.add.partnership.*
import pages.add.trust.*
import pages.amend.ShowVerificationDetailsPage
import queries.*

class AmendSubcontractorPopulatorSpec extends SpecBase {

  private val cisId             = "INST-123"
  private val subbieResourceRef = 1001L

  private val expectedAddress =
    Address(
      addressLine1 = "12 Harbor View Road",
      addressLine2 = Some("Amity Island"),
      addressLine3 = Some("Bodmin"),
      addressLine4 = Some("Cornwall"),
      postcode = Some("PL31 2HL"),
      country = Some(
        Country(
          code = None,
          name = Some("England")
        )
      )
    )

  private val baseSubcontractor =
    SubcontractorResponse(
      subcontractorId = 1L,
      utr = Some("1123456789"),
      pageVisited = Some(2),
      partnerUtr = Some("2234567890"),
      crn = Some("12345678"),
      firstName = Some("John"),
      nino = Some("AA123456A"),
      secondName = Some("Middle"),
      surname = Some("Smith"),
      partnershipTradingName = Some("Test Partnership"),
      tradingName = Some("Test Trading Name"),
      subcontractorType = Some("soletrader"),
      addressLine1 = Some("12 Harbor View Road"),
      addressLine2 = Some("Amity Island"),
      addressLine3 = Some("Bodmin"),
      addressLine4 = Some("Cornwall"),
      country = Some("England"),
      postcode = Some("PL31 2HL"),
      emailAddress = Some("test@example.com"),
      phoneNumber = Some("02070000000"),
      mobilePhoneNumber = Some("07123456789"),
      worksReferenceNumber = Some("XLS345-MM"),
      createDate = None,
      lastUpdate = None,
      subbieResourceRef = Some(subbieResourceRef),
      matched = Some("Y"),
      autoVerified = Some("N"),
      verified = Some("Y"),
      verificationNumber = Some("V1234567890"),
      taxTreatment = Some("gross"),
      verificationDate = None,
      version = Some(3),
      updatedTaxTreatment = None,
      lastMonthlyReturnDate = None,
      pendingVerifications = Some(0)
    )

  "AmendSubcontractorPopulator" - {

    "IndividualPopulator" - {

      "must populate individual user answers" in {
        val result =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, baseSubcontractor)

        result.isSuccess mustBe true

        val answers = result.get

        answers.get(TypeOfSubcontractorPage).value mustBe Individualorsoletrader
        answers.get(IndividualNamesOptionsPage).value mustBe Set(
          IndividualNamesOptions.SubcontractorName,
          IndividualNamesOptions.TradingName
        )
        answers.get(TradingNameOfSubcontractorPage).value mustBe "Test Trading Name"
        answers.get(OriginalSubcontractorQuery).value mustBe baseSubcontractor
        answers.get(AmendSubbieResourceRefQuery).value mustBe subbieResourceRef

        answers.get(SubcontractorNamePage).value mustBe SubcontractorName(
          firstName = "John",
          middleName = Some("Middle"),
          lastName = "Smith"
        )

        answers.get(SubAddressYesNoPage).value mustBe true
        answers.get(AddressOfSubcontractorPage).value mustBe expectedAddress

        answers.get(AddIndividualContactMethodsYesNoPage).value mustBe true
        answers.get(IndividualContactMethodOptionsPage).value mustBe Set(Email, Phone, Mobile)
        answers.get(IndividualEmailAddressPage).value mustBe "test@example.com"
        answers.get(IndividualPhoneNumberPage).value mustBe "02070000000"
        answers.get(IndividualMobileNumberPage).value mustBe "07123456789"

        answers.get(UniqueTaxpayerReferenceYesNoPage).value mustBe true
        answers.get(SubcontractorsUniqueTaxpayerReferencePage).value mustBe "1123456789"

        answers.get(NationalInsuranceNumberYesNoPage).value mustBe true
        answers.get(SubNationalInsuranceNumberPage).value mustBe "AA123456A"

        answers.get(WorksReferenceNumberYesNoPage).value mustBe true
        answers.get(WorksReferenceNumberPage).value mustBe "XLS345-MM"

        answers.get(ShowVerificationDetailsPage).value mustBe true
        answers.get(CisIdQuery).value mustBe cisId

        answers.get(OriginalIndividualAnswersQuery).value mustBe OriginalIndividualAnswers(
          individualNamesOptions = Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName),
          tradingName = Some("Test Trading Name"),
          subcontractorName = Some(
            SubcontractorName(
              firstName = "John",
              middleName = Some("Middle"),
              lastName = "Smith"
            )
          ),
          addressYesNo = Some(true),
          address = Some(expectedAddress),
          individualContactMethodsYesNo = Some(true),
          individualContactMethod = Set(Email, Phone, Mobile),
          email = Some("test@example.com"),
          phone = Some("02070000000"),
          mobile = Some("07123456789"),
          utrYesNo = Some(true),
          utr = Some("1123456789"),
          ninoYesNo = Some(true),
          nino = Some("AA123456A"),
          worksReferenceYesNo = Some(true),
          worksReference = Some("XLS345-MM"),
          verificationNumber = Some("V1234567890")
        )
      }

      "must set IndividualNamesOptionsPage answer to SubcontractorName when trading name is missing" in {
        val subcontractor =
          baseSubcontractor.copy(
            tradingName = None
          )

        val answers =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(IndividualNamesOptionsPage).value mustBe Set(IndividualNamesOptions.SubcontractorName)
        answers.get(TradingNameOfSubcontractorPage) mustBe None

        answers.get(OriginalIndividualAnswersQuery).value.individualNamesOptions mustBe Set(
          IndividualNamesOptions.SubcontractorName
        )
        answers.get(OriginalIndividualAnswersQuery).value.tradingName mustBe None
      }

      "must set IndividualNamesOptionsPage answer to TradingName when subcontractor name is missing" in {
        val subcontractor =
          baseSubcontractor.copy(
            firstName = None,
            secondName = None,
            surname = None
          )

        val answers =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(IndividualNamesOptionsPage).value mustBe Set(IndividualNamesOptions.TradingName)
        answers.get(SubcontractorNamePage) mustBe None

        answers.get(OriginalIndividualAnswersQuery).value.individualNamesOptions mustBe Set(
          IndividualNamesOptions.TradingName
        )
        answers.get(OriginalIndividualAnswersQuery).value.subcontractorName mustBe None
      }

      "must populate subcontractor name when only surname is in subcontractor name" in {
        val subcontractor =
          baseSubcontractor.copy(
            firstName = None,
            secondName = None,
            surname = Some("Smith")
          )

        val answers =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(SubcontractorNamePage) mustBe Some(SubcontractorName("", None, "Smith"))
        answers.get(OriginalIndividualAnswersQuery).value.subcontractorName mustBe Some(
          SubcontractorName("", None, "Smith")
        )
      }

      "must populate subcontractor name when only firstName is in subcontractor name" in {
        val subcontractor =
          baseSubcontractor.copy(
            firstName = Some("John"),
            secondName = None,
            surname = None
          )

        val answers =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(SubcontractorNamePage) mustBe Some(SubcontractorName("John", None, ""))
        answers.get(OriginalIndividualAnswersQuery).value.subcontractorName mustBe Some(
          SubcontractorName("John", None, "")
        )
      }

      "must populate subcontractor name when only secondName is in subcontractor name" in {
        val subcontractor =
          baseSubcontractor.copy(
            firstName = None,
            secondName = Some("Middle"),
            surname = None
          )

        val answers =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(SubcontractorNamePage) mustBe Some(SubcontractorName("", Some("Middle"), ""))
        answers.get(OriginalIndividualAnswersQuery).value.subcontractorName mustBe Some(
          SubcontractorName("", Some("Middle"), "")
        )
      }
    }

    "IndividualPopulator with id" - {
      val id = "testId"

      "must populate individual user answers" in {
        val result =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, baseSubcontractor, Some(id))

        result.isSuccess mustBe true

        val answers = result.get

        answers.get(TypeOfSubcontractorPage(id, AmendSubcontractor)).value mustBe Individualorsoletrader
        answers.get(IndividualNamesOptionsPage(id, AmendSubcontractor)).value mustBe Set(
          IndividualNamesOptions.SubcontractorName,
          IndividualNamesOptions.TradingName
        )
        answers.get(TradingNameOfSubcontractorPage(id, AmendSubcontractor)).value mustBe "Test Trading Name"
        answers
          .get(OriginalSubcontractorQuery(id, AmendSubcontractor))
          .value mustBe baseSubcontractor
        answers
          .get(AmendSubbieResourceRefQuery(id, AmendSubcontractor))
          .value mustBe subbieResourceRef

        answers.get(SubcontractorNamePage(id, AmendSubcontractor)).value mustBe SubcontractorName(
          firstName = "John",
          middleName = Some("Middle"),
          lastName = "Smith"
        )

        answers.get(SubAddressYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(AddressOfSubcontractorPage(id, AmendSubcontractor)).value mustBe expectedAddress

        answers.get(AddIndividualContactMethodsYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(IndividualContactMethodOptionsPage(id, AmendSubcontractor)).value mustBe Set(Email, Phone, Mobile)
        answers.get(IndividualEmailAddressPage(id, AmendSubcontractor)).value mustBe "test@example.com"
        answers.get(IndividualPhoneNumberPage(id, AmendSubcontractor)).value mustBe "02070000000"
        answers.get(IndividualMobileNumberPage(id, AmendSubcontractor)).value mustBe "07123456789"

        answers.get(UniqueTaxpayerReferenceYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(SubcontractorsUniqueTaxpayerReferencePage(id, AmendSubcontractor)).value mustBe "1123456789"

        answers.get(NationalInsuranceNumberYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(SubNationalInsuranceNumberPage(id, AmendSubcontractor)).value mustBe "AA123456A"

        answers.get(WorksReferenceNumberYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(WorksReferenceNumberPage(id, AmendSubcontractor)).value mustBe "XLS345-MM"

        answers.get(ShowVerificationDetailsPage(id, AmendSubcontractor)).value mustBe true
        answers.get(CisIdQuery(id, AmendSubcontractor)).value mustBe cisId

        answers
          .get(OriginalIndividualAnswersQuery(id, AmendSubcontractor))
          .value mustBe OriginalIndividualAnswers(
          individualNamesOptions = Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName),
          tradingName = Some("Test Trading Name"),
          subcontractorName = Some(
            SubcontractorName(
              firstName = "John",
              middleName = Some("Middle"),
              lastName = "Smith"
            )
          ),
          addressYesNo = Some(true),
          address = Some(expectedAddress),
          individualContactMethodsYesNo = Some(true),
          individualContactMethod = Set(Email, Phone, Mobile),
          email = Some("test@example.com"),
          phone = Some("02070000000"),
          mobile = Some("07123456789"),
          utrYesNo = Some(true),
          utr = Some("1123456789"),
          ninoYesNo = Some(true),
          nino = Some("AA123456A"),
          worksReferenceYesNo = Some(true),
          worksReference = Some("XLS345-MM"),
          verificationNumber = Some("V1234567890")
        )
      }

      "must set IndividualNamesOptionsPage answer to SubcontractorName when trading name is missing" in {
        val subcontractor =
          baseSubcontractor.copy(
            tradingName = None
          )

        val answers =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, subcontractor, Some(id))
            .get

        answers.get(IndividualNamesOptionsPage(id, AmendSubcontractor)).value mustBe Set(
          IndividualNamesOptions.SubcontractorName
        )
        answers.get(TradingNameOfSubcontractorPage(id, AmendSubcontractor)) mustBe None

        answers
          .get(OriginalIndividualAnswersQuery(id, AmendSubcontractor))
          .value
          .individualNamesOptions mustBe Set(
          IndividualNamesOptions.SubcontractorName
        )
        answers
          .get(OriginalIndividualAnswersQuery(id, AmendSubcontractor))
          .value
          .tradingName mustBe None
      }

      "must set IndividualNamesOptionsPage answer to TradingName when subcontractor name is missing" in {
        val subcontractor =
          baseSubcontractor.copy(
            firstName = None,
            secondName = None,
            surname = None
          )

        val answers =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, subcontractor, Some(id))
            .get

        answers.get(IndividualNamesOptionsPage(id, AmendSubcontractor)).value mustBe Set(
          IndividualNamesOptions.TradingName
        )
        answers.get(SubcontractorNamePage(id, AmendSubcontractor)) mustBe None

        answers
          .get(OriginalIndividualAnswersQuery(id, AmendSubcontractor))
          .value
          .individualNamesOptions mustBe Set(
          IndividualNamesOptions.TradingName
        )
        answers
          .get(OriginalIndividualAnswersQuery(id, AmendSubcontractor))
          .value
          .subcontractorName mustBe None
      }

      "must populate subcontractor name when only surname is in subcontractor name" in {
        val subcontractor =
          baseSubcontractor.copy(
            firstName = None,
            secondName = None,
            surname = Some("Smith")
          )

        val answers =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, subcontractor, Some(id))
            .get

        answers.get(SubcontractorNamePage(id, AmendSubcontractor)) mustBe Some(SubcontractorName("", None, "Smith"))
        answers
          .get(OriginalIndividualAnswersQuery(id, AmendSubcontractor))
          .value
          .subcontractorName mustBe Some(
          SubcontractorName("", None, "Smith")
        )
      }

      "must populate subcontractor name when only firstName is in subcontractor name" in {
        val subcontractor =
          baseSubcontractor.copy(
            firstName = Some("John"),
            secondName = None,
            surname = None
          )

        val answers =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, subcontractor, Some(id))
            .get

        answers.get(SubcontractorNamePage(id, AmendSubcontractor)) mustBe Some(SubcontractorName("John", None, ""))
        answers
          .get(OriginalIndividualAnswersQuery(id, AmendSubcontractor))
          .value
          .subcontractorName mustBe Some(
          SubcontractorName("John", None, "")
        )
      }

      "must populate subcontractor name when only secondName is in subcontractor name" in {
        val subcontractor =
          baseSubcontractor.copy(
            firstName = None,
            secondName = Some("Middle"),
            surname = None
          )

        val answers =
          AmendSubcontractorPopulator.IndividualPopulator
            .populate(emptyUserAnswers, cisId, subcontractor, Some(id))
            .get

        answers.get(SubcontractorNamePage(id, AmendSubcontractor)) mustBe Some(
          SubcontractorName("", Some("Middle"), "")
        )
        answers
          .get(OriginalIndividualAnswersQuery(id, AmendSubcontractor))
          .value
          .subcontractorName mustBe Some(
          SubcontractorName("", Some("Middle"), "")
        )
      }
    }

    "CompanyPopulator" - {

      "must populate company user answers" in {
        val subcontractor =
          baseSubcontractor.copy(
            subcontractorType = Some("company")
          )

        val result =
          AmendSubcontractorPopulator.CompanyPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)

        result.isSuccess mustBe true

        val answers = result.get

        answers.get(TypeOfSubcontractorPage).value mustBe Limitedcompany
        answers.get(CompanyNamePage).value mustBe "Test Trading Name"

        answers.get(CompanyAddressYesNoPage).value mustBe true
        answers.get(CompanyAddressPage).value mustBe expectedAddress

        answers.get(AddCompanyContactMethodsYesNoPage).value mustBe true
        answers.get(CompanyContactMethodOptionsPage).value mustBe Set(Email, Phone, Mobile)
        answers.get(CompanyEmailAddressPage).value mustBe "test@example.com"
        answers.get(CompanyPhoneNumberPage).value mustBe "02070000000"
        answers.get(CompanyMobileNumberPage).value mustBe "07123456789"

        answers.get(CompanyUtrYesNoPage).value mustBe true
        answers.get(CompanyUtrPage).value mustBe "1123456789"

        answers.get(CompanyCrnYesNoPage).value mustBe true
        answers.get(CompanyCrnPage).value mustBe "12345678"
        answers.get(OriginalSubcontractorQuery).value mustBe subcontractor

        answers.get(CompanyWorksReferenceYesNoPage).value mustBe true
        answers.get(CompanyWorksReferencePage).value mustBe "XLS345-MM"

        answers.get(ShowVerificationDetailsPage).value mustBe true
        answers.get(CisIdQuery).value mustBe cisId

        answers.get(OriginalCompanyAnswersQuery).value mustBe OriginalCompanyAnswers(
          companyName = Some("Test Trading Name"),
          addressYesNo = Some(true),
          address = Some(expectedAddress),
          companyContactMethodsYesNo = Some(true),
          companyContactMethod = Set(Email, Phone, Mobile),
          email = Some("test@example.com"),
          phone = Some("02070000000"),
          mobile = Some("07123456789"),
          crnYesNo = Some(true),
          crn = Some("12345678"),
          utrYesNo = Some(true),
          utr = Some("1123456789"),
          worksReferenceYesNo = Some(true),
          worksReference = Some("XLS345-MM"),
          verificationNumber = Some("V1234567890")
        )
      }

      "must set optional company answers to false when values are missing" in {
        val subcontractor =
          baseSubcontractor.copy(
            tradingName = None,
            utr = None,
            crn = None,
            worksReferenceNumber = None
          )

        val answers =
          AmendSubcontractorPopulator.CompanyPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(CompanyNamePage) mustBe None

        answers.get(CompanyUtrYesNoPage).value mustBe false
        answers.get(CompanyUtrPage) mustBe None

        answers.get(CompanyCrnYesNoPage).value mustBe false
        answers.get(CompanyCrnPage) mustBe None

        answers.get(CompanyWorksReferenceYesNoPage).value mustBe false
        answers.get(CompanyWorksReferencePage) mustBe None

        val original = answers.get(OriginalCompanyAnswersQuery).value

        original.companyName mustBe None
        original.utrYesNo mustBe Some(false)
        original.utr mustBe None
        original.crnYesNo mustBe Some(false)
        original.crn mustBe None
        original.worksReferenceYesNo mustBe Some(false)
        original.worksReference mustBe None
      }
    }

    "CompanyPopulator with id" - {
      val id = "testId"

      "must populate company user answers" in {
        val subcontractor =
          baseSubcontractor.copy(
            subcontractorType = Some("company")
          )

        val result =
          AmendSubcontractorPopulator.CompanyPopulator
            .populate(emptyUserAnswers, cisId, subcontractor, Some(id))

        result.isSuccess mustBe true

        val answers = result.get

        answers.get(TypeOfSubcontractorPage(id, AmendSubcontractor)).value mustBe Limitedcompany
        answers.get(CompanyNamePage(id, AmendSubcontractor)).value mustBe "Test Trading Name"

        answers.get(CompanyAddressYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(CompanyAddressPage(id, AmendSubcontractor)).value mustBe expectedAddress

        answers.get(AddCompanyContactMethodsYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(CompanyContactMethodOptionsPage(id, AmendSubcontractor)).value mustBe Set(Email, Phone, Mobile)
        answers.get(CompanyEmailAddressPage(id, AmendSubcontractor)).value mustBe "test@example.com"
        answers.get(CompanyPhoneNumberPage(id, AmendSubcontractor)).value mustBe "02070000000"
        answers.get(CompanyMobileNumberPage(id, AmendSubcontractor)).value mustBe "07123456789"

        answers.get(CompanyUtrYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(CompanyUtrPage(id, AmendSubcontractor)).value mustBe "1123456789"

        answers.get(CompanyCrnYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(CompanyCrnPage(id, AmendSubcontractor)).value mustBe "12345678"
        answers
          .get(OriginalSubcontractorQuery(id, AmendSubcontractor))
          .value mustBe subcontractor

        answers.get(CompanyWorksReferenceYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(CompanyWorksReferencePage(id, AmendSubcontractor)).value mustBe "XLS345-MM"

        answers.get(ShowVerificationDetailsPage(id, AmendSubcontractor)).value mustBe true
        answers.get(CisIdQuery(id, AmendSubcontractor)).value mustBe cisId

        answers
          .get(OriginalCompanyAnswersQuery(id, AmendSubcontractor))
          .value mustBe OriginalCompanyAnswers(
          companyName = Some("Test Trading Name"),
          addressYesNo = Some(true),
          address = Some(expectedAddress),
          companyContactMethodsYesNo = Some(true),
          companyContactMethod = Set(Email, Phone, Mobile),
          email = Some("test@example.com"),
          phone = Some("02070000000"),
          mobile = Some("07123456789"),
          crnYesNo = Some(true),
          crn = Some("12345678"),
          utrYesNo = Some(true),
          utr = Some("1123456789"),
          worksReferenceYesNo = Some(true),
          worksReference = Some("XLS345-MM"),
          verificationNumber = Some("V1234567890")
        )
      }

      "must set optional company answers to false when values are missing" in {
        val subcontractor =
          baseSubcontractor.copy(
            tradingName = None,
            utr = None,
            crn = None,
            worksReferenceNumber = None
          )

        val answers =
          AmendSubcontractorPopulator.CompanyPopulator
            .populate(emptyUserAnswers, cisId, subcontractor, Some(id))
            .get

        answers.get(CompanyNamePage(id, AmendSubcontractor)) mustBe None

        answers.get(CompanyUtrYesNoPage(id, AmendSubcontractor)).value mustBe false
        answers.get(CompanyUtrPage(id, AmendSubcontractor)) mustBe None

        answers.get(CompanyCrnYesNoPage(id, AmendSubcontractor)).value mustBe false
        answers.get(CompanyCrnPage(id, AmendSubcontractor)) mustBe None

        answers.get(CompanyWorksReferenceYesNoPage(id, AmendSubcontractor)).value mustBe false
        answers.get(CompanyWorksReferencePage(id, AmendSubcontractor)) mustBe None

        val original =
          answers.get(OriginalCompanyAnswersQuery(id, AmendSubcontractor)).value

        original.companyName mustBe None
        original.utrYesNo mustBe Some(false)
        original.utr mustBe None
        original.crnYesNo mustBe Some(false)
        original.crn mustBe None
        original.worksReferenceYesNo mustBe Some(false)
        original.worksReference mustBe None
      }
    }

    "PartnershipPopulator" - {

      "must populate partnership user answers" in {
        val subcontractor =
          baseSubcontractor.copy(
            subcontractorType = Some("partnership")
          )

        val result =
          AmendSubcontractorPopulator.PartnershipPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)

        result.isSuccess mustBe true

        val answers = result.get

        answers.get(TypeOfSubcontractorPage).value mustBe Partnership
        answers.get(PartnershipNamePage).value mustBe "Test Partnership"

        answers.get(PartnershipAddressYesNoPage).value mustBe true
        answers.get(PartnershipAddressPage).value mustBe expectedAddress

        answers.get(AddPartnershipContactMethodsYesNoPage).value mustBe true
        answers.get(PartnershipContactMethodOptionsPage).value mustBe Set(Email, Phone, Mobile)
        answers.get(PartnershipEmailAddressPage).value mustBe "test@example.com"
        answers.get(PartnershipPhoneNumberPage).value mustBe "02070000000"
        answers.get(PartnershipMobileNumberPage).value mustBe "07123456789"

        answers.get(PartnershipHasUtrYesNoPage).value mustBe true
        answers.get(PartnershipUniqueTaxpayerReferencePage).value mustBe "1123456789"

        answers.get(PartnershipNominatedPartnerNamePage).value mustBe "Test Trading Name"

        answers.get(PartnershipNominatedPartnerUtrYesNoPage).value mustBe true
        answers.get(PartnershipNominatedPartnerUtrPage).value mustBe "2234567890"

        answers.get(PartnershipNominatedPartnerNinoYesNoPage).value mustBe true
        answers.get(PartnershipNominatedPartnerNinoPage).value mustBe "AA123456A"

        answers.get(PartnershipNominatedPartnerCrnYesNoPage).value mustBe true
        answers.get(PartnershipNominatedPartnerCrnPage).value mustBe "12345678"

        answers.get(PartnershipWorksReferenceNumberYesNoPage).value mustBe true
        answers.get(PartnershipWorksReferenceNumberPage).value mustBe "XLS345-MM"

        answers.get(ShowVerificationDetailsPage).value mustBe true
        answers.get(CisIdQuery).value mustBe cisId
        answers.get(OriginalSubcontractorQuery).value mustBe subcontractor

        answers.get(OriginalPartnershipAnswersQuery).value mustBe OriginalPartnershipAnswers(
          partnershipName = Some("Test Partnership"),
          addressYesNo = Some(true),
          address = Some(expectedAddress),
          partnershipContactMethodsYesNo = Some(true),
          partnershipContactMethodOptions = Set(Email, Phone, Mobile),
          email = Some("test@example.com"),
          phone = Some("02070000000"),
          mobile = Some("07123456789"),
          hasUtrYesNo = Some(true),
          utr = Some("1123456789"),
          nominatedPartnerName = Some("Test Trading Name"),
          nominatedPartnerUtrYesNo = Some(true),
          nominatedPartnerUtr = Some("2234567890"),
          nominatedPartnerNinoYesNo = Some(true),
          nominatedPartnerNino = Some("AA123456A"),
          nominatedPartnerCrnYesNo = Some(true),
          nominatedPartnerCrn = Some("12345678"),
          nominatedPartnerWorksReferenceYesNo = Some(true),
          nominatedPartnerWorksReference = Some("XLS345-MM"),
          verificationNumber = Some("V1234567890")
        )
      }

    }

    "PartnershipPopulator with id" - {
      val id = "testId"

      "must populate partnership user answers" in {
        val subcontractor =
          baseSubcontractor.copy(
            subcontractorType = Some("partnership")
          )

        val result =
          AmendSubcontractorPopulator.PartnershipPopulator
            .populate(emptyUserAnswers, cisId, subcontractor, Some(id))

        result.isSuccess mustBe true

        val answers = result.get

        answers.get(TypeOfSubcontractorPage(id, AmendSubcontractor)).value mustBe Partnership
        answers.get(PartnershipNamePage(id, AmendSubcontractor)).value mustBe "Test Partnership"

        answers.get(PartnershipAddressYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(PartnershipAddressPage(id, AmendSubcontractor)).value mustBe expectedAddress

        answers.get(AddPartnershipContactMethodsYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(PartnershipContactMethodOptionsPage(id, AmendSubcontractor)).value mustBe Set(Email, Phone, Mobile)
        answers.get(PartnershipEmailAddressPage(id, AmendSubcontractor)).value mustBe "test@example.com"
        answers.get(PartnershipPhoneNumberPage(id, AmendSubcontractor)).value mustBe "02070000000"
        answers.get(PartnershipMobileNumberPage(id, AmendSubcontractor)).value mustBe "07123456789"

        answers.get(PartnershipHasUtrYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(PartnershipUniqueTaxpayerReferencePage(id, AmendSubcontractor)).value mustBe "1123456789"

        answers.get(PartnershipNominatedPartnerNamePage(id, AmendSubcontractor)).value mustBe "Test Trading Name"

        answers.get(PartnershipNominatedPartnerUtrYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(PartnershipNominatedPartnerUtrPage(id, AmendSubcontractor)).value mustBe "2234567890"

        answers.get(PartnershipNominatedPartnerNinoYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(PartnershipNominatedPartnerNinoPage(id, AmendSubcontractor)).value mustBe "AA123456A"

        answers.get(PartnershipNominatedPartnerCrnYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(PartnershipNominatedPartnerCrnPage(id, AmendSubcontractor)).value mustBe "12345678"

        answers.get(PartnershipWorksReferenceNumberYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(PartnershipWorksReferenceNumberPage(id, AmendSubcontractor)).value mustBe "XLS345-MM"

        answers.get(ShowVerificationDetailsPage(id, AmendSubcontractor)).value mustBe true
        answers.get(CisIdQuery(id, AmendSubcontractor)).value mustBe cisId
        answers
          .get(OriginalSubcontractorQuery(id, AmendSubcontractor))
          .value mustBe subcontractor

        answers
          .get(OriginalPartnershipAnswersQuery(id, AmendSubcontractor))
          .value mustBe OriginalPartnershipAnswers(
          partnershipName = Some("Test Partnership"),
          addressYesNo = Some(true),
          address = Some(expectedAddress),
          partnershipContactMethodsYesNo = Some(true),
          partnershipContactMethodOptions = Set(Email, Phone, Mobile),
          email = Some("test@example.com"),
          phone = Some("02070000000"),
          mobile = Some("07123456789"),
          hasUtrYesNo = Some(true),
          utr = Some("1123456789"),
          nominatedPartnerName = Some("Test Trading Name"),
          nominatedPartnerUtrYesNo = Some(true),
          nominatedPartnerUtr = Some("2234567890"),
          nominatedPartnerNinoYesNo = Some(true),
          nominatedPartnerNino = Some("AA123456A"),
          nominatedPartnerCrnYesNo = Some(true),
          nominatedPartnerCrn = Some("12345678"),
          nominatedPartnerWorksReferenceYesNo = Some(true),
          nominatedPartnerWorksReference = Some("XLS345-MM"),
          verificationNumber = Some("V1234567890")
        )
      }

    }

    "TrustPopulator" - {

      "must populate trust user answers" in {
        val subcontractor =
          baseSubcontractor.copy(
            subcontractorType = Some("trust"),
            tradingName = Some("Test Trust"),
            partnershipTradingName = None
          )

        val result =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)

        result.isSuccess mustBe true

        val answers = result.get

        answers.get(TypeOfSubcontractorPage).value mustBe Trust
        answers.get(TrustNamePage).value mustBe "Test Trust"

        answers.get(TrustAddressYesNoPage).value mustBe true
        answers.get(TrustAddressPage).value mustBe expectedAddress

        answers.get(AddTrustContactMethodsYesNoPage).value mustBe true
        answers.get(TrustContactMethodOptionsPage).value mustBe Set(Email, Phone, Mobile)
        answers.get(TrustEmailAddressPage).value mustBe "test@example.com"
        answers.get(TrustPhoneNumberPage).value mustBe "02070000000"
        answers.get(TrustMobileNumberPage).value mustBe "07123456789"

        answers.get(TrustUtrYesNoPage).value mustBe true
        answers.get(TrustUtrPage).value mustBe "1123456789"

        answers.get(TrustWorksReferenceYesNoPage).value mustBe true
        answers.get(TrustWorksReferencePage).value mustBe "XLS345-MM"

        answers.get(ShowVerificationDetailsPage).value mustBe true
        answers.get(CisIdQuery).value mustBe cisId
        answers.get(OriginalSubcontractorQuery).value mustBe subcontractor

        answers.get(OriginalTrustAnswersQuery).value mustBe OriginalTrustAnswers(
          trustName = Some("Test Trust"),
          addressYesNo = Some(true),
          address = Some(expectedAddress),
          trustContactMethodsYesNo = Some(true),
          trustContactMethod = Set(Email, Phone, Mobile),
          email = Some("test@example.com"),
          phone = Some("02070000000"),
          mobile = Some("07123456789"),
          utrYesNo = Some(true),
          utr = Some("1123456789"),
          worksReferenceYesNo = Some(true),
          worksReference = Some("XLS345-MM"),
          verificationNumber = Some("V1234567890")
        )
      }

      "must use partnershipTradingName as trust name when tradingName is missing" in {
        val subcontractor =
          baseSubcontractor.copy(
            tradingName = None,
            partnershipTradingName = Some("Fallback Trust")
          )

        val answers =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(TrustNamePage).value mustBe "Fallback Trust"
        answers.get(OriginalTrustAnswersQuery).value.trustName mustBe Some("Fallback Trust")
      }

      "must not populate trust name when both name fields are missing" in {
        val subcontractor =
          baseSubcontractor.copy(
            tradingName = None,
            partnershipTradingName = None
          )

        val answers =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(TrustNamePage) mustBe None
        answers.get(OriginalTrustAnswersQuery).value.trustName mustBe None
      }
    }

    "TrustPopulator with id" - {
      val id = "testId"

      "must populate trust user answers" in {
        val subcontractor =
          baseSubcontractor.copy(
            subcontractorType = Some("trust"),
            tradingName = Some("Test Trust"),
            partnershipTradingName = None
          )

        val result =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor, Some(id))

        result.isSuccess mustBe true

        val answers = result.get

        answers.get(TypeOfSubcontractorPage(id, AmendSubcontractor)).value mustBe Trust
        answers.get(TrustNamePage(id, AmendSubcontractor)).value mustBe "Test Trust"

        answers.get(TrustAddressYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(TrustAddressPage(id, AmendSubcontractor)).value mustBe expectedAddress

        answers.get(AddTrustContactMethodsYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(TrustContactMethodOptionsPage(id, AmendSubcontractor)).value mustBe Set(Email, Phone, Mobile)
        answers.get(TrustEmailAddressPage(id, AmendSubcontractor)).value mustBe "test@example.com"
        answers.get(TrustPhoneNumberPage(id, AmendSubcontractor)).value mustBe "02070000000"
        answers.get(TrustMobileNumberPage(id, AmendSubcontractor)).value mustBe "07123456789"

        answers.get(TrustUtrYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(TrustUtrPage(id, AmendSubcontractor)).value mustBe "1123456789"

        answers.get(TrustWorksReferenceYesNoPage(id, AmendSubcontractor)).value mustBe true
        answers.get(TrustWorksReferencePage(id, AmendSubcontractor)).value mustBe "XLS345-MM"

        answers.get(ShowVerificationDetailsPage(id, AmendSubcontractor)).value mustBe true
        answers.get(CisIdQuery(id, AmendSubcontractor)).value mustBe cisId
        answers
          .get(OriginalSubcontractorQuery(id, AmendSubcontractor))
          .value mustBe subcontractor

        answers
          .get(OriginalTrustAnswersQuery(id, AmendSubcontractor))
          .value mustBe OriginalTrustAnswers(
          trustName = Some("Test Trust"),
          addressYesNo = Some(true),
          address = Some(expectedAddress),
          trustContactMethodsYesNo = Some(true),
          trustContactMethod = Set(Email, Phone, Mobile),
          email = Some("test@example.com"),
          phone = Some("02070000000"),
          mobile = Some("07123456789"),
          utrYesNo = Some(true),
          utr = Some("1123456789"),
          worksReferenceYesNo = Some(true),
          worksReference = Some("XLS345-MM"),
          verificationNumber = Some("V1234567890")
        )
      }

      "must use partnershipTradingName as trust name when tradingName is missing" in {
        val subcontractor =
          baseSubcontractor.copy(
            tradingName = None,
            partnershipTradingName = Some("Fallback Trust")
          )

        val answers =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor, Some(id))
            .get

        answers.get(TrustNamePage(id, AmendSubcontractor)).value mustBe "Fallback Trust"
        answers.get(OriginalTrustAnswersQuery(id, AmendSubcontractor)).value.trustName mustBe Some(
          "Fallback Trust"
        )
      }

      "must not populate trust name when both name fields are missing" in {
        val subcontractor =
          baseSubcontractor.copy(
            tradingName = None,
            partnershipTradingName = None
          )

        val answers =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor, Some(id))
            .get

        answers.get(TrustNamePage(id, AmendSubcontractor)) mustBe None
        answers
          .get(OriginalTrustAnswersQuery(id, AmendSubcontractor))
          .value
          .trustName mustBe None
      }
    }

    "shared helper behaviour" - {

      "must set address answer to false and leave address pages empty when address line 1 is missing" in {
        val subcontractor =
          baseSubcontractor.copy(
            addressLine1 = None,
            addressLine2 = None,
            addressLine3 = None,
            addressLine4 = None,
            postcode = None,
            country = None
          )

        val answers =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(TrustAddressYesNoPage).value mustBe false
        answers.get(TrustAddressPage) mustBe None

        val original = answers.get(OriginalTrustAnswersQuery).value

        original.addressYesNo mustBe Some(false)
        original.address mustBe None
      }

      "must set address answer to false when partial backend address data is returned without address line 1" in {
        val subcontractor =
          baseSubcontractor.copy(
            addressLine1 = None,
            addressLine2 = Some("Amity Island"),
            addressLine3 = Some("Bodmin"),
            addressLine4 = None,
            postcode = Some("PL31 2HL"),
            country = Some("England")
          )

        val answers =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(TrustAddressYesNoPage).value mustBe false
        answers.get(TrustAddressPage) mustBe None

        val original = answers.get(OriginalTrustAnswersQuery).value

        original.addressYesNo mustBe Some(false)
        original.address mustBe None
      }

      "must create country with no country code when country name is returned" in {
        val answers =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, baseSubcontractor)
            .get

        val country =
          answers
            .get(TrustAddressPage)
            .value
            .country
            .value

        country.code mustBe None
        country.name mustBe Some("England")
      }

      "must set contact method answer to false and leave contact pages empty when no contact details are returned" in {
        val subcontractor =
          baseSubcontractor.copy(
            emailAddress = None,
            phoneNumber = None,
            mobilePhoneNumber = None
          )

        val answers =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(AddTrustContactMethodsYesNoPage).value mustBe false
        answers.get(TrustContactMethodOptionsPage) mustBe None
        answers.get(TrustEmailAddressPage) mustBe None
        answers.get(TrustPhoneNumberPage) mustBe None
        answers.get(TrustMobileNumberPage) mustBe None

        val original = answers.get(OriginalTrustAnswersQuery).value

        original.trustContactMethodsYesNo mustBe Some(false)
        original.trustContactMethod mustBe Set.empty
        original.email mustBe None
        original.phone mustBe None
        original.mobile mustBe None
      }

      "must show verification details when subcontractor is verified" in {
        val subcontractor =
          baseSubcontractor.copy(
            verified = Some("Y"),
            pendingVerifications = Some(0)
          )

        val answers =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(ShowVerificationDetailsPage).value mustBe true
      }

      "must show verification details when subcontractor has pending verification" in {
        val subcontractor =
          baseSubcontractor.copy(
            verified = Some("N"),
            pendingVerifications = Some(1)
          )

        val answers =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(ShowVerificationDetailsPage).value mustBe true
      }

      "must hide verification details when subcontractor is not verified and has no pending verification" in {
        val subcontractor =
          baseSubcontractor.copy(
            verified = Some("N"),
            pendingVerifications = Some(0)
          )

        val answers =
          AmendSubcontractorPopulator.TrustPopulator
            .populate(emptyUserAnswers, cisId, subcontractor)
            .get

        answers.get(ShowVerificationDetailsPage).value mustBe false
      }
    }
  }
}
