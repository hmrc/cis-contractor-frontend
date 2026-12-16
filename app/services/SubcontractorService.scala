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
import models.{JourneyNamespace, TypeOfSubcontractor, UserAnswers}
import models.TypeOfSubcontractor.{Individualorsoletrader, Limitedcompany, Partnership, Trust}
import models.add.IndividualNamesOptions
import models.amend.AmendJourneyType
import models.contact.ContactMethodOptions
import models.requests.CreateAndUpdateSubcontractorPayload.{CompanyPayload, IndividualOrSoleTraderPayload, PartnershipPayload, TrustPayload}
import models.response.*
import models.JourneyNamespace.AmendSubcontractor
import pages.add.*
import pages.add.partnership.*
import pages.add.company.*
import pages.add.trust.*
import play.api.Logging
import uk.gov.hmrc.http.HeaderCarrier
import models.requests.{SubcontractorRequest, UpdateSubcontractorForEditRequest, UpdateSubcontractorRequest, UpdateVerificationForEditRequest}
import pages.finalvalidation.FinalValidationBaseUtrPage
import pages.verify.CurrentVerificationBatchResponsePage
import queries.*

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class SubcontractorService @Inject() (
  cisConnector: ConstructionIndustrySchemeConnector
)(implicit ec: ExecutionContext)
    extends Logging {

  def createAndUpdateSubcontractor(userAnswers: UserAnswers)(implicit hc: HeaderCarrier): Future[Unit] =
    for {
      cisId             <- getCisId(userAnswers)
      subcontractorType <- getSubcontractorType(userAnswers)

      payload = {
        subcontractorType match {
          case Individualorsoletrader =>
            individualOrSoleTraderPayloadFromUserAnswers(cisId, subcontractorType, userAnswers)

          case Partnership =>
            partnershipPayloadFromUserAnswers(cisId, subcontractorType, userAnswers)

          case Limitedcompany =>
            companyPayloadFromUserAnswers(cisId, subcontractorType, userAnswers)

          case Trust =>
            trustPayloadFromUserAnswers(cisId, subcontractorType, userAnswers)
        }
      }

      _ <- cisConnector.createAndUpdateSubcontractor(payload)
    } yield ()

  def createAndUpdateSubcontractor(
    userAnswers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  )(implicit hc: HeaderCarrier): Future[Unit] =
    if (namespace != JourneyNamespace.AddSubcontractor) {
      Future.failed(new IllegalArgumentException("Subcontractor creation is only supported for Add Subcontractor"))
    } else {
      for {
        cisId             <- getCisId(userAnswers, id, namespace)
        subcontractorType <- getSubcontractorType(userAnswers, id, namespace)

        payload = subcontractorType match {
                    case Individualorsoletrader =>
                      individualOrSoleTraderPayloadFromUserAnswers(cisId, subcontractorType, userAnswers, id, namespace)
                    case Partnership            =>
                      partnershipPayloadFromUserAnswers(cisId, subcontractorType, userAnswers, id, namespace)
                    case Limitedcompany         =>
                      companyPayloadFromUserAnswers(cisId, subcontractorType, userAnswers, id, namespace)
                    case Trust                  =>
                      trustPayloadFromUserAnswers(cisId, subcontractorType, userAnswers, id, namespace)
                  }

        _ <- cisConnector.createAndUpdateSubcontractor(payload)
      } yield ()
    }

  def isDuplicateUTR(
    userAnswers: UserAnswers,
    utr: String
  )(implicit hc: HeaderCarrier): Future[Boolean] =
    for {
      cisId   <- getCisId(userAnswers)
      utrList <- cisConnector.getSubcontractorUTRs(cisId)
    } yield utrList.subcontractorUTRs.contains(utr)

  def isDuplicateUTR(
    userAnswers: UserAnswers,
    utr: String,
    id: String,
    namespace: JourneyNamespace
  )(implicit hc: HeaderCarrier): Future[Boolean] =
    for {
      cisId     <- getCisId(userAnswers, id, namespace)
      duplicate <- if (
                     namespace == JourneyNamespace.SubcontractorFinalValidation &&
                     userAnswers.get(FinalValidationBaseUtrPage(id)).contains(utr)
                   ) {
                     Future.successful(false)
                   } else {
                     cisConnector.getSubcontractorUTRs(cisId).map(_.subcontractorUTRs.contains(utr))
                   }
    } yield duplicate

  private def getCisId(userAnswers: UserAnswers): Future[String] =
    userAnswers.get(CisIdQuery) match {
      case Some(cisId) => Future.successful(cisId)
      case None        => Future.failed(new RuntimeException("CisIdQuery not found in session data"))
    }

  private def getCisId(
    userAnswers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  ): Future[String] =
    userAnswers.get(CisIdQuery(id, namespace)) match {
      case Some(cisId) => Future.successful(cisId)
      case None        => Future.failed(new RuntimeException("CisIdQuery not found in session data"))
    }

  private def getSubcontractorType(userAnswers: UserAnswers): Future[TypeOfSubcontractor] =
    userAnswers.get(TypeOfSubcontractorPage) match {
      case Some(subcontractorType) => Future.successful(subcontractorType)
      case None                    => Future.failed(new RuntimeException("TypeOfSubcontractorPage not found in session data"))
    }

  private def getSubcontractorType(
    userAnswers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  ): Future[TypeOfSubcontractor] =
    userAnswers.get(TypeOfSubcontractorPage(id, namespace)) match {
      case Some(subcontractorType) => Future.successful(subcontractorType)
      case None                    => Future.failed(new RuntimeException("TypeOfSubcontractorPage not found in session data"))
    }

  private def amendPage[A](
    subJourneyId: Option[String],
    legacyPage: Gettable[A],
    scopedPage: (String, JourneyNamespace) => Gettable[A]
  ): Gettable[A] =
    subJourneyId.fold(legacyPage)(id => scopedPage(id, AmendSubcontractor))

  private def partnershipPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers
  ): PartnershipPayload = {

    val address = userAnswers.get(PartnershipAddressPage)

    PartnershipPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      utr = userAnswers.get(PartnershipUniqueTaxpayerReferencePage),
      partnerUtr = userAnswers.get(PartnershipNominatedPartnerUtrPage),
      partnershipTradingName = userAnswers.get(PartnershipNamePage),
      partnerTradingName = userAnswers.get(PartnershipNominatedPartnerNamePage),
      partnerNino = userAnswers.get(PartnershipNominatedPartnerNinoPage),
      partnerCrn = userAnswers.get(PartnershipNominatedPartnerCrnPage),
      addressLine1 = address.map(_.addressLine1),
      addressLine2 = address.flatMap(_.addressLine2),
      city = address.flatMap(_.addressLine3),
      county = address.flatMap(_.addressLine4),
      postcode = address.flatMap(_.postcode),
      country = address.flatMap(_.country).flatMap(_.name),
      emailAddress = userAnswers.get(PartnershipEmailAddressPage),
      phoneNumber = userAnswers.get(PartnershipPhoneNumberPage),
      mobilePhoneNumber = userAnswers.get(PartnershipMobileNumberPage),
      worksReferenceNumber = userAnswers.get(PartnershipWorksReferenceNumberPage)
    )
  }

  private def individualOrSoleTraderPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers
  ): IndividualOrSoleTraderPayload =
    IndividualOrSoleTraderPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      firstName = userAnswers.get(SubcontractorNamePage).map(_.firstName),
      secondName = userAnswers.get(SubcontractorNamePage).flatMap(_.middleName),
      surname = userAnswers.get(SubcontractorNamePage).map(_.lastName),
      tradingName = userAnswers.get(TradingNameOfSubcontractorPage),
      addressLine1 = userAnswers.get(AddressOfSubcontractorPage).map(_.addressLine1),
      addressLine2 = userAnswers.get(AddressOfSubcontractorPage).flatMap(_.addressLine2),
      city = userAnswers.get(AddressOfSubcontractorPage).flatMap(_.addressLine3),
      county = userAnswers.get(AddressOfSubcontractorPage).flatMap(_.addressLine4),
      postcode = userAnswers.get(AddressOfSubcontractorPage).flatMap(_.postcode),
      country = userAnswers.get(AddressOfSubcontractorPage).flatMap(_.country).flatMap(_.name),
      nino = userAnswers.get(SubNationalInsuranceNumberPage),
      utr = userAnswers.get(SubcontractorsUniqueTaxpayerReferencePage),
      worksReferenceNumber = userAnswers.get(WorksReferenceNumberPage),
      emailAddress = userAnswers.get(IndividualEmailAddressPage),
      phoneNumber = userAnswers.get(IndividualPhoneNumberPage),
      mobilePhoneNumber = userAnswers.get(IndividualMobileNumberPage)
    )

  private def companyPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers
  ): CompanyPayload =
    CompanyPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      utr = userAnswers.get(CompanyUtrPage),
      crn = userAnswers.get(CompanyCrnPage),
      tradingName = userAnswers.get(CompanyNamePage),
      addressLine1 = userAnswers.get(CompanyAddressPage).map(_.addressLine1),
      addressLine2 = userAnswers.get(CompanyAddressPage).flatMap(_.addressLine2),
      city = userAnswers.get(CompanyAddressPage).flatMap(_.addressLine3),
      county = userAnswers.get(CompanyAddressPage).flatMap(_.addressLine4),
      postcode = userAnswers.get(CompanyAddressPage).flatMap(_.postcode),
      country = userAnswers.get(CompanyAddressPage).flatMap(_.country).flatMap(_.name),
      emailAddress = userAnswers.get(CompanyEmailAddressPage),
      phoneNumber = userAnswers.get(CompanyPhoneNumberPage),
      mobilePhoneNumber = userAnswers.get(CompanyMobileNumberPage),
      worksReferenceNumber = userAnswers.get(CompanyWorksReferencePage)
    )

  private def trustPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers
  ): TrustPayload =
    TrustPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      trustTradingName = userAnswers.get(TrustNamePage),
      utr = userAnswers.get(TrustUtrPage),
      addressLine1 = userAnswers.get(TrustAddressPage).map(_.addressLine1),
      addressLine2 = userAnswers.get(TrustAddressPage).flatMap(_.addressLine2),
      city = userAnswers.get(TrustAddressPage).flatMap(_.addressLine3),
      county = userAnswers.get(TrustAddressPage).flatMap(_.addressLine4),
      postcode = userAnswers.get(TrustAddressPage).flatMap(_.postcode),
      country = userAnswers.get(TrustAddressPage).flatMap(_.country).flatMap(_.name),
      emailAddress = userAnswers.get(TrustEmailAddressPage),
      phoneNumber = userAnswers.get(TrustPhoneNumberPage),
      mobilePhoneNumber = userAnswers.get(TrustMobileNumberPage),
      worksReferenceNumber = userAnswers.get(TrustWorksReferencePage)
    )

  // Multi-tab
  private def individualOrSoleTraderPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  ): IndividualOrSoleTraderPayload =
    IndividualOrSoleTraderPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      firstName = userAnswers.get(SubcontractorNamePage(id, namespace)).map(_.firstName),
      secondName = userAnswers.get(SubcontractorNamePage(id, namespace)).flatMap(_.middleName),
      surname = userAnswers.get(SubcontractorNamePage(id, namespace)).map(_.lastName),
      tradingName = userAnswers.get(TradingNameOfSubcontractorPage(id, namespace)),
      addressLine1 = userAnswers.get(AddressOfSubcontractorPage(id, namespace)).map(_.addressLine1),
      addressLine2 = userAnswers.get(AddressOfSubcontractorPage(id, namespace)).flatMap(_.addressLine2),
      city = userAnswers.get(AddressOfSubcontractorPage(id, namespace)).flatMap(_.addressLine3),
      county = userAnswers.get(AddressOfSubcontractorPage(id, namespace)).flatMap(_.addressLine4),
      postcode = userAnswers.get(AddressOfSubcontractorPage(id, namespace)).flatMap(_.postcode),
      country = userAnswers.get(AddressOfSubcontractorPage(id, namespace)).flatMap(_.country).flatMap(_.name),
      nino = userAnswers.get(SubNationalInsuranceNumberPage(id, namespace)),
      utr = userAnswers.get(SubcontractorsUniqueTaxpayerReferencePage(id, namespace)),
      worksReferenceNumber = userAnswers.get(WorksReferenceNumberPage(id, namespace)),
      emailAddress = userAnswers.get(IndividualEmailAddressPage(id, namespace)),
      phoneNumber = userAnswers.get(IndividualPhoneNumberPage(id, namespace)),
      mobilePhoneNumber = userAnswers.get(IndividualMobileNumberPage(id, namespace))
    )

  private def companyPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  ): CompanyPayload =
    CompanyPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      utr = userAnswers.get(CompanyUtrPage(id, namespace)),
      crn = userAnswers.get(CompanyCrnPage(id, namespace)),
      tradingName = userAnswers.get(CompanyNamePage(id, namespace)),
      addressLine1 = userAnswers.get(CompanyAddressPage(id, namespace)).map(_.addressLine1),
      addressLine2 = userAnswers.get(CompanyAddressPage(id, namespace)).flatMap(_.addressLine2),
      city = userAnswers.get(CompanyAddressPage(id, namespace)).flatMap(_.addressLine3),
      county = userAnswers.get(CompanyAddressPage(id, namespace)).flatMap(_.addressLine4),
      postcode = userAnswers.get(CompanyAddressPage(id, namespace)).flatMap(_.postcode),
      country = userAnswers.get(CompanyAddressPage(id, namespace)).flatMap(_.country).flatMap(_.name),
      emailAddress = userAnswers.get(CompanyEmailAddressPage(id, namespace)),
      phoneNumber = userAnswers.get(CompanyPhoneNumberPage(id, namespace)),
      mobilePhoneNumber = userAnswers.get(CompanyMobileNumberPage(id, namespace)),
      worksReferenceNumber = userAnswers.get(CompanyWorksReferencePage(id, namespace))
    )

  private def partnershipPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  ): PartnershipPayload = {
    val address = userAnswers.get(PartnershipAddressPage(id, namespace))

    PartnershipPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      utr = userAnswers.get(PartnershipUniqueTaxpayerReferencePage(id, namespace)),
      partnerUtr = userAnswers.get(PartnershipNominatedPartnerUtrPage(id, namespace)),
      partnershipTradingName = userAnswers.get(PartnershipNamePage(id, namespace)),
      partnerTradingName = userAnswers.get(PartnershipNominatedPartnerNamePage(id, namespace)),
      partnerNino = userAnswers.get(PartnershipNominatedPartnerNinoPage(id, namespace)),
      partnerCrn = userAnswers.get(PartnershipNominatedPartnerCrnPage(id, namespace)),
      addressLine1 = address.map(_.addressLine1),
      addressLine2 = address.flatMap(_.addressLine2),
      city = address.flatMap(_.addressLine3),
      county = address.flatMap(_.addressLine4),
      postcode = address.flatMap(_.postcode),
      country = address.flatMap(_.country).flatMap(_.name),
      emailAddress = userAnswers.get(PartnershipEmailAddressPage(id, namespace)),
      phoneNumber = userAnswers.get(PartnershipPhoneNumberPage(id, namespace)),
      mobilePhoneNumber = userAnswers.get(PartnershipMobileNumberPage(id, namespace)),
      worksReferenceNumber = userAnswers.get(PartnershipWorksReferenceNumberPage(id, namespace))
    )
  }

  private def trustPayloadFromUserAnswers(
    cisId: String,
    subcontractorType: TypeOfSubcontractor,
    userAnswers: UserAnswers,
    id: String,
    namespace: JourneyNamespace
  ): TrustPayload =
    TrustPayload(
      cisId = cisId,
      subcontractorType = subcontractorType,
      trustTradingName = userAnswers.get(TrustNamePage(id, namespace)),
      utr = userAnswers.get(TrustUtrPage(id, namespace)),
      addressLine1 = userAnswers.get(TrustAddressPage(id, namespace)).map(_.addressLine1),
      addressLine2 = userAnswers.get(TrustAddressPage(id, namespace)).flatMap(_.addressLine2),
      city = userAnswers.get(TrustAddressPage(id, namespace)).flatMap(_.addressLine3),
      county = userAnswers.get(TrustAddressPage(id, namespace)).flatMap(_.addressLine4),
      postcode = userAnswers.get(TrustAddressPage(id, namespace)).flatMap(_.postcode),
      country = userAnswers.get(TrustAddressPage(id, namespace)).flatMap(_.country).flatMap(_.name),
      emailAddress = userAnswers.get(TrustEmailAddressPage(id, namespace)),
      phoneNumber = userAnswers.get(TrustPhoneNumberPage(id, namespace)),
      mobilePhoneNumber = userAnswers.get(TrustMobileNumberPage(id, namespace)),
      worksReferenceNumber = userAnswers.get(TrustWorksReferencePage(id, namespace))
    )

  def getSubcontractor(
    cisId: String,
    subbieResourceRef: Long
  )(implicit hc: HeaderCarrier): Future[GetSubcontractorResponse] =
    cisConnector.getSubcontractor(cisId = cisId, subbieResourceRef = subbieResourceRef)

  def updateSubcontractor(
    userAnswers: UserAnswers,
    subbieResourceRef: Option[Long] = None
  )(implicit hc: HeaderCarrier): Future[Unit] =
    updateSubcontractor(userAnswers, subbieResourceRef, None)

  private def updateSubcontractor(
    userAnswers: UserAnswers,
    subbieResourceRef: Option[Long],
    subJourneyId: Option[String]
  )(implicit hc: HeaderCarrier): Future[Unit] =
    for {
      cisId             <- subJourneyId.fold(getCisId(userAnswers))(id => getCisId(userAnswers, id, AmendSubcontractor))
      subcontractorType <- subJourneyId.fold(getSubcontractorType(userAnswers))(id =>
                             getSubcontractorType(userAnswers, id, AmendSubcontractor)
                           )
      original          <- getOriginalSubcontractor(userAnswers, subJourneyId)
      _                 <- validateAmendSubbieResourceRef(
                             userAnswers,
                             original,
                             subbieResourceRef,
                             subJourneyId
                           )
      subcontractor      = updateSubcontractorFromUserAnswers(
                             original = original,
                             subcontractorType = subcontractorType,
                             userAnswers = userAnswers,
                             subJourneyId = subJourneyId
                           )
      response          <- cisConnector.updateSubcontractor(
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
    updateSubcontractorForEdit(
      amendJourneyType,
      userAnswers,
      subbieResourceRef,
      None
    )

  private def updateSubcontractorForEdit(
    amendJourneyType: AmendJourneyType,
    userAnswers: UserAnswers,
    subbieResourceRef: Option[Long],
    subJourneyId: Option[String]
  )(implicit hc: HeaderCarrier): Future[Unit] =
    for {
      cisId               <- subJourneyId.fold(getCisId(userAnswers))(id => getCisId(userAnswers, id, AmendSubcontractor))
      subcontractorType   <- subJourneyId.fold(getSubcontractorType(userAnswers))(id =>
                               getSubcontractorType(userAnswers, id, AmendSubcontractor)
                             )
      original            <- getOriginalSubcontractor(userAnswers, subJourneyId)
      _                   <- validateAmendSubbieResourceRef(
                               userAnswers = userAnswers,
                               original = original,
                               submittedSubbieResourceRef = subbieResourceRef,
                               subJourneyId = subJourneyId
                             )
      verificationForEdit <- getVerificationForEdit(
                               amendJourneyType = amendJourneyType,
                               subcontractorId = original.subcontractorId,
                               userAnswers = userAnswers,
                               subJourneyId = subJourneyId
                             )
      subcontractor        = updateSubcontractorFromUserAnswers(
                               original = original,
                               subcontractorType = subcontractorType,
                               userAnswers = userAnswers,
                               subJourneyId = subJourneyId
                             )
      _                   <- cisConnector.updateSubcontractorForEdit(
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
    userAnswers: UserAnswers,
    subJourneyId: Option[String]
  ): Future[Option[UpdateVerificationForEditRequest]] =
    amendJourneyType match {
      case AmendJourneyType.InsufficientInfo =>
        Future.successful(None)

      case AmendJourneyType.UnmatchedInfo =>
        getVerificationForUnmatchedEdit(
          subcontractorId = subcontractorId,
          userAnswers = userAnswers,
          subJourneyId = subJourneyId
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
    submitAmendSubcontractor(
      amendJourneyType,
      userAnswers,
      subbieResourceRef,
      None
    )

  def submitAmendSubcontractor(
    amendJourneyType: AmendJourneyType,
    userAnswers: UserAnswers,
    subbieResourceRef: Option[Long],
    subJourneyId: Option[String]
  )(implicit hc: HeaderCarrier): Future[Unit] =
    amendJourneyType match {
      case AmendJourneyType.Standard =>
        updateSubcontractor(
          userAnswers = userAnswers,
          subbieResourceRef = subbieResourceRef,
          subJourneyId = subJourneyId
        )

      case AmendJourneyType.InsufficientInfo | AmendJourneyType.UnmatchedInfo =>
        updateSubcontractorForEdit(
          amendJourneyType = amendJourneyType,
          userAnswers = userAnswers,
          subbieResourceRef = subbieResourceRef,
          subJourneyId = subJourneyId
        )
    }

  private def getVerificationForUnmatchedEdit(
    subcontractorId: Long,
    userAnswers: UserAnswers,
    subJourneyId: Option[String]
  ): Future[UpdateVerificationForEditRequest] =
    val batch = subJourneyId match {
      case None =>
        userAnswers.get(CurrentVerificationBatchResponsePage)

      case Some(id) =>
        for {
          parentId <- userAnswers.get(AmendParentVerificationFlowIdQuery(id))
          cisId    <- userAnswers.get(CisIdQuery(id, AmendSubcontractor))
          if userAnswers.get(VerifyCisIdQuery(parentId)).contains(cisId)
          batch    <- userAnswers.get(CurrentVerificationBatchResponsePage(parentId))
        } yield batch
    }

    batch match {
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
    submittedSubbieResourceRef: Option[Long],
    subJourneyId: Option[String]
  ): Future[Unit] = {
    val storedRef = userAnswers.get(
      amendPage(subJourneyId, AmendSubbieResourceRefQuery, AmendSubbieResourceRefQuery.apply)
    )

    val expectedRef = subJourneyId match {
      case Some(_) => submittedSubbieResourceRef.orElse(storedRef)
      case None    => submittedSubbieResourceRef
    }

    expectedRef match {
      case Some(ref) if storedRef.contains(ref) && original.subbieResourceRef.contains(ref) =>
        Future.successful(())
      case Some(ref)                                                                        =>
        Future.failed(new RuntimeException(s"Stale amend session for subbieResourceRef=$ref"))
      case None if subJourneyId.isEmpty                                                     =>
        Future.successful(())
      case None                                                                             =>
        Future.failed(new RuntimeException("AmendSubbieResourceRefQuery not found in scoped session data"))
    }
  }

  private def getOriginalSubcontractor(
    userAnswers: UserAnswers,
    subJourneyId: Option[String]
  ): Future[SubcontractorResponse] =
    userAnswers.get(
      amendPage(subJourneyId, OriginalSubcontractorQuery, OriginalSubcontractorQuery.apply)
    ) match {
      case Some(subcontractor) => Future.successful(subcontractor)
      case None                => Future.failed(new RuntimeException("OriginalSubcontractorQuery not found in session data"))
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
    userAnswers: UserAnswers,
    subJourneyId: Option[String]
  ): SubcontractorRequest = {

    val existing = toSubcontractorRequest(original)

    subcontractorType match {
      case Individualorsoletrader =>
        updateIndividual(existing, userAnswers, subJourneyId)
      case Limitedcompany         =>
        updateCompany(existing, userAnswers, subJourneyId)
      case Partnership            =>
        updatePartnership(existing, userAnswers, subJourneyId)
      case Trust                  =>
        updateTrust(existing, userAnswers, subJourneyId)
    }
  }

  private def updateCompany(
    existing: SubcontractorRequest,
    userAnswers: UserAnswers,
    subJourneyId: Option[String]
  ): SubcontractorRequest = {

    val address =
      userAnswers.get(amendPage(subJourneyId, CompanyAddressPage, CompanyAddressPage.apply))

    val removeAddress =
      userAnswers.get(amendPage(subJourneyId, CompanyAddressYesNoPage, CompanyAddressYesNoPage.apply)).contains(false)

    val contactMethodsYesNo =
      userAnswers.get(
        amendPage(subJourneyId, AddCompanyContactMethodsYesNoPage, AddCompanyContactMethodsYesNoPage.apply)
      )

    val contactMethods =
      userAnswers.get(amendPage(subJourneyId, CompanyContactMethodOptionsPage, CompanyContactMethodOptionsPage.apply))

    existing.copy(
      utr = updatedOptionalField(
        userAnswers.get(amendPage(subJourneyId, CompanyUtrPage, CompanyUtrPage.apply)),
        existing.utr,
        userAnswers.get(amendPage(subJourneyId, CompanyUtrYesNoPage, CompanyUtrYesNoPage.apply)).contains(false)
      ),
      crn = updatedOptionalField(
        userAnswers.get(amendPage(subJourneyId, CompanyCrnPage, CompanyCrnPage.apply)),
        existing.crn,
        userAnswers.get(amendPage(subJourneyId, CompanyCrnYesNoPage, CompanyCrnYesNoPage.apply)).contains(false)
      ),
      tradingName =
        userAnswers.get(amendPage(subJourneyId, CompanyNamePage, CompanyNamePage.apply)).orElse(existing.tradingName),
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
        userAnswers.get(amendPage(subJourneyId, CompanyEmailAddressPage, CompanyEmailAddressPage.apply)),
        existing.emailAddress,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Email
      ),
      phoneNumber = updatedContactField(
        userAnswers.get(amendPage(subJourneyId, CompanyPhoneNumberPage, CompanyPhoneNumberPage.apply)),
        existing.phoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Phone
      ),
      mobilePhoneNumber = updatedContactField(
        userAnswers.get(amendPage(subJourneyId, CompanyMobileNumberPage, CompanyMobileNumberPage.apply)),
        existing.mobilePhoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Mobile
      ),
      worksReferenceNumber = updatedOptionalField(
        userAnswers.get(amendPage(subJourneyId, CompanyWorksReferencePage, CompanyWorksReferencePage.apply)),
        existing.worksReferenceNumber,
        userAnswers
          .get(amendPage(subJourneyId, CompanyWorksReferenceYesNoPage, CompanyWorksReferenceYesNoPage.apply))
          .contains(false)
      )
    )
  }

  private def updatePartnership(
    existing: SubcontractorRequest,
    userAnswers: UserAnswers,
    subJourneyId: Option[String]
  ): SubcontractorRequest = {

    val address =
      userAnswers.get(amendPage(subJourneyId, PartnershipAddressPage, PartnershipAddressPage.apply))

    val removeAddress =
      userAnswers
        .get(amendPage(subJourneyId, PartnershipAddressYesNoPage, PartnershipAddressYesNoPage.apply))
        .contains(false)

    val contactMethodsYesNo =
      userAnswers.get(
        amendPage(subJourneyId, AddPartnershipContactMethodsYesNoPage, AddPartnershipContactMethodsYesNoPage.apply)
      )

    val contactMethods =
      userAnswers.get(
        amendPage(subJourneyId, PartnershipContactMethodOptionsPage, PartnershipContactMethodOptionsPage.apply)
      )

    existing.copy(
      utr = updatedOptionalField(
        userAnswers.get(
          amendPage(subJourneyId, PartnershipUniqueTaxpayerReferencePage, PartnershipUniqueTaxpayerReferencePage.apply)
        ),
        existing.utr,
        userAnswers
          .get(amendPage(subJourneyId, PartnershipHasUtrYesNoPage, PartnershipHasUtrYesNoPage.apply))
          .contains(false)
      ),
      partnerUtr = updatedOptionalField(
        userAnswers.get(
          amendPage(subJourneyId, PartnershipNominatedPartnerUtrPage, PartnershipNominatedPartnerUtrPage.apply)
        ),
        existing.partnerUtr,
        userAnswers
          .get(
            amendPage(
              subJourneyId,
              PartnershipNominatedPartnerUtrYesNoPage,
              PartnershipNominatedPartnerUtrYesNoPage.apply
            )
          )
          .contains(false)
      ),
      partnershipTradingName = userAnswers
        .get(amendPage(subJourneyId, PartnershipNamePage, PartnershipNamePage.apply))
        .orElse(existing.partnershipTradingName),
      tradingName = userAnswers
        .get(amendPage(subJourneyId, PartnershipNominatedPartnerNamePage, PartnershipNominatedPartnerNamePage.apply))
        .orElse(existing.tradingName),
      nino = updatedOptionalField(
        userAnswers.get(
          amendPage(subJourneyId, PartnershipNominatedPartnerNinoPage, PartnershipNominatedPartnerNinoPage.apply)
        ),
        existing.nino,
        userAnswers
          .get(
            amendPage(
              subJourneyId,
              PartnershipNominatedPartnerNinoYesNoPage,
              PartnershipNominatedPartnerNinoYesNoPage.apply
            )
          )
          .contains(false)
      ),
      crn = updatedOptionalField(
        userAnswers.get(
          amendPage(subJourneyId, PartnershipNominatedPartnerCrnPage, PartnershipNominatedPartnerCrnPage.apply)
        ),
        existing.crn,
        userAnswers
          .get(
            amendPage(
              subJourneyId,
              PartnershipNominatedPartnerCrnYesNoPage,
              PartnershipNominatedPartnerCrnYesNoPage.apply
            )
          )
          .contains(false)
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
        userAnswers.get(amendPage(subJourneyId, PartnershipEmailAddressPage, PartnershipEmailAddressPage.apply)),
        existing.emailAddress,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Email
      ),
      phoneNumber = updatedContactField(
        userAnswers.get(amendPage(subJourneyId, PartnershipPhoneNumberPage, PartnershipPhoneNumberPage.apply)),
        existing.phoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Phone
      ),
      mobilePhoneNumber = updatedContactField(
        userAnswers.get(amendPage(subJourneyId, PartnershipMobileNumberPage, PartnershipMobileNumberPage.apply)),
        existing.mobilePhoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Mobile
      ),
      worksReferenceNumber = updatedOptionalField(
        userAnswers.get(
          amendPage(subJourneyId, PartnershipWorksReferenceNumberPage, PartnershipWorksReferenceNumberPage.apply)
        ),
        existing.worksReferenceNumber,
        userAnswers
          .get(
            amendPage(
              subJourneyId,
              PartnershipWorksReferenceNumberYesNoPage,
              PartnershipWorksReferenceNumberYesNoPage.apply
            )
          )
          .contains(false)
      )
    )
  }

  private def updateTrust(
    existing: SubcontractorRequest,
    userAnswers: UserAnswers,
    subJourneyId: Option[String]
  ): SubcontractorRequest = {

    val address =
      userAnswers.get(amendPage(subJourneyId, TrustAddressPage, TrustAddressPage.apply))

    val removeAddress =
      userAnswers.get(amendPage(subJourneyId, TrustAddressYesNoPage, TrustAddressYesNoPage.apply)).contains(false)

    val contactMethodsYesNo =
      userAnswers.get(amendPage(subJourneyId, AddTrustContactMethodsYesNoPage, AddTrustContactMethodsYesNoPage.apply))

    val contactMethods =
      userAnswers.get(amendPage(subJourneyId, TrustContactMethodOptionsPage, TrustContactMethodOptionsPage.apply))

    existing.copy(
      utr = updatedOptionalField(
        userAnswers.get(amendPage(subJourneyId, TrustUtrPage, TrustUtrPage.apply)),
        existing.utr,
        userAnswers.get(amendPage(subJourneyId, TrustUtrYesNoPage, TrustUtrYesNoPage.apply)).contains(false)
      ),
      tradingName =
        userAnswers.get(amendPage(subJourneyId, TrustNamePage, TrustNamePage.apply)).orElse(existing.tradingName),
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
        userAnswers.get(amendPage(subJourneyId, TrustEmailAddressPage, TrustEmailAddressPage.apply)),
        existing.emailAddress,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Email
      ),
      phoneNumber = updatedContactField(
        userAnswers.get(amendPage(subJourneyId, TrustPhoneNumberPage, TrustPhoneNumberPage.apply)),
        existing.phoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Phone
      ),
      mobilePhoneNumber = updatedContactField(
        userAnswers.get(amendPage(subJourneyId, TrustMobileNumberPage, TrustMobileNumberPage.apply)),
        existing.mobilePhoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Mobile
      ),
      worksReferenceNumber = updatedOptionalField(
        userAnswers.get(amendPage(subJourneyId, TrustWorksReferencePage, TrustWorksReferencePage.apply)),
        existing.worksReferenceNumber,
        userAnswers
          .get(amendPage(subJourneyId, TrustWorksReferenceYesNoPage, TrustWorksReferenceYesNoPage.apply))
          .contains(false)
      )
    )
  }

  private def updateIndividual(
    existing: SubcontractorRequest,
    userAnswers: UserAnswers,
    subJourneyId: Option[String]
  ): SubcontractorRequest = {

    val name =
      userAnswers.get(amendPage(subJourneyId, SubcontractorNamePage, SubcontractorNamePage.apply))

    val address =
      userAnswers.get(amendPage(subJourneyId, AddressOfSubcontractorPage, AddressOfSubcontractorPage.apply))

    val individualNamesOptions =
      userAnswers.get(amendPage(subJourneyId, IndividualNamesOptionsPage, IndividualNamesOptionsPage.apply))

    val removeAddress =
      userAnswers.get(amendPage(subJourneyId, SubAddressYesNoPage, SubAddressYesNoPage.apply)).contains(false)

    val contactMethodsYesNo =
      userAnswers.get(
        amendPage(subJourneyId, AddIndividualContactMethodsYesNoPage, AddIndividualContactMethodsYesNoPage.apply)
      )

    val contactMethods =
      userAnswers.get(
        amendPage(subJourneyId, IndividualContactMethodOptionsPage, IndividualContactMethodOptionsPage.apply)
      )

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
        userAnswers.get(amendPage(subJourneyId, TradingNameOfSubcontractorPage, TradingNameOfSubcontractorPage.apply)),
        existing.tradingName,
        individualNamesOptions,
        IndividualNamesOptions.TradingName
      ),
      nino = updatedOptionalField(
        userAnswers.get(amendPage(subJourneyId, SubNationalInsuranceNumberPage, SubNationalInsuranceNumberPage.apply)),
        existing.nino,
        userAnswers
          .get(amendPage(subJourneyId, NationalInsuranceNumberYesNoPage, NationalInsuranceNumberYesNoPage.apply))
          .contains(false)
      ),
      utr = updatedOptionalField(
        userAnswers.get(
          amendPage(
            subJourneyId,
            SubcontractorsUniqueTaxpayerReferencePage,
            SubcontractorsUniqueTaxpayerReferencePage.apply
          )
        ),
        existing.utr,
        userAnswers
          .get(amendPage(subJourneyId, UniqueTaxpayerReferenceYesNoPage, UniqueTaxpayerReferenceYesNoPage.apply))
          .contains(false)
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
        userAnswers.get(amendPage(subJourneyId, IndividualEmailAddressPage, IndividualEmailAddressPage.apply)),
        existing.emailAddress,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Email
      ),
      phoneNumber = updatedContactField(
        userAnswers.get(amendPage(subJourneyId, IndividualPhoneNumberPage, IndividualPhoneNumberPage.apply)),
        existing.phoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Phone
      ),
      mobilePhoneNumber = updatedContactField(
        userAnswers.get(amendPage(subJourneyId, IndividualMobileNumberPage, IndividualMobileNumberPage.apply)),
        existing.mobilePhoneNumber,
        contactMethodsYesNo,
        contactMethods,
        ContactMethodOptions.Mobile
      ),
      worksReferenceNumber = updatedOptionalField(
        userAnswers.get(amendPage(subJourneyId, WorksReferenceNumberPage, WorksReferenceNumberPage.apply)),
        existing.worksReferenceNumber,
        userAnswers
          .get(amendPage(subJourneyId, WorksReferenceNumberYesNoPage, WorksReferenceNumberYesNoPage.apply))
          .contains(false)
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
