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
import play.api.libs.json.{JsPath, Json}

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

    "must have the correct scoped path and string representation" in {
      val page = CurrentVerificationBatchResponsePage("uuid-1")

      page.path mustBe (JsPath \ "verify" \ "uuid-1" \ "currentVerificationBatchResponse")
      page.toString mustBe "currentVerificationBatchResponse"
    }

    "must store and retrieve the current verification batch within the scoped journey" in {
      val model = GetCurrentVerificationBatchResponse(
        subcontractors = Nil,
        verificationBatch = None,
        verifications = Nil
      )

      val ua = emptyUserAnswers
        .setOrException(CurrentVerificationBatchResponsePage("uuid-1"), model)

      ua.get(CurrentVerificationBatchResponsePage("uuid-1")) mustBe Some(model)
      ua.get(CurrentVerificationBatchResponsePage("uuid-2")) mustBe None
      ua.get(CurrentVerificationBatchResponsePage) mustBe None
    }
  }

  "CurrentVerificationBatchResponsePage with id" - {
    val id = "testId"

    "must have the correct path" in {
      CurrentVerificationBatchResponsePage(id).path mustBe (JsPath \ "verify" \ id \ "currentVerificationBatchResponse")
    }

    "must be able to set and get a value" in {
      val model = GetCurrentVerificationBatchResponse(
        subcontractors = Nil,
        verificationBatch = None,
        verifications = Nil
      )

      val uaWithValue =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage(id), model)
          .success
          .value

      uaWithValue.get(CurrentVerificationBatchResponsePage(id)) mustBe Some(model)
    }

    "must be able to remove the value" in {
      val model = GetCurrentVerificationBatchResponse(
        subcontractors = Nil,
        verificationBatch = None,
        verifications = Nil
      )

      val uaWithValue =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage(id), model)
          .success
          .value

      val uaRemoved =
        uaWithValue
          .remove(CurrentVerificationBatchResponsePage(id))
          .success
          .value

      uaRemoved.get(CurrentVerificationBatchResponsePage(id)) mustBe None
    }

    "must serialise to the expected JSON key" in {
      val model = GetCurrentVerificationBatchResponse(
        subcontractors = Nil,
        verificationBatch = None,
        verifications = Nil
      )

      val uaWithValue =
        emptyUserAnswers
          .set(CurrentVerificationBatchResponsePage(id), model)
          .success
          .value

      (uaWithValue.data \ "verify" \ id \ "currentVerificationBatchResponse").toOption mustBe Some(
        Json.toJson(model)
      )
    }
  }
}
