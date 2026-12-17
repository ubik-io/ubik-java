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

package io.ubik.moh;

import com.google.gson.annotations.SerializedName;

/** An audio file of a music on hold, yours or a system one. */
public final class AudioFile {

  @SerializedName("file_type")
  private String fileType;
  @SerializedName("id")
  private String id;
  @SerializedName("filename")
  private String filename;

  private AudioFile() {}

  /**
   * CUSTOM, an audio file of your organization; SYSTEM, a system music file.
   *
   * <p>AudioFileType.UNRECOGNIZED for a value this library doesn't know; getFileTypeValue() gives it.
   */
  public AudioFileType getFileType() {
    return AudioFileType.fromValue(fileType);
  }

  /** The fileType as the API sent it. */
  public String getFileTypeValue() {
    return fileType;
  }

  /**
   * The file's id: for a SYSTEM file, one of {@link SystemAudioFileId}'s values.
   */
  public String getId() {
    return id;
  }

  /**
   * The file's name. For a SYSTEM file, its id.
   */
  public String getFilename() {
    return filename;
  }
}
