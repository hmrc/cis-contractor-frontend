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

package pages.verify

import models.UserAnswers
import models.verify.ContractorEmailConfirmationStored
import models.verify.ContractorEmailConfirmationStored.DifferentEmail
import pages.QuestionPage
import play.api.libs.json.JsPath

import scala.util.Try

case class ContractorEmailConfirmationStoredPage(id: String)
  extends QuestionPage[ContractorEmailConfirmationStored]
    with VerifyJourney {

  override def path: JsPath = JsPath \ "verify" \ id \ toString

  override def toString: String = "contractorEmailConfirmationStored"

  override def cleanup(
    value: Option[ContractorEmailConfirmationStored],
    userAnswers: UserAnswers
  ): Try[UserAnswers] =
    value match {
      case Some(DifferentEmail) => super.cleanup(value, userAnswers)
      case Some(_) => userAnswers.remove(EmailAddressPage(id))
      case None => super.cleanup(value, userAnswers)
    }
}

case object ContractorEmailConfirmationStoredPage
    extends QuestionPage[ContractorEmailConfirmationStored]
    with VerifyJourney {

  override def path: JsPath = JsPath \ toString

  override def toString: String = "contractorEmailConfirmationStored"

  override def cleanup(
    value: Option[ContractorEmailConfirmationStored],
    userAnswers: UserAnswers
  ): Try[UserAnswers] =
    value match {
      case Some(DifferentEmail) => super.cleanup(value, userAnswers) // keep EmailAddressPage
      case Some(_)              => userAnswers.remove(EmailAddressPage) // CurrentEmail / DoNotSend
      case None                 => super.cleanup(value, userAnswers)
    }
}
