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

/** How a tax is computed. New values can appear: they read as UNRECOGNIZED. */
public enum InvoiceTaxBasis {
  /** The rate (in hundred-thousandths) of the amount taxed. */
  PERCENTAGE("PERCENTAGE"),
  /**
   * A fee per unit times the quantity (a 9-1-1 fee per phone number). In a billing identity's part,
   * the amount is its share: less than the fee times the quantity when a phone number changed
   * billing identity during the period.
   */
  PER_UNIT("PER_UNIT"),
  /** A value this library doesn't know yet. */
  UNRECOGNIZED(null);

  private final String value;

  InvoiceTaxBasis(String value) {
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
  public static InvoiceTaxBasis fromValue(String value) {
    if (value == null) {
      return null;
    }
    for (InvoiceTaxBasis e : values()) {
      if (value.equals(e.value)) {
        return e;
      }
    }
    return UNRECOGNIZED;
  }
}
