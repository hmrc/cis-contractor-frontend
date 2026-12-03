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

class CompanyUtrYesNoPageSpec extends PageBehaviours {

  "CompanyUtrYesNoPage" - {

    beRetrievable[Boolean](CompanyUtrYesNoPage)

    beSettable[Boolean](CompanyUtrYesNoPage)

    beRemovable[Boolean](CompanyUtrYesNoPage)

    "cleanup: must remove CompanyUtr userAnswers when No is selected" in {
      val userAnswers = emptyUserAnswers.set(CompanyUtrPage, "7777777777").success.value

      val updatedUserAnswers = userAnswers.set(CompanyUtrYesNoPage, false).success.value

      updatedUserAnswers.get(CompanyUtrPage) mustBe None
    }
  }

  "CompanyUtrYesNoPage with id" - {
    val id        = "testId"
    val namespace = JourneyNamespace.AddSubcontractor

    beRetrievable[Boolean](CompanyUtrYesNoPage(id, namespace))
    beSettable[Boolean](CompanyUtrYesNoPage(id, namespace))
    beRemovable[Boolean](CompanyUtrYesNoPage(id, namespace))

    "cleanup: must remove CompanyUtr userAnswers when No is selected" in {
      val userAnswers =
        emptyUserAnswers
          .set(CompanyUtrPage(id, namespace), "7777777777")
          .success
          .value

      val updatedUserAnswers =
        userAnswers
          .set(CompanyUtrYesNoPage(id, namespace), false)
          .success
          .value

      updatedUserAnswers.get(CompanyUtrPage(id, namespace)) mustBe None
    }
  }
}
