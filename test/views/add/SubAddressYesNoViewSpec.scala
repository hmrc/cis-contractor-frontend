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

import forms.add.SubAddressYesNoFormProvider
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
import views.html.add.SubAddressYesNoView

class SubAddressYesNoViewSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite {

  "SubAddressYesNoView" should {

    "render the page with title, heading, radios and submit button" in new Setup {

      val subcontractorName = "Test Subcontractor"

      val html: HtmlFormat.Appendable =
        view(form, NormalMode, subcontractorName, controllers.add.routes.SubAddressYesNoController.onSubmit(NormalMode))
      val doc: Document               = org.jsoup.Jsoup.parse(html.toString())
      doc.select("title").text() must include(messages("subAddressYesNo.title"))

      val legend: Elements = doc.select("fieldset legend")
      legend.text() mustBe messages("subAddressYesNo.heading", subcontractorName)
      legend.hasClass("govuk-fieldset__legend--l") mustBe true

      val hint: Elements = doc.select("fieldset .govuk-hint")
      hint.text() mustBe messages("subAddressYesNo.hint")

      val radioButtons: Elements = doc.select(".govuk-radios__label")
      radioButtons.size() mustBe 2
      radioButtons.get(0).text mustBe "Yes"
      radioButtons.get(1).text mustBe "No"

      doc.select("form").attr("action") mustBe controllers.add.routes.SubAddressYesNoController
        .onSubmit(NormalMode)
        .url

      doc.select("form").attr("autocomplete") mustBe "off"

      doc.select(".govuk-button").text() mustBe messages("site.continue")
    }

    "render the page with title, heading, radios and submit button for Amend journey" in new Setup {

      val subcontractorName = "Test Subcontractor"

      val html: HtmlFormat.Appendable =
        view(form, AmendMode, subcontractorName, controllers.add.routes.SubAddressYesNoController.onSubmit(AmendMode))
      val doc: Document               = org.jsoup.Jsoup.parse(html.toString())
      doc.select("title").text() must include(messages("subAddressYesNo.title"))

      val legend: Elements = doc.select("fieldset legend")
      legend.text() mustBe messages("subAddressYesNo.heading", subcontractorName)
      legend.hasClass("govuk-fieldset__legend--l") mustBe true

      val hint: Elements = doc.select("fieldset .govuk-hint")
      hint.text() mustBe empty

      val radioButtons: Elements = doc.select(".govuk-radios__label")
      radioButtons.size() mustBe 2
      radioButtons.get(0).text mustBe "Yes"
      radioButtons.get(1).text mustBe "No"

      doc.select("form").attr("action") mustBe controllers.add.routes.SubAddressYesNoController
        .onSubmit(AmendMode)
        .url

      doc.select("form").attr("autocomplete") mustBe "off"

      doc.select(".govuk-button").text() mustBe messages("site.continue")
    }

    "display error summary and inline error when no option is selected" in new Setup {

      val subcontractorName = "Test Subcontractor"

      val errorForm: Form[Boolean] =
        form.withError("value", "subAddressYesNo.error.required")

      val html: HtmlFormat.Appendable = view(
        errorForm,
        NormalMode,
        subcontractorName,
        controllers.add.routes.SubAddressYesNoController.onSubmit(NormalMode)
      )
      val doc: Document               = org.jsoup.Jsoup.parse(html.toString())

      val summary: Elements = doc.select(".govuk-error-summary")
      summary.text() must include(messages("subAddressYesNo.error.required"))

      val linkHref: String = summary.select("a").attr("href")
      linkHref mustBe "#value_0"

      doc.select(".govuk-error-message").text() must include(messages("subAddressYesNo.error.required"))
    }
  }

  trait Setup {
    val formProvider        = new SubAddressYesNoFormProvider()
    val form: Form[Boolean] = formProvider()

    implicit val request: Request[_] = FakeRequest()
    implicit val messages: Messages  =
      play.api.i18n.MessagesImpl(
        play.api.i18n.Lang.defaultLang,
        app.injector.instanceOf[play.api.i18n.MessagesApi]
      )

    val view: SubAddressYesNoView = app.injector.instanceOf[SubAddressYesNoView]
  }
}
