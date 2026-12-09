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

package models.add.company

import models.address.Address
import models.contact.ContactMethodOptions
import models.*
import models.JourneyNamespace.AmendSubcontractor
import pages.add.TypeOfSubcontractorPage
import pages.add.company.*
import pages.QuestionPage
import play.api.libs.json.Reads

final case class ValidatedCompany(
  companyName: String,
  companyAddress: Option[Address],
  companyContactMethodOptions: Option[Set[CompanyContactMethodOptions]],
  companyEmail: Option[String],
  companyPhone: Option[String],
  companyMobile: Option[String],
  companyUtr: Option[String],
  companyCrn: Option[String],
  companyWorksReferenceNumber: Option[String]
)

object ValidatedCompany extends Validation {

  def build(answers: UserAnswers): Either[ValidationError, ValidatedCompany] =
    buildCompany(
      answers,
      getPageValue(answers, CompanyNamePage)
    )

  def build(answers: UserAnswers, id: String, namespace: JourneyNamespace): Either[ValidationError, ValidatedCompany] =
    for {
      _                           <- validateType(answers, id, namespace)
      companyName                 <- getPageValue(answers, CompanyNamePage(id, namespace))
      companyAddress              <- getOptionalPageValue(
                                       answers,
                                       CompanyAddressPage(id, namespace),
                                       CompanyAddressYesNoPage(id, namespace)
                                     )
      companyContactMethodOptions <-
        getOptionalPageValue(
          answers,
          CompanyContactMethodOptionsPage(id, namespace),
          AddCompanyContactMethodsYesNoPage(id, namespace)
        ).flatMap {
          case Some(methods) if methods.nonEmpty =>
            Right(Some(methods))
          case Some(_)                           =>
            Left(InvalidAnswer(CompanyContactMethodOptionsPage(id, namespace)))
          case None                              =>
            Right(None)
        }
      companyEmail                <- getContactPageValue(
                                       answers,
                                       companyContactMethodOptions,
                                       CompanyEmailAddressPage(id, namespace),
                                       ContactMethodOptions.Email
                                     )
      companyPhone                <- getContactPageValue(
                                       answers,
                                       companyContactMethodOptions,
                                       CompanyPhoneNumberPage(id, namespace),
                                       ContactMethodOptions.Phone
                                     )
      companyMobile               <- getContactPageValue(
                                       answers,
                                       companyContactMethodOptions,
                                       CompanyMobileNumberPage(id, namespace),
                                       ContactMethodOptions.Mobile
                                     )
      companyUtr                  <-
        getOptionalPageValue(
          answers,
          CompanyUtrPage(id, namespace),
          CompanyUtrYesNoPage(id, namespace)
        )
      companyCrn                  <-
        getOptionalPageValue(
          answers,
          CompanyCrnPage(id, namespace),
          CompanyCrnYesNoPage(id, namespace)
        )
      companyWorksReferenceNumber <-
        getOptionalPageValue(
          answers,
          CompanyWorksReferencePage(id, namespace),
          CompanyWorksReferenceYesNoPage(id, namespace)
        )

    } yield ValidatedCompany(
      companyName,
      companyAddress,
      companyContactMethodOptions,
      companyEmail,
      companyPhone,
      companyMobile,
      companyUtr,
      companyCrn,
      companyWorksReferenceNumber
    )

  def buildForAmend(
    answers: UserAnswers,
    subJourneyId: Option[String] = None
  ): Either[ValidationError, ValidatedCompany] =
    buildCompany(
      answers,
      getAmendPageValue(answers, amendPage(subJourneyId, CompanyNamePage, CompanyNamePage.apply)),
      subJourneyId
    )

  private def buildCompany(
    answers: UserAnswers,
    companyName: Either[ValidationError, String],
    subJourneyId: Option[String] = None
  ): Either[ValidationError, ValidatedCompany] =
    for {
      _                           <- subJourneyId match {
                                       case Some(id) => validateType(answers, id, AmendSubcontractor)
                                       case None     => validateType(answers)
                                     }
      companyName                 <- companyName
      companyAddress              <- getOptionalPageValue(
                                       answers,
                                       amendPage(subJourneyId, CompanyAddressPage, CompanyAddressPage.apply),
                                       amendPage(subJourneyId, CompanyAddressYesNoPage, CompanyAddressYesNoPage.apply)
                                     )
      companyContactMethodOptions <-
        getOptionalPageValue(
          answers,
          amendPage(subJourneyId, CompanyContactMethodOptionsPage, CompanyContactMethodOptionsPage.apply),
          amendPage(subJourneyId, AddCompanyContactMethodsYesNoPage, AddCompanyContactMethodsYesNoPage.apply)
        ).flatMap {
          case Some(methods) if methods.nonEmpty =>
            Right(Some(methods))
          case Some(_)                           =>
            Left(
              InvalidAnswer(
                amendPage(subJourneyId, CompanyContactMethodOptionsPage, CompanyContactMethodOptionsPage.apply)
              )
            )
          case None                              =>
            Right(None)
        }

      companyEmail <- getContactPageValue(
                        answers,
                        companyContactMethodOptions,
                        amendPage(subJourneyId, CompanyEmailAddressPage, CompanyEmailAddressPage.apply),
                        ContactMethodOptions.Email
                      )

      companyPhone <- getContactPageValue(
                        answers,
                        companyContactMethodOptions,
                        amendPage(subJourneyId, CompanyPhoneNumberPage, CompanyPhoneNumberPage.apply),
                        ContactMethodOptions.Phone
                      )

      companyMobile <- getContactPageValue(
                         answers,
                         companyContactMethodOptions,
                         amendPage(subJourneyId, CompanyMobileNumberPage, CompanyMobileNumberPage.apply),
                         ContactMethodOptions.Mobile
                       )

      companyUtr <- getOptionalPageValue(
                      answers,
                      amendPage(subJourneyId, CompanyUtrPage, CompanyUtrPage.apply),
                      amendPage(subJourneyId, CompanyUtrYesNoPage, CompanyUtrYesNoPage.apply)
                    )

      companyCrn <- getOptionalPageValue(
                      answers,
                      amendPage(subJourneyId, CompanyCrnPage, CompanyCrnPage.apply),
                      amendPage(subJourneyId, CompanyCrnYesNoPage, CompanyCrnYesNoPage.apply)
                    )

      companyWorksReferenceNumber <- getOptionalPageValue(
                                       answers,
                                       amendPage(
                                         subJourneyId,
                                         CompanyWorksReferencePage,
                                         CompanyWorksReferencePage.apply
                                       ),
                                       amendPage(
                                         subJourneyId,
                                         CompanyWorksReferenceYesNoPage,
                                         CompanyWorksReferenceYesNoPage.apply
                                       )
                                     )

    } yield ValidatedCompany(
      companyName,
      companyAddress,
      companyContactMethodOptions,
      companyEmail,
      companyPhone,
      companyMobile,
      companyUtr,
      companyCrn,
      companyWorksReferenceNumber
    )

  private def amendPage[A](
    subJourneyId: Option[String],
    legacyPage: QuestionPage[A],
    scopedPage: (String, JourneyNamespace) => QuestionPage[A]
  ): QuestionPage[A] =
    subJourneyId.fold(legacyPage)(id => scopedPage(id, AmendSubcontractor))

  private def validateType(answers: UserAnswers): Either[ValidationError, Unit] =
    getPageValue(answers, TypeOfSubcontractorPage).flatMap {
      case TypeOfSubcontractor.Limitedcompany => Right(())
      case _                                  => Left(InvalidAnswer(TypeOfSubcontractorPage))
    }

  private def validateType(
    answers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  ): Either[ValidationError, Unit] =
    getPageValue(answers, TypeOfSubcontractorPage(id, namespace)).flatMap {
      case TypeOfSubcontractor.Limitedcompany => Right(())
      case _                                  => Left(InvalidAnswer(TypeOfSubcontractorPage(id, namespace)))
    }
}
