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
import io.ubik.extension.TransferDestinationExtension;
import io.ubik.extension.TransferDestinationIvr;

/** Where the caller goes. The destination field of the option's type is set; the other is null.
 *
 * <p>An EXTENSION, VOICEMAIL or IVR option whose destination no longer exists reads as DISABLED. */
public final class TransferConfig {

  @SerializedName("type")
  private String type;
  @SerializedName("destination_extension")
  private TransferDestinationExtension destinationExtension;
  @SerializedName("destination_ivr")
  private TransferDestinationIvr destinationIvr;

  private TransferConfig() {}

  /**
   * The option's type.
   *
   * <p>TransferType.UNRECOGNIZED for a value this library doesn't know; getTypeValue() gives it.
   */
  public TransferType getType() {
    return TransferType.fromValue(type);
  }

  /** The type as the API sent it. */
  public String getTypeValue() {
    return type;
  }

  /**
   * The extension, for EXTENSION and VOICEMAIL; null otherwise.
   */
  public TransferDestinationExtension getDestinationExtension() {
    return destinationExtension;
  }

  /**
   * The virtual receptionist, for IVR; null otherwise.
   */
  public TransferDestinationIvr getDestinationIvr() {
    return destinationIvr;
  }
}
