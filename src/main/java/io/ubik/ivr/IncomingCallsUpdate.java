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
 * The keys to change, for {@link UpdateIvrRequest.Builder#setIncomingCalls}. Each key set
 * replaces the stored one; a key not set stays as it is.
 *
 * <pre>{@code
 * IncomingCallsUpdate.newBuilder()
 *     .setOne(IvrTransferConfig.extension(salesId))
 *     .setNine(IvrTransferConfig.directory())
 *     .build();
 * }</pre>
 */
public final class IncomingCallsUpdate {

  private final JsonObject json;

  private IncomingCallsUpdate(JsonObject json) {
    this.json = json;
  }

  /** Starts a new change: no key set. */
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

    /** Where key 0 sends the caller. */
    public Builder setZero(IvrTransferConfig config) {
      return set("zero", config);
    }

    /** Where key 1 sends the caller. */
    public Builder setOne(IvrTransferConfig config) {
      return set("one", config);
    }

    /** Where key 2 sends the caller. */
    public Builder setTwo(IvrTransferConfig config) {
      return set("two", config);
    }

    /** Where key 3 sends the caller. */
    public Builder setThree(IvrTransferConfig config) {
      return set("three", config);
    }

    /** Where key 4 sends the caller. */
    public Builder setFour(IvrTransferConfig config) {
      return set("four", config);
    }

    /** Where key 5 sends the caller. */
    public Builder setFive(IvrTransferConfig config) {
      return set("five", config);
    }

    /** Where key 6 sends the caller. */
    public Builder setSix(IvrTransferConfig config) {
      return set("six", config);
    }

    /** Where key 7 sends the caller. */
    public Builder setSeven(IvrTransferConfig config) {
      return set("seven", config);
    }

    /** Where key 8 sends the caller. */
    public Builder setEight(IvrTransferConfig config) {
      return set("eight", config);
    }

    /** Where key 9 sends the caller. */
    public Builder setNine(IvrTransferConfig config) {
      return set("nine", config);
    }

    /** Where key * sends the caller. */
    public Builder setStar(IvrTransferConfig config) {
      return set("star", config);
    }

    /** Where key # sends the caller. */
    public Builder setPound(IvrTransferConfig config) {
      return set("pound", config);
    }

    /** Builds the change. */
    public IncomingCallsUpdate build() {
      return new IncomingCallsUpdate(json.deepCopy());
    }

    private Builder set(String key, IvrTransferConfig config) {
      json.add(key, Objects.requireNonNull(config, "config").toJson());
      return this;
    }
  }
}
