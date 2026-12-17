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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * A file to add with {@link FileStorage#add}: its name and what it is for.
 * Its content comes next, with {@link FileStorage#upload}.
 *
 * <pre>{@code
 * AddFileRequest.newBuilder("Main menu greeting.mp3", "AUDIO_FILE").build();
 * }</pre>
 */
public final class AddFileRequest {

  private final String filename;
  private final String context;
  private final List<String> shareWithScopes;
  private final List<String> shareWithUserIds;
  private final String metadata;

  private AddFileRequest(Builder builder) {
    this.filename = builder.filename;
    this.context = builder.context;
    this.shareWithScopes = builder.shareWithScopes == null ? null : new ArrayList<>(builder.shareWithScopes);
    this.shareWithUserIds =
        builder.shareWithUserIds == null ? null : new ArrayList<>(builder.shareWithUserIds);
    this.metadata = builder.metadata;
  }

  /**
   * Starts a new file.
   *
   * @param filename the file's name, as the download gives it; the API removes spaces at both
   *     ends and control characters, and refuses an empty one
   * @param context what the file is for, a word of your choice kept as written (AUDIO_FILE for
   *     an audio file), without / or \ or ".."
   */
  public static Builder newBuilder(String filename, String context) {
    return new Builder(
        Objects.requireNonNull(filename, "filename"), Objects.requireNonNull(context, "context"));
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject json = new JsonObject();
    json.addProperty("org_id", orgId);
    json.addProperty("filename", filename);
    json.addProperty("context", context);
    if (shareWithScopes != null) {
      json.add("share_with_scope_list", array(shareWithScopes));
    }
    if (shareWithUserIds != null) {
      json.add("share_with_user_id_list", array(shareWithUserIds));
    }
    if (metadata != null) {
      json.addProperty("metadata", metadata);
    }
    return json.toString();
  }

  private static JsonArray array(List<String> values) {
    JsonArray array = new JsonArray();
    for (String value : values) {
      array.add(value);
    }
    return array;
  }

  /** Builds an {@link AddFileRequest}. */
  public static final class Builder {

    private final String filename;
    private final String context;
    private List<String> shareWithScopes;
    private List<String> shareWithUserIds;
    private String metadata;

    private Builder(String filename, String context) {
      this.filename = filename;
      this.context = context;
    }

    /**
     * The scopes whose holders may also read and remove the file, each
     * resource:{org_id}:action (action r or rw) of your organization.
     * login:{org_id}:rw is always added.
     */
    public Builder setShareWithScopes(String... scopes) {
      this.shareWithScopes = copy(scopes, "scopes");
      return this;
    }

    /** Up to 10 user ids of your organization, kept with the file. Each must exist. */
    public Builder setShareWithUserIds(String... userIds) {
      this.shareWithUserIds = copy(userIds, "userIds");
      return this;
    }

    /**
     * Free text of your choice, kept with the file. The API removes spaces at both
     * ends and control characters.
     */
    public Builder setMetadata(String metadata) {
      this.metadata = Objects.requireNonNull(metadata, "metadata");
      return this;
    }

    /** Builds the request. */
    public AddFileRequest build() {
      return new AddFileRequest(this);
    }

    private static List<String> copy(String[] values, String name) {
      Objects.requireNonNull(values, name);
      List<String> list = new ArrayList<>(Arrays.asList(values));
      for (String value : list) {
        Objects.requireNonNull(value, name);
      }
      return list;
    }
  }
}
