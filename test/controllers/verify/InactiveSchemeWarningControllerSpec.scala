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
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.{CisIdQuery, VerifyCisIdQuery}
import models.MonthlyReturn
import models.MonthlyReturnSubmission
import models.requests.RequestUserType
import models.response.GetNewestVerificationBatchResponse
import pages.verify.NewestVerificationBatchResponsePage
import views.html.verify.InactiveSchemeWarningView

import java.time.LocalDateTime
import java.util.UUID

class InactiveSchemeWarningControllerSpec extends SpecBase with WithFakeCisTaxpayer {

  "InactiveSchemeWarning Controller" - {

    "must return OK and the correct view for a GET when scheme is inactive" in {

      val cisId = "test-cis-id"

      val inactiveResponse =
        GetNewestVerificationBatchResponse(
          scheme = None,
          subcontractors = Seq.empty,
          verificationBatch = None,
          verifications = Seq.empty,
          submission = None,
          monthlyReturn = Some(
            MonthlyReturn(
              monthlyReturnId = 1L,
              decNoMoreSubPayments = Some("Y")
            )
          ),
          monthlyReturnSubmission = Some(
            MonthlyReturnSubmission(
              submissionId = 1L,
              submissionRequestDate = Some(LocalDateTime.now())
            )
          )
        )

      val userAnswers =
        emptyUserAnswers
          .set(CisIdQuery, cisId)
          .success
          .value
          .set(NewestVerificationBatchResponsePage, inactiveResponse)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {

        val request =
          FakeRequest(
            GET,
            controllers.verify.routes.InactiveSchemeWarningController.onPageLoad().url
          )

        val result =
          route(application, request).value

        val view =
          application.injector.instanceOf[InactiveSchemeWarningView]

        val appConfig =
          application.injector.instanceOf[config.FrontendAppConfig]

        val manageSubcontractorsUrl =
          s"${appConfig.manageSubcontractorsUrl}/$cisId"

        val continueUrl =
          controllers.verify.routes.NewestVerificationBatchController.onContinue.url

        status(result) mustEqual OK

        contentAsString(result) mustEqual
          view(manageSubcontractorsUrl, continueUrl)(request, messages(application)).toString
      }
    }

    "must return OK for a GET with nested answers" in {

      val cisId  = "AB12"
      val flowId = UUID.randomUUID()

      val inactiveResponse =
        GetNewestVerificationBatchResponse(
          scheme = None,
          subcontractors = Seq.empty,
          verificationBatch = None,
          verifications = Seq.empty,
          submission = None,
          monthlyReturn = Some(
            MonthlyReturn(
              monthlyReturnId = 1L,
              decNoMoreSubPayments = Some("Y")
            )
          ),
          monthlyReturnSubmission = Some(
            MonthlyReturnSubmission(
              submissionId = 1L,
              submissionRequestDate = Some(LocalDateTime.now())
            )
          )
        )

      val userAnswers =
        emptyUserAnswers
          .set(VerifyCisIdQuery(flowId.toString), cisId)
          .success
          .value
          .set(NewestVerificationBatchResponsePage(flowId.toString), inactiveResponse)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {

        val request =
          FakeRequest(
            GET,
            controllers.verify.routes.InactiveSchemeWarningController.onPageLoadWithId(flowId).url
          )

        val result =
          route(application, request).value

        val view =
          application.injector.instanceOf[InactiveSchemeWarningView]

        val appConfig =
          application.injector.instanceOf[config.FrontendAppConfig]

        val manageSubcontractorsUrl =
          s"${appConfig.manageSubcontractorsUrl}/$cisId"

        val continueUrl =
          controllers.verify.routes.NewestVerificationBatchController.onContinueWithId(flowId).url

        status(result) mustEqual OK

        contentAsString(result) mustEqual
          view(manageSubcontractorsUrl, continueUrl)(
            request.addAttr(RequestUserType.CisIdKey, cisId),
            messages(application)
          ).toString
      }
    }
  }
}
