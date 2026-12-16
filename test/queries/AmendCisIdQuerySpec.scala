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

package queries

import base.SpecBase
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.{JsPath, Json}
import models.JourneyNamespace.AmendSubcontractor

class AmendCisIdQuerySpec extends AnyFreeSpec with Matchers with SpecBase {

  "AmendCisIdQuery" - {
    val id        = "uuid-1"
    val cisIdStr  = "cisId"
    val testCisId = "CIS-12345"

    "must nest the path under amendSubcontractor" in {
      AmendCisIdQuery(id).path mustEqual (JsPath \ AmendSubcontractor.key \ id \ cisIdStr)
    }

    "must set and get a CIS ID under the uuid" in {
      val ua = emptyUserAnswers
        .set(AmendCisIdQuery(id), testCisId)
        .success
        .value

      ua.data mustBe Json.obj(
        AmendSubcontractor.key -> Json.obj(
          id -> Json.obj(
            cisIdStr -> testCisId
          )
        )
      )
      ua.get(AmendCisIdQuery(id)) mustBe Some(testCisId)
      ua.get(CisIdQuery(id, AmendSubcontractor)) mustBe Some(testCisId)
    }
  }
}
