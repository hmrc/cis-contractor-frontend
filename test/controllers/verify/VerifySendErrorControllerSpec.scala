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
import controllers.actions.{FakeIdentifierAction, IdentifierAction}
import models.UserAnswers
import models.requests.RequestUserType
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.{CisIdQuery, VerifyCisIdQuery}
import repositories.SessionRepository
import views.html.verify.VerifySendErrorView

import java.util.UUID
import scala.concurrent.Future

class VerifySendErrorControllerSpec extends SpecBase with WithFakeCisTaxpayer with MockitoSugar {
  import play.api.Application
  import play.api.inject.guice.GuiceApplicationBuilder

  private val cisId = "12345"

  private val mockRepo = mock[SessionRepository]
  when(mockRepo.set(any())) thenReturn Future.successful(true)

  private lazy val view = app.injector.instanceOf[VerifySendErrorView]

  override lazy val app: Application = new GuiceApplicationBuilder()
    .overrides(
      bind[IdentifierAction] toInstance new FakeIdentifierAction(
        isAgent = false,
        hasAgentRef = false,
        hasEmployeeRef = true
      )(parsers),
      bind[SessionRepository] toInstance mockRepo
    )
    .build()

  "VerifySendError Controller" - {

    "must return OK and the correct view for a GET when cisId is in ua" in {
      val userAnswersWithCisId = emptyUserAnswers.set(CisIdQuery, cisId).success.value
      mockSession(userAnswersWithCisId)

      val request = FakeRequest(GET, routes.VerifySendErrorController.onPageLoad().url)
      val result  = route(app, request).value

      status(result) mustEqual OK
      contentAsString(result) mustEqual view(cisId)(
        request.addAttr(RequestUserType.CisIdKey, cisId),
        messages(app)
      ).toString
    }

    "must reset the user answers when the page is rendered" in {
      val ua = emptyUserAnswers.set(CisIdQuery, cisId).success.value
      mockSession(ua)

      val mockService = mock[services.VerificationService]
      when(mockService.resetUserAnswers(any[UserAnswers])).thenReturn(Future.successful(()))

      val resetApp = new GuiceApplicationBuilder()
        .overrides(
          bind[IdentifierAction] toInstance new FakeIdentifierAction(
            isAgent = false,
            hasAgentRef = false,
            hasEmployeeRef = true
          )(parsers),
          bind[SessionRepository] toInstance mockRepo,
          bind[services.VerificationService] toInstance mockService
        )
        .build()

      val result = route(resetApp, FakeRequest(GET, routes.VerifySendErrorController.onPageLoad().url)).value

      status(result) mustEqual OK
      verify(mockService).resetUserAnswers(any[UserAnswers])
    }

    "must return OK for this tab when the shared cis id is missing" in {
      val flowId     = UUID.fromString("11111111-1111-1111-1111-111111111111")
      val ua         = emptyUserAnswers.set(VerifyCisIdQuery(flowId.toString), "AB12").success.value
      val repository = mock[SessionRepository]
      when(repository.set(any())).thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(ua))
          .overrides(bind[SessionRepository].toInstance(repository))
          .build()

      running(application) {
        val request = FakeRequest(GET, routes.VerifySendErrorController.onPageLoadWithId(flowId).url)
        val result  = route(application, request).value
        val page    = application.injector.instanceOf[VerifySendErrorView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual page("AB12")(
          request.addAttr(RequestUserType.CisIdKey, "AB12"),
          messages(application)
        ).toString
      }
    }
  }

  private def mockSession(userAnswers: UserAnswers) =
    when(mockRepo.get(any)) thenReturn Future.successful(Some(userAnswers))
}
