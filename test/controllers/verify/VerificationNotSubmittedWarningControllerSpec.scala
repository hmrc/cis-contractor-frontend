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
import models.UserAnswers
import models.requests.RequestUserType
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar
import play.api.http.Status
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers._
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import views.html.verify.VerificationNotSubmittedWarningView

import java.util.UUID
import scala.concurrent.Future

class VerificationNotSubmittedWarningControllerSpec
    extends SpecBase
    with WithFakeCisTaxpayer
    with Matchers
    with MockitoSugar {

  private val cisId = "1234"

  "VerificationNotSubmittedWarningController" - {

    "must return OK and render the correct view when CisId is present" in {

      val userAnswers =
        UserAnswers(userAnswersId)
          .set(CisIdQuery, cisId)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {

        val request =
          FakeRequest(
            GET,
            routes.VerificationNotSubmittedWarningController.onPageLoad().url
          )

        val result = route(application, request).value

        val view =
          application.injector.instanceOf[VerificationNotSubmittedWarningView]

        val expectedManageSubcontractorsUrl =
          s"${applicationConfig.manageSubcontractorsUrl}/$cisId"

        status(result) mustBe Status.OK
        contentAsString(result) mustBe
          view(
            expectedManageSubcontractorsUrl,
            applicationConfig.cisGeneralEnquiries
          )(request, messages(application)).toString
      }
    }

    "must redirect to Journey Recovery when CisId is missing" in {

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {

        val request =
          FakeRequest(
            GET,
            routes.VerificationNotSubmittedWarningController.onPageLoad().url
          )

        val result = route(application, request).value

        status(result) mustBe Status.SEE_OTHER
        redirectLocation(result).value mustBe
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
          FakeRequest(GET, controllers.verify.routes.VerificationNotSubmittedWarningController.onPageLoad().url)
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
        val request =
          FakeRequest(
            GET,
            routes.VerificationNotSubmittedWarningController.onPageLoadWithId(flowId).url
          )
        val result  = route(application, request).value
        val view    = application.injector.instanceOf[VerificationNotSubmittedWarningView]

        status(result) mustBe Status.OK
        contentAsString(result) mustBe view(
          s"${applicationConfig.manageSubcontractorsUrl}/AB12",
          applicationConfig.cisGeneralEnquiries
        )(
          request.addAttr(RequestUserType.CisIdKey, "AB12"),
          messages(application)
        ).toString
      }
    }
  }
}
