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

package io.ubik.ivr;

/** Where a key, or the end of the greeting, sends the caller. New values can appear: they read as UNRECOGNIZED. */
public enum TransferType {
  /** Ring an extension of your organization. */
  EXTENSION("EXTENSION"),
  /** Another virtual receptionist of your organization. */
  IVR("IVR"),
  /** The mailbox of an extension of your organization, without ringing it. */
  VOICEMAIL("VOICEMAIL"),
  /** The directory, to reach an extension by name. */
  DIRECTORY("DIRECTORY"),
  /** The call ends. */
  HANGUP("HANGUP"),
  /** Not routed. For a key, the caller hears that the option is invalid, then the menu plays again. At the end of the greeting, the greeting plays again. */
  DISABLED("DISABLED"),
  /** A value this library doesn't know yet. */
  UNRECOGNIZED(null);

  private final String value;

  TransferType(String value) {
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
  public static TransferType fromValue(String value) {
    if (value == null) {
      return null;
    }
    for (TransferType e : values()) {
      if (value.equals(e.value)) {
        return e;
      }
    }
    return UNRECOGNIZED;
  }
}
