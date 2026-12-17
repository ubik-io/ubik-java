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

package io.ubik.cdr;

/** Which incoming calls {@link Cdrs#getTotals} adds up, with the resource's id. */
public enum TotalsResourceType {
  /** The calls to one of your organization's phone numbers. */
  PHONE_NUMBER("PHONE_NUMBER"),
  /** The calls that reached an extension. */
  EXTENSION("EXTENSION"),
  /**
   * The calls that reached a user's phones: one of them rang, or the call reached an extension
   * whose phones include one of them, even if it didn't ring.
   */
  USER("USER");

  private final String value;

  TotalsResourceType(String value) {
    this.value = value;
  }

  /** The value on the wire. */
  public String getValue() {
    return value;
  }
}
