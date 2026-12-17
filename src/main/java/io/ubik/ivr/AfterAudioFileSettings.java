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

/** Once the greeting has played: wait {@link #getWaitNbSeconds()} for a key, replay it up to
 * {@link #getPlayAudioNbTimes()} times in all, then send the caller to {@link #getOnAudioComplete()}. */
public final class AfterAudioFileSettings {

  @SerializedName("wait_nb_seconds")
  private long waitNbSeconds;
  @SerializedName("play_audio_nb_times")
  private long playAudioNbTimes;
  @SerializedName("on_audio_complete")
  private TransferConfig onAudioComplete;

  private AfterAudioFileSettings() {}

  /**
   * How long to wait for a key, in seconds, from 0 to 5.
   */
  public long getWaitNbSeconds() {
    return waitNbSeconds;
  }

  /**
   * How many times the greeting plays in all, from 1 to 5.
   */
  public long getPlayAudioNbTimes() {
    return playAudioNbTimes;
  }

  /**
   * Where the caller goes when no key was pressed after the last play.
   */
  public TransferConfig getOnAudioComplete() {
    return onAudioComplete;
  }
}
