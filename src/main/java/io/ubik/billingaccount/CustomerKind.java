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

package io.ubik.billingaccount;

/** What an account entry is. Positive amounts add to what your organization owes, negative ones pay or credit it. New values can appear: they read as UNRECOGNIZED. */
public enum CustomerKind {
  /** An invoice issued to your organization (positive). */
  INVOICE("INVOICE"),
  /** Money UBIK returned to your organization out of its credit (positive). */
  REFUND("REFUND"),
  /** A card payment (negative). */
  CARD_PAYMENT("CARD_PAYMENT"),
  /** A bank transfer UBIK received (negative). */
  TRANSFER("TRANSFER"),
  /** A cheque UBIK received (negative). */
  CHEQUE("CHEQUE"),
  /** A credit UBIK granted (negative). */
  CREDIT("CREDIT"),
  /** Cancels a TRANSFER or a CHEQUE (positive, its amount): what the payment paid is owed again. */
  PAYMENT_CANCELLATION("PAYMENT_CANCELLATION"),
  /** Cancels a CREDIT (positive, its amount): what the credit paid is owed again. */
  CREDIT_CANCELLATION("CREDIT_CANCELLATION"),
  /** The credit of your organization's account on UBIK's former platform, moved to your organization (negative). */
  LEGACY_MIGRATION_CREDIT("LEGACY_MIGRATION_CREDIT"),
  /** What your organization's account on UBIK's former platform owed, moved to your organization (positive). It has no due date of its own and never counts as overdue. */
  LEGACY_MIGRATION_DEBIT("LEGACY_MIGRATION_DEBIT"),
  /** The card payment of an equipment order, which pays that order's invoice only (negative). */
  DEPOSIT("DEPOSIT"),
  /** A credit note correcting one of your organization's invoices (negative). */
  CREDIT_NOTE("CREDIT_NOTE"),
  /** A value this library doesn't know yet. */
  UNRECOGNIZED(null);

  private final String value;

  CustomerKind(String value) {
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
  public static CustomerKind fromValue(String value) {
    if (value == null) {
      return null;
    }
    for (CustomerKind e : values()) {
      if (value.equals(e.value)) {
        return e;
      }
    }
    return UNRECOGNIZED;
  }
}
