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

package viewmodels.amend.trust

import models.JourneyNamespace.AmendSubcontractor
import models.UserAnswers
import models.address.Address
import models.amend.trust.OriginalTrustAnswers
import models.contact.ContactMethodOptions
import pages.QuestionPage
import pages.add.*
import pages.add.trust.*
import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.{HtmlContent, Text}
import uk.gov.hmrc.govukfrontend.views.viewmodels.table.TableRow

object TrustAmendConfirmationViewModel {

  def rows(
    original: OriginalTrustAnswers,
    current: UserAnswers,
    subJourneyId: Option[String] = None
  )(implicit messages: Messages): Seq[Seq[TableRow]] =
    subJourneyId match {
      case Some(id) =>
        nameRow(original, current, id) ++
          addressRows(original, current, id) ++
          contactRows(original, current, id) ++
          utrRows(original, current, id) ++
          worksReferenceRows(original, current, id)
      case None     =>
        nameRow(original, current) ++
          addressRows(original, current) ++
          contactRows(original, current) ++
          utrRows(original, current) ++
          worksReferenceRows(original, current)
    }

  private def nameRow(
    original: OriginalTrustAnswers,
    current: UserAnswers
  )(implicit messages: Messages): Seq[Seq[TableRow]] =
    Seq(
      fieldRow(
        TrustNamePage,
        messages("trustName.checkYourAnswersLabel"),
        original.trustName,
        current
      )
    ).flatten

  private def nameRow(
    original: OriginalTrustAnswers,
    current: UserAnswers,
    subJourneyId: String
  )(implicit messages: Messages): Seq[Seq[TableRow]] =
    Seq(
      fieldRow(
        TrustNamePage(subJourneyId, AmendSubcontractor),
        messages("trustName.checkYourAnswersLabel"),
        original.trustName,
        current
      )
    ).flatten

  private def addressRows(
    original: OriginalTrustAnswers,
    current: UserAnswers
  )(implicit messages: Messages): Seq[Seq[TableRow]] = {
    val currentAddress = current.get(TrustAddressPage)

    Seq(
      yesNoRow(
        TrustAddressYesNoPage,
        messages("trustAddressYesNo.checkYourAnswersLabel"),
        original.addressYesNo,
        current
      ),
      Option.when(
        original.address != currentAddress
      ) {
        htmlRow(
          messages("trustAddress.checkYourAnswersLabel"),
          original.address.map(formatAddress).getOrElse(missingValue),
          currentAddress.map(formatAddress).getOrElse(missingValue)
        )
      }
    ).flatten
  }

  private def addressRows(
    original: OriginalTrustAnswers,
    current: UserAnswers,
    subJourneyId: String
  )(implicit messages: Messages): Seq[Seq[TableRow]] = {
    val currentAddress = current.get(TrustAddressPage(subJourneyId, AmendSubcontractor))

    Seq(
      yesNoRow(
        TrustAddressYesNoPage(subJourneyId, AmendSubcontractor),
        messages("trustAddressYesNo.checkYourAnswersLabel"),
        original.addressYesNo,
        current
      ),
      Option.when(
        original.address != currentAddress
      ) {
        htmlRow(
          messages("trustAddress.checkYourAnswersLabel"),
          original.address.map(formatAddress).getOrElse(missingValue),
          currentAddress.map(formatAddress).getOrElse(missingValue)
        )
      }
    ).flatten
  }

  private def contactRows(
    original: OriginalTrustAnswers,
    current: UserAnswers
  )(implicit messages: Messages): Seq[Seq[TableRow]] = {
    val currentMethods = current.get(TrustContactMethodOptionsPage).getOrElse(Set.empty)

    Seq(
      yesNoRow(
        AddTrustContactMethodsYesNoPage,
        messages("addTrustContactMethodsYesNo.checkYourAnswersLabel"),
        original.trustContactMethodsYesNo,
        current
      ),
      Option.when(
        original.trustContactMethod != currentMethods
      ) {
        htmlRow(
          messages("trustContactMethodOptions.checkYourAnswersLabel"),
          formatContactMethods(original.trustContactMethod),
          formatContactMethods(currentMethods)
        )
      },
      fieldRow(
        TrustEmailAddressPage,
        messages("trustEmailAddress.checkYourAnswersLabel"),
        original.email,
        current
      ),
      fieldRow(
        TrustPhoneNumberPage,
        messages("trustPhoneNumber.checkYourAnswersLabel"),
        original.phone,
        current
      ),
      fieldRow(
        TrustMobileNumberPage,
        messages("trustMobileNumber.checkYourAnswersLabel"),
        original.mobile,
        current
      )
    ).flatten
  }

  private def contactRows(
    original: OriginalTrustAnswers,
    current: UserAnswers,
    subJourneyId: String
  )(implicit messages: Messages): Seq[Seq[TableRow]] = {
    val currentMethods =
      current
        .get(TrustContactMethodOptionsPage(subJourneyId, AmendSubcontractor))
        .getOrElse(Set.empty)

    Seq(
      yesNoRow(
        AddTrustContactMethodsYesNoPage(subJourneyId, AmendSubcontractor),
        messages("addTrustContactMethodsYesNo.checkYourAnswersLabel"),
        original.trustContactMethodsYesNo,
        current
      ),
      Option.when(
        original.trustContactMethod != currentMethods
      ) {
        htmlRow(
          messages("trustContactMethodOptions.checkYourAnswersLabel"),
          formatContactMethods(original.trustContactMethod),
          formatContactMethods(currentMethods)
        )
      },
      fieldRow(
        TrustEmailAddressPage(subJourneyId, AmendSubcontractor),
        messages("trustEmailAddress.checkYourAnswersLabel"),
        original.email,
        current
      ),
      fieldRow(
        TrustPhoneNumberPage(subJourneyId, AmendSubcontractor),
        messages("trustPhoneNumber.checkYourAnswersLabel"),
        original.phone,
        current
      ),
      fieldRow(
        TrustMobileNumberPage(subJourneyId, AmendSubcontractor),
        messages("trustMobileNumber.checkYourAnswersLabel"),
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
            messages("trustContactMethodOptions.email")
          case ContactMethodOptions.Phone  =>
            messages("trustContactMethodOptions.phone")
          case ContactMethodOptions.Mobile =>
            messages("trustContactMethodOptions.mobile")
        }

      if (contactOptions.size > 1) {
        contactOptions
          .map(item => s"<li>$item</li>")
          .mkString("<ul class=\"govuk-list govuk-list--bullet\">", "", "</ul>")
      } else {
        contactOptions.mkString
      }
    }

  private def worksReferenceRows(original: OriginalTrustAnswers, current: UserAnswers)(implicit
    messages: Messages
  ): Seq[Seq[TableRow]] =
    Seq(
      yesNoRow(
        TrustWorksReferenceYesNoPage,
        messages("trustWorksReferenceYesNo.checkYourAnswersLabel"),
        original.worksReferenceYesNo,
        current
      ),
      fieldRow(
        TrustWorksReferencePage,
        messages("trustWorksReference.checkYourAnswersLabel"),
        original.worksReference,
        current
      )
    ).flatten

  private def worksReferenceRows(original: OriginalTrustAnswers, current: UserAnswers, subJourneyId: String)(implicit
    messages: Messages
  ): Seq[Seq[TableRow]] =
    Seq(
      yesNoRow(
        TrustWorksReferenceYesNoPage(subJourneyId, AmendSubcontractor),
        messages("trustWorksReferenceYesNo.checkYourAnswersLabel"),
        original.worksReferenceYesNo,
        current
      ),
      fieldRow(
        TrustWorksReferencePage(subJourneyId, AmendSubcontractor),
        messages("trustWorksReference.checkYourAnswersLabel"),
        original.worksReference,
        current
      )
    ).flatten

  private def utrRows(original: OriginalTrustAnswers, current: UserAnswers)(implicit
    messages: Messages
  ): Seq[Seq[TableRow]] =
    Seq(
      yesNoRow(
        TrustUtrYesNoPage,
        messages("trustUtrYesNo.checkYourAnswersLabel"),
        original.utrYesNo,
        current
      ),
      fieldRow(
        TrustUtrPage,
        messages("trustUtr.checkYourAnswersLabel"),
        original.utr,
        current
      )
    ).flatten

  private def utrRows(original: OriginalTrustAnswers, current: UserAnswers, subJourneyId: String)(implicit
    messages: Messages
  ): Seq[Seq[TableRow]] =
    Seq(
      yesNoRow(
        TrustUtrYesNoPage(subJourneyId, AmendSubcontractor),
        messages("trustUtrYesNo.checkYourAnswersLabel"),
        original.utrYesNo,
        current
      ),
      fieldRow(
        TrustUtrPage(subJourneyId, AmendSubcontractor),
        messages("trustUtr.checkYourAnswersLabel"),
        original.utr,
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
