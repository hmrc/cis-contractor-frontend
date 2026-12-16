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
import config.FrontendAppConfig
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import views.html.verify.VerifyDepartmentalErrorSubmitAgainView

import java.util.UUID
import scala.concurrent.Future

class VerifyDepartmentalErrorSubmitAgainControllerSpec extends SpecBase with WithFakeCisTaxpayer with MockitoSugar {

  private lazy val onPageLoadRoute =
    controllers.verify.routes.VerifyDepartmentalErrorSubmitAgainController
      .onPageLoad()
      .url

  "verifyDepartmentalErrorSubmitAgainController" - {

    "must return OK and render the view when CisIdQuery exists" in {

      val cisId = "1234567890"

      val userAnswers =
        emptyUserAnswers
          .set(CisIdQuery, cisId)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .build()

      running(application) {

        val request =
          FakeRequest(GET, onPageLoadRoute)

        val result =
          route(application, request).value

        val view =
          application.injector
            .instanceOf[VerifyDepartmentalErrorSubmitAgainView]

        val appConfig =
          application.injector
            .instanceOf[FrontendAppConfig]

        val manageSubcontractorsUrl =
          s"${appConfig.manageSubcontractorsUrl}/$cisId"

        status(result) mustBe OK

        contentAsString(result) mustBe
          view(manageSubcontractorsUrl)(
            request,
            messages(application)
          ).toString
      }
    }

    "must redirect to JourneyRecovery when CisIdQuery is missing" in {

      val application =
        applicationBuilder(
          userAnswers = Some(emptyUserAnswers)
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, onPageLoadRoute)

        val result =
          route(application, request).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.routes.JourneyRecoveryController
            .onPageLoad()
            .url
      }
    }

    "must redirect to JourneyRecovery when no user answers exist" in {

      val application =
        applicationBuilder(userAnswers = None)
          .build()

      running(application) {

        val request =
          FakeRequest(GET, onPageLoadRoute)

        val result =
          route(application, request).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.routes.JourneyRecoveryController
            .onPageLoad()
            .url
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
          FakeRequest(GET, controllers.verify.routes.VerifyDepartmentalErrorSubmitAgainController.onPageLoad().url)
        val result  = route(application, request).value

        status(result) mustEqual OK
        org.mockito.Mockito.verify(mockService).resetUserAnswers(ua)
      }
    }

    "must return OK for this tab when the shared cis id is missing" in {
      val flowId   = UUID.fromString("11111111-1111-1111-1111-111111111111")
      val ua       = emptyUserAnswers.set(VerifyCisIdQuery(flowId.toString), "AB12").success.value
      val mockRepo = mock[SessionRepository]
      when(mockRepo.set(any())).thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(ua))
          .overrides(bind[SessionRepository].toInstance(mockRepo))
          .build()

      running(application) {
        val request                 =
          FakeRequest(
            GET,
            controllers.verify.routes.VerifyDepartmentalErrorSubmitAgainController.onPageLoadWithId(flowId).url
          )
        val result                  = route(application, request).value
        val view                    = application.injector.instanceOf[VerifyDepartmentalErrorSubmitAgainView]
        val manageSubcontractorsUrl =
          s"${application.injector.instanceOf[FrontendAppConfig].manageSubcontractorsUrl}/AB12"

        status(result) mustBe OK
        contentAsString(result) mustBe view(manageSubcontractorsUrl)(
          request.addAttr(RequestUserType.CisIdKey, "AB12"),
          messages(application)
        ).toString
      }
    }
  }
}
