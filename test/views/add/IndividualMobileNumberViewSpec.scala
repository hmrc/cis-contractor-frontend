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

package views.add

import forms.add.IndividualMobileNumberFormProvider
import models.{AmendMode, NormalMode}
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.data.Form
import play.api.i18n.Messages
import play.api.mvc.Request
import play.api.test.FakeRequest
import play.twirl.api.HtmlFormat
import views.html.add.IndividualMobileNumberView

class IndividualMobileNumberViewSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite {

  "IndividualMobileNumberView" should {

    "render the page with title, heading, input and submit button" in new Setup {

      val subcontractorName = "Test Name"

      val html: HtmlFormat.Appendable = view(
        form,
        NormalMode,
        subcontractorName,
        controllers.add.routes.IndividualMobileNumberController.onSubmit(NormalMode)
      )
      val doc                         = org.jsoup.Jsoup.parse(html.toString())

      doc.select("title").text() must include(messages("individualMobileNumber.title"))

      val heading = doc.select("h1")
      heading.text() mustBe messages("individualMobileNumber.heading", subcontractorName)

      val hint = doc.select(".govuk-hint")
      hint.text() mustBe messages("individualMobileNumber.hint")

      doc
        .select("form")
        .attr("action") mustBe controllers.add.routes.IndividualMobileNumberController
        .onSubmit(NormalMode)
        .url

      doc.select("input[name=value]").size() mustBe 1

      doc.select(".govuk-button").text() mustBe messages("site.continue")
    }

    "render the page with the amend button when in AmendMode" in new Setup {

      val subcontractorName = "Test Name"

      val html: HtmlFormat.Appendable = view(
        form,
        AmendMode,
        subcontractorName,
        controllers.add.routes.IndividualMobileNumberController.onSubmit(AmendMode)
      )
      val doc                         = org.jsoup.Jsoup.parse(html.toString())

      doc.select("title").text() must include(messages("individualMobileNumber.title"))

      val heading = doc.select("h1")
      heading.text() mustBe messages("individualMobileNumber.heading", subcontractorName)

      val hint = doc.select(".govuk-hint")
      hint.text() mustBe messages("individualMobileNumber.hint")

      doc
        .select("form")
        .attr("action") mustBe controllers.add.routes.IndividualMobileNumberController
        .onSubmit(AmendMode)
        .url

      doc.select("input[name=value]").size() mustBe 1

      doc.select(".govuk-button").text() mustBe messages("site.update")
    }

    "display error summary and inline error when no name is entered" in new Setup {

      val subcontractorName = "Test Name"

      val errorForm: Form[String] =
        form.withError("value", "individualMobileNumber.error.required")

      val html = view(
        errorForm,
        NormalMode,
        subcontractorName,
        controllers.add.routes.IndividualMobileNumberController.onSubmit(NormalMode)
      )
      val doc  = org.jsoup.Jsoup.parse(html.toString())

      val summary = doc.select(".govuk-error-summary")
      summary.text() must include(messages("individualMobileNumber.error.required"))

      val linkHref = summary.select("a").attr("href")
      linkHref mustBe "#value"

      doc.select(".govuk-error-message").text() must include(messages("individualMobileNumber.error.required"))
    }
  }

  trait Setup {
    val formProvider       = new IndividualMobileNumberFormProvider()
    val form: Form[String] = formProvider()

    implicit val request: Request[_] = FakeRequest()
    implicit val messages: Messages  =
      play.api.i18n.MessagesImpl(
        play.api.i18n.Lang.defaultLang,
        app.injector.instanceOf[play.api.i18n.MessagesApi]
      )

    val view: IndividualMobileNumberView = app.injector.instanceOf[IndividualMobileNumberView]
  }
}
