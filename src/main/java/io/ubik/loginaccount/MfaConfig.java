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
package io.ubik.loginaccount;

import com.google.gson.annotations.SerializedName;

/** A sign-in factor of a login account. */
public final class MfaConfig {

  @SerializedName("id")
  private String id;
  @SerializedName("method")
  private String method;
  @SerializedName("passkey_aaguid")
  private String passkeyAaguid;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;
  @SerializedName("last_activity_timestamp_milli")
  private long lastActivityTimestampMilli;

  private MfaConfig() {}

  /**
   * The factor's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The factor: a code by email, an authenticator app, or a passkey.
   *
   * <p>MfaMethod.UNRECOGNIZED for a value this library doesn't know; getMethodValue() gives it.
   */
  public MfaMethod getMethod() {
    return MfaMethod.fromValue(method);
  }

  /** The method as the API sent it. */
  public String getMethodValue() {
    return method;
  }

  /**
   * For a passkey, the AAGUID of its authenticator model; "" otherwise.
   */
  public String getPasskeyAaguid() {
    return passkeyAaguid;
  }

  /**
   * When the factor was added, in Unix milliseconds. For EMAIL, when the login account was created.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * For a passkey, when it was last used (when it was added, if never used), in Unix milliseconds; 0 for EMAIL and TOTP.
   */
  public long getLastActivityTimestampMilli() {
    return lastActivityTimestampMilli;
  }
}
