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

package pages.finalvalidation

import base.SpecBase
import play.api.libs.json.JsPath

class VerifyFinalValidationSourcePageSpec extends SpecBase {

  "VerifyFinalValidationSourcePage" - {

    "must have the correct path" in {

      VerifyFinalValidationSourcePage.path mustBe
        JsPath \ "finalvalidations" \ "verifyFinalValidationSource"
    }

    "must have the correct string representation" in {

      VerifyFinalValidationSourcePage.toString mustBe
        "verifyFinalValidationSource"
    }

    "must have the correct scoped path" in {
      VerifyFinalValidationSourcePage("uuid-1").path mustBe
        JsPath \ "subcontractorFinalValidation" \ "uuid-1" \ "verifyFinalValidationSource"
    }

    "must have the correct scoped string representation" in {
      VerifyFinalValidationSourcePage("uuid-1").toString mustBe
        "verifyFinalValidationSource"
    }
  }

  "UUID SCOPED VerifyFinalValidationSourcePage" - {

    "must have the correct path" in {

      VerifyFinalValidationSourcePage("cis-org-1").path mustBe
        JsPath \ "subcontractorFinalValidation" \ "cis-org-1" \ "verifyFinalValidationSource"
    }

    "must have the correct string representation" in {

      VerifyFinalValidationSourcePage("cis-org-1").toString mustBe
        "verifyFinalValidationSource"
    }
  }
}
