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

import models.{JourneyNamespace, UserAnswers}
import models.add.IndividualNamesOptions
import models.amend.AmendIndividualRemoveDetail
import models.amend.AmendIndividualRemoveDetail.*
import pages.QuestionPage
import pages.add.*
import play.api.libs.json.JsPath

// All variants share one JSON key: this value is transient and removed immediately after submit, so concurrent detail types never clash.

case class AmendIndividualRemoveDetailYesNoPage(
  subcontractorDetail: AmendIndividualRemoveDetail,
  id: Option[String] = None,
  namespace: Option[JourneyNamespace] = None
) extends QuestionPage[Boolean] {

  override def path: JsPath = (id, namespace) match {
    case (Some(id), Some(namespace)) => JsPath \ namespace.key \ id \ toString
    case _                           => JsPath \ toString
  }

  override def toString: String = "amendIndividualRemoveDetailYesNo"

  override def cleanup(value: Option[Boolean], userAnswers: UserAnswers) =
    (id, namespace) match {
      case (Some(id), Some(namespace)) =>
        subcontractorDetail match {
          case TradingName if value.contains(true) =>
            userAnswers
              .remove(TradingNameOfSubcontractorPage(id, namespace))

          case TradingName if value.contains(false) =>
            userAnswers
              .set(
                IndividualNamesOptionsPage(id, namespace),
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )

          case SubcontractorName if value.contains(true) =>
            userAnswers
              .remove(SubcontractorNamePage(id, namespace))

          case SubcontractorName if value.contains(false) =>
            userAnswers
              .set(
                IndividualNamesOptionsPage(id, namespace),
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )

          case Address if value.contains(true) =>
            userAnswers
              .remove(AddressOfSubcontractorPage(id, namespace))
              .flatMap(_.set(SubAddressYesNoPage(id, namespace), false))

          case ContactDetails if value.contains(true) =>
            userAnswers
              .remove(IndividualContactMethodOptionsPage(id, namespace))
              .flatMap(_.remove(IndividualEmailAddressPage(id, namespace)))
              .flatMap(_.remove(IndividualPhoneNumberPage(id, namespace)))
              .flatMap(_.remove(IndividualMobileNumberPage(id, namespace)))
              .flatMap(_.set(AddIndividualContactMethodsYesNoPage(id, namespace), false))

          case Utr if value.contains(true) =>
            userAnswers
              .remove(SubcontractorsUniqueTaxpayerReferencePage(id, namespace))
              .flatMap(_.set(UniqueTaxpayerReferenceYesNoPage(id, namespace), false))

          case NationalInsuranceNumber if value.contains(true) =>
            userAnswers
              .remove(SubNationalInsuranceNumberPage(id, namespace))
              .flatMap(_.set(NationalInsuranceNumberYesNoPage(id, namespace), false))

          case WorksReferenceNumber if value.contains(true) =>
            userAnswers
              .remove(WorksReferenceNumberPage(id, namespace))
              .flatMap(_.set(WorksReferenceNumberYesNoPage(id, namespace), false))

          case _ =>
            super.cleanup(value, userAnswers)
        }
      case _                           =>
        subcontractorDetail match {
          case TradingName if value.contains(true) =>
            userAnswers
              .remove(TradingNameOfSubcontractorPage)

          case TradingName if value.contains(false) =>
            userAnswers
              .set(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )

          case SubcontractorName if value.contains(true) =>
            userAnswers
              .remove(SubcontractorNamePage)

          case SubcontractorName if value.contains(false) =>
            userAnswers
              .set(
                IndividualNamesOptionsPage,
                Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
              )

          case Address if value.contains(true) =>
            userAnswers
              .remove(AddressOfSubcontractorPage)
              .flatMap(_.set(SubAddressYesNoPage, false))

          case ContactDetails if value.contains(true) =>
            userAnswers
              .remove(IndividualContactMethodOptionsPage)
              .flatMap(_.remove(IndividualEmailAddressPage))
              .flatMap(_.remove(IndividualPhoneNumberPage))
              .flatMap(_.remove(IndividualMobileNumberPage))
              .flatMap(_.set(AddIndividualContactMethodsYesNoPage, false))

          case Utr if value.contains(true) =>
            userAnswers
              .remove(SubcontractorsUniqueTaxpayerReferencePage)
              .flatMap(_.set(UniqueTaxpayerReferenceYesNoPage, false))

          case NationalInsuranceNumber if value.contains(true) =>
            userAnswers
              .remove(SubNationalInsuranceNumberPage)
              .flatMap(_.set(NationalInsuranceNumberYesNoPage, false))

          case WorksReferenceNumber if value.contains(true) =>
            userAnswers
              .remove(WorksReferenceNumberPage)
              .flatMap(_.set(WorksReferenceNumberYesNoPage, false))

          case _ =>
            super.cleanup(value, userAnswers)
        }
    }
}
