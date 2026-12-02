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

import forms.add.UtrFormProvider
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
import views.html.add.SubcontractorsUniqueTaxpayerReferenceView

class SubcontractorsUniqueTaxpayerReferenceViewSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite {

  "SubcontractorsUniqueTaxpayerReferenceView" should {

    "render the page with title, heading, input and submit button" in new Setup {

      val subcontractorName = "Test Subcontractor"

      val html: HtmlFormat.Appendable = view(
        form,
        NormalMode,
        subcontractorName,
        controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onSubmit(NormalMode)
      )
      val doc: Document               = org.jsoup.Jsoup.parse(html.toString())

      doc.select("title").text() must include(messages("subcontractorsUniqueTaxpayerReference.title"))

      doc.select("h1").text must include(messages("subcontractorsUniqueTaxpayerReference.heading"))

      doc.select("p").text must include(messages("subcontractorsUniqueTaxpayerReference.p1"))

      doc.getElementsByClass("govuk-link").text must include(messages("subcontractorsUniqueTaxpayerReference.linkText"))

      doc.select("label[for=value]").text() mustBe messages(
        "subcontractorsUniqueTaxpayerReference.label",
        subcontractorName
      )

      val hint: Elements = doc.select(".govuk-hint")
      hint.text() mustBe messages("subcontractorsUniqueTaxpayerReference.hint")

      doc.select("form").attr("action") mustBe controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController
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
        controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onSubmit(AmendMode)
      )
      val doc: Document               = org.jsoup.Jsoup.parse(html.toString())

      doc.select("title").text() must include(messages("subcontractorsUniqueTaxpayerReference.title"))

      doc.select(".govuk-button").text() mustBe messages("site.update")
    }

    "display error summary and inline error when no name is entered" in new Setup {

      val subcontractorName = "Test Subcontractor"

      val errorForm: Form[String] =
        form.withError("value", "subcontractorsUniqueTaxpayerReference.error.required")

      val html: HtmlFormat.Appendable = view(
        errorForm,
        NormalMode,
        subcontractorName,
        controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onSubmit(NormalMode)
      )
      val doc: Document               = org.jsoup.Jsoup.parse(html.toString())

      val summary: Elements = doc.select(".govuk-error-summary")
      summary.text() must include(messages("subcontractorsUniqueTaxpayerReference.error.required"))

      val linkHref: String = summary.select("a").attr("href")
      linkHref mustBe "#value"

      doc.select(".govuk-error-message").text() must include(
        messages("subcontractorsUniqueTaxpayerReference.error.required")
      )
    }
  }

  trait Setup {
    val formProvider       = new UtrFormProvider()
    val form: Form[String] = formProvider()

    implicit val request: Request[_] = FakeRequest()
    implicit val messages: Messages  =
      play.api.i18n.MessagesImpl(
        play.api.i18n.Lang.defaultLang,
        app.injector.instanceOf[play.api.i18n.MessagesApi]
      )

    val view: SubcontractorsUniqueTaxpayerReferenceView =
      app.injector.instanceOf[SubcontractorsUniqueTaxpayerReferenceView]
  }
}
