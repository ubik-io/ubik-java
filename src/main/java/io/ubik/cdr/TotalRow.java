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

/**
 * The incoming calls that started in one half-hour. Each call is in exactly one of answered_count,
 * answered_by_other_count, voicemail_count, caller_hangup_count and other_unanswered_count. Each
 * missed call (voicemail_count, caller_hangup_count and other_unanswered_count) is in exactly one
 * of callback_reached_count, callback_unreached_count, caller_called_again_count,
 * not_called_back_count and hidden_number_count. A missed call is called back when anyone in your
 * organization calls the caller's number within 7 days after it. With a phone number, an extension
 * or a user, the missed calls are its own, and the callbacks can come from anyone in your
 * organization. A missed call less than 7 days old can still be called back: read the totals again
 * later.
 */
public final class TotalRow {

  @SerializedName("start_timestamp_milli")
  private long startTimestampMilli;
  @SerializedName("call_count")
  private int callCount;
  @SerializedName("answered_count")
  private int answeredCount;
  @SerializedName("voicemail_count")
  private int voicemailCount;
  @SerializedName("caller_hangup_count")
  private int callerHangupCount;
  @SerializedName("answered_by_other_count")
  private int answeredByOtherCount;
  @SerializedName("other_unanswered_count")
  private int otherUnansweredCount;
  @SerializedName("wait_duration_milli")
  private long waitDurationMilli;
  @SerializedName("wait_count_list")
  private List<Integer> waitCountList;
  @SerializedName("hold_call_count")
  private int holdCallCount;
  @SerializedName("hold_duration_milli")
  private long holdDurationMilli;
  @SerializedName("hold_hangup_count")
  private int holdHangupCount;
  @SerializedName("hold_hangup_wait_count_list")
  private List<Integer> holdHangupWaitCountList;
  @SerializedName("callback_reached_count")
  private int callbackReachedCount;
  @SerializedName("callback_unreached_count")
  private int callbackUnreachedCount;
  @SerializedName("caller_called_again_count")
  private int callerCalledAgainCount;
  @SerializedName("not_called_back_count")
  private int notCalledBackCount;
  @SerializedName("hidden_number_count")
  private int hiddenNumberCount;
  @SerializedName("callback_delay_duration_milli")
  private long callbackDelayDurationMilli;
  @SerializedName("callback_delay_count_list")
  private List<Integer> callbackDelayCountList;

  private TotalRow() {}

  /**
   * The half-hour's start, in Unix milliseconds: on the hour or the half-hour, in UTC.
   */
  public long getStartTimestampMilli() {
    return startTimestampMilli;
  }

  /**
   * The incoming calls from outside numbers.
   */
  public int getCallCount() {
    return callCount;
  }

  /**
   * The calls a person answered: a phone of your organization, or the outside number an extension
   * forwards to. With an extension or a user, only its own phones and the extension's forward
   * count.
   */
  public int getAnsweredCount() {
    return answeredCount;
  }

  /**
   * The calls that went to voicemail, no person having answered.
   */
  public int getVoicemailCount() {
    return voicemailCount;
  }

  /**
   * The calls whose caller hung up before anyone answered. Calls from before October 1, 2026 don't
   * record who hung up: such a call is in other_unanswered_count.
   */
  public int getCallerHangupCount() {
    return callerHangupCount;
  }

  /**
   * With an extension or a user: the calls another phone of your organization answered (a
   * colleague). Always 0 otherwise.
   */
  public int getAnsweredByOtherCount() {
    return answeredByOtherCount;
  }

  /**
   * The other calls no person answered: ended on your organization's side, or forwarded to a number
   * of another organization on UBIK (whether a person, a voicemail or a virtual receptionist
   * answered there can't be told).
   */
  public int getOtherUnansweredCount() {
    return otherUnansweredCount;
  }

  /**
   * The answered calls' total wait, in milliseconds: from the call reaching the extension or the
   * user (the call's start otherwise) to a person answering. 0 when no call was answered.
   */
  public long getWaitDurationMilli() {
    return waitDurationMilli;
  }

  /**
   * The answered calls by wait, one count per band of wait_band_list_milli. All 0 when no call was
   * answered.
   * <p>Empty when absent.
   */
  public List<Integer> getWaitCountList() {
    return waitCountList == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(waitCountList);
  }

  /**
   * The calls your organization's phones put on hold at least once (with an extension or a user:
   * its own phones). Calls from before October 1, 2026 don't record holds: for them,
   * hold_call_count, hold_duration_milli and hold_hangup_count are 0 and
   * hold_hangup_wait_count_list has only zeros.
   */
  public int getHoldCallCount() {
    return holdCallCount;
  }

  /**
   * Those calls' total time on hold, in milliseconds. 0 when no call was put on hold.
   */
  public long getHoldDurationMilli() {
    return holdDurationMilli;
  }

  /**
   * The calls whose caller hung up while on hold. A hold ended by a transfer doesn't count.
   */
  public int getHoldHangupCount() {
    return holdHangupCount;
  }

  /**
   * Those calls by their total time on hold, one count per band of wait_band_list_milli. All 0 when
   * there is none.
   * <p>Empty when absent.
   */
  public List<Integer> getHoldHangupWaitCountList() {
    return holdHangupWaitCountList == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(holdHangupWaitCountList);
  }

  /**
   * The missed calls called back where at least one callback within 7 days was answered (a
   * voicemail included).
   */
  public int getCallbackReachedCount() {
    return callbackReachedCount;
  }

  /**
   * The missed calls called back where no callback within 7 days was answered.
   */
  public int getCallbackUnreachedCount() {
    return callbackUnreachedCount;
  }

  /**
   * The missed calls whose caller called again within 7 days and reached a person before any
   * callback.
   */
  public int getCallerCalledAgainCount() {
    return callerCalledAgainCount;
  }

  /**
   * The missed calls not called back within 7 days, their caller not having reached a person by
   * calling again first.
   */
  public int getNotCalledBackCount() {
    return notCalledBackCount;
  }

  /**
   * The missed calls whose caller's number is hidden or isn't a full international number (+ then
   * digits): they can't be called back.
   */
  public int getHiddenNumberCount() {
    return hiddenNumberCount;
  }

  /**
   * The total delay from each called-back missed call (callback_reached_count and
   * callback_unreached_count) to its first callback, in milliseconds, from start to start. 0 when
   * none was called back.
   */
  public long getCallbackDelayDurationMilli() {
    return callbackDelayDurationMilli;
  }

  /**
   * Those called-back missed calls by delay to their first callback, one count per band of
   * callback_delay_band_list_milli. All 0 when none was called back.
   * <p>Empty when absent.
   */
  public List<Integer> getCallbackDelayCountList() {
    return callbackDelayCountList == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(callbackDelayCountList);
  }
}
