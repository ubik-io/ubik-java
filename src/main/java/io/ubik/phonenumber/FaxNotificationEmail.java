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

package io.ubik.phonenumber;

import com.google.gson.annotations.SerializedName;
import java.util.Objects;

/** One recipient of the email sent when a fax arrives. Create one with {@link #of(String, String)}. */
public final class FaxNotificationEmail {

  @SerializedName("email")
  private String email;
  @SerializedName("language")
  private String language;

  private FaxNotificationEmail() {}

  /**
   * A recipient. The API trims and lowercases the email, and refuses an invalid email or a language
   * other than en or fr.
   *
   * @param email the email address
   * @param language the email's language, en or fr
   */
  public static FaxNotificationEmail of(String email, String language) {
    FaxNotificationEmail recipient = new FaxNotificationEmail();
    recipient.email = Objects.requireNonNull(email, "email");
    recipient.language = Objects.requireNonNull(language, "language");
    return recipient;
  }

  /**
   * The email address.
   */
  public String getEmail() {
    return email;
  }

  /**
   * The email's language, en or fr.
   */
  public String getLanguage() {
    return language;
  }
}
