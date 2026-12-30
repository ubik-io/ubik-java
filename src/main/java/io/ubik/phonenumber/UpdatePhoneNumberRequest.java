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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.ubik.internal.Json;
import io.ubik.org.Address;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The parts of a phone number to change with {@link PhoneNumbers#update}.
 * Only the parts set are sent: every other part stays as it is.
 *
 * <pre>{@code
 * UpdatePhoneNumberRequest.newBuilder()
 *     .setDescription("Main line")
 *     .setIncomingCallsOpen(IncomingCallsUpdate.extension(extensionId))
 *     .setIncomingCallsClosed(IncomingCallsUpdate.ivr(ivrId))
 *     .build();
 * }</pre>
 */
public final class UpdatePhoneNumberRequest {

  /** The most fax recipients the API takes. */
  public static final int MAX_FAX_NOTIFICATION_EMAILS = 10;

  private final JsonObject update;

  private UpdatePhoneNumberRequest(JsonObject update) {
    this.update = update;
  }

  /** Starts a new change: nothing set. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject json = new JsonObject();
    json.addProperty("org_id", orgId);
    json.add("update", update.deepCopy());
    return json.toString();
  }

  static JsonObject value(String value) {
    JsonObject json = new JsonObject();
    json.addProperty("value", value);
    return json;
  }

  /** Builds an {@link UpdatePhoneNumberRequest}. */
  public static final class Builder {
    private final JsonObject update = new JsonObject();
    private final JsonObject generalSettings = new JsonObject();

    private Builder() {}

    /**
     * The new description. The API removes control characters, then spaces at
     * both ends, and refuses an empty description: it can be replaced, never
     * cleared.
     */
    public Builder setDescription(String description) {
      update.add("description", value(Objects.requireNonNull(description, "description")));
      return this;
    }

    /** Where a call goes during business hours. */
    public Builder setIncomingCallsOpen(IncomingCallsUpdate incomingCalls) {
      update.add("incoming_calls_open", Objects.requireNonNull(incomingCalls, "incomingCalls").toJson());
      return this;
    }

    /** Where a call goes outside business hours. */
    public Builder setIncomingCallsClosed(IncomingCallsUpdate incomingCalls) {
      update.add("incoming_calls_closed", Objects.requireNonNull(incomingCalls, "incomingCalls").toJson());
      return this;
    }

    /** The business hours: the days set are replaced, the others stay. */
    public Builder setBusinessHours(ScheduleUpdate businessHours) {
      update.add("business_hours", Objects.requireNonNull(businessHours, "businessHours").toJson());
      return this;
    }

    /** The holidays, replacing the whole list. See {@link Holiday} for what the API checks. */
    public Builder setHolidays(List<Holiday> holidays) {
      Objects.requireNonNull(holidays, "holidays");
      JsonArray list = new JsonArray();
      for (Holiday holiday : holidays) {
        list.add(Objects.requireNonNull(holiday, "holidays").toJson());
      }
      JsonObject value = new JsonObject();
      value.add("value", list);
      JsonObject json = new JsonObject();
      json.add("holiday_list", value);
      update.add("holidays", json);
      return this;
    }

    /** Removes every holiday. */
    public Builder removeHolidays() {
      return setHolidays(Collections.emptyList());
    }

    /** The time zone of the business hours, an IANA name (America/Montreal). */
    public Builder setTimezone(String timezone) {
      generalSettings.add("timezone", value(Objects.requireNonNull(timezone, "timezone")));
      update.add("general_settings", generalSettings);
      return this;
    }

    /** The number's language, en or fr. */
    public Builder setLanguage(String language) {
      generalSettings.add("language", value(Objects.requireNonNull(language, "language")));
      update.add("general_settings", generalSettings);
      return this;
    }

    /**
     * The people who own the phone number, by email: login accounts of your organization that
     * may change it without the right "Phone numbers: Read / Write". At most 1024. They replace
     * the ones it has; none removes them all.
     */
    public Builder setOwnerEmails(String... emails) {
      generalSettings.add("owner_email_list", list(emails, "emails"));
      update.add("general_settings", generalSettings);
      return this;
    }

    /**
     * The groups that own the phone number, by id ({@code client.groups()}): their
     * members may change it without the right "Phone numbers: Read / Write". At most 100. They
     * replace the ones it has; none removes them all.
     */
    public Builder setOwnerAuthGroupIds(String... groupIds) {
      generalSettings.add("owner_auth_group_id_list", list(groupIds, "groupIds"));
      update.add("general_settings", generalSettings);
      return this;
    }

    /**
     * The new emergency address, in Canada. The API checks it with the
     * emergency service provider, even when unchanged, and registers a
     * changed one for 9-1-1 calls. It can be replaced, never cleared. Check it
     * first with {@link PhoneNumbers#checkEmergencyAddress} to get the
     * provider's suggestion.
     */
    public Builder setEmergencyAddress(Address emergencyAddress) {
      update.add(
          "emergency_address",
          Json.GSON.toJsonTree(Objects.requireNonNull(emergencyAddress, "emergencyAddress")));
      return this;
    }

    /**
     * Who gets an email when a fax arrives, replacing the whole list; a FAX
     * number only (the API refuses a non-empty list on a VOICE number). The
     * API trims and lowercases the emails, and refuses an invalid email or
     * language, or the same email twice.
     *
     * @throws IllegalArgumentException with more than {@value #MAX_FAX_NOTIFICATION_EMAILS}
     */
    public Builder setFaxNotificationEmails(FaxNotificationEmail... emails) {
      Objects.requireNonNull(emails, "emails");
      if (emails.length > MAX_FAX_NOTIFICATION_EMAILS) {
        throw new IllegalArgumentException(
            "at most " + MAX_FAX_NOTIFICATION_EMAILS + " fax notification emails");
      }
      List<FaxNotificationEmail> list = new ArrayList<>();
      for (FaxNotificationEmail email : emails) {
        list.add(Objects.requireNonNull(email, "emails"));
      }
      JsonObject notification = new JsonObject();
      notification.add("email_list", Json.GSON.toJsonTree(list));
      JsonObject json = new JsonObject();
      json.add("notification", notification);
      update.add("fax_settings", json);
      return this;
    }

    /** Removes every fax recipient. */
    public Builder removeFaxNotificationEmails() {
      return setFaxNotificationEmails();
    }

    /** Builds the change. */
    public UpdatePhoneNumberRequest build() {
      return new UpdatePhoneNumberRequest(update.deepCopy());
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
