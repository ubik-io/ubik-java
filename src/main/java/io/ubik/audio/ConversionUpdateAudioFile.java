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
import io.ubik.storage.Status;
import java.util.Collections;
import java.util.List;

/** The converted audio file, as a conversion step gives it. A message may name it by id and organization alone. */
public final class ConversionUpdateAudioFile {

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

  private ConversionUpdateAudioFile() {}

  /**
   * The converted audio file's id, the audio_file_id to use.
   */
  public String getId() {
    return id;
  }

  /**
   * Who started the conversion. For an API key, its id. "" when the message names the file by id alone.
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
   * The uploaded file's name, with its extension replaced by .wav; "" when the message names the file by id alone.
   */
  public String getFilename() {
    return filename;
  }

  /**
   * AUDIO_FILE_CONVERTED; "" when the message names the file by id alone.
   */
  public String getContext() {
    return context;
  }

  /**
   * Who can read the file besides you, by scope.
   */
  public List<String> getShareWithScopeList() {
    return shareWithScopeList == null ? Collections.emptyList() : Collections.unmodifiableList(shareWithScopeList);
  }

  /**
   * Who can read the file besides you, by user id; empty when none.
   */
  public List<String> getShareWithUserIdList() {
    return shareWithUserIdList == null ? Collections.emptyList() : Collections.unmodifiableList(shareWithUserIdList);
  }

  /**
   * When the converted audio file was created, in Unix milliseconds; 0 when the message names the file by id alone.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * The converted audio file's storage status when the step was sent, not the conversion's step; Status.UNSPECIFIED when the message names the file by id alone.
   *
   * <p>Status.UNRECOGNIZED for a value this library doesn't know; getStatusValue() gives it.
   */
  public Status getStatus() {
    return Status.fromValue(status);
  }

  /** The status as the API sent it. */
  public String getStatusValue() {
    return status;
  }

  /**
   * The converted audio file's size, in bytes; 0 until its audio is stored, or when the message names the file by id alone.
   */
  public long getSizeInBytes() {
    return sizeInBytes;
  }
}
