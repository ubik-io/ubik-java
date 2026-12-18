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

package io.ubik.invoice;

/** An invoice's payment status. New values can appear: they read as UNRECOGNIZED. */
public enum InvoiceStatus {
  /** Nothing left to pay (settled by payments, credit notes or account credit). */
  PAID("PAID"),
  /** Partly settled, not past due. */
  PARTIALLY_PAID("PARTIALLY_PAID"),
  /** Nothing settled yet, not past due. */
  DUE("DUE"),
  /** Not settled in full, past due. */
  OVERDUE("OVERDUE"),
  /** Not settled in full, not past due, and the latest card payment for your organization's balance was declined at or after the invoice's issue. */
  PAYMENT_DECLINED("PAYMENT_DECLINED"),
  /** A value this library doesn't know yet. */
  UNRECOGNIZED(null);

  private final String value;

  InvoiceStatus(String value) {
    this.value = value;
  }

  /** The value on the wire; null for UNRECOGNIZED. */
  public String getValue() {
    return value;
  }

  /**
   * The constant for a wire value.
   *
   * @return UNRECOGNIZED when the value is unknown, null when it is null
   */
  public static InvoiceStatus fromValue(String value) {
    if (value == null) {
      return null;
    }
    for (InvoiceStatus e : values()) {
      if (value.equals(e.value)) {
        return e;
      }
    }
    return UNRECOGNIZED;
  }
}
