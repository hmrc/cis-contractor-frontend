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
import config.FrontendAppConfig
import models.UserAnswers
import models.finalvalidation.*
import models.JourneyNamespace.SubcontractorFinalValidation
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, verifyNoInteractions, when}
import org.mockito.ArgumentCaptor
import org.scalatestplus.mockito.MockitoSugar.mock
import pages.finalvalidation.*
import queries.CisIdQuery
import play.api.inject.bind
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.FinalValidationHandoffService
import services.finalvalidation.*
import uk.gov.hmrc.http.HeaderCarrier

import java.util.UUID
import scala.concurrent.Future
import scala.util.Success

class FinalValidationCompleteControllerSpec extends WithFakeCisTaxpayer {

  private val instanceId        = "1"
  private val draftId           = "draft-id"
  private val otherDraftId      = "other-draft-id"
  private val handoffId         = "handoff-id"
  private val subcontractorId   = 101L
  private val subbieResourceRef = 100L

  private val payload =
    FinalValidationHandoffPayload(
      draftId = draftId,
      instanceId = instanceId,
      subcontractorId = subcontractorId,
      subbieResourceRef = subbieResourceRef,
      field = FinalValidationField.TradingName,
      changeTarget = FinalValidationChangeTarget.TradingName
    )

  private val correction =
    FinalValidationCorrection(
      subcontractorId = subcontractorId,
      changeTarget = FinalValidationChangeTarget.TradingName,
      patch = FinalValidationSubcontractorPatch(
        tradingName = Some("Updated Trading Name")
      )
    )

  private val updatedDraft =
    Json
      .obj(
        "subcontractors" -> Json.arr()
      )
      .as[FinalValidationDraft]

  private def finalValidationCompleteRoute =
    routes.FinalValidationCompleteController
      .onPageLoad()
      .url

  private def applicationWith(
    userAnswers: Option[UserAnswers],
    finalValidationHandoffService: FinalValidationHandoffService,
    finalValidationDraftService: FinalValidationDraftService,
    correctionBuilder: FinalValidationCorrectionBuilder
  ) =
    applicationBuilder(userAnswers = userAnswers)
      .configure(
        "play.http.context" -> "/"
      )
      .overrides(
        bind[FinalValidationHandoffService]
          .toInstance(finalValidationHandoffService),
        bind[FinalValidationDraftService]
          .toInstance(finalValidationDraftService),
        bind[FinalValidationCorrectionBuilder]
          .toInstance(correctionBuilder)
      )
      .build()

  private val scopedCisId   = "AB12"
  private val scopedDraftId = "scoped-draft-id"
  private val flowId        = UUID.fromString("11111111-1111-1111-1111-111111111111")
  private val id            = flowId.toString
  private val otherId       = "22222222-2222-2222-2222-222222222222"

  private val scopedPayload =
    payload.copy(
      draftId = scopedDraftId,
      instanceId = scopedCisId,
      flowId = Some(id)
    )

  private def scopedFinalValidationCompleteRoute =
    routes.FinalValidationCompleteController.onPageLoadWithId(flowId).url

  private def scopedVerifyUserAnswers: UserAnswers =
    userAnswersWithCisId
      .setOrException(FinalValidationContextPage, FinalValidationContext.VerifySubcontractor)
      .setOrException(VerifyFinalValidationPayloadPage, payload)
      .setOrException(FinalValidationDraftIdPage, draftId)
      .set(CisIdQuery(id, SubcontractorFinalValidation), scopedCisId)
      .success
      .value
      .setOrException(FinalValidationContextPage(id), FinalValidationContext.VerifySubcontractor)
      .setOrException(VerifyFinalValidationPayloadPage(id), scopedPayload)
      .setOrException(FinalValidationDraftIdPage(id), scopedDraftId)

  "FinalValidationCompleteController.onPageLoad" - {

    "when the context is VerifySubcontractor" - {

      "must update the correction and redirect to Update Subcontractor Details" in {
        val finalValidationHandoffService =
          mock[FinalValidationHandoffService]

        val finalValidationDraftService =
          mock[FinalValidationDraftService]

        val correctionBuilder =
          mock[FinalValidationCorrectionBuilder]

        val userAnswers =
          emptyUserAnswers
            .setOrException(
              FinalValidationContextPage,
              FinalValidationContext.VerifySubcontractor
            )
            .setOrException(
              VerifyFinalValidationPayloadPage,
              payload
            )
            .setOrException(
              FinalValidationDraftIdPage,
              draftId
            )

        when(
          correctionBuilder.build(
            userAnswers,
            payload
          )
        ).thenReturn(
          Success(correction)
        )

        when(
          finalValidationDraftService.updateCorrection(
            any[String],
            any[String],
            any[FinalValidationCorrection]
          )(any[HeaderCarrier])
        ).thenReturn(
          Future.successful(updatedDraft)
        )

        val application =
          applicationWith(
            userAnswers = Some(userAnswers),
            finalValidationHandoffService = finalValidationHandoffService,
            finalValidationDraftService = finalValidationDraftService,
            correctionBuilder = correctionBuilder
          )

        running(application) {
          val request =
            FakeRequest(
              GET,
              finalValidationCompleteRoute
            )

          val result =
            route(application, request).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            routes.UpdateSubcontractorDetailsController
              .onPageLoad(subcontractorId)
              .url

          verify(correctionBuilder)
            .build(
              userAnswers,
              payload
            )

          verify(finalValidationDraftService)
            .updateCorrection(
              any[String],
              any[String],
              any[FinalValidationCorrection]
            )(any[HeaderCarrier])
        }
      }

      "must redirect to Journey Recovery when the payload draft id does not match the session draft id" in {
        val finalValidationHandoffService =
          mock[FinalValidationHandoffService]

        val finalValidationDraftService =
          mock[FinalValidationDraftService]

        val correctionBuilder =
          mock[FinalValidationCorrectionBuilder]

        val userAnswers =
          emptyUserAnswers
            .setOrException(
              FinalValidationContextPage,
              FinalValidationContext.VerifySubcontractor
            )
            .setOrException(
              VerifyFinalValidationPayloadPage,
              payload
            )
            .setOrException(
              FinalValidationDraftIdPage,
              otherDraftId
            )

        val application =
          applicationWith(
            userAnswers = Some(userAnswers),
            finalValidationHandoffService = finalValidationHandoffService,
            finalValidationDraftService = finalValidationDraftService,
            correctionBuilder = correctionBuilder
          )

        running(application) {
          val request =
            FakeRequest(
              GET,
              finalValidationCompleteRoute
            )

          val result =
            route(application, request).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            controllers.routes.JourneyRecoveryController
              .onPageLoad()
              .url

          verifyNoInteractions(
            correctionBuilder,
            finalValidationDraftService
          )
        }
      }

      "must redirect to Journey Recovery when the payload is missing" in {
        val finalValidationHandoffService =
          mock[FinalValidationHandoffService]

        val finalValidationDraftService =
          mock[FinalValidationDraftService]

        val correctionBuilder =
          mock[FinalValidationCorrectionBuilder]

        val userAnswers =
          emptyUserAnswers
            .setOrException(
              FinalValidationContextPage,
              FinalValidationContext.VerifySubcontractor
            )
            .setOrException(
              FinalValidationDraftIdPage,
              draftId
            )

        val application =
          applicationWith(
            userAnswers = Some(userAnswers),
            finalValidationHandoffService = finalValidationHandoffService,
            finalValidationDraftService = finalValidationDraftService,
            correctionBuilder = correctionBuilder
          )

        running(application) {
          val request =
            FakeRequest(
              GET,
              finalValidationCompleteRoute
            )

          val result =
            route(application, request).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            controllers.routes.JourneyRecoveryController
              .onPageLoad()
              .url

          verifyNoInteractions(
            correctionBuilder,
            finalValidationDraftService
          )
        }
      }

      "must redirect to Journey Recovery when the draft id is missing" in {
        val finalValidationHandoffService =
          mock[FinalValidationHandoffService]

        val finalValidationDraftService =
          mock[FinalValidationDraftService]

        val correctionBuilder =
          mock[FinalValidationCorrectionBuilder]

        val userAnswers =
          emptyUserAnswers
            .setOrException(
              FinalValidationContextPage,
              FinalValidationContext.VerifySubcontractor
            )
            .setOrException(
              VerifyFinalValidationPayloadPage,
              payload
            )

        val application =
          applicationWith(
            userAnswers = Some(userAnswers),
            finalValidationHandoffService = finalValidationHandoffService,
            finalValidationDraftService = finalValidationDraftService,
            correctionBuilder = correctionBuilder
          )

        running(application) {
          val request =
            FakeRequest(
              GET,
              finalValidationCompleteRoute
            )

          val result =
            route(application, request).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            controllers.routes.JourneyRecoveryController
              .onPageLoad()
              .url

          verifyNoInteractions(
            correctionBuilder,
            finalValidationDraftService
          )
        }
      }
    }

    "when the context is MonthlyReturn" - {

      "must update the correction and redirect to the CIS frontend return URL" in {
        val finalValidationHandoffService =
          mock[FinalValidationHandoffService]

        val finalValidationDraftService =
          mock[FinalValidationDraftService]

        val correctionBuilder =
          mock[FinalValidationCorrectionBuilder]

        val userAnswers =
          emptyUserAnswers
            .setOrException(
              FinalValidationContextPage,
              FinalValidationContext.MonthlyReturn
            )
            .setOrException(
              FinalValidationHandoffPage,
              handoffId
            )
            .setOrException(
              FinalValidationDraftIdPage,
              draftId
            )

        when(
          finalValidationHandoffService.getPayload(
            any[String]
          )(any[HeaderCarrier])
        ).thenReturn(
          Future.successful(
            Some(payload)
          )
        )

        when(
          correctionBuilder.build(
            userAnswers,
            payload
          )
        ).thenReturn(
          Success(correction)
        )

        when(
          finalValidationDraftService.updateCorrection(
            any[String],
            any[String],
            any[FinalValidationCorrection]
          )(any[HeaderCarrier])
        ).thenReturn(
          Future.successful(updatedDraft)
        )

        val application =
          applicationWith(
            userAnswers = Some(userAnswers),
            finalValidationHandoffService = finalValidationHandoffService,
            finalValidationDraftService = finalValidationDraftService,
            correctionBuilder = correctionBuilder
          )

        running(application) {
          val request =
            FakeRequest(
              GET,
              finalValidationCompleteRoute
            )

          val result =
            route(application, request).value

          val appConfig =
            application.injector
              .instanceOf[FrontendAppConfig]

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            appConfig.cisFrontendFinalValidationReturnUrl(
              handoffId
            )

          verify(correctionBuilder)
            .build(
              userAnswers,
              payload
            )

          verify(finalValidationDraftService)
            .updateCorrection(
              any[String],
              any[String],
              any[FinalValidationCorrection]
            )(any[HeaderCarrier])
        }
      }

      "must redirect to Journey Recovery when the handoff does not exist" in {
        val finalValidationHandoffService =
          mock[FinalValidationHandoffService]

        val finalValidationDraftService =
          mock[FinalValidationDraftService]

        val correctionBuilder =
          mock[FinalValidationCorrectionBuilder]

        val userAnswers =
          emptyUserAnswers
            .setOrException(
              FinalValidationContextPage,
              FinalValidationContext.MonthlyReturn
            )
            .setOrException(
              FinalValidationHandoffPage,
              handoffId
            )
            .setOrException(
              FinalValidationDraftIdPage,
              draftId
            )

        when(
          finalValidationHandoffService.getPayload(
            any[String]
          )(any[HeaderCarrier])
        ).thenReturn(
          Future.successful(None)
        )

        val application =
          applicationWith(
            userAnswers = Some(userAnswers),
            finalValidationHandoffService = finalValidationHandoffService,
            finalValidationDraftService = finalValidationDraftService,
            correctionBuilder = correctionBuilder
          )

        running(application) {
          val request =
            FakeRequest(
              GET,
              finalValidationCompleteRoute
            )

          val result =
            route(application, request).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            controllers.routes.JourneyRecoveryController
              .onPageLoad()
              .url

          verifyNoInteractions(
            correctionBuilder,
            finalValidationDraftService
          )
        }
      }

      "must redirect to Journey Recovery when the payload draft id does not match the session draft id" in {
        val finalValidationHandoffService =
          mock[FinalValidationHandoffService]

        val finalValidationDraftService =
          mock[FinalValidationDraftService]

        val correctionBuilder =
          mock[FinalValidationCorrectionBuilder]

        val userAnswers =
          emptyUserAnswers
            .setOrException(
              FinalValidationContextPage,
              FinalValidationContext.MonthlyReturn
            )
            .setOrException(
              FinalValidationHandoffPage,
              handoffId
            )
            .setOrException(
              FinalValidationDraftIdPage,
              otherDraftId
            )

        when(
          finalValidationHandoffService.getPayload(
            any[String]
          )(any[HeaderCarrier])
        ).thenReturn(
          Future.successful(
            Some(payload)
          )
        )

        val application =
          applicationWith(
            userAnswers = Some(userAnswers),
            finalValidationHandoffService = finalValidationHandoffService,
            finalValidationDraftService = finalValidationDraftService,
            correctionBuilder = correctionBuilder
          )

        running(application) {
          val request =
            FakeRequest(
              GET,
              finalValidationCompleteRoute
            )

          val result =
            route(application, request).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            controllers.routes.JourneyRecoveryController
              .onPageLoad()
              .url

          verifyNoInteractions(
            correctionBuilder,
            finalValidationDraftService
          )
        }
      }

      "must redirect to Journey Recovery when the draft id is missing" in {
        val finalValidationHandoffService =
          mock[FinalValidationHandoffService]

        val finalValidationDraftService =
          mock[FinalValidationDraftService]

        val correctionBuilder =
          mock[FinalValidationCorrectionBuilder]

        val userAnswers =
          emptyUserAnswers
            .setOrException(
              FinalValidationContextPage,
              FinalValidationContext.MonthlyReturn
            )
            .setOrException(
              FinalValidationHandoffPage,
              handoffId
            )

        when(
          finalValidationHandoffService.getPayload(
            any[String]
          )(any[HeaderCarrier])
        ).thenReturn(
          Future.successful(
            Some(payload)
          )
        )

        val application =
          applicationWith(
            userAnswers = Some(userAnswers),
            finalValidationHandoffService = finalValidationHandoffService,
            finalValidationDraftService = finalValidationDraftService,
            correctionBuilder = correctionBuilder
          )

        running(application) {
          val request =
            FakeRequest(
              GET,
              finalValidationCompleteRoute
            )

          val result =
            route(application, request).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            controllers.routes.JourneyRecoveryController
              .onPageLoad()
              .url

          verifyNoInteractions(
            correctionBuilder,
            finalValidationDraftService
          )
        }
      }

      "must redirect to Journey Recovery when the handoff id is missing" in {
        val finalValidationHandoffService =
          mock[FinalValidationHandoffService]

        val finalValidationDraftService =
          mock[FinalValidationDraftService]

        val correctionBuilder =
          mock[FinalValidationCorrectionBuilder]

        val userAnswers =
          emptyUserAnswers
            .setOrException(
              FinalValidationContextPage,
              FinalValidationContext.MonthlyReturn
            )
            .setOrException(
              FinalValidationDraftIdPage,
              draftId
            )

        val application =
          applicationWith(
            userAnswers = Some(userAnswers),
            finalValidationHandoffService = finalValidationHandoffService,
            finalValidationDraftService = finalValidationDraftService,
            correctionBuilder = correctionBuilder
          )

        running(application) {
          val request =
            FakeRequest(
              GET,
              finalValidationCompleteRoute
            )

          val result =
            route(application, request).value

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            controllers.routes.JourneyRecoveryController
              .onPageLoad()
              .url

          verifyNoInteractions(
            finalValidationHandoffService,
            correctionBuilder,
            finalValidationDraftService
          )
        }
      }
    }

    "must redirect to Journey Recovery when the Final Validation context is missing" in {
      val finalValidationHandoffService =
        mock[FinalValidationHandoffService]

      val finalValidationDraftService =
        mock[FinalValidationDraftService]

      val correctionBuilder =
        mock[FinalValidationCorrectionBuilder]

      val application =
        applicationWith(
          userAnswers = Some(emptyUserAnswers),
          finalValidationHandoffService = finalValidationHandoffService,
          finalValidationDraftService = finalValidationDraftService,
          correctionBuilder = correctionBuilder
        )

      running(application) {
        val request =
          FakeRequest(
            GET,
            finalValidationCompleteRoute
          )

        val result =
          route(application, request).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.routes.JourneyRecoveryController
            .onPageLoad()
            .url

        verifyNoInteractions(
          finalValidationHandoffService,
          correctionBuilder,
          finalValidationDraftService
        )
      }
    }

    "must redirect to Journey Recovery when no UserAnswers exist" in {
      val finalValidationHandoffService =
        mock[FinalValidationHandoffService]

      val finalValidationDraftService =
        mock[FinalValidationDraftService]

      val correctionBuilder =
        mock[FinalValidationCorrectionBuilder]

      val application =
        applicationWith(
          userAnswers = None,
          finalValidationHandoffService = finalValidationHandoffService,
          finalValidationDraftService = finalValidationDraftService,
          correctionBuilder = correctionBuilder
        )

      running(application) {
        val request =
          FakeRequest(
            GET,
            finalValidationCompleteRoute
          )

        val result =
          route(application, request).value

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.routes.JourneyRecoveryController
            .onPageLoad()
            .url

        verifyNoInteractions(
          finalValidationHandoffService,
          correctionBuilder,
          finalValidationDraftService
        )
      }
    }
  }

  // Multi-tab
  "FinalValidationCompleteController.onPageLoadWithId" - {

    "when the context is VerifySubcontractor" - {

      "must update the scoped correction and redirect to scoped Update Subcontractor Details" in {
        val finalValidationHandoffService = mock[FinalValidationHandoffService]
        val finalValidationDraftService   = mock[FinalValidationDraftService]
        val correctionBuilder             = mock[FinalValidationCorrectionBuilder]
        val answers                       = scopedVerifyUserAnswers

        when(correctionBuilder.build(answers, scopedPayload, id))
          .thenReturn(Success(correction))

        when(
          finalValidationDraftService.updateCorrection(any[String], any[String], any[FinalValidationCorrection])(
            any[HeaderCarrier]
          )
        )
          .thenReturn(Future.successful(updatedDraft))

        val application = applicationWith(
          userAnswers = Some(answers),
          finalValidationHandoffService = finalValidationHandoffService,
          finalValidationDraftService = finalValidationDraftService,
          correctionBuilder = correctionBuilder
        )

        running(application) {
          val result = route(application, FakeRequest(GET, scopedFinalValidationCompleteRoute)).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe
            routes.UpdateSubcontractorDetailsController.onPageLoadWithId(flowId, subcontractorId).url

          verify(correctionBuilder).build(answers, scopedPayload, id)

          val cisIdCaptor      = ArgumentCaptor.forClass(classOf[String])
          val draftIdCaptor    = ArgumentCaptor.forClass(classOf[String])
          val correctionCaptor = ArgumentCaptor.forClass(classOf[FinalValidationCorrection])

          verify(finalValidationDraftService)
            .updateCorrection(cisIdCaptor.capture(), draftIdCaptor.capture(), correctionCaptor.capture())(
              any[HeaderCarrier]
            )

          cisIdCaptor.getValue mustBe scopedCisId
          draftIdCaptor.getValue mustBe scopedDraftId
          correctionCaptor.getValue mustBe correction

          verifyNoInteractions(finalValidationHandoffService)
        }
      }

      val invalidScopedAnswers: Seq[(String, () => UserAnswers)] = Seq(
        "the scoped payload is missing"                           ->
          (() => scopedVerifyUserAnswers.remove(VerifyFinalValidationPayloadPage(id)).success.value),
        "the scoped draft id is missing"                          ->
          (() => scopedVerifyUserAnswers.remove(FinalValidationDraftIdPage(id)).success.value),
        "the payload draft id does not match the scoped draft id" ->
          (() =>
            scopedVerifyUserAnswers
              .setOrException(VerifyFinalValidationPayloadPage(id), scopedPayload.copy(draftId = otherDraftId))
          ),
        "the payload flow id does not match the scoped flow id"   ->
          (() =>
            scopedVerifyUserAnswers
              .setOrException(VerifyFinalValidationPayloadPage(id), scopedPayload.copy(flowId = Some(otherId)))
          ),
        "the payload flow id is missing"                          ->
          (() =>
            scopedVerifyUserAnswers
              .setOrException(VerifyFinalValidationPayloadPage(id), scopedPayload.copy(flowId = None))
          ),
        "the payload instance id does not match the scoped cisId" ->
          (() =>
            scopedVerifyUserAnswers
              .setOrException(VerifyFinalValidationPayloadPage(id), scopedPayload.copy(instanceId = instanceId))
          ),
        "the scoped cisId is missing"                             ->
          (() => scopedVerifyUserAnswers.remove(CisIdQuery(id, SubcontractorFinalValidation)).success.value),
        "the scoped context is missing"                           ->
          (() => scopedVerifyUserAnswers.remove(FinalValidationContextPage(id)).success.value)
      )

      invalidScopedAnswers.foreach { case (description, answers) =>
        s"must redirect to Journey Recovery when $description" in {
          val finalValidationHandoffService = mock[FinalValidationHandoffService]
          val finalValidationDraftService   = mock[FinalValidationDraftService]
          val correctionBuilder             = mock[FinalValidationCorrectionBuilder]

          val application = applicationWith(
            userAnswers = Some(answers()),
            finalValidationHandoffService = finalValidationHandoffService,
            finalValidationDraftService = finalValidationDraftService,
            correctionBuilder = correctionBuilder
          )

          running(application) {
            val result = route(application, FakeRequest(GET, scopedFinalValidationCompleteRoute)).value

            status(result) mustBe SEE_OTHER
            redirectLocation(result).value mustBe controllers.routes.JourneyRecoveryController.onPageLoad().url

            verifyNoInteractions(finalValidationHandoffService, correctionBuilder, finalValidationDraftService)
          }
        }
      }
    }

    "when the context is MonthlyReturn" - {

      "must update the scoped correction and redirect to the scoped CIS frontend return URL" in {
        val finalValidationHandoffService = mock[FinalValidationHandoffService]
        val finalValidationDraftService   = mock[FinalValidationDraftService]
        val correctionBuilder             = mock[FinalValidationCorrectionBuilder]

        val answers = userAnswersWithCisId
          .set(CisIdQuery(id, SubcontractorFinalValidation), scopedCisId)
          .success
          .value
          .setOrException(FinalValidationContextPage(id), FinalValidationContext.MonthlyReturn)
          .setOrException(FinalValidationHandoffPage(id), handoffId)
          .setOrException(FinalValidationDraftIdPage(id), scopedDraftId)

        when(finalValidationHandoffService.getPayload(any[String])(any[HeaderCarrier]))
          .thenReturn(Future.successful(Some(scopedPayload)))

        when(correctionBuilder.build(answers, scopedPayload, id))
          .thenReturn(Success(correction))

        when(
          finalValidationDraftService.updateCorrection(any[String], any[String], any[FinalValidationCorrection])(
            any[HeaderCarrier]
          )
        )
          .thenReturn(Future.successful(updatedDraft))

        val application = applicationWith(
          userAnswers = Some(answers),
          finalValidationHandoffService = finalValidationHandoffService,
          finalValidationDraftService = finalValidationDraftService,
          correctionBuilder = correctionBuilder
        )

        running(application) {
          val result    = route(application, FakeRequest(GET, scopedFinalValidationCompleteRoute)).value
          val appConfig = application.injector.instanceOf[FrontendAppConfig]

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe appConfig.cisFrontendFinalValidationReturnUrl(handoffId, flowId)

          verify(correctionBuilder).build(answers, scopedPayload, id)
          verify(finalValidationDraftService)
            .updateCorrection(any[String], any[String], any[FinalValidationCorrection])(any[HeaderCarrier])
        }
      }
    }
  }
}
