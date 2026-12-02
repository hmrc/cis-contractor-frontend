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

import connectors.ConstructionIndustrySchemeConnector
import models.address.Address
import models.add.SubcontractorName as AddSubcontractorName
import models.{TypeOfSubcontractor, UserAnswers}
import models.TypeOfSubcontractor.{Individualorsoletrader, Limitedcompany, Partnership, Trust}
import models.add.IndividualNamesOptions
import models.amend.AmendJourneyType
import models.contact.ContactMethodOptions
import models.requests.CreateAndUpdateSubcontractorPayload.{CompanyPayload, IndividualOrSoleTraderPayload, PartnershipPayload, TrustPayload}
import models.response.*
import pages.QuestionPage
import pages.add.*
import pages.add.partnership.*
import pages.add.company.*
import pages.add.trust.*
import play.api.Logging
import uk.gov.hmrc.http.HeaderCarrier
import models.requests.{SubcontractorRequest, UpdateSubcontractorForEditRequest, UpdateSubcontractorRequest, UpdateVerificationForEditRequest}
import pages.verify.CurrentVerificationBatchResponsePage
import queries.{AmendSubbieResourceRefQuery, CisIdQuery, OriginalSubcontractorQuery}

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class SubcontractorService @Inject() (
  cisConnector: ConstructionIndustrySchemeConnector
)(implicit ec: ExecutionContext)
    extends Logging {

  def createAndUpdateSubcontractor(
    userAnswers: UserAnswers
  )(implicit hc: HeaderCarrier): Future[Unit] =
    createAndUpdateSubcontractor(
      userAnswers = userAnswers,
      subJourneyId = None
    )

  def createAndUpdateSubcontractor(
    userAnswers: UserAnswers,
    subJourneyId: Option[String]
  )(implicit hc: HeaderCarrier): Future[Unit] =
    for {
      cisId             <- getCisId(userAnswers, subJourneyId)
      subcontractorType <- getSubcontractorType(
                             userAnswers = userAnswers,
                             subJourneyId = subJourneyId
                           )

      payload = subcontractorType match {
                  case Individualorsoletrader =>
                    individualOrSoleTraderPayloadFromUserAnswers(
                      cisId = cisId,
                      subcontractorType = subcontractorType,
                      userAnswers = userAnswers,
                      subJourneyId = subJourneyId
                    )

                  case Partnership =>
                    partnershipPayloadFromUserAnswers(
                      cisId = cisId,
                      subcontractorType = subcontractorType,
                      userAnswers = userAnswers,
                      subJourneyId = subJourneyId
                    )

                  case Limitedcompany =>
                    companyPayloadFromUserAnswers(
                      cisId = cisId,
                      subcontractorType = subcontractorType,
                      userAnswers = userAnswers,
                      subJourneyId = subJourneyId
                    )

                  case Trust =>
                    trustPayloadFromUserAnswers(
                      cisId = cisId,
                      subcontractorType = subcontractorType,
                      userAnswers = userAnswers,
                      subJourneyId = subJourneyId
                    )
                }

      _ <- cisConnector.createAndUpdateSubcontractor(payload)
    } yield ()

  def isDuplicateUTR(
    userAnswers: UserAnswers,
    utr: String
  )(implicit hc: HeaderCarrier): Future[Boolean] =
    isDuplicateUTR(userAnswers, utr, None)

  def isDuplicateUTR(
    userAnswers: UserAnswers,
    utr: String,
    subJourneyId: Option[String]
  )(implicit hc: HeaderCarrier): Future[Boolean] =
    for {
      cisId   <- getCisId(userAnswers, subJourneyId)
      utrList <- cisConnector.getSubcontractorUTRs(cisId.toString)
    } yield utrList.subcontractorUTRs.contains(utr)

  private def getCisId(
    userAnswers: UserAnswers,
    subJourneyId: Option[String] = None
  ): Future[String] = {
    val answer =
      subJourneyId match {
        case Some(id) => userAnswers.get(CisIdQuery(id))
        case None     => userAnswers.get(CisIdQuery)
      }

    answer match {
      case Some(cisId) => Future.successful(cisId)
      case None        => Future.failed(new RuntimeException("CisIdQuery not found in session data"))
    }
  }

  private def getSubcontractorType(
    userAnswers: UserAnswers,
    subJourneyId: Option[String] = None
  ): Future[TypeOfSubcontractor] = {
    val subcontractorType =
      subJourneyId match {
        case Some(id) => userAnswers.get(TypeOfSubcontractorPage(id))
        case None     => userAnswers.get(TypeOfSubcontractorPage)
      }

    subcontractorType match {
      case Some(value) =>
        Future.successful(value)

      case None =>
        Future.failed(
          new RuntimeException(
            "TypeOfSubcontractorPage not found in session data"
          )
        )
    }
  }

  private def partnershipPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    subJourneyId: Option[String] = None
  ): PartnershipPayload = {
    val address = subJourneyId
      .map(id => userAnswers.get(PartnershipAddressPage(id)))
      .getOrElse(userAnswers.get(PartnershipAddressPage))
    PartnershipPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      utr = pageValue(
        userAnswers,
        subJourneyId,
        PartnershipUniqueTaxpayerReferencePage.apply,
        PartnershipUniqueTaxpayerReferencePage
      ),
      partnerUtr = pageValue(
        userAnswers,
        subJourneyId,
        PartnershipNominatedPartnerUtrPage.apply,
        PartnershipNominatedPartnerUtrPage
      ),
      partnershipTradingName = pageValue(userAnswers, subJourneyId, PartnershipNamePage.apply, PartnershipNamePage),
      partnerTradingName = pageValue(
        userAnswers,
        subJourneyId,
        PartnershipNominatedPartnerNamePage.apply,
        PartnershipNominatedPartnerNamePage
      ),
      partnerNino = pageValue(
        userAnswers,
        subJourneyId,
        PartnershipNominatedPartnerNinoPage.apply,
        PartnershipNominatedPartnerNinoPage
      ),
      partnerCrn = pageValue(
        userAnswers,
        subJourneyId,
        PartnershipNominatedPartnerCrnPage.apply,
        PartnershipNominatedPartnerCrnPage
      ),
      addressLine1 = address.map(_.addressLine1),
      addressLine2 = address.flatMap(_.addressLine2),
      city = address.flatMap(_.addressLine3),
      county = address.flatMap(_.addressLine4),
      postcode = address.flatMap(_.postcode),
      country = address.flatMap(_.country).flatMap(_.name),
      emailAddress =
        pageValue(userAnswers, subJourneyId, PartnershipEmailAddressPage.apply, PartnershipEmailAddressPage),
      phoneNumber = pageValue(userAnswers, subJourneyId, PartnershipPhoneNumberPage.apply, PartnershipPhoneNumberPage),
      mobilePhoneNumber =
        pageValue(userAnswers, subJourneyId, PartnershipMobileNumberPage.apply, PartnershipMobileNumberPage),
      worksReferenceNumber = pageValue(
        userAnswers,
        subJourneyId,
        PartnershipWorksReferenceNumberPage.apply,
        PartnershipWorksReferenceNumberPage
      )
    )
  }

  private def pageValue[A](
    userAnswers: UserAnswers,
    subJourneyId: Option[String],
    nestedPage: String => QuestionPage[A],
    rootPage: QuestionPage[A]
  )(implicit reads: play.api.libs.json.Reads[A]): Option[A] =
    subJourneyId.map(id => userAnswers.get(nestedPage(id))).getOrElse(userAnswers.get(rootPage))

  private def individualOrSoleTraderPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    subJourneyId: Option[String] = None
  ): IndividualOrSoleTraderPayload = {
    val name    = pageValue(userAnswers, subJourneyId, SubcontractorNamePage.apply, SubcontractorNamePage)
    val address = pageValue(userAnswers, subJourneyId, AddressOfSubcontractorPage.apply, AddressOfSubcontractorPage)
    IndividualOrSoleTraderPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      firstName = name.map(_.firstName),
      secondName = name.flatMap(_.middleName),
      surname = name.map(_.lastName),
      tradingName =
        pageValue(userAnswers, subJourneyId, TradingNameOfSubcontractorPage.apply, TradingNameOfSubcontractorPage),
      addressLine1 = address.map(_.addressLine1),
      addressLine2 = address.flatMap(_.addressLine2),
      city = address.flatMap(_.addressLine3),
      county = address.flatMap(_.addressLine4),
      postcode = address.flatMap(_.postcode),
      country = address.flatMap(_.country).flatMap(_.name),
      nino = pageValue(userAnswers, subJourneyId, SubNationalInsuranceNumberPage.apply, SubNationalInsuranceNumberPage),
      utr = pageValue(
        userAnswers,
        subJourneyId,
        SubcontractorsUniqueTaxpayerReferencePage.apply,
        SubcontractorsUniqueTaxpayerReferencePage
      ),
      worksReferenceNumber =
        pageValue(userAnswers, subJourneyId, WorksReferenceNumberPage.apply, WorksReferenceNumberPage),
      emailAddress = pageValue(userAnswers, subJourneyId, IndividualEmailAddressPage.apply, IndividualEmailAddressPage),
      phoneNumber = pageValue(userAnswers, subJourneyId, IndividualPhoneNumberPage.apply, IndividualPhoneNumberPage),
      mobilePhoneNumber =
        pageValue(userAnswers, subJourneyId, IndividualMobileNumberPage.apply, IndividualMobileNumberPage)
    )
  }

  private def companyPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    subJourneyId: Option[String] = None
  ): CompanyPayload = {
    val address =
      subJourneyId match {
        case Some(id) => userAnswers.get(CompanyAddressPage(id))
        case None     => userAnswers.get(CompanyAddressPage)
      }

    CompanyPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      utr = pageValue(
        userAnswers,
        subJourneyId,
        CompanyUtrPage.apply,
        CompanyUtrPage
      ),
      crn = pageValue(
        userAnswers,
        subJourneyId,
        CompanyCrnPage.apply,
        CompanyCrnPage
      ),
      tradingName = pageValue(
        userAnswers,
        subJourneyId,
        CompanyNamePage.apply,
        CompanyNamePage
      ),
      addressLine1 = address.map(_.addressLine1),
      addressLine2 = address.flatMap(_.addressLine2),
      city = address.flatMap(_.addressLine3),
      county = address.flatMap(_.addressLine4),
      postcode = address.flatMap(_.postcode),
      country = address
        .flatMap(_.country)
        .flatMap(_.name),
      emailAddress = pageValue(
        userAnswers,
        subJourneyId,
        CompanyEmailAddressPage.apply,
        CompanyEmailAddressPage
      ),
      phoneNumber = pageValue(
        userAnswers,
        subJourneyId,
        CompanyPhoneNumberPage.apply,
        CompanyPhoneNumberPage
      ),
      mobilePhoneNumber = pageValue(
        userAnswers,
        subJourneyId,
        CompanyMobileNumberPage.apply,
        CompanyMobileNumberPage
      ),
      worksReferenceNumber = pageValue(
        userAnswers,
        subJourneyId,
        CompanyWorksReferencePage.apply,
        CompanyWorksReferencePage
      )
    )
  }

  private def trustPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    subJourneyId: Option[String] = None
  ): TrustPayload = {
    val address = subJourneyId
      .map(id => userAnswers.get(TrustAddressPage(id)))
      .getOrElse(userAnswers.get(TrustAddressPage))
    TrustPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      trustTradingName = pageValue(userAnswers, subJourneyId, TrustNamePage.apply, TrustNamePage),
      utr = pageValue(userAnswers, subJourneyId, TrustUtrPage.apply, TrustUtrPage),
      addressLine1 = address.map(_.addressLine1),
      addressLine2 = address.flatMap(_.addressLine2),
      city = address.flatMap(_.addressLine3),
      county = address.flatMap(_.addressLine4),
      postcode = address.flatMap(_.postcode),
      country = address.flatMap(_.country).flatMap(_.name),
      emailAddress = pageValue(userAnswers, subJourneyId, TrustEmailAddressPage.apply, TrustEmailAddressPage),
      phoneNumber = pageValue(userAnswers, subJourneyId, TrustPhoneNumberPage.apply, TrustPhoneNumberPage),
      mobilePhoneNumber = pageValue(userAnswers, subJourneyId, TrustMobileNumberPage.apply, TrustMobileNumberPage),
      worksReferenceNumber =
        pageValue(userAnswers, subJourneyId, TrustWorksReferencePage.apply, TrustWorksReferencePage)
    )
  }

  def getSubcontractor(
    cisId: String,
    subbieResourceRef: Long
  )(implicit hc: HeaderCarrier): Future[GetSubcontractorResponse] =
    cisConnector.getSubcontractor(cisId = cisId, subbieResourceRef = subbieResourceRef)

  def updateSubcontractor(
    userAnswers: UserAnswers,
    subbieResourceRef: Option[Long] = None
  )(implicit hc: HeaderCarrier): Future[Unit] =
    for {
      cisId             <- getCisId(userAnswers)
      subcontractorType <- getSubcontractorType(userAnswers)
      original          <- getOriginalSubcontractor(userAnswers)
      _                 <- validateAmendSubbieResourceRef(userAnswers, original, subbieResourceRef)

      subcontractor =
        updateSubcontractorFromUserAnswers(
          original = original,
          subcontractorType = subcontractorType,
          userAnswers = userAnswers
        )

      response <-
        cisConnector.updateSubcontractor(
          UpdateSubcontractorRequest(
            cisId = cisId,
            subcontractor = subcontractor
          )
        )
    } yield response

  def updateSubcontractorForEdit(
    amendJourneyType: AmendJourneyType,
    userAnswers: UserAnswers,
    subbieResourceRef: Option[Long] = None
  )(implicit hc: HeaderCarrier): Future[Unit] =
    for {
      cisId             <- getCisId(userAnswers)
      subcontractorType <- getSubcontractorType(userAnswers)
      original          <- getOriginalSubcontractor(userAnswers)

      _ <-
        validateAmendSubbieResourceRef(
          userAnswers = userAnswers,
          original = original,
          submittedSubbieResourceRef = subbieResourceRef
        )

      verificationForEdit <-
        getVerificationForEdit(
          amendJourneyType = amendJourneyType,
          subcontractorId = original.subcontractorId,
          userAnswers = userAnswers
        )

      subcontractor =
        updateSubcontractorFromUserAnswers(
          original = original,
          subcontractorType = subcontractorType,
          userAnswers = userAnswers
        )

      _ <-
        cisConnector.updateSubcontractorForEdit(
          UpdateSubcontractorForEditRequest(
            cisId = cisId,
            subcontractor = subcontractor,
            verificationForEdit = verificationForEdit
          )
        )
    } yield ()

  private def getVerificationForEdit(
    amendJourneyType: AmendJourneyType,
    subcontractorId: Long,
    userAnswers: UserAnswers
  ): Future[Option[UpdateVerificationForEditRequest]] =
    amendJourneyType match {
      case AmendJourneyType.InsufficientInfo =>
        Future.successful(None)

      case AmendJourneyType.UnmatchedInfo =>
        getVerificationForUnmatchedEdit(
          subcontractorId = subcontractorId,
          userAnswers = userAnswers
        ).map(Some(_))

      case AmendJourneyType.Standard =>
        Future.failed(
          new IllegalArgumentException(
            "Standard amend journey must use updateSubcontractor"
          )
        )
    }

  def submitAmendSubcontractor(
    amendJourneyType: AmendJourneyType,
    userAnswers: UserAnswers,
    subbieResourceRef: Option[Long] = None
  )(implicit hc: HeaderCarrier): Future[Unit] =
    amendJourneyType match {
      case AmendJourneyType.Standard =>
        updateSubcontractor(
          userAnswers = userAnswers,
          subbieResourceRef = subbieResourceRef
        )

      case AmendJourneyType.InsufficientInfo | AmendJourneyType.UnmatchedInfo =>
        updateSubcontractorForEdit(
          amendJourneyType = amendJourneyType,
          userAnswers = userAnswers,
          subbieResourceRef = subbieResourceRef
        )
    }

  private def getVerificationForUnmatchedEdit(
    subcontractorId: Long,
    userAnswers: UserAnswers
  ): Future[UpdateVerificationForEditRequest] =
    userAnswers.get(CurrentVerificationBatchResponsePage) match {
      case Some(batch) =>
        (
          for {
            verificationBatchResourceRef <-
              batch.verificationBatch.flatMap(_.verifBatchResourceRef)

            verificationResourceRef <-
              batch.verifications
                .find(_.subcontractorId.contains(subcontractorId))
                .flatMap(_.verificationResourceRef)
          } yield UpdateVerificationForEditRequest(
            verificationBatchResourceRef = verificationBatchResourceRef,
            verificationResourceRef = verificationResourceRef
          )
        ) match {
          case Some(request) =>
            Future.successful(request)

          case None =>
            Future.failed(
              new RuntimeException(
                s"Unable to update unmatched verification. " +
                  s"Missing verification resource references for subcontractorId=$subcontractorId"
              )
            )
        }

      case None =>
        Future.failed(
          new RuntimeException(
            s"CurrentVerificationBatchResponsePage not found in session data " +
              s"for subcontractorId=$subcontractorId"
          )
        )
    }

  private def validateAmendSubbieResourceRef(
    userAnswers: UserAnswers,
    original: SubcontractorResponse,
    submittedSubbieResourceRef: Option[Long]
  ): Future[Unit] =
    submittedSubbieResourceRef match {
      case Some(expectedRef) =>
        val storedRef   = userAnswers.get(AmendSubbieResourceRefQuery)
        val originalRef = original.subbieResourceRef

        if (storedRef.contains(expectedRef) && originalRef.contains(expectedRef)) {
          Future.successful(())
        } else {
          Future.failed(
            new RuntimeException(
              s"Stale amend session for subbieResourceRef=$expectedRef"
            )
          )
        }

      case None =>
        Future.successful(())
    }

  private def getOriginalSubcontractor(
    userAnswers: UserAnswers
  ): Future[SubcontractorResponse] =
    userAnswers.get(OriginalSubcontractorQuery) match {
      case Some(subcontractor) =>
        Future.successful(subcontractor)

      case None =>
        Future.failed(
          new RuntimeException(
            "OriginalSubcontractorQuery not found in session data"
          )
        )
    }

  private def toSubcontractorRequest(
    subcontractor: SubcontractorResponse
  ): SubcontractorRequest =
    SubcontractorRequest(
      subcontractorId = subcontractor.subcontractorId,
      utr = subcontractor.utr,
      pageVisited = subcontractor.pageVisited,
      partnerUtr = subcontractor.partnerUtr,
      crn = subcontractor.crn,
      firstName = subcontractor.firstName,
      nino = subcontractor.nino,
      secondName = subcontractor.secondName,
      surname = subcontractor.surname,
      partnershipTradingName = subcontractor.partnershipTradingName,
      tradingName = subcontractor.tradingName,
      subcontractorType = subcontractor.subcontractorType,
      addressLine1 = subcontractor.addressLine1,
      addressLine2 = subcontractor.addressLine2,
      addressLine3 = subcontractor.addressLine3,
      addressLine4 = subcontractor.addressLine4,
      country = subcontractor.country,
      postcode = subcontractor.postcode,
      emailAddress = subcontractor.emailAddress,
      phoneNumber = subcontractor.phoneNumber,
      mobilePhoneNumber = subcontractor.mobilePhoneNumber,
      worksReferenceNumber = subcontractor.worksReferenceNumber,
      createDate = subcontractor.createDate,
      lastUpdate = subcontractor.lastUpdate,
      subbieResourceRef = subcontractor.subbieResourceRef,
      matched = subcontractor.matched,
      autoVerified = subcontractor.autoVerified,
      verified = subcontractor.verified,
      verificationNumber = subcontractor.verificationNumber,
      taxTreatment = subcontractor.taxTreatment,
      verificationDate = subcontractor.verificationDate,
      version = subcontractor.version,
      updatedTaxTreatment = subcontractor.updatedTaxTreatment,
      lastMonthlyReturnDate = subcontractor.lastMonthlyReturnDate,
      pendingVerifications = subcontractor.pendingVerifications
    )

  private def updateSubcontractorFromUserAnswers(
    original: SubcontractorResponse,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers
  ): SubcontractorRequest = {

    val existing =
      toSubcontractorRequest(original)

    subcontractorType match {
      case Individualorsoletrader =>
        updateIndividual(
          existing,
          userAnswers
        )

      case Limitedcompany =>
        updateCompany(
          existing,
          userAnswers
        )

      case Partnership =>
        updatePartnership(
          existing,
          userAnswers
        )

      case Trust =>
        updateTrust(
          existing,
          userAnswers
        )
    }
  }

  private def updateCompany(
    existing: SubcontractorRequest,
    userAnswers: UserAnswers
  ): SubcontractorRequest = {

    val address =
      userAnswers.get(CompanyAddressPage)

    val removeAddress =
      userAnswers.get(CompanyAddressYesNoPage).contains(false)

    val contactMethodsYesNo =
      userAnswers.get(AddCompanyContactMethodsYesNoPage)

    val contactMethods =
      userAnswers.get(CompanyContactMethodOptionsPage)

    existing.copy(
      utr = updatedOptionalField(
        userAnswers.get(CompanyUtrPage),
        existing.utr,
        userAnswers.get(CompanyUtrYesNoPage).contains(false)
      ),
      crn = updatedOptionalField(
        userAnswers.get(CompanyCrnPage),
        existing.crn,
        userAnswers.get(CompanyCrnYesNoPage).contains(false)
      ),
      tradingName = userAnswers.get(CompanyNamePage).orElse(existing.tradingName),
      addressLine1 =
        updatedAddressField(address.map(_.addressLine1), existing.addressLine1, removeAddress, address.isDefined),
      addressLine2 =
        updatedAddressField(address.flatMap(_.addressLine2), existing.addressLine2, removeAddress, address.isDefined),
      addressLine3 =
        updatedAddressField(address.flatMap(_.addressLine3), existing.addressLine3, removeAddress, address.isDefined),
      addressLine4 =
        updatedAddressField(address.flatMap(_.addressLine4), existing.addressLine4, removeAddress, address.isDefined),
      country = updatedAddressField(
        address.flatMap(_.country).flatMap(_.name),
        existing.country,
        removeAddress,
        address.isDefined
      ),
      postcode = updatedAddressField(address.flatMap(_.postcode), existing.postcode, removeAddress, address.isDefined),
      emailAddress = updatedContactField(
        userAnswers.get(CompanyEmailAddressPage),
        existing.emailAddress,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Email
      ),
      phoneNumber = updatedContactField(
        userAnswers.get(CompanyPhoneNumberPage),
        existing.phoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Phone
      ),
      mobilePhoneNumber = updatedContactField(
        userAnswers.get(CompanyMobileNumberPage),
        existing.mobilePhoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Mobile
      ),
      worksReferenceNumber = updatedOptionalField(
        userAnswers.get(CompanyWorksReferencePage),
        existing.worksReferenceNumber,
        userAnswers.get(CompanyWorksReferenceYesNoPage).contains(false)
      )
    )
  }

  private def updatePartnership(existing: SubcontractorRequest, userAnswers: UserAnswers): SubcontractorRequest = {
    val address       = userAnswers.get(PartnershipAddressPage)
    val removeAddress =
      userAnswers.get(PartnershipAddressYesNoPage).contains(false)

    val contactMethodsYesNo =
      userAnswers.get(AddPartnershipContactMethodsYesNoPage)

    val contactMethods =
      userAnswers.get(PartnershipContactMethodOptionsPage)

    existing.copy(
      utr = updatedOptionalField(
        userAnswers.get(PartnershipUniqueTaxpayerReferencePage),
        existing.utr,
        userAnswers.get(PartnershipHasUtrYesNoPage).contains(false)
      ),
      partnerUtr = updatedOptionalField(
        userAnswers.get(PartnershipNominatedPartnerUtrPage),
        existing.partnerUtr,
        userAnswers.get(PartnershipNominatedPartnerUtrYesNoPage).contains(false)
      ),
      partnershipTradingName = userAnswers.get(PartnershipNamePage).orElse(existing.partnershipTradingName),
      tradingName = userAnswers.get(PartnershipNominatedPartnerNamePage).orElse(existing.tradingName),
      nino = updatedOptionalField(
        userAnswers.get(PartnershipNominatedPartnerNinoPage),
        existing.nino,
        userAnswers.get(PartnershipNominatedPartnerNinoYesNoPage).contains(false)
      ),
      crn = updatedOptionalField(
        userAnswers.get(PartnershipNominatedPartnerCrnPage),
        existing.crn,
        userAnswers.get(PartnershipNominatedPartnerCrnYesNoPage).contains(false)
      ),
      addressLine1 =
        updatedAddressField(address.map(_.addressLine1), existing.addressLine1, removeAddress, address.isDefined),
      addressLine2 =
        updatedAddressField(address.flatMap(_.addressLine2), existing.addressLine2, removeAddress, address.isDefined),
      addressLine3 =
        updatedAddressField(address.flatMap(_.addressLine3), existing.addressLine3, removeAddress, address.isDefined),
      addressLine4 =
        updatedAddressField(address.flatMap(_.addressLine4), existing.addressLine4, removeAddress, address.isDefined),
      country = updatedAddressField(
        address.flatMap(_.country).flatMap(_.name),
        existing.country,
        removeAddress,
        address.isDefined
      ),
      postcode = updatedAddressField(address.flatMap(_.postcode), existing.postcode, removeAddress, address.isDefined),
      emailAddress = updatedContactField(
        userAnswers.get(PartnershipEmailAddressPage),
        existing.emailAddress,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Email
      ),
      phoneNumber = updatedContactField(
        userAnswers.get(PartnershipPhoneNumberPage),
        existing.phoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Phone
      ),
      mobilePhoneNumber = updatedContactField(
        userAnswers.get(PartnershipMobileNumberPage),
        existing.mobilePhoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Mobile
      ),
      worksReferenceNumber = updatedOptionalField(
        userAnswers.get(PartnershipWorksReferenceNumberPage),
        existing.worksReferenceNumber,
        userAnswers.get(PartnershipWorksReferenceNumberYesNoPage).contains(false)
      )
    )
  }

  private def updateTrust(
    existing: SubcontractorRequest,
    userAnswers: UserAnswers
  ): SubcontractorRequest = {

    val address =
      userAnswers.get(TrustAddressPage)

    val removeAddress =
      userAnswers.get(TrustAddressYesNoPage).contains(false)

    val contactMethodsYesNo =
      userAnswers.get(AddTrustContactMethodsYesNoPage)

    val contactMethods =
      userAnswers.get(TrustContactMethodOptionsPage)

    existing.copy(
      utr = updatedOptionalField(
        userAnswers.get(TrustUtrPage),
        existing.utr,
        userAnswers.get(TrustUtrYesNoPage).contains(false)
      ),
      tradingName = userAnswers.get(TrustNamePage).orElse(existing.tradingName),
      addressLine1 =
        updatedAddressField(address.map(_.addressLine1), existing.addressLine1, removeAddress, address.isDefined),
      addressLine2 =
        updatedAddressField(address.flatMap(_.addressLine2), existing.addressLine2, removeAddress, address.isDefined),
      addressLine3 =
        updatedAddressField(address.flatMap(_.addressLine3), existing.addressLine3, removeAddress, address.isDefined),
      addressLine4 =
        updatedAddressField(address.flatMap(_.addressLine4), existing.addressLine4, removeAddress, address.isDefined),
      country = updatedAddressField(
        address.flatMap(_.country).flatMap(_.name),
        existing.country,
        removeAddress,
        address.isDefined
      ),
      postcode = updatedAddressField(address.flatMap(_.postcode), existing.postcode, removeAddress, address.isDefined),
      emailAddress = updatedContactField(
        userAnswers.get(TrustEmailAddressPage),
        existing.emailAddress,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Email
      ),
      phoneNumber = updatedContactField(
        userAnswers.get(TrustPhoneNumberPage),
        existing.phoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Phone
      ),
      mobilePhoneNumber = updatedContactField(
        userAnswers.get(TrustMobileNumberPage),
        existing.mobilePhoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Mobile
      ),
      worksReferenceNumber = updatedOptionalField(
        userAnswers.get(TrustWorksReferencePage),
        existing.worksReferenceNumber,
        userAnswers.get(TrustWorksReferenceYesNoPage).contains(false)
      )
    )
  }

  private def updateIndividual(
    existing: SubcontractorRequest,
    userAnswers: UserAnswers
  ): SubcontractorRequest = {

    val name =
      userAnswers.get(SubcontractorNamePage)

    val address =
      userAnswers.get(AddressOfSubcontractorPage)

    val individualNamesOptions =
      userAnswers.get(IndividualNamesOptionsPage)

    val removeAddress =
      userAnswers.get(SubAddressYesNoPage).contains(false)

    val contactMethodsYesNo =
      userAnswers.get(AddIndividualContactMethodsYesNoPage)

    val contactMethods =
      userAnswers.get(IndividualContactMethodOptionsPage)

    existing.copy(
      firstName = updateNameField(
        name.map(_.firstName),
        existing.firstName,
        individualNamesOptions,
        IndividualNamesOptions.SubcontractorName
      ),
      secondName = updateNameField(
        name.flatMap(_.middleName),
        existing.secondName,
        individualNamesOptions,
        IndividualNamesOptions.SubcontractorName
      ),
      surname = updateNameField(
        name.map(_.lastName),
        existing.surname,
        individualNamesOptions,
        IndividualNamesOptions.SubcontractorName
      ),
      tradingName = updateNameField(
        userAnswers.get(TradingNameOfSubcontractorPage),
        existing.tradingName,
        individualNamesOptions,
        IndividualNamesOptions.TradingName
      ),
      nino = updatedOptionalField(
        userAnswers.get(SubNationalInsuranceNumberPage),
        existing.nino,
        userAnswers.get(NationalInsuranceNumberYesNoPage).contains(false)
      ),
      utr = updatedOptionalField(
        userAnswers.get(SubcontractorsUniqueTaxpayerReferencePage),
        existing.utr,
        userAnswers.get(UniqueTaxpayerReferenceYesNoPage).contains(false)
      ),
      addressLine1 =
        updatedAddressField(address.map(_.addressLine1), existing.addressLine1, removeAddress, address.isDefined),
      addressLine2 =
        updatedAddressField(address.flatMap(_.addressLine2), existing.addressLine2, removeAddress, address.isDefined),
      addressLine3 =
        updatedAddressField(address.flatMap(_.addressLine3), existing.addressLine3, removeAddress, address.isDefined),
      addressLine4 =
        updatedAddressField(address.flatMap(_.addressLine4), existing.addressLine4, removeAddress, address.isDefined),
      country = updatedAddressField(
        address.flatMap(_.country).flatMap(_.name),
        existing.country,
        removeAddress,
        address.isDefined
      ),
      postcode = updatedAddressField(address.flatMap(_.postcode), existing.postcode, removeAddress, address.isDefined),
      emailAddress = updatedContactField(
        userAnswers.get(IndividualEmailAddressPage),
        existing.emailAddress,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Email
      ),
      phoneNumber = updatedContactField(
        userAnswers.get(IndividualPhoneNumberPage),
        existing.phoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Phone
      ),
      mobilePhoneNumber = updatedContactField(
        userAnswers.get(IndividualMobileNumberPage),
        existing.mobilePhoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Mobile
      ),
      worksReferenceNumber = updatedOptionalField(
        userAnswers.get(WorksReferenceNumberPage),
        existing.worksReferenceNumber,
        userAnswers.get(WorksReferenceNumberYesNoPage).contains(false)
      )
    )
  }

  private def updatedOptionalField(
    amended: Option[String],
    existing: Option[String],
    removeField: Boolean
  ): Option[String] =
    if (removeField) Some("") else amended.orElse(existing)

  private def updateNameField(
    amended: Option[String],
    existing: Option[String],
    namesOptions: Option[Set[IndividualNamesOptions]],
    namesOption: IndividualNamesOptions
  ): Option[String] =
    namesOptions match {
      case Some(selectedMethods) if selectedMethods.contains(namesOption) =>
        amended.orElse(existing.map(_ => ""))
      case Some(_)                                                        =>
        existing.map(_ => "")
      case None                                                           =>
        amended.orElse(existing)
    }

  private def updatedContactField(
    amended: Option[String],
    existing: Option[String],
    contactMethodsYesNo: Option[Boolean],
    contactMethods: Option[Set[ContactMethodOptions]],
    contactMethod: ContactMethodOptions
  ): Option[String] =
    contactMethodsYesNo match {
      case Some(false) =>
        Some("")
      case Some(true)  =>
        contactMethods match {
          case Some(selectedMethods) if selectedMethods.contains(contactMethod) =>
            amended.orElse(existing.map(_ => ""))
          case Some(_)                                                          =>
            existing.map(_ => "")
          case None                                                             =>
            existing
        }
      case None        =>
        amended.orElse(existing)
    }

  private def updatedAddressField(
    amended: Option[String],
    existing: Option[String],
    removeAddress: Boolean,
    addressAmended: Boolean
  ): Option[String] =
    if (removeAddress) Some("")
    else if (addressAmended) amended.orElse(existing.map(_ => ""))
    else existing

}
