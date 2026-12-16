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
import queries.{CisIdQuery, VerifyCisIdQuery}
import views.html.verify.VerificationRequestInProgressView

import java.util.UUID

class VerificationRequestInProgressControllerSpec extends SpecBase with WithFakeCisTaxpayer {

  "VerificationRequestInProgress Controller" - {

    "must return OK and the correct view for a GET" in {

      val cisId = "T1234567"

      val userAnswers =
        emptyUserAnswers.set(CisIdQuery, cisId).success.value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {

        val request =
          FakeRequest(
            GET,
            controllers.verify.routes.VerificationRequestInProgressController.onPageLoad().url
          )

        val result = route(application, request).value

        val view = application.injector.instanceOf[VerificationRequestInProgressView]

        val expectedManageSubcontractorsUrl =
          s"${applicationConfig.manageSubcontractorsUrl}/$cisId"

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(expectedManageSubcontractorsUrl)(
            request,
            applicationConfig,
            messages(application)
          ).toString
      }
    }

    "must redirect to Journey Recovery when CisId is missing" in {

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {

        val request =
          FakeRequest(GET, controllers.verify.routes.VerificationRequestInProgressController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must reset the user answers when the page is rendered" in {
      val ua = emptyUserAnswers.set(queries.CisIdQuery, "12345").success.value

      val mockService = org.mockito.Mockito.mock(classOf[services.VerificationService])
      org.mockito.Mockito
        .when(mockService.resetUserAnswers(org.mockito.ArgumentMatchers.any[models.UserAnswers]))
        .thenReturn(scala.concurrent.Future.successful(()))

      val application = applicationBuilder(
        userAnswers = Some(ua),
        additionalBindings = Seq(play.api.inject.bind[services.VerificationService].toInstance(mockService))
      ).build()

      running(application) {
        val request =
          FakeRequest(GET, controllers.verify.routes.VerificationRequestInProgressController.onPageLoad().url)
        val result  = route(application, request).value

        status(result) mustEqual OK
        org.mockito.Mockito.verify(mockService).resetUserAnswers(ua)
      }
    }

    "must return OK for a GET with nested answers" in {

      val cisId  = "AB12"
      val flowId = UUID.randomUUID()
      val ua     = emptyUserAnswers.set(VerifyCisIdQuery(flowId.toString), cisId).success.value

      val mockService = org.mockito.Mockito.mock(classOf[services.VerificationService])
      org.mockito.Mockito
        .when(
          mockService.resetUserAnswers(
            org.mockito.ArgumentMatchers.any[models.UserAnswers],
            org.mockito.ArgumentMatchers.any[Option[String]]
          )
        )
        .thenReturn(scala.concurrent.Future.successful(()))

      val application = applicationBuilder(
        userAnswers = Some(ua),
        additionalBindings = Seq(play.api.inject.bind[services.VerificationService].toInstance(mockService))
      ).build()

      running(application) {
        val request =
          FakeRequest(
            GET,
            controllers.verify.routes.VerificationRequestInProgressController.onPageLoadWithId(flowId).url
          )
        val result  = route(application, request).value

        val view = application.injector.instanceOf[VerificationRequestInProgressView]

        val expectedManageSubcontractorsUrl =
          s"${applicationConfig.manageSubcontractorsUrl}/$cisId"

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(expectedManageSubcontractorsUrl)(
            request.addAttr(RequestUserType.CisIdKey, cisId),
            applicationConfig,
            messages(application)
          ).toString
        org.mockito.Mockito
          .verify(mockService)
          .resetUserAnswers(ua, Some(flowId.toString))
      }
    }
  }
}
