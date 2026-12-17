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

/** The holidays of a phone number. */
public final class PublicHolidays {

  @SerializedName("holiday_list")
  private List<PublicHoliday> holidayList;

  private PublicHolidays() {}

  /**
   * The holidays.
   */
  public List<PublicHoliday> getHolidayList() {
    return holidayList == null ? Collections.emptyList() : Collections.unmodifiableList(holidayList);
  }
}
