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

import com.google.gson.JsonObject;

/**
 * Where a call goes during a holiday, for {@link Holiday#fixed}. Unlike
 * business hours, a holiday can send calls to an extension's mailbox.
 */
public final class IncomingCalls {

  private final DestinationType destinationType;
  private final String destination;

  private IncomingCalls(DestinationType destinationType, String destination) {
    this.destinationType = destinationType;
    this.destination = destination;
  }

  /** The call is hung up. */
  public static IncomingCalls hangup() {
    return new IncomingCalls(DestinationType.HANGUP, "");
  }

  /** An extension of your organization rings. */
  public static IncomingCalls extension(String extensionId) {
    return new IncomingCalls(
        DestinationType.EXTENSION, IncomingCallsUpdate.id(extensionId, "extensionId"));
  }

  /** The call goes to another phone number of your organization. */
  public static IncomingCalls phoneNumber(String phoneNumberId) {
    return new IncomingCalls(
        DestinationType.PHONE_NUMBER, IncomingCallsUpdate.id(phoneNumberId, "phoneNumberId"));
  }

  /** A virtual receptionist of your organization answers. */
  public static IncomingCalls ivr(String ivrId) {
    return new IncomingCalls(DestinationType.IVR, IncomingCallsUpdate.id(ivrId, "ivrId"));
  }

  /** The extension's mailbox takes the call, without ringing the extension. */
  public static IncomingCalls voicemail(String extensionId) {
    return new IncomingCalls(
        DestinationType.VOICEMAIL, IncomingCallsUpdate.id(extensionId, "extensionId"));
  }

  /** The destination type. */
  public DestinationType getDestinationType() {
    return destinationType;
  }

  /** The destination's id; "" for HANGUP. */
  public String getDestination() {
    return destination;
  }

  JsonObject toJson() {
    JsonObject json = new JsonObject();
    json.addProperty("destination_type", destinationType.getValue());
    json.addProperty("destination", destination);
    return json;
  }
}
