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

package io.ubik.billingcontact;

/** Who made the last change to the billing contacts. New values can appear: they read as UNRECOGNIZED. */
public enum Source {
  /** The list was never set (the empty value). */
  UNSPECIFIED(""),
  /** The list UBIK set up from your organization's administrators or from the addresses given when it was activated; nobody has changed it since. */
  SEEDED("SEEDED"),
  /** A person of your organization or one of its API keys (also UBIK's support team, when it acts in your organization at your request). */
  CUSTOMER("CUSTOMER"),
  /** UBIK, at your request or when your account on UBIK's former platform moved to your organization. */
  STAFF("STAFF"),
  /** A value this library doesn't know yet. */
  UNRECOGNIZED(null);

  private final String value;

  Source(String value) {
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
  public static Source fromValue(String value) {
    if (value == null) {
      return null;
    }
    for (Source e : values()) {
      if (value.equals(e.value)) {
        return e;
      }
    }
    return UNRECOGNIZED;
  }
}
