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

import models.JourneyNamespace.AmendSubcontractor
import models.UserAnswers
import models.amend.trust.AmendTrustRemoveDetail
import models.amend.trust.AmendTrustRemoveDetail.*
import pages.QuestionPage
import pages.add.trust.*
import play.api.libs.json.JsPath

case class AmendTrustRemoveDetailYesNoPage(
  subcontractorDetail: AmendTrustRemoveDetail,
  subJourneyId: Option[String] = None
) extends QuestionPage[Boolean] {

  // All variants share one JSON key: this value is transient and removed immediately after submit, so concurrent detail types never clash.
  override def path: JsPath =
    subJourneyId match {
      case Some(id) => JsPath \ AmendSubcontractor.key \ id \ toString
      case None     => JsPath \ toString
    }

  override def toString: String = "amendTrustRemoveDetailYesNo"

  override def cleanup(value: Option[Boolean], userAnswers: UserAnswers) =
    subJourneyId match {
      case Some(id) =>
        subcontractorDetail match {
          case Address if value.contains(true) =>
            userAnswers
              .remove(TrustAddressPage(id, AmendSubcontractor))
              .flatMap(_.set(TrustAddressYesNoPage(id, AmendSubcontractor), false))

          case ContactDetails if value.contains(true) =>
            userAnswers
              .remove(TrustContactMethodOptionsPage(id, AmendSubcontractor))
              .flatMap(_.remove(TrustEmailAddressPage(id, AmendSubcontractor)))
              .flatMap(_.remove(TrustPhoneNumberPage(id, AmendSubcontractor)))
              .flatMap(_.remove(TrustMobileNumberPage(id, AmendSubcontractor)))
              .flatMap(_.set(AddTrustContactMethodsYesNoPage(id, AmendSubcontractor), false))

          case Utr if value.contains(true) =>
            userAnswers
              .remove(TrustUtrPage(id, AmendSubcontractor))
              .flatMap(_.set(TrustUtrYesNoPage(id, AmendSubcontractor), false))

          case WorksReferenceNumber if value.contains(true) =>
            userAnswers
              .remove(TrustWorksReferencePage(id, AmendSubcontractor))
              .flatMap(_.set(TrustWorksReferenceYesNoPage(id, AmendSubcontractor), false))

          case _ =>
            super.cleanup(value, userAnswers)
        }
      case None     =>
        subcontractorDetail match {
          case Address if value.contains(true) =>
            userAnswers
              .remove(TrustAddressPage)
              .flatMap(_.set(TrustAddressYesNoPage, false))

          case ContactDetails if value.contains(true) =>
            userAnswers
              .remove(TrustContactMethodOptionsPage)
              .flatMap(_.remove(TrustEmailAddressPage))
              .flatMap(_.remove(TrustPhoneNumberPage))
              .flatMap(_.remove(TrustMobileNumberPage))
              .flatMap(_.set(AddTrustContactMethodsYesNoPage, false))

          case Utr if value.contains(true) =>
            userAnswers
              .remove(TrustUtrPage)
              .flatMap(_.set(TrustUtrYesNoPage, false))

          case WorksReferenceNumber if value.contains(true) =>
            userAnswers
              .remove(TrustWorksReferencePage)
              .flatMap(_.set(TrustWorksReferenceYesNoPage, false))

          case _ =>
            super.cleanup(value, userAnswers)
        }
    }
}
