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

/** Your organization's account at a moment. */
public final class CustomerAccountResponse {

  @SerializedName("org_id")
  private String orgId;
  @SerializedName("currency")
  private String currency;
  @SerializedName("as_of_timestamp_milli")
  private long asOfTimestampMilli;
  @SerializedName("balance_cents")
  private long balanceCents;
  @SerializedName("overdue_cents")
  private long overdueCents;
  @SerializedName("legacy_account_migration")
  private CustomerLegacyAccountMigration legacyAccountMigration;

  private CustomerAccountResponse() {}

  /**
   * Your organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The account's currency, as its three-letter code (CAD); empty while your organization has no entries.
   */
  public String getCurrency() {
    return currency;
  }

  /**
   * The moment the account is shown at, in milliseconds since 1970-01-01 UTC; now when none was asked.
   */
  public long getAsOfTimestampMilli() {
    return asOfTimestampMilli;
  }

  /**
   * The balance at that moment, in cents: the sum of the amounts of every entry recorded up to it. Positive, your organization owes it; negative, it has that much credit; 0 also before its first entry.
   */
  public long getBalanceCents() {
    return balanceCents;
  }

  /**
   * The part of the balance on invoices past their due date at that moment and not yet paid by then, in cents. Never negative, never more than the balance.
   */
  public long getOverdueCents() {
    return overdueCents;
  }

  /**
   * The account of UBIK's former platform that moved to your organization, whatever the moment asked; null when none did.
   */
  public CustomerLegacyAccountMigration getLegacyAccountMigration() {
    return legacyAccountMigration;
  }
}
