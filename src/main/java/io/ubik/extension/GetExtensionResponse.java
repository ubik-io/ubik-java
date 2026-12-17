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

import com.google.gson.annotations.SerializedName;
import io.ubik.phonenumber.Schedule;

/** An extension of your organization. */
public final class GetExtensionResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("number")
  private long number;
  @SerializedName("description")
  private String description;
  @SerializedName("incoming_calls_open")
  private IncomingCalls incomingCallsOpen;
  @SerializedName("incoming_calls_closed")
  private IncomingCalls incomingCallsClosed;
  @SerializedName("business_hours")
  private Schedule businessHours;
  @SerializedName("holidays")
  private Holidays holidays;
  @SerializedName("voicemail_settings")
  private VoicemailSettings voicemailSettings;
  @SerializedName("general_settings")
  private GeneralSettings generalSettings;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;
  @SerializedName("announcement_settings")
  private AnnouncementSettings announcementSettings;

  private GetExtensionResponse() {}

  /**
   * The extension's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The extension's number, unique in your organization.
   */
  public long getNumber() {
    return number;
  }

  /**
   * The extension's description, shown as its name.
   */
  public String getDescription() {
    return description;
  }

  /**
   * What happens to a call during business hours.
   */
  public IncomingCalls getIncomingCallsOpen() {
    return incomingCallsOpen;
  }

  /**
   * What happens to a call outside business hours. Unused, and as when the extension was added, while it is open all week.
   */
  public IncomingCalls getIncomingCallsClosed() {
    return incomingCallsClosed;
  }

  /**
   * The business hours, per weekday, in the general settings' time zone.
   */
  public Schedule getBusinessHours() {
    return businessHours;
  }

  /**
   * The holidays.
   */
  public Holidays getHolidays() {
    return holidays;
  }

  /**
   * The mailbox.
   */
  public VoicemailSettings getVoicemailSettings() {
    return voicemailSettings;
  }

  /**
   * The time zone, the owners and whether only your organization can call the extension.
   */
  public GeneralSettings getGeneralSettings() {
    return generalSettings;
  }

  /**
   * When the extension was added, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * The announcement played to every call before the phones ring.
   */
  public AnnouncementSettings getAnnouncementSettings() {
    return announcementSettings;
  }
}
