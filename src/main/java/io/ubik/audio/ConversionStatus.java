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

package io.ubik.audio;

/** A conversion's step. New values can appear: they read as UNRECOGNIZED. */
public enum ConversionStatus {
  /** A step on the way to DONE. */
  NEW("NEW"),
  /** A step on the way to DONE. */
  DOWNLOADING_ORIGINAL("DOWNLOADING_ORIGINAL"),
  /** A step on the way to DONE. */
  CONVERTING_AUDIO("CONVERTING_AUDIO"),
  /** A step on the way to DONE. */
  UPLOADING_CONVERTED("UPLOADING_CONVERTED"),
  /** Done: the audio file can be used. */
  DONE("DONE"),
  /** A failure: the file can't be converted. Trying again can't help. */
  CONVERSION_ERROR("CONVERSION_ERROR"),
  /** A failure worth retrying: send the same file id to add() again. */
  INTERNAL_ERROR("INTERNAL_ERROR"),
  /** A failure worth retrying: send the same file id to add() again. */
  TIMEOUT_PICKUP_FROM_QUEUE("TIMEOUT_PICKUP_FROM_QUEUE"),
  /** A failure worth retrying: send the same file id to add() again. */
  SERVER_SHUTDOWN_WHILE_PROCESSING("SERVER_SHUTDOWN_WHILE_PROCESSING"),
  /** A failure worth retrying: send the same file id to add() again. */
  TIMEOUT_DOWNLOADING("TIMEOUT_DOWNLOADING"),
  /** A failure worth retrying: send the same file id to add() again. */
  TIMEOUT_CONVERTING_AUDIO("TIMEOUT_CONVERTING_AUDIO"),
  /** A value this library doesn't know yet. */
  UNRECOGNIZED(null);

  private final String value;

  ConversionStatus(String value) {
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
  public static ConversionStatus fromValue(String value) {
    if (value == null) {
      return null;
    }
    for (ConversionStatus e : values()) {
      if (value.equals(e.value)) {
        return e;
      }
    }
    return UNRECOGNIZED;
  }
}
