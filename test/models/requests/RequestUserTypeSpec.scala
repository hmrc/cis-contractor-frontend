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

package models.requests

import models.UserAnswers
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.test.FakeRequest

class RequestUserTypeSpec extends AnyWordSpec with Matchers {

  private val fake = FakeRequest()

  "RequestUserType.isAgent" should {
    "be true for an agent identifier request" in {
      RequestUserType.isAgent(
        IdentifierRequest(fake, "id", None, Some("arn"), isAgent = true)
      ) mustBe true
    }

    "be false for an organisation identifier request" in {
      RequestUserType.isAgent(
        IdentifierRequest(fake, "id", None, None)
      ) mustBe false
    }

    "be true for an agent optional data request" in {
      RequestUserType.isAgent(
        OptionalDataRequest(fake, "id", None, isAgent = true)
      ) mustBe true
    }

    "be false for an unauthenticated request" in {
      RequestUserType.isAgent(fake) mustBe false
    }

    "be true for a plain request marked with IsAgentKey" in {
      RequestUserType.isAgent(fake.addAttr(RequestUserType.IsAgentKey, true)) mustBe true
    }

    "be false for a plain request with IsAgentKey set to false" in {
      RequestUserType.isAgent(fake.addAttr(RequestUserType.IsAgentKey, false)) mustBe false
    }
  }

  "RequestUserType.cisId" should {

    "return the CIS id attached to the request" in {
      val request =
        fake.addAttr(RequestUserType.CisIdKey, "123")

      RequestUserType.cisId(request) mustBe Some("123")
    }

    "return None when no CIS id is attached to the request" in {
      RequestUserType.cisId(fake) mustBe None
    }

    "return the CIS id from a wrapped identifier request" in {
      val request = IdentifierRequest(
        fake.addAttr(RequestUserType.CisIdKey, "123"),
        "id",
        None,
        Some("arn"),
        isAgent = true
      )

      RequestUserType.cisId(request) mustBe Some("123")
      RequestUserType.isAgent(request) mustBe true
    }

    "return the CIS id carried by a CisIdDataRequest that has no attribute" in {
      val request = CisIdDataRequest(fake, "id", UserAnswers("id"), "789", isAgent = true)

      RequestUserType.cisId(request) mustBe Some("789")
    }

    "prefer the attribute set by MultiTabAction over the CisIdDataRequest id" in {
      val request =
        CisIdDataRequest(fake.addAttr(RequestUserType.CisIdKey, "123"), "id", UserAnswers("id"), "789", isAgent = true)

      RequestUserType.cisId(request) mustBe Some("123")
    }

    "return the CIS id from a wrapped optional data request" in {
      val request = OptionalDataRequest(
        fake.addAttr(RequestUserType.CisIdKey, "123"),
        "id",
        None,
        isAgent = true
      )

      RequestUserType.cisId(request) mustBe Some("123")
      RequestUserType.isAgent(request) mustBe true
    }

    "keep the CIS ids of separate requests independent" in {
      val firstRequest =
        fake.addAttr(RequestUserType.CisIdKey, "123")

      val secondRequest =
        fake.addAttr(RequestUserType.CisIdKey, "456")

      RequestUserType.cisId(firstRequest) mustBe Some("123")
      RequestUserType.cisId(secondRequest) mustBe Some("456")
      RequestUserType.cisId(fake) mustBe None
    }
  }
}
