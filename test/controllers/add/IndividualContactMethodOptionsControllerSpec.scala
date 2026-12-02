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
import forms.add.IndividualContactMethodOptionsFormProvider
import models.add.{IndividualContactMethodOptions, SubcontractorName}
import models.contact.ContactMethodOptions
import models.{CheckMode, NormalMode, UserAnswers}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import pages.add.{AddIndividualContactMethodsYesNoPage, IndividualContactMethodOptionsPage, IndividualEmailAddressPage, IndividualPhoneNumberPage, SubcontractorNamePage}
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.add.IndividualContactMethodOptionsView

import scala.concurrent.Future

class IndividualContactMethodOptionsControllerSpec extends SpecBase with WithFakeCisTaxpayer with MockitoSugar {

  private lazy val individualContactMethodOptionsRoute =
    controllers.add.routes.IndividualContactMethodOptionsController.onPageLoad(NormalMode).url

  private val formProvider = new IndividualContactMethodOptionsFormProvider()
  private val form         = formProvider()

  private val subcontractName = SubcontractorName("John", Some("Paul"), "Smith")

  private val name = "John Smith"

  private def uaWithName: UserAnswers =
    emptyUserAnswers
      .set(SubcontractorNamePage, subcontractName)
      .success
      .value
      .set(AddIndividualContactMethodsYesNoPage, true)
      .success
      .value

  "IndividualContactMethodOptions Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request = FakeRequest(GET, individualContactMethodOptionsRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[IndividualContactMethodOptionsView]

        status(result) mustEqual OK

        contentAsString(result) mustEqual view(
          form,
          NormalMode,
          name,
          controllers.add.routes.IndividualContactMethodOptionsController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to yesOrNo page when yesorno page has No for a GET" in {

      val application = applicationBuilder(userAnswers =
        Some(uaWithName.set(AddIndividualContactMethodsYesNoPage, false).success.value)
      ).build()

      running(application) {
        val request = FakeRequest(GET, individualContactMethodOptionsRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.add.routes.AddIndividualContactMethodsYesNoController
          .onPageLoad(NormalMode)
          .url

      }
    }

    "must redirect to journey recovery page when none for yesorno page for a GET" in {

      val application = applicationBuilder(userAnswers =
        Some(emptyUserAnswers.set(SubcontractorNamePage, subcontractName).success.value)
      ).build()

      running(application) {
        val request = FakeRequest(GET, individualContactMethodOptionsRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url

      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val userAnswers =
        uaWithName.set(IndividualContactMethodOptionsPage, IndividualContactMethodOptions.values.toSet).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, individualContactMethodOptionsRoute)

        val view = application.injector.instanceOf[IndividualContactMethodOptionsView]

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form.fill(IndividualContactMethodOptions.values.toSet),
          NormalMode,
          name,
          controllers.add.routes.IndividualContactMethodOptionsController.onSubmit(NormalMode)
        )(request, messages(application)).toString
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(uaWithName))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, individualContactMethodOptionsRoute)
            .withFormUrlEncodedBody(("value[0]", IndividualContactMethodOptions.values.head.toString))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.IndividualEmailAddressController
          .onPageLoad(NormalMode)
          .url
      }
    }

    "must return a Bad Request and errors when invalid data is submitted (name present)" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request =
          FakeRequest(POST, individualContactMethodOptionsRoute)
            .withFormUrlEncodedBody(("value", "invalid value"))

        val boundForm = form.bind(Map("value" -> "invalid value"))

        val view = application.injector.instanceOf[IndividualContactMethodOptionsView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(
          boundForm,
          NormalMode,
          name,
          controllers.add.routes.IndividualContactMethodOptionsController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, individualContactMethodOptionsRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(POST, individualContactMethodOptionsRoute)
            .withFormUrlEncodedBody(("value[0]", IndividualContactMethodOptions.values.head.toString))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to CYA in CheckMode when all selected contact methods already have answers" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val userAnswers = uaWithName
        .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email, ContactMethodOptions.Phone))
        .success
        .value
        .set(IndividualEmailAddressPage, "test@example.com")
        .success
        .value
        .set(IndividualPhoneNumberPage, "01234567890")
        .success
        .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, controllers.add.routes.IndividualContactMethodOptionsController.onPageLoad(CheckMode).url)
            .withFormUrlEncodedBody(
              ("value[0]", ContactMethodOptions.Email.toString),
              ("value[1]", ContactMethodOptions.Phone.toString)
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.CheckYourAnswersController
          .onPageLoad()
          .url
      }
    }

    "must redirect to the first missing contact method page in CheckMode when the first selected method has no answer" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val userAnswers = uaWithName
        .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email, ContactMethodOptions.Phone))
        .success
        .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, controllers.add.routes.IndividualContactMethodOptionsController.onPageLoad(CheckMode).url)
            .withFormUrlEncodedBody(
              ("value[0]", ContactMethodOptions.Email.toString),
              ("value[1]", ContactMethodOptions.Phone.toString)
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.IndividualEmailAddressController
          .onPageLoad(CheckMode)
          .url
      }
    }

    "must redirect to the next missing contact method page in CheckMode when the first method is answered but a later one is not" in {

      val mockSessionRepository = mock[SessionRepository]
      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val userAnswers = uaWithName
        .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email, ContactMethodOptions.Mobile))
        .success
        .value
        .set(IndividualEmailAddressPage, "test@example.com")
        .success
        .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, controllers.add.routes.IndividualContactMethodOptionsController.onPageLoad(CheckMode).url)
            .withFormUrlEncodedBody(
              ("value[0]", ContactMethodOptions.Email.toString),
              ("value[1]", ContactMethodOptions.Mobile.toString)
            )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.IndividualMobileNumberController
          .onPageLoad(CheckMode)
          .url
      }
    }

    "must return a Bad Request and errors when no value is submitted" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request =
          FakeRequest(POST, individualContactMethodOptionsRoute)
            .withFormUrlEncodedBody()

        val form      = new IndividualContactMethodOptionsFormProvider()()
        val boundForm = form.bind(Map.empty)

        val view = application.injector.instanceOf[IndividualContactMethodOptionsView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(
          boundForm,
          NormalMode,
          name,
          controllers.add.routes.IndividualContactMethodOptionsController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString

        contentAsString(result) must include(messages(application)("individualContactMethodOptions.error.required"))
      }
    }

    "must redirect to Journey Recovery for a GET when subcontractor name is missing (userAnswers present)" in {

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, individualContactMethodOptionsRoute)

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
          FakeRequest(POST, individualContactMethodOptionsRoute)
            .withFormUrlEncodedBody("value" -> "true")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "when using multi-tab journey" - {

      val flowId            = java.util.UUID.randomUUID()
      val id                = flowId.toString
      lazy val routeWithId  =
        controllers.add.routes.IndividualContactMethodOptionsController.onPageLoadWithId(flowId, NormalMode).url
      lazy val submitWithId =
        controllers.add.routes.IndividualContactMethodOptionsController.onSubmitWithId(flowId, NormalMode)

      def uaForTab(addContactDetails: Boolean): UserAnswers =
        emptyUserAnswers
          .set(queries.CisIdQuery(id), "AB12")
          .success
          .value
          .setOrException(SubcontractorNamePage(id), subcontractName)
          .setOrException(AddIndividualContactMethodsYesNoPage(id), addContactDetails)

      "must return OK with the flowId submit action when the tab chose to add contact details" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(addContactDetails = true))).build()

        running(application) {
          val request = FakeRequest(GET, routeWithId)
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[IndividualContactMethodOptionsView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form, NormalMode, name, submitWithId)(
            request,
            messages(application)
          ).toString
        }
      }

      "must redirect to the tab's add contact details question when the tab chose not to add contact details" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(addContactDetails = false))).build()

        running(application) {
          val result = route(application, FakeRequest(GET, routeWithId)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.add.routes.AddIndividualContactMethodsYesNoController
            .onPageLoadWithId(flowId, NormalMode)
            .url
        }
      }

      "must save under the tab and redirect to the tab's first selected contact page" in {
        val mockSessionRepository = mock[SessionRepository]
        val captor                = org.mockito.ArgumentCaptor.forClass(classOf[UserAnswers])
        when(mockSessionRepository.set(captor.capture())) thenReturn Future.successful(true)

        val application =
          applicationBuilder(userAnswers = Some(uaForTab(addContactDetails = true)))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request =
            FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(
              ("value[0]", ContactMethodOptions.Phone.toString),
              ("value[1]", ContactMethodOptions.Mobile.toString)
            )
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.add.routes.IndividualPhoneNumberController
            .onPageLoadWithId(flowId, NormalMode)
            .url
          captor.getValue.get(IndividualContactMethodOptionsPage(id)) mustBe Some(
            Set(ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
          )
          captor.getValue.get(IndividualContactMethodOptionsPage) mustBe None
        }
      }

      "must return a Bad Request with the flowId submit action when invalid data is submitted" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(addContactDetails = true))).build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", "invalid value"))
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[IndividualContactMethodOptionsView]

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) mustEqual view(
            form.bind(Map("value" -> "invalid value")),
            NormalMode,
            name,
            submitWithId
          )(request, messages(application)).toString
        }
      }

      "must redirect to the tab's add contact details question on POST when the tab chose not to add contact details" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(addContactDetails = false))).build()

        running(application) {
          val request =
            FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(
              ("value[0]", ContactMethodOptions.Email.toString)
            )
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.add.routes.AddIndividualContactMethodsYesNoController
            .onPageLoadWithId(flowId, NormalMode)
            .url
        }
      }
    }
  }
}
