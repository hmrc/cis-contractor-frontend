/*
 * Copyright 2025 HM Revenue & Customs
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
import forms.add.UtrFormProvider
import models.add.SubcontractorName
import models.{AmendMode, FinalValidationMode, NormalMode, UserAnswers}
import models.finalvalidation.FinalValidationChangeTarget
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, verifyNoInteractions, verifyNoMoreInteractions, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.add.{SubcontractorNamePage, SubcontractorsUniqueTaxpayerReferencePage, UniqueTaxpayerReferenceYesNoPage}
import pages.amend.ShowVerificationDetailsPage
import pages.finalvalidation.{FinalValidationBaseUtrPage, FinalValidationChangeTargetPage}
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.SubcontractorService
import uk.gov.hmrc.http.HeaderCarrier
import views.html.add.SubcontractorsUniqueTaxpayerReferenceView

import scala.concurrent.Future

class SubcontractorsUniqueTaxpayerReferenceControllerSpec extends SpecBase with WithFakeCisTaxpayer with MockitoSugar {

  private val formProvider      = new UtrFormProvider()
  private val form              = formProvider()
  private lazy val submitAction =
    controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onSubmit(NormalMode)

  lazy private val subcontractorsUniqueTaxpayerReferenceRoute                =
    controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onPageLoad(NormalMode).url
  lazy private val subcontractorsUniqueTaxpayerReferenceRouteAmend           =
    controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onPageLoad(AmendMode).url
  lazy private val subcontractorsUniqueTaxpayerReferenceRouteFinalValidation =
    controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onPageLoad(FinalValidationMode).url

  private val subcontractorName = SubcontractorName("John", Some("Paul"), "Smith")

  private val name = "John Smith"

  private def uaWithName: UserAnswers =
    emptyUserAnswers
      .set(SubcontractorNamePage, subcontractorName)
      .success
      .value
      .set(UniqueTaxpayerReferenceYesNoPage, true)
      .success
      .value

  "SubcontractorsUniqueTaxpayerReference Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request = FakeRequest(GET, subcontractorsUniqueTaxpayerReferenceRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[SubcontractorsUniqueTaxpayerReferenceView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form, NormalMode, name, submitAction)(
          request,
          messages(application)
        ).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val userAnswers = uaWithName.set(SubcontractorsUniqueTaxpayerReferencePage, "answer").success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, subcontractorsUniqueTaxpayerReferenceRoute)

        val view = application.injector.instanceOf[SubcontractorsUniqueTaxpayerReferenceView]

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(form.fill("answer"), NormalMode, name, submitAction)(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to yesOrNo page when yesorno page has No for a GET" in {

      val application = applicationBuilder(userAnswers =
        Some(uaWithName.set(UniqueTaxpayerReferenceYesNoPage, false).success.value)
      ).build()

      running(application) {
        val request = FakeRequest(GET, subcontractorsUniqueTaxpayerReferenceRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.add.routes.UniqueTaxpayerReferenceYesNoController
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
        val request = FakeRequest(GET, subcontractorsUniqueTaxpayerReferenceRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url

      }
    }

    "must bind the form and redirect to NationalInsuranceNumberYesNo Page on POST when valid UTR is submitted" in {

      val validValue = "5860920998"

      val mockSubcontractorService = mock[SubcontractorService]

      when(mockSubcontractorService.isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier]))
        .thenReturn(Future.successful(false))

      val application =
        applicationBuilder(userAnswers = Some(uaWithName))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRoute)
            .withFormUrlEncodedBody(("value", validValue))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.add.routes.NationalInsuranceNumberYesNoController
          .onPageLoad(NormalMode)
          .url
      }
      verify(mockSubcontractorService).isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier])
      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "must bind the form and redirect to amend cya Page on POST when valid UTR is submitted for Amend journey" in {

      val validValue = "5860920998"
      val prevValue  = "5860920997"

      val uaWithNameForAmend: UserAnswers =
        uaWithName.set(SubcontractorsUniqueTaxpayerReferencePage, prevValue).success.value

      val mockSubcontractorService = mock[SubcontractorService]

      when(mockSubcontractorService.isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier]))
        .thenReturn(Future.successful(false))

      val application =
        applicationBuilder(userAnswers = Some(uaWithNameForAmend))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRouteAmend)
            .withFormUrlEncodedBody(("value", validValue))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.amend.routes.AmendIndividualCheckYourAnswersController
          .onPageLoad()
          .url
      }
      verify(mockSubcontractorService).isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier])
      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "must bind the form and redirect to WorksReferenceNumberYesNo Page on POST when invalid UTR is submitted" in {

      val invalidValue = "1234567890"

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRoute)
            .withFormUrlEncodedBody(("value", invalidValue))

        val boundForm = form.bind(Map("value" -> invalidValue))

        val view = application.injector.instanceOf[SubcontractorsUniqueTaxpayerReferenceView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(boundForm, NormalMode, name, submitAction)(
          request,
          messages(application)
        ).toString
      }
    }

    "must return a Bad Request and show duplicate error when when utr already exists" in {

      val duplicatedUTR = "8888888888"

      val mockSubcontractorService = mock[SubcontractorService]

      when(mockSubcontractorService.isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier]))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(uaWithName))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRoute)
            .withFormUrlEncodedBody(("value", duplicatedUTR))

        val boundForm = form.bind(Map("value" -> duplicatedUTR))

        val formWithDuplicateError =
          boundForm.withError("value", "subcontractorsUniqueTaxpayerReference.error.duplicate")

        val view = application.injector.instanceOf[SubcontractorsUniqueTaxpayerReferenceView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(formWithDuplicateError, NormalMode, name, submitAction)(
          request,
          messages(application)
        ).toString
      }

      verify(mockSubcontractorService).isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier])
      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "must return a Bad Request and show duplicate error when when utr already exists for Amend journey" in {

      val duplicatedUTR = "8888888888"

      val mockSubcontractorService = mock[SubcontractorService]

      when(mockSubcontractorService.isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier]))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(uaWithName))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRouteAmend)
            .withFormUrlEncodedBody(("value", duplicatedUTR))

        val boundForm = form.bind(Map("value" -> duplicatedUTR))

        val formWithDuplicateError =
          boundForm.withError("value", "subcontractorsUniqueTaxpayerReference.error.duplicate")

        val view = application.injector.instanceOf[SubcontractorsUniqueTaxpayerReferenceView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(
          formWithDuplicateError,
          AmendMode,
          name,
          controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onSubmit(AmendMode)
        )(
          request,
          messages(application)
        ).toString
      }

      verify(mockSubcontractorService).isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier])
      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRoute)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))

        val view = application.injector.instanceOf[SubcontractorsUniqueTaxpayerReferenceView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(boundForm, NormalMode, name, submitAction)(
          request,
          messages(application)
        ).toString
      }
    }

    "must return a Bad Request and errors when invalid data is submitted for amend journey" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRouteAmend)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))

        val view = application.injector.instanceOf[SubcontractorsUniqueTaxpayerReferenceView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(
          boundForm,
          AmendMode,
          name,
          controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onSubmit(AmendMode)
        )(request, messages(application)).toString
      }
    }

    "must bind the form and redirect to amend cya Page on POST when valid UTR is submitted but is same as previous value in AmendMode" in {

      val validValue = "5860920998"
      val prevValue  = "5860920998"

      val uaWithNameForAmend: UserAnswers =
        uaWithName.set(SubcontractorsUniqueTaxpayerReferencePage, prevValue).success.value

      val application =
        applicationBuilder(userAnswers = Some(uaWithNameForAmend))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRouteAmend)
            .withFormUrlEncodedBody(("value", validValue))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.amend.routes.AmendIndividualCheckYourAnswersController
          .onPageLoad()
          .url
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, subcontractorsUniqueTaxpayerReferenceRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRoute)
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
        val request = FakeRequest(GET, subcontractorsUniqueTaxpayerReferenceRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST when subcontractor name is missing (userAnswers present)" in {

      val mockSubcontractorService = mock[SubcontractorService]

      when(mockSubcontractorService.isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier]))
        .thenReturn(Future.successful(false))

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers))
          .overrides(bind[SubcontractorService].toInstance(mockSubcontractorService))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRoute)
            .withFormUrlEncodedBody("value" -> "5860920998")

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a GET when subcontractor is verified" in {

      val userAnswers =
        uaWithName.set(ShowVerificationDetailsPage, true).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, subcontractorsUniqueTaxpayerReferenceRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a Post when subcontractor is verified" in {
      val userAnswers =
        uaWithName.set(ShowVerificationDetailsPage, true).success.value

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRoute)
            .withFormUrlEncodedBody(("value", "7777777777"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must return OK and the correct view for a GET when subcontractor is unverified in amend mode" in {

      val userAnswers =
        uaWithName.set(ShowVerificationDetailsPage, false).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, subcontractorsUniqueTaxpayerReferenceRouteAmend)

        val result = route(application, request).value

        val view = application.injector.instanceOf[SubcontractorsUniqueTaxpayerReferenceView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form,
          AmendMode,
          name,
          controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onSubmit(AmendMode)
        )(request, messages(application)).toString
      }
    }

    "must redirect to the AmendIndividualCheckYourAnswers page when valid data is submitted when subcontractor is unverified in amend mode" in {
      val userAnswers =
        uaWithName.set(ShowVerificationDetailsPage, false).success.value

      val mockSubcontractorService = mock[SubcontractorService]

      when(mockSubcontractorService.isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier]))
        .thenReturn(Future.successful(false))

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRouteAmend)
            .withFormUrlEncodedBody(("value", "7777777777"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.amend.routes.AmendIndividualCheckYourAnswersController
          .onPageLoad()
          .url
      }
    }

    "must save and continue without duplicate validation when UTR is the same as the previous value in FinalValidationMode" in {

      val validValue = "5860920998"

      val userAnswers =
        uaWithName
          .set(SubcontractorsUniqueTaxpayerReferencePage, validValue)
          .success
          .value
          .set(
            FinalValidationChangeTargetPage,
            FinalValidationChangeTarget.Utr
          )
          .success
          .value

      val mockSubcontractorService = mock[SubcontractorService]

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRouteFinalValidation)
            .withFormUrlEncodedBody(("value", validValue))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          controllers.finalvalidations.routes.FinalValidationCompleteController
            .onPageLoad()
            .url
      }

      verifyNoInteractions(mockSubcontractorService)
    }

    "must save and continue without duplicate validation when UTR is the same as the base value in FinalValidationMode" in {

      val validValue = "5860920998"

      val userAnswers =
        uaWithName
          .set(FinalValidationBaseUtrPage, validValue)
          .success
          .value
          .set(
            FinalValidationChangeTargetPage,
            FinalValidationChangeTarget.Utr
          )
          .success
          .value

      val mockSubcontractorService = mock[SubcontractorService]

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRouteFinalValidation)
            .withFormUrlEncodedBody(("value", validValue))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          controllers.finalvalidations.routes.FinalValidationCompleteController
            .onPageLoad()
            .url
      }

      verifyNoInteractions(mockSubcontractorService)
    }

    "must perform duplicate validation when UTR is different from the previous and base values in FinalValidationMode" in {

      val validValue = "5860920998"

      val userAnswers =
        uaWithName
          .set(SubcontractorsUniqueTaxpayerReferencePage, "5860920997")
          .success
          .value
          .set(FinalValidationBaseUtrPage, "5860920996")
          .success
          .value
          .set(
            FinalValidationChangeTargetPage,
            FinalValidationChangeTarget.Utr
          )
          .success
          .value

      val mockSubcontractorService = mock[SubcontractorService]

      when(
        mockSubcontractorService.isDuplicateUTR(
          any[UserAnswers],
          any[String]
        )(any[HeaderCarrier])
      ).thenReturn(Future.successful(false))

      val application =
        applicationBuilder(userAnswers = Some(userAnswers))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, subcontractorsUniqueTaxpayerReferenceRouteFinalValidation)
            .withFormUrlEncodedBody(("value", validValue))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          controllers.finalvalidations.routes.FinalValidationCompleteController
            .onPageLoad()
            .url
      }

      verify(mockSubcontractorService)
        .isDuplicateUTR(
          any[UserAnswers],
          any[String]
        )(any[HeaderCarrier])

      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "when using multi-tab journey" - {

      val flowId            = java.util.UUID.randomUUID()
      val id                = flowId.toString
      lazy val submitWithId =
        controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onSubmitWithId(flowId, NormalMode)
      val validValue        = "5860920998"

      val uaForTab: UserAnswers =
        emptyUserAnswers
          .set(queries.CisIdQuery(id), "AB12")
          .success
          .value
          .setOrException(SubcontractorNamePage(id), subcontractorName)
          .setOrException(UniqueTaxpayerReferenceYesNoPage(id), true)

      "must check duplicates for the tab, save under the tab and redirect to the tab's NINO question" in {
        val mockSubcontractorService = mock[SubcontractorService]
        val mockSessionRepository    = mock[SessionRepository]
        val captor                   = org.mockito.ArgumentCaptor.forClass(classOf[UserAnswers])

        when(mockSubcontractorService.isDuplicateUTR(any[UserAnswers], any[String], any[Option[String]])(any()))
          .thenReturn(Future.successful(false))
        when(mockSessionRepository.set(captor.capture())) thenReturn Future.successful(true)

        val application =
          applicationBuilder(userAnswers = Some(uaForTab))
            .overrides(
              bind[SubcontractorService].toInstance(mockSubcontractorService),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", validValue))
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.add.routes.NationalInsuranceNumberYesNoController
            .onPageLoadWithId(flowId, NormalMode)
            .url
          captor.getValue.get(SubcontractorsUniqueTaxpayerReferencePage(id)) mustBe Some(validValue)
          captor.getValue.get(SubcontractorsUniqueTaxpayerReferencePage) mustBe None
        }

        verify(mockSubcontractorService)
          .isDuplicateUTR(
            any[UserAnswers],
            org.mockito.ArgumentMatchers.eq(validValue),
            org.mockito.ArgumentMatchers.eq(Some(id))
          )(
            any[HeaderCarrier]
          )
      }

      "must return a Bad Request with the flowId submit action and not save when the UTR is a duplicate" in {
        val mockSubcontractorService = mock[SubcontractorService]
        val mockSessionRepository    = mock[SessionRepository]

        when(mockSubcontractorService.isDuplicateUTR(any[UserAnswers], any[String], any[Option[String]])(any()))
          .thenReturn(Future.successful(true))

        val application =
          applicationBuilder(userAnswers = Some(uaForTab))
            .overrides(
              bind[SubcontractorService].toInstance(mockSubcontractorService),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", validValue))
          val result  = route(application, request).value

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) must include(submitWithId.url)
        }

        verify(mockSessionRepository, org.mockito.Mockito.never()).set(any[UserAnswers])
      }

      lazy val tabUtrQuestion =
        controllers.add.routes.UniqueTaxpayerReferenceYesNoController.onPageLoadWithId(flowId, NormalMode)

      "must redirect to the tab's UTR question on GET when the tab answered No" in {
        val application =
          applicationBuilder(userAnswers = Some(uaForTab.setOrException(UniqueTaxpayerReferenceYesNoPage(id), false)))
            .build()

        running(application) {
          val request = FakeRequest(
            GET,
            controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController
              .onPageLoadWithId(flowId, NormalMode)
              .url
          )
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual tabUtrQuestion.url
        }
      }

      "must redirect to the tab's UTR question on POST without checking duplicates when the tab answered No" in {
        val mockSubcontractorService = mock[SubcontractorService]
        val mockSessionRepository    = mock[SessionRepository]

        val application =
          applicationBuilder(userAnswers = Some(uaForTab.setOrException(UniqueTaxpayerReferenceYesNoPage(id), false)))
            .overrides(
              bind[SubcontractorService].toInstance(mockSubcontractorService),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", validValue))
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual tabUtrQuestion.url
        }

        verifyNoMoreInteractions(mockSubcontractorService)
        verify(mockSessionRepository, org.mockito.Mockito.never()).set(any[UserAnswers])
      }

      "must redirect to Journey Recovery on POST when the tab has not answered the UTR question" in {
        val application =
          applicationBuilder(userAnswers = Some(uaForTab.remove(UniqueTaxpayerReferenceYesNoPage(id)).success.value))
            .build()

        running(application) {
          val request = FakeRequest(POST, submitWithId.url).withFormUrlEncodedBody(("value", validValue))
          val result  = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }
  }
}
