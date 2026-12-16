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
import models.NormalMode
import models.requests.RequestUserType
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.{CisIdQuery, VerifyCisIdQuery}
import views.html.verify.NoSubcontractorsAddedView

import java.util.UUID

class NoSubcontractorsAddedControllerSpec extends SpecBase with WithFakeCisTaxpayer {

  "NoSubcontractorsAdded Controller" - {

    "must return OK and the correct view for a GET" in {

      val cisId = "T1234567"

      val userAnswers =
        emptyUserAnswers.set(CisIdQuery, cisId).success.value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      val addSubcontractorsUrl =
        controllers.add.routes.TypeOfSubcontractorController
          .onPageLoad(NormalMode)
          .url

      val manageSubcontractorsUrl =
        s"${applicationConfig.manageSubcontractorsUrl}/$cisId"

      running(application) {

        val request =
          FakeRequest(
            GET,
            controllers.verify.routes.NoSubcontractorsAddedController.onPageLoad().url
          )

        val result = route(application, request).value

        val view =
          application.injector.instanceOf[NoSubcontractorsAddedView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(addSubcontractorsUrl, manageSubcontractorsUrl)(
            request,
            messages(application)
          ).toString
      }
    }

    "must redirect to Journey Recovery when CisId is missing" in {

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {

        val request =
          FakeRequest(
            GET,
            controllers.verify.routes.NoSubcontractorsAddedController.onPageLoad().url
          )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    Seq(true, false).foreach { multiTabEnabled =>
      s"must return OK and the correct add subcontractors link when multi-tab is $multiTabEnabled" in {

        val cisId  = "AB12"
        val flowId = UUID.randomUUID()

        val userAnswers =
          emptyUserAnswers
            .set(CisIdQuery, "other-client")
            .success
            .value
            .set(VerifyCisIdQuery(flowId.toString), cisId)
            .success
            .value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .configure("features.multi-tab-enabled" -> multiTabEnabled)
            .build()

        val addSubcontractorsUrl =
          if (multiTabEnabled) {
            controllers.add.routes.TypeOfSubcontractorController.onPageLoadStart(cisId, NormalMode).url
          } else {
            controllers.add.routes.TypeOfSubcontractorController.onPageLoad(NormalMode).url
          }

        val manageSubcontractorsUrl =
          s"${applicationConfig.manageSubcontractorsUrl}/$cisId"

        running(application) {

          val request =
            FakeRequest(
              GET,
              controllers.verify.routes.NoSubcontractorsAddedController.onPageLoadWithId(flowId).url
            )

          val result = route(application, request).value

          val view =
            application.injector.instanceOf[NoSubcontractorsAddedView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual
            view(addSubcontractorsUrl, manageSubcontractorsUrl)(
              request.addAttr(RequestUserType.CisIdKey, cisId),
              messages(application)
            ).toString
        }
      }
    }
  }
}
