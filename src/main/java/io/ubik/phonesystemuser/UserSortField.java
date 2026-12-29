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
package io.ubik.phonesystemuser;

/** A field {@link ListUserRequest} can sort the phone system users by. */
public enum UserSortField {
  /** The id. */
  ID("id"),
  /** The name (the default). */
  FULLNAME("fullname"),
  /** The email of the login account linked to the user. */
  AUTH_USER_EMAIL("auth_user_email"),
  /** The id of the user's billing identity. */
  BILLING_IDENTITY_ID("billing_identity_id"),
  /** When the user was added. */
  CREATION_TIMESTAMP_MILLI("creation_timestamp_milli");

  private final String value;

  UserSortField(String value) {
    this.value = value;
  }

  /** The field on the wire. */
  public String getValue() {
    return value;
  }
}
