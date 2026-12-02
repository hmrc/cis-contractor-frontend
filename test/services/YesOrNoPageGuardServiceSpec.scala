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
import generators.ModelGenerators
import models.NormalMode
import org.scalatestplus.mockito.MockitoSugar
import pages.add._
import pages.add.company._
import pages.add.partnership._
import pages.add.trust._
import play.api.http.Status.{OK, SEE_OTHER}
import play.api.mvc
import play.api.mvc.Results
import play.api.test.Helpers.LOCATION

import java.util.UUID

class YesOrNoPageGuardServiceSpec extends SpecBase with MockitoSugar with ModelGenerators {

  private val service                   = new YesOrNoPageGuardService()
  val continueRoute: mvc.Results.Status = Results.Ok

  "yesOrNoPageRoute" - {
    val mode = NormalMode

    val serviceTestData = Seq(
      (
        AddIndividualContactMethodsYesNoPage,
        controllers.add.routes.AddIndividualContactMethodsYesNoController.onPageLoad(mode)
      ),
      (
        UniqueTaxpayerReferenceYesNoPage,
        controllers.add.routes.UniqueTaxpayerReferenceYesNoController.onPageLoad(mode)
      ),
      (
        NationalInsuranceNumberYesNoPage,
        controllers.add.routes.NationalInsuranceNumberYesNoController.onPageLoad(mode)
      ),
      (WorksReferenceNumberYesNoPage, controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoad(mode)),
      (
        AddCompanyContactMethodsYesNoPage,
        controllers.add.company.routes.AddCompanyContactMethodsYesNoController.onPageLoad(mode)
      ),
      (
        CompanyUtrYesNoPage,
        controllers.add.company.routes.CompanyUtrYesNoController.onPageLoad(mode)
      ),
      (
        CompanyCrnYesNoPage,
        controllers.add.company.routes.CompanyCrnYesNoController.onPageLoad(mode)
      ),
      (
        CompanyWorksReferenceYesNoPage,
        controllers.add.company.routes.CompanyWorksReferenceYesNoController.onPageLoad(mode)
      ),
      (
        AddPartnershipContactMethodsYesNoPage,
        controllers.add.partnership.routes.AddPartnershipContactMethodsYesNoController.onPageLoad(mode)
      ),
      (
        PartnershipWorksReferenceNumberYesNoPage,
        controllers.add.partnership.routes.PartnershipWorksReferenceNumberYesNoController.onPageLoad(mode)
      ),
      (
        PartnershipNominatedPartnerUtrYesNoPage,
        controllers.add.partnership.routes.PartnershipNominatedPartnerUtrYesNoController.onPageLoad(mode)
      ),
      (
        PartnershipNominatedPartnerNinoYesNoPage,
        controllers.add.partnership.routes.PartnershipNominatedPartnerNinoYesNoController.onPageLoad(mode)
      ),
      (
        PartnershipNominatedPartnerCrnYesNoPage,
        controllers.add.partnership.routes.PartnershipNominatedPartnerCrnYesNoController.onPageLoad(mode)
      ),
      (
        PartnershipHasUtrYesNoPage,
        controllers.add.partnership.routes.PartnershipHasUtrYesNoController.onPageLoad(mode)
      ),
      (
        AddTrustContactMethodsYesNoPage,
        controllers.add.trust.routes.AddTrustContactMethodsYesNoController.onPageLoad(mode)
      ),
      (
        TrustUtrYesNoPage,
        controllers.add.trust.routes.TrustUtrYesNoController.onPageLoad(mode)
      ),
      (
        TrustWorksReferenceYesNoPage,
        controllers.add.trust.routes.TrustWorksReferenceYesNoController.onPageLoad(mode)
      )
    )

    serviceTestData.foreach { case (page, expectedURL) =>
      s" must return continue route for ${page.toString} when guardCheck is Some(true)" in {

        val result =
          service.yesOrNoPageRoute(
            continueRoute,
            Some(true),
            page,
            mode
          )
        result.header.status mustBe OK

      }
      s" must redirect to ${page.toString} route when guardCheck is Some(false)" in {

        val result =
          service.yesOrNoPageRoute(
            continueRoute,
            Some(false),
            page,
            mode
          )
        result.header.status mustBe SEE_OTHER
        result.header.headers.get(LOCATION).value contains expectedURL.url
      }

      s"redirect to journey recovery for ${page.toString} when guardCheck is None" in {
        val result =
          service.yesOrNoPageRoute(
            continueRoute,
            None,
            page,
            mode
          )
        result.header.status mustBe SEE_OTHER
        result.header.headers.get(LOCATION).value contains expectedURL.url
      }
    }
  }

  "redirectIfNotYes for multi-tab pages" - {
    val mode   = NormalMode
    val flowId = UUID.fromString("33333333-3333-3333-3333-333333333333")
    val id     = flowId.toString

    lazy val tabTestData = Seq(
      (
        AddIndividualContactMethodsYesNoPage(id),
        controllers.add.routes.AddIndividualContactMethodsYesNoController.onPageLoadWithId(flowId, mode)
      ),
      (
        UniqueTaxpayerReferenceYesNoPage(id),
        controllers.add.routes.UniqueTaxpayerReferenceYesNoController.onPageLoadWithId(flowId, mode)
      ),
      (
        NationalInsuranceNumberYesNoPage(id),
        controllers.add.routes.NationalInsuranceNumberYesNoController.onPageLoadWithId(flowId, mode)
      ),
      (
        WorksReferenceNumberYesNoPage(id),
        controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoadWithId(flowId, mode)
      )
    )

    "must not redirect when the tab answered Yes" in {
      tabTestData.foreach { case (page, _) =>
        service.redirectIfNotYes(Some(true), page, mode) mustBe None
      }
    }

    "must redirect to the tab's question when the tab answered No" in {
      tabTestData.foreach { case (page, expectedCall) =>
        val result = service.redirectIfNotYes(Some(false), page, mode).value
        result.header.status mustBe SEE_OTHER
        result.header.headers.get(LOCATION).value mustBe expectedCall.url
      }
    }

    "must redirect to journey recovery when the tab has no answer" in {
      tabTestData.foreach { case (page, _) =>
        val result = service.redirectIfNotYes(None, page, mode).value
        result.header.headers.get(LOCATION).value mustBe controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }
  }
}
