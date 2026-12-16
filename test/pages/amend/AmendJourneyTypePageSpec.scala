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

import models.JourneyNamespace.AmendSubcontractor
import pages.behaviours.PageBehaviours
import models.amend.AmendJourneyType
import org.scalacheck.{Arbitrary, Gen}

class AmendJourneyTypePageSpec extends PageBehaviours {

  implicit val arbitraryAmendJourneyType: Arbitrary[AmendJourneyType] =
    Arbitrary(
      Gen.oneOf(
        AmendJourneyType.Standard,
        AmendJourneyType.InsufficientInfo,
        AmendJourneyType.UnmatchedInfo
      )
    )

  "AmendJourneyTypePage" - {
    beRetrievable[AmendJourneyType](AmendJourneyTypePage)
    beSettable[AmendJourneyType](AmendJourneyTypePage)
    beRemovable[AmendJourneyType](AmendJourneyTypePage)
  }

  "AmendJourneyTypePage with id" - {
    val id = "testId"
    beRetrievable[AmendJourneyType](AmendJourneyTypePage(id, AmendSubcontractor))
    beSettable[AmendJourneyType](AmendJourneyTypePage(id, AmendSubcontractor))
    beRemovable[AmendJourneyType](AmendJourneyTypePage(id, AmendSubcontractor))
  }
}
