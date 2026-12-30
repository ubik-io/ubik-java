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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * The parts of a music on hold to change, for {@link Moh#update}. Only the parts set are sent;
 * the others stay as they are.
 *
 * <pre>{@code
 * UpdateMohRequest.newBuilder()
 *     .setDescription("Store")
 *     .setAudioFiles(
 *         AudioFileUpdate.custom(greetingId),              // plays first
 *         AudioFileUpdate.system(SystemAudioFileId.JAZZ))  // then this one
 *     .build();
 * }</pre>
 *
 * <p>The API checks the rest and answers 400 with the reason: an empty description, a new name
 * for the default music on hold, more than 16 files, the same file twice, or a file that doesn't
 * exist.
 */
public final class UpdateMohRequest {

  private final JsonObject update;

  private UpdateMohRequest(JsonObject update) {
    this.update = update;
  }

  /** Starts a new update: nothing set. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    body.add("update", update.deepCopy());
    return body.toString();
  }

  /** Builds an {@link UpdateMohRequest}. */
  public static final class Builder {
    private final JsonObject update = new JsonObject();

    private Builder() {}

    /**
     * The new description, shown as its name. The API removes control characters and spaces at
     * both ends, and refuses an empty one. The default music on hold keeps its name.
     */
    public Builder setDescription(String description) {
      JsonObject value = new JsonObject();
      value.addProperty("value", Objects.requireNonNull(description, "description"));
      update.add("description", value);
      return this;
    }

    /**
     * Every audio file to play, in the order they play: they replace the whole list, so give
     * every file to keep. At most 16, each once. The SDK numbers them 1, 2, 3... in this order.
     * The audio files taken out are not removed. Nothing given takes every file out.
     */
    public Builder setAudioFiles(AudioFileUpdate... files) {
      return setAudioFiles(Arrays.asList(Objects.requireNonNull(files, "files")));
    }

    /** {@link #setAudioFiles(AudioFileUpdate...)} with a list, in play order. */
    public Builder setAudioFiles(List<AudioFileUpdate> files) {
      Objects.requireNonNull(files, "files");
      JsonArray list = new JsonArray();
      int order = 1;
      for (AudioFileUpdate file : files) {
        JsonObject entry = new JsonObject();
        entry.add("audio_file", Objects.requireNonNull(file, "file").toJson());
        entry.addProperty("order", order++);
        list.add(entry);
      }
      JsonObject value = new JsonObject();
      value.add("value", list);
      update.add("audio_file_list", value);
      return this;
    }

    /** Takes every audio file out of the list; the files themselves are kept. */
    public Builder removeAudioFiles() {
      return setAudioFiles();
    }

    /**
     * The people who own the music on hold, by email: login accounts of your organization that
     * may change it without the right "Music on hold: Read / Write". At most 1024. They replace
     * the ones it has; none removes them all. The API refuses them for the default music on hold.
     */
    public Builder setOwnerEmails(String... emails) {
      update.add("owner_email_list", list(emails, "emails"));
      return this;
    }

    /**
     * The groups that own the music on hold, by id ({@code client.groups()}): their
     * members may change it without the right "Music on hold: Read / Write". At most 100. They
     * replace the ones it has; none removes them all. The API refuses them for the default music on
     * hold.
     */
    public Builder setOwnerAuthGroupIds(String... groupIds) {
      update.add("owner_auth_group_id_list", list(groupIds, "groupIds"));
      return this;
    }

    /** Builds the update. */
    public UpdateMohRequest build() {
      return new UpdateMohRequest(update.deepCopy());
    }

    private static JsonObject list(String[] values, String name) {
      Objects.requireNonNull(values, name);
      JsonArray list = new JsonArray();
      for (String value : values) {
        list.add(Objects.requireNonNull(value, name));
      }
      JsonObject json = new JsonObject();
      json.add("value", list);
      return json;
    }
  }
}
