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

/** An extension a call goes to. */
public final class TransferDestinationExtension {

  @SerializedName("id")
  private String id;
  @SerializedName("number")
  private long number;
  @SerializedName("description")
  private String description;

  private TransferDestinationExtension() {}

  /**
   * The extension's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The extension's number.
   */
  public long getNumber() {
    return number;
  }

  /**
   * The extension's description.
   */
  public String getDescription() {
    return description;
  }
}
