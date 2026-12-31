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

package io.ubik.moh;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** A music on hold. */
public final class GetMohResponse {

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
  @SerializedName("owner_list")
  private List<Owner> ownerList;
  @SerializedName("owner_auth_group_list")
  private List<OwnerAuthGroup> ownerAuthGroupList;

  private GetMohResponse() {}

  /**
   * The music on hold's id; {@value Moh#DEFAULT_ID} for your organization's default one.
   */
  public String getId() {
    return id;
  }

  /**
   * Your organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The music on hold's description, shown as its name.
   */
  public String getDescription() {
    return description;
  }

  /**
   * Its audio files, in the order they play. Empty when it has none. A file of yours removed since
   * is still listed: take it out with {@link Moh#update}, which refuses a list that holds it.
   * {@link AudioFileUpdate#of} copies each file to rebuild the list.
   */
  public List<OrderedFile> getAudioFileList() {
    return audioFileList == null ? Collections.emptyList() : Collections.unmodifiableList(audioFileList);
  }

  /**
   * When the music on hold was added, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * The people who own the music on hold: they may change it without the right "Music on hold: Read / Write". Empty when none.
   */
  public List<Owner> getOwnerList() {
    return ownerList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerList);
  }

  /**
   * The groups that own the music on hold: their members may change it without the right "Music on hold: Read / Write". Empty when none.
   */
  public List<OwnerAuthGroup> getOwnerAuthGroupList() {
    return ownerAuthGroupList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerAuthGroupList);
  }
}
