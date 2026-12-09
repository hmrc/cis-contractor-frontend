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

package controllers.add.partnership

import controllers.actions.*
import controllers.add.AddressLookupJourneyController
import models.{AmendMode, CheckMode, FinalValidationMode, JourneyNamespace, Mode, NormalMode, UserAnswers}
import controllers.helpers.SubcontractorNameDisplayHelper
import models.JourneyNamespace.AmendSubcontractor
import models.address.Address
import models.address.AddressLookupJourneyIdentifier.partnershipQuestionsAddress
import pages.add.partnership.PartnershipAddressPage
import play.api.Logging
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.{Action, AnyContent, Call, MessagesControllerComponents}
import queries.{AddressLookupAmendReturnQuery, Settable}
import repositories.SessionRepository
import services.AddressLookupService

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class PartnershipAddressController @Inject() (
  override val messagesApi: MessagesApi,
  override protected val sessionRepository: SessionRepository,
  override protected val identify: IdentifierAction,
  override protected val getData: DataRetrievalAction,
  override protected val requireData: DataRequiredAction,
  override protected val sharedSubcontractorJourneyAction: SharedSubcontractorJourneyAction,
  override protected val addressLookupService: AddressLookupService,
  multiTabAction: MultiTabAction,
  val controllerComponents: MessagesControllerComponents
)(implicit override protected val executionContext: ExecutionContext)
    extends AddressLookupJourneyController
    with Logging {

  override protected def journeyId = partnershipQuestionsAddress

  override protected def addressPage: Settable[Address] = PartnershipAddressPage

  override protected def subcontractorName(userAnswers: UserAnswers, mode: Mode)(implicit
    messages: Messages
  ): Option[String] =
    SubcontractorNameDisplayHelper.getPartnershipDisplayName(userAnswers, mode)

  override protected def standardCallback(mode: Mode): Call =
    routes.PartnershipAddressController.addressLookupCallback(id = "", mode = mode)

  override protected def changeCallback(mode: Mode): Call =
    routes.PartnershipAddressController.addressLookupCallbackChange(id = "", mode = mode)

  override protected def onCompletion(mode: Mode): Call =
    mode match {
      case FinalValidationMode =>
        controllers.finalvalidations.routes.FinalValidationCompleteController.onPageLoad()
      case _                   =>
        routes.AddPartnershipContactMethodsYesNoController.onPageLoad(mode)
    }

  override protected def onChangeCompletion(isAmend: Boolean): Call =
    if (isAmend) {
      controllers.amend.partnership.routes.AmendPartnershipCheckYourAnswersController.onPageLoad()
    } else {
      routes.PartnershipCheckYourAnswersController.onPageLoad()
    }

  def redirectToAmendAddressLookup(): Action[AnyContent] =
    (identify andThen getData andThen requireData).async { implicit request =>
      (for {
        ua <- Future.fromTry(request.userAnswers.set(AddressLookupAmendReturnQuery, true))
        _  <- sessionRepository.set(ua)
      } yield Redirect(routes.PartnershipAddressController.redirectToAddressLookup(AmendMode, Some("change"))))
        .recover { case ex =>
          logger.error(
            "[PartnershipAddressController][redirectToAmendAddressLookup] - failed to set session data for amend",
            ex
          )
          Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }
    }

  def redirectToAmendAddressLookupWithId(flowId: UUID): Action[AnyContent] =
    (identify andThen getData andThen requireData andThen multiTabAction.forJourney(flowId, AmendSubcontractor)).async {
      implicit request =>
        val id = flowId.toString
        (for {
          ua <- Future.fromTry(request.userAnswers.set(AddressLookupAmendReturnQuery(id, AmendSubcontractor), true))
          _  <- sessionRepository.set(ua)
        } yield Redirect(
          routes.PartnershipAddressController.redirectToAddressLookupWithId(flowId, AmendMode, Some("change"))
        ))
          .recover { case ex =>
            logger.error(
              "[PartnershipAddressController][redirectToAmendAddressLookupWithId] - failed to set session data for amend",
              ex
            )
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
          }
    }

  // Multi-tab
  override protected def addressPage(id: String, namespace: JourneyNamespace): Settable[Address] =
    PartnershipAddressPage(id, namespace)

  override protected def subcontractorName(
    userAnswers: UserAnswers,
    mode: Mode,
    id: String,
    namespace: JourneyNamespace
  )(implicit messages: Messages): Option[String] =
    SubcontractorNameDisplayHelper.getPartnershipDisplayName(userAnswers, mode, id, namespace)

  override protected def standardCallback(mode: Mode, flowId: UUID): Call =
    routes.PartnershipAddressController.addressLookupCallbackWithId(
      flowId = flowId,
      id = "",
      mode = mode
    )

  override protected def changeCallback(mode: Mode, flowId: UUID): Call =
    routes.PartnershipAddressController.addressLookupCallbackChangeWithId(
      flowId = flowId,
      id = "",
      mode = mode
    )

  override protected def onCompletion(mode: Mode, flowId: UUID): Call =
    mode match {
      case FinalValidationMode =>
        controllers.finalvalidations.routes.FinalValidationCompleteController.onPageLoadWithId(flowId)
      case NormalMode          =>
        routes.AddPartnershipContactMethodsYesNoController.onPageLoadWithId(flowId, NormalMode)
      case CheckMode           =>
        routes.PartnershipCheckYourAnswersController.onPageLoadWithId(flowId)
      case AmendMode           =>
        controllers.amend.partnership.routes.AmendPartnershipCheckYourAnswersController.onPageLoadWithId(flowId)
      case _                   =>
        controllers.routes.JourneyRecoveryController.onPageLoad()
    }

  override protected def onChangeCompletion(mode: Mode, flowId: UUID): Call =
    mode match {
      case FinalValidationMode    =>
        controllers.finalvalidations.routes.FinalValidationCompleteController.onPageLoadWithId(flowId)
      case AmendMode              =>
        controllers.amend.partnership.routes.AmendPartnershipCheckYourAnswersController.onPageLoadWithId(flowId)
      case NormalMode | CheckMode =>
        routes.PartnershipCheckYourAnswersController.onPageLoadWithId(flowId)
      case _                      =>
        controllers.routes.JourneyRecoveryController.onPageLoad()
    }
}
