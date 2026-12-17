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

import com.google.gson.JsonObject;
import io.ubik.phonenumber.HolidayType;
import java.util.Objects;

/**
 * A holiday to set with {@link UpdateExtensionRequest.Builder#setHolidays}: a
 * period when calls go where it says, whatever the business hours. Create one
 * with {@link #fixed}.
 *
 * <p>The API checks the rest and answers 400: a description not empty once
 * control characters and spaces are removed, a start above 0, holidays that
 * don't overlap, at most 500.
 */
public final class ExtensionHoliday {

  private final String description;
  private final long startTimestampMilli;
  private final long endTimestampMilli;
  private final ExtensionTransferConfig transferConfig;

  private ExtensionHoliday(
      String description,
      long startTimestampMilli,
      long endTimestampMilli,
      ExtensionTransferConfig transferConfig) {
    this.description = description;
    this.startTimestampMilli = startTimestampMilli;
    this.endTimestampMilli = endTimestampMilli;
    this.transferConfig = transferConfig;
  }

  /**
   * A holiday from one moment to another (the API's FIXED type).
   *
   * @param description the holiday's name; the API removes spaces at both ends
   * @param startTimestampMilli the start, in Unix milliseconds
   * @param endTimestampMilli the end, in Unix milliseconds
   * @param transferConfig where calls go during the holiday
   * @throws IllegalArgumentException when the end isn't after the start
   */
  public static ExtensionHoliday fixed(
      String description,
      long startTimestampMilli,
      long endTimestampMilli,
      ExtensionTransferConfig transferConfig) {
    Objects.requireNonNull(description, "description");
    Objects.requireNonNull(transferConfig, "transferConfig");
    if (endTimestampMilli <= startTimestampMilli) {
      throw new IllegalArgumentException("the end must be after the start");
    }
    return new ExtensionHoliday(description, startTimestampMilli, endTimestampMilli, transferConfig);
  }

  /** The holiday's name. */
  public String getDescription() {
    return description;
  }

  /** The start, in Unix milliseconds. */
  public long getStartTimestampMilli() {
    return startTimestampMilli;
  }

  /** The end, in Unix milliseconds. */
  public long getEndTimestampMilli() {
    return endTimestampMilli;
  }

  /** Where calls go during the holiday. */
  public ExtensionTransferConfig getTransferConfig() {
    return transferConfig;
  }

  JsonObject toJson() {
    JsonObject period = new JsonObject();
    period.addProperty("start_timestamp_milli", startTimestampMilli);
    period.addProperty("end_timestamp_milli", endTimestampMilli);
    JsonObject json = new JsonObject();
    json.addProperty("description", description);
    json.addProperty("type", HolidayType.FIXED.getValue());
    json.add("fixed_holiday", period);
    json.add("transfer_config", transferConfig.toJson());
    return json;
  }
}
