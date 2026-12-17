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
 * What to change in what happens to a call, for
 * {@link UpdateExtensionRequest.Builder#setIncomingCallsOpen} or
 * {@link UpdateExtensionRequest.Builder#setIncomingCallsClosed}. Each part set
 * replaces the stored one as a whole; a part not set stays as it is.
 *
 * <pre>{@code
 * IncomingCallsUpdate.newBuilder()
 *     .setPhoneListConfig(ExtensionPhoneListConfig.of(25, phoneId))
 *     .setTransferConfig(ExtensionTransferConfig.disabled())
 *     .build();
 * }</pre>
 */
public final class IncomingCallsUpdate {

  private final JsonObject json;

  private IncomingCallsUpdate(JsonObject json) {
    this.json = json;
  }

  /** Starts a new change: nothing set. */
  public static Builder newBuilder() {
    return new Builder();
  }

  JsonObject toJson() {
    return json.deepCopy();
  }

  /** Builds an {@link IncomingCallsUpdate}. */
  public static final class Builder {
    private final JsonObject json = new JsonObject();

    private Builder() {}

    /** The phones that ring first. */
    public Builder setPhoneListConfig(ExtensionPhoneListConfig config) {
      json.add("phone_list_config", Objects.requireNonNull(config, "config").toJson());
      return this;
    }

    /** Where the call goes when no phone answers. */
    public Builder setTransferConfig(ExtensionTransferConfig config) {
      json.add("transfer_config", Objects.requireNonNull(config, "config").toJson());
      return this;
    }

    /** The mailbox that takes the call last. */
    public Builder setVoicemailConfig(ExtensionVoicemailConfig config) {
      json.add("voicemail_config", Objects.requireNonNull(config, "config").toJson());
      return this;
    }

    /** Builds the change. */
    public IncomingCallsUpdate build() {
      return new IncomingCallsUpdate(json.deepCopy());
    }
  }
}
