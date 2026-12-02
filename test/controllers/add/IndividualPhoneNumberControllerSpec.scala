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
import forms.add.IndividualPhoneNumberFormProvider
import models.add.SubcontractorName
import models.contact.ContactMethodOptions
import models.finalvalidation.FinalValidationChangeTarget
import models.{FinalValidationMode, NormalMode, UserAnswers}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import pages.add.{IndividualContactMethodOptionsPage, IndividualPhoneNumberPage, SubcontractorNamePage}
import pages.finalvalidation.FinalValidationChangeTargetPage
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.add.IndividualPhoneNumberView

import scala.concurrent.Future

class IndividualPhoneNumberControllerSpec extends SpecBase with WithFakeCisTaxpayer with MockitoSugar {

  val formProvider       = new IndividualPhoneNumberFormProvider()
  val form: Form[String] = formProvider()

  lazy val individualPhoneNumberRoute: String =
    controllers.add.routes.IndividualPhoneNumberController.onPageLoad(NormalMode).url

  lazy val individualPhoneNumberFinalValidationRoute: String =
    controllers.add.routes.IndividualPhoneNumberController.onPageLoad(FinalValidationMode).url

  private val subcontractorName = SubcontractorName("John", Some("Paul"), "Smith")

  private val name = "John Smith"
  private val mode = NormalMode

  private def uaWithName: UserAnswers =
    emptyUserAnswers.set(SubcontractorNamePage, subcontractorName).success.value

  private def uaWithNameAndPhoneChoice: UserAnswers =
    uaWithName
      .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Phone))
      .success
      .value

  private def uaWithNameAndFinalValidationPhoneTarget: UserAnswers =
    uaWithName.set(FinalValidationChangeTargetPage, FinalValidationChangeTarget.PhoneNumber).success.value

  "IndividualPhoneNumberController" - {

    "must return OK and the correct view for a GET when Phone is selected" in {

      val application = applicationBuilder(userAnswers = Some(uaWithNameAndPhoneChoice)).build()

      running(application) {
        val request = FakeRequest(GET, individualPhoneNumberRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[IndividualPhoneNumberView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form,
          NormalMode,
          name,
          controllers.add.routes.IndividualPhoneNumberController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must populate the view correctly on a GET when previously answered" in {

      val userAnswers =
        uaWithNameAndPhoneChoice
          .set(IndividualPhoneNumberPage, "0123456789")
          .success
          .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, individualPhoneNumberRoute)

        val view = application.injector.instanceOf[IndividualPhoneNumberView]

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form.fill("0123456789"),
          NormalMode,
          name,
          controllers.add.routes.IndividualPhoneNumberController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to contact method option page for a GET when Phone is not selected" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request = FakeRequest(GET, individualPhoneNumberRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.IndividualContactMethodOptionsController
          .onPageLoad(mode)
          .url
      }
    }

    "must redirect to recovery page for a GET when subcontractor name is empty" in {

      val application = applicationBuilder(userAnswers =
        Some(emptyUserAnswers.set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Phone)).success.value)
      ).build()

      running(application) {
        val request = FakeRequest(GET, individualPhoneNumberRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]

      val userAnswers = uaWithName
        .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Phone))
        .success
        .value

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, individualPhoneNumberRoute)
            .withFormUrlEncodedBody(("value", "0123456789"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.UniqueTaxpayerReferenceYesNoController
          .onPageLoad(NormalMode)
          .url
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application = applicationBuilder(userAnswers = Some(uaWithNameAndPhoneChoice)).build()

      running(application) {
        val request =
          FakeRequest(POST, individualPhoneNumberRoute)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))

        val view = application.injector.instanceOf[IndividualPhoneNumberView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(
          boundForm,
          NormalMode,
          name,
          controllers.add.routes.IndividualPhoneNumberController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, individualPhoneNumberRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(POST, individualPhoneNumberRoute)
            .withFormUrlEncodedBody(("value", "answer"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery when subcontractor name is missing" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, individualPhoneNumberRoute)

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
          FakeRequest(POST, individualPhoneNumberRoute)
            .withFormUrlEncodedBody("value" -> "true")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must return OK for a GET in FinalValidationMode when Phone contact choice is missing" in {

      val application =
        applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request = FakeRequest(GET, individualPhoneNumberFinalValidationRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[IndividualPhoneNumberView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form,
          FinalValidationMode,
          name,
          controllers.add.routes.IndividualPhoneNumberController.onSubmit(FinalValidationMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must submit successfully in FinalValidationMode when Phone contact choice is missing" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(uaWithNameAndFinalValidationPhoneTarget))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, individualPhoneNumberFinalValidationRoute)
            .withFormUrlEncodedBody(("value", "0123456789"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.finalvalidations.routes.FinalValidationCompleteController
            .onPageLoad()
            .url
      }
    }

    "when using multi-tab journey" - {

      val flowId            = java.util.UUID.randomUUID()
      val id                = flowId.toString
      lazy val routeWithId  =
        controllers.add.routes.IndividualPhoneNumberController.onPageLoadWithId(flowId, NormalMode).url
      lazy val submitWithId = controllers.add.routes.IndividualPhoneNumberController.onSubmitWithId(flowId, NormalMode)

      def uaForTab(options: Set[ContactMethodOptions]): UserAnswers =
        emptyUserAnswers
          .set(queries.CisIdQuery(id), "AB12")
          .success
          .value
          .setOrException(SubcontractorNamePage(id), subcontractorName)
          .setOrException(IndividualContactMethodOptionsPage(id), options)

      "must return OK with the flowId submit action when Phone is selected for the tab" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(Set(ContactMethodOptions.Phone)))).build()

        running(application) {
          val request = FakeRequest(GET, routeWithId)
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[IndividualPhoneNumberView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form, NormalMode, name, submitWithId)(
            request,
            messages(application)
          ).toString
        }
      }

      "must redirect to the tab's contact options page when Phone is not selected" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(Set(ContactMethodOptions.Email)))).build()

        running(application) {
          val result = route(application, FakeRequest(GET, routeWithId)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.add.routes.IndividualContactMethodOptionsController
            .onPageLoadWithId(flowId, NormalMode)
            .url
        }
      }

      "must save under the tab and redirect to the tab's mobile page when Mobile is also selected" in {
        val mockSessionRepository = mock[SessionRepository]
        val captor                = org.mockito.ArgumentCaptor.forClass(classOf[UserAnswers])
        when(mockSessionRepository.set(captor.capture())) thenReturn Future.successful(true)

        val application =
          applicationBuilder(userAnswers = Some(uaForTab(Set(ContactMethodOptions.Phone, ContactMethodOptions.Mobile))))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", "0123456789"))
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.add.routes.IndividualMobileNumberController
            .onPageLoadWithId(flowId, NormalMode)
            .url
          captor.getValue.get(IndividualPhoneNumberPage(id)) mustBe Some("0123456789")
          captor.getValue.get(IndividualPhoneNumberPage) mustBe None
        }
      }

      "must return a Bad Request with the flowId submit action when invalid data is submitted" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(Set(ContactMethodOptions.Phone)))).build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", ""))
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[IndividualPhoneNumberView]

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) mustEqual view(form.bind(Map("value" -> "")), NormalMode, name, submitWithId)(
            request,
            messages(application)
          ).toString
        }
      }

      "must redirect to Journey Recovery on POST when Phone is not selected for the tab" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(Set(ContactMethodOptions.Email)))).build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", "0123456789"))
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }
  }
}
