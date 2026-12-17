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

/** An audio file of a music on hold, with its position. */
public final class OrderedFile {

  @SerializedName("audio_file")
  private AudioFile audioFile;
  @SerializedName("order")
  private long order;

  private OrderedFile() {}

  /**
   * The audio file.
   */
  public AudioFile getAudioFile() {
    return audioFile;
  }

  /**
   * Its position in the music on hold.
   */
  public long getOrder() {
    return order;
  }
}
