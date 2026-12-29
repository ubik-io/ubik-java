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

import io.ubik.Page;
import io.ubik.UBIK;
import io.ubik.user.GetGroupResponse;
import io.ubik.user.GetUserResponse;
import io.ubik.user.GroupInList;
import io.ubik.user.GroupMember;
import io.ubik.user.ListUserResponse;

/** The users, for the reference pages. */
public final class UserExamples {

  private UserExamples() {}

  public static ListUserResponse search(UBIK client) {
    // [START user-search]
    // As typed in a search box: the first 100 matches, best first.
    ListUserResponse found = client.users().search("julie");
    for (GetUserResponse user : found.getData()) {
      System.out.println(user.getEmail() + " " + user.getFullname());
    }
    // [END user-search]
    return found;
  }

  public static void list(UBIK client) {
    // [START user-list]
    // Every user, by email; the pages are fetched as you go.
    for (GetUserResponse user : client.users().list().iterateAll()) {
      System.out.println(user.getEmail() + " " + user.getFullname());
    }
    // [END user-list]
  }

  public static GetUserResponse get(UBIK client) {
    // [START user-get]
    // By email: its case doesn't matter.
    GetUserResponse user = client.users().get("julie@example.com");
    System.out.println(user.getFullname() + ": " + user.getScopeList());
    // [END user-get]
    return user;
  }

  public static Page<GroupInList> listGroups(UBIK client) {
    // [START group-list]
    // Every group, by name.
    Page<GroupInList> groups = client.groups().list();
    for (GroupInList group : groups.iterateAll()) {
      System.out.println(group.getName() + ": " + group.getMemberCount() + " members");
    }
    // [END group-list]
    return groups;
  }

  public static GetGroupResponse getGroup(UBIK client, String groupId) {
    // [START group-get]
    GetGroupResponse group = client.groups().get(groupId);
    for (GroupMember member : group.getMemberList()) {
      System.out.println(member.getEmail());
    }
    // [END group-get]
    return group;
  }
}
