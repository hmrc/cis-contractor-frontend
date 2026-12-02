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

package views.add

import forms.add.SubNationalInsuranceNumberFormProvider
import models.{AmendMode, NormalMode}
import org.jsoup.nodes.Document
import org.jsoup.select.Elements
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.data.Form
import play.api.i18n.Messages
import play.api.mvc.Request
import play.api.test.FakeRequest
import play.twirl.api.HtmlFormat
import views.html.add.SubNationalInsuranceNumberView

class SubNationalInsuranceNumberViewSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite {

  "SubNationalInsuranceNumberView" should {

    "render the page with title, heading, input and submit button" in new Setup {

      val subcontractorName = "Test Subcontractor"

      val html: HtmlFormat.Appendable = view(
        form,
        NormalMode,
        subcontractorName,
        controllers.add.routes.SubNationalInsuranceNumberController.onSubmit(NormalMode)
      )
      val doc: Document               = org.jsoup.Jsoup.parse(html.toString())

      doc.select("title").text() must include(messages("subNationalInsuranceNumber.title"))

      val heading: Elements = doc.select("label.govuk-label")
      heading.text() mustBe messages("subNationalInsuranceNumber.heading", subcontractorName)

      doc.select("form").attr("action") mustBe controllers.add.routes.SubNationalInsuranceNumberController
        .onSubmit(NormalMode)
        .url

      doc.select("input[name=value]").size() mustBe 1

      doc.select(".govuk-button").text() mustBe messages("site.continue")
    }

    "render the page with title and update button in amend mode" in new Setup {

      val subcontractorName = "Test Subcontractor"

      val html: HtmlFormat.Appendable = view(
        form,
        AmendMode,
        subcontractorName,
        controllers.add.routes.SubNationalInsuranceNumberController.onSubmit(AmendMode)
      )
      val doc: Document               = org.jsoup.Jsoup.parse(html.toString())

      doc.select("title").text() must include(messages("subNationalInsuranceNumber.title"))

      doc.select(".govuk-button").text() mustBe messages("site.update")
    }

    "display error summary and inline error when no name is entered" in new Setup {

      val subcontractorName = "Test Subcontractor"

      val errorForm: Form[String] =
        form.withError("value", "subNationalInsuranceNumber.error.required")

      val html: HtmlFormat.Appendable = view(
        errorForm,
        NormalMode,
        subcontractorName,
        controllers.add.routes.SubNationalInsuranceNumberController.onSubmit(NormalMode)
      )
      val doc: Document               = org.jsoup.Jsoup.parse(html.toString())

      val summary: Elements = doc.select(".govuk-error-summary")
      summary.text() must include(messages("subNationalInsuranceNumber.error.required"))

      val linkHref: String = summary.select("a").attr("href")
      linkHref mustBe "#value"

      doc.select(".govuk-error-message").text() must include(messages("subNationalInsuranceNumber.error.required"))
    }
  }

  trait Setup {
    val formProvider       = new SubNationalInsuranceNumberFormProvider()
    val form: Form[String] = formProvider()

    implicit val request: Request[_] = FakeRequest()
    implicit val messages: Messages  =
      play.api.i18n.MessagesImpl(
        play.api.i18n.Lang.defaultLang,
        app.injector.instanceOf[play.api.i18n.MessagesApi]
      )

    val view: SubNationalInsuranceNumberView = app.injector.instanceOf[SubNationalInsuranceNumberView]
  }
}
