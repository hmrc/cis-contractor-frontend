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

package models.add.partnership

import models.address.Address
import models.contact.ContactMethodOptions
import models.*
import models.JourneyNamespace.AmendSubcontractor
import pages.add.TypeOfSubcontractorPage
import pages.add.partnership.*
import play.api.libs.json.*

final case class ValidatedPartnership(
  partnershipName: String,
  partnershipAddress: Option[Address],
  partnershipContactMethodOptions: Option[Set[PartnershipContactMethodOptions]],
  partnershipEmail: Option[String],
  partnershipPhone: Option[String],
  partnershipMobile: Option[String],
  partnershipUtr: Option[String],
  partnershipNominatedPartnerName: String,
  partnershipNominatedPartnerUtr: Option[String],
  partnershipNominatedPartnerNino: Option[String],
  partnershipNominatedPartnerCrn: Option[String],
  partnershipWorkRefNumber: Option[String]
)

object ValidatedPartnership extends Validation {

  def build(answers: UserAnswers): Either[ValidationError, ValidatedPartnership] =
    buildPartnership(
      answers,
      getPageValue(answers, PartnershipNamePage),
      getPageValue(answers, PartnershipNominatedPartnerNamePage)
    )

  def build(
    answers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  ): Either[ValidationError, ValidatedPartnership] =
    for {
      _                               <- validateType(answers, id, namespace)
      partnershipName                 <- getPageValue(answers, PartnershipNamePage(id, namespace))
      partnershipAddress              <- getOptionalPageValue(
                                           answers,
                                           PartnershipAddressPage(id, namespace),
                                           PartnershipAddressYesNoPage(id, namespace)
                                         )
      partnershipContactMethodOptions <-
        getOptionalPageValue(
          answers,
          PartnershipContactMethodOptionsPage(id, namespace),
          AddPartnershipContactMethodsYesNoPage(id, namespace)
        ).flatMap {
          case Some(methods) if methods.nonEmpty =>
            Right(Some(methods))
          case Some(_)                           =>
            Left(InvalidAnswer(PartnershipContactMethodOptionsPage(id, namespace)))
          case None                              =>
            Right(None)
        }
      partnershipEmail                <- getContactPageValue(
                                           answers,
                                           partnershipContactMethodOptions,
                                           PartnershipEmailAddressPage(id, namespace),
                                           ContactMethodOptions.Email
                                         )
      partnershipPhone                <- getContactPageValue(
                                           answers,
                                           partnershipContactMethodOptions,
                                           PartnershipPhoneNumberPage(id, namespace),
                                           ContactMethodOptions.Phone
                                         )
      partnershipMobile               <- getContactPageValue(
                                           answers,
                                           partnershipContactMethodOptions,
                                           PartnershipMobileNumberPage(id, namespace),
                                           ContactMethodOptions.Mobile
                                         )
      partnershipUtr                  <-
        getOptionalPageValue(
          answers,
          PartnershipUniqueTaxpayerReferencePage(id, namespace),
          PartnershipHasUtrYesNoPage(id, namespace)
        )
      partnershipNominatedPartnerName <- getPageValue(answers, PartnershipNominatedPartnerNamePage(id, namespace))
      partnershipNominatedPartnerUtr  <-
        getOptionalPageValue(
          answers,
          PartnershipNominatedPartnerUtrPage(id, namespace),
          PartnershipNominatedPartnerUtrYesNoPage(id, namespace)
        )
      partnershipNominatedPartnerNino <-
        getOptionalPageValue(
          answers,
          PartnershipNominatedPartnerNinoPage(id, namespace),
          PartnershipNominatedPartnerNinoYesNoPage(id, namespace)
        )
      partnershipNominatedPartnerCrn  <-
        getOptionalPageValue(
          answers,
          PartnershipNominatedPartnerCrnPage(id, namespace),
          PartnershipNominatedPartnerCrnYesNoPage(id, namespace)
        )
      partnershipWorkRefNumber        <-
        getOptionalPageValue(
          answers,
          PartnershipWorksReferenceNumberPage(id, namespace),
          PartnershipWorksReferenceNumberYesNoPage(id, namespace)
        )

    } yield ValidatedPartnership(
      partnershipName,
      partnershipAddress,
      partnershipContactMethodOptions,
      partnershipEmail,
      partnershipPhone,
      partnershipMobile,
      partnershipUtr,
      partnershipNominatedPartnerName,
      partnershipNominatedPartnerUtr,
      partnershipNominatedPartnerNino,
      partnershipNominatedPartnerCrn,
      partnershipWorkRefNumber
    )

  def buildForAmend(
    answers: UserAnswers,
    subJourneyId: Option[String] = None
  ): Either[ValidationError, ValidatedPartnership] =
    subJourneyId match {
      case Some(id) =>
        buildPartnership(
          answers,
          getAmendPageValue(answers, PartnershipNamePage(id, AmendSubcontractor)),
          getAmendPageValue(answers, PartnershipNominatedPartnerNamePage(id, AmendSubcontractor))
        )
      case None     =>
        buildPartnership(
          answers,
          getAmendPageValue(answers, PartnershipNamePage),
          getAmendPageValue(answers, PartnershipNominatedPartnerNamePage)
        )
    }

  private def buildPartnership(
    answers: UserAnswers,
    partnershipName: Either[ValidationError, String],
    partnershipNominatedPartnerName: Either[ValidationError, String]
  ): Either[ValidationError, ValidatedPartnership] =
    for {
      _                               <- validateType(answers)
      partnershipName                 <- partnershipName
      partnershipAddress              <- getOptionalPageValue(
                                           answers,
                                           PartnershipAddressPage,
                                           PartnershipAddressYesNoPage
                                         )
      partnershipContactMethodOptions <-
        getOptionalPageValue(
          answers,
          PartnershipContactMethodOptionsPage,
          AddPartnershipContactMethodsYesNoPage
        ).flatMap {
          case Some(methods) if methods.nonEmpty =>
            Right(Some(methods))
          case Some(_)                           =>
            Left(InvalidAnswer(PartnershipContactMethodOptionsPage))
          case None                              =>
            Right(None)
        }
      partnershipEmail                <- getContactPageValue(
                                           answers,
                                           partnershipContactMethodOptions,
                                           PartnershipEmailAddressPage,
                                           ContactMethodOptions.Email
                                         )
      partnershipPhone                <- getContactPageValue(
                                           answers,
                                           partnershipContactMethodOptions,
                                           PartnershipPhoneNumberPage,
                                           ContactMethodOptions.Phone
                                         )
      partnershipMobile               <- getContactPageValue(
                                           answers,
                                           partnershipContactMethodOptions,
                                           PartnershipMobileNumberPage,
                                           ContactMethodOptions.Mobile
                                         )
      partnershipUtr                  <-
        getOptionalPageValue(
          answers,
          PartnershipUniqueTaxpayerReferencePage,
          PartnershipHasUtrYesNoPage
        )
      partnershipNominatedPartnerName <- partnershipNominatedPartnerName
      partnershipNominatedPartnerUtr  <-
        getOptionalPageValue(
          answers,
          PartnershipNominatedPartnerUtrPage,
          PartnershipNominatedPartnerUtrYesNoPage
        )
      partnershipNominatedPartnerNino <-
        getOptionalPageValue(
          answers,
          PartnershipNominatedPartnerNinoPage,
          PartnershipNominatedPartnerNinoYesNoPage
        )
      partnershipNominatedPartnerCrn  <-
        getOptionalPageValue(
          answers,
          PartnershipNominatedPartnerCrnPage,
          PartnershipNominatedPartnerCrnYesNoPage
        )
      partnershipWorkRefNumber        <-
        getOptionalPageValue(
          answers,
          PartnershipWorksReferenceNumberPage,
          PartnershipWorksReferenceNumberYesNoPage
        )

    } yield ValidatedPartnership(
      partnershipName,
      partnershipAddress,
      partnershipContactMethodOptions,
      partnershipEmail,
      partnershipPhone,
      partnershipMobile,
      partnershipUtr,
      partnershipNominatedPartnerName,
      partnershipNominatedPartnerUtr,
      partnershipNominatedPartnerNino,
      partnershipNominatedPartnerCrn,
      partnershipWorkRefNumber
    )

  private def validateType(answers: UserAnswers): Either[ValidationError, Unit] =
    getPageValue(answers, TypeOfSubcontractorPage).flatMap {
      case TypeOfSubcontractor.Partnership => Right(())
      case _                               => Left(InvalidAnswer(TypeOfSubcontractorPage))
    }

  private def validateType(
    answers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  ): Either[ValidationError, Unit] =
    getPageValue(answers, TypeOfSubcontractorPage(id, namespace)).flatMap {
      case TypeOfSubcontractor.Partnership => Right(())
      case _                               => Left(InvalidAnswer(TypeOfSubcontractorPage(id, namespace)))
    }
}
