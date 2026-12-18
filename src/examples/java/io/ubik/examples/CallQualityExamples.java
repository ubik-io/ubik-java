/*
 * Copyright 2026 UBIK inc.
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

package io.ubik.examples;

import io.ubik.UBIK;
import io.ubik.cdr.Quality;
import io.ubik.cdr.QualityBucket;
import io.ubik.cdr.QualityLeg;
import io.ubik.cdr.QualityPage;
import io.ubik.cdr.QualityState;

/** The audio quality of a call, for the reference pages. */
public final class CallQualityExamples {

  private CallQualityExamples() {}

  public static Quality quality(UBIK client, String cdrId) {
    // [START cdr-quality]
    Quality quality = client.cdrs().getQuality(cdrId);
    if (quality.getState() == QualityState.AVAILABLE) {
      for (QualityLeg leg : quality.getLegs()) {
        Double lossPercent = leg.getLossPercent(); // null when the leg has no summary
        System.out.println(leg.getLegId() + ": " + (lossPercent == null ? "not measured" : lossPercent + " % lost"));
      }
    }
    // [END cdr-quality]
    return quality;
  }

  public static QualityPage qualityPage(UBIK client, String cdrId, String legId) {
    // [START cdr-quality-page]
    // Page 0 of the leg's graph, in slices of 1000 ms.
    QualityPage page = client.cdrs().getQualityPage(cdrId, legId, 0, 1000);
    for (QualityBucket bucket : page.getBuckets()) {
      Double networkMilli = bucket.getNetworkMilli(); // null when the slice couldn't measure it
      if (networkMilli != null) {
        System.out.println(bucket.getStartTimestampMilli() + ": " + networkMilli + " ms");
      }
    }
    // [END cdr-quality-page]
    return page;
  }
}
