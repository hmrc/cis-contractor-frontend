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

import models.JourneyNamespace
import pages.behaviours.PageBehaviours

class CompanyUtrPageSpec extends PageBehaviours {

  "CompanyUtrPage" - {

    beRetrievable[String](CompanyUtrPage)

    beSettable[String](CompanyUtrPage)

    beRemovable[String](CompanyUtrPage)
  }

  "CompanyUtrPage with id" - {
    val id        = "testId"
    val namespace = JourneyNamespace.AddSubcontractor

    beRetrievable[String](CompanyUtrPage(id, namespace))

    beSettable[String](CompanyUtrPage(id, namespace))

    beRemovable[String](CompanyUtrPage(id, namespace))
  }
}
