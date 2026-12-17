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
 * The mailbox that takes a call last, to set with
 * {@link IncomingCallsUpdate.Builder#setVoicemailConfig}. Create one with
 * {@link #of} or {@link #disabled}.
 */
public final class ExtensionVoicemailConfig {

  private final boolean disabled;
  private final String extensionId;

  private ExtensionVoicemailConfig(boolean disabled, String extensionId) {
    this.disabled = disabled;
    this.extensionId = extensionId;
  }

  /**
   * The mailbox of this extension, usually the extension's own. The API
   * answers 400 when it isn't an extension of your organization.
   */
  public static ExtensionVoicemailConfig of(String extensionId) {
    return new ExtensionVoicemailConfig(false, Objects.requireNonNull(extensionId, "extensionId"));
  }

  /** No mailbox takes the call. */
  public static ExtensionVoicemailConfig disabled() {
    return new ExtensionVoicemailConfig(true, "");
  }

  /** true when no mailbox takes the call. */
  public boolean getDisabled() {
    return disabled;
  }

  /** The id of the extension whose mailbox takes the call; "" when disabled. */
  public String getExtensionId() {
    return extensionId;
  }

  JsonObject toJson() {
    JsonObject json = new JsonObject();
    json.addProperty("disabled", disabled);
    json.addProperty("extension_id", extensionId);
    return json;
  }
}
