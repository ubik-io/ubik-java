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

import com.google.gson.annotations.SerializedName;

/** A virtual receptionist. */
public final class GetIvrResponse {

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
  @SerializedName("incoming_calls")
  private IncomingCalls incomingCalls;
  @SerializedName("general_settings")
  private GeneralSettings generalSettings;
  @SerializedName("after_audio_file_settings")
  private AfterAudioFileSettings afterAudioFileSettings;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;

  private GetIvrResponse() {}

  /**
   * The virtual receptionist's id.
   */
  public String getId() {
    return id;
  }

  /**
   * Your organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The virtual receptionist's description, shown as its name.
   */
  public String getDescription() {
    return description;
  }

  /**
   * The greeting played to the caller, an audio file of your organization.
   */
  public String getAudioFileId() {
    return audioFileId;
  }

  /**
   * The language of the messages the caller hears from it (invalid option, directory, mailbox, ringing, busy).
   *
   * <p>Language.UNRECOGNIZED for a value this library doesn't know; getLanguageValue() gives it.
   */
  public Language getLanguage() {
    return Language.fromValue(language);
  }

  /** The language as the API sent it. */
  public String getLanguageValue() {
    return language;
  }

  /**
   * Where each key sends the caller.
   */
  public IncomingCalls getIncomingCalls() {
    return incomingCalls;
  }

  /**
   * Whether the caller may dial an extension's number.
   */
  public GeneralSettings getGeneralSettings() {
    return generalSettings;
  }

  /**
   * What happens once the greeting has played.
   */
  public AfterAudioFileSettings getAfterAudioFileSettings() {
    return afterAudioFileSettings;
  }

  /**
   * When the virtual receptionist was added, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }
}
