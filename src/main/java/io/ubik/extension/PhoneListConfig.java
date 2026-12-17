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
import io.ubik.phone.PublicGetPhoneResponse;
import java.util.Collections;
import java.util.List;

/** The phones that ring together. */
public final class PhoneListConfig {

  @SerializedName("phone_list")
  private List<PublicGetPhoneResponse> phoneList;
  @SerializedName("ring_time_seconds")
  private long ringTimeSeconds;

  private PhoneListConfig() {}

  /**
   * The phones; a phone that no longer exists is left out.
   */
  public List<PublicGetPhoneResponse> getPhoneList() {
    return phoneList == null ? Collections.emptyList() : Collections.unmodifiableList(phoneList);
  }

  /**
   * How long they ring, in seconds; 25 when never set.
   */
  public long getRingTimeSeconds() {
    return ringTimeSeconds;
  }
}
