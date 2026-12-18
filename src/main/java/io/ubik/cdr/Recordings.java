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

package io.ubik.cdr;

import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.ApiResponse;
import io.ubik.internal.Transport;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * The files of a CDR's recordings. Get it with {@code client.recordings()}.
 *
 * <p>A recording has a mixdown (every party in one MP3 file,
 * {@link RecordingItem#getMixdownFileId()}) and one file per channel
 * ({@link RecordingChannel#getFileId()}). The API key needs the right
 * "Call history: Read".
 */
public final class Recordings {

  private static final String RECORDING_IS = "recording is ";

  private final Transport transport;

  /** Internal: get this service with {@code client.recordings()}. */
  public Recordings(Transport transport) {
    this.transport = transport;
  }

  /**
   * One recording, with its current state, without the whole CDR. When it is
   * PROCESSED, {@link Recording#getDownloadUrl()} is a link to its mixdown,
   * valid 5 minutes.
   *
   * @param cdrId the CDR's id
   * @param recordingSessionId a {@link RecordingItem#getRecordingSessionId()} of that CDR
   * @throws io.ubik.NotFoundException when the CDR or the recording doesn't exist
   * @throws UBIKException for any other refusal or a network error
   */
  public Recording get(String cdrId, String recordingSessionId) {
    String orgId = transport.getOrgId();
    String path =
        "/api/v1/cdr/"
            + ApiRequest.segment(cdrId, "cdrId")
            + "/recording/"
            + ApiRequest.segment(recordingSessionId, "recordingSessionId");
    return transport
        .send(ApiRequest.of("GET", path, Cdrs.scope(orgId)).query("org_id", orgId))
        .check()
        .parse(Recording.class);
  }

  /**
   * A link to the recording's mixdown, valid 5 minutes. Ask for a new one
   * each time.
   *
   * @throws RecordingNotReadyException when the file isn't ready yet: try again later
   * @throws RecordingUnavailableException when the file will never exist: don't retry
   * @throws io.ubik.NotFoundException when the CDR or the file doesn't exist
   */
  public RecordingDownload getMixdownFileLink(String cdrId, String fileId) {
    return getLink("mixdown", cdrId, fileId);
  }

  /**
   * A link to one channel's file, valid 5 minutes. Ask for a new one each
   * time.
   *
   * @throws RecordingNotReadyException when the file isn't ready yet: try again later
   * @throws RecordingUnavailableException when the file will never exist: don't retry
   * @throws io.ubik.NotFoundException when the CDR or the file doesn't exist
   */
  public RecordingDownload getChannelFileLink(String cdrId, String fileId) {
    return getLink("channel", cdrId, fileId);
  }

  /**
   * Writes the recording's mixdown (MP3) to a file, replacing it when it
   * exists. Asks for a new link each time.
   *
   * @throws RecordingNotReadyException when the file isn't ready yet: try again later
   * @throws RecordingUnavailableException when the file will never exist: don't retry
   * @throws io.ubik.NotFoundException when the CDR or the file doesn't exist
   * @throws IOException when the file can't be created or closed
   */
  public void downloadMixdownFile(String cdrId, String fileId, Path path) throws IOException {
    downloadTo(getMixdownFileLink(cdrId, fileId), path);
  }

  /**
   * Writes the recording's mixdown (MP3) to out, without closing it. Asks
   * for a new link each time.
   *
   * @throws RecordingNotReadyException when the file isn't ready yet: try again later
   * @throws RecordingUnavailableException when the file will never exist: don't retry
   * @throws io.ubik.NotFoundException when the CDR or the file doesn't exist
   */
  public void downloadMixdownFile(String cdrId, String fileId, OutputStream out) {
    transport.download(getMixdownFileLink(cdrId, fileId).getDownloadUrl(), out);
  }

  /**
   * Writes one channel's file to a file, replacing it when it exists. Asks
   * for a new link each time.
   *
   * @throws RecordingNotReadyException when the file isn't ready yet: try again later
   * @throws RecordingUnavailableException when the file will never exist: don't retry
   * @throws io.ubik.NotFoundException when the CDR or the file doesn't exist
   * @throws IOException when the file can't be created or closed
   */
  public void downloadChannelFile(String cdrId, String fileId, Path path) throws IOException {
    downloadTo(getChannelFileLink(cdrId, fileId), path);
  }

  /**
   * Writes one channel's file to out, without closing it. Asks for a new
   * link each time.
   *
   * @throws RecordingNotReadyException when the file isn't ready yet: try again later
   * @throws RecordingUnavailableException when the file will never exist: don't retry
   * @throws io.ubik.NotFoundException when the CDR or the file doesn't exist
   */
  public void downloadChannelFile(String cdrId, String fileId, OutputStream out) {
    transport.download(getChannelFileLink(cdrId, fileId).getDownloadUrl(), out);
  }

  private void downloadTo(RecordingDownload link, Path path) throws IOException {
    Objects.requireNonNull(path, "path");
    try (OutputStream out = Files.newOutputStream(path)) {
      transport.download(link.getDownloadUrl(), out);
    } catch (RuntimeException e) { // a UBIKException, or a link the client can't use
      Files.deleteIfExists(path);
      throw e;
    }
  }

  private RecordingDownload getLink(String kind, String cdrId, String fileId) {
    String orgId = transport.getOrgId();
    String path =
        "/api/v1/cdr/"
            + ApiRequest.segment(cdrId, "cdrId")
            + "/recording/dl/"
            + kind
            + "/"
            + ApiRequest.segment(fileId, "fileId");
    ApiResponse response =
        transport.send(ApiRequest.of("GET", path, Cdrs.scope(orgId)).query("org_id", orgId));
    if (response.getStatusCode() == 409) {
      throw notProcessed(response);
    }
    RecordingDownload link = response.check().parse(RecordingDownload.class);
    if (link.getDownloadUrl() == null || link.getDownloadUrl().isEmpty()) {
      throw new UBIKException(
          "The response has no download_url",
          response.getStatusCode(),
          response.getRequestId(),
          null);
    }
    return link;
  }

  private static UBIKException notProcessed(ApiResponse response) {
    String body = response.getText();
    String state = body.startsWith(RECORDING_IS) ? body.substring(RECORDING_IS.length()) : "";
    String message = "HTTP 409: " + body;
    switch (state) {
      case "IN_PROGRESS":
      case "RECORDING_COMPLETE":
        return new RecordingNotReadyException(message, state, response.getRequestId());
      case "FAILED_TOO_MANY_RETRIES":
      case "EXPIRED":
        return new RecordingUnavailableException(message, state, response.getRequestId());
      default:
        return new UBIKException(message, 409, response.getRequestId(), null);
    }
  }
}
