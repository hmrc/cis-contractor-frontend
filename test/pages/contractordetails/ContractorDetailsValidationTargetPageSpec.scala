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

package pages.contractordetails

import models.contractordetails.ContractorDetailsValidationTarget
import org.scalacheck.{Arbitrary, Gen}
import pages.behaviours.PageBehaviours
import play.api.libs.json.JsPath

class ContractorDetailsValidationTargetPageSpec extends PageBehaviours {

  implicit private val arbitraryTarget: Arbitrary[ContractorDetailsValidationTarget] =
    Arbitrary(Gen.oneOf(ContractorDetailsValidationTarget.values))

  "ContractorDetailsValidationTargetPage" - {

    beRetrievable[ContractorDetailsValidationTarget](ContractorDetailsValidationTargetPage)

    beSettable[ContractorDetailsValidationTarget](ContractorDetailsValidationTargetPage)

    beRemovable[ContractorDetailsValidationTarget](ContractorDetailsValidationTargetPage)
  }

  // Multi-tab
  "ContractorDetailsValidationTargetPage with id" - {

    val id   = "uuid-1"
    val page = ContractorDetailsValidationTargetPage(id)

    beRetrievable[ContractorDetailsValidationTarget](page)

    beSettable[ContractorDetailsValidationTarget](page)

    beRemovable[ContractorDetailsValidationTarget](page)

    "have the correct path" in {
      page.path mustBe (JsPath \ "contractordetails" \ id \ "contractorDetailsValidationTarget")
    }

    "have the correct toString" in {
      page.toString mustBe "contractorDetailsValidationTarget"
    }
  }
}
