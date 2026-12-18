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
package io.ubik.payment;

/** A field {@link ListReceiptRequest} can sort the receipts by. */
public enum ReceiptSortField {
  /**
   * When the receipt was made, oldest first (the default). The order can't be reversed: the
   * ascending flag has no effect with it.
   */
  UNSPECIFIED(""),
  /** The payment's id. */
  ENTRY_ID("entry_id"),
  /** The card charge's id. */
  CHARGE_ID("charge_id");

  private final String value;

  ReceiptSortField(String value) {
    this.value = value;
  }

  /** The field on the wire; empty for UNSPECIFIED. */
  public String getValue() {
    return value;
  }
}
