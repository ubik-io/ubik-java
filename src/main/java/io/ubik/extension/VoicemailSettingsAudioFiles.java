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

/** A mailbox's audio files. */
public final class VoicemailSettingsAudioFiles {

  @SerializedName("unavailable_file_id")
  private String unavailableFileId;
  @SerializedName("temporary_file_id")
  private String temporaryFileId;
  @SerializedName("name_file_id")
  private String nameFileId;

  private VoicemailSettingsAudioFiles() {}

  /**
   * The id of the unavailable greeting's audio file.
   */
  public String getUnavailableFileId() {
    return unavailableFileId;
  }

  /**
   * The id of the temporary greeting's audio file.
   */
  public String getTemporaryFileId() {
    return temporaryFileId;
  }

  /**
   * The id of the audio file of the mailbox's recorded name.
   */
  public String getNameFileId() {
    return nameFileId;
  }
}
