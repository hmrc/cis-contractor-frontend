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
import models.response.GetCurrentVerificationBatchResponse
import models.JourneyNamespace.AmendSubcontractor
import play.api.libs.json.Json

class CurrentVerificationBatchResponsePageSpec extends SpecBase {
  "CurrentVerificationBatchResponsePage" - {

    "must have the correct path" in {
      CurrentVerificationBatchResponsePage.path.toString mustBe "/currentVerificationBatchResponse"
    }

    "must be able to set and get a value" in {
      val model = GetCurrentVerificationBatchResponse(
        subcontractors = Nil,
        verificationBatch = None,
        verifications = Nil
      )

      val uaWithValue =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage, model)
          .success
          .value

      uaWithValue.get(CurrentVerificationBatchResponsePage) mustBe Some(model)
    }

    "must be able to remove the value" in {
      val model = GetCurrentVerificationBatchResponse(
        subcontractors = Nil,
        verificationBatch = None,
        verifications = Nil
      )

      val uaWithValue =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage, model)
          .success
          .value

      val uaRemoved =
        uaWithValue
          .remove(CurrentVerificationBatchResponsePage)
          .success
          .value

      uaRemoved.get(CurrentVerificationBatchResponsePage) mustBe None
    }

    "must serialise to the expected JSON key" in {
      val model = GetCurrentVerificationBatchResponse(
        subcontractors = Nil,
        verificationBatch = None,
        verifications = Nil
      )

      val uaWithValue =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage, model)
          .success
          .value

      (uaWithValue.data \ "currentVerificationBatchResponse").toOption mustBe Some(Json.toJson(model))
    }
  }

  "CurrentVerificationBatchResponsePage with id" - {
    val id        = "testId"
    val namespace = AmendSubcontractor

    "must have the correct path" in {
      CurrentVerificationBatchResponsePage(id, namespace).path.toString mustBe "/currentVerificationBatchResponse"
    }

    "must be able to set and get a value" in {
      val model = GetCurrentVerificationBatchResponse(
        subcontractors = Nil,
        verificationBatch = None,
        verifications = Nil
      )

      val uaWithValue =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage(id, namespace), model)
          .success
          .value

      uaWithValue.get(CurrentVerificationBatchResponsePage(id, namespace)) mustBe Some(model)
    }

    "must be able to remove the value" in {
      val model = GetCurrentVerificationBatchResponse(
        subcontractors = Nil,
        verificationBatch = None,
        verifications = Nil
      )

      val uaWithValue =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage(id, namespace), model)
          .success
          .value

      val uaRemoved =
        uaWithValue
          .remove(CurrentVerificationBatchResponsePage(id, namespace))
          .success
          .value

      uaRemoved.get(CurrentVerificationBatchResponsePage(id, namespace)) mustBe None
    }

    "must serialise to the expected JSON key" in {
      val model = GetCurrentVerificationBatchResponse(
        subcontractors = Nil,
        verificationBatch = None,
        verifications = Nil
      )

      val uaWithValue =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage(id, namespace), model)
          .success
          .value

      (uaWithValue.data \ namespace.key \ id \ "currentVerificationBatchResponse").toOption mustBe Some(
        Json.toJson(model)
      )
    }
  }
}
