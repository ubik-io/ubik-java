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
import io.ubik.cdr.OutboundTotalRow;
import io.ubik.cdr.OutboundTotalsRequest;
import io.ubik.cdr.OutboundTotalsResourceType;
import io.ubik.cdr.OutboundTotalsResponse;
import io.ubik.cdr.TotalRow;
import io.ubik.cdr.TotalsRequest;
import io.ubik.cdr.TotalsResponse;

/** The call totals, for the reference pages. */
public final class CallTotalsExamples {

  private CallTotalsExamples() {}

  public static TotalsResponse incoming(UBIK client, long periodStartMilli, long periodEndMilli) {
    // [START cdr-totals]
    // The incoming calls, per half-hour (UTC); the period's end is excluded.
    TotalsResponse totals = client.cdrs().getTotals(
        TotalsRequest.newBuilder(periodStartMilli, periodEndMilli).build());
    for (TotalRow row : totals.getTotalList()) {
      System.out.println(row.getStartTimestampMilli() + ": " + row.getAnsweredCount() + " answered");
    }
    // [END cdr-totals]
    return totals;
  }

  public static OutboundTotalsResponse outgoing(
      UBIK client, long periodStartMilli, long periodEndMilli, String userId) {
    // [START cdr-outbound-totals]
    // The outgoing calls one user placed, per half-hour (UTC).
    OutboundTotalsResponse totals = client.cdrs().getOutboundTotals(
        OutboundTotalsRequest.newBuilder(periodStartMilli, periodEndMilli)
            .setResourceType(OutboundTotalsResourceType.USER)
            .setResourceId(userId)
            .build());
    for (OutboundTotalRow row : totals.getTotalList()) {
      System.out.println(row.getStartTimestampMilli() + ": " + row.getCallCount() + " calls");
    }
    // [END cdr-outbound-totals]
    return totals;
  }
}
