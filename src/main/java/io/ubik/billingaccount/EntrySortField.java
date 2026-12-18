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

/** A field {@link ListEntriesRequest} can sort the entries by. Entries with the same value come in id order. */
public enum EntrySortField {
  /** The id. */
  ID("id"),
  /** What the entry is. */
  KIND("kind"),
  /** The invoice id. */
  INVOICE_ID("invoice_id"),
  /** When it happened (the default). */
  OCCURRED_TIMESTAMP_MILLI("occurred_timestamp_milli"),
  /** When it was recorded on the account. */
  CREATED_TIMESTAMP_MILLI("created_timestamp_milli"),
  /** The amount. */
  AMOUNT_CENTS("amount_cents");

  private final String value;

  EntrySortField(String value) {
    this.value = value;
  }

  /** The field on the wire. */
  public String getValue() {
    return value;
  }
}
