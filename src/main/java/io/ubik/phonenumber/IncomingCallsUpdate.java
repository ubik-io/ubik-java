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
import java.util.Objects;

/**
 * Where a call goes in or outside business hours, for {@link
 * UpdatePhoneNumberRequest.Builder#setIncomingCallsOpen} and {@link
 * UpdatePhoneNumberRequest.Builder#setIncomingCallsClosed}. A holiday's calls
 * use {@link IncomingCalls}, which can also go to a mailbox.
 */
public final class IncomingCallsUpdate {

  private final DestinationType destinationType;
  private final String destination;

  private IncomingCallsUpdate(DestinationType destinationType, String destination) {
    this.destinationType = destinationType;
    this.destination = destination;
  }

  /** The call is hung up. */
  public static IncomingCallsUpdate hangup() {
    return new IncomingCallsUpdate(DestinationType.HANGUP, null);
  }

  /** An extension of your organization rings. */
  public static IncomingCallsUpdate extension(String extensionId) {
    return new IncomingCallsUpdate(DestinationType.EXTENSION, id(extensionId, "extensionId"));
  }

  /** The call goes to another phone number of your organization. */
  public static IncomingCallsUpdate phoneNumber(String phoneNumberId) {
    return new IncomingCallsUpdate(DestinationType.PHONE_NUMBER, id(phoneNumberId, "phoneNumberId"));
  }

  /** A virtual receptionist of your organization answers. */
  public static IncomingCallsUpdate ivr(String ivrId) {
    return new IncomingCallsUpdate(DestinationType.IVR, id(ivrId, "ivrId"));
  }

  /** The destination type. */
  public DestinationType getDestinationType() {
    return destinationType;
  }

  /** The destination's id; null for HANGUP. */
  public String getDestination() {
    return destination;
  }

  JsonObject toJson() {
    JsonObject json = new JsonObject();
    json.add("destination_type", UpdatePhoneNumberRequest.value(destinationType.getValue()));
    if (destination != null) {
      json.add("destination", UpdatePhoneNumberRequest.value(destination));
    }
    return json;
  }

  static String id(String id, String name) {
    Objects.requireNonNull(id, name);
    if (id.isEmpty()) {
      throw new IllegalArgumentException(name + " can't be empty");
    }
    return id;
  }
}
