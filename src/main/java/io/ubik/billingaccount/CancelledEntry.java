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

package io.ubik.billingaccount;

import com.google.gson.annotations.SerializedName;

/** The entry a cancellation cancels. */
public final class CancelledEntry {

  @SerializedName("id")
  private String id;
  @SerializedName("kind")
  private String kind;
  @SerializedName("created_timestamp_milli")
  private long createdTimestampMilli;

  private CancelledEntry() {}

  /**
   * The cancelled entry's id.
   */
  public String getId() {
    return id;
  }

  /**
   * What the entry is.
   *
   * <p>CustomerKind.UNRECOGNIZED for a value this library doesn't know; getKindValue() gives it.
   */
  public CustomerKind getKind() {
    return CustomerKind.fromValue(kind);
  }

  /** The kind as the API sent it. */
  public String getKindValue() {
    return kind;
  }

  /**
   * When it was recorded, in milliseconds since 1970-01-01 UTC.
   */
  public long getCreatedTimestampMilli() {
    return createdTimestampMilli;
  }
}
