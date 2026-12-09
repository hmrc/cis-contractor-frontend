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

package services

import base.SpecBase
import config.FrontendAppConfig
import models.amend.AmendJourneyType
import org.mockito.Mockito.when
import models.response.GetCurrentVerificationBatchResponse
import models.{SubcontractorCurrentVerification, VerificationCurrentVerification}
import org.scalatest.BeforeAndAfterEach
import org.scalatestplus.mockito.MockitoSugar
import play.api.i18n.Messages
import play.api.test.FakeRequest
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.ExecutionContext

class ReviewInsufficientInfoServiceSpec extends SpecBase with MockitoSugar with BeforeAndAfterEach {

  private implicit val messages: Messages =
    app.injector.instanceOf[play.api.i18n.MessagesApi].preferred(FakeRequest())

  implicit val hc: HeaderCarrier    = HeaderCarrier()
  implicit val ec: ExecutionContext = ExecutionContext.global

  private val service = new ReviewInsufficientInfoService(tabConfig(enabled = true))

  private def tabConfig(enabled: Boolean): FrontendAppConfig = {
    val config = mock[FrontendAppConfig]
    when(config.multiTabEnabled).thenReturn(enabled)
    config
  }

  private def mkSub(
    id: Long,
    firstName: Option[String] = None,
    surname: Option[String] = None,
    tradingName: Option[String] = None,
    partnershipTradingName: Option[String] = None,
    subcontractorType: Option[String] = None,
    utr: Option[String] = None,
    partnerUtr: Option[String] = None,
    crn: Option[String] = None,
    nino: Option[String] = None
  ): SubcontractorCurrentVerification =
    SubcontractorCurrentVerification(
      subcontractorId = id,
      subbieResourceRef = Some(100L),
      firstName = firstName,
      secondName = None,
      surname = surname,
      tradingName = tradingName,
      utr = utr,
      nino = nino,
      crn = crn,
      partnerUtr = partnerUtr,
      partnershipTradingName = partnershipTradingName,
      subcontractorType = subcontractorType,
      addressLine1 = None,
      addressLine2 = None,
      addressLine3 = None,
      addressLine4 = None,
      country = None,
      postcode = None,
      emailAddress = None,
      phoneNumber = None,
      mobilePhoneNumber = None,
      worksReferenceNumber = None,
      matched = None,
      autoVerified = None,
      verified = None,
      verificationNumber = None,
      taxTreatment = None,
      verificationDate = None,
      version = None,
      updatedTaxTreatment = None,
      lastMonthlyReturnDate = None,
      pendingVerifications = None
    )

  private def mkVerification(
    subcontractorId: Long,
    verificationResourceRef: Option[Long] = None
  ): VerificationCurrentVerification =
    VerificationCurrentVerification(
      verificationId = subcontractorId,
      verificationBatchId = None,
      subcontractorId = Some(subcontractorId),
      verificationResourceRef = verificationResourceRef,
      subcontractorName = None,
      verificationNumber = None,
      taxTreatment = None,
      actionIndicator = None,
      proceed = None,
      matched = None
    )

  private def build(subs: SubcontractorCurrentVerification*) =
    service.buildViewModel(
      GetCurrentVerificationBatchResponse(
        subcontractors = subs,
        verificationBatch = None,
        verifications = subs.map(sub => mkVerification(sub.subcontractorId))
      )
    )

  "ReviewInsufficientInfoService.buildViewModel" - {

    "must place a subcontractor with all required information into the ready list" in {
      val readyCompany =
        mkSub(id = 1L, tradingName = Some("Acme Ltd"), subcontractorType = Some("company"), utr = Some("1234567890"))

      val vm = build(readyCompany).get

      vm.ready.map(_.name) mustBe Seq("Acme Ltd")
      vm.missing mustBe empty
      vm.allReady mustBe true
    }

    "must place a subcontractor missing its UTR into the missing list" in {
      val missingCompany =
        mkSub(id = 2L, tradingName = Some("Acme Ltd"), subcontractorType = Some("company"), utr = None)

      val vm = build(missingCompany).get

      vm.missing.map(_.name) mustBe Seq("Acme Ltd")
      vm.ready mustBe empty
      vm.hasMissing mustBe true
      vm.allReady mustBe false
    }

    "must split a mixed batch into missing and ready" in {
      val missing =
        mkSub(
          id = 1L,
          surname = Some("Brody"),
          firstName = Some("Martin"),
          subcontractorType = Some("soletrader"),
          utr = None
        )
      val ready   =
        mkSub(id = 2L, tradingName = Some("Acme Ltd"), subcontractorType = Some("company"), utr = Some("1234567890"))

      val vm = build(missing, ready).get

      vm.missing.map(_.name) mustBe Seq("Brody, Martin")
      vm.ready.map(_.name) mustBe Seq("Acme Ltd")
    }

    "must show 'None provided' for a missing UTR" in {
      val missing =
        mkSub(id = 1L, tradingName = Some("Acme Ltd"), subcontractorType = Some("company"), utr = None)

      val vm = build(missing).get

      vm.missing.head.utr mustBe messages("verify.reviewInsufficientInfo.noneProvided")
    }

    "must render an individual's name as 'surname, firstName'" in {
      val sub =
        mkSub(
          id = 1L,
          surname = Some("Brody"),
          firstName = Some("Martin"),
          subcontractorType = Some("soletrader"),
          utr = None
        )

      val vm = build(sub).get

      vm.missing.head.name mustBe "Brody, Martin"
    }

    "must fall back to trading name when individual name parts are blank" in {
      val sub =
        mkSub(
          id = 1L,
          firstName = Some(" "),
          surname = Some(" "),
          tradingName = Some("Doe Trading"),
          subcontractorType = Some("soletrader"),
          utr = None
        )

      val vm = build(sub).get

      vm.missing.head.name mustBe "Doe Trading"
    }

    "must prefer the personal name over the trading name for a sole trader with both set" in {
      val sub =
        mkSub(
          id = 1L,
          firstName = Some("Martin"),
          surname = Some("Brody"),
          tradingName = Some("Brody Builders"),
          subcontractorType = Some("soletrader"),
          utr = None
        )

      val vm = build(sub).get

      vm.missing.head.name mustBe "Brody, Martin"
    }

    "must use the trading name for a company even when personal name fields are set" in {
      val sub =
        mkSub(
          id = 1L,
          firstName = Some("Martin"),
          surname = Some("Brody"),
          tradingName = Some("Acme Ltd"),
          subcontractorType = Some("company"),
          utr = None
        )

      val vm = build(sub).get

      vm.missing.head.name mustBe "Acme Ltd"
    }

    "must use 'No name provided' when no name can be derived" in {
      val sub = mkSub(id = 1L, subcontractorType = Some("company"), utr = None)

      val vm = build(sub).get

      vm.missing.head.name mustBe messages("verify.noName")
    }

    "must build amend, proceed and remove links while using placeholder links for name links" in {

      val sub =
        mkSub(
          id = 1L,
          tradingName = Some("Acme Ltd"),
          subcontractorType = Some("company"),
          utr = None
        )

      val viewModel =
        service
          .buildViewModel(
            GetCurrentVerificationBatchResponse(
              subcontractors = Seq(sub),
              verificationBatch = None,
              verifications = Seq(
                mkVerification(
                  sub.subcontractorId,
                  Some(1111L)
                )
              )
            )
          )
          .success
          .value

      val row =
        viewModel.missing.head

      row.nameLink.url mustBe
        controllers.info.routes.SubcontractorController
          .onPageLoad(
            100L,
            AmendJourneyType.InsufficientInfo.routeValue
          )
          .url

      row.editLink.url mustBe
        controllers.amend.routes.AmendSubcontractorController
          .onPageLoad(
            100L,
            AmendJourneyType.InsufficientInfo.routeValue
          )
          .url

      val flowId    = java.util.UUID.fromString("11111111-1111-1111-1111-111111111111")
      val rowWithId = service
        .buildViewModel(
          GetCurrentVerificationBatchResponse(
            subcontractors = Seq(sub),
            verificationBatch = None,
            verifications = Seq(mkVerification(sub.subcontractorId, Some(1111L)))
          ),
          Some(flowId)
        )
        .get
        .missing
        .head

      rowWithId.editLink.url mustBe
        controllers.amend.routes.AmendSubcontractorController
          .onPageLoadStart(
            subbieResourceRef = 100L,
            journeyType = AmendJourneyType.InsufficientInfo.routeValue,
            cisId = None,
            parentFlowId = Some(flowId)
          )
          .url

      val flaggedOff = new ReviewInsufficientInfoService(tabConfig(enabled = false))
      val rowFlagOff = flaggedOff
        .buildViewModel(
          GetCurrentVerificationBatchResponse(
            subcontractors = Seq(sub),
            verificationBatch = None,
            verifications = Seq(mkVerification(sub.subcontractorId, Some(1111L)))
          ),
          Some(flowId)
        )
        .get
        .missing
        .head

      rowFlagOff.editLink.url mustBe
        controllers.amend.routes.AmendSubcontractorController
          .onPageLoad(100L, AmendJourneyType.InsufficientInfo.routeValue)
          .url

      row.proceedLink.url mustBe
        controllers.insufficient.routes.ProceedInsufficientSubcontractorNameYesNoController
          .onPageLoad(1L)
          .url

      row.removeLink.url mustBe
        controllers.insufficient.routes.RemoveInsufficientSubcontractorNameYesNoController
          .onPageLoad(1111L)
          .url
    }

    "must return empty lists for an empty batch" in {
      val vm = build().get

      vm.missing mustBe empty
      vm.ready mustBe empty
      vm.allReady mustBe false
    }

    "must include all subcontractors in the batch, split by readiness" in {
      val missing =
        mkSub(id = 1L, tradingName = Some("Acme Ltd"), subcontractorType = Some("company"), utr = None)
      val ready   =
        mkSub(id = 2L, tradingName = Some("Other Ltd"), subcontractorType = Some("company"), utr = Some("1234567890"))

      val vm = build(missing, ready).get

      vm.missing.map(_.name) mustBe Seq("Acme Ltd")
      vm.ready.map(_.name) mustBe Seq("Other Ltd")
    }

    "must only include subcontractors that are members of the current verification batch" in {
      val inBatch    =
        mkSub(id = 1L, tradingName = Some("Acme Ltd"), subcontractorType = Some("company"), utr = None)
      val notInBatch =
        mkSub(id = 2L, tradingName = Some("Other Ltd"), subcontractorType = Some("company"), utr = None)

      val vm =
        service.buildViewModel(
          GetCurrentVerificationBatchResponse(
            subcontractors = Seq(inBatch, notInBatch),
            verificationBatch = None,
            verifications = Seq(mkVerification(inBatch.subcontractorId))
          )
        )

      vm.get.missing.map(_.name) mustBe Seq("Acme Ltd")
      vm.get.ready mustBe empty
    }
  }
}
