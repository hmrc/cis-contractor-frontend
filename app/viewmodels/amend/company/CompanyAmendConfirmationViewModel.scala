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

package viewmodels.amend.company

import models.{JourneyNamespace, UserAnswers}
import models.JourneyNamespace.AmendSubcontractor
import models.address.Address
import models.amend.company.OriginalCompanyAnswers
import models.contact.ContactMethodOptions
import pages.QuestionPage
import pages.add.*
import pages.add.company.*
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.{HtmlContent, Text}
import uk.gov.hmrc.govukfrontend.views.viewmodels.table.TableRow

object CompanyAmendConfirmationViewModel {

  def rows(
    original: OriginalCompanyAnswers,
    current: UserAnswers,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Seq[Seq[TableRow]] =
    nameRow(original, current, subJourneyId) ++
      addressRows(original, current, subJourneyId) ++
      contactRows(original, current, subJourneyId) ++
      utrRows(original, current, subJourneyId) ++
      crnRows(original, current, subJourneyId) ++
      worksReferenceRows(original, current, subJourneyId)

  private def amendPage[A](
    subJourneyId: Option[String],
    legacyPage: QuestionPage[A],
    scopedPage: (String, JourneyNamespace) => QuestionPage[A]
  ): QuestionPage[A] =
    subJourneyId.fold(legacyPage)(id => scopedPage(id, AmendSubcontractor))

  private def nameRow(
    original: OriginalCompanyAnswers,
    current: UserAnswers,
    subJourneyId: Option[String]
  )(implicit messages: Messages): Seq[Seq[TableRow]] =
    Seq(
      fieldRow(
        amendPage(subJourneyId, CompanyNamePage, CompanyNamePage.apply),
        messages("companyName.checkYourAnswersLabel"),
        original.companyName,
        current
      )
    ).flatten

  private def addressRows(
    original: OriginalCompanyAnswers,
    current: UserAnswers,
    subJourneyId: Option[String]
  )(implicit messages: Messages): Seq[Seq[TableRow]] = {
    val currentAddress =
      current.get(amendPage(subJourneyId, CompanyAddressPage, CompanyAddressPage.apply))

    Seq(
      yesNoRow(
        amendPage(subJourneyId, CompanyAddressYesNoPage, CompanyAddressYesNoPage.apply),
        messages("companyAddressYesNo.checkYourAnswersLabel"),
        original.addressYesNo,
        current
      ),
      Option.when(
        original.address != currentAddress
      ) {
        htmlRow(
          messages("companyAddress.checkYourAnswersLabel"),
          original.address.map(formatAddress).getOrElse(missingValue),
          currentAddress.map(formatAddress).getOrElse(missingValue)
        )
      }
    ).flatten
  }

  private def contactRows(
    original: OriginalCompanyAnswers,
    current: UserAnswers,
    subJourneyId: Option[String]
  )(implicit messages: Messages): Seq[Seq[TableRow]] = {
    val currentMethods =
      current
        .get(amendPage(subJourneyId, CompanyContactMethodOptionsPage, CompanyContactMethodOptionsPage.apply))
        .getOrElse(Set.empty)

    Seq(
      yesNoRow(
        amendPage(subJourneyId, AddCompanyContactMethodsYesNoPage, AddCompanyContactMethodsYesNoPage.apply),
        messages("addCompanyContactMethodsYesNo.checkYourAnswersLabel"),
        original.companyContactMethodsYesNo,
        current
      ),
      Option.when(
        original.companyContactMethod != currentMethods
      ) {
        htmlRow(
          messages("companyContactMethodOptions.checkYourAnswersLabel"),
          formatContactMethods(original.companyContactMethod),
          formatContactMethods(currentMethods)
        )
      },
      fieldRow(
        amendPage(subJourneyId, CompanyEmailAddressPage, CompanyEmailAddressPage.apply),
        messages("companyEmailAddress.checkYourAnswersLabel"),
        original.email,
        current
      ),
      fieldRow(
        amendPage(subJourneyId, CompanyPhoneNumberPage, CompanyPhoneNumberPage.apply),
        messages("companyPhoneNumber.checkYourAnswersLabel"),
        original.phone,
        current
      ),
      fieldRow(
        amendPage(subJourneyId, CompanyMobileNumberPage, CompanyMobileNumberPage.apply),
        messages("companyMobileNumber.checkYourAnswersLabel"),
        original.mobile,
        current
      )
    ).flatten
  }

  private def formatContactMethods(
    methods: Set[ContactMethodOptions]
  )(implicit messages: Messages): String =
    if (methods.isEmpty) {
      missingSelect
    } else {
      val contactOptions = ContactMethodOptions
        .ordered(methods)
        .map {
          case ContactMethodOptions.Email  =>
            messages("companyContactMethodOptions.email")
          case ContactMethodOptions.Phone  =>
            messages("companyContactMethodOptions.phone")
          case ContactMethodOptions.Mobile =>
            messages("companyContactMethodOptions.mobile")
        }

      if (contactOptions.size > 1) {
        contactOptions
          .map(item => s"<li>$item</li>")
          .mkString("<ul class=\"govuk-list govuk-list--bullet\">", "", "</ul>")
      } else {
        contactOptions.mkString
      }
    }

  private def worksReferenceRows(
    original: OriginalCompanyAnswers,
    current: UserAnswers,
    subJourneyId: Option[String]
  )(implicit messages: Messages): Seq[Seq[TableRow]] =
    Seq(
      yesNoRow(
        amendPage(subJourneyId, CompanyWorksReferenceYesNoPage, CompanyWorksReferenceYesNoPage.apply),
        messages("companyWorksReferenceYesNo.checkYourAnswersLabel"),
        original.worksReferenceYesNo,
        current
      ),
      fieldRow(
        amendPage(subJourneyId, CompanyWorksReferencePage, CompanyWorksReferencePage.apply),
        messages("companyWorksReference.checkYourAnswersLabel"),
        original.worksReference,
        current
      )
    ).flatten

  private def utrRows(
    original: OriginalCompanyAnswers,
    current: UserAnswers,
    subJourneyId: Option[String]
  )(implicit messages: Messages): Seq[Seq[TableRow]] =
    Seq(
      yesNoRow(
        amendPage(subJourneyId, CompanyUtrYesNoPage, CompanyUtrYesNoPage.apply),
        messages("companyUtrYesNo.checkYourAnswersLabel"),
        original.utrYesNo,
        current
      ),
      fieldRow(
        amendPage(subJourneyId, CompanyUtrPage, CompanyUtrPage.apply),
        messages("companyUtr.checkYourAnswersLabel"),
        original.utr,
        current
      )
    ).flatten

  private def crnRows(
    original: OriginalCompanyAnswers,
    current: UserAnswers,
    subJourneyId: Option[String]
  )(implicit messages: Messages): Seq[Seq[TableRow]] =
    Seq(
      yesNoRow(
        amendPage(subJourneyId, CompanyCrnYesNoPage, CompanyCrnYesNoPage.apply),
        messages("companyCrnYesNo.checkYourAnswersLabel"),
        original.crnYesNo,
        current
      ),
      fieldRow(
        amendPage(subJourneyId, CompanyCrnPage, CompanyCrnPage.apply),
        messages("companyCrn.checkYourAnswersLabel"),
        original.crn,
        current
      )
    ).flatten

  private def formatAddress(a: Address): String =
    List(
      Some(a.addressLine1),
      a.addressLine2,
      a.addressLine3,
      a.addressLine4,
      a.addressLine5,
      a.postcode,
      a.country.flatMap(_.name)
    ).flatten.mkString("</br>")

  private def yesNoRow(
    page: QuestionPage[Boolean],
    label: String,
    original: Option[Boolean],
    current: UserAnswers
  )(implicit messages: Messages): Option[Seq[TableRow]] = {

    val currentVal = current.get(page)

    Option.when(original != currentVal) {
      row(label, displayYesNo(original), displayYesNo(currentVal))
    }
  }

  private def displayYesNo(answer: Option[Boolean])(implicit messages: Messages): String =
    answer match {
      case Some(true)  => messages("site.yes")
      case Some(false) => messages("site.no")
      case None        => missingValue
    }

  private def fieldRow(
    page: QuestionPage[String],
    label: String,
    original: Option[String],
    current: UserAnswers,
    missingValue: Messages => String = missingValue
  )(implicit messages: Messages): Option[Seq[TableRow]] = {
    val currentVal = current.get(page)

    Option.when(original != currentVal) {
      row(
        label,
        original.getOrElse(missingValue(messages)),
        currentVal.getOrElse(missingValue(messages))
      )
    }
  }

  private def row(label: String, previous: String, updated: String): Seq[TableRow] =
    Seq(
      TableRow(content = Text(label), classes = "govuk-!-font-weight-bold"),
      TableRow(Text(previous)),
      TableRow(Text(updated))
    )

  private def htmlRow(label: String, previous: String, updated: String): Seq[TableRow] =
    Seq(
      TableRow(content = HtmlContent(label), classes = "govuk-!-font-weight-bold"),
      TableRow(HtmlContent(previous)),
      TableRow(HtmlContent(updated))
    )

  private def missingValue(implicit messages: Messages): String =
    messages("amendConfirmation.table.content.none")

  private def missingSelect(implicit messages: Messages): String =
    messages("amendConfirmation.table.selectContent.none")
}
