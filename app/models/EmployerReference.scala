/*
 * Copyright 2022 HM Revenue & Customs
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

package models

import play.api.libs.json.{Json, OFormat}

case class EmployerReference(taxOfficeNumber: String, taxOfficeReference: String)

object EmployerReference {
  implicit val format: OFormat[EmployerReference] = Json.format[EmployerReference]

  // Tax office numbers are 3 digits (e.g. 064). Some upstream sources hold them as numbers, so 064 can arrive
  // as "64". Left-pad all-digit values shorter than 3 so the leading zero is kept; anything else is unchanged.
  def padTaxOfficeNumber(value: String): String =
    if (value != null && value.nonEmpty && value.length < 3 && value.forall(_.isDigit)) {
      value.reverse.padTo(3, '0').reverse
    } else {
      value
    }
}
