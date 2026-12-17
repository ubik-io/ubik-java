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

import com.google.gson.annotations.SerializedName;

/** A new status of a file, as a subscription gives it. */
public final class FileUpdate {

  @SerializedName("request_id")
  private String requestId;
  @SerializedName("issuer_email")
  private String issuerEmail;
  @SerializedName("file")
  private FileDescriptor file;

  private FileUpdate() {}

  /**
   * The id of the request behind this status, the upload or the removal.
   */
  public String getRequestId() {
    return requestId;
  }

  /**
   * Who sent that request. For an API key, its id.
   */
  public String getIssuerEmail() {
    return issuerEmail;
  }

  /**
   * The file, with its new status.
   */
  public FileDescriptor getFile() {
    return file;
  }
}
