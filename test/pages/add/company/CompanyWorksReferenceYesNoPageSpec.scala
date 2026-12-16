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

class CompanyWorksReferenceYesNoPageSpec extends PageBehaviours {

  "CompanyWorksReferenceYesNoPage" - {

    beRetrievable[Boolean](CompanyWorksReferenceYesNoPage)

    beSettable[Boolean](CompanyWorksReferenceYesNoPage)

    beRemovable[Boolean](CompanyWorksReferenceYesNoPage)

    "cleanup: must remove CompanyWorksReference userAnswers when No is selected" in {
      val userAnswers =
        emptyUserAnswers
          .set(CompanyWorksReferencePage, "WR-001")
          .success
          .value

      val updatedUserAnswers =
        userAnswers
          .set(CompanyWorksReferenceYesNoPage, false)
          .success
          .value

      updatedUserAnswers.get(CompanyWorksReferencePage) mustBe None
    }
  }

  "CompanyWorksReferenceYesNoPage with id" - {
    val id        = "testId"
    val namespace = JourneyNamespace.AddSubcontractor

    beRetrievable[Boolean](CompanyWorksReferenceYesNoPage(id, namespace))

    beSettable[Boolean](CompanyWorksReferenceYesNoPage(id, namespace))

    beRemovable[Boolean](CompanyWorksReferenceYesNoPage(id, namespace))

    "cleanup: must remove CompanyWorksReference userAnswers when No is selected" in {
      val userAnswers =
        emptyUserAnswers
          .set(CompanyWorksReferencePage(id, namespace), "WR-001")
          .success
          .value

      val updatedUserAnswers =
        userAnswers
          .set(CompanyWorksReferenceYesNoPage(id, namespace), false)
          .success
          .value

      updatedUserAnswers.get(CompanyWorksReferencePage(id, namespace)) mustBe None
    }
  }
}
