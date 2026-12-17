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

package io.ubik.phone;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** The music on hold a phone's held callers hear. */
public final class GetMohClassResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("description")
  private String description;
  @SerializedName("audio_file_list")
  private List<OrderedFile> audioFileList;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;

  private GetMohClassResponse() {}

  /**
   * The music on hold's id; default for the default music on hold.
   */
  public String getId() {
    return id;
  }

  /**
   * The organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The music on hold's description; default for the default one.
   */
  public String getDescription() {
    return description;
  }

  /**
   * Its audio files, each with its order; empty for the default music on hold.
   */
  public List<OrderedFile> getAudioFileList() {
    return audioFileList == null ? Collections.emptyList() : Collections.unmodifiableList(audioFileList);
  }

  /**
   * When it was added, in Unix milliseconds; 0 for the default one.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }
}
