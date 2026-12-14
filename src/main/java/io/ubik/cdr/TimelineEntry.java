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

package io.ubik.cdr;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * One step of the call.
 */
public final class TimelineEntry {

  @SerializedName("id")
  private String id;
  @SerializedName("parent_id")
  private String parentId;
  @SerializedName("type")
  private String type;
  @SerializedName("start_timestamp_milli")
  private long startTimestampMilli;
  @SerializedName("end_timestamp_milli")
  private long endTimestampMilli;
  @SerializedName("outcome")
  private String outcome;
  @SerializedName("resource")
  private TimelineResource resource;
  @SerializedName("members")
  private List<TimelineResource> members;
  @SerializedName("attributes")
  private Map<String, Object> attributes;

  private TimelineEntry() {}

  /**
   * The step's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The step this one is part of; "" for the first step.
   */
  public String getParentId() {
    return parentId;
  }

  /**
   * What the step is. Other values can appear.
   * <ul>
   *   <li>INIT: the call starts.
   *   <li>FROM_SIP_PHONE: from one of your phones.
   *   <li>FROM_SIP_PSTN: from an outside number.
   *   <li>ROUTE_EXTENSION: routed to an extension.
   *   <li>ROUTE_PSTN: routed to an outside number.
   *   <li>RING_GROUP: a group of phones rings.
   *   <li>RING_PHONE: one phone rings.
   *   <li>TO_SIP_PSTN: sent to an outside number.
   *   <li>IVR: a virtual receptionist.
   *   <li>VOICEMAIL: the voicemail.
   *   <li>ANNOUNCEMENT: an announcement is played.
   *   <li>RECORDING_START: a recording starts.
   *   <li>RECORDING_STOP: a recording stops.
   *   <li>HOLD: the caller or the person called put the call on hold; attributes.held_by says who:
   *       CALLER or CALLEE (other values can appear). Calls from before October 1, 2026 have no HOLD
   *       steps.
   * </ul>
   */
  public String getType() {
    return type;
  }

  /**
   * When the step started, in Unix milliseconds.
   */
  public long getStartTimestampMilli() {
    return startTimestampMilli;
  }

  /**
   * When the step ended, in Unix milliseconds; 0 when the step has no end.
   */
  public long getEndTimestampMilli() {
    return endTimestampMilli;
  }

  /**
   * How the step ended; "" when it has no outcome. Other values can appear.
   * <ul>
   *   <li>ANSWERED: the step answered the call.
   *   <li>RETRIEVED: a HOLD step: the call was taken off hold.
   *   <li>NOT_RETRIEVED: a HOLD step: never taken off hold: the call ended while on hold.
   *   <li>TRANSFERRED: a HOLD step: the holder started a transfer while the call was on hold; the
   *       step ends at the transfer request.
   * </ul>
   */
  public String getOutcome() {
    return outcome;
  }

  /**
   * The resource the step acted on; null when it acted on none.
   */
  public TimelineResource getResource() {
    return resource;
  }

  /**
   * A ring group's phones, all of them, whether they rang or not; on a RECORDING_START or
   * RECORDING_STOP step, the recorded phones. Empty when the step has none.
   */
  public List<TimelineResource> getMembers() {
    return members == null ? Collections.emptyList() : Collections.unmodifiableList(members);
  }

  /**
   * Facts about the step, such as the caller ID shown or the keys
   * <p>pressed. They depend on the step type; new ones can appear.
   * <p>As JSON values: String, Long or Double, Boolean, List, Map. Empty when absent.
   */
  public Map<String, Object> getAttributes() {
    return attributes == null ? Collections.emptyMap() : Collections.unmodifiableMap(attributes);
  }
}
