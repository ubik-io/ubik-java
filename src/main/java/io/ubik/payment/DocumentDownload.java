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

package io.ubik.payment;

import com.google.gson.annotations.SerializedName;

/** A link to download a PDF. */
public final class DocumentDownload {

  @SerializedName("download_url")
  private String downloadUrl;
  @SerializedName("expires_timestamp_milli")
  private long expiresTimestampMilli;

  private DocumentDownload() {}

  /**
   * The link. It needs no token; it works only until expires_timestamp_milli.
   */
  public String getDownloadUrl() {
    return downloadUrl;
  }

  /**
   * When the link stops working, in milliseconds since 1970-01-01 UTC.
   */
  public long getExpiresTimestampMilli() {
    return expiresTimestampMilli;
  }
}
