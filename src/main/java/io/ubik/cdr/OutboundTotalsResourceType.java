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

/** Which outgoing calls {@link Cdrs#getOutboundTotals} adds up, with the resource's id. */
public enum OutboundTotalsResourceType {
  /** The calls a user placed. */
  USER("USER"),
  /** The calls a phone placed. */
  PHONE("PHONE");

  private final String value;

  OutboundTotalsResourceType(String value) {
    this.value = value;
  }

  /** The value on the wire. */
  public String getValue() {
    return value;
  }
}
