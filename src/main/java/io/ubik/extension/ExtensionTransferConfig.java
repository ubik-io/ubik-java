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

import com.google.gson.JsonObject;
import java.util.Objects;

/**
 * Where a call goes when no phone answers, or during a holiday. Create one
 * with {@link #cellphone}, {@link #extension}, {@link #ivr}, {@link #voicemail}
 * or {@link #disabled}.
 *
 * <p>The API checks the rest and answers 400: a number in E.164 format, an
 * extension or virtual receptionist of your organization, a mailbox for
 * holidays only, no transfer for incoming calls only.
 */
public final class ExtensionTransferConfig {

  private final String type;
  private final String destination;
  private final long ringTimeSeconds;

  private ExtensionTransferConfig(String type, String destination, long ringTimeSeconds) {
    this.type = type;
    this.destination = destination;
    this.ringTimeSeconds = ringTimeSeconds;
  }

  /**
   * To an outside number (the API's CELLPHONE type).
   *
   * @param phoneNumberE164 the number, in E.164 format
   * @param ringTimeSeconds how long it rings, in seconds, from 5 to 120
   */
  public static ExtensionTransferConfig cellphone(String phoneNumberE164, long ringTimeSeconds) {
    return new ExtensionTransferConfig(
        "CELLPHONE", Objects.requireNonNull(phoneNumberE164, "phoneNumberE164"), ringTimeSeconds);
  }

  /** To another extension of your organization (the API's EXTENSION type). */
  public static ExtensionTransferConfig extension(String extensionId) {
    return new ExtensionTransferConfig("EXTENSION", Objects.requireNonNull(extensionId, "extensionId"), 0);
  }

  /** To a virtual receptionist of your organization (the API's IVR type). */
  public static ExtensionTransferConfig ivr(String ivrId) {
    return new ExtensionTransferConfig("IVR", Objects.requireNonNull(ivrId, "ivrId"), 0);
  }

  /** To the mailbox of an extension of your organization (the API's VOICEMAIL type): holidays only. */
  public static ExtensionTransferConfig voicemail(String extensionId) {
    return new ExtensionTransferConfig("VOICEMAIL", Objects.requireNonNull(extensionId, "extensionId"), 0);
  }

  /** No transfer (the API's DISABLED type): incoming calls only. */
  public static ExtensionTransferConfig disabled() {
    return new ExtensionTransferConfig("DISABLED", "", 0);
  }

  /** CELLPHONE, EXTENSION, IVR, VOICEMAIL or DISABLED. */
  public String getType() {
    return type;
  }

  /** The number (CELLPHONE), the extension's id (EXTENSION, VOICEMAIL), the virtual receptionist's id (IVR), or "" (DISABLED). */
  public String getDestination() {
    return destination;
  }

  /** How long a CELLPHONE transfer rings, in seconds; 0 for the other types: the API doesn't check it, and calls don't use it. */
  public long getRingTimeSeconds() {
    return ringTimeSeconds;
  }

  JsonObject toJson() {
    JsonObject json = new JsonObject();
    json.addProperty("type", type);
    json.addProperty("destination", destination);
    json.addProperty("ring_time_seconds", ringTimeSeconds);
    return json;
  }
}
