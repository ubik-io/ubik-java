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

/**
 * A field {@link ListInvoiceRequest} can sort the invoices by. The payment status can't be sorted
 * on.
 */
public enum InvoiceSortField {
  /** The id. */
  ID("id"),
  /** What the invoice bills: MONTHLY or EQUIPMENT. */
  KIND("kind"),
  /** The equipment order's id. */
  ORDER_ID("order_id"),
  /** The invoice number. */
  INVOICE_NUMBER("invoice_number"),
  /** The currency. */
  CURRENCY("currency"),
  /** The invoice's rank among your organization's invoices, from 1. */
  ORG_SEQUENCE("org_sequence"),
  /** The start of the billing period. */
  PERIOD_START_TIMESTAMP_MILLI("period_start_timestamp_milli"),
  /** The end of the billing period. */
  PERIOD_END_TIMESTAMP_MILLI("period_end_timestamp_milli"),
  /** When the invoice was issued (the default). */
  ISSUED_TIMESTAMP_MILLI("issued_timestamp_milli"),
  /** The total, taxes included. */
  TOTAL_CENTS("total_cents"),
  /** When the invoice was recorded. */
  CREATED_TIMESTAMP_MILLI("created_timestamp_milli");

  private final String value;

  InvoiceSortField(String value) {
    this.value = value;
  }

  /** The field on the wire. */
  public String getValue() {
    return value;
  }
}
