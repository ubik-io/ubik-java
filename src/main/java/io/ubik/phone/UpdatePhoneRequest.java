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
package io.ubik.phone;

import com.google.gson.JsonNull;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.ubik.internal.Json;
import io.ubik.org.Address;
import java.util.Objects;

/**
 * The settings of a phone to change with {@link Phones#update}. Only the
 * settings set are sent: every other one stays as it is, and one sent replaces
 * the stored one as a whole.
 *
 * <pre>{@code
 * UpdatePhoneRequest.newBuilder()
 *     .setDescription("Front desk")
 *     .setUserId(userId)
 *     .setExternalCallerId(ApiCallerId.of("UBIK", "+15145550123"))
 *     .build();
 * }</pre>
 *
 * <p>Giving the phone another user, or removing its user, turns call
 * recording off, unless the same request sets the call recording settings.
 */
public final class UpdatePhoneRequest {

  /** The id of the default music on hold, for {@link Builder#setMusicOnHoldId}. */
  public static final String DEFAULT_MUSIC_ON_HOLD_ID = "default";

  private final JsonObject update;

  private UpdatePhoneRequest(JsonObject update) {
    this.update = update;
  }

  /** Starts a new change: nothing set. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject json = update.deepCopy();
    json.addProperty("org_id", orgId);
    return json.toString();
  }

  private static JsonObject value(String value) {
    JsonObject json = new JsonObject();
    json.addProperty("value", value);
    return json;
  }

  private static JsonObject value(Object value) {
    JsonObject json = new JsonObject();
    json.add("value", Json.GSON.toJsonTree(value));
    return json;
  }

  /** Builds an {@link UpdatePhoneRequest}. */
  public static final class Builder {
    private final JsonObject update = new JsonObject();

    private Builder() {}

    /**
     * The new description. The API removes control characters, then spaces at
     * both ends, and refuses an empty description or one longer than 320
     * characters.
     */
    public Builder setDescription(String description) {
      update.add("description", value(Objects.requireNonNull(description, "description")));
      return this;
    }

    /** The music on hold held callers hear: one of your organization's, or {@link #DEFAULT_MUSIC_ON_HOLD_ID}. */
    public Builder setMusicOnHoldId(String musicOnHoldId) {
      update.add("music_on_hold_id", value(Objects.requireNonNull(musicOnHoldId, "musicOnHoldId")));
      return this;
    }

    /**
     * The phone's user: one of your organization's users. "" leaves the phone
     * without a user, as {@link #removeUser()} does.
     */
    public Builder setUserId(String userId) {
      update.add("user_id", value(Objects.requireNonNull(userId, "userId")));
      return this;
    }

    /** Leaves the phone without a user. */
    public Builder removeUser() {
      return setUserId("");
    }

    /**
     * The caller ID the phone shows to your organization's phones. Its number
     * is one of your extensions (9 characters or fewer) or phone numbers (in
     * E.164).
     */
    public Builder setInternalCallerId(ApiCallerId callerId) {
      update.add("internal_caller_id", value((Object) Objects.requireNonNull(callerId, "callerId")));
      return this;
    }

    /** The caller ID the phone shows outside your organization. Its number is one of your phone numbers, in E.164. */
    public Builder setExternalCallerId(ApiCallerId callerId) {
      update.add("external_caller_id", value((Object) Objects.requireNonNull(callerId, "callerId")));
      return this;
    }

    /**
     * The phone's address, used to locate a 9-1-1 call from it, in Canada or
     * the United States. The emergency call centre checks it before it is
     * saved: the API answers 400 with its reason when it refuses it, and 503
     * when it can't be reached.
     */
    public Builder setAddress(Address address) {
      update.add("address", value((Object) Objects.requireNonNull(address, "address")));
      return this;
    }

    /** Removes the phone's address. */
    public Builder removeAddress() {
      JsonObject json = new JsonObject();
      json.add("value", JsonNull.INSTANCE);
      update.add("address", json);
      return this;
    }

    /** Whether the phone's calls are recorded. Turning recording on needs the phone's user to have the call recording add-on. */
    public Builder setCallRecordingSettings(CallRecordingSettings settings) {
      update.add("call_recording_settings", value((Object) Objects.requireNonNull(settings, "settings")));
      return this;
    }

    /**
     * What the person called hears when the recording of one of the phone's
     * outgoing calls starts. An audio file the phone no longer uses is deleted.
     */
    public Builder setAnnouncementSettings(AnnouncementSettings settings) {
      update.add("announcement_settings", value((Object) Objects.requireNonNull(settings, "settings")));
      return this;
    }

    /**
     * The people who own the phone, by email: login accounts of your organization that
     * may change it without the right "Phones: Read / Write". At most 1024. They replace
     * the ones it has; none removes them all.
     */
    public Builder setOwnerEmails(String... emails) {
      update.add("owner_email_list", list(emails, "emails"));
      return this;
    }

    /**
     * The groups that own the phone, by id ({@code client.groups()}): their
     * members may change it without the right "Phones: Read / Write". At most 100. They
     * replace the ones it has; none removes them all.
     */
    public Builder setOwnerAuthGroupIds(String... groupIds) {
      update.add("owner_auth_group_id_list", list(groupIds, "groupIds"));
      return this;
    }

    /** Builds the change. */
    public UpdatePhoneRequest build() {
      return new UpdatePhoneRequest(update.deepCopy());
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
