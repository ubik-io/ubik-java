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

import io.ubik.UBIKException;

/**
 * A file or its conversion ended in a failure status:
 * {@code client.audio().upload()} throws it.
 */
public class FileStatusException extends UBIKException {

  private static final long serialVersionUID = 1L;

  private final String status;
  private final String fileId;

  /**
   * @param status the status, as the API sent it
   * @param fileId the file it is about
   * @param statusCode 101 when a websocket message gave the status, 200 when reading the file
   *     did, the refusal's own (410, 500) when a refused follow did
   */
  public FileStatusException(
      String message, String status, String fileId, int statusCode, String requestId) {
    super(message, statusCode, requestId, null);
    this.status = status;
    this.fileId = fileId;
  }

  /**
   * The failure status: a file's ({@code FAILED_ANTIVIRUS}…), a conversion's
   * ({@code CONVERSION_ERROR}…), or "" when a follow refused with 500 didn't
   * say which (the conversion failed, or the server had an error: send the
   * file id to {@code add()} again).
   */
  public String getStatus() {
    return status;
  }

  /** The uploaded file, or the converted audio file, the status is about. */
  public String getFileId() {
    return fileId;
  }
}
