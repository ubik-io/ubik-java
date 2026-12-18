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

package io.ubik.fax;

/** Why a FAILED fax wasn't sent. New values can appear: they read as UNRECOGNIZED. */
public enum FailureReason {
  /** The API sent an empty value: the fax didn't fail. */
  UNSPECIFIED(""),
  /** Busy. */
  BUSY("BUSY"),
  /** No answer. */
  NO_ANSWER("NO_ANSWER"),
  /** The number isn't a fax machine. */
  NOT_A_FAX_MACHINE("NOT_A_FAX_MACHINE"),
  /** Invalid or out-of-service number. */
  NUMBER_INVALID("NUMBER_INVALID"),
  /** This number doesn't accept this call. */
  NUMBER_RESTRICTED("NUMBER_RESTRICTED"),
  /** Transmission failed. */
  TRANSMISSION_FAILED("TRANSMISSION_FAILED"),
  /** Unsupported document format. */
  DOCUMENT_PROBLEM("DOCUMENT_PROBLEM"),
  /** Other reason. */
  OTHER("OTHER"),
  /** Not finished 24 hours after it was sent. It may still finish later: it then becomes DONE, or FAILED with another reason. */
  NOT_SENT_IN_24H("NOT_SENT_IN_24H"),
  /** A value this library doesn't know yet. */
  UNRECOGNIZED(null);

  private final String value;

  FailureReason(String value) {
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
  public static FailureReason fromValue(String value) {
    if (value == null) {
      return null;
    }
    for (FailureReason e : values()) {
      if (value.equals(e.value)) {
        return e;
      }
    }
    return UNRECOGNIZED;
  }
}
