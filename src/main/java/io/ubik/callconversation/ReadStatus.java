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

package io.ubik.callconversation;

import com.google.gson.annotations.SerializedName;

/**
 * How far one reader has read.
 */
public final class ReadStatus {

  @SerializedName("user")
  private Author user;
  @SerializedName("last_read_timestamp_nano")
  private long lastReadTimestampNano;
  @SerializedName("last_read_sequence_id")
  private long lastReadSequenceId;

  private ReadStatus() {}

  /**
   * The reader.
   */
  public Author getUser() {
    return user;
  }

  /**
   * When they last marked the conversation read, in nanoseconds since 1970 (UTC).
   */
  public long getLastReadTimestampNano() {
    return lastReadTimestampNano;
  }

  /**
   * The sequence id of the last message they read.
   */
  public long getLastReadSequenceId() {
    return lastReadSequenceId;
  }
}
