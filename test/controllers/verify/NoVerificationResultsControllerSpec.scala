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

package controllers.verify

import base.{SpecBase, WithFakeCisTaxpayer}
import models.requests.RequestUserType
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.VerifyCisIdQuery
import views.html.verify.NoVerificationResultsView

import java.util.UUID

class NoVerificationResultsControllerSpec extends SpecBase with WithFakeCisTaxpayer {

  "NoVerificationResults Controller" - {

    "must return OK and the correct view for a GET" in {
      val application = applicationBuilder(userAnswers = Some(userAnswersWithCisId)).build()

      val manageSubcontractorsUrl =
        s"${applicationConfig.manageSubcontractorsUrl}/1"

      running(application) {
        val request = FakeRequest(GET, controllers.verify.routes.NoVerificationResultsController.onPageLoad().url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[NoVerificationResultsView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(manageSubcontractorsUrl)(
          request.addAttr(RequestUserType.CisIdKey, "1"),
          messages(application)
        ).toString
      }
    }

    "must return OK and the correct view for a GET with id" in {
      val flowId      = UUID.fromString("11111111-1111-1111-1111-111111111111")
      val answers     = emptyUserAnswers.set(VerifyCisIdQuery(flowId.toString), "AB12").success.value
      val application = applicationBuilder(userAnswers = Some(answers)).build()

      val manageSubcontractorsUrl =
        s"${applicationConfig.manageSubcontractorsUrl}/AB12"

      running(application) {
        val request =
          FakeRequest(GET, controllers.verify.routes.NoVerificationResultsController.onPageLoadWithId(flowId).url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[NoVerificationResultsView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(manageSubcontractorsUrl)(
          request.addAttr(RequestUserType.CisIdKey, "AB12"),
          messages(application)
        ).toString
      }
    }
  }
}
