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

package io.ubik.invoice;

import com.google.gson.annotations.SerializedName;

/** An invoice as a web page. */
public final class DocumentResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("lang")
  private String lang;
  @SerializedName("html")
  private String html;

  private DocumentResponse() {}

  /**
   * The invoice's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The page's language.
   *
   * <p>Language.UNRECOGNIZED for a value this library doesn't know; getLangValue() gives it.
   */
  public Language getLang() {
    return Language.fromValue(lang);
  }

  /** The lang as the API sent it. */
  public String getLangValue() {
    return lang;
  }

  /**
   * The page, a complete HTML document with its fonts and styles inside (no outside file). Dates on it are in UTC.
   */
  public String getHtml() {
    return html;
  }
}
