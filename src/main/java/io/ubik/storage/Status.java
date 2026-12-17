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

package io.ubik.storage;

/** Where a file is: uploaded, scanned and stored. New values can appear: they read as UNRECOGNIZED. */
public enum Status {
  /** Added, waiting for its content. */
  WAITING_FOR_UPLOAD("WAITING_FOR_UPLOAD"),
  /** Its content is being received. */
  UPLOADING("UPLOADING"),
  /** Its content is being scanned for viruses. */
  SCANNING("SCANNING"),
  /** Its content is being stored. */
  TRANSFERRING_TO_STORAGE("TRANSFERRING_TO_STORAGE"),
  /** Stored: the download link works. */
  DONE("DONE"),
  /** A failure: the file keeps no content. Add it again. */
  INTERNAL_ERROR("INTERNAL_ERROR"),
  /** A failure: the file keeps no content. Add it again. */
  TIMEOUT_PICKUP_FROM_QUEUE("TIMEOUT_PICKUP_FROM_QUEUE"),
  /** A failure: the file keeps no content. Add it again. */
  TIMEOUT_SCANNING("TIMEOUT_SCANNING"),
  /** A failure: the file keeps no content. Add it again. */
  TIMEOUT_UPLOADING("TIMEOUT_UPLOADING"),
  /** A failure: the file keeps no content. Add it again. */
  FAILED_ANTIVIRUS("FAILED_ANTIVIRUS"),
  /** A failure: the file keeps no content. Add it again. */
  FAILED_STORAGE_UPLOAD("FAILED_STORAGE_UPLOAD"),
  /** A failure: the file keeps no content. Add it again. */
  SERVER_SHUTDOWN_WHILE_PROCESSING("SERVER_SHUTDOWN_WHILE_PROCESSING"),
  /** Removed with remove(): its content is erased. */
  DELETED("DELETED"),
  /** The API sent an empty value: only a conversion message that names the audio file by id alone does. */
  UNSPECIFIED(""),
  /** A value this library doesn't know yet. */
  UNRECOGNIZED(null);

  private final String value;

  Status(String value) {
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
  public static Status fromValue(String value) {
    if (value == null) {
      return null;
    }
    for (Status e : values()) {
      if (value.equals(e.value)) {
        return e;
      }
    }
    return UNRECOGNIZED;
  }
}
