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
import io.ubik.phonenumber.FixedHoliday;
import io.ubik.phonenumber.HolidayType;

/** A period when calls go where the holiday says, whatever the business hours. */
public final class Holiday {

  @SerializedName("description")
  private String description;
  @SerializedName("type")
  private String type;
  @SerializedName("fixed_holiday")
  private FixedHoliday fixedHoliday;
  @SerializedName("transfer_config")
  private TransferConfig transferConfig;

  private Holiday() {}

  /**
   * The holiday's name.
   */
  public String getDescription() {
    return description;
  }

  /**
   * FIXED: from one moment to another, in the fixed holiday.
   *
   * <p>HolidayType.UNRECOGNIZED for a value this library doesn't know; getTypeValue() gives it.
   */
  public HolidayType getType() {
    return HolidayType.fromValue(type);
  }

  /** The type as the API sent it. */
  public String getTypeValue() {
    return type;
  }

  /**
   * The period, for FIXED.
   */
  public FixedHoliday getFixedHoliday() {
    return fixedHoliday;
  }

  /**
   * Where calls go during the holiday.
   */
  public TransferConfig getTransferConfig() {
    return transferConfig;
  }
}
