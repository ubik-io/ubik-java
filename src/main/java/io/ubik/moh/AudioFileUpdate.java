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

import com.google.gson.JsonObject;
import java.util.Objects;

/**
 * An audio file to play in a music on hold, for {@link UpdateMohRequest.Builder#setAudioFiles}.
 * Create one with {@link #custom}, {@link #system(SystemAudioFileId)}, {@link #system(String)} or
 * {@link #of}.
 */
public final class AudioFileUpdate {

  private final String fileType;
  private final String id;

  private AudioFileUpdate(String fileType, String id) {
    this.fileType = fileType;
    this.id = id;
  }

  /**
   * An audio file of your organization (CUSTOM): a converted one, the id
   * {@code client.audio().upload()} returns.
   */
  public static AudioFileUpdate custom(String fileId) {
    return new AudioFileUpdate(AudioFileType.CUSTOM.getValue(), Objects.requireNonNull(fileId, "fileId"));
  }

  /**
   * A system music file (SYSTEM).
   *
   * @throws IllegalArgumentException when id is {@link SystemAudioFileId#UNRECOGNIZED}: use
   *     {@link #system(String)} with {@link SystemAudioFile#getIdValue()}
   */
  public static AudioFileUpdate system(SystemAudioFileId id) {
    return system(Moh.knownValue(id));
  }

  /**
   * A system music file (SYSTEM), by its id as {@link Moh#listSystemAudio()} gives it, a new one
   * included.
   */
  public static AudioFileUpdate system(String id) {
    return new AudioFileUpdate(AudioFileType.SYSTEM.getValue(), Objects.requireNonNull(id, "id"));
  }

  /**
   * The same audio file as one read with {@link Moh#get}: its type and id, as the API sent them,
   * a type this library doesn't know yet included.
   */
  public static AudioFileUpdate of(AudioFile file) {
    Objects.requireNonNull(file, "file");
    return new AudioFileUpdate(
        Objects.requireNonNull(file.getFileTypeValue(), "file type"), Objects.requireNonNull(file.getId(), "file id"));
  }

  /** CUSTOM or SYSTEM, as sent. */
  public String getFileType() {
    return fileType;
  }

  /** The file's id, as sent. */
  public String getId() {
    return id;
  }

  JsonObject toJson() {
    JsonObject json = new JsonObject();
    json.addProperty("file_type", fileType);
    json.addProperty("id", id);
    return json;
  }
}
