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
package io.ubik.internal;

/** Text as the services read it. Internal: not part of this library's API. */
public final class Text {

  private Text() {}

  /** Whether nothing is left after Go's strings.TrimSpace (the trim some services apply). */
  public static boolean isBlank(String text) {
    for (int i = 0; i < text.length(); i++) {
      if (!isSpace(text.charAt(i))) {
        return false;
      }
    }
    return true;
  }

  /**
   * Whether nothing is left after the services' NormalizeText: control characters removed (Go's
   * unicode.IsControl), then Go's strings.TrimSpace.
   */
  public static boolean isEmptyNormalized(String text) {
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (!isControl(c) && !isSpace(c)) {
        return false;
      }
    }
    return true;
  }

  /** Go's unicode.IsSpace. */
  static boolean isSpace(char c) {
    return c == '\t' || c == '\n' || c == '\u000B' || c == '\f' || c == '\r' || c == '\u0085'
        || Character.isSpaceChar(c);
  }

  /** Go's unicode.IsControl: C0, DEL and C1. */
  static boolean isControl(char c) {
    return c <= '\u001F' || (c >= '\u007F' && c <= '\u009F');
  }
}
