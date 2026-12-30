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
package io.ubik.loginaccount;

/** A sign-in factor. New values can appear: they read as UNRECOGNIZED. */
public enum MfaMethod {
  /** EMAIL: a code by email. */
  EMAIL("EMAIL"),
  /** TOTP: an authenticator app. */
  TOTP("TOTP"),
  /** PASSKEY: a passkey. */
  PASSKEY("PASSKEY"),
  /** A value this library doesn't know yet. */
  UNRECOGNIZED(null);

  private final String value;

  MfaMethod(String value) {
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
  public static MfaMethod fromValue(String value) {
    if (value == null) {
      return null;
    }
    for (MfaMethod e : values()) {
      if (value.equals(e.value)) {
        return e;
      }
    }
    return UNRECOGNIZED;
  }
}
