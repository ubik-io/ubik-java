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

import com.google.gson.JsonObject;
import java.util.Objects;

/**
 * Where a key, or the end of the greeting, sends the caller, for
 * {@link IncomingCallsUpdate} and {@link UpdateIvrRequest.Builder#setOnAudioComplete}. Create one
 * with {@link #extension}, {@link #ivr}, {@link #voicemail}, {@link #directory}, {@link #hangup}
 * or {@link #disabled}.
 *
 * <p>The API checks the rest and answers 400: an extension or virtual receptionist of your
 * organization, and never this virtual receptionist itself.
 */
public final class IvrTransferConfig {

  private final TransferType type;
  private final String destination;

  private IvrTransferConfig(TransferType type, String destination) {
    this.type = type;
    this.destination = destination;
  }

  /** Rings an extension of your organization (EXTENSION). */
  public static IvrTransferConfig extension(String extensionId) {
    return new IvrTransferConfig(TransferType.EXTENSION, Objects.requireNonNull(extensionId, "extensionId"));
  }

  /** Another virtual receptionist of your organization, never this one (IVR). */
  public static IvrTransferConfig ivr(String ivrId) {
    return new IvrTransferConfig(TransferType.IVR, Objects.requireNonNull(ivrId, "ivrId"));
  }

  /** The mailbox of an extension of your organization, without ringing it (VOICEMAIL). */
  public static IvrTransferConfig voicemail(String extensionId) {
    return new IvrTransferConfig(TransferType.VOICEMAIL, Objects.requireNonNull(extensionId, "extensionId"));
  }

  /** The directory, to reach an extension by name (DIRECTORY). */
  public static IvrTransferConfig directory() {
    return new IvrTransferConfig(TransferType.DIRECTORY, "");
  }

  /** The call ends (HANGUP). */
  public static IvrTransferConfig hangup() {
    return new IvrTransferConfig(TransferType.HANGUP, "");
  }

  /**
   * Not routed (DISABLED). For a key, the caller hears that the option is invalid, then the menu
   * plays again. At the end of the greeting, the greeting plays again.
   */
  public static IvrTransferConfig disabled() {
    return new IvrTransferConfig(TransferType.DISABLED, "");
  }

  /** The type. */
  public TransferType getType() {
    return type;
  }

  /** The extension's id (EXTENSION, VOICEMAIL), the virtual receptionist's id (IVR), or "". */
  public String getDestination() {
    return destination;
  }

  JsonObject toJson() {
    JsonObject json = new JsonObject();
    json.addProperty("type", type.getValue());
    json.addProperty("destination", destination);
    return json;
  }
}
