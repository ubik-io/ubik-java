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

import com.google.gson.JsonObject;
import io.ubik.Page;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Text;
import io.ubik.internal.Transport;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Your organization's music on hold, and the system music UBIK provides. Get it with
 * {@code client.moh()}.
 *
 * <p>Reading needs no right: every API key can. Adding, updating and removing need the right
 * "Music on hold: Read / Write". A key without it is refused when the client gets its access
 * token, before the call: a {@link UBIKException} with status 400 whose message names
 * {@code invalid_scope}.
 */
public final class Moh {

  /**
   * The id of your organization's default music on hold. It can't be renamed or removed; its
   * audio files can change.
   */
  public static final String DEFAULT_ID = "default";

  private final Transport transport;

  /** Internal: get this service with {@code client.moh()}. */
  public Moh(Transport transport) {
    this.transport = transport;
  }

  private static String readScope(String orgId) {
    return "login:" + orgId + ":rw";
  }

  private static String writeScope(String orgId) {
    return "login:" + orgId + ":rw moh:" + orgId + ":rw";
  }

  static String knownValue(SystemAudioFileId id) {
    Objects.requireNonNull(id, "id");
    if (id == SystemAudioFileId.UNRECOGNIZED) {
      throw new IllegalArgumentException(
          "id must be a known system music file, not UNRECOGNIZED: pass its String id instead");
    }
    return id.getValue();
  }

  /**
   * Searches the music on hold by text, as typed in a search box: the first 100 matches, and how
   * many match in all. To go through every music on hold, use {@link #list()}. A change appears
   * in the search shortly after.
   *
   * @param q the text to search for; the API removes control characters, then spaces at both ends
   * @throws IllegalArgumentException before sending, when nothing is left of q once they are removed
   * @throws UBIKException for any refusal or a network error
   */
  public ListMohResponse search(String q) {
    Objects.requireNonNull(q, "q");
    if (Text.isEmptyNormalized(q)) {
      throw new IllegalArgumentException("q can't be empty");
    }
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/moh/class/search", readScope(orgId))
                .query("org_id", orgId)
                .query("q", q))
        .check()
        .parse(ListMohResponse.class);
  }

  /**
   * The first page of the music on hold, by description ascending, 100 per page; the default one
   * is listed too. Use {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<GetMohResponse> list() {
    return list(ListMohRequest.newBuilder().build());
  }

  /**
   * The first page of the music on hold the request selects, in its order. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public Page<GetMohResponse> list(ListMohRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * One music on hold: its description and its audio files, in the order they play.
   *
   * @param id its id, or {@link #DEFAULT_ID}
   * @throws io.ubik.NotFoundException when the music on hold doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error
   */
  public GetMohResponse get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("GET", classPath(id), readScope(orgId)).query("org_id", orgId))
        .check()
        .parse(GetMohResponse.class);
  }

  /**
   * Adds a music on hold, with no audio file: give it its files with {@link #update}.
   *
   * @param description its description, shown as its name; the API removes control characters and
   *     spaces at both ends, and refuses an empty one
   * @return the music on hold, as added
   * @throws UBIKException with status 400 and the reason for a value the API refuses; for any
   *     other refusal or a network error
   */
  public GetMohResponse add(String description) {
    return add(AddMohRequest.newBuilder(description).build());
  }

  /**
   * Adds a music on hold, with no audio file, as {@link #add(String)} does, and can also give it to
   * a group.
   *
   * @return the music on hold, as added
   * @throws UBIKException with status 400 and the reason for a value the API refuses; for any
   *     other refusal or a network error
   */
  public GetMohResponse add(AddMohRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("POST", "/api/v1/moh/class", writeScope(orgId)).json(request.toJson(orgId)))
        .check()
        .parse(GetMohResponse.class);
  }

  /**
   * Changes the parts the request sets; the others stay as they are. The audio file list replaces
   * the whole list. The default music on hold keeps its name; its audio files can change. Nothing
   * changes when the API refuses the update.
   *
   * @param id its id, or {@link #DEFAULT_ID}
   * @return the music on hold, as updated
   * @throws io.ubik.NotFoundException when the music on hold doesn't exist in this organization
   * @throws UBIKException with status 400 and the reason for a part the API refuses; for any other
   *     refusal or a network error
   */
  public GetMohResponse update(String id, UpdateMohRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("PATCH", classPath(id), writeScope(orgId)).json(request.toJson(orgId)))
        .check()
        .parse(GetMohResponse.class);
  }

  /**
   * Removes a music on hold. It can't be undone. The phones that used it switch to the default
   * one shortly after. Its audio files are kept.
   *
   * @throws io.ubik.NotFoundException when the music on hold doesn't exist in this organization
   * @throws UBIKException with status 400 for the default one, which can't be removed; for any
   *     other refusal or a network error
   */
  public void remove(String id) {
    String orgId = transport.getOrgId();
    transport
        .send(ApiRequest.of("DELETE", classPath(id), writeScope(orgId)).query("org_id", orgId))
        .check();
  }

  /**
   * The system music UBIK provides, the same for every organization, ready to use in any music
   * on hold with {@link AudioFileUpdate#system(String)}.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public List<SystemAudioFile> listSystemAudio() {
    String orgId = transport.getOrgId();
    SystemAudioFile[] files =
        transport
            .send(ApiRequest.of("GET", "/api/v1/moh/system-audio", readScope(orgId)).query("org_id", orgId))
            .check()
            .parse(SystemAudioFile[].class);
    return files == null ? Collections.emptyList() : Collections.unmodifiableList(Arrays.asList(files));
  }

  /**
   * Writes a system music file (a WAV of 9 to 22 MB) to a file, replacing it when it exists. An
   * existing file is emptied when the download starts; on an error the partial file is deleted.
   *
   * @param id its id, as {@link #listSystemAudio()} gives it, a new one included
   * @throws io.ubik.NotFoundException when there is no system music with this id
   * @throws UBIKException for any other refusal or a network error
   * @throws IOException when the file can't be created or closed
   */
  public void downloadSystemAudio(String id, Path path) throws IOException {
    Objects.requireNonNull(path, "path");
    ApiRequest request = systemAudioRequest(id);
    try (OutputStream out = Files.newOutputStream(path)) {
      transport.sendForFile(request, out);
    } catch (UBIKException e) {
      Files.deleteIfExists(path);
      throw e;
    }
  }

  /**
   * {@link #downloadSystemAudio(String, Path)} for one of the known system music files.
   *
   * @throws IllegalArgumentException when id is {@link SystemAudioFileId#UNRECOGNIZED}
   */
  public void downloadSystemAudio(SystemAudioFileId id, Path path) throws IOException {
    downloadSystemAudio(knownValue(id), path);
  }

  /**
   * Writes a system music file (a WAV of 9 to 22 MB) to a stream you own and close.
   *
   * @param id its id, as {@link #listSystemAudio()} gives it, a new one included
   * @throws io.ubik.NotFoundException when there is no system music with this id
   * @throws UBIKException for any other refusal, a network error, or a failure writing to out
   */
  public void downloadSystemAudio(String id, OutputStream out) {
    Objects.requireNonNull(out, "out");
    transport.sendForFile(systemAudioRequest(id), out);
  }

  /**
   * {@link #downloadSystemAudio(String, OutputStream)} for one of the known system music files.
   *
   * @throws IllegalArgumentException when id is {@link SystemAudioFileId#UNRECOGNIZED}
   */
  public void downloadSystemAudio(SystemAudioFileId id, OutputStream out) {
    downloadSystemAudio(knownValue(id), out);
  }

  private ApiRequest systemAudioRequest(String id) {
    String orgId = transport.getOrgId();
    return ApiRequest.of("GET", "/api/v1/moh/system-audio/" + ApiRequest.segment(id, "id"), readScope(orgId))
        .query("org_id", orgId)
        .header("Accept", "audio/wav");
  }

  private static String classPath(String id) {
    return "/api/v1/moh/class/" + ApiRequest.segment(id, "id");
  }

  private Page<GetMohResponse> listPage(ListMohRequest request, int page) {
    String orgId = transport.getOrgId();
    ListMohResponse body =
        transport
            .send(ApiRequest.of("POST", "/api/v1/moh/class/list", readScope(orgId)).json(request.toJson(orgId, page)))
            .check()
            .parse(ListMohResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(request, next));
  }
}
