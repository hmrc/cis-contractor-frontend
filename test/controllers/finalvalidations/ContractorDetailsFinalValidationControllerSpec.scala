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

package controllers.finalvalidations

import base.WithFakeCisTaxpayer
import models.{NormalMode, Scheme}
import models.UserAnswers
import models.contractordetails.{ContractorDetailsFinalValidation, ContractorDetailsValidationTarget}
import org.jsoup.Jsoup
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{never, verify, when}
import org.mockito.ArgumentCaptor
import org.scalatestplus.mockito.MockitoSugar
import pages.contractordetails.{ContractorDetailsValidationTargetPage, ContractorSchemePage, ContractorUtrPage, EnterContractorEmailAddressPage, SchemeNamePage}
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.{CisIdQuery, ContractorDetailsCisIdQuery}
import repositories.SessionRepository
import services.{CisManageService, ContractorDetailsFinalValidationService}
import uk.gov.hmrc.http.HeaderCarrier

import java.util.UUID
import scala.concurrent.Future

class ContractorDetailsFinalValidationControllerSpec extends WithFakeCisTaxpayer with MockitoSugar {

  private val fileStandardReturnUrl =
    "http://localhost:6993/construction-industry-scheme/monthly-return/file-your-monthly-return"

  private val fileNilReturnUrl =
    "http://localhost:6993/construction-industry-scheme/monthly-return/file-your-nil-return"

  private val cisReturnDashboardUrl =
    "http://localhost:6996/construction-industry-scheme/management/org/manage-construction-industry-scheme-account"

  private val scheme =
    Scheme(
      schemeId = 1,
      instanceId = "cisId",
      accountsOfficeReference = "123 PA 87654321",
      taxOfficeNumber = "123",
      taxOfficeReference = "45678"
    )

  private val flowId =
    UUID.fromString("11111111-1111-1111-1111-111111111111")

  private val id    = flowId.toString
  private val cisId = "AB12"

  private def scopedAnswers(target: ContractorDetailsValidationTarget): UserAnswers =
    emptyUserAnswers
      .set(ContractorDetailsCisIdQuery(id), cisId)
      .success
      .value
      .setOrException(ContractorDetailsValidationTargetPage(id), target)

  private def app(
    userAnswers: UserAnswers,
    finalValidationService: ContractorDetailsFinalValidationService,
    isAgent: Boolean = false
  ) = {
    val mockCisManageService  = mock[CisManageService]
    val mockSessionRepository = mock[SessionRepository]

    when(mockCisManageService.ensureCisIdInUserAnswers(any[UserAnswers])(any[HeaderCarrier]))
      .thenReturn(Future.successful(userAnswers))
    when(mockSessionRepository.set(any())).thenReturn(Future.successful(true))

    applicationBuilder(userAnswers = Some(userAnswers), isAgent = isAgent)
      .configure("urls.cisReturnDashboard" -> cisReturnDashboardUrl)
      .configure("urls.fileStandardReturn" -> fileStandardReturnUrl)
      .configure("urls.fileNilReturn" -> fileNilReturnUrl)
      .overrides(
        bind[ContractorDetailsFinalValidationService].toInstance(finalValidationService),
        bind[CisManageService].toInstance(mockCisManageService),
        bind[SessionRepository].toInstance(mockSessionRepository)
      )
      .build()
  }

  "ContractorDetailsFinalValidationController" - {

    "must redirect to review contractor details when file monthly return validations fail" in {
      val userAnswers =
        emptyUserAnswers
          .set(CisIdQuery, "cisId")
          .success
          .value

      val mockFinalValidationService =
        mock[ContractorDetailsFinalValidationService]

      when(
        mockFinalValidationService.refreshAndValidate(
          any[UserAnswers],
          any[ContractorDetailsValidationTarget]
        )(any[HeaderCarrier])
      ).thenReturn(
        Future.successful((userAnswers, ContractorDetailsFinalValidation(false, true, true)))
      )

      val application = app(userAnswers, mockFinalValidationService)

      running(application) {
        val result =
          route(
            application,
            FakeRequest(GET, routes.ContractorDetailsFinalValidationController.startFileMonthlyReturn().url)
          ).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          routes.ContractorDetailsFinalValidationController.onPageLoad().url
      }
    }

    "must redirect to nil return target when file nil return validations pass" in {
      val userAnswers =
        emptyUserAnswers
          .set(CisIdQuery, "cisId")
          .success
          .value

      val mockFinalValidationService =
        mock[ContractorDetailsFinalValidationService]

      when(
        mockFinalValidationService.refreshAndValidate(
          any[UserAnswers],
          any[ContractorDetailsValidationTarget]
        )(any[HeaderCarrier])
      ).thenReturn(
        Future.successful((userAnswers, ContractorDetailsFinalValidation(true, true, true)))
      )

      val application = app(userAnswers, mockFinalValidationService)

      running(application) {
        val result =
          route(
            application,
            FakeRequest(GET, routes.ContractorDetailsFinalValidationController.startFileNilReturn().url)
          ).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe fileNilReturnUrl
      }
    }

    "must redirect to standard return target when file monthly return validations pass" in {
      val userAnswers =
        emptyUserAnswers
          .set(CisIdQuery, "cisId")
          .success
          .value

      val mockFinalValidationService =
        mock[ContractorDetailsFinalValidationService]

      when(
        mockFinalValidationService.refreshAndValidate(
          any[UserAnswers],
          any[ContractorDetailsValidationTarget]
        )(any[HeaderCarrier])
      ).thenReturn(
        Future.successful((userAnswers, ContractorDetailsFinalValidation(true, true, true)))
      )

      val application = app(userAnswers, mockFinalValidationService)

      running(application) {
        val result =
          route(
            application,
            FakeRequest(GET, routes.ContractorDetailsFinalValidationController.startFileMonthlyReturn().url)
          ).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe fileStandardReturnUrl
      }
    }

    "must render the return to CIS account link with the configured URL" in {
      val userAnswers =
        emptyUserAnswers
          .set(
            ContractorDetailsValidationTargetPage,
            ContractorDetailsValidationTarget.VerifySubcontractors
          )
          .success
          .value

      val mockFinalValidationService =
        mock[ContractorDetailsFinalValidationService]

      when(mockFinalValidationService.validate(any[UserAnswers]))
        .thenReturn(ContractorDetailsFinalValidation(true, true, true))

      val application = app(userAnswers, mockFinalValidationService)

      running(application) {
        val result =
          route(
            application,
            FakeRequest(
              GET,
              routes.ContractorDetailsFinalValidationController.onPageLoad().url
            )
          ).value

        val body = contentAsString(result)

        status(result) mustBe OK
        body must include("Return to CIS account")
        body must include(cisReturnDashboardUrl)
      }
    }

    "must render incomplete tasks with links and disable the final action" in {
      val userAnswers =
        emptyUserAnswers
          .set(ContractorDetailsValidationTargetPage, ContractorDetailsValidationTarget.VerifySubcontractors)
          .success
          .value

      val mockFinalValidationService =
        mock[ContractorDetailsFinalValidationService]

      when(mockFinalValidationService.validate(any[UserAnswers]))
        .thenReturn(ContractorDetailsFinalValidation(false, false, false))

      val application = app(userAnswers, mockFinalValidationService)

      running(application) {
        val result =
          route(
            application,
            FakeRequest(GET, routes.ContractorDetailsFinalValidationController.onPageLoad().url)
          ).value

        val body = contentAsString(result)

        status(result) mustBe OK
        body must include("Unique Taxpayer Reference")
        body must include("Scheme name")
        body must include("Email address")
        body must include("Cannot start yet")
        body must include("/contractor-details/enter-contractor-utr")
        body must include("/construction-industry-scheme/contractor-details/enter-contractors-scheme-name")
        body must include("/contractor-details/enter-contractor-email-address")
      }
    }

    "must not render links for complete tasks when some contractor details are incomplete" in {
      val userAnswers =
        emptyUserAnswers
          .set(ContractorDetailsValidationTargetPage, ContractorDetailsValidationTarget.FileMonthlyReturn)
          .success
          .value

      val mockFinalValidationService =
        mock[ContractorDetailsFinalValidationService]

      when(mockFinalValidationService.validate(any[UserAnswers]))
        .thenReturn(
          ContractorDetailsFinalValidation(utrComplete = true, schemeNameComplete = false, emailComplete = true)
        )

      val application = app(userAnswers, mockFinalValidationService)

      running(application) {
        val result =
          route(
            application,
            FakeRequest(GET, routes.ContractorDetailsFinalValidationController.onPageLoad().url)
          ).value

        val doc = Jsoup.parse(contentAsString(result))

        status(result) mustBe OK
        doc.select("a#contractor-utr").isEmpty mustBe true
        doc.select("span#contractor-utr").text() mustBe "Unique Taxpayer Reference"
        doc.select("a#scheme-name").attr("href") mustBe
          "/construction-industry-scheme/contractor-details/enter-contractors-scheme-name"
        doc.select("a#contractor-email").isEmpty mustBe true
        doc.select("span#contractor-email").text() mustBe "Email address"
      }
    }

    "must update scheme and redirect to verification target when all tasks are complete" in {
      val userAnswers =
        emptyUserAnswers
          .set(ContractorDetailsValidationTargetPage, ContractorDetailsValidationTarget.VerifySubcontractors)
          .success
          .value
          .set(ContractorSchemePage, scheme)
          .success
          .value
          .set(ContractorUtrPage, "1234567890")
          .success
          .value
          .set(SchemeNamePage, "Scheme")
          .success
          .value
          .set(EnterContractorEmailAddressPage, "test@example.com")
          .success
          .value

      val mockFinalValidationService =
        mock[ContractorDetailsFinalValidationService]

      when(mockFinalValidationService.validate(any[UserAnswers]))
        .thenReturn(ContractorDetailsFinalValidation(true, true, true))
      when(mockFinalValidationService.updateSchemeFromAnswers(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(()))

      val application = app(userAnswers, mockFinalValidationService)

      running(application) {
        val result =
          route(
            application,
            FakeRequest(GET, routes.ContractorDetailsFinalValidationController.onContinue().url)
          ).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.NewestVerificationBatchController.onPageLoad().url
      }

      verify(mockFinalValidationService).updateSchemeFromAnswers(any[UserAnswers])(any[HeaderCarrier])
    }

    "must update scheme and redirect to standard return target when final action is clicked" in {
      val userAnswers =
        emptyUserAnswers
          .set(ContractorDetailsValidationTargetPage, ContractorDetailsValidationTarget.FileMonthlyReturn)
          .success
          .value
          .set(ContractorSchemePage, scheme)
          .success
          .value
          .set(ContractorUtrPage, "1234567890")
          .success
          .value
          .set(SchemeNamePage, "Scheme")
          .success
          .value
          .set(EnterContractorEmailAddressPage, "test@example.com")
          .success
          .value

      val mockFinalValidationService =
        mock[ContractorDetailsFinalValidationService]

      when(mockFinalValidationService.validate(any[UserAnswers]))
        .thenReturn(ContractorDetailsFinalValidation(true, true, true))
      when(mockFinalValidationService.updateSchemeFromAnswers(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(()))

      val application = app(userAnswers, mockFinalValidationService)

      running(application) {
        val result =
          route(
            application,
            FakeRequest(GET, routes.ContractorDetailsFinalValidationController.onContinue().url)
          ).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe fileStandardReturnUrl
      }

      verify(mockFinalValidationService).updateSchemeFromAnswers(any[UserAnswers])(any[HeaderCarrier])
    }

    "must update scheme and redirect to nil return target when final action is clicked" in {
      val userAnswers =
        emptyUserAnswers
          .set(ContractorDetailsValidationTargetPage, ContractorDetailsValidationTarget.FileNilReturn)
          .success
          .value
          .set(ContractorSchemePage, scheme)
          .success
          .value
          .set(ContractorUtrPage, "1234567890")
          .success
          .value
          .set(SchemeNamePage, "Scheme")
          .success
          .value
          .set(EnterContractorEmailAddressPage, "test@example.com")
          .success
          .value

      val mockFinalValidationService =
        mock[ContractorDetailsFinalValidationService]

      when(mockFinalValidationService.validate(any[UserAnswers]))
        .thenReturn(ContractorDetailsFinalValidation(true, true, true))
      when(mockFinalValidationService.updateSchemeFromAnswers(any[UserAnswers])(any[HeaderCarrier]))
        .thenReturn(Future.successful(()))

      val application = app(userAnswers, mockFinalValidationService)

      running(application) {
        val result =
          route(
            application,
            FakeRequest(GET, routes.ContractorDetailsFinalValidationController.onContinue().url)
          ).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe fileNilReturnUrl
      }

      verify(mockFinalValidationService).updateSchemeFromAnswers(any[UserAnswers])(any[HeaderCarrier])
    }

    "must render review contractor details for a GET with id" in {
      val flowId      = UUID.fromString("11111111-1111-1111-1111-111111111111")
      val userAnswers =
        emptyUserAnswers
          .set(
            ContractorDetailsValidationTargetPage(flowId.toString),
            ContractorDetailsValidationTarget.ReviewUnmatchedSubcontractors
          )
          .success
          .value
          .set(ContractorDetailsCisIdQuery(flowId.toString), "AB12")
          .success
          .value

      val mockFinalValidationService =
        mock[ContractorDetailsFinalValidationService]

      when(mockFinalValidationService.validateWithId(any[UserAnswers], any[UUID]))
        .thenReturn(ContractorDetailsFinalValidation(true, true, true))

      val application = app(userAnswers, mockFinalValidationService)

      running(application) {
        val result =
          route(
            application,
            FakeRequest(GET, routes.ContractorDetailsFinalValidationController.onPageLoadWithId(flowId).url)
          ).value

        status(result) mustBe OK
      }
    }

    "must update scheme and redirect to unmatched routing with id when final action is clicked" in {
      val flowId      = UUID.fromString("11111111-1111-1111-1111-111111111111")
      val userAnswers =
        emptyUserAnswers
          .set(
            ContractorDetailsValidationTargetPage(flowId.toString),
            ContractorDetailsValidationTarget.ReviewUnmatchedSubcontractors
          )
          .success
          .value
          .set(ContractorDetailsCisIdQuery(flowId.toString), "AB12")
          .success
          .value

      val mockFinalValidationService =
        mock[ContractorDetailsFinalValidationService]

      when(mockFinalValidationService.validateWithId(any[UserAnswers], any[UUID]))
        .thenReturn(ContractorDetailsFinalValidation(true, true, true))
      when(mockFinalValidationService.updateSchemeFromAnswersWithId(any[UserAnswers], any[UUID])(any[HeaderCarrier]))
        .thenReturn(Future.successful(()))

      val application = app(userAnswers, mockFinalValidationService)

      running(application) {
        val result =
          route(
            application,
            FakeRequest(GET, routes.ContractorDetailsFinalValidationController.onContinueWithId(flowId).url)
          ).value

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          controllers.verify.routes.ReviewUnmatchedSubcontractorsRoutingController.onPageLoadWithId(flowId).url
      }

      verify(mockFinalValidationService).updateSchemeFromAnswersWithId(any[UserAnswers], any[UUID])(any[HeaderCarrier])
    }

    "ContractorDetailsFinalValidationController with id" - {

      Seq(
        (
          "monthly return",
          ContractorDetailsValidationTarget.FileMonthlyReturn,
          () => routes.ContractorDetailsFinalValidationController.startFileMonthlyReturnWithId(cisId)
        ),
        (
          "nil return",
          ContractorDetailsValidationTarget.FileNilReturn,
          () => routes.ContractorDetailsFinalValidationController.startFileNilReturnWithId(cisId)
        ),
        (
          "verify subcontractors",
          ContractorDetailsValidationTarget.VerifySubcontractors,
          () => routes.ContractorDetailsFinalValidationController.startVerifySubcontractorsWithId(cisId)
        )
      ).foreach { case (journey, target, startRoute) =>
        s"must initialise a scoped $journey journey and redirect to review contractor details when validations fail" in {
          val mockFinalValidationService =
            mock[ContractorDetailsFinalValidationService]

          when(
            mockFinalValidationService.refreshAndValidateWithId(
              any[UserAnswers],
              any[ContractorDetailsValidationTarget],
              any[UUID]
            )(any[HeaderCarrier])
          ).thenReturn(
            Future.successful(
              (emptyUserAnswers, ContractorDetailsFinalValidation(false, true, true))
            )
          )

          val application = app(emptyUserAnswers, mockFinalValidationService)

          running(application) {
            val result =
              route(
                application,
                FakeRequest(GET, startRoute().url)
              ).value

            status(result) mustBe SEE_OTHER

            val answersCaptor =
              ArgumentCaptor.forClass(classOf[UserAnswers])

            val targetCaptor =
              ArgumentCaptor.forClass(classOf[ContractorDetailsValidationTarget])

            val flowIdCaptor =
              ArgumentCaptor.forClass(classOf[UUID])

            verify(mockFinalValidationService).refreshAndValidateWithId(
              answersCaptor.capture(),
              targetCaptor.capture(),
              flowIdCaptor.capture()
            )(any[HeaderCarrier])

            val generatedFlowId = flowIdCaptor.getValue

            answersCaptor.getValue
              .get(ContractorDetailsCisIdQuery(generatedFlowId.toString)) mustBe Some(cisId)

            targetCaptor.getValue mustBe target

            redirectLocation(result).value mustBe
              routes.ContractorDetailsFinalValidationController
                .onPageLoadWithId(generatedFlowId)
                .url
          }
        }
      }

      "onPageLoadWithId must redirect to journey recovery when the flow has no cisId" in {
        val userAnswers =
          emptyUserAnswers
            .setOrException(
              ContractorDetailsValidationTargetPage(id),
              ContractorDetailsValidationTarget.FileMonthlyReturn
            )

        val mockFinalValidationService =
          mock[ContractorDetailsFinalValidationService]

        val application = app(userAnswers, mockFinalValidationService)

        running(application) {
          val result = route(
            application,
            FakeRequest(
              GET,
              routes.ContractorDetailsFinalValidationController
                .onPageLoadWithId(flowId)
                .url
            )
          ).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            controllers.routes.JourneyRecoveryController.onPageLoad().url

          verify(mockFinalValidationService, never())
            .validateWithId(any[UserAnswers], any[UUID])
        }
      }

      "onPageLoadWithId must redirect to journey recovery when the flow's cisId is not authorised" in {
        val userAnswers =
          scopedAnswers(ContractorDetailsValidationTarget.FileMonthlyReturn)
            .set(ContractorDetailsCisIdQuery(id), "otherClient")
            .success
            .value

        val mockFinalValidationService =
          mock[ContractorDetailsFinalValidationService]

        val application = app(userAnswers, mockFinalValidationService)

        running(application) {
          val result = route(
            application,
            FakeRequest(
              GET,
              routes.ContractorDetailsFinalValidationController
                .onPageLoadWithId(flowId)
                .url
            )
          ).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            controllers.routes.JourneyRecoveryController.onPageLoad().url

          verify(mockFinalValidationService, never())
            .validateWithId(any[UserAnswers], any[UUID])
        }
      }

      "onContinueWithId must not update the scheme when the flow's cisId is not authorised" in {
        val userAnswers =
          scopedAnswers(ContractorDetailsValidationTarget.FileMonthlyReturn)
            .set(ContractorDetailsCisIdQuery(id), "otherClient")
            .success
            .value

        val mockFinalValidationService =
          mock[ContractorDetailsFinalValidationService]

        when(mockFinalValidationService.validateWithId(any[UserAnswers], any[UUID]))
          .thenReturn(ContractorDetailsFinalValidation(true, true, true))

        val application = app(userAnswers, mockFinalValidationService)

        running(application) {
          val result = route(
            application,
            FakeRequest(
              GET,
              routes.ContractorDetailsFinalValidationController
                .onContinueWithId(flowId)
                .url
            )
          ).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            controllers.routes.JourneyRecoveryController.onPageLoad().url

          verify(mockFinalValidationService, never())
            .validateWithId(any[UserAnswers], any[UUID])

          verify(mockFinalValidationService, never())
            .updateSchemeFromAnswersWithId(
              any[UserAnswers],
              any[UUID]
            )(any[HeaderCarrier])
        }
      }

      "onPageLoadWithId must return OK when the flow's cisId is authorised" in {
        val service = mock[ContractorDetailsFinalValidationService]
        when(service.validateWithId(any[UserAnswers], any[UUID]))
          .thenReturn(ContractorDetailsFinalValidation(true, true, true))

        val application = app(
          scopedAnswers(ContractorDetailsValidationTarget.FileMonthlyReturn),
          service
        )

        running(application) {
          val result =
            route(
              application,
              FakeRequest(GET, routes.ContractorDetailsFinalValidationController.onPageLoadWithId(flowId).url)
            ).value

          status(result) mustBe OK
        }
      }

      "must redirect to scoped verify journey when contractor validations pass" in {
        val mockFinalValidationService =
          mock[ContractorDetailsFinalValidationService]

        when(
          mockFinalValidationService.refreshAndValidateWithId(
            any[UserAnswers],
            any[ContractorDetailsValidationTarget],
            any[UUID]
          )(any[HeaderCarrier])
        ).thenAnswer { invocation =>
          Future.successful(
            (
              invocation.getArgument[UserAnswers](0),
              ContractorDetailsFinalValidation(true, true, true)
            )
          )
        }

        val application = app(emptyUserAnswers, mockFinalValidationService)

        running(application) {
          val result = route(
            application,
            FakeRequest(
              GET,
              routes.ContractorDetailsFinalValidationController
                .startVerifySubcontractorsWithId(cisId)
                .url
            )
          ).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe
            controllers.verify.routes.NewestVerificationBatchController
              .onPageLoadStart(cisId)
              .url
        }
      }

      "must update scheme and redirect to scoped verify journey when all tasks are complete" in {
        val userAnswers =
          scopedAnswers(ContractorDetailsValidationTarget.VerifySubcontractors)

        val mockFinalValidationService =
          mock[ContractorDetailsFinalValidationService]

        when(mockFinalValidationService.validateWithId(any[UserAnswers], any[UUID]))
          .thenReturn(ContractorDetailsFinalValidation(true, true, true))

        when(
          mockFinalValidationService.updateSchemeFromAnswersWithId(
            any[UserAnswers],
            any[UUID]
          )(any[HeaderCarrier])
        ).thenReturn(Future.successful(()))

        val application = app(userAnswers, mockFinalValidationService)

        running(application) {
          val result = route(
            application,
            FakeRequest(
              GET,
              routes.ContractorDetailsFinalValidationController
                .onContinueWithId(flowId)
                .url
            )
          ).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe
            controllers.verify.routes.NewestVerificationBatchController
              .onPageLoadStart(cisId)
              .url
        }

        verify(mockFinalValidationService).updateSchemeFromAnswersWithId(
          any[UserAnswers],
          any[UUID]
        )(any[HeaderCarrier])
      }

      "must render scoped correction links when contractor details are incomplete" in {
        val userAnswers =
          scopedAnswers(ContractorDetailsValidationTarget.FileMonthlyReturn)

        val mockFinalValidationService =
          mock[ContractorDetailsFinalValidationService]

        when(mockFinalValidationService.validateWithId(any[UserAnswers], any[UUID]))
          .thenReturn(ContractorDetailsFinalValidation(false, false, false))

        val application = app(userAnswers, mockFinalValidationService)

        running(application) {
          val result =
            route(
              application,
              FakeRequest(
                GET,
                routes.ContractorDetailsFinalValidationController.onPageLoadWithId(flowId).url
              )
            ).value

          val doc = Jsoup.parse(contentAsString(result))

          status(result) mustBe OK

          doc.select("a#contractor-utr").attr("href") mustBe
            controllers.contractordetails.routes.ContractorUtrController
              .onPageLoadWithId(flowId, NormalMode)
              .url

          doc.select("a#scheme-name").attr("href") mustBe
            controllers.contractordetails.routes.SchemeNameController
              .onPageLoadWithId(flowId, NormalMode)
              .url

          doc.select("a#contractor-email").attr("href") mustBe
            controllers.contractordetails.routes.EnterContractorEmailAddressController
              .onPageLoadWithId(flowId, NormalMode)
              .url

          doc.select("a#final-action").isEmpty mustBe true

          doc.select("#final-action-status").text() mustBe "Cannot start yet"

          doc.select("a:containsOwn(Return to CIS account)").attr("href") mustBe
            applicationConfig.constructionIndustryOrgAccountUrl
        }
      }

      "must render the scoped final action link when contractor details are complete" in {
        val userAnswers =
          scopedAnswers(ContractorDetailsValidationTarget.FileMonthlyReturn)

        val mockFinalValidationService =
          mock[ContractorDetailsFinalValidationService]

        when(mockFinalValidationService.validateWithId(any[UserAnswers], any[UUID]))
          .thenReturn(ContractorDetailsFinalValidation(true, true, true))

        val application = app(userAnswers, mockFinalValidationService)

        running(application) {
          val result =
            route(
              application,
              FakeRequest(
                GET,
                routes.ContractorDetailsFinalValidationController.onPageLoadWithId(flowId).url
              )
            ).value

          val doc = Jsoup.parse(contentAsString(result))

          status(result) mustBe OK

          doc.select("a#contractor-utr").isEmpty mustBe true
          doc.select("a#scheme-name").isEmpty mustBe true
          doc.select("a#contractor-email").isEmpty mustBe true

          doc.select("a#final-action").attr("href") mustBe
            routes.ContractorDetailsFinalValidationController
              .onContinueWithId(flowId)
              .url
        }
      }

      "must redirect to JourneyRecovery when the scoped validation target is missing" in {
        val userAnswers =
          emptyUserAnswers
            .set(ContractorDetailsCisIdQuery(id), cisId)
            .success
            .value
            .setOrException(
              ContractorDetailsValidationTargetPage,
              ContractorDetailsValidationTarget.FileMonthlyReturn
            )

        val mockFinalValidationService =
          mock[ContractorDetailsFinalValidationService]

        val application = app(userAnswers, mockFinalValidationService)

        running(application) {
          val result =
            route(
              application,
              FakeRequest(
                GET,
                routes.ContractorDetailsFinalValidationController.onPageLoadWithId(flowId).url
              )
            ).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }
  }
}
