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

package controllers.add.partnership

import base.{SpecBase, WithFakeCisTaxpayer}
import controllers.routes
import forms.add.partnership.PartnershipUtrFormProvider
import models.JourneyNamespace.AddSubcontractor
import models.{AmendMode, CheckMode, FinalValidationMode, NormalMode, UserAnswers}
import models.finalvalidation.FinalValidationChangeTarget
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, verifyNoInteractions, verifyNoMoreInteractions, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.add.partnership.{PartnershipHasUtrYesNoPage, PartnershipNamePage, PartnershipUniqueTaxpayerReferencePage}
import queries.CisIdQuery
import pages.amend.ShowVerificationDetailsPage
import pages.finalvalidation.{FinalValidationBaseUtrPage, FinalValidationChangeTargetPage}
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.SubcontractorService
import uk.gov.hmrc.http.HeaderCarrier
import views.html.add.partnership.PartnershipUniqueTaxpayerReferenceView

import scala.concurrent.Future

class PartnershipUniqueTaxpayerReferenceControllerSpec extends SpecBase with WithFakeCisTaxpayer with MockitoSugar {

  private val formProvider = new PartnershipUtrFormProvider()
  private val form         = formProvider()

  private val partnershipName = "Some Partners LLP"

  private def uaWithName: UserAnswers =
    emptyUserAnswers.set(PartnershipNamePage, partnershipName).success.value

  lazy private val partnershipUniqueTaxpayerReferenceRoute =
    controllers.add.partnership.routes.PartnershipUniqueTaxpayerReferenceController.onPageLoad(NormalMode).url

  lazy private val partnershipUniqueTaxpayerReferenceRouteAmend =
    controllers.add.partnership.routes.PartnershipUniqueTaxpayerReferenceController.onPageLoad(AmendMode).url

  private lazy val partnershipAmendCYA =
    controllers.amend.partnership.routes.AmendPartnershipCheckYourAnswersController.onPageLoad().url

  lazy private val partnershipUniqueTaxpayerReferenceRouteFinalValidation =
    controllers.add.partnership.routes.PartnershipUniqueTaxpayerReferenceController
      .onPageLoad(FinalValidationMode)
      .url

  "PartnershipUniqueTaxpayerReferenceControllerSpec Controller" - {

    "must return OK and the correct view for a GET" in {
      val userAnswers =
        UserAnswers(userAnswersId)
          .set(PartnershipNamePage, partnershipName)
          .success
          .value
          .set(PartnershipHasUtrYesNoPage, true)
          .success
          .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, partnershipUniqueTaxpayerReferenceRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[PartnershipUniqueTaxpayerReferenceView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form,
          NormalMode,
          partnershipName,
          controllers.add.partnership.routes.PartnershipUniqueTaxpayerReferenceController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val userAnswers = UserAnswers(userAnswersId)
        .set(PartnershipUniqueTaxpayerReferencePage, "answer")
        .flatMap(_.set(PartnershipNamePage, partnershipName))
        .success
        .value
        .set(PartnershipHasUtrYesNoPage, true)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, partnershipUniqueTaxpayerReferenceRoute)

        val view = application.injector.instanceOf[PartnershipUniqueTaxpayerReferenceView]

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form.fill("answer"),
          NormalMode,
          partnershipName,
          controllers.add.partnership.routes.PartnershipUniqueTaxpayerReferenceController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to yesOrNo page when yesorno page has No for a GET" in {

      val application =
        applicationBuilder(userAnswers = Some(uaWithName.set(PartnershipHasUtrYesNoPage, false).success.value)).build()

      running(application) {
        val request = FakeRequest(GET, partnershipUniqueTaxpayerReferenceRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.add.partnership.routes.PartnershipHasUtrYesNoController
          .onPageLoad(NormalMode)
          .url

      }
    }

    "must redirect to journey recovery page when none for yesorno page for a GET" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request = FakeRequest(GET, partnershipUniqueTaxpayerReferenceRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url

      }
    }

    "must bind the form and redirect to PartnershipNominatedPartnerNameController Page on POST when valid UTR is submitted" in {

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
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRoute)
            .withFormUrlEncodedBody(("value", validValue))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual
          controllers.add.partnership.routes.PartnershipNominatedPartnerNameController
            .onPageLoad(NormalMode)
            .url
      }

      verify(mockSubcontractorService).isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier])
      verifyNoMoreInteractions(mockSubcontractorService)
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
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRoute)
            .withFormUrlEncodedBody(
              ("value", duplicatedUTR)
            )

        val boundForm = form
          .bind(
            Map(
              ("value", duplicatedUTR)
            )
          )

        val formWithDuplicateError =
          boundForm.withError("value", "partnershipUniqueTaxpayerReference.error.duplicate")

        val view = application.injector.instanceOf[PartnershipUniqueTaxpayerReferenceView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(
          formWithDuplicateError,
          NormalMode,
          partnershipName,
          controllers.add.partnership.routes.PartnershipUniqueTaxpayerReferenceController.onSubmit(NormalMode)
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
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRoute)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))

        val view = application.injector.instanceOf[PartnershipUniqueTaxpayerReferenceView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(
          boundForm,
          NormalMode,
          partnershipName,
          controllers.add.partnership.routes.PartnershipUniqueTaxpayerReferenceController.onSubmit(NormalMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must bind the form and redirect to JourneyRecovery Page on POST when valid UTR is submitted in AmendMode" in {

      val validValue = "5860920998"
      val prevValue  = "5860920997"

      val uaWithNameForAmend: UserAnswers =
        uaWithName.set(PartnershipUniqueTaxpayerReferencePage, prevValue).success.value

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
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRouteAmend)
            .withFormUrlEncodedBody(("value", validValue))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual partnershipAmendCYA
      }

      verify(mockSubcontractorService).isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier])
      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "must bind the form and redirect to JourneyRecovery Page on POST when valid UTR is submitted but is same as previous value in AmendMode" in {

      val validValue = "5860920998"
      val prevValue  = "5860920998"

      val uaWithNameForAmend: UserAnswers =
        uaWithName.set(PartnershipUniqueTaxpayerReferencePage, prevValue).success.value

      val application =
        applicationBuilder(userAnswers = Some(uaWithNameForAmend))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRouteAmend)
            .withFormUrlEncodedBody(("value", validValue))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual partnershipAmendCYA
      }
    }

    "must return a Bad Request and show duplicate error when when utr already exists in Amend journey" in {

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
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRouteAmend)
            .withFormUrlEncodedBody(
              ("value", duplicatedUTR)
            )

        val boundForm = form
          .bind(
            Map(
              ("value", duplicatedUTR)
            )
          )

        val formWithDuplicateError =
          boundForm.withError("value", "partnershipUniqueTaxpayerReference.error.duplicate")

        val view = application.injector.instanceOf[PartnershipUniqueTaxpayerReferenceView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(
          formWithDuplicateError,
          AmendMode,
          partnershipName,
          controllers.add.partnership.routes.PartnershipUniqueTaxpayerReferenceController.onSubmit(AmendMode)
        )(
          request,
          messages(application)
        ).toString
      }

      verify(mockSubcontractorService).isDuplicateUTR(any[UserAnswers], any[String])(any[HeaderCarrier])
      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "must return a Bad Request and errors when invalid data is submitted for Amend journey" in {

      val application = applicationBuilder(userAnswers = Some(uaWithName)).build()

      running(application) {
        val request =
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRouteAmend)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))

        val view = application.injector.instanceOf[PartnershipUniqueTaxpayerReferenceView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(
          boundForm,
          AmendMode,
          partnershipName,
          controllers.add.partnership.routes.PartnershipUniqueTaxpayerReferenceController.onSubmit(AmendMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, partnershipUniqueTaxpayerReferenceRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRoute)
            .withFormUrlEncodedBody(("value", "answer"))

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
        val request = FakeRequest(GET, partnershipUniqueTaxpayerReferenceRoute)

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
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRoute)
            .withFormUrlEncodedBody(("value", "7777777777"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must return OK and the correct view for a GET when subcontractor is unverified in amend mode" in {

      val userAnswers =
        uaWithName
          .set(ShowVerificationDetailsPage, false)
          .success
          .value
          .set(PartnershipHasUtrYesNoPage, true)
          .success
          .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, partnershipUniqueTaxpayerReferenceRouteAmend)

        val result = route(application, request).value

        val view = application.injector.instanceOf[PartnershipUniqueTaxpayerReferenceView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(
          form,
          AmendMode,
          partnershipName,
          controllers.add.partnership.routes.PartnershipUniqueTaxpayerReferenceController.onSubmit(AmendMode)
        )(
          request,
          messages(application)
        ).toString
      }
    }

    "must redirect to the AmendPartnershipCheckYourAnswers page when valid data is submitted when subcontractor is unverified in amend mode" in {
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
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRouteAmend)
            .withFormUrlEncodedBody(("value", "7777777777"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(
          result
        ).value mustEqual controllers.amend.partnership.routes.AmendPartnershipCheckYourAnswersController
          .onPageLoad()
          .url
      }
    }

    "must save and continue without duplicate validation when UTR is the same as the previous value in FinalValidationMode" in {

      val validValue = "5860920998"

      val userAnswers =
        uaWithName
          .set(PartnershipUniqueTaxpayerReferencePage, validValue)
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
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRouteFinalValidation)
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
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRouteFinalValidation)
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
          .set(
            PartnershipUniqueTaxpayerReferencePage,
            "5860920997"
          )
          .success
          .value
          .set(
            FinalValidationBaseUtrPage,
            "5860920996"
          )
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
          FakeRequest(POST, partnershipUniqueTaxpayerReferenceRouteFinalValidation)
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

    "must redirect to the yes or no page when that answer is No for a GET with id" in {
      val uuid    = java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
      val id      = uuid.toString
      val answers = emptyUserAnswers
        .set(CisIdQuery(id, AddSubcontractor), "AB12")
        .success
        .value
        .set(PartnershipNamePage(id, AddSubcontractor), partnershipName)
        .success
        .value
        .set(PartnershipHasUtrYesNoPage(id, AddSubcontractor), false)
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(answers)).build()

      running(application) {
        val request = FakeRequest(
          GET,
          controllers.add.partnership.routes.PartnershipUniqueTaxpayerReferenceController
            .onPageLoadWithId(uuid, CheckMode)
            .url
        )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.add.partnership.routes.PartnershipHasUtrYesNoController
            .onPageLoadWithId(uuid, CheckMode)
            .url
      }
    }
  }
}
