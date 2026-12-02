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

package utils

import models.{JourneyNamespace, UserAnswers}
import pages.add.*
import pages.add.company.*
import pages.add.partnership.*
import pages.add.trust.*
import queries.{OriginalCompanyAnswersQuery, OriginalIndividualAnswersQuery, OriginalPartnershipAnswersQuery, OriginalTrustAnswersQuery}

object AmendmentHelper {

  def companyHasChanges(userAnswers: UserAnswers): Boolean =
    userAnswers.get(OriginalCompanyAnswersQuery).exists { original =>
      Seq(
        original.companyName                -> userAnswers.get(CompanyNamePage),
        original.addressYesNo               -> userAnswers.get(CompanyAddressYesNoPage),
        original.address                    -> userAnswers.get(CompanyAddressPage),
        original.companyContactMethodsYesNo -> userAnswers.get(AddCompanyContactMethodsYesNoPage),
        original.companyContactMethod       -> userAnswers.get(CompanyContactMethodOptionsPage).getOrElse(Set.empty),
        original.email                      -> userAnswers.get(CompanyEmailAddressPage),
        original.phone                      -> userAnswers.get(CompanyPhoneNumberPage),
        original.mobile                     -> userAnswers.get(CompanyMobileNumberPage),
        original.utrYesNo                   -> userAnswers.get(CompanyUtrYesNoPage),
        original.utr                        -> userAnswers.get(CompanyUtrPage),
        original.crnYesNo                   -> userAnswers.get(CompanyCrnYesNoPage),
        original.crn                        -> userAnswers.get(CompanyCrnPage),
        original.worksReferenceYesNo        -> userAnswers.get(CompanyWorksReferenceYesNoPage),
        original.worksReference             -> userAnswers.get(CompanyWorksReferencePage)
      ).exists { case (originalValue, currentValue) =>
        originalValue != currentValue
      }
    }

  def companyHasChanges(userAnswers: UserAnswers, id: String, namespace: JourneyNamespace): Boolean =
    userAnswers.get(OriginalCompanyAnswersQuery).exists { original => // TODO DTR-9463: Does query need updated with id?
      Seq(
        original.companyName                -> userAnswers.get(CompanyNamePage(id, namespace)),
        original.addressYesNo               -> userAnswers.get(CompanyAddressYesNoPage(id, namespace)),
        original.address                    -> userAnswers.get(CompanyAddressPage(id, namespace)),
        original.companyContactMethodsYesNo -> userAnswers.get(AddCompanyContactMethodsYesNoPage(id, namespace)),
        original.companyContactMethod       -> userAnswers
          .get(CompanyContactMethodOptionsPage(id, namespace))
          .getOrElse(Set.empty),
        original.email                      -> userAnswers.get(CompanyEmailAddressPage(id, namespace)),
        original.phone                      -> userAnswers.get(CompanyPhoneNumberPage(id, namespace)),
        original.mobile                     -> userAnswers.get(CompanyMobileNumberPage(id, namespace)),
        original.utrYesNo                   -> userAnswers.get(CompanyUtrYesNoPage(id, namespace)),
        original.utr                        -> userAnswers.get(CompanyUtrPage(id, namespace)),
        original.crnYesNo                   -> userAnswers.get(CompanyCrnYesNoPage(id, namespace)),
        original.crn                        -> userAnswers.get(CompanyCrnPage(id, namespace)),
        original.worksReferenceYesNo        -> userAnswers.get(CompanyWorksReferenceYesNoPage(id, namespace)),
        original.worksReference             -> userAnswers.get(CompanyWorksReferencePage(id, namespace))
      ).exists { case (originalValue, currentValue) =>
        originalValue != currentValue
      }
    }

  def partnershipHasChanges(userAnswers: UserAnswers): Boolean =
    userAnswers.get(OriginalPartnershipAnswersQuery).exists { original =>
      Seq(
        original.partnershipName                     -> userAnswers.get(PartnershipNamePage),
        original.addressYesNo                        -> userAnswers.get(PartnershipAddressYesNoPage),
        original.address                             -> userAnswers.get(PartnershipAddressPage),
        original.partnershipContactMethodsYesNo      -> userAnswers.get(AddPartnershipContactMethodsYesNoPage),
        original.partnershipContactMethodOptions     -> userAnswers
          .get(PartnershipContactMethodOptionsPage)
          .getOrElse(Set.empty),
        original.email                               -> userAnswers.get(PartnershipEmailAddressPage),
        original.phone                               -> userAnswers.get(PartnershipPhoneNumberPage),
        original.mobile                              -> userAnswers.get(PartnershipMobileNumberPage),
        original.hasUtrYesNo                         -> userAnswers.get(PartnershipHasUtrYesNoPage),
        original.utr                                 -> userAnswers.get(PartnershipUniqueTaxpayerReferencePage),
        original.nominatedPartnerName                -> userAnswers.get(PartnershipNominatedPartnerNamePage),
        original.nominatedPartnerUtrYesNo            -> userAnswers.get(PartnershipNominatedPartnerUtrYesNoPage),
        original.nominatedPartnerUtr                 -> userAnswers.get(PartnershipNominatedPartnerUtrPage),
        original.nominatedPartnerNinoYesNo           -> userAnswers.get(PartnershipNominatedPartnerNinoYesNoPage),
        original.nominatedPartnerNino                -> userAnswers.get(PartnershipNominatedPartnerNinoPage),
        original.nominatedPartnerCrnYesNo            -> userAnswers.get(PartnershipNominatedPartnerCrnYesNoPage),
        original.nominatedPartnerCrn                 -> userAnswers.get(PartnershipNominatedPartnerCrnPage),
        original.nominatedPartnerWorksReferenceYesNo -> userAnswers.get(PartnershipWorksReferenceNumberYesNoPage),
        original.nominatedPartnerWorksReference      -> userAnswers.get(PartnershipWorksReferenceNumberPage)
      ).exists { case (originalValue, currentValue) =>
        originalValue != currentValue
      }
    }

  def partnershipHasChanges(userAnswers: UserAnswers, id: String, namespace: JourneyNamespace): Boolean =
    userAnswers.get(OriginalPartnershipAnswersQuery).exists {
      original => // TODO DTR-9463: Does query need updated with id?
        Seq(
          original.partnershipName                     -> userAnswers.get(PartnershipNamePage(id, namespace)),
          original.addressYesNo                        -> userAnswers.get(PartnershipAddressYesNoPage(id, namespace)),
          original.address                             -> userAnswers.get(PartnershipAddressPage(id, namespace)),
          original.partnershipContactMethodsYesNo      -> userAnswers.get(
            AddPartnershipContactMethodsYesNoPage(id, namespace)
          ),
          original.partnershipContactMethodOptions     -> userAnswers
            .get(PartnershipContactMethodOptionsPage)
            .getOrElse(Set.empty),
          original.email                               -> userAnswers.get(PartnershipEmailAddressPage(id, namespace)),
          original.phone                               -> userAnswers.get(PartnershipPhoneNumberPage(id, namespace)),
          original.mobile                              -> userAnswers.get(PartnershipMobileNumberPage(id, namespace)),
          original.hasUtrYesNo                         -> userAnswers.get(PartnershipHasUtrYesNoPage(id, namespace)),
          original.utr                                 -> userAnswers.get(PartnershipUniqueTaxpayerReferencePage(id, namespace)),
          original.nominatedPartnerName                -> userAnswers.get(PartnershipNominatedPartnerNamePage(id, namespace)),
          original.nominatedPartnerUtrYesNo            -> userAnswers.get(PartnershipNominatedPartnerUtrYesNoPage(id, namespace)),
          original.nominatedPartnerUtr                 -> userAnswers.get(PartnershipNominatedPartnerUtrPage(id, namespace)),
          original.nominatedPartnerNinoYesNo           -> userAnswers.get(
            PartnershipNominatedPartnerNinoYesNoPage(id, namespace)
          ),
          original.nominatedPartnerNino                -> userAnswers.get(PartnershipNominatedPartnerNinoPage(id, namespace)),
          original.nominatedPartnerCrnYesNo            -> userAnswers.get(PartnershipNominatedPartnerCrnYesNoPage(id, namespace)),
          original.nominatedPartnerCrn                 -> userAnswers.get(PartnershipNominatedPartnerCrnPage(id, namespace)),
          original.nominatedPartnerWorksReferenceYesNo -> userAnswers.get(
            PartnershipWorksReferenceNumberYesNoPage(id, namespace)
          ),
          original.nominatedPartnerWorksReference      -> userAnswers.get(PartnershipWorksReferenceNumberPage(id, namespace))
        ).exists { case (originalValue, currentValue) =>
          originalValue != currentValue
        }
    }

  def trustHasChanges(userAnswers: UserAnswers): Boolean =
    userAnswers.get(OriginalTrustAnswersQuery).exists { original =>
      Seq(
        original.trustName                -> userAnswers.get(TrustNamePage),
        original.addressYesNo             -> userAnswers.get(TrustAddressYesNoPage),
        original.address                  -> userAnswers.get(TrustAddressPage),
        original.trustContactMethodsYesNo -> userAnswers.get(AddTrustContactMethodsYesNoPage),
        original.trustContactMethod       -> userAnswers.get(TrustContactMethodOptionsPage).getOrElse(Set.empty),
        original.email                    -> userAnswers.get(TrustEmailAddressPage),
        original.phone                    -> userAnswers.get(TrustPhoneNumberPage),
        original.mobile                   -> userAnswers.get(TrustMobileNumberPage),
        original.utrYesNo                 -> userAnswers.get(TrustUtrYesNoPage),
        original.utr                      -> userAnswers.get(TrustUtrPage),
        original.worksReferenceYesNo      -> userAnswers.get(TrustWorksReferenceYesNoPage),
        original.worksReference           -> userAnswers.get(TrustWorksReferencePage)
      ).exists { case (originalValue, currentValue) =>
        originalValue != currentValue
      }
    }

  def trustHasChanges(userAnswers: UserAnswers, id: String, namespace: JourneyNamespace): Boolean =
    userAnswers.get(OriginalTrustAnswersQuery).exists { original => // TODO DTR-9463: Does query need updated with id?
      Seq(
        original.trustName                -> userAnswers.get(TrustNamePage(id, namespace)),
        original.addressYesNo             -> userAnswers.get(TrustAddressYesNoPage(id, namespace)),
        original.address                  -> userAnswers.get(TrustAddressPage(id, namespace)),
        original.trustContactMethodsYesNo -> userAnswers.get(AddTrustContactMethodsYesNoPage(id, namespace)),
        original.trustContactMethod       -> userAnswers
          .get(TrustContactMethodOptionsPage(id, namespace))
          .getOrElse(Set.empty),
        original.email                    -> userAnswers.get(TrustEmailAddressPage(id, namespace)),
        original.phone                    -> userAnswers.get(TrustPhoneNumberPage(id, namespace)),
        original.mobile                   -> userAnswers.get(TrustMobileNumberPage(id, namespace)),
        original.utrYesNo                 -> userAnswers.get(TrustUtrYesNoPage(id, namespace)),
        original.utr                      -> userAnswers.get(TrustUtrPage(id, namespace)),
        original.worksReferenceYesNo      -> userAnswers.get(TrustWorksReferenceYesNoPage(id, namespace)),
        original.worksReference           -> userAnswers.get(TrustWorksReferencePage(id, namespace))
      ).exists { case (originalValue, currentValue) =>
        originalValue != currentValue
      }
    }

  def individualHasChanges(userAnswers: UserAnswers): Boolean =
    userAnswers.get(OriginalIndividualAnswersQuery).exists { original =>
      Seq(
        original.individualNamesOptions        -> userAnswers.get(IndividualNamesOptionsPage).getOrElse(Set.empty),
        original.tradingName                   -> userAnswers.get(TradingNameOfSubcontractorPage),
        original.subcontractorName             -> userAnswers.get(SubcontractorNamePage),
        original.addressYesNo                  -> userAnswers.get(SubAddressYesNoPage),
        original.address                       -> userAnswers.get(AddressOfSubcontractorPage),
        original.individualContactMethodsYesNo -> userAnswers.get(AddIndividualContactMethodsYesNoPage),
        original.individualContactMethod       -> userAnswers.get(IndividualContactMethodOptionsPage).getOrElse(Set.empty),
        original.email                         -> userAnswers.get(IndividualEmailAddressPage),
        original.phone                         -> userAnswers.get(IndividualPhoneNumberPage),
        original.mobile                        -> userAnswers.get(IndividualMobileNumberPage),
        original.utrYesNo                      -> userAnswers.get(UniqueTaxpayerReferenceYesNoPage),
        original.utr                           -> userAnswers.get(SubcontractorsUniqueTaxpayerReferencePage),
        original.ninoYesNo                     -> userAnswers.get(NationalInsuranceNumberYesNoPage),
        original.nino                          -> userAnswers.get(SubNationalInsuranceNumberPage),
        original.worksReferenceYesNo           -> userAnswers.get(WorksReferenceNumberYesNoPage),
        original.worksReference                -> userAnswers.get(WorksReferenceNumberPage)
      ).exists { case (originalValue, currentValue) =>
        originalValue != currentValue
      }
    }

  def individualHasChanges(userAnswers: UserAnswers, id: String, namespace: JourneyNamespace): Boolean =
    userAnswers.get(OriginalIndividualAnswersQuery).exists {
      original => // TODO DTR-9463: Does query need updated with id?
        Seq(
          original.individualNamesOptions        -> userAnswers
            .get(IndividualNamesOptionsPage(id, namespace))
            .getOrElse(Set.empty),
          original.tradingName                   -> userAnswers.get(TradingNameOfSubcontractorPage(id, namespace)),
          original.subcontractorName             -> userAnswers.get(SubcontractorNamePage(id, namespace)),
          original.addressYesNo                  -> userAnswers.get(SubAddressYesNoPage(id, namespace)),
          original.address                       -> userAnswers.get(AddressOfSubcontractorPage(id, namespace)),
          original.individualContactMethodsYesNo -> userAnswers.get(
            AddIndividualContactMethodsYesNoPage(id, namespace)
          ),
          original.individualContactMethod       -> userAnswers
            .get(IndividualContactMethodOptionsPage(id, namespace))
            .getOrElse(Set.empty),
          original.email                         -> userAnswers.get(IndividualEmailAddressPage(id, namespace)),
          original.phone                         -> userAnswers.get(IndividualPhoneNumberPage(id, namespace)),
          original.mobile                        -> userAnswers.get(IndividualMobileNumberPage(id, namespace)),
          original.utrYesNo                      -> userAnswers.get(UniqueTaxpayerReferenceYesNoPage(id, namespace)),
          original.utr                           -> userAnswers.get(SubcontractorsUniqueTaxpayerReferencePage(id, namespace)),
          original.ninoYesNo                     -> userAnswers.get(NationalInsuranceNumberYesNoPage(id, namespace)),
          original.nino                          -> userAnswers.get(SubNationalInsuranceNumberPage(id, namespace)),
          original.worksReferenceYesNo           -> userAnswers.get(WorksReferenceNumberYesNoPage(id, namespace)),
          original.worksReference                -> userAnswers.get(WorksReferenceNumberPage(id, namespace))
        ).exists { case (originalValue, currentValue) =>
          originalValue != currentValue
        }
    }
}
