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

package io.ubik.extension;

import com.google.gson.annotations.SerializedName;

/** The announcement played to every call before the phones ring. */
public final class AnnouncementSettings {

  @SerializedName("audio_file_id")
  private String audioFileId;
  @SerializedName("only_if_phone_records")
  private boolean onlyIfPhoneRecords;
  @SerializedName("skip_if_announcement_played")
  private boolean skipIfAnnouncementPlayed;

  private AnnouncementSettings() {}

  /**
   * The id of the announcement's audio file; "" when the extension has none.
   */
  public String getAudioFileId() {
    return audioFileId;
  }

  /**
   * true to play it only when a phone about to ring records incoming calls.
   */
  public boolean getOnlyIfPhoneRecords() {
    return onlyIfPhoneRecords;
  }

  /**
   * true to skip it when another announcement already played during the call.
   */
  public boolean getSkipIfAnnouncementPlayed() {
    return skipIfAnnouncementPlayed;
  }
}
