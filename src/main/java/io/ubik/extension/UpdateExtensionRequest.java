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
import com.google.gson.JsonObject;
import io.ubik.phonenumber.ScheduleUpdate;
import java.util.List;
import java.util.Objects;

/**
 * The settings of an extension to change with {@link Extensions#update}. Only
 * the settings set are sent: every other one stays as it is, and one sent
 * replaces the stored one as a whole (a list is replaced, not merged).
 *
 * <pre>{@code
 * UpdateExtensionRequest.newBuilder()
 *     .setDescription("Sales")
 *     .setIncomingCallsOpen(IncomingCallsUpdate.newBuilder()
 *         .setPhoneListConfig(ExtensionPhoneListConfig.of(25, phoneId))
 *         .build())
 *     .setOwnerEmails("julie@example.com")
 *     .build();
 * }</pre>
 *
 * <p>The API checks the values and answers 400 with its reason: for example
 * an empty description, a ring time outside 5 to 120 seconds, a password that
 * isn't a number of at least 4 digits, an owner that isn't a login account or a
 * group of your organization, or a closed side while the extension is open all week.
 */
public final class UpdateExtensionRequest {

  private final JsonObject update;

  private UpdateExtensionRequest(JsonObject update) {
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

  private static JsonObject value(String value) {
    JsonObject json = new JsonObject();
    json.addProperty("value", value);
    return json;
  }

  private static JsonObject value(boolean value) {
    JsonObject json = new JsonObject();
    json.addProperty("value", value);
    return json;
  }

  /** Builds an {@link UpdateExtensionRequest}. */
  public static final class Builder {
    private final JsonObject update = new JsonObject();

    private Builder() {}

    /** The new description, shown as its name. The API removes spaces at both ends and refuses an empty one. */
    public Builder setDescription(String description) {
      update.add("description", value(Objects.requireNonNull(description, "description")));
      return this;
    }

    /** What happens to a call during business hours. */
    public Builder setIncomingCallsOpen(IncomingCallsUpdate incomingCalls) {
      update.add("incoming_calls_open", Objects.requireNonNull(incomingCalls, "incomingCalls").toJson());
      return this;
    }

    /**
     * What happens to a call outside business hours. The API refuses it while
     * the extension is open all week.
     */
    public Builder setIncomingCallsClosed(IncomingCallsUpdate incomingCalls) {
      update.add("incoming_calls_closed", Objects.requireNonNull(incomingCalls, "incomingCalls").toJson());
      return this;
    }

    /**
     * The business hours, per weekday, in the extension's time zone. Setting
     * every day to 0:00 to 23:59 (open all week) also resets what happens
     * outside business hours.
     */
    public Builder setBusinessHours(ScheduleUpdate businessHours) {
      update.add("business_hours", Objects.requireNonNull(businessHours, "businessHours").toJson());
      return this;
    }

    /** The holidays: this list replaces the stored one. None removes every holiday, as {@link #removeHolidays()} does. */
    public Builder setHolidays(List<ExtensionHoliday> holidays) {
      Objects.requireNonNull(holidays, "holidays");
      JsonArray list = new JsonArray();
      for (ExtensionHoliday holiday : holidays) {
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
      return setHolidays(java.util.Collections.emptyList());
    }

    /** Who is told of a new message. */
    public Builder setVoicemailNotification(ExtensionVoicemailNotification notification) {
      group("voicemail_settings")
          .add("notification", Objects.requireNonNull(notification, "notification").toJson());
      return this;
    }

    /** The new mailbox password, a number of at least 4 digits. */
    public Builder setVoicemailPassword(String password) {
      group("voicemail_settings").add("password", value(Objects.requireNonNull(password, "password")));
      return this;
    }

    /** The unavailable greeting: a converted audio file of your organization. "" removes it, as {@link #removeVoicemailUnavailableFile()} does. A file replaced or removed is deleted. */
    public Builder setVoicemailUnavailableFileId(String fileId) {
      return audioFile("unavailable_file_id", fileId);
    }

    /** Removes the unavailable greeting. Its audio file is deleted. */
    public Builder removeVoicemailUnavailableFile() {
      return setVoicemailUnavailableFileId("");
    }

    /** The temporary greeting: a converted audio file of your organization. "" removes it, as {@link #removeVoicemailTemporaryFile()} does. A file replaced or removed is deleted. */
    public Builder setVoicemailTemporaryFileId(String fileId) {
      return audioFile("temporary_file_id", fileId);
    }

    /** Removes the temporary greeting. Its audio file is deleted. */
    public Builder removeVoicemailTemporaryFile() {
      return setVoicemailTemporaryFileId("");
    }

    /** The mailbox's recorded name: a converted audio file of your organization. "" removes it, as {@link #removeVoicemailNameFile()} does. A file replaced or removed is deleted. */
    public Builder setVoicemailNameFileId(String fileId) {
      return audioFile("name_file_id", fileId);
    }

    /** Removes the mailbox's recorded name. Its audio file is deleted. */
    public Builder removeVoicemailNameFile() {
      return setVoicemailNameFileId("");
    }

    /** true when only your organization's phones can call the extension. */
    public Builder setInternalExtensionOnly(boolean internalExtensionOnly) {
      group("general_settings").add("internal_extension_only", value(internalExtensionOnly));
      return this;
    }

    /**
     * The people who own it, by email: login accounts of your organization that may update the
     * extension without the right "Extensions: Read / Write". At most 1024.
     * None removes them all, as {@link #removeOwners()} does.
     */
    public Builder setOwnerEmails(String... emails) {
      group("general_settings").add("owner_email_list", list(emails, "emails"));
      return this;
    }

    /** Removes every person who owns it. The groups that own it stay: {@link #setOwnerAuthGroupIds} without any removes them. */
    public Builder removeOwners() {
      return setOwnerEmails();
    }

    /**
     * The groups that own the extension, by id ({@code client.groups()}): their
     * members may change it without the right "Extensions: Read / Write". At most 100. They
     * replace the ones it has; none removes them all.
     */
    public Builder setOwnerAuthGroupIds(String... groupIds) {
      group("general_settings").add("owner_auth_group_id_list", list(groupIds, "groupIds"));
      return this;
    }

    /** The time zone of the business hours and holidays, an IANA name (America/Montreal). */
    public Builder setTimezone(String timezone) {
      group("general_settings").add("timezone", value(Objects.requireNonNull(timezone, "timezone")));
      return this;
    }

    /**
     * The announcement played to every call before the phones ring: a
     * converted audio file of your organization. "" removes it, as
     * {@link #removeAnnouncement()} does. A file replaced or removed is
     * deleted.
     */
    public Builder setAnnouncementAudioFileId(String audioFileId) {
      group("announcement_settings")
          .add("audio_file_id", value(Objects.requireNonNull(audioFileId, "audioFileId")));
      return this;
    }

    /** Removes the announcement. Its audio file is deleted. */
    public Builder removeAnnouncement() {
      return setAnnouncementAudioFileId("");
    }

    /** true to play the announcement only when a phone about to ring records incoming calls. */
    public Builder setAnnouncementOnlyIfPhoneRecords(boolean onlyIfPhoneRecords) {
      group("announcement_settings").add("only_if_phone_records", value(onlyIfPhoneRecords));
      return this;
    }

    /** true to skip the announcement when another announcement already played during the call. */
    public Builder setAnnouncementSkipIfAnnouncementPlayed(boolean skipIfAnnouncementPlayed) {
      group("announcement_settings").add("skip_if_announcement_played", value(skipIfAnnouncementPlayed));
      return this;
    }

    /** Builds the change. */
    public UpdateExtensionRequest build() {
      return new UpdateExtensionRequest(update.deepCopy());
    }

    private Builder audioFile(String name, String fileId) {
      JsonObject settings = group("voicemail_settings");
      JsonObject files = settings.getAsJsonObject("audio_files");
      if (files == null) {
        files = new JsonObject();
        settings.add("audio_files", files);
      }
      files.add(name, value(Objects.requireNonNull(fileId, "fileId")));
      return this;
    }

    private JsonObject group(String name) {
      JsonObject group = update.getAsJsonObject(name);
      if (group == null) {
        group = new JsonObject();
        update.add(name, group);
      }
      return group;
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
