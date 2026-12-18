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

package io.ubik.billingaccount;

import com.google.gson.annotations.SerializedName;

/** An account of UBIK's former platform moved to your organization. */
public final class CustomerLegacyAccountMigration {

  @SerializedName("legacy_account_id")
  private String legacyAccountId;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("migrated_timestamp_milli")
  private long migratedTimestampMilli;

  private CustomerLegacyAccountMigration() {}

  /**
   * The former platform's account number (V and 9 digits). When it had a balance to move, it is the reference of the LEGACY_MIGRATION_CREDIT or LEGACY_MIGRATION_DEBIT entry that moved it.
   */
  public String getLegacyAccountId() {
    return legacyAccountId;
  }

  /**
   * The organization it moved to, yours.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * When it moved, in milliseconds since 1970-01-01 UTC.
   */
  public long getMigratedTimestampMilli() {
    return migratedTimestampMilli;
  }
}
