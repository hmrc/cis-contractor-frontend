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

package pages.add

import pages.behaviours.PageBehaviours
import models.JourneyNamespace.AddSubcontractor

class AddIndividualContactMethodsYesNoPageSpec extends PageBehaviours {

  "AddIndividualContactMethodsYesNoPage" - {

    beRetrievable[Boolean](AddIndividualContactMethodsYesNoPage)

    beSettable[Boolean](AddIndividualContactMethodsYesNoPage)

    beRemovable[Boolean](AddIndividualContactMethodsYesNoPage)

    "cleanup: must remove all methods of contact userAnswers when No is selected" in {
      val userAnswers = emptyUserAnswers
        .set(IndividualEmailAddressPage, "old@email.com")
        .success
        .value
        .set(IndividualPhoneNumberPage, "01234567890")
        .success
        .value
        .set(IndividualMobileNumberPage, "01234567890")
        .success
        .value

      val updatedUserAnswers = userAnswers.set(AddIndividualContactMethodsYesNoPage, false).success.value

      updatedUserAnswers.get(IndividualEmailAddressPage) mustBe None
      updatedUserAnswers.get(IndividualPhoneNumberPage) mustBe None
      updatedUserAnswers.get(IndividualMobileNumberPage) mustBe None
    }
  }

  "AddIndividualContactMethodsYesNoPage with id" - {
    val id        = "testId"
    val namespace = AddSubcontractor

    beRetrievable[Boolean](AddIndividualContactMethodsYesNoPage(id, namespace))

    beSettable[Boolean](AddIndividualContactMethodsYesNoPage(id, namespace))

    beRemovable[Boolean](AddIndividualContactMethodsYesNoPage(id, namespace))

    "cleanup: must remove all methods of contact userAnswers when No is selected" in {
      val userAnswers = emptyUserAnswers
        .set(IndividualEmailAddressPage(id, namespace), "old@email.com")
        .success
        .value
        .set(IndividualPhoneNumberPage(id, namespace), "01234567890")
        .success
        .value
        .set(IndividualMobileNumberPage(id, namespace), "01234567890")
        .success
        .value

      val updatedUserAnswers = userAnswers.set(AddIndividualContactMethodsYesNoPage(id, namespace), false).success.value

      updatedUserAnswers.get(IndividualEmailAddressPage(id, namespace)) mustBe None
      updatedUserAnswers.get(IndividualPhoneNumberPage(id, namespace)) mustBe None
      updatedUserAnswers.get(IndividualMobileNumberPage(id, namespace)) mustBe None
    }
  }
}
