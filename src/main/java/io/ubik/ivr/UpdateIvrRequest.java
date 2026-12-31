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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Objects;

/**
 * The settings to change on a virtual receptionist, for {@link Ivr#update}. Only the settings
 * set are sent; every other one stays as it is.
 *
 * <pre>{@code
 * UpdateIvrRequest.newBuilder()
 *     .setIncomingCalls(IncomingCallsUpdate.newBuilder()
 *         .setOne(IvrTransferConfig.extension(salesId))
 *         .build())
 *     .setWaitNbSeconds(5)
 *     .setOnAudioComplete(IvrTransferConfig.hangup())
 *     .build();
 * }</pre>
 *
 * <p>The API checks the values and answers 400 with the reason: an empty description, a
 * greeting that isn't a converted audio file of your organization, a wait outside 0 to 5, a play
 * count outside 1 to 5, a destination that isn't in your organization, or a key that sends the
 * caller to this virtual receptionist itself.
 */
public final class UpdateIvrRequest {

  private final JsonObject update;

  private UpdateIvrRequest(JsonObject update) {
    this.update = update;
  }

  /** Starts a new update: nothing set. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    body.add("update", update.deepCopy());
    return body.toString();
  }

  static Language requireKnown(Language language) {
    Objects.requireNonNull(language, "language");
    if (language == Language.UNRECOGNIZED) {
      throw new IllegalArgumentException("language must be a known language, not UNRECOGNIZED");
    }
    return language;
  }

  private static JsonObject value(String value) {
    JsonObject json = new JsonObject();
    json.addProperty("value", value);
    return json;
  }

  private static JsonObject value(long value) {
    JsonObject json = new JsonObject();
    json.addProperty("value", value);
    return json;
  }

  private static JsonObject value(boolean value) {
    JsonObject json = new JsonObject();
    json.addProperty("value", value);
    return json;
  }

  /** Builds an {@link UpdateIvrRequest}. */
  public static final class Builder {
    private final JsonObject update = new JsonObject();

    private Builder() {}

    /**
     * The new description, shown as its name. The API removes control characters and spaces at
     * both ends, and refuses an empty one.
     */
    public Builder setDescription(String description) {
      update.add("description", value(Objects.requireNonNull(description, "description")));
      return this;
    }

    /**
     * The new greeting, a converted audio file of your organization. The greeting it replaces is
     * deleted.
     */
    public Builder setAudioFileId(String audioFileId) {
      update.add("audio_file_id", value(Objects.requireNonNull(audioFileId, "audioFileId")));
      return this;
    }

    /**
     * The new language of the messages the caller hears from it.
     *
     * @throws IllegalArgumentException when language is {@link Language#UNRECOGNIZED}
     */
    public Builder setLanguage(Language language) {
      update.add("language", value(requireKnown(language).getValue()));
      return this;
    }

    /** The keys to change: each key set replaces the stored one, the others stay. */
    public Builder setIncomingCalls(IncomingCallsUpdate incomingCalls) {
      update.add("incoming_calls", Objects.requireNonNull(incomingCalls, "incomingCalls").toJson());
      return this;
    }

    /** true lets the caller dial an extension's number instead of pressing a key. */
    public Builder setAllowExtensionDialing(boolean allowExtensionDialing) {
      group("general_settings").add("allow_extension_dialing", value(allowExtensionDialing));
      return this;
    }

    /**
     * The people who own the virtual receptionist, by email: login accounts of your organization that
     * may change it without the right "Virtual receptionists: Read / Write". At most 1024. They replace
     * the ones it has; none removes them all.
     */
    public Builder setOwnerEmails(String... emails) {
      group("general_settings").add("owner_email_list", list(emails, "emails"));
      return this;
    }

    /**
     * The groups that own the virtual receptionist, by id ({@code client.groups()}): their
     * members may change it without the right "Virtual receptionists: Read / Write". At most 100. They
     * replace the ones it has; none removes them all.
     */
    public Builder setOwnerAuthGroupIds(String... groupIds) {
      group("general_settings").add("owner_auth_group_id_list", list(groupIds, "groupIds"));
      return this;
    }

    /** How long to wait for a key once the greeting has played, in seconds, from 0 to 5. */
    public Builder setWaitNbSeconds(long waitNbSeconds) {
      group("after_audio_file_settings").add("wait_nb_seconds", value(waitNbSeconds));
      return this;
    }

    /** How many times the greeting plays in all, from 1 to 5. */
    public Builder setPlayAudioNbTimes(long playAudioNbTimes) {
      group("after_audio_file_settings").add("play_audio_nb_times", value(playAudioNbTimes));
      return this;
    }

    /** Where the caller goes when no key was pressed after the last play. */
    public Builder setOnAudioComplete(IvrTransferConfig onAudioComplete) {
      group("after_audio_file_settings")
          .add("on_audio_complete", Objects.requireNonNull(onAudioComplete, "onAudioComplete").toJson());
      return this;
    }

    /** Builds the update. */
    public UpdateIvrRequest build() {
      return new UpdateIvrRequest(update.deepCopy());
    }

    private JsonObject group(String name) {
      if (!update.has(name)) {
        update.add(name, new JsonObject());
      }
      return update.getAsJsonObject(name);
    }

    private static JsonObject list(String[] values, String name) {
      Objects.requireNonNull(values, name);
      JsonArray list = new JsonArray();
      for (String value : values) {
        list.add(Objects.requireNonNull(value, name));
      }
      JsonObject json = new JsonObject();
      json.add("value", list);
      return json;
    }
  }
}
