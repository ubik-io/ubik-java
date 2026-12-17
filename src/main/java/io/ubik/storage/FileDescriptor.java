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

package io.ubik.storage;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** A file of your organization. */
public final class FileDescriptor {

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
  @SerializedName("sha256_sum")
  private String sha256Sum;
  @SerializedName("metadata")
  private String metadata;

  private FileDescriptor() {}

  /**
   * The file's id.
   */
  public String getId() {
    return id;
  }

  /**
   * Who added the file. For an API key, its id.
   */
  public String getOwnerEmail() {
    return ownerEmail;
  }

  /**
   * The organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The file's name.
   */
  public String getFilename() {
    return filename;
  }

  /**
   * What the file is for, as added.
   */
  public String getContext() {
    return context;
  }

  /**
   * The scopes whose holders may read and remove the file.
   */
  public List<String> getShareWithScopeList() {
    return shareWithScopeList == null ? Collections.emptyList() : Collections.unmodifiableList(shareWithScopeList);
  }

  /**
   * The user ids kept with the file; empty when none were given.
   */
  public List<String> getShareWithUserIdList() {
    return shareWithUserIdList == null ? Collections.emptyList() : Collections.unmodifiableList(shareWithUserIdList);
  }

  /**
   * When the file was added, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * Where the file is.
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
   * The content's size, in bytes; 0 until the upload is received.
   */
  public long getSizeInBytes() {
    return sizeInBytes;
  }

  /**
   * The content's SHA-256, in hexadecimal; "" until the upload is received.
   */
  public String getSha256Sum() {
    return sha256Sum;
  }

  /**
   * The free text given when the file was added.
   */
  public String getMetadata() {
    return metadata;
  }
}
