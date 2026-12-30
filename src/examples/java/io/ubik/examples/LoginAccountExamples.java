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

package io.ubik.examples;

import io.ubik.UBIK;
import io.ubik.loginaccount.GetUserResponse;
import io.ubik.loginaccount.ListUserResponse;

/** The login accounts, for the reference pages. */
public final class LoginAccountExamples {

  private LoginAccountExamples() {}

  public static ListUserResponse search(UBIK client) {
    // [START login-account-search]
    // As typed in a search box: the first 100 matches, best first.
    ListUserResponse found = client.loginAccounts().search("julie");
    for (GetUserResponse account : found.getData()) {
      System.out.println(account.getEmail() + " " + account.getFullname());
    }
    // [END login-account-search]
    return found;
  }

  public static void list(UBIK client) {
    // [START login-account-list]
    // Every login account, by email; the pages are fetched as you go.
    for (GetUserResponse account : client.loginAccounts().list().iterateAll()) {
      System.out.println(account.getEmail() + " " + account.getFullname());
    }
    // [END login-account-list]
  }

  public static GetUserResponse get(UBIK client) {
    // [START login-account-get]
    // By email: its case doesn't matter.
    GetUserResponse account = client.loginAccounts().get("julie@example.com");
    System.out.println(account.getFullname() + ": " + account.getScopeList());
    // [END login-account-get]
    return account;
  }
}
