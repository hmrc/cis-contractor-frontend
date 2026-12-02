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

package pages.amend.partnership

import models.JourneyNamespace.AmendSubcontractor
import models.UserAnswers
import models.amend.partnership.AmendPartnershipRemoveDetail
import models.amend.partnership.AmendPartnershipRemoveDetail.*
import pages.QuestionPage

import scala.util.Try
import pages.add.partnership.*
import play.api.libs.json.JsPath

case class AmendPartnershipRemoveDetailYesNoPage(
  detail: String,
  subJourneyId: Option[String] = None
) extends QuestionPage[Boolean] {

  override def path: JsPath =
    subJourneyId match {
      case Some(id) => JsPath \ AmendSubcontractor.key \ id \ toString
      case None     => JsPath \ toString
    }

  override def toString: String =
    s"removePartnershipSubcontractorDetailYesNo-$detail"

  override def cleanup(
    value: Option[Boolean],
    userAnswers: UserAnswers
  ): Try[UserAnswers] =
    subJourneyId match {
      case Some(id) =>
        AmendPartnershipRemoveDetail.fromKey(detail) match {
          case Some(Address) if value.contains(true) =>
            userAnswers
              .remove(PartnershipAddressPage(id, AmendSubcontractor))
              .flatMap(_.set(PartnershipAddressYesNoPage(id, AmendSubcontractor), false))

          case Some(ContactDetails) if value.contains(true) =>
            userAnswers
              .remove(PartnershipContactMethodOptionsPage(id, AmendSubcontractor))
              .flatMap(_.remove(PartnershipEmailAddressPage(id, AmendSubcontractor)))
              .flatMap(_.remove(PartnershipPhoneNumberPage(id, AmendSubcontractor)))
              .flatMap(_.remove(PartnershipMobileNumberPage(id, AmendSubcontractor)))
              .flatMap(_.set(AddPartnershipContactMethodsYesNoPage(id, AmendSubcontractor), false))

          case Some(Utr) if value.contains(true) =>
            userAnswers
              .remove(PartnershipUniqueTaxpayerReferencePage(id, AmendSubcontractor))
              .flatMap(_.set(PartnershipHasUtrYesNoPage(id, AmendSubcontractor), false))

          case Some(WorksReferenceNumber) if value.contains(true) =>
            userAnswers
              .remove(PartnershipWorksReferenceNumberPage(id, AmendSubcontractor))
              .flatMap(_.set(PartnershipWorksReferenceNumberYesNoPage(id, AmendSubcontractor), false))

          case Some(NominatedPartnerUtr) if value.contains(true) =>
            userAnswers
              .remove(PartnershipNominatedPartnerUtrPage(id, AmendSubcontractor))
              .flatMap(_.set(PartnershipNominatedPartnerUtrYesNoPage(id, AmendSubcontractor), false))

          case Some(NominatedPartnerNino) if value.contains(true) =>
            userAnswers
              .remove(PartnershipNominatedPartnerNinoPage(id, AmendSubcontractor))
              .flatMap(_.set(PartnershipNominatedPartnerNinoYesNoPage(id, AmendSubcontractor), false))

          case Some(NominatedPartnerCompanyRegistrationNumber) if value.contains(true) =>
            userAnswers
              .remove(PartnershipNominatedPartnerCrnPage(id, AmendSubcontractor))
              .flatMap(_.set(PartnershipNominatedPartnerCrnYesNoPage(id, AmendSubcontractor), false))

          case _ =>
            super.cleanup(value, userAnswers)
        }
      case None     =>
        AmendPartnershipRemoveDetail.fromKey(detail) match {
          case Some(Address) if value.contains(true) =>
            userAnswers
              .remove(PartnershipAddressPage)
              .flatMap(_.set(PartnershipAddressYesNoPage, false))

          case Some(ContactDetails) if value.contains(true) =>
            userAnswers
              .remove(PartnershipContactMethodOptionsPage)
              .flatMap(_.remove(PartnershipEmailAddressPage))
              .flatMap(_.remove(PartnershipPhoneNumberPage))
              .flatMap(_.remove(PartnershipMobileNumberPage))
              .flatMap(_.set(AddPartnershipContactMethodsYesNoPage, false))

          case Some(Utr) if value.contains(true) =>
            userAnswers
              .remove(PartnershipUniqueTaxpayerReferencePage)
              .flatMap(_.set(PartnershipHasUtrYesNoPage, false))

          case Some(WorksReferenceNumber) if value.contains(true) =>
            userAnswers
              .remove(PartnershipWorksReferenceNumberPage)
              .flatMap(_.set(PartnershipWorksReferenceNumberYesNoPage, false))

          case Some(NominatedPartnerUtr) if value.contains(true) =>
            userAnswers
              .remove(PartnershipNominatedPartnerUtrPage)
              .flatMap(_.set(PartnershipNominatedPartnerUtrYesNoPage, false))

          case Some(NominatedPartnerNino) if value.contains(true) =>
            userAnswers
              .remove(PartnershipNominatedPartnerNinoPage)
              .flatMap(_.set(PartnershipNominatedPartnerNinoYesNoPage, false))

          case Some(NominatedPartnerCompanyRegistrationNumber) if value.contains(true) =>
            userAnswers
              .remove(PartnershipNominatedPartnerCrnPage)
              .flatMap(_.set(PartnershipNominatedPartnerCrnYesNoPage, false))

          case _ =>
            super.cleanup(value, userAnswers)
        }
    }
}
