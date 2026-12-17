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

package io.ubik.phone;

import com.google.gson.annotations.SerializedName;
import java.util.Objects;

/** What the person called hears when the recording of one of a phone's outgoing calls starts. Create one with {@link #of(String, boolean)}. */
public final class AnnouncementSettings {

  @SerializedName("audio_file_id")
  private String audioFileId;
  @SerializedName("skip_if_announcement_played")
  private boolean skipIfAnnouncementPlayed;

  private AnnouncementSettings() {}

  /**
   * The announcement.
   *
   * @param audioFileId a converted audio file of your organization, or "" for no announcement
   * @param skipIfAnnouncementPlayed true to skip it when another announcement already played
   *     during the call
   */
  public static AnnouncementSettings of(String audioFileId, boolean skipIfAnnouncementPlayed) {
    AnnouncementSettings settings = new AnnouncementSettings();
    settings.audioFileId = Objects.requireNonNull(audioFileId, "audioFileId");
    settings.skipIfAnnouncementPlayed = skipIfAnnouncementPlayed;
    return settings;
  }

  /**
   * The id of the announcement's audio file; "" when the phone has no announcement.
   */
  public String getAudioFileId() {
    return audioFileId;
  }

  /**
   * true to skip it when another announcement already played during the call.
   */
  public boolean getSkipIfAnnouncementPlayed() {
    return skipIfAnnouncementPlayed;
  }
}
