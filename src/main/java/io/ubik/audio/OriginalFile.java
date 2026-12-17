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

package io.ubik.audio;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** The uploaded file being converted. */
public final class OriginalFile {

  @SerializedName("id")
  private String id;
  @SerializedName("owner_email")
  private String ownerEmail;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("filename")
  private String filename;
  @SerializedName("context")
  private String context;
  @SerializedName("share_with_scope_list")
  private List<String> shareWithScopeList;
  @SerializedName("share_with_user_id_list")
  private List<String> shareWithUserIdList;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;
  @SerializedName("status")
  private String status;
  @SerializedName("size_in_bytes")
  private long sizeInBytes;
  @SerializedName("download_url")
  private String downloadUrl;

  private OriginalFile() {}

  /**
   * The uploaded file's id, the file id sent to add().
   */
  public String getId() {
    return id;
  }

  /**
   * Who added it. For an API key, its id.
   */
  public String getOwnerEmail() {
    return ownerEmail;
  }

  /**
   * Your organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The uploaded file's name.
   */
  public String getFilename() {
    return filename;
  }

  /**
   * What the file is for, as added (AUDIO_FILE for an audio file).
   */
  public String getContext() {
    return context;
  }

  /**
   * Who can read the file besides its owner, by scope.
   */
  public List<String> getShareWithScopeList() {
    return shareWithScopeList == null ? Collections.emptyList() : Collections.unmodifiableList(shareWithScopeList);
  }

  /**
   * Who can read the file besides its owner, by user id.
   */
  public List<String> getShareWithUserIdList() {
    return shareWithUserIdList == null ? Collections.emptyList() : Collections.unmodifiableList(shareWithUserIdList);
  }

  /**
   * When the file was uploaded, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * The uploaded file's storage status, as the API sent it (DONE once uploaded).
   */
  public String getStatus() {
    return status;
  }

  /**
   * The uploaded file's size, in bytes.
   */
  public long getSizeInBytes() {
    return sizeInBytes;
  }

  /**
   * A temporary link to download the uploaded file.
   */
  public String getDownloadUrl() {
    return downloadUrl;
  }
}
