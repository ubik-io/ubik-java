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

/** A system music file UBIK provides. */
public final class SystemAudioFile {

  @SerializedName("id")
  private String id;
  @SerializedName("url")
  private String url;

  private SystemAudioFile() {}

  /**
   * The system music file's id.
   *
   * <p>SystemAudioFileId.UNRECOGNIZED for a value this library doesn't know; getIdValue() gives it.
   */
  public SystemAudioFileId getId() {
    return SystemAudioFileId.fromValue(id);
  }

  /** The id as the API sent it. */
  public String getIdValue() {
    return id;
  }

  /**
   * The path to download it, without the org_id: {@link Moh#downloadSystemAudio(String, java.nio.file.Path)} does it for you.
   */
  public String getUrl() {
    return url;
  }
}
