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

import base.SpecBase
import play.api.libs.json.JsPath

class RebuildVerificationFromWarningPageSpec extends SpecBase {

  "RebuildVerificationFromWarningPage" - {

    "must have the correct scoped path and string representation" in {
      val page = RebuildVerificationFromWarningPage("uuid-1")

      page.path mustBe (JsPath \ "verify" \ "uuid-1" \ "rebuildVerificationFromWarning")
      page.toString mustBe "rebuildVerificationFromWarning"
    }

    "must store and retrieve the answer within the scoped journey" in {
      val ua = emptyUserAnswers
        .setOrException(RebuildVerificationFromWarningPage("uuid-1"), true)

      ua.get(RebuildVerificationFromWarningPage("uuid-1")) mustBe Some(true)
      ua.get(RebuildVerificationFromWarningPage("uuid-2")) mustBe None
      ua.get(RebuildVerificationFromWarningPage) mustBe None
    }
  }
}
