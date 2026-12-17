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

import com.google.gson.JsonArray;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** The phone number list of a request. */
final class Phones {
  private Phones() {}

  static List<PhoneNumber> listOf(PhoneNumber first, PhoneNumber... more) {
    List<PhoneNumber> list = new ArrayList<>();
    list.add(Objects.requireNonNull(first, "phone number"));
    for (PhoneNumber number : Objects.requireNonNull(more, "phoneNumbers")) {
      list.add(Objects.requireNonNull(number, "phone number"));
    }
    return list;
  }

  static List<PhoneNumber> copyOf(List<PhoneNumber> numbers) {
    List<PhoneNumber> list = new ArrayList<>();
    for (PhoneNumber number : Objects.requireNonNull(numbers, "phoneNumbers")) {
      list.add(Objects.requireNonNull(number, "phone number"));
    }
    return list;
  }

  static JsonArray toJson(List<PhoneNumber> numbers) {
    JsonArray array = new JsonArray();
    for (PhoneNumber number : numbers) {
      array.add(number.toJson());
    }
    return array;
  }
}
