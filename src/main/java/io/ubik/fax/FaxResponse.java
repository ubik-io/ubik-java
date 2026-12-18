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

package io.ubik.fax;

import com.google.gson.annotations.SerializedName;

/** One fax, sent or received. */
public final class FaxResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("direction")
  private String direction;
  @SerializedName("phone_number_id")
  private String phoneNumberId;
  @SerializedName("src")
  private String src;
  @SerializedName("dst")
  private String dst;
  @SerializedName("status")
  private String status;
  @SerializedName("failure_reason")
  private String failureReason;
  @SerializedName("pages")
  private int pages;
  @SerializedName("pages_complete")
  private int pagesComplete;
  @SerializedName("sent_by_email")
  private String sentByEmail;
  @SerializedName("sent_by_user")
  private SentByUser sentByUser;
  @SerializedName("notify_when_done")
  private boolean notifyWhenDone;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;
  @SerializedName("completion_timestamp_milli")
  private long completionTimestampMilli;

  private FaxResponse() {}

  /**
   * The fax's id.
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
   * Sent or received.
   *
   * <p>Direction.UNRECOGNIZED for a value this library doesn't know; getDirectionValue() gives it.
   */
  public Direction getDirection() {
    return Direction.fromValue(direction);
  }

  /** The direction as the API sent it. */
  public String getDirectionValue() {
    return direction;
  }

  /**
   * The id of your organization's fax number that sent or received it.
   */
  public String getPhoneNumberId() {
    return phoneNumberId;
  }

  /**
   * The number that sent it, in E.164. Empty on a received fax when the caller's number is hidden or isn't a North American number.
   */
  public String getSrc() {
    return src;
  }

  /**
   * The number it was sent to, in E.164.
   */
  public String getDst() {
    return dst;
  }

  /**
   * Where it stands.
   *
   * <p>Status.UNRECOGNIZED for a value this library doesn't know; getStatusValue() gives it.
   */
  public Status getStatus() {
    return Status.fromValue(status);
  }

  /** The status as the API sent it. */
  public String getStatusValue() {
    return status;
  }

  /**
   * Why a FAILED fax wasn't sent; UNSPECIFIED otherwise.
   *
   * <p>FailureReason.UNRECOGNIZED for a value this library doesn't know; getFailureReasonValue() gives it.
   */
  public FailureReason getFailureReason() {
    return FailureReason.fromValue(failureReason);
  }

  /** The failureReason as the API sent it. */
  public String getFailureReasonValue() {
    return failureReason;
  }

  /**
   * The fax's page count; 0 until it's known.
   */
  public int getPages() {
    return pages;
  }

  /**
   * How many pages were sent so far; 0 until it's known.
   */
  public int getPagesComplete() {
    return pagesComplete;
  }

  /**
   * The email of the person who sent it. Empty on a received fax.
   */
  public String getSentByEmail() {
    return sentByEmail;
  }

  /**
   * The person who sent it. null on a received fax, for a person who left the organization, when the token lacks login:{org_id}:rw (never with this library, which asks for it), and when the people can't be read in time: ask again later.
   */
  public SentByUser getSentByUser() {
    return sentByUser;
  }

  /**
   * Whether the person who sent it asked for an email when it is sent. They get an email when it fails either way. false on a received fax.
   */
  public boolean getNotifyWhenDone() {
    return notifyWhenDone;
  }

  /**
   * When it was sent, or when it was received, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * When it finished, in Unix milliseconds; 0 while it's in progress.
   */
  public long getCompletionTimestampMilli() {
    return completionTimestampMilli;
  }
}
