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

/** What happens to a call: the phones ring, then the transfer, then the mailbox. */
public final class IncomingCalls {

  @SerializedName("phone_list_config")
  private PhoneListConfig phoneListConfig;
  @SerializedName("transfer_config")
  private TransferConfig transferConfig;
  @SerializedName("voicemail_config")
  private VoicemailConfig voicemailConfig;

  private IncomingCalls() {}

  /**
   * The phones that ring first.
   */
  public PhoneListConfig getPhoneListConfig() {
    return phoneListConfig;
  }

  /**
   * Where the call goes when no phone answers.
   */
  public TransferConfig getTransferConfig() {
    return transferConfig;
  }

  /**
   * The mailbox that takes the call last.
   */
  public VoicemailConfig getVoicemailConfig() {
    return voicemailConfig;
  }
}
