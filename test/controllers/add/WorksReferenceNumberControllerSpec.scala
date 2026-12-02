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

package controllers.add

import base.{SpecBase, WithFakeCisTaxpayer}
import controllers.routes
import forms.add.WorksReferenceNumberFormProvider
import models.add.SubcontractorName
import models.{NormalMode, UserAnswers}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import pages.add.{SubcontractorNamePage, WorksReferenceNumberPage, WorksReferenceNumberYesNoPage}
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.add.WorksReferenceNumberView

import scala.concurrent.Future

class WorksReferenceNumberControllerSpec extends SpecBase with WithFakeCisTaxpayer with MockitoSugar {

  private val formProvider       = new WorksReferenceNumberFormProvider()
  private val form: Form[String] = formProvider()

  private lazy val worksReferenceNumberRoute: String =
    controllers.add.routes.WorksReferenceNumberController.onPageLoad(NormalMode).url

  private val subcontractorName = SubcontractorName("John", Some("Paul"), "Smith")

  private val name = "John Smith"

  private def uaWithName: UserAnswers =
    emptyUserAnswers
      .set(SubcontractorNamePage, subcontractorName)
      .success
      .value
      .set(WorksReferenceNumberYesNoPage, true)
      .success
      .value

  "WorksReferenceNumber Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request = FakeRequest(GET, worksReferenceNumberRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[WorksReferenceNumberView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form,
          NormalMode,
          name,
          controllers.add.routes.WorksReferenceNumberController.onSubmit(NormalMode)
        )(request, messages(application)).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val userAnswers = uaWithName.set(WorksReferenceNumberPage, "answer").success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, worksReferenceNumberRoute)

        val view = application.injector.instanceOf[WorksReferenceNumberView]

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form.fill("answer"),
          NormalMode,
          name,
          controllers.add.routes.WorksReferenceNumberController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to yesOrNo page when yesorno page has No for a GET" in {

      val application = applicationBuilder(userAnswers =
        Some(uaWithName.set(WorksReferenceNumberYesNoPage, false).success.value)
      ).build()

      running(application) {
        val request = FakeRequest(GET, worksReferenceNumberRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.add.routes.WorksReferenceNumberYesNoController
          .onPageLoad(NormalMode)
          .url

      }
    }

    "must redirect to journey recovery page when none for yesorno page for a GET" in {

      val subcontractName = SubcontractorName("John", Some("Paul"), "Smith")
      val application     = applicationBuilder(userAnswers =
        Some(emptyUserAnswers.set(SubcontractorNamePage, subcontractName).success.value)
      ).build()

      running(application) {
        val request = FakeRequest(GET, worksReferenceNumberRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url

      }
    }

    "must bind the form and redirect to CheckYourAnswersController page on POST when valid data is submitted" in {

      val validValue = "1234567-AB"

      val application =
        applicationBuilder(userAnswers = Some(uaWithName))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, worksReferenceNumberRoute)
            .withFormUrlEncodedBody(("value", validValue))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          controllers.add.routes.CheckYourAnswersController.onPageLoad().url
      }
    }

    "must return a Bad Request and errors when invalid data is submitted (name present)" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request =
          FakeRequest(POST, worksReferenceNumberRoute)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))

        val view = application.injector.instanceOf[WorksReferenceNumberView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(
          boundForm,
          NormalMode,
          name,
          controllers.add.routes.WorksReferenceNumberController.onSubmit(NormalMode)
        )(request, messages(application)).toString
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, worksReferenceNumberRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(POST, worksReferenceNumberRoute)
            .withFormUrlEncodedBody(("value", "answer"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a GET when subcontractor name is missing (userAnswers present)" in {

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, worksReferenceNumberRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST when subcontractor name is missing (userAnswers present)" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, worksReferenceNumberRoute)
            .withFormUrlEncodedBody("value" -> "1234567-AB")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "when using multi-tab journey" - {

      val flowId            = java.util.UUID.randomUUID()
      val id                = flowId.toString
      lazy val routeWithId  =
        controllers.add.routes.WorksReferenceNumberController.onPageLoadWithId(flowId, NormalMode).url
      lazy val submitWithId = controllers.add.routes.WorksReferenceNumberController.onSubmitWithId(flowId, NormalMode)

      def uaForTab(hasWorksReference: Boolean): UserAnswers =
        emptyUserAnswers
          .set(queries.CisIdQuery(id), "AB12")
          .success
          .value
          .setOrException(SubcontractorNamePage(id), subcontractorName)
          .setOrException(WorksReferenceNumberYesNoPage(id), hasWorksReference)

      "must return OK with the flowId submit action when the tab answered Yes" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(hasWorksReference = true))).build()

        running(application) {
          val request = FakeRequest(GET, routeWithId)
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[WorksReferenceNumberView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form, NormalMode, name, submitWithId)(
            request,
            messages(application)
          ).toString
        }
      }

      "must redirect to the tab's works reference question when the tab answered No" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(hasWorksReference = false))).build()

        running(application) {
          val result = route(application, FakeRequest(GET, routeWithId)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.add.routes.WorksReferenceNumberYesNoController
            .onPageLoadWithId(flowId, NormalMode)
            .url
        }
      }

      "must save under the tab and redirect to the tab's check your answers" in {
        val mockSessionRepository = mock[SessionRepository]
        val captor                = org.mockito.ArgumentCaptor.forClass(classOf[UserAnswers])
        when(mockSessionRepository.set(captor.capture())) thenReturn Future.successful(true)

        val application =
          applicationBuilder(userAnswers = Some(uaForTab(hasWorksReference = true)))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", "1234567-AB"))
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.add.routes.CheckYourAnswersController
            .onPageLoadWithId(flowId)
            .url
          captor.getValue.get(WorksReferenceNumberPage(id)) mustBe Some("1234567-AB")
          captor.getValue.get(WorksReferenceNumberPage) mustBe None
        }
      }

      "must return a Bad Request with the flowId submit action when invalid data is submitted" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(hasWorksReference = true))).build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", ""))
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[WorksReferenceNumberView]

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) mustEqual view(form.bind(Map("value" -> "")), NormalMode, name, submitWithId)(
            request,
            messages(application)
          ).toString
        }
      }

      "must redirect to the tab's works reference question on POST when the tab answered No" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(hasWorksReference = false))).build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", "1234567-AB"))
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.add.routes.WorksReferenceNumberYesNoController
            .onPageLoadWithId(flowId, NormalMode)
            .url
        }
      }
    }
  }
}
