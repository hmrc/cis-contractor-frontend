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

package navigation.add

import java.util.UUID
import javax.inject.{Inject, Singleton}
import navigation.NavigatorForJourney
import controllers.routes
import models.add.IndividualNamesOptions.{SubcontractorName, TradingName}
import models.amend.AmendIndividualRemoveDetail
import models.contact.ContactMethodOptions
import models.JourneyNamespace.AddSubcontractor
import models.{AmendMode, CheckMode, Mode, NormalMode, UserAnswers}
import pages.{Page, QuestionPage}
import pages.add.*
import play.api.mvc.Call

@Singleton
class IndividualNavigator @Inject() () extends NavigatorForJourney {

  override def nextPage(page: Page, mode: Mode, userAnswers: UserAnswers): Call =
    extractId(page) match {
      case Some(id) =>
        val flowId = UUID.fromString(id)
        mode match {
          case NormalMode => normalRoutesWithId(flowId, id)(page)(userAnswers)
          case CheckMode  => checkRouteMapWithId(flowId, id)(page)(userAnswers)
          case _          => nextPageWithoutId(page, mode, userAnswers)
        }
      case None     => nextPageWithoutId(page, mode, userAnswers)
    }

  private def extractId(page: Page): Option[String] =
    page match {
      case IndividualNamesOptionsPage(id, AddSubcontractor)                => Some(id)
      case SubcontractorNamePage(id, AddSubcontractor)                     => Some(id)
      case TradingNameOfSubcontractorPage(id, AddSubcontractor)            => Some(id)
      case SubAddressYesNoPage(id, AddSubcontractor)                       => Some(id)
      case AddIndividualContactMethodsYesNoPage(id, AddSubcontractor)      => Some(id)
      case IndividualContactMethodOptionsPage(id, AddSubcontractor)        => Some(id)
      case IndividualEmailAddressPage(id, AddSubcontractor)                => Some(id)
      case IndividualPhoneNumberPage(id, AddSubcontractor)                 => Some(id)
      case IndividualMobileNumberPage(id, AddSubcontractor)                => Some(id)
      case UniqueTaxpayerReferenceYesNoPage(id, AddSubcontractor)          => Some(id)
      case SubcontractorsUniqueTaxpayerReferencePage(id, AddSubcontractor) => Some(id)
      case NationalInsuranceNumberYesNoPage(id, AddSubcontractor)          => Some(id)
      case SubNationalInsuranceNumberPage(id, AddSubcontractor)            => Some(id)
      case WorksReferenceNumberYesNoPage(id, AddSubcontractor)             => Some(id)
      case WorksReferenceNumberPage(id, AddSubcontractor)                  => Some(id)
      case _                                                               => None
    }

  private def cyaRouteWithId(flowId: UUID): Call =
    controllers.add.routes.CheckYourAnswersController.onPageLoadWithId(flowId)

  private def normalRoutesWithId(flowId: UUID, id: String): Page => UserAnswers => Call = {
    case IndividualNamesOptionsPage(_, AddSubcontractor)                =>
      navigatorFromIndividualNamesOptionsPageWithId(flowId, id, NormalMode)(_)
    case SubcontractorNamePage(_, AddSubcontractor)                     =>
      navigatorFromSubcontractorNamePageWithId(flowId, id, NormalMode)(_)
    case TradingNameOfSubcontractorPage(_, AddSubcontractor)            =>
      _ => controllers.add.routes.SubAddressYesNoController.onPageLoadWithId(flowId, NormalMode)
    case SubAddressYesNoPage(_, AddSubcontractor)                       =>
      navigatorFromSubAddressYesNoPageWithId(flowId, id, NormalMode)(_)
    case AddIndividualContactMethodsYesNoPage(_, AddSubcontractor)      =>
      navigatorFromAddIndividualContactMethodsYesNoPageWithId(flowId, id, NormalMode)(_)
    case IndividualContactMethodOptionsPage(_, AddSubcontractor)        =>
      nextSelectedContactMethodPageAfterWithId(flowId, id, current = None)(_)
    case IndividualEmailAddressPage(_, AddSubcontractor)                =>
      nextSelectedContactMethodPageAfterWithId(flowId, id, current = Some(ContactMethodOptions.Email))(_)
    case IndividualPhoneNumberPage(_, AddSubcontractor)                 =>
      nextSelectedContactMethodPageAfterWithId(flowId, id, current = Some(ContactMethodOptions.Phone))(_)
    case IndividualMobileNumberPage(_, AddSubcontractor)                =>
      nextSelectedContactMethodPageAfterWithId(flowId, id, current = Some(ContactMethodOptions.Mobile))(_)
    case UniqueTaxpayerReferenceYesNoPage(_, AddSubcontractor)          =>
      navigatorFromUniqueTaxpayerReferenceYesNoPageWithId(flowId, id, NormalMode)(_)
    case SubcontractorsUniqueTaxpayerReferencePage(_, AddSubcontractor) =>
      _ => controllers.add.routes.NationalInsuranceNumberYesNoController.onPageLoadWithId(flowId, NormalMode)
    case NationalInsuranceNumberYesNoPage(_, AddSubcontractor)          =>
      navigatorFromNationalInsuranceNumberYesNoPageWithId(flowId, id, NormalMode)(_)
    case SubNationalInsuranceNumberPage(_, AddSubcontractor)            =>
      _ => controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoadWithId(flowId, NormalMode)
    case WorksReferenceNumberYesNoPage(_, AddSubcontractor)             =>
      navigatorFromWorksReferenceNumberYesNoPageWithId(flowId, id, NormalMode)(_)
    case WorksReferenceNumberPage(_, AddSubcontractor)                  =>
      _ => cyaRouteWithId(flowId)
    case _                                                              => _ => routes.IndexController.onPageLoad()
  }

  private def checkRouteMapWithId(flowId: UUID, id: String): Page => UserAnswers => Call = {
    case IndividualNamesOptionsPage(_, AddSubcontractor)           =>
      navigatorFromIndividualNamesOptionsPageWithId(flowId, id, CheckMode)(_)
    case SubcontractorNamePage(_, AddSubcontractor)                =>
      navigatorFromSubcontractorNamePageWithId(flowId, id, CheckMode)(_)
    case SubAddressYesNoPage(_, AddSubcontractor)                  =>
      navigatorFromSubAddressYesNoPageWithId(flowId, id, CheckMode)(_)
    case AddIndividualContactMethodsYesNoPage(_, AddSubcontractor) =>
      navigatorFromAddIndividualContactMethodsYesNoPageWithId(flowId, id, CheckMode)(_)
    case IndividualContactMethodOptionsPage(_, AddSubcontractor)   =>
      nextMissingSelectedContactMethodPageAfterWithId(flowId, id, current = None)(_)
    case IndividualEmailAddressPage(_, AddSubcontractor)           =>
      nextMissingSelectedContactMethodPageAfterWithId(flowId, id, current = Some(ContactMethodOptions.Email))(_)
    case IndividualPhoneNumberPage(_, AddSubcontractor)            =>
      nextMissingSelectedContactMethodPageAfterWithId(flowId, id, current = Some(ContactMethodOptions.Phone))(_)
    case IndividualMobileNumberPage(_, AddSubcontractor)           =>
      nextMissingSelectedContactMethodPageAfterWithId(flowId, id, current = Some(ContactMethodOptions.Mobile))(_)
    case UniqueTaxpayerReferenceYesNoPage(_, AddSubcontractor)     =>
      navigatorFromUniqueTaxpayerReferenceYesNoPageWithId(flowId, id, CheckMode)(_)
    case NationalInsuranceNumberYesNoPage(_, AddSubcontractor)     =>
      navigatorFromNationalInsuranceNumberYesNoPageWithId(flowId, id, CheckMode)(_)
    case WorksReferenceNumberYesNoPage(_, AddSubcontractor)        =>
      navigatorFromWorksReferenceNumberYesNoPageWithId(flowId, id, CheckMode)(_)
    case _                                                         => _ => cyaRouteWithId(flowId)
  }

  private def navigatorFromIndividualNamesOptionsPageWithId(flowId: UUID, id: String, mode: Mode)(
    ua: UserAnswers
  ): Call =
    (ua.get(IndividualNamesOptionsPage(id, AddSubcontractor)), mode) match {
      case (Some(nameOptions), NormalMode) if nameOptions.contains(SubcontractorName) =>
        controllers.add.routes.SubcontractorNameController.onPageLoadWithId(flowId, NormalMode)

      case (Some(nameOptions), NormalMode) if nameOptions.contains(TradingName) =>
        controllers.add.routes.TradingNameOfSubcontractorController.onPageLoadWithId(flowId, NormalMode)

      case (Some(nameOptions), CheckMode)
          if nameOptions.contains(SubcontractorName) && ua.get(SubcontractorNamePage(id, AddSubcontractor)).isEmpty =>
        controllers.add.routes.SubcontractorNameController.onPageLoadWithId(flowId, CheckMode)

      case (Some(nameOptions), CheckMode)
          if nameOptions.contains(TradingName) && ua
            .get(TradingNameOfSubcontractorPage(id, AddSubcontractor))
            .isEmpty =>
        controllers.add.routes.TradingNameOfSubcontractorController.onPageLoadWithId(flowId, CheckMode)

      case (Some(_), CheckMode) =>
        cyaRouteWithId(flowId)

      case _ =>
        logger.error(
          s"[IndividualNavigator][navigatorFromIndividualNamesOptionsPageWithId] - unexpected state, mode=$mode"
        )
        routes.JourneyRecoveryController.onPageLoad()
    }

  private def navigatorFromSubcontractorNamePageWithId(flowId: UUID, id: String, mode: Mode)(ua: UserAnswers): Call =
    (ua.get(IndividualNamesOptionsPage(id, AddSubcontractor)), mode) match {
      case (Some(nameOptions), NormalMode) if nameOptions.contains(TradingName) =>
        controllers.add.routes.TradingNameOfSubcontractorController.onPageLoadWithId(flowId, NormalMode)

      case (Some(_), NormalMode) =>
        controllers.add.routes.SubAddressYesNoController.onPageLoadWithId(flowId, NormalMode)

      case (Some(nameOptions), CheckMode)
          if nameOptions.contains(TradingName) && ua
            .get(TradingNameOfSubcontractorPage(id, AddSubcontractor))
            .isEmpty =>
        controllers.add.routes.TradingNameOfSubcontractorController.onPageLoadWithId(flowId, CheckMode)

      case (Some(_), CheckMode) =>
        cyaRouteWithId(flowId)

      case _ =>
        logger.error(s"[IndividualNavigator][navigatorFromSubcontractorNamePageWithId] - unexpected state, mode=$mode")
        routes.JourneyRecoveryController.onPageLoad()
    }

  private def navigatorFromSubAddressYesNoPageWithId(flowId: UUID, id: String, mode: Mode)(ua: UserAnswers): Call =
    addressLookupYesNoRoute(
      mode,
      ua.get(SubAddressYesNoPage(id, AddSubcontractor)),
      ua.get(AddressOfSubcontractorPage(id, AddSubcontractor)).isDefined,
      onYes =
        controllers.add.routes.AddressOfSubcontractorController.redirectToAddressLookupWithId(flowId, NormalMode, None),
      onYesChange = controllers.add.routes.AddressOfSubcontractorController
        .redirectToAddressLookupWithId(flowId, NormalMode, Some(CheckMode.toString)),
      onNo = controllers.add.routes.AddIndividualContactMethodsYesNoController.onPageLoadWithId(flowId, NormalMode),
      checkYourAnswers = cyaRouteWithId(flowId)
    )

  private def navigatorFromAddIndividualContactMethodsYesNoPageWithId(flowId: UUID, id: String, mode: Mode)(
    ua: UserAnswers
  ): Call =
    yesNoRouteWithId(
      flowId,
      mode,
      yesNo = ua.get(AddIndividualContactMethodsYesNoPage(id, AddSubcontractor)),
      detailAnswered = ua.get(IndividualContactMethodOptionsPage(id, AddSubcontractor)).isDefined,
      onYes = controllers.add.routes.IndividualContactMethodOptionsController.onPageLoadWithId(flowId, _),
      onNo = controllers.add.routes.UniqueTaxpayerReferenceYesNoController.onPageLoadWithId(flowId, NormalMode),
      logContext = "navigatorFromAddIndividualContactMethodsYesNoPageWithId"
    )

  private def navigatorFromUniqueTaxpayerReferenceYesNoPageWithId(flowId: UUID, id: String, mode: Mode)(
    ua: UserAnswers
  ): Call =
    yesNoRouteWithId(
      flowId,
      mode,
      yesNo = ua.get(UniqueTaxpayerReferenceYesNoPage(id, AddSubcontractor)),
      detailAnswered = ua.get(SubcontractorsUniqueTaxpayerReferencePage(id, AddSubcontractor)).isDefined,
      onYes = controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onPageLoadWithId(flowId, _),
      onNo = controllers.add.routes.NationalInsuranceNumberYesNoController.onPageLoadWithId(flowId, NormalMode),
      logContext = "navigatorFromUniqueTaxpayerReferenceYesNoPageWithId"
    )

  private def navigatorFromNationalInsuranceNumberYesNoPageWithId(flowId: UUID, id: String, mode: Mode)(
    ua: UserAnswers
  ): Call =
    yesNoRouteWithId(
      flowId,
      mode,
      yesNo = ua.get(NationalInsuranceNumberYesNoPage(id, AddSubcontractor)),
      detailAnswered = ua.get(SubNationalInsuranceNumberPage(id, AddSubcontractor)).isDefined,
      onYes = controllers.add.routes.SubNationalInsuranceNumberController.onPageLoadWithId(flowId, _),
      onNo = controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoadWithId(flowId, NormalMode),
      logContext = "navigatorFromNationalInsuranceNumberYesNoPageWithId"
    )

  private def navigatorFromWorksReferenceNumberYesNoPageWithId(flowId: UUID, id: String, mode: Mode)(
    ua: UserAnswers
  ): Call =
    yesNoRouteWithId(
      flowId,
      mode,
      yesNo = ua.get(WorksReferenceNumberYesNoPage(id, AddSubcontractor)),
      detailAnswered = ua.get(WorksReferenceNumberPage(id, AddSubcontractor)).isDefined,
      onYes = controllers.add.routes.WorksReferenceNumberController.onPageLoadWithId(flowId, _),
      onNo = cyaRouteWithId(flowId),
      logContext = "navigatorFromWorksReferenceNumberYesNoPageWithId"
    )

  private def yesNoRouteWithId(
    flowId: UUID,
    mode: Mode,
    yesNo: Option[Boolean],
    detailAnswered: Boolean,
    onYes: Mode => Call,
    onNo: Call,
    logContext: String
  ): Call =
    (yesNo, mode) match {
      case (Some(true), NormalMode)                  => onYes(NormalMode)
      case (Some(false), NormalMode)                 => onNo
      case (Some(true), CheckMode) if detailAnswered => cyaRouteWithId(flowId)
      case (Some(true), CheckMode)                   => onYes(CheckMode)
      case (Some(false), CheckMode)                  => cyaRouteWithId(flowId)
      case _                                         =>
        logger.error(s"[IndividualNavigator][$logContext] - unexpected state, mode=$mode")
        routes.JourneyRecoveryController.onPageLoad()
    }

  private def nextSelectedContactMethodPageAfterWithId(
    flowId: UUID,
    id: String,
    current: Option[ContactMethodOptions]
  )(userAnswers: UserAnswers): Call =
    navigateFromContactMethodPage(current, userAnswers.get(IndividualContactMethodOptionsPage(id, AddSubcontractor))) {
      remaining =>
        remaining.headOption.fold {
          controllers.add.routes.UniqueTaxpayerReferenceYesNoController.onPageLoadWithId(flowId, NormalMode)
        }(contactMethodPageCallWithId(flowId, _, NormalMode))
    }

  private def nextMissingSelectedContactMethodPageAfterWithId(
    flowId: UUID,
    id: String,
    current: Option[ContactMethodOptions]
  )(userAnswers: UserAnswers): Call =
    navigateFromContactMethodPage(current, userAnswers.get(IndividualContactMethodOptionsPage(id, AddSubcontractor))) {
      remaining =>
        remaining
          .find(contactMethod => userAnswers.get(contactMethodPageWithId(id, contactMethod)).isEmpty)
          .map(contactMethodPageCallWithId(flowId, _, CheckMode))
          .getOrElse(cyaRouteWithId(flowId))
    }

  private def contactMethodPageCallWithId(flowId: UUID, contactMethod: ContactMethodOptions, mode: Mode): Call =
    contactMethod match {
      case ContactMethodOptions.Email  =>
        controllers.add.routes.IndividualEmailAddressController.onPageLoadWithId(flowId, mode)
      case ContactMethodOptions.Phone  =>
        controllers.add.routes.IndividualPhoneNumberController.onPageLoadWithId(flowId, mode)
      case ContactMethodOptions.Mobile =>
        controllers.add.routes.IndividualMobileNumberController.onPageLoadWithId(flowId, mode)
    }

  private def contactMethodPageWithId(id: String, contactMethod: ContactMethodOptions): QuestionPage[String] =
    contactMethod match {
      case ContactMethodOptions.Email  => IndividualEmailAddressPage(id, AddSubcontractor)
      case ContactMethodOptions.Phone  => IndividualPhoneNumberPage(id, AddSubcontractor)
      case ContactMethodOptions.Mobile => IndividualMobileNumberPage(id, AddSubcontractor)
    }

  private def nextPageWithoutId(page: Page, mode: Mode, userAnswers: UserAnswers): Call = mode match {
    case NormalMode =>
      normalRoutes(page)(userAnswers)
    case CheckMode  =>
      checkRouteMap(page)(userAnswers)
    case AmendMode  =>
      amendRouteMap(page)(userAnswers)
  }

  private def cyaRoute(mode: Mode): Call = mode match {
    case AmendMode => controllers.amend.routes.AmendIndividualCheckYourAnswersController.onPageLoad()
    case _         => controllers.add.routes.CheckYourAnswersController.onPageLoad()
  }

  private val normalRoutes: Page => UserAnswers => Call = {
    case IndividualNamesOptionsPage                => userAnswers => navigatorFromIndividualNamesOptionsPage(NormalMode)(userAnswers)
    case SubcontractorNamePage                     => userAnswers => navigatorFromSubcontractorNamePage(NormalMode)(userAnswers)
    case TradingNameOfSubcontractorPage            => _ => controllers.add.routes.SubAddressYesNoController.onPageLoad(NormalMode)
    case SubAddressYesNoPage                       =>
      userAnswers => navigatorFromSubAddressYesNoPage(NormalMode)(userAnswers)
    case UniqueTaxpayerReferenceYesNoPage          =>
      userAnswers => navigatorFromUniqueTaxpayerReferenceYesNoPage(NormalMode)(userAnswers)
    case SubcontractorsUniqueTaxpayerReferencePage =>
      _ => controllers.add.routes.NationalInsuranceNumberYesNoController.onPageLoad(NormalMode)
    case NationalInsuranceNumberYesNoPage          =>
      userAnswers => navigatorFromNationalInsuranceNumberYesNoPage(NormalMode)(userAnswers)
    case SubNationalInsuranceNumberPage            =>
      _ => controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoad(NormalMode)
    case WorksReferenceNumberYesNoPage             =>
      userAnswers => navigatorFromWorksReferenceNumberYesNoPage(NormalMode)(userAnswers)
    case WorksReferenceNumberPage                  =>
      _ => controllers.add.routes.CheckYourAnswersController.onPageLoad()
    case AddIndividualContactMethodsYesNoPage      =>
      userAnswers => navigatorFromAddIndividualContactMethodsYesNoPage(NormalMode)(userAnswers)
    case IndividualContactMethodOptionsPage        =>
      userAnswers => nextSelectedContactMethodPageAfter(current = None)(userAnswers)
    case IndividualMobileNumberPage                =>
      userAnswers => nextSelectedContactMethodPageAfter(current = Some(ContactMethodOptions.Mobile))(userAnswers)
    case IndividualPhoneNumberPage                 =>
      userAnswers => nextSelectedContactMethodPageAfter(current = Some(ContactMethodOptions.Phone))(userAnswers)
    case IndividualEmailAddressPage                =>
      userAnswers => nextSelectedContactMethodPageAfter(current = Some(ContactMethodOptions.Email))(userAnswers)
    case _                                         => _ => routes.IndexController.onPageLoad()
  }

  private val checkRouteMap: Page => UserAnswers => Call = {
    case IndividualNamesOptionsPage           => userAnswers => navigatorFromIndividualNamesOptionsPage(CheckMode)(userAnswers)
    case SubcontractorNamePage                => userAnswers => navigatorFromSubcontractorNamePage(CheckMode)(userAnswers)
    case SubAddressYesNoPage                  => navigatorFromSubAddressYesNoPage(CheckMode)(_)
    case NationalInsuranceNumberYesNoPage     => navigatorFromNationalInsuranceNumberYesNoPage(CheckMode)(_)
    case UniqueTaxpayerReferenceYesNoPage     => navigatorFromUniqueTaxpayerReferenceYesNoPage(CheckMode)(_)
    case WorksReferenceNumberYesNoPage        => navigatorFromWorksReferenceNumberYesNoPage(CheckMode)(_)
    case AddIndividualContactMethodsYesNoPage =>
      userAnswers => navigatorFromAddIndividualContactMethodsYesNoPage(CheckMode)(userAnswers)
    case IndividualContactMethodOptionsPage   =>
      userAnswers => nextMissingSelectedContactMethodPageAfter(current = None)(userAnswers)
    case IndividualEmailAddressPage           =>
      userAnswers => nextMissingSelectedContactMethodPageAfter(current = Some(ContactMethodOptions.Email))(userAnswers)
    case IndividualPhoneNumberPage            =>
      userAnswers => nextMissingSelectedContactMethodPageAfter(current = Some(ContactMethodOptions.Phone))(userAnswers)
    case IndividualMobileNumberPage           =>
      userAnswers => nextMissingSelectedContactMethodPageAfter(current = Some(ContactMethodOptions.Mobile))(userAnswers)
    case _                                    => _ => controllers.add.routes.CheckYourAnswersController.onPageLoad()
  }

  private val amendRouteMap: Page => UserAnswers => Call = {
    case IndividualNamesOptionsPage           => navigatorFromIndividualNamesOptionsPage(AmendMode)(_)
    case SubcontractorNamePage                => navigatorFromSubcontractorNamePage(AmendMode)(_)
    case SubAddressYesNoPage                  => navigatorFromSubAddressYesNoPage(AmendMode)(_)
    case UniqueTaxpayerReferenceYesNoPage     => navigatorFromUniqueTaxpayerReferenceYesNoPage(AmendMode)(_)
    case WorksReferenceNumberYesNoPage        => navigatorFromWorksReferenceNumberYesNoPage(AmendMode)(_)
    case NationalInsuranceNumberYesNoPage     => navigatorFromNationalInsuranceNumberYesNoPage(AmendMode)(_)
    case IndividualContactMethodOptionsPage   =>
      userAnswers => nextMissingSelectedContactMethodPageAfter(current = None, mode = AmendMode)(userAnswers)
    case IndividualEmailAddressPage           =>
      userAnswers =>
        nextMissingSelectedContactMethodPageAfter(current = Some(ContactMethodOptions.Email), mode = AmendMode)(
          userAnswers
        )
    case IndividualPhoneNumberPage            =>
      userAnswers =>
        nextMissingSelectedContactMethodPageAfter(current = Some(ContactMethodOptions.Phone), mode = AmendMode)(
          userAnswers
        )
    case IndividualMobileNumberPage           =>
      userAnswers =>
        nextMissingSelectedContactMethodPageAfter(current = Some(ContactMethodOptions.Mobile), mode = AmendMode)(
          userAnswers
        )
    case AddIndividualContactMethodsYesNoPage => navigatorFromAddIndividualContactMethodsYesNoPage(AmendMode)(_)
    case _                                    => _ => cyaRoute(AmendMode)
  }

  private def navigatorFromIndividualNamesOptionsPage(mode: Mode)(ua: UserAnswers): Call =
    (ua.get(IndividualNamesOptionsPage), mode) match {
      case (Some(nameOptions), NormalMode) if nameOptions.contains(SubcontractorName) =>
        controllers.add.routes.SubcontractorNameController.onPageLoad(NormalMode)

      case (Some(nameOptions), NormalMode) if nameOptions.contains(TradingName) =>
        controllers.add.routes.TradingNameOfSubcontractorController.onPageLoad(NormalMode)

      case (Some(nameOptions), AmendMode)
          if nameOptions.contains(SubcontractorName)
            && !nameOptions.contains(TradingName)
            && ua.get(SubcontractorNamePage).isDefined
            && ua.get(TradingNameOfSubcontractorPage).isDefined =>
        controllers.amend.routes.AmendIndividualRemoveDetailYesNoController
          .onPageLoad(AmendIndividualRemoveDetail.TradingName.key)

      case (Some(nameOptions), AmendMode)
          if nameOptions.contains(TradingName)
            && !nameOptions.contains(SubcontractorName)
            && ua.get(SubcontractorNamePage).isDefined
            && ua.get(TradingNameOfSubcontractorPage).isDefined =>
        controllers.amend.routes.AmendIndividualRemoveDetailYesNoController
          .onPageLoad(AmendIndividualRemoveDetail.SubcontractorName.key)

      case (Some(nameOptions), CheckMode | AmendMode)
          if nameOptions.contains(SubcontractorName) && ua.get(SubcontractorNamePage).isEmpty =>
        controllers.add.routes.SubcontractorNameController.onPageLoad(mode)

      case (Some(nameOptions), CheckMode | AmendMode)
          if nameOptions.contains(TradingName) && ua.get(TradingNameOfSubcontractorPage).isEmpty =>
        controllers.add.routes.TradingNameOfSubcontractorController.onPageLoad(mode)

      case (Some(nameOptions), CheckMode) =>
        controllers.add.routes.CheckYourAnswersController.onPageLoad()

      case (Some(nameOptions), AmendMode) =>
        controllers.amend.routes.AmendIndividualCheckYourAnswersController.onPageLoad()

      case _ =>
        logger.error(s"[IndividualNavigator][navigatorFromIndividualNamesOptionsPage] - unexpected state, mode=$mode")
        routes.JourneyRecoveryController.onPageLoad()

    }

  private def navigatorFromSubcontractorNamePage(mode: Mode)(ua: UserAnswers): Call =
    (ua.get(IndividualNamesOptionsPage), mode) match {

      case (Some(nameOptions), NormalMode) if nameOptions.contains(TradingName) =>
        controllers.add.routes.TradingNameOfSubcontractorController.onPageLoad(NormalMode)

      case (Some(_), NormalMode) =>
        controllers.add.routes.SubAddressYesNoController.onPageLoad(NormalMode)

      case (Some(nameOptions), CheckMode | AmendMode)
          if nameOptions.contains(TradingName) && ua.get(TradingNameOfSubcontractorPage).isEmpty =>
        controllers.add.routes.TradingNameOfSubcontractorController.onPageLoad(mode)

      case (Some(nameOptions), CheckMode) =>
        controllers.add.routes.CheckYourAnswersController.onPageLoad()

      case (Some(nameOptions), AmendMode) =>
        controllers.amend.routes.AmendIndividualCheckYourAnswersController.onPageLoad()

      case _ =>
        logger.error(s"[IndividualNavigator][navigatorFromSubcontractorNamePage] - unexpected state, mode=$mode")
        routes.JourneyRecoveryController.onPageLoad()
    }

  private def navigatorFromSubAddressYesNoPage(mode: Mode)(ua: UserAnswers): Call =
    mode match {
      case AmendMode =>
        ua.get(SubAddressYesNoPage) match {
          case Some(true)  =>
            controllers.add.routes.AddressOfSubcontractorController.redirectToAmendAddressLookup()
          case Some(false) =>
            cyaRoute(mode)
          case None        =>
            logger.error(
              "[IndividualNavigator][navigatorFromSubAddressYesNoPage] - SubAddressYesNoPage missing from userAnswers"
            )
            controllers.routes.JourneyRecoveryController.onPageLoad()
        }
      case _         =>
        addressLookupYesNoRoute(
          mode,
          ua.get(SubAddressYesNoPage),
          ua.get(AddressOfSubcontractorPage).isDefined,
          onYes = controllers.add.routes.AddressOfSubcontractorController.redirectToAddressLookup(NormalMode, None),
          onYesChange = controllers.add.routes.AddressOfSubcontractorController
            .redirectToAddressLookup(NormalMode, Some(CheckMode.toString)),
          onNo = controllers.add.routes.AddIndividualContactMethodsYesNoController.onPageLoad(NormalMode),
          checkYourAnswers = controllers.add.routes.CheckYourAnswersController.onPageLoad()
        )
    }

  private def navigatorFromNationalInsuranceNumberYesNoPage(mode: Mode)(ua: UserAnswers): Call =
    (ua.get(NationalInsuranceNumberYesNoPage), mode) match {

      case (Some(true), NormalMode)             =>
        controllers.add.routes.SubNationalInsuranceNumberController.onPageLoad(NormalMode)
      case (Some(false), NormalMode)            =>
        controllers.add.routes.WorksReferenceNumberYesNoController.onPageLoad(NormalMode)
      case (Some(true), CheckMode | AmendMode)  =>
        ua.get(SubNationalInsuranceNumberPage)
          .fold(controllers.add.routes.SubNationalInsuranceNumberController.onPageLoad(mode)) { _ =>
            cyaRoute(mode)
          }
      case (Some(false), CheckMode | AmendMode) =>
        cyaRoute(mode)
      case _                                    =>
        logger.error(
          s"[IndividualNavigator][navigatorFromNationalInsuranceNumberYesNoPage] - unexpected state, mode=$mode"
        )
        routes.JourneyRecoveryController.onPageLoad()
    }

  private def navigatorFromUniqueTaxpayerReferenceYesNoPage(mode: Mode)(ua: UserAnswers): Call =
    (ua.get(UniqueTaxpayerReferenceYesNoPage), mode) match {
      case (Some(true), NormalMode) =>
        controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onPageLoad(NormalMode)

      case (Some(false), NormalMode) =>
        controllers.add.routes.NationalInsuranceNumberYesNoController.onPageLoad(NormalMode)

      case (Some(true), CheckMode | AmendMode) =>
        ua.get(SubcontractorsUniqueTaxpayerReferencePage)
          .fold(controllers.add.routes.SubcontractorsUniqueTaxpayerReferenceController.onPageLoad(mode)) { _ =>
            cyaRoute(mode)
          }

      case (Some(false), CheckMode | AmendMode) =>
        cyaRoute(mode)

      case _ =>
        logger.error(
          s"[IndividualNavigator][navigatorFromUniqueTaxpayerReferenceYesNoPage] - unexpected state, mode=$mode"
        )
        routes.JourneyRecoveryController.onPageLoad()
    }

  private def navigatorFromWorksReferenceNumberYesNoPage(mode: Mode)(ua: UserAnswers): Call =
    (ua.get(WorksReferenceNumberYesNoPage), mode) match {

      case (Some(true), NormalMode) =>
        controllers.add.routes.WorksReferenceNumberController.onPageLoad(NormalMode)

      case (Some(false), NormalMode) =>
        controllers.add.routes.CheckYourAnswersController.onPageLoad()

      case (Some(true), CheckMode | AmendMode) =>
        ua.get(WorksReferenceNumberPage)
          .fold(controllers.add.routes.WorksReferenceNumberController.onPageLoad(mode)) { _ =>
            cyaRoute(mode)
          }

      case (Some(false), CheckMode | AmendMode) =>
        cyaRoute(mode)

      case _ =>
        logger.error(
          s"[IndividualNavigator][navigatorFromWorksReferenceNumberYesNoPage] - unexpected state, mode=$mode"
        )
        routes.JourneyRecoveryController.onPageLoad()
    }

  private def navigatorFromAddIndividualContactMethodsYesNoPage(mode: Mode)(ua: UserAnswers): Call =
    (ua.get(AddIndividualContactMethodsYesNoPage), mode) match {

      case (Some(true), NormalMode) =>
        controllers.add.routes.IndividualContactMethodOptionsController.onPageLoad(mode)

      case (Some(false), NormalMode) =>
        controllers.add.routes.UniqueTaxpayerReferenceYesNoController.onPageLoad(NormalMode)

      case (Some(true), CheckMode | AmendMode) =>
        ua
          .get(IndividualContactMethodOptionsPage)
          .fold(controllers.add.routes.IndividualContactMethodOptionsController.onPageLoad(mode)) { _ =>
            cyaRoute(mode)
          }

      case (Some(false), CheckMode | AmendMode) =>
        cyaRoute(mode)

      case _ =>
        logger.error(
          s"[IndividualNavigator][navigatorFromAddIndividualContactMethodsYesNoPage] - unexpected state, mode=$mode"
        )
        routes.JourneyRecoveryController.onPageLoad()
    }

  private def nextSelectedContactMethodPageAfter(
    current: Option[ContactMethodOptions]
  )(userAnswers: UserAnswers): Call =
    navigateFromContactMethodPage(current, userAnswers.get(IndividualContactMethodOptionsPage)) { remaining =>
      remaining.headOption.fold {
        controllers.add.routes.UniqueTaxpayerReferenceYesNoController.onPageLoad(NormalMode)
      }(contactMethodPageCall(_, NormalMode))
    }

  private def nextMissingSelectedContactMethodPageAfter(
    current: Option[ContactMethodOptions],
    mode: Mode = CheckMode
  )(userAnswers: UserAnswers): Call =
    navigateFromContactMethodPage(current, userAnswers.get(IndividualContactMethodOptionsPage)) { remaining =>
      remaining
        .find(isMissingAnswer(_)(userAnswers))
        .map(contactMethodPageCall(_, mode))
        .getOrElse(
          cyaRoute(mode)
        )
    }

  private def navigateFromContactMethodPage(
    current: Option[ContactMethodOptions],
    selected: Option[Set[ContactMethodOptions]]
  )(terminalStep: Seq[ContactMethodOptions] => Call): Call =
    selected
      .map(ContactMethodOptions.ordered)
      .filter(_.nonEmpty)
      .fold {
        logger.error(
          "[IndividualNavigator][navigateFromContactMethodPage] - ContactMethodOptions missing or empty"
        )
        routes.JourneyRecoveryController.onPageLoad()
      } { selectedContactMethods =>
        current match {
          case Some(currentContactMethod) if !selectedContactMethods.contains(currentContactMethod) =>
            logger.error(
              "[IndividualNavigator][navigateFromContactMethodPage] - current contact method not selected"
            )
            routes.JourneyRecoveryController.onPageLoad()

          case _ =>
            val remaining: Seq[ContactMethodOptions] =
              current match {
                case None =>
                  selectedContactMethods

                case Some(currentContactMethod) =>
                  val currentIndex = selectedContactMethods.indexWhere(_ == currentContactMethod)
                  selectedContactMethods.drop(currentIndex + 1)
              }

            terminalStep(remaining)
        }
      }

  private def contactMethodPageCall(contactMethod: ContactMethodOptions, mode: Mode): Call =
    contactMethod match {
      case ContactMethodOptions.Email  =>
        controllers.add.routes.IndividualEmailAddressController.onPageLoad(mode)
      case ContactMethodOptions.Phone  =>
        controllers.add.routes.IndividualPhoneNumberController.onPageLoad(mode)
      case ContactMethodOptions.Mobile =>
        controllers.add.routes.IndividualMobileNumberController.onPageLoad(mode)
    }

  private def contactMethodPage(contactMethod: ContactMethodOptions): QuestionPage[String] =
    contactMethod match {
      case ContactMethodOptions.Email  => IndividualEmailAddressPage
      case ContactMethodOptions.Phone  => IndividualPhoneNumberPage
      case ContactMethodOptions.Mobile => IndividualMobileNumberPage
    }

  private def isMissingAnswer(contactMethod: ContactMethodOptions)(userAnswers: UserAnswers): Boolean =
    userAnswers.get(contactMethodPage(contactMethod)).isEmpty
}
