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
import java.util.Collections;
import java.util.List;

/** The time zone, the language and the owners of a phone number. */
public final class GeneralSettings {

  @SerializedName("timezone")
  private String timezone;
  @SerializedName("language")
  private String language;
  @SerializedName("owner_list")
  private List<Owner> ownerList;
  @SerializedName("owner_auth_group_list")
  private List<OwnerAuthGroup> ownerAuthGroupList;

  private GeneralSettings() {}

  /**
   * The time zone of the business hours, an IANA name (America/Montreal).
   */
  public String getTimezone() {
    return timezone;
  }

  /**
   * The number's language, en or fr.
   */
  public String getLanguage() {
    return language;
  }

  /**
   * The people who own the phone number: they may change it without the right "Phone numbers: Read / Write". Empty when none.
   */
  public List<Owner> getOwnerList() {
    return ownerList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerList);
  }

  /**
   * The groups that own the phone number: their members may change it without the right "Phone numbers: Read / Write". Empty when none.
   */
  public List<OwnerAuthGroup> getOwnerAuthGroupList() {
    return ownerAuthGroupList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerAuthGroupList);
  }
}
