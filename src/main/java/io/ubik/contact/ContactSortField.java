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

package io.ubik.contact;

/** A field {@link ListContactRequest} can sort the contacts by. */
public enum ContactSortField {
  /** The id. */
  ID("id"),
  /** The full name. */
  FULLNAME("fullname"),
  /** The company. */
  COMPANY_NAME("company_name"),
  /** When it was added (the default). */
  CREATION_TIMESTAMP_MILLI("creation_timestamp_milli");

  private final String value;

  ContactSortField(String value) {
    this.value = value;
  }

  /** The field on the wire. */
  public String getValue() {
    return value;
  }
}
