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

package pages.add.company

import models.address.Address
import pages.behaviours.PageBehaviours
import models.JourneyNamespace.AddSubcontractor

class CompanyAddressPageSpec extends PageBehaviours {

  "CompanyAddressPage" - {

    beRetrievable[Address](CompanyAddressPage)

    beSettable[Address](CompanyAddressPage)

    beRemovable[Address](CompanyAddressPage)
  }

  "CompanyAddressPage with id" - {
    val id        = "testId"
    val namespace = AddSubcontractor

    beRetrievable[Address](CompanyAddressPage(id, namespace))

    beSettable[Address](CompanyAddressPage(id, namespace))

    beRemovable[Address](CompanyAddressPage(id, namespace))
  }
}
