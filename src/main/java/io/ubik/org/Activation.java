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
package io.ubik.org;

/**
 * Where an organization stands in its activation. It only moves forward, in
 * this order, possibly skipping steps. New values can appear: they read as
 * UNRECOGNIZED.
 */
public enum Activation {
  /** ONBOARDING: just created; it can be set up, but no call goes through. */
  ONBOARDING("ONBOARDING"),
  /** PENDING: its activation was requested and is being reviewed. */
  PENDING("PENDING"),
  /** MIGRATION_IN_PROGRESS: approved; its account on UBIK's former platform is being moved to it. */
  MIGRATION_IN_PROGRESS("MIGRATION_IN_PROGRESS"),
  /** VETTED: approved; it has no phone number yet. */
  VETTED("VETTED"),
  /** ACTIVE: approved, with a phone number; calls go through unless it is suspended. */
  ACTIVE("ACTIVE"),
  /** DELETED: closed. */
  DELETED("DELETED"),
  /** A value this library doesn't know yet. */
  UNRECOGNIZED(null);

  private final String value;

  Activation(String value) {
    this.value = value;
  }

  /** The value on the wire; null for UNRECOGNIZED. */
  public String getValue() {
    return value;
  }

  /**
   * The constant for a wire value.
   *
   * @return UNRECOGNIZED when the value is unknown, null when it is null
   */
  public static Activation fromValue(String value) {
    if (value == null) {
      return null;
    }
    for (Activation e : values()) {
      if (value.equals(e.value)) {
        return e;
      }
    }
    return UNRECOGNIZED;
  }
}
