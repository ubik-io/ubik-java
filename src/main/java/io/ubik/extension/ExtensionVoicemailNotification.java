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

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import io.ubik.internal.Json;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Who is told of a new message, for
 * {@link UpdateExtensionRequest.Builder#setVoicemailNotification}. A list set
 * replaces the stored one; a list not set stays as it is.
 *
 * <pre>{@code
 * ExtensionVoicemailNotification.newBuilder()
 *     .setEmails(VoicemailNotificationEmail.of("sales@example.com", "en", true, false))
 *     .build();
 * }</pre>
 *
 * <p>The API checks the rest and answers 400: at most 72 emails, at most 100
 * phones, each a phone of your organization assigned to a user.
 */
public final class ExtensionVoicemailNotification {

  private final JsonObject json;

  private ExtensionVoicemailNotification(JsonObject json) {
    this.json = json;
  }

  /** Starts a new change: both lists stay as they are until set. */
  public static Builder newBuilder() {
    return new Builder();
  }

  JsonObject toJson() {
    return json.deepCopy();
  }

  /** Builds an {@link ExtensionVoicemailNotification}. */
  public static final class Builder {
    private final JsonObject json = new JsonObject();

    private Builder() {
      json.add("email_list", JsonNull.INSTANCE);
      json.add("phone_list", JsonNull.INSTANCE);
    }

    /** The emails that get a new message. None removes every email, as {@link #removeEmails()} does. */
    public Builder setEmails(VoicemailNotificationEmail... emails) {
      Objects.requireNonNull(emails, "emails");
      JsonArray list = new JsonArray();
      for (VoicemailNotificationEmail email : emails) {
        list.add(Json.GSON.toJsonTree(Objects.requireNonNull(email, "emails")));
      }
      json.add("email_list", list);
      return this;
    }

    /** Removes every email. */
    public Builder removeEmails() {
      return setEmails();
    }

    /** The phones told of a new message, by id. None removes every phone, as {@link #removePhones()} does. */
    public Builder setPhoneIds(String... phoneIds) {
      Objects.requireNonNull(phoneIds, "phoneIds");
      List<String> ids = new ArrayList<>();
      for (String id : phoneIds) {
        ids.add(Objects.requireNonNull(id, "phoneIds"));
      }
      json.add("phone_list", ExtensionPhoneListConfig.phones(ids));
      return this;
    }

    /** Removes every phone. */
    public Builder removePhones() {
      return setPhoneIds();
    }

    /** Builds the change. */
    public ExtensionVoicemailNotification build() {
      return new ExtensionVoicemailNotification(json.deepCopy());
    }
  }
}
