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

package controllers

import base.SpecBase
import models.UserAnswers
import models.JourneyNamespace.AddSubcontractor
import models.requests.IdentifierRequest
import models.response.CisTaxpayerResponse
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.CisIdPage
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.CisIdQuery
import services.CisTaxpayerService

import scala.concurrent.Future

class ServiceHomeControllerSpec extends SpecBase with MockitoSugar {

  private val cisId      = "100"
  private val otherCisId = "200"

  private val taxpayer = CisTaxpayerResponse(
    uniqueId = cisId,
    taxOfficeNumber = "123",
    taxOfficeRef = "AB456",
    aoDistrict = None,
    aoPayType = None,
    aoCheckCode = None,
    aoReference = None,
    validBusinessAddr = None,
    correlation = None,
    ggAgentId = None,
    employerName1 = None,
    employerName2 = None,
    agentOwnRef = None,
    schemeName = None,
    utr = None,
    enrolledSig = None
  )

  "ServiceHomeController" - {

    "must redirect an organisation user to the organisation CIS account" in {

      val application =
        applicationBuilder(
          userAnswers = None,
          isAgent = false
        ).build()

      running(application) {

        val request =
          FakeRequest(GET, routes.ServiceHomeController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          applicationConfig.constructionIndustryOrgAccountUrl
      }
    }

    "must redirect an organisation to the organisation CIS account when a CIS id is supplied" in {

      val application =
        applicationBuilder(
          userAnswers = None,
          isAgent = false
        ).build()

      running(application) {

        val request = FakeRequest(
          GET,
          routes.ServiceHomeController.onPageLoad(Some(cisId)).url
        )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          applicationConfig.constructionIndustryOrgAccountUrl
      }
    }

    "must redirect a legacy agent to the agent CIS account using a CIS id held only under a sub-journey" in {

      val nestedAnswers = UserAnswers(
        userAnswersId,
        play.api.libs.json.Json.obj(
          "addSubcontractor" -> play.api.libs.json.Json.obj(
            "flow-1" -> play.api.libs.json.Json.obj("cisId" -> "7")
          )
        )
      )

      val application =
        applicationBuilder(userAnswers = Some(nestedAnswers), isAgent = true)
          .configure("features.multi-tab-enabled" -> false)
          .build()

      running(application) {

        val request =
          FakeRequest(GET, routes.ServiceHomeController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          s"${applicationConfig.constructionIndustryAgentAccountUrl}7"
      }
    }

    "must redirect a legacy agent to the agent CIS account with the shared CIS id" in {

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswersWithCisId),
          isAgent = true
        )
          .configure("features.multi-tab-enabled" -> false)
          .build()

      running(application) {

        val request =
          FakeRequest(GET, routes.ServiceHomeController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          s"${applicationConfig.constructionIndustryAgentAccountUrl}1"
      }
    }

    Seq(true, false).foreach { multiTabEnabled =>
      s"when multi-tab enabled is $multiTabEnabled" - {

        "must redirect an agent to the explicitly supplied client instead of the shared client" in {

          val mockCisTaxpayerService = mock[CisTaxpayerService]

          when(
            mockCisTaxpayerService.findForAgent(any[String]())(using
              any[IdentifierRequest[?]]()
            )
          ).thenReturn(Future.successful(Some(taxpayer)))

          val answers =
            emptyUserAnswers
              .set(CisIdPage, otherCisId)
              .success
              .value

          val application =
            applicationBuilder(
              userAnswers = Some(answers),
              isAgent = true
            )
              .configure("features.multi-tab-enabled" -> multiTabEnabled)
              .overrides(
                bind[CisTaxpayerService].toInstance(mockCisTaxpayerService)
              )
              .build()

          running(application) {

            val request = FakeRequest(
              GET,
              routes.ServiceHomeController.onPageLoad(Some(cisId)).url
            )

            val result = route(application, request).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual
              s"${applicationConfig.constructionIndustryAgentAccountUrl}$cisId"

            val cisIdCaptor = ArgumentCaptor.forClass(classOf[String])

            verify(mockCisTaxpayerService)
              .findForAgent(cisIdCaptor.capture())(using
                any[IdentifierRequest[?]]()
              )

            cisIdCaptor.getValue mustBe cisId
          }
        }
      }
    }

    "must redirect an agent to the scoped client dashboard when user answers are missing" in {

      val mockCisTaxpayerService = mock[CisTaxpayerService]

      when(
        mockCisTaxpayerService.findForAgent(any[String]())(using
          any[IdentifierRequest[?]]()
        )
      ).thenReturn(Future.successful(Some(taxpayer)))

      val application =
        applicationBuilder(
          userAnswers = None,
          isAgent = true
        )
          .configure("features.multi-tab-enabled" -> true)
          .overrides(
            bind[CisTaxpayerService].toInstance(mockCisTaxpayerService)
          )
          .build()

      running(application) {

        val request = FakeRequest(
          GET,
          routes.ServiceHomeController.onPageLoad(Some(cisId)).url
        )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          s"${applicationConfig.constructionIndustryAgentAccountUrl}$cisId"
      }
    }

    "must redirect an agent to the client list when the supplied CIS id is not authorised" in {

      val mockCisTaxpayerService = mock[CisTaxpayerService]

      when(
        mockCisTaxpayerService.findForAgent(any[String]())(using
          any[IdentifierRequest[?]]()
        )
      ).thenReturn(Future.successful(None))

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswersWithCisId),
          isAgent = true
        )
          .configure("features.multi-tab-enabled" -> true)
          .overrides(
            bind[CisTaxpayerService].toInstance(mockCisTaxpayerService)
          )
          .build()

      running(application) {

        val request = FakeRequest(
          GET,
          routes.ServiceHomeController.onPageLoad(Some(cisId)).url
        )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          applicationConfig.agentClientListUrl
      }
    }

    "must redirect an agent to the client list when client authorisation fails" in {

      val mockCisTaxpayerService = mock[CisTaxpayerService]

      when(
        mockCisTaxpayerService.findForAgent(any[String]())(using
          any[IdentifierRequest[?]]()
        )
      ).thenReturn(
        Future.failed(new RuntimeException("Failed to authorise client"))
      )

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswersWithCisId),
          isAgent = true
        )
          .configure("features.multi-tab-enabled" -> true)
          .overrides(
            bind[CisTaxpayerService].toInstance(mockCisTaxpayerService)
          )
          .build()

      running(application) {

        val request = FakeRequest(
          GET,
          routes.ServiceHomeController.onPageLoad(Some(cisId)).url
        )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          applicationConfig.agentClientListUrl
      }
    }

    "must redirect an agent to the client list when the supplied CIS id is blank" in {

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswersWithCisId),
          isAgent = true
        )
          .configure("features.multi-tab-enabled" -> true)
          .build()

      running(application) {

        val request = FakeRequest(
          GET,
          routes.ServiceHomeController.onPageLoad(Some(" ")).url
        )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          applicationConfig.agentClientListUrl
      }
    }

    "must redirect an agent to the client list instead of using the shared CIS id when multi-tab is enabled" in {

      val application =
        applicationBuilder(
          userAnswers = Some(userAnswersWithCisId),
          isAgent = true
        )
          .configure("features.multi-tab-enabled" -> true)
          .build()

      running(application) {

        val request =
          FakeRequest(GET, routes.ServiceHomeController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          applicationConfig.agentClientListUrl
      }
    }

    "must not select an arbitrary add subcontractor journey when no CIS id is supplied" in {

      val answers =
        emptyUserAnswers
          .set(
            CisIdQuery(
              "468fc177-69f3-431e-8dc3-1b9f80bcab4a",
              AddSubcontractor
            ),
            cisId
          )
          .flatMap(
            _.set(
              CisIdQuery(
                "11111111-1111-1111-1111-111111111111",
                AddSubcontractor
              ),
              otherCisId
            )
          )
          .success
          .value

      val application =
        applicationBuilder(
          userAnswers = Some(answers),
          isAgent = true
        )
          .configure("features.multi-tab-enabled" -> true)
          .build()

      running(application) {

        val request =
          FakeRequest(GET, routes.ServiceHomeController.onPageLoad().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          applicationConfig.agentClientListUrl
      }
    }

    Seq(true, false).foreach { multiTabEnabled =>
      s"must redirect an agent without user answers to the client list when multi-tab enabled is $multiTabEnabled" in {

        val application =
          applicationBuilder(
            userAnswers = None,
            isAgent = true
          )
            .configure("features.multi-tab-enabled" -> multiTabEnabled)
            .build()

        running(application) {

          val request =
            FakeRequest(GET, routes.ServiceHomeController.onPageLoad().url)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual
            applicationConfig.agentClientListUrl
        }
      }
    }
  }
}
