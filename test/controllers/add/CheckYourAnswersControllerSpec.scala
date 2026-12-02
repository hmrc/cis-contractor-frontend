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
import models.add.{IndividualNamesOptions, SubcontractorName}
import models.address.{Address, Country}
import models.contact.ContactMethodOptions
import models.{CheckMode, TypeOfSubcontractor, UserAnswers}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, verifyNoMoreInteractions, when}
import org.scalatestplus.mockito.MockitoSugar.mock
import pages.add.*
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.{AuditService, SubcontractorService}
import uk.gov.hmrc.http.HeaderCarrier
import play.api.libs.json.*

import scala.concurrent.Future

class CheckYourAnswersControllerSpec extends SpecBase with WithFakeCisTaxpayer {

  private def withStaleValue[A](
    ua: models.UserAnswers,
    page: pages.QuestionPage[A],
    value: A
  )(implicit w: Writes[A]): models.UserAnswers = {
    val put = page.path.json.put(Json.toJson(value))
    ua.data.transform(put) match {
      case JsSuccess(updated: JsObject, _) => ua.copy(data = updated)
      case _                               => ua
    }
  }

  private val minUa: UserAnswers =
    emptyUserAnswers
      .set(TypeOfSubcontractorPage, TypeOfSubcontractor.Individualorsoletrader)
      .success
      .value
      .set(IndividualNamesOptionsPage, Set(IndividualNamesOptions.TradingName))
      .success
      .value
      .set(TradingNameOfSubcontractorPage, "ABC Ltd")
      .success
      .value
      .set(SubAddressYesNoPage, false)
      .success
      .value
      .set(AddIndividualContactMethodsYesNoPage, false)
      .success
      .value
      .set(NationalInsuranceNumberYesNoPage, false)
      .success
      .value
      .set(UniqueTaxpayerReferenceYesNoPage, false)
      .success
      .value
      .set(WorksReferenceNumberYesNoPage, false)
      .success
      .value

  private lazy val CYARoute = controllers.add.routes.CheckYourAnswersController.onPageLoad().url

  private val flowId = java.util.UUID.randomUUID()
  private val id     = flowId.toString

  private lazy val cyaWithIdRoute = controllers.add.routes.CheckYourAnswersController.onPageLoadWithId(flowId).url

  private val minUaWithId: UserAnswers =
    emptyUserAnswers
      .set(queries.CisIdQuery(id), "AB12")
      .success
      .value
      .setOrException(TypeOfSubcontractorPage(id), TypeOfSubcontractor.Individualorsoletrader)
      .setOrException(IndividualNamesOptionsPage(id), Set(IndividualNamesOptions.TradingName))
      .setOrException(TradingNameOfSubcontractorPage(id), "Tab Two Ltd")
      .setOrException(SubAddressYesNoPage(id), false)
      .setOrException(AddIndividualContactMethodsYesNoPage(id), false)
      .setOrException(NationalInsuranceNumberYesNoPage(id), false)
      .setOrException(UniqueTaxpayerReferenceYesNoPage(id), true)
      .setOrException(SubcontractorsUniqueTaxpayerReferencePage(id), "1234567890")
      .setOrException(WorksReferenceNumberYesNoPage(id), false)

  "Check Your Answers Controller" - {

    "must return OK and the correct view for a GET when optionals are not present" in {

      val application = applicationBuilder(userAnswers = Some(minUa)).build()

      running(application) {
        val request =
          FakeRequest(GET, CYARoute)

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) must include("ABC Ltd")
      }
    }

    "must return OK and the correct view for a GET when all optionals are present" in {

      val address = Address(
        addressLine1 = "1 Test Street",
        addressLine2 = None,
        addressLine3 = Some("Test Town"),
        addressLine4 = None,
        postcode = Some("TE1 1ST"),
        country = Some(Country(Some("GB"), Some("United Kingdom")))
      )

      val name = SubcontractorName("John", Some("Paul"), "Smith")

      val ua =
        minUa
          .set(
            IndividualNamesOptionsPage,
            Set(IndividualNamesOptions.SubcontractorName, IndividualNamesOptions.TradingName)
          )
          .success
          .value
          .set(SubcontractorNamePage, name)
          .success
          .value
          .set(TradingNameOfSubcontractorPage, "ABC Ltd")
          .success
          .value
          .set(AddIndividualContactMethodsYesNoPage, true)
          .success
          .value
          .set(
            IndividualContactMethodOptionsPage,
            Set(ContactMethodOptions.Email, ContactMethodOptions.Phone, ContactMethodOptions.Mobile)
          )
          .success
          .value
          .set(IndividualEmailAddressPage, "one@two.three")
          .success
          .value
          .set(IndividualPhoneNumberPage, "11111111")
          .success
          .value
          .set(IndividualMobileNumberPage, "22222222")
          .success
          .value
          .set(SubAddressYesNoPage, true)
          .success
          .value
          .set(AddressOfSubcontractorPage, address)
          .success
          .value
          .set(UniqueTaxpayerReferenceYesNoPage, true)
          .success
          .value
          .set(SubcontractorsUniqueTaxpayerReferencePage, "1234567890")
          .success
          .value
          .set(NationalInsuranceNumberYesNoPage, true)
          .success
          .value
          .set(SubNationalInsuranceNumberPage, "AB123456C")
          .success
          .value
          .set(WorksReferenceNumberYesNoPage, true)
          .success
          .value
          .set(WorksReferenceNumberPage, "WRN-001")
          .success
          .value

      val application = applicationBuilder(userAnswers = Some(ua)).build()

      running(application) {
        val request =
          FakeRequest(GET, CYARoute)

        val result = route(application, request).value

        status(result) mustEqual OK

        val content = contentAsString(result)

        content must include("Type")
        content must include("Names")
        content must include("Trading name")
        content must include("Subcontractor name")
        content must include("Add subcontractor address?")
        content must include("Address")
        content must include("Methods of contact")
        content must include("Email address")
        content must include("Add UTR?")
        content must include("UTR")
        content must include("Add National Insurance number?")
        content must include("National Insurance number")
        content must include("Add works reference number?")
        content must include("Works reference number")

        content                 must include("John Paul Smith")
        content                 must include("ABC Ltd")
        contentAsString(result) must include("Phone number")
        contentAsString(result) must include("Mobile number")
        contentAsString(result) must include("one@two.three")
        contentAsString(result) must include("11111111")
        contentAsString(result) must include("22222222")
        content                 must include("1234567890")
        content                 must include("AB123456C")
        content                 must include("WRN-001")
        content                 must include("1 Test Street")

        content must include(controllers.add.routes.IndividualNamesOptionsController.onPageLoad(CheckMode).url)
        content must include(controllers.add.routes.SubAddressYesNoController.onPageLoad(CheckMode).url)
        content must include(controllers.add.routes.IndividualContactMethodOptionsController.onPageLoad(CheckMode).url)
        content must include(controllers.add.routes.UniqueTaxpayerReferenceYesNoController.onPageLoad(CheckMode).url)
        content must include(controllers.add.routes.NationalInsuranceNumberYesNoController.onPageLoad(CheckMode).url)
        content must include(controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoad(CheckMode).url)
      }
    }

    "must redirect to Journey Recovery for a GET if validation fails (incomplete / url hopped)" in {
      val invalidUa =
        emptyUserAnswers
          .set(TypeOfSubcontractorPage, TypeOfSubcontractor.Individualorsoletrader)
          .success
          .value

      val application = applicationBuilder(userAnswers = Some(invalidUa)).build()

      running(application) {
        val request =
          FakeRequest(GET, CYARoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {
      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(GET, CYARoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to SubcontractorAdded page and set submitted flag when valid data is submitted" in {
      val mockSubcontractorService = mock[SubcontractorService]
      val mockSessionRepository    = mock[SessionRepository]
      val mockAuditService         = mock[AuditService]

      when(mockSubcontractorService.createAndUpdateSubcontractor(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(()))

      when(mockSessionRepository.set(any[UserAnswers]))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(minUa))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService),
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[AuditService].toInstance(mockAuditService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, CYARoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.SubcontractorAddedController
          .individualSubcontractorAdded()
          .url
      }

      verify(mockSubcontractorService).createAndUpdateSubcontractor(any[UserAnswers])(any[HeaderCarrier])
      verify(mockSessionRepository).set(any[UserAnswers])
      verify(mockAuditService).addSubcontractorEvent(any[UserAnswers])(any[HeaderCarrier])
      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "must redirect to Journey Recovery and not resubmit when already submitted flag is set" in {
      val submittedUa =
        minUa
          .set(CheckYourAnswersSubmittedPage, true)
          .success
          .value

      val mockSubcontractorService = mock[SubcontractorService]
      val mockSessionRepository    = mock[SessionRepository]
      val mockAuditService         = mock[AuditService]

      val application =
        applicationBuilder(userAnswers = Some(submittedUa))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService),
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[AuditService].toInstance(mockAuditService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, CYARoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }

      verify(mockSubcontractorService, never()).createAndUpdateSubcontractor(any[UserAnswers])(any[HeaderCarrier])
      verify(mockSessionRepository, never()).set(any[UserAnswers])
      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "must redirect to Journey Recovery when service call fails (recover block) and not set submitted flag" in {
      val mockSubcontractorService = mock[SubcontractorService]
      val mockSessionRepository    = mock[SessionRepository]
      val mockAuditService         = mock[AuditService]

      when(mockSubcontractorService.createAndUpdateSubcontractor(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("boom")))

      val application =
        applicationBuilder(userAnswers = Some(minUa))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService),
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[AuditService].toInstance(mockAuditService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, CYARoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }

      verify(mockSubcontractorService).createAndUpdateSubcontractor(any[UserAnswers])(any[HeaderCarrier])
      verify(mockSessionRepository, never()).set(any[UserAnswers])
      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "must redirect to Journey Recovery on submit when validation fails (Left(error)) and not call service" in {
      val mockSubcontractorService = mock[SubcontractorService]
      val mockSessionRepository    = mock[SessionRepository]
      val mockAuditService         = mock[AuditService]

      val invalidUa =
        emptyUserAnswers
          .set(TypeOfSubcontractorPage, TypeOfSubcontractor.Individualorsoletrader)
          .success
          .value

      val application =
        applicationBuilder(userAnswers = Some(invalidUa))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService),
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[AuditService].toInstance(mockAuditService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, CYARoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }

      verify(mockSubcontractorService, never()).createAndUpdateSubcontractor(any[UserAnswers])(any[HeaderCarrier])
      verify(mockSessionRepository, never()).set(any[UserAnswers])
      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "must redirect to Journey Recovery on submit (POST) if no existing data is found" in {
      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request =
          FakeRequest(POST, CYARoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "contact option validation" - {

      "must return OK when Email is selected and a email is present" in {
        val ua = minUa
          .set(AddIndividualContactMethodsYesNoPage, true)
          .success
          .value
          .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email))
          .success
          .value
          .set(IndividualEmailAddressPage, "one@two.three")
          .success
          .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value

          status(result) mustEqual OK
          contentAsString(result) must include("one@two.three")
        }
      }

      "must return OK when Phone is selected and a phone number is present" in {
        val ua = minUa
          .set(AddIndividualContactMethodsYesNoPage, true)
          .success
          .value
          .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Phone))
          .success
          .value
          .set(IndividualPhoneNumberPage, "01234567890")
          .success
          .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value

          status(result) mustEqual OK
          contentAsString(result) must include("01234567890")
        }
      }

      "must return OK when Mobile is selected and a mobile number is present" in {
        val ua = minUa
          .set(AddIndividualContactMethodsYesNoPage, true)
          .success
          .value
          .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Mobile))
          .success
          .value
          .set(IndividualMobileNumberPage, "07123456789")
          .success
          .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value

          status(result) mustEqual OK
          contentAsString(result) must include("07123456789")
        }
      }

      "must return OK when NoDetails is selected and no contact details are present" in {
        val ua = minUa
          .set(AddIndividualContactMethodsYesNoPage, false)
          .success
          .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value

          status(result) mustEqual OK
        }
      }

      "must redirect to Journey Recovery when Email is selected but email address is missing" in {
        val ua =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, true)
            .success
            .value
            .set(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Email)
            )
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/there-is-a-problem")
        }
      }

      "must redirect to Journey Recovery when Phone is selected but phone number is missing" in {
        val ua =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, true)
            .success
            .value
            .set(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Phone)
            )
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/there-is-a-problem")
        }
      }

      "must redirect to Journey Recovery when Mobile is selected but mobile number is missing" in {
        val ua =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, true)
            .success
            .value
            .set(
              IndividualContactMethodOptionsPage,
              Set(ContactMethodOptions.Mobile)
            )
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/there-is-a-problem")
        }
      }

      "must redirect to Journey Recovery when AddIndividualContactMethodsYesNoPage is false but stale contact data exists" in {

        val ua = withStaleValue(minUa, IndividualEmailAddressPage, "stale@email.com")

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/there-is-a-problem")
        }
      }

      "must redirect to Journey Recovery when AddIndividualContactMethodsYesNoPage is true but individualContactMethodsOptionsPage answer is missing" in {

        val ua = minUa.set(AddIndividualContactMethodsYesNoPage, true).success.value

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/there-is-a-problem")
        }
      }
    }

    "contact option change cleanup" - {

      "must return OK when switching from Email to Phone and stale email is cleaned up" in {
        val ua =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, true)
            .success
            .value
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email))
            .success
            .value
            .set(IndividualEmailAddressPage, "old@email.com")
            .success
            .value
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Phone))
            .success
            .value // cleanup removes email
            .set(IndividualPhoneNumberPage, "01234567890")
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual OK
          contentAsString(result) must include("01234567890")
        }
      }

      "must return OK when switching from Phone to Mobile and stale phone is cleaned up" in {
        val ua =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, true)
            .success
            .value
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Phone))
            .success
            .value
            .set(IndividualPhoneNumberPage, "01234567890")
            .success
            .value
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Mobile))
            .success
            .value // cleanup removes phone
            .set(IndividualMobileNumberPage, "07123456789")
            .success
            .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual OK
          contentAsString(result) must include("07123456789")
        }
      }

      "must return OK when switching from Email to AddIndividualContactMethodsYesNoPage and stale email is cleaned up" in {

        val ua =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, true)
            .success
            .value
            .set(IndividualContactMethodOptionsPage, Set(ContactMethodOptions.Email))
            .success
            .value
            .set(IndividualEmailAddressPage, "old@email.com")
            .success
            .value
            .set(AddIndividualContactMethodsYesNoPage, false)
            .success
            .value // cleanup removes email

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, controllers.add.routes.CheckYourAnswersController.onPageLoad().url)
          val result  = route(application, request).value

          status(result) mustEqual OK
          contentAsString(result) mustNot include("old@email.com")
        }
      }
    }

    "Names options change cleanup" - {
      "must return OK when IndividualNamesOptionsPage changes from TradingName to SubcontractorName and stale TradingNameOfSubcontractor values are cleaned up" in {

        val name = SubcontractorName("John", Some("Paul"), "Smith")

        val ua = minUa
          .set(IndividualNamesOptionsPage, Set(IndividualNamesOptions.TradingName))
          .success
          .value
          .set(TradingNameOfSubcontractorPage, "ABC Ltd")
          .success
          .value
          .set(IndividualNamesOptionsPage, Set(IndividualNamesOptions.SubcontractorName))
          .success
          .value
          .set(SubcontractorNamePage, name)
          .success
          .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value

          status(result) mustEqual OK
          val content = contentAsString(result)
          content mustNot include("ABC Ltd")
          content must include("John Paul Smith")
        }
      }

      "must return OK when IndividualNamesOptionsPage changes from SubcontractorName to TradingName and stale SubcontractorNamePage values are cleaned up" in {

        val name = SubcontractorName("John", Some("Paul"), "Smith")

        val ua = minUa
          .set(IndividualNamesOptionsPage, Set(IndividualNamesOptions.SubcontractorName))
          .success
          .value
          .set(SubcontractorNamePage, name)
          .success
          .value
          .set(IndividualNamesOptionsPage, Set(IndividualNamesOptions.TradingName))
          .success
          .value
          .set(TradingNameOfSubcontractorPage, "ABC Ltd")
          .success
          .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value

          status(result) mustEqual OK
          val content = contentAsString(result)
          content must include("ABC Ltd")
          content mustNot include("John Paul Smith")
        }
      }
    }

    "YesNo stale session" - {

      "must return OK when SubAddressYesNo changes from Yes to No and stale UTR values are cleaned up" in {

        val address =
          Address(
            "1 Test Street",
            None,
            Some("City"),
            None,
            None,
            Some("AA1 1AA"),
            Some(Country(Some("GB"), Some("United Kingdom")))
          )

        val ua = minUa
          .set(SubAddressYesNoPage, true)
          .success
          .value
          .set(AddressOfSubcontractorPage, address)
          .success
          .value
          .set(SubAddressYesNoPage, false)
          .success
          .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value

          status(result) mustEqual OK
        }
      }

      "must return OK when UniqueTaxpayerReferenceYesNo changes from Yes to No and stale UTR values are cleaned up" in {
        val ua = minUa
          .set(UniqueTaxpayerReferenceYesNoPage, true)
          .success
          .value
          .set(SubcontractorsUniqueTaxpayerReferencePage, "1234567890")
          .success
          .value
          .set(UniqueTaxpayerReferenceYesNoPage, false)
          .success
          .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value

          status(result) mustEqual OK
        }
      }

      "must return OK when NationalInsuranceNumberYesNo changes from Yes to No and stale NationalInsuranceNumber values are cleaned up" in {
        val ua = minUa
          .set(NationalInsuranceNumberYesNoPage, true)
          .success
          .value
          .set(SubNationalInsuranceNumberPage, "AC012345C")
          .success
          .value
          .set(NationalInsuranceNumberYesNoPage, false)
          .success
          .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value

          status(result) mustEqual OK
        }
      }

      "must return OK when WorksReferenceNumberYesNo changes from Yes to No and stale WorksReference values are cleaned up" in {
        val ua = minUa
          .set(WorksReferenceNumberYesNoPage, true)
          .success
          .value
          .set(WorksReferenceNumberPage, "WRN-001")
          .success
          .value
          .set(WorksReferenceNumberYesNoPage, false)
          .success
          .value

        val application = applicationBuilder(userAnswers = Some(ua)).build()

        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value

          status(result) mustEqual OK
        }
      }

      "must redirect to Journey Recovery when only SubcontractorName is selected in IndividualNamesOptionsPage but TradingNameOfSubcontractor value is present (stale session)" in {

        val name = SubcontractorName("John", Some("Paul"), "Smith")

        val uaBase =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, false)
            .success
            .value
            .set(
              IndividualNamesOptionsPage,
              Set(IndividualNamesOptions.SubcontractorName)
            )
            .success
            .value
            .set(SubcontractorNamePage, name)
            .success
            .value

        val ua = withStaleValue(uaBase, TradingNameOfSubcontractorPage, "ABC Ltd")

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/there-is-a-problem")
        }
      }

      "must redirect to Journey Recovery when only TradingName is selected in IndividualNamesOptionsPage but TradingNameOfSubcontractor value is present (stale session)" in {

        val name = SubcontractorName("John", Some("Paul"), "Smith")

        val uaBase =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, false)
            .success
            .value
            .set(
              IndividualNamesOptionsPage,
              Set(IndividualNamesOptions.TradingName)
            )
            .success
            .value
            .set(TradingNameOfSubcontractorPage, "ABC Ltd")
            .success
            .value

        val ua = withStaleValue(uaBase, SubcontractorNamePage, name)

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/there-is-a-problem")
        }
      }

      "must redirect to Journey Recovery when AddressYesNo is false but address value is present (stale session)" in {
        val address =
          Address(
            "1 Test Street",
            None,
            Some("City"),
            None,
            None,
            Some("AA1 1AA"),
            Some(Country(Some("GB"), Some("United Kingdom")))
          )

        val uaBase =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, false)
            .success
            .value
            .set(SubAddressYesNoPage, false)
            .success
            .value

        val ua = withStaleValue(uaBase, AddressOfSubcontractorPage, address)

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/there-is-a-problem")
        }
      }

      "must redirect to Journey Recovery when UniqueTaxpayerReferenceYesNo is false but UTR value is present (stale session)" in {
        val uaBase =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, false)
            .success
            .value
            .set(UniqueTaxpayerReferenceYesNoPage, false)
            .success
            .value

        val ua = withStaleValue(uaBase, SubcontractorsUniqueTaxpayerReferencePage, "1234567890")

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/there-is-a-problem")
        }
      }

      "must redirect to Journey Recovery when NationalInsuranceNumberYesNo is false but nino value is present (stale session)" in {
        val uaBase =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, false)
            .success
            .value
            .set(NationalInsuranceNumberYesNoPage, false)
            .success
            .value

        val ua = withStaleValue(uaBase, SubNationalInsuranceNumberPage, "AC0123456C")

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/there-is-a-problem")
        }
      }

      "must redirect to Journey Recovery when WorksReferenceYesNo is false but works ref is present (stale session)" in {
        val uaBase =
          minUa
            .set(AddIndividualContactMethodsYesNoPage, false)
            .success
            .value
            .set(WorksReferenceNumberYesNoPage, false)
            .success
            .value

        val ua = withStaleValue(uaBase, WorksReferenceNumberPage, "WRN-001")

        val application = applicationBuilder(userAnswers = Some(ua)).build()
        running(application) {
          val request =
            FakeRequest(GET, CYARoute)
          val result  = route(application, request).value
          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value must include("/there-is-a-problem")
        }
      }
    }
  }

  "Check Your Answers Controller when using multi-tab journey" - {

    "must return OK with the tab's answers, change links and submit action carrying the flowId" in {
      val application = applicationBuilder(userAnswers = Some(minUaWithId)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, cyaWithIdRoute)).value
        val body   = contentAsString(result)

        status(result) mustEqual OK
        body must include("Tab Two Ltd")
        body must include(controllers.add.routes.CheckYourAnswersController.onSubmitWithId(flowId).url)
        body must include(
          controllers.add.routes.TradingNameOfSubcontractorController.onPageLoadWithId(flowId, CheckMode).url
        )
      }
    }

    "must redirect to Journey Recovery for a GET when the tab's answers are incomplete" in {
      val ua          = minUaWithId.remove(WorksReferenceNumberYesNoPage(id)).success.value
      val application = applicationBuilder(userAnswers = Some(ua)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, cyaWithIdRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to Journey Recovery when the flowId has no CIS id" in {
      val ua          = minUaWithId.remove(queries.CisIdQuery(id)).success.value
      val application = applicationBuilder(userAnswers = Some(ua)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, cyaWithIdRoute)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must create the subcontractor from the tab's answers, set the tab's submitted flag and redirect with the flowId" in {
      val mockSubcontractorService = mock[SubcontractorService]
      val mockSessionRepository    = mock[SessionRepository]
      val mockAuditService         = mock[AuditService]
      val captor                   = org.mockito.ArgumentCaptor.forClass(classOf[UserAnswers])

      when(mockSubcontractorService.isDuplicateUTR(any[UserAnswers], any[String], any[Option[String]])(any()))
        .thenReturn(Future.successful(false))
      when(mockSubcontractorService.createAndUpdateSubcontractor(any[UserAnswers], any[Option[String]])(any()))
        .thenReturn(Future.successful(()))
      when(mockSessionRepository.set(captor.capture())).thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(minUaWithId))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService),
            bind[SessionRepository].toInstance(mockSessionRepository),
            bind[AuditService].toInstance(mockAuditService)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, controllers.add.routes.CheckYourAnswersController.onSubmitWithId(flowId).url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.add.routes.SubcontractorAddedController
          .individualSubcontractorAddedWithId(flowId)
          .url
      }

      verify(mockSubcontractorService).isDuplicateUTR(any[UserAnswers], any[String], any[Option[String]])(any())
      verify(mockSubcontractorService).createAndUpdateSubcontractor(any[UserAnswers], any[Option[String]])(any())
      verify(mockAuditService).addSubcontractorEvent(any[UserAnswers], any[Option[String]])(any[HeaderCarrier])
      captor.getValue.get(CheckYourAnswersSubmittedPage(id)) mustBe Some(true)
      captor.getValue.get(CheckYourAnswersSubmittedPage) mustBe None
    }

    "must redirect to Journey Recovery without creating when the tab's UTR is a duplicate" in {
      val mockSubcontractorService = mock[SubcontractorService]
      val mockSessionRepository    = mock[SessionRepository]

      when(mockSubcontractorService.isDuplicateUTR(any[UserAnswers], any[String], any[Option[String]])(any()))
        .thenReturn(Future.successful(true))

      val application =
        applicationBuilder(userAnswers = Some(minUaWithId))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, controllers.add.routes.CheckYourAnswersController.onSubmitWithId(flowId).url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }

      verify(mockSubcontractorService, never())
        .createAndUpdateSubcontractor(any[UserAnswers], any[Option[String]])(any())
      verify(mockSessionRepository, never()).set(any[UserAnswers])
    }

    "must redirect to Journey Recovery without resubmitting when the tab is already submitted" in {
      val mockSubcontractorService = mock[SubcontractorService]
      val submittedUa              = minUaWithId.setOrException(CheckYourAnswersSubmittedPage(id), true)

      val application =
        applicationBuilder(userAnswers = Some(submittedUa))
          .overrides(bind[SubcontractorService].toInstance(mockSubcontractorService))
          .build()

      running(application) {
        val request =
          FakeRequest(POST, controllers.add.routes.CheckYourAnswersController.onSubmitWithId(flowId).url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }

      verifyNoMoreInteractions(mockSubcontractorService)
    }

    "must redirect to Journey Recovery when creating the subcontractor fails" in {
      val mockSubcontractorService = mock[SubcontractorService]
      val mockSessionRepository    = mock[SessionRepository]

      when(mockSubcontractorService.isDuplicateUTR(any[UserAnswers], any[String], any[Option[String]])(any()))
        .thenReturn(Future.successful(false))
      when(mockSubcontractorService.createAndUpdateSubcontractor(any[UserAnswers], any[Option[String]])(any()))
        .thenReturn(Future.failed(new RuntimeException("boom")))

      val application =
        applicationBuilder(userAnswers = Some(minUaWithId))
          .overrides(
            bind[SubcontractorService].toInstance(mockSubcontractorService),
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, controllers.add.routes.CheckYourAnswersController.onSubmitWithId(flowId).url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }

      verify(mockSessionRepository, never()).set(any[UserAnswers])
    }
  }
}
