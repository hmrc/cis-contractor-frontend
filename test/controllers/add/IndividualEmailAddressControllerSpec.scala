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
import forms.add.IndividualEmailAddressFormProvider
import models.contact.ContactMethodOptions
import models.add.SubcontractorName
import models.finalvalidation.FinalValidationChangeTarget
import models.{FinalValidationMode, NormalMode, UserAnswers}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import pages.add.{IndividualContactMethodOptionsPage, IndividualEmailAddressPage, SubcontractorNamePage}
import pages.finalvalidation.FinalValidationChangeTargetPage
import play.api.data.Form
import play.api.inject.bind
import play.api.mvc.Call
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.add.IndividualEmailAddressView

import scala.concurrent.Future

class IndividualEmailAddressControllerSpec extends SpecBase with WithFakeCisTaxpayer with MockitoSugar {

  def onwardRoute: Call = Call("GET", "/foo")

  val formProvider       = new IndividualEmailAddressFormProvider()
  val form: Form[String] = formProvider()

  lazy val individualEmailAddressRoute: String =
    controllers.add.routes.IndividualEmailAddressController.onPageLoad(NormalMode).url

  lazy val individualEmailAddressFinalValidationRoute: String =
    controllers.add.routes.IndividualEmailAddressController.onPageLoad(FinalValidationMode).url

  private val subContractorName = SubcontractorName("John", Some("Paul"), "Smith")

  private val name = "John Smith"

  private val mode = NormalMode

  private def uaWithName: UserAnswers =
    emptyUserAnswers.set(SubcontractorNamePage, subContractorName).success.value

  private def uaWithoutName: UserAnswers =
    emptyUserAnswers.set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email)).success.value

  private def uaWithNameAndEmailChoice: UserAnswers =
    uaWithName
      .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email))
      .success
      .value

  private def uaWithNameAndFinalValidationEmailTarget: UserAnswers =
    uaWithName
      .set(FinalValidationChangeTargetPage, FinalValidationChangeTarget.EmailAddress)
      .success
      .value

  "IndividualEmailAddress Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(uaWithNameAndEmailChoice)).build()

      running(application) {
        val request = FakeRequest(GET, individualEmailAddressRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[IndividualEmailAddressView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form,
          NormalMode,
          name,
          controllers.add.routes.IndividualEmailAddressController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val userAnswers =
        uaWithNameAndEmailChoice
          .set(IndividualEmailAddressPage, "abc@test.com")
          .success
          .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, individualEmailAddressRoute)

        val view = application.injector.instanceOf[IndividualEmailAddressView]

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form.fill("abc@test.com"),
          NormalMode,
          name,
          controllers.add.routes.IndividualEmailAddressController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to Journey Recovery for a GET when subcontractor name is none" in {

      val application = applicationBuilder(userAnswers = Some(uaWithoutName)).build()

      running(application) {
        val request = FakeRequest(GET, individualEmailAddressRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to contact method option page for a GET when Email is not selected" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request = FakeRequest(GET, individualEmailAddressRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.IndividualContactMethodOptionsController
          .onPageLoad(mode)
          .url
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val userAnswers = uaWithName
        .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email))
        .success
        .value

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, individualEmailAddressRoute)
            .withFormUrlEncodedBody(("value", "abc@xyz.com"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.UniqueTaxpayerReferenceYesNoController
          .onPageLoad(NormalMode)
          .url
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application = applicationBuilder(userAnswers = Some(uaWithNameAndEmailChoice)).build()

      running(application) {
        val request =
          FakeRequest(POST, individualEmailAddressRoute)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))

        val view = application.injector.instanceOf[IndividualEmailAddressView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(
          boundForm,
          NormalMode,
          name,
          controllers.add.routes.IndividualEmailAddressController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to contact method option page when contact choice is missing" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request = FakeRequest(GET, individualEmailAddressRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.IndividualContactMethodOptionsController
          .onPageLoad(mode)
          .url
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, individualEmailAddressRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(POST, individualEmailAddressRoute)
            .withFormUrlEncodedBody(("value", "abc@xyz.com"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to JourneyRecovery if SubcontractorName is missing for a GET" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, individualEmailAddressRoute)
        val result  = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to JourneyRecovery if SubcontractorName is missing for a POST" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, individualEmailAddressRoute)
            .withFormUrlEncodedBody(("value", "abc@xyz.com"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must return OK for a GET in FinalValidationMode when Email contact choice is missing" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request = FakeRequest(GET, individualEmailAddressFinalValidationRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[IndividualEmailAddressView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form,
          FinalValidationMode,
          name,
          controllers.add.routes.IndividualEmailAddressController.onSubmit(FinalValidationMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must submit successfully in FinalValidationMode when Email contact choice is missing" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(uaWithNameAndFinalValidationEmailTarget))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, individualEmailAddressFinalValidationRoute)
            .withFormUrlEncodedBody(("value", "abc@xyz.com"))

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
        controllers.add.routes.IndividualEmailAddressController.onPageLoadWithId(flowId, NormalMode).url
      lazy val submitWithId = controllers.add.routes.IndividualEmailAddressController.onSubmitWithId(flowId, NormalMode)

      def uaForTab(options: Set[ContactMethodOptions]): UserAnswers =
        emptyUserAnswers
          .set(queries.CisIdQuery(id), "AB12")
          .success
          .value
          .setOrException(SubcontractorNamePage(id), subContractorName)
          .setOrException(IndividualContactMethodOptionsPage(id), options)

      "must return OK with the flowId submit action when Email is selected for the tab" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(Set(ContactMethodOptions.Email)))).build()

        running(application) {
          val request = FakeRequest(GET, routeWithId)
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[IndividualEmailAddressView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(form, NormalMode, name, submitWithId)(
            request,
            messages(application)
          ).toString
        }
      }

      "must redirect to the tab's contact options page when Email is not selected" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(Set(ContactMethodOptions.Phone)))).build()

        running(application) {
          val result = route(application, FakeRequest(GET, routeWithId)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.add.routes.IndividualContactMethodOptionsController
            .onPageLoadWithId(flowId, NormalMode)
            .url
        }
      }

      "must save under the tab and redirect to the tab's UTR question when Email is the only method" in {
        val mockSessionRepository = mock[SessionRepository]
        val captor                = org.mockito.ArgumentCaptor.forClass(classOf[UserAnswers])
        when(mockSessionRepository.set(captor.capture())) thenReturn Future.successful(true)

        val application =
          applicationBuilder(userAnswers = Some(uaForTab(Set(ContactMethodOptions.Email))))
            .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
            .build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", "abc@test.com"))
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.add.routes.UniqueTaxpayerReferenceYesNoController
            .onPageLoadWithId(flowId, NormalMode)
            .url
          captor.getValue.get(IndividualEmailAddressPage(id)) mustBe Some("abc@test.com")
          captor.getValue.get(IndividualEmailAddressPage) mustBe None
        }
      }

      "must return a Bad Request with the flowId submit action when invalid data is submitted" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(Set(ContactMethodOptions.Email)))).build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", ""))
          val result  = route(application, request).value
          val view    = application.injector.instanceOf[IndividualEmailAddressView]

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) mustEqual view(form.bind(Map("value" -> "")), NormalMode, name, submitWithId)(
            request,
            messages(application)
          ).toString
        }
      }

      "must redirect to Journey Recovery on POST when Email is not selected for the tab" in {
        val application = applicationBuilder(userAnswers = Some(uaForTab(Set(ContactMethodOptions.Phone)))).build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", "abc@test.com"))
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }
  }
}
