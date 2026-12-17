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

package io.ubik.cdr;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/**
 * The audio quality of a CDR's legs on your organization's phones.
 */
public final class Quality {

  @SerializedName("state")
  private String state;
  @SerializedName("expires_at_milli")
  private long expiresAtMilli;
  @SerializedName("legs")
  private List<QualityLeg> legs;

  private Quality() {}

  /**
   * Whether there is quality data.
   * <ul>
   *   <li>AVAILABLE: the legs list holds the quality of your organization's phones.
   *   <li>EXPIRED: the call is older than 15 days; its quality data was deleted. legs is empty.
   * <li>NONE: none of your organization's phones had audio in the call, or no quality data was
   * kept. legs is empty.
   * </ul>
   * <p>QualityState.UNRECOGNIZED for a value this library doesn't know; getStateValue() gives it.
   */
  public QualityState getState() {
    return QualityState.fromValue(state);
  }

  /** The state as the API sent it. */
  public String getStateValue() {
    return state;
  }

  /**
   * When the quality data is deleted, in Unix milliseconds.
   */
  public long getExpiresAtMilli() {
    return expiresAtMilli;
  }

  /**
   * The legs of your organization's phones; empty unless state is AVAILABLE.
   * <p>Empty when absent.
   */
  public List<QualityLeg> getLegs() {
    return legs == null ? Collections.emptyList() : Collections.unmodifiableList(legs);
  }
}
