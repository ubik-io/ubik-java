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

package io.ubik.contact;

import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import java.util.Objects;

/** A contact's phone number, as read and as sent. Create one to send with {@link #of}. */
public final class PhoneNumber {

  @SerializedName("phone_number_e164")
  private String phoneNumberE164;
  @SerializedName("description")
  private String description;

  private PhoneNumber() {}

  private PhoneNumber(String phoneNumberE164, String description) {
    this.phoneNumberE164 = phoneNumberE164;
    this.description = description;
  }

  /**
   * A phone number to send.
   *
   * @param phoneNumberE164 the number in E.164 format, e.g. +15145550123
   * @param description what the number is, e.g. Cell; may be empty, at most 320 characters
   */
  public static PhoneNumber of(String phoneNumberE164, String description) {
    return new PhoneNumber(
        Objects.requireNonNull(phoneNumberE164, "phoneNumberE164"),
        Objects.requireNonNull(description, "description"));
  }

  /** The number in E.164 format, e.g. +15145550123. */
  public String getPhoneNumberE164() {
    return phoneNumberE164;
  }

  /** What the number is, e.g. Cell. May be empty. */
  public String getDescription() {
    return description;
  }

  JsonObject toJson() {
    JsonObject json = new JsonObject();
    json.addProperty("phone_number_e164", phoneNumberE164);
    json.addProperty("description", description);
    return json;
  }
}
