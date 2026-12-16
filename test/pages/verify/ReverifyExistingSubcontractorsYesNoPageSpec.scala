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
import models.verify.SelectedSubcontractors
import pages.behaviours.PageBehaviours
import play.api.libs.json.JsPath

class ReverifyExistingSubcontractorsYesNoPageSpec extends SpecBase with PageBehaviours {

  "ReverifyExistingSubcontractorsYesNoPage" - {

    beRetrievable[Boolean](ReverifyExistingSubcontractorsYesNoPage)

    beSettable[Boolean](ReverifyExistingSubcontractorsYesNoPage)

    beRemovable[Boolean](ReverifyExistingSubcontractorsYesNoPage)
  }

  "must have the correct scoped path and string representation" in {
    val page = ReverifyExistingSubcontractorsYesNoPage("uuid-1")

    page.path mustBe (JsPath \ "verify" \ "uuid-1" \ "reverifyExistingSubcontractorsYesNo")
    page.toString mustBe "reverifyExistingSubcontractorsYesNo"
  }

  "must store and retrieve the answer within the scoped journey" in {
    val ua = emptyUserAnswers
      .setOrException(ReverifyExistingSubcontractorsYesNoPage("uuid-1"), true)

    ua.get(ReverifyExistingSubcontractorsYesNoPage("uuid-1")) mustBe Some(true)
    ua.get(ReverifyExistingSubcontractorsYesNoPage("uuid-2")) mustBe None
    ua.get(ReverifyExistingSubcontractorsYesNoPage) mustBe None
  }

  "must remove only the scoped reverify selections when the answer is false" in {
    val selections       = Set(SelectedSubcontractors("1", "ABC Ltd"))
    val otherSelections  = Set(SelectedSubcontractors("2", "Other Ltd"))
    val legacySelections = Set(SelectedSubcontractors("3", "Legacy Ltd"))

    val ua = emptyUserAnswers
      .setOrException(SelectSubcontractorsToReverifyPage("uuid-1"), selections)
      .setOrException(SelectSubcontractorsToReverifyPage("uuid-2"), otherSelections)
      .setOrException(SelectSubcontractorsToReverifyPage, legacySelections)
      .setOrException(ReverifyExistingSubcontractorsYesNoPage("uuid-1"), false)

    ua.get(ReverifyExistingSubcontractorsYesNoPage("uuid-1")) mustBe Some(false)
    ua.get(SelectSubcontractorsToReverifyPage("uuid-1")) mustBe None
    ua.get(SelectSubcontractorsToReverifyPage("uuid-2")) mustBe Some(otherSelections)
    ua.get(SelectSubcontractorsToReverifyPage) mustBe Some(legacySelections)
  }

  "must retain the scoped reverify selections when the answer is true" in {
    val selections = Set(SelectedSubcontractors("1", "ABC Ltd"))

    val ua = emptyUserAnswers
      .setOrException(SelectSubcontractorsToReverifyPage("uuid-1"), selections)
      .setOrException(ReverifyExistingSubcontractorsYesNoPage("uuid-1"), true)

    ua.get(ReverifyExistingSubcontractorsYesNoPage("uuid-1")) mustBe Some(true)
    ua.get(SelectSubcontractorsToReverifyPage("uuid-1")) mustBe Some(selections)
  }
}
