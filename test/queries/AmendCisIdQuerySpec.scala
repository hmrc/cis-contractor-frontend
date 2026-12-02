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
      ua.get(CisIdQuery(id, AmendSubcontractor)) mustBe None
    }
  }
}
