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

package queries.info

import models.info.partnership.PartnershipAnswers
import play.api.libs.json.JsPath
import queries.{Gettable, Settable}

case class PartnershipAnswersQuery(id: String, subbieRef: Long)
    extends Gettable[PartnershipAnswers]
    with Settable[PartnershipAnswers] {
  override def path: JsPath =
    JsPath \ "verify" \ id \ "subcontractors" \ subbieRef.toString \ "PartnershipAnswers"
}

case object PartnershipAnswersQuery extends Gettable[PartnershipAnswers] with Settable[PartnershipAnswers] {

  override def path: JsPath =
    JsPath \ "info" \ "PartnershipAnswers"
}
