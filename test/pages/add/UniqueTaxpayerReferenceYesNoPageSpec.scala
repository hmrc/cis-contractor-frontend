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

class UniqueTaxpayerReferenceYesNoPageSpec extends PageBehaviours {

  "UniqueTaxpayerReferenceYesNoPage" - {

    beRetrievable[Boolean](UniqueTaxpayerReferenceYesNoPage)

    beSettable[Boolean](UniqueTaxpayerReferenceYesNoPage)

    beRemovable[Boolean](UniqueTaxpayerReferenceYesNoPage)

    // TODO: Need to update to correct page!
    "cleanup: must remove SubcontractorsUniqueTaxpayerReferencePage userAnswers when No is selected" in {
      val userAnswers = emptyUserAnswers.set(SubcontractorsUniqueTaxpayerReferencePage, "1234567891").success.value

      val updatedUserAnswers = userAnswers.set(UniqueTaxpayerReferenceYesNoPage, false).success.value

      updatedUserAnswers.get(TradingNameOfSubcontractorPage) mustBe None
    }

  }

  "UniqueTaxpayerReferenceYesNoPage with id" - {
    val id        = "testId"
    val namespace = AddSubcontractor

    beRetrievable[Boolean](UniqueTaxpayerReferenceYesNoPage(id, namespace))

    beSettable[Boolean](UniqueTaxpayerReferenceYesNoPage(id, namespace))

    beRemovable[Boolean](UniqueTaxpayerReferenceYesNoPage(id, namespace))

    // TODO: Need to update to correct page!
    "cleanup: must remove SubcontractorsUniqueTaxpayerReferencePage userAnswers when No is selected" in {
      val userAnswers =
        emptyUserAnswers.set(SubcontractorsUniqueTaxpayerReferencePage(id, namespace), "1234567891").success.value

      val updatedUserAnswers = userAnswers.set(UniqueTaxpayerReferenceYesNoPage(id, namespace), false).success.value

      updatedUserAnswers.get(TradingNameOfSubcontractorPage(id, namespace)) mustBe None
    }

  }
}
