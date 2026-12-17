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

/** Where a call goes when no phone answers, or during a holiday. */
public final class TransferConfig {

  @SerializedName("type")
  private String type;
  @SerializedName("destination_cellphone")
  private TransferDestinationCellphone destinationCellphone;
  @SerializedName("destination_extension")
  private TransferDestinationExtension destinationExtension;
  @SerializedName("destination_ivr")
  private TransferDestinationIvr destinationIvr;
  @SerializedName("ring_time_seconds")
  private long ringTimeSeconds;

  private TransferConfig() {}

  /**
   * CELLPHONE (an outside number, in the cellphone destination), EXTENSION (another extension), IVR (a virtual receptionist), VOICEMAIL (holidays only: the mailbox of the extension destination) or DISABLED (no transfer; incoming calls only).
   */
  public String getType() {
    return type;
  }

  /**
   * The outside number, for CELLPHONE; null otherwise.
   */
  public TransferDestinationCellphone getDestinationCellphone() {
    return destinationCellphone;
  }

  /**
   * The extension, for EXTENSION and VOICEMAIL; null otherwise, and when that extension no longer exists.
   */
  public TransferDestinationExtension getDestinationExtension() {
    return destinationExtension;
  }

  /**
   * The virtual receptionist, for IVR; null otherwise, and when it no longer exists.
   */
  public TransferDestinationIvr getDestinationIvr() {
    return destinationIvr;
  }

  /**
   * How long a CELLPHONE transfer rings, in seconds; 25 when never set.
   */
  public long getRingTimeSeconds() {
    return ringTimeSeconds;
  }
}
