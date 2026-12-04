/*
 * Copyright 2025 HM Revenue & Customs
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

package pages.add

import pages.behaviours.PageBehaviours
import models.JourneyNamespace.AddSubcontractor

class TradingNameOfSubcontractorPageSpec extends PageBehaviours {

  "TradingNameOfSubcontractorPage" - {

    beRetrievable[String](TradingNameOfSubcontractorPage)

    beSettable[String](TradingNameOfSubcontractorPage)

    beRemovable[String](TradingNameOfSubcontractorPage)
  }

  "TradingNameOfSubcontractorPage with id" - {
    val id        = "testId"
    val namespace = AddSubcontractor

    beRetrievable[String](TradingNameOfSubcontractorPage(id, namespace))

    beSettable[String](TradingNameOfSubcontractorPage(id, namespace))

    beRemovable[String](TradingNameOfSubcontractorPage(id, namespace))
  }
}
