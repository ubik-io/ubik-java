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
package io.ubik.user;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/**
 * A user: a person of your organization, with the login
 * account they may have.
 */
public final class GetUserResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("fullname")
  private String fullname;
  @SerializedName("language")
  private String language;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;
  @SerializedName("auth_user_email")
  private String authUserEmail;
  @SerializedName("auth_user")
  private GetUserResponseAuthUser authUser;
  @SerializedName("call_recording_enabled")
  private boolean callRecordingEnabled;
  @SerializedName("call_recording_updated_timestamp_milli")
  private long callRecordingUpdatedTimestampMilli;
  @SerializedName("billing_identity")
  private GetUserResponseBillingIdentity billingIdentity;
  @SerializedName("owner_list")
  private List<Owner> ownerList;
  @SerializedName("owner_auth_group_list")
  private List<OwnerAuthGroup> ownerAuthGroupList;

  private GetUserResponse() {}

  /**
   * The user's id.
   */
  public String getId() {
    return id;
  }

  /**
   * Your organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The user's name.
   */
  public String getFullname() {
    return fullname;
  }

  /**
   * The user's language, en or fr. Always empty in a search's answer.
   */
  public String getLanguage() {
    return language;
  }

  /**
   * When the user was added, in milliseconds since 1970-01-01 UTC.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * The email of the login account linked to the user; empty without one.
   */
  public String getAuthUserEmail() {
    return authUserEmail;
  }

  /**
   * The login account linked to the user; null when the user has none, or when
   * it isn't found.
   */
  public GetUserResponseAuthUser getAuthUser() {
    return authUser;
  }

  /**
   * True while the user has the call recording add-on. Always false in a
   * search's answer.
   */
  public boolean getCallRecordingEnabled() {
    return callRecordingEnabled;
  }

  /**
   * When the call recording add-on was last added or removed, in milliseconds
   * since 1970-01-01 UTC; 0 until it is first added. Always 0 in a search's
   * answer.
   */
  public long getCallRecordingUpdatedTimestampMilli() {
    return callRecordingUpdatedTimestampMilli;
  }

  /**
   * The billing identity the user's costs go to; null when they aren't
   * categorized.
   */
  public GetUserResponseBillingIdentity getBillingIdentity() {
    return billingIdentity;
  }

  /**
   * The people who own the user, and can edit it without being an Administrator. Empty when none.
   */
  public List<Owner> getOwnerList() {
    return ownerList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerList);
  }

  /**
   * The groups that own the user; their members can edit it without being an Administrator. Empty when none.
   */
  public List<OwnerAuthGroup> getOwnerAuthGroupList() {
    return ownerAuthGroupList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerAuthGroupList);
  }
}
