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

package io.ubik.phonenumber;

import com.google.gson.annotations.SerializedName;

/**
 * Where a call goes. The destination type says which of the extension, the
 * phone number and the virtual receptionist is set; none for HANGUP. That one
 * is null too when the destination was removed: the phone number hangs up
 * instead, shortly after.
 */
public final class PublicIncomingCalls {

  @SerializedName("destination_type")
  private String destinationType;
  @SerializedName("extension")
  private IncomingCallsExtension extension;
  @SerializedName("phone_number")
  private IncomingCallsPhoneNumber phoneNumber;
  @SerializedName("ivr")
  private IncomingCallsIvr ivr;

  private PublicIncomingCalls() {}

  /**
   * Where the call goes.
   *
   * <p>DestinationType.UNRECOGNIZED for a value this library doesn't know; getDestinationTypeValue() gives it.
   */
  public DestinationType getDestinationType() {
    return DestinationType.fromValue(destinationType);
  }

  /** The destination type as the API sent it. */
  public String getDestinationTypeValue() {
    return destinationType;
  }

  /**
   * The extension, for EXTENSION and VOICEMAIL; null otherwise, or when the extension was removed (the number hangs up instead, shortly after).
   */
  public IncomingCallsExtension getExtension() {
    return extension;
  }

  /**
   * The phone number, for PHONE_NUMBER; null otherwise, or when it was removed.
   */
  public IncomingCallsPhoneNumber getPhoneNumber() {
    return phoneNumber;
  }

  /**
   * The virtual receptionist, for IVR; null otherwise, or when it was removed.
   */
  public IncomingCallsIvr getIvr() {
    return ivr;
  }
}
