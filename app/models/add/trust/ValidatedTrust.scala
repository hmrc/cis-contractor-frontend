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

package models.add.trust

import models.address.Address
import models.contact.ContactMethodOptions
import models.*
import models.JourneyNamespace.AmendSubcontractor
import pages.add.TypeOfSubcontractorPage
import pages.add.trust.*
import play.api.libs.json.Reads

final case class ValidatedTrust(
  trustName: String,
  trustAddress: Option[Address],
  trustContactMethodOptions: Option[Set[TrustContactMethodOptions]],
  trustEmail: Option[String],
  trustPhone: Option[String],
  trustMobile: Option[String],
  trustUtr: Option[String],
  trustWorkRefNumber: Option[String]
)

object ValidatedTrust extends Validation {

  def build(answers: UserAnswers): Either[ValidationError, ValidatedTrust] =
    buildTrust(answers, getPageValue(answers, TrustNamePage))

  // Multi-tab
  def build(
    answers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  ): Either[ValidationError, ValidatedTrust] =
    for {
      _                         <- validateType(answers, id, namespace)
      trustName                 <- getPageValue(answers, TrustNamePage(id, namespace))
      trustAddress              <- getOptionalPageValue(
                                     answers,
                                     TrustAddressPage(id, namespace),
                                     TrustAddressYesNoPage(id, namespace)
                                   )
      trustContactMethodOptions <- getOptionalPageValue(
                                     answers,
                                     TrustContactMethodOptionsPage(id, namespace),
                                     AddTrustContactMethodsYesNoPage(id, namespace)
                                   ).flatMap {
                                     case Some(methods) if methods.nonEmpty => Right(Some(methods))
                                     case Some(_)                           => Left(InvalidAnswer(TrustContactMethodOptionsPage(id, namespace)))
                                     case None                              => Right(None)
                                   }
      trustEmail                <- getContactPageValue(
                                     answers,
                                     trustContactMethodOptions,
                                     TrustEmailAddressPage(id, namespace),
                                     ContactMethodOptions.Email
                                   )
      trustPhone                <- getContactPageValue(
                                     answers,
                                     trustContactMethodOptions,
                                     TrustPhoneNumberPage(id, namespace),
                                     ContactMethodOptions.Phone
                                   )
      trustMobile               <- getContactPageValue(
                                     answers,
                                     trustContactMethodOptions,
                                     TrustMobileNumberPage(id, namespace),
                                     ContactMethodOptions.Mobile
                                   )
      trustUtr                  <- getOptionalPageValue(
                                     answers,
                                     TrustUtrPage(id, namespace),
                                     TrustUtrYesNoPage(id, namespace)
                                   )
      trustWorkRefNumber        <- getOptionalPageValue(
                                     answers,
                                     TrustWorksReferencePage(id, namespace),
                                     TrustWorksReferenceYesNoPage(id, namespace)
                                   )
    } yield ValidatedTrust(
      trustName = trustName,
      trustAddress = trustAddress,
      trustContactMethodOptions = trustContactMethodOptions,
      trustEmail = trustEmail,
      trustPhone = trustPhone,
      trustMobile = trustMobile,
      trustUtr = trustUtr,
      trustWorkRefNumber = trustWorkRefNumber
    )

  def buildForAmend(answers: UserAnswers): Either[ValidationError, ValidatedTrust] =
    buildTrust(answers, getAmendPageValue(answers, TrustNamePage))

  def buildForAmend(answers: UserAnswers, subJourneyId: String): Either[ValidationError, ValidatedTrust] =
    buildTrust(answers, getAmendPageValue(answers, TrustNamePage(subJourneyId, AmendSubcontractor)), subJourneyId)

  private def buildTrust(
    answers: UserAnswers,
    trustName: Either[ValidationError, String]
  ): Either[ValidationError, ValidatedTrust] =
    for {
      _ <- validateType(answers)

      trustName <- trustName

      trustAddress <- getOptionalPageValue(answers, TrustAddressPage, TrustAddressYesNoPage)

      trustContactMethodOptions <-
        getOptionalPageValue(answers, TrustContactMethodOptionsPage, AddTrustContactMethodsYesNoPage).flatMap {
          case Some(methods) if methods.nonEmpty =>
            Right(Some(methods))

          case Some(_) =>
            Left(InvalidAnswer(TrustContactMethodOptionsPage))

          case None =>
            Right(None)
        }

      trustEmail  <-
        getContactPageValue(answers, trustContactMethodOptions, TrustEmailAddressPage, ContactMethodOptions.Email)
      trustPhone  <-
        getContactPageValue(answers, trustContactMethodOptions, TrustPhoneNumberPage, ContactMethodOptions.Phone)
      trustMobile <-
        getContactPageValue(answers, trustContactMethodOptions, TrustMobileNumberPage, ContactMethodOptions.Mobile)

      trustUtr <- getOptionalPageValue(answers, TrustUtrPage, TrustUtrYesNoPage)

      trustWorkRefNumber <- getOptionalPageValue(answers, TrustWorksReferencePage, TrustWorksReferenceYesNoPage)

    } yield ValidatedTrust(
      trustName = trustName,
      trustAddress = trustAddress,
      trustContactMethodOptions = trustContactMethodOptions,
      trustEmail = trustEmail,
      trustPhone = trustPhone,
      trustMobile = trustMobile,
      trustUtr = trustUtr,
      trustWorkRefNumber = trustWorkRefNumber
    )

  private def buildTrust(
    answers: UserAnswers,
    trustName: Either[ValidationError, String],
    subJourneyId: String
  ): Either[ValidationError, ValidatedTrust] =
    for {
      _ <- validateType(answers, subJourneyId, AmendSubcontractor)

      trustName <- trustName

      trustAddress <- getOptionalPageValue(
                        answers,
                        TrustAddressPage(subJourneyId, AmendSubcontractor),
                        TrustAddressYesNoPage(subJourneyId, AmendSubcontractor)
                      )

      trustContactMethodOptions <-
        getOptionalPageValue(
          answers,
          TrustContactMethodOptionsPage(subJourneyId, AmendSubcontractor),
          AddTrustContactMethodsYesNoPage(subJourneyId, AmendSubcontractor)
        ).flatMap {
          case Some(methods) if methods.nonEmpty =>
            Right(Some(methods))

          case Some(_) =>
            Left(InvalidAnswer(TrustContactMethodOptionsPage(subJourneyId, AmendSubcontractor)))

          case None =>
            Right(None)
        }

      trustEmail  <-
        getContactPageValue(
          answers,
          trustContactMethodOptions,
          TrustEmailAddressPage(subJourneyId, AmendSubcontractor),
          ContactMethodOptions.Email
        )
      trustPhone  <-
        getContactPageValue(
          answers,
          trustContactMethodOptions,
          TrustPhoneNumberPage(subJourneyId, AmendSubcontractor),
          ContactMethodOptions.Phone
        )
      trustMobile <-
        getContactPageValue(
          answers,
          trustContactMethodOptions,
          TrustMobileNumberPage(subJourneyId, AmendSubcontractor),
          ContactMethodOptions.Mobile
        )

      trustUtr <- getOptionalPageValue(
                    answers,
                    TrustUtrPage(subJourneyId, AmendSubcontractor),
                    TrustUtrYesNoPage(subJourneyId, AmendSubcontractor)
                  )

      trustWorkRefNumber <-
        getOptionalPageValue(
          answers,
          TrustWorksReferencePage(subJourneyId, AmendSubcontractor),
          TrustWorksReferenceYesNoPage(subJourneyId, AmendSubcontractor)
        )

    } yield ValidatedTrust(
      trustName = trustName,
      trustAddress = trustAddress,
      trustContactMethodOptions = trustContactMethodOptions,
      trustEmail = trustEmail,
      trustPhone = trustPhone,
      trustMobile = trustMobile,
      trustUtr = trustUtr,
      trustWorkRefNumber = trustWorkRefNumber
    )

  private def validateType(answers: UserAnswers): Either[ValidationError, Unit] =
    getPageValue(answers, TypeOfSubcontractorPage).flatMap {
      case TypeOfSubcontractor.Trust => Right(())
      case _                         => Left(InvalidAnswer(TypeOfSubcontractorPage))
    }

  // Multi-tab
  private def validateType(
    answers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  ): Either[ValidationError, Unit] =
    getPageValue(answers, TypeOfSubcontractorPage(id, namespace)).flatMap {
      case TypeOfSubcontractor.Trust => Right(())
      case _                         => Left(InvalidAnswer(TypeOfSubcontractorPage(id, namespace)))
    }
}
