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
import java.util.Collections;
import java.util.List;

/** An extension's time zone, owners and reach. */
public final class GeneralSettings {

  @SerializedName("internal_extension_only")
  private boolean internalExtensionOnly;
  @SerializedName("owner_list")
  private List<Owner> ownerList;
  @SerializedName("owner_auth_group_list")
  private List<OwnerAuthGroup> ownerAuthGroupList;
  @SerializedName("timezone")
  private String timezone;

  private GeneralSettings() {}

  /**
   * true when only your organization's phones can call the extension.
   */
  public boolean getInternalExtensionOnly() {
    return internalExtensionOnly;
  }

  /**
   * The extension's owners: users who may update it without the right "Extensions: Read / Write".
   */
  public List<Owner> getOwnerList() {
    return ownerList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerList);
  }

  /**
   * The time zone of the business hours and holidays, an IANA name (America/Montreal).
   */
  public String getTimezone() {
    return timezone;
  }

  /**
   * The groups that own the extension: their members may change it without the right "Extensions: Read / Write". Empty when none.
   */
  public List<OwnerAuthGroup> getOwnerAuthGroupList() {
    return ownerAuthGroupList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerAuthGroupList);
  }
}
