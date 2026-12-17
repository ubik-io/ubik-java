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

/** Where an address checked by {@link PhoneNumbers#checkEmergencyAddress} is. */
public enum Jurisdiction {
  /**
   * Where a device of a Canadian subscriber is, in Canada or the United
   * States. Not for a phone number's emergency address, which must be in
   * Canada: leave the jurisdiction out for that.
   */
  CA("CA");

  private final String value;

  Jurisdiction(String value) {
    this.value = value;
  }

  /** The value on the wire. */
  public String getValue() {
    return value;
  }
}
