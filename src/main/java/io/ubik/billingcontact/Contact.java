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
package io.ubik.billingcontact;

import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import java.util.Objects;

/**
 * A billing contact: an email address that receives your organization's billing emails, and the
 * language they are written in. As read, and as sent: create one to send with {@link #of}.
 */
public final class Contact {

  @SerializedName("email")
  private String email;
  @SerializedName("language")
  private String language;

  private Contact() {}

  private Contact(String email, String language) {
    this.email = email;
    this.language = language;
  }

  /**
   * A billing contact to send.
   *
   * @param email the email address, at most 254 bytes in UTF-8 (254 characters without accents);
   *     UBIK saves it trimmed and in lowercase
   * @param language the language of its billing emails, FR or EN
   * @throws NullPointerException for a null email or language
   * @throws IllegalArgumentException for UNRECOGNIZED
   */
  public static Contact of(String email, Language language) {
    Objects.requireNonNull(email, "email");
    Objects.requireNonNull(language, "language");
    if (language == Language.UNRECOGNIZED) {
      throw new IllegalArgumentException("language must be FR or EN");
    }
    return new Contact(email, language.getValue());
  }

  /** The email address; answers give it trimmed and in lowercase. */
  public String getEmail() {
    return email;
  }

  /**
   * The language of its billing emails.
   *
   * <p>Language.UNRECOGNIZED for a value this library doesn't know; getLanguageValue() gives it.
   */
  public Language getLanguage() {
    return Language.fromValue(language);
  }

  /** The language as the API sent it. */
  public String getLanguageValue() {
    return language;
  }

  JsonObject toJson() {
    JsonObject json = new JsonObject();
    json.addProperty("email", email);
    json.addProperty("language", language);
    return json;
  }
}
