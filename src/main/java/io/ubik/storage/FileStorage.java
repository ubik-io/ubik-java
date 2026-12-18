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

import io.ubik.Page;
import io.ubik.Subscription;
import io.ubik.SubscriptionListener;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.ReconnectingSubscription;
import io.ubik.internal.Transport;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The organization's files: add a file, upload its content (scanned for
 * viruses, then stored), follow its status, read it with a download link,
 * remove it. Get it with {@code client.storage()}. Every API key can: no
 * right is needed beyond being a member of the organization.
 *
 * <pre>{@code
 * FileDescriptor file = client.storage().add(
 *     AddFileRequest.newBuilder("Price list.pdf", "DOCUMENT").build());
 * try (Subscription subscription = client.storage().subscribe(file.getId(), update -> {
 *   if (update.getFile().getStatus() == Status.DONE) { ... }
 * })) {
 *   client.storage().upload(file.getId(), content);
 *   ...
 * }
 * }</pre>
 */
public final class FileStorage {

  /**
   * The most bytes an upload sends, multipart envelope included: 100 MB.
   * The content can be a few hundred bytes less.
   */
  public static final int UPLOAD_LIMIT_BYTES = 104_857_600;

  private final Transport transport;

  /** Internal: use {@code client.storage()}. */
  public FileStorage(Transport transport) {
    this.transport = transport;
  }

  private static String scope(String orgId) {
    return "login:" + orgId + ":rw";
  }

  /** Lists the organization's files, by id ascending, 100 per page. */
  public Page<FileDescriptor> list() {
    return list(ListFileRequest.newBuilder().build());
  }

  /** Lists the files the request selects. */
  public Page<FileDescriptor> list(ListFileRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * Adds a file, WAITING_FOR_UPLOAD. Follow it with {@link #subscribe}, then
   * send its content with {@link #upload}.
   *
   * @throws io.ubik.UBIKException 400 when a field is refused (a scope or user id of another
   *     organization, more than 10 user ids…)
   */
  public FileDescriptor add(AddFileRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("POST", "/api/v1/storage/file", scope(orgId)).json(request.toJson(orgId)))
        .check()
        .parse(FileDescriptor.class);
  }

  /**
   * Reads a file, with a link to download its content: valid 5 minutes, it
   * works only once the file is DONE.
   *
   * @throws io.ubik.NotFoundException when the file isn't in the organization
   */
  public PublicGetFileResponse get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/storage/file/" + ApiRequest.segment(id, "id"), scope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(PublicGetFileResponse.class);
  }

  /**
   * Removes a DONE file: its content is erased and its status becomes
   * DELETED.
   *
   * @throws io.ubik.NotFoundException when the file isn't in the organization,
   *     isn't DONE, or wasn't added by you and the API key holds none of the
   *     scopes of its share list
   */
  public void remove(String id) {
    String orgId = transport.getOrgId();
    transport
        .send(
            ApiRequest.of("DELETE", "/api/v1/storage/file/" + ApiRequest.segment(id, "id"), scope(orgId))
                .query("org_id", orgId))
        .check();
  }

  /**
   * Sends a file's content: it is then scanned for viruses and stored; follow
   * it with {@link #subscribe}. The request, multipart envelope included, is
   * at most {@link #UPLOAD_LIMIT_BYTES} and has 10 minutes.
   *
   * <p>To cancel, interrupt the thread: the call throws UBIKException and keeps
   * the interrupt flag. On Java 11 the JDK still sends the rest of the
   * content in the background, so the file may still be uploaded and go on
   * to SCANNING; Java 17 and later stop sending.
   *
   * @throws IllegalArgumentException when the content is over the limit, before anything is sent
   * @throws io.ubik.NotFoundException when the file isn't in the organization
   * @throws io.ubik.PermissionDeniedException when the API refuses the access token's rights
   * @throws io.ubik.UBIKException 400 when the file isn't WAITING_FOR_UPLOAD, or the body is
   *     refused (the file stays WAITING_FOR_UPLOAD); 413, 500 or 503 leave the file
   *     INTERNAL_ERROR: add it again
   */
  public void upload(String id, byte[] content) {
    String fileId = ApiRequest.segment(id, "id");
    checkUploadSize(content);
    String boundary = "ubik-" + UUID.randomUUID();
    byte[] head = head(boundary);
    byte[] tail = tail(boundary);
    String orgId = transport.getOrgId();
    transport
        .send(
            ApiRequest.of("POST", "/api/v1/storage/upload", scope(orgId))
                .header("FileID", fileId)
                .header("OrgID", orgId)
                .content(
                    "multipart/form-data; boundary=" + boundary,
                    // Its length is sent, as one body: no copy of the content, and never chunked.
                    HttpRequest.BodyPublishers.fromPublisher(
                        HttpRequest.BodyPublishers.ofByteArrays(List.of(head, content, tail)),
                        (long) head.length + content.length + tail.length))
                .timeout(Transport.FILE_TIMEOUT))
        .check();
  }

  /**
   * Refuses content over the limit, multipart envelope included. Internal: not part of this
   * library's API.
   *
   * @throws IllegalArgumentException when the content is over the limit
   */
  public static void checkUploadSize(byte[] content) {
    Objects.requireNonNull(content, "content");
    // The boundary is always "ubik-" and a 36-character UUID: the envelope's size is fixed.
    String boundary = "ubik-" + new UUID(0, 0);
    long size = (long) head(boundary).length + content.length + tail(boundary).length;
    if (size > UPLOAD_LIMIT_BYTES) {
      throw new IllegalArgumentException(
          "The upload is "
              + size
              + " bytes, multipart envelope included: the limit is "
              + UPLOAD_LIMIT_BYTES);
    }
  }

  private static byte[] head(String boundary) {
    return ("--"
            + boundary
            + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"file\"\r\n"
            + "Content-Type: application/octet-stream\r\n\r\n")
        .getBytes(StandardCharsets.US_ASCII);
  }

  private static byte[] tail(String boundary) {
    return ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.US_ASCII);
  }

  /**
   * Follows a file while it is uploaded, scanned and stored: the listener
   * gets each new status. Subscribe after {@link #add} and before
   * {@link #upload}, so no status is missed. DONE is the success;
   * INTERNAL_ERROR, the TIMEOUT_ statuses, FAILED_ANTIVIRUS,
   * FAILED_STORAGE_UPLOAD and SERVER_SHUTDOWN_WHILE_PROCESSING are failures
   * (add the file again). The subscription reconnects on its own (then
   * {@link SubscriptionListener#onReconnect}: read the file again with
   * {@link #get}) and stays open after a final status: close it.
   *
   * @return once the websocket is open
   * @throws io.ubik.NotFoundException when the file isn't in the organization
   * @throws io.ubik.UBIKException 410 when the file is already DONE or DELETED (read it with
   *     {@link #get}), 500 when it already failed or the server had an error
   * @throws io.ubik.ConnectionException when no opening got an answer, three times
   */
  public Subscription subscribe(String id, SubscriptionListener<FileUpdate> listener) {
    Objects.requireNonNull(listener, "listener");
    String path = subscribePath(id);
    return ReconnectingSubscription.subscribe(
        transport, subscribeRoute(transport, id), path, FileUpdate.class, listener);
  }

  /** The subscribe route of a file. Internal: not part of this library's API. */
  public static ApiRequest subscribeRoute(Transport transport, String id) {
    String orgId = transport.getOrgId();
    return ApiRequest.of("GET", subscribePath(id), scope(orgId)).query("org_id", orgId);
  }

  private static String subscribePath(String id) {
    return "/api/v1/storage/file/" + ApiRequest.segment(id, "id") + "/subscribe";
  }

  private Page<FileDescriptor> listPage(ListFileRequest request, int page) {
    String orgId = transport.getOrgId();
    ListFileResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/storage/file/list", scope(orgId))
                    .json(request.toJson(orgId, page)))
            .check()
            .parse(ListFileResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(request, next));
  }
}
