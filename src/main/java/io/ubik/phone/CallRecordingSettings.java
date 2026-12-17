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

import com.google.gson.annotations.SerializedName;

/** Whether a phone's calls are recorded automatically. Create one with {@link #of(boolean, boolean)}. */
public final class CallRecordingSettings {

  @SerializedName("incoming_calls_enabled")
  private boolean incomingCallsEnabled;
  @SerializedName("outgoing_calls_enabled")
  private boolean outgoingCallsEnabled;

  private CallRecordingSettings() {}

  /**
   * The settings. Turning recording on needs the phone's user to have the
   * call recording add-on: the API answers 409 otherwise.
   */
  public static CallRecordingSettings of(boolean incomingCallsEnabled, boolean outgoingCallsEnabled) {
    CallRecordingSettings settings = new CallRecordingSettings();
    settings.incomingCallsEnabled = incomingCallsEnabled;
    settings.outgoingCallsEnabled = outgoingCallsEnabled;
    return settings;
  }

  /**
   * true to record the phone's incoming calls.
   */
  public boolean getIncomingCallsEnabled() {
    return incomingCallsEnabled;
  }

  /**
   * true to record the phone's outgoing calls.
   */
  public boolean getOutgoingCallsEnabled() {
    return outgoingCallsEnabled;
  }
}
