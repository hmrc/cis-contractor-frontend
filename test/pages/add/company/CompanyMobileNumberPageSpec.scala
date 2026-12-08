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

package pages.add.company

import pages.behaviours.PageBehaviours
import models.JourneyNamespace.AddSubcontractor

class CompanyMobileNumberPageSpec extends PageBehaviours {

  "CompanyMobileNumberPage" - {

    beRetrievable[String](CompanyMobileNumberPage)

    beSettable[String](CompanyMobileNumberPage)

    beRemovable[String](CompanyMobileNumberPage)
  }

  "CompanyMobileNumberPage with id" - {
    val id        = "testId"
    val namespace = AddSubcontractor

    beRetrievable[String](CompanyMobileNumberPage(id, namespace))

    beSettable[String](CompanyMobileNumberPage(id, namespace))

    beRemovable[String](CompanyMobileNumberPage(id, namespace))
  }
}
