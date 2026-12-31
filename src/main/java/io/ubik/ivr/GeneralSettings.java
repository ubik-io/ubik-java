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

package io.ubik.ivr;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** The general settings and the owners of a virtual receptionist. */
public final class GeneralSettings {

  @SerializedName("allow_extension_dialing")
  private boolean allowExtensionDialing;
  @SerializedName("owner_list")
  private List<Owner> ownerList;
  @SerializedName("owner_auth_group_list")
  private List<OwnerAuthGroup> ownerAuthGroupList;

  private GeneralSettings() {}

  /**
   * true lets the caller dial an extension's number instead of pressing a key.
   */
  public boolean getAllowExtensionDialing() {
    return allowExtensionDialing;
  }

  /**
   * The people who own the virtual receptionist: they may change it without the right "Virtual receptionists: Read / Write". Empty when none.
   */
  public List<Owner> getOwnerList() {
    return ownerList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerList);
  }

  /**
   * The groups that own the virtual receptionist: their members may change it without the right "Virtual receptionists: Read / Write". Empty when none.
   */
  public List<OwnerAuthGroup> getOwnerAuthGroupList() {
    return ownerAuthGroupList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerAuthGroupList);
  }
}
