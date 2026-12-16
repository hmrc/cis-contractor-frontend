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

package viewmodels.checkAnswers.add

import play.api.mvc.Call

import java.util.UUID
import scala.util.Try

object SummaryChangeLink {

  def url(subJourneyId: Option[String], changeUrl: Option[String], fallback: Call, withId: UUID => Call): String =
    changeUrl.getOrElse(call(subJourneyId, None, fallback, withId).url)

  def call(subJourneyId: Option[String], changeUrl: Option[Call], fallback: Call, withId: UUID => Call): Call =
    changeUrl.getOrElse {
      subJourneyId.flatMap(id => Try(UUID.fromString(id)).toOption) match {
        case Some(flowId) => withId(flowId)
        case None         => fallback
      }
    }
}
