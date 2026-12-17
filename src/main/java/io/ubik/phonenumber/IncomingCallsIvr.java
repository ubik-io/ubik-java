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

package io.ubik.phonenumber;

import com.google.gson.annotations.SerializedName;

/** The virtual receptionist a call goes to. */
public final class IncomingCallsIvr {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("description")
  private String description;
  @SerializedName("audio_file_id")
  private String audioFileId;
  @SerializedName("language")
  private String language;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;

  private IncomingCallsIvr() {}

  /**
   * The virtual receptionist's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The virtual receptionist's description.
   */
  public String getDescription() {
    return description;
  }

  /**
   * The id of its greeting's audio file.
   */
  public String getAudioFileId() {
    return audioFileId;
  }

  /**
   * Its language, en or fr.
   */
  public String getLanguage() {
    return language;
  }

  /**
   * When it was created, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }
}
