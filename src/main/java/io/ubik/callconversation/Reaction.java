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

package io.ubik.callconversation;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/**
 * The people who reacted to a message with one emoji.
 */
public final class Reaction {

  @SerializedName("emoji")
  private String emoji;
  @SerializedName("user_list")
  private List<Author> userList;
  @SerializedName("count")
  private int count;

  private Reaction() {}

  /**
   * The emoji.
   */
  public String getEmoji() {
    return emoji;
  }

  /**
   * Who reacted with it.
   */
  public List<Author> getUserList() {
    return userList == null ? Collections.emptyList() : Collections.unmodifiableList(userList);
  }

  /**
   * How many people reacted with it.
   */
  public int getCount() {
    return count;
  }
}
