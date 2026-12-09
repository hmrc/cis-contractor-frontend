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

package pages.amend

import models.JourneyNamespace
import models.add.IndividualNamesOptions
import pages.QuestionPage
import pages.add.IndividualJourney
import play.api.libs.json.JsPath

case class IndividualNamesOptionsAmendPage(id: String, namespace: JourneyNamespace)
    extends QuestionPage[Set[IndividualNamesOptions]]
    with IndividualJourney {
  override def path: JsPath = JsPath \ namespace.key \ id \ toString

  override def toString: String = "individualNamesOptions"

}

case object IndividualNamesOptionsAmendPage extends QuestionPage[Set[IndividualNamesOptions]] with IndividualJourney {
  override def path: JsPath = JsPath \ toString

  override def toString: String = "individualNamesOptions"

}
