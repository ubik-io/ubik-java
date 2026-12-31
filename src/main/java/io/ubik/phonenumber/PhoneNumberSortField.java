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
package io.ubik.phonenumber;

/** A field {@link ListPhoneNumberRequest} can sort the phone numbers by. */
public enum PhoneNumberSortField {
  /** The id. */
  ID("id"),
  /** The number, in E.164 format (the default). */
  PHONE_NUMBER_E164("phone_number_e164"),
  /** The description. */
  DESCRIPTION("description"),
  /** When it was added. */
  CREATION_TIMESTAMP_MILLI("creation_timestamp_milli"),
  /** The status. */
  STATUS("status"),
  /** The type. */
  TYPE("type"),
  /** The billing identity's id. */
  BILLING_IDENTITY_ID("billing_identity_id");

  private final String value;

  PhoneNumberSortField(String value) {
    this.value = value;
  }

  /** The field on the wire. */
  public String getValue() {
    return value;
  }
}
