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

package controllers.info

import base.{SpecBase, WithFakeCisTaxpayer}
import models.TypeOfSubcontractor.Individualorsoletrader
import models.add.{IndividualNamesOptions, SubcontractorName}
import models.address.{Address, Country}
import models.contact.ContactMethodOptions
import models.info.IndividualAnswers
import org.jsoup.Jsoup
import org.scalatestplus.mockito.MockitoSugar
import play.api.i18n.MessagesApi
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.info.IndividualAnswersQuery
import queries.VerifyCisIdQuery

import java.util.UUID

class IndividualCheckYourAnswersControllerSpec extends SpecBase with WithFakeCisTaxpayer with MockitoSugar {

  private val address =
    Address(
      addressLine1 = "12 Harbor View Road",
      addressLine2 = Some("Amity Island"),
      addressLine3 = Some("Bodmin"),
      addressLine4 = Some("Cornwall"),
      postcode = Some("PL31 2HL"),
      country = Some(
        Country(
          code = None,
          name = Some("England")
        )
      )
    )

  private val answers =
    IndividualAnswers(
      individualNamesOptions = Set(IndividualNamesOptions.SubcontractorName),
      tradingName = None,
      subcontractorName = Some(
        SubcontractorName(
          firstName = "John",
          middleName = Some("Middle"),
          lastName = "Smith"
        )
      ),
      addressYesNo = Some(true),
      address = Some(address),
      individualContactMethodsYesNo = Some(true),
      individualContactMethod = Set(ContactMethodOptions.Email),
      email = Some("test@test.com"),
      phone = Some("02070000000"),
      mobile = Some("07123456789"),
      utrYesNo = Some(true),
      utr = Some("11111111"),
      ninoYesNo = Some(false),
      nino = None,
      worksReferenceYesNo = Some(true),
      worksReference = Some("WRN-11"),
      verificationNumber = Some("VRN123456"),
      showVerificationDetails = false,
      subcontractorType = Individualorsoletrader
    )

  private val journeyType = "insufficient"

  private lazy val insufficientRouteUrl =
    controllers.info.routes.IndividualCheckYourAnswersController
      .onPageLoad(journeyType)
      .url

  "IndividualCheckYourAnswersController" - {

    "must render the correct summary for an unverified individual" in {

      val userAnswers =
        emptyUserAnswers
          .set(IndividualAnswersQuery, answers)
          .success
          .value

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswers)
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, insufficientRouteUrl)

        val msg =
          application.injector
            .instanceOf[MessagesApi]
            .preferred(request)

        val result =
          route(application, request).value

        status(result) mustBe OK

        val page =
          contentAsString(result)

        page must include(
          msg("typeOfSubcontractor.checkYourAnswersLabel")
        )

        page must include(
          msg("individualNamesOptions.checkYourAnswersLabel")
        )

        page must include(
          msg("subcontractorName.checkYourAnswersLabel")
        )

        page must include(
          msg("subAddressYesNo.checkYourAnswersLabel")
        )

        page must include(
          msg("addressOfSubcontractor.checkYourAnswersLabel")
        )

        page must include(
          msg("uniqueTaxpayerReferenceYesNo.checkYourAnswersLabel")
        )

        page must include(
          msg("subcontractorsUniqueTaxpayerReference.checkYourAnswersLabel")
        )

        page must include(
          msg("addIndividualContactMethodsYesNo.checkYourAnswersLabel")
        )

        page must include(
          msg("individualContactMethodOptions.checkYourAnswersLabel")
        )

        page must include(
          msg("individualEmailAddress.checkYourAnswersLabel")
        )

        page must include(
          msg("individualPhoneNumber.checkYourAnswersLabel")
        )

        page must include(
          msg("individualMobileNumber.checkYourAnswersLabel")
        )

        page must include(
          msg("nationalInsuranceNumberYesNo.checkYourAnswersLabel")
        )

        page must include(
          msg("worksReferenceNumberYesNo.checkYourAnswersLabel")
        )

        page must include(
          msg("worksReferenceNumber.checkYourAnswersLabel")
        )

        page must not include (
          msg("amendCheckYourAnswers.verificationNumber.label")
        )

        page must include("Individual")
        page must include("John Middle Smith")
        page must include("11111111")
        page must include("WRN-11")
        page must include("test@test.com")
        page must include("02070000000")
        page must include("07123456789")
        page must include("12 Harbor View Road")
        page must include("Amity Island")
        page must include("Bodmin")
        page must include("Cornwall")
        page must include("PL31 2HL")
        page must include("England")
      }
    }

    "must render the correct summary for a verified individual" in {

      val verifiedAnswers =
        answers.copy(
          showVerificationDetails = true
        )

      val userAnswers =
        emptyUserAnswers
          .set(IndividualAnswersQuery, verifiedAnswers)
          .success
          .value

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswers)
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, insufficientRouteUrl)

        val msg =
          application.injector
            .instanceOf[MessagesApi]
            .preferred(request)

        val result =
          route(application, request).value

        status(result) mustBe OK

        val page =
          contentAsString(result)

        page must include(
          msg("amendCheckYourAnswers.verificationNumber.label")
        )

        page must include("VRN123456")

        page must not include (
          msg("individualNamesOptions.checkYourAnswersLabel")
        )

        page must not include (
          msg("subcontractorName.checkYourAnswersLabel")
        )

        page must not include (
          msg("tradingNameOfSubcontractor.checkYourAnswersLabel")
        )

        page must not include (
          msg("uniqueTaxpayerReferenceYesNo.checkYourAnswersLabel")
        )

        page must include(
          msg("subcontractorsUniqueTaxpayerReference.checkYourAnswersLabel")
        )

        page must include(
          msg("typeOfSubcontractor.checkYourAnswersLabel")
        )

        page must include("Individual")

        page must include(
          msg("subAddressYesNo.checkYourAnswersLabel")
        )

        page must include(
          msg("addressOfSubcontractor.checkYourAnswersLabel")
        )

        page must include(
          msg("addIndividualContactMethodsYesNo.checkYourAnswersLabel")
        )

        page must include(
          msg("individualContactMethodOptions.checkYourAnswersLabel")
        )

        page must include(
          msg("individualEmailAddress.checkYourAnswersLabel")
        )

        page must include("test@test.com")

        page must include(
          msg("worksReferenceNumberYesNo.checkYourAnswersLabel")
        )

        page must include(
          msg("worksReferenceNumber.checkYourAnswersLabel")
        )
      }
    }

    "must render the correct summary for a individual with only last name" in {

      val verifiedAnswers =
        answers.copy(
          individualNamesOptions = Set(IndividualNamesOptions.SubcontractorName),
          tradingName = None,
          subcontractorName = Some(
            SubcontractorName(
              firstName = "",
              middleName = None,
              lastName = "Smith"
            )
          )
        )

      val userAnswers =
        emptyUserAnswers
          .set(IndividualAnswersQuery, verifiedAnswers)
          .success
          .value

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswers)
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, insufficientRouteUrl)

        val msg =
          application.injector
            .instanceOf[MessagesApi]
            .preferred(request)

        val result =
          route(application, request).value

        status(result) mustBe OK

        val page =
          contentAsString(result)

        page must include(
          msg("individualNamesOptions.checkYourAnswersLabel")
        )

        page must include(
          msg("subcontractorName.checkYourAnswersLabel")
        )

        page must not include (
          msg("tradingNameOfSubcontractor.checkYourAnswersLabel")
        )

        page must include("Smith")
      }
    }

    "must render the correct summary for a individual with only first name" in {

      val verifiedAnswers =
        answers.copy(
          individualNamesOptions = Set(IndividualNamesOptions.SubcontractorName),
          tradingName = None,
          subcontractorName = Some(
            SubcontractorName(
              firstName = "John",
              middleName = None,
              lastName = ""
            )
          )
        )

      val userAnswers =
        emptyUserAnswers
          .set(IndividualAnswersQuery, verifiedAnswers)
          .success
          .value

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswers)
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, insufficientRouteUrl)

        val msg =
          application.injector
            .instanceOf[MessagesApi]
            .preferred(request)

        val result =
          route(application, request).value

        status(result) mustBe OK

        val page =
          contentAsString(result)

        page must include(
          msg("individualNamesOptions.checkYourAnswersLabel")
        )

        page must include(
          msg("subcontractorName.checkYourAnswersLabel")
        )

        page must not include (
          msg("tradingNameOfSubcontractor.checkYourAnswersLabel")
        )

        page must include(
          msg("verify.noName")
        )

        page must include("John")
      }
    }

    "must render the correct summary for a individual with only middle name" in {

      val verifiedAnswers =
        answers.copy(
          individualNamesOptions = Set(IndividualNamesOptions.SubcontractorName),
          tradingName = None,
          subcontractorName = Some(
            SubcontractorName(
              firstName = "",
              middleName = Some("Middle"),
              lastName = ""
            )
          )
        )

      val userAnswers =
        emptyUserAnswers
          .set(IndividualAnswersQuery, verifiedAnswers)
          .success
          .value

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswers)
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, insufficientRouteUrl)

        val msg =
          application.injector
            .instanceOf[MessagesApi]
            .preferred(request)

        val result =
          route(application, request).value

        status(result) mustBe OK

        val page =
          contentAsString(result)

        page must include(
          msg("individualNamesOptions.checkYourAnswersLabel")
        )

        page must include(
          msg("subcontractorName.checkYourAnswersLabel")
        )

        page must not include (
          msg("tradingNameOfSubcontractor.checkYourAnswersLabel")
        )

        page must include(
          msg("verify.noName")
        )

        page must include("Middle")
      }
    }

    "must render the correct summary for a individual with only trading name" in {

      val verifiedAnswers =
        answers.copy(
          individualNamesOptions = Set(IndividualNamesOptions.TradingName),
          tradingName = Some("Test ltd"),
          subcontractorName = None
        )

      val userAnswers =
        emptyUserAnswers
          .set(IndividualAnswersQuery, verifiedAnswers)
          .success
          .value

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswers)
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, insufficientRouteUrl)

        val msg =
          application.injector
            .instanceOf[MessagesApi]
            .preferred(request)

        val result =
          route(application, request).value

        status(result) mustBe OK

        val page =
          contentAsString(result)

        page must include(
          msg("individualNamesOptions.checkYourAnswersLabel")
        )

        page must not include (
          msg("subcontractorName.checkYourAnswersLabel")
        )

        page must include(
          msg("tradingNameOfSubcontractor.checkYourAnswersLabel")
        )

        page must include("Test ltd")
      }
    }

    "must redirect to Journey Recovery when IndividualAnswers are missing" in {

      val application =
        applicationBuilder(
          userAnswers = Some(emptyUserAnswers)
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, insufficientRouteUrl)

        val result =
          route(application, request).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.routes.JourneyRecoveryController
            .onPageLoad()
            .url
      }
    }

    "must render the correct back to message and Url when the journey is insufficient" in {

      val userAnswers =
        emptyUserAnswers
          .set(IndividualAnswersQuery, answers)
          .success
          .value

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswers)
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, insufficientRouteUrl)

        val msg =
          application.injector
            .instanceOf[MessagesApi]
            .preferred(request)

        val result =
          route(application, request).value

        status(result) mustBe OK

        val doc  = Jsoup.parse(contentAsString(result))
        val link = doc.select("main a").first()

        link.text() mustBe msg("info.CheckYourAnswers.cannotVerifyAllSubcontractors")
        link.attr("href") mustBe controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
          .onPageLoad()
          .url

        link.text()       must not be msg("info.CheckYourAnswers.reviewUnmatchedSubcontractors")
        link.attr("href") must not be controllers.verify.routes.ReviewUnmatchedSubcontractorsRoutingController
          .onPageLoad()
          .url
      }
    }

    "must render the correct back to message and Url when the journey is unmatched" in {

      val journeyType = "unmatched"

      lazy val unmatchedRouteUrl =
        controllers.info.routes.IndividualCheckYourAnswersController
          .onPageLoad(journeyType)
          .url

      val userAnswers =
        emptyUserAnswers
          .set(IndividualAnswersQuery, answers)
          .success
          .value

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswers)
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, unmatchedRouteUrl)

        val msg =
          application.injector
            .instanceOf[MessagesApi]
            .preferred(request)

        val result =
          route(application, request).value

        status(result) mustBe OK

        val doc  = Jsoup.parse(contentAsString(result))
        val link = doc.select("main a").first()

        link.text()       must not be msg("info.CheckYourAnswers.cannotVerifyAllSubcontractors")
        link.attr("href") must not be controllers.verify.routes.ReviewInsufficientInfoSubcontractorsController
          .onPageLoad()
          .url

        link.text() mustBe msg("info.CheckYourAnswers.reviewUnmatchedSubcontractors")
        link.attr("href") mustBe controllers.verify.routes.ReviewUnmatchedSubcontractorsController
          .onPageLoad()
          .url
      }
    }

    "must show this subcontractor when another subcontractor on the same tab is also saved" in {
      val flowId            = UUID.fromString("11111111-1111-1111-1111-111111111111")
      val subbieResourceRef = 1001L
      val otherResourceRef  = 1002L
      val userAnswers       = emptyUserAnswers
        .set(VerifyCisIdQuery(flowId.toString), "AB12")
        .success
        .value
        .set(IndividualAnswersQuery(flowId.toString, subbieResourceRef), answers)
        .success
        .value
        .set(
          IndividualAnswersQuery(flowId.toString, otherResourceRef),
          answers.copy(subcontractorName = answers.subcontractorName.map(_.copy(lastName = "Bob")))
        )
        .success
        .value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(
          GET,
          controllers.info.routes.IndividualCheckYourAnswersController
            .onPageLoadWithId(flowId, subbieResourceRef, "unmatched")
            .url
        )
        val result  = route(application, request).value
        val html    = contentAsString(result)

        status(result) mustBe OK
        html must include("John Smith")
        html must not include "Bob"
        val link = Jsoup.parse(html).select("main a").first()
        link.attr("href") mustBe controllers.verify.routes.ReviewUnmatchedSubcontractorsController
          .onPageLoadWithId(flowId)
          .url
      }
    }

    "must redirect to Journey Recovery when when journeyType is not valid" in {

      val journeyType = "invalid"

      lazy val invalidRouteUrl =
        controllers.info.routes.IndividualCheckYourAnswersController
          .onPageLoad(journeyType)
          .url

      val userAnswers =
        emptyUserAnswers
          .set(IndividualAnswersQuery, answers)
          .success
          .value

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswers)
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, invalidRouteUrl)

        val result =
          route(application, request).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.routes.JourneyRecoveryController
            .onPageLoad()
            .url
      }
    }
  }
}
