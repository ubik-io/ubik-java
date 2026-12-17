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

import com.google.gson.annotations.SerializedName;

/** A step of a conversion, as a subscription gives it. */
public final class ConversionUpdate {

  @SerializedName("request_id")
  private String requestId;
  @SerializedName("issuer_email")
  private String issuerEmail;
  @SerializedName("original_file")
  private OriginalFile originalFile;
  @SerializedName("audio_file")
  private ConversionUpdateAudioFile audioFile;
  @SerializedName("status")
  private String status;

  private ConversionUpdate() {}

  /**
   * The id of the request that started the conversion.
   */
  public String getRequestId() {
    return requestId;
  }

  /**
   * Who started the conversion. For an API key, its id.
   */
  public String getIssuerEmail() {
    return issuerEmail;
  }

  /**
   * The uploaded file being converted.
   */
  public OriginalFile getOriginalFile() {
    return originalFile;
  }

  /**
   * The converted audio file.
   */
  public ConversionUpdateAudioFile getAudioFile() {
    return audioFile;
  }

  /**
   * The conversion's step.
   *
   * <p>ConversionStatus.UNRECOGNIZED for a value this library doesn't know; getStatusValue() gives it.
   */
  public ConversionStatus getStatus() {
    return ConversionStatus.fromValue(status);
  }

  /** The status as the API sent it. */
  public String getStatusValue() {
    return status;
  }
}
