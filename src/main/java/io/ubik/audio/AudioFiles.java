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

import com.google.gson.JsonObject;
import io.ubik.ConnectionException;
import io.ubik.Subscription;
import io.ubik.SubscriptionListener;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.ReconnectingSubscription;
import io.ubik.internal.Text;
import io.ubik.internal.Transport;
import io.ubik.storage.AddFileRequest;
import io.ubik.storage.FileDescriptor;
import io.ubik.storage.FileStatusException;
import io.ubik.storage.FileStorage;
import io.ubik.storage.FileUpdate;
import io.ubik.storage.PublicGetFileResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * The organization's audio files: convert an uploaded file into an audio file
 * the phone system can play (mono, 48 kHz, 16-bit WAV), and follow the
 * conversion. Get it with {@code client.audio()}. Every API key can: no right
 * is needed beyond being a member of the organization. {@link #upload} does
 * it all: upload, scan, conversion.
 *
 * <pre>{@code
 * PublicGetFileResponse converted = client.audio().upload(content, "Main menu greeting.mp3");
 * String audioFileId = converted.getId();
 * }</pre>
 */
public final class AudioFiles {

  /**
   * The default timeout of {@link #upload}: 1 hour, how long the files
   * service and the audio converter each give a job before they end it in a
   * TIMEOUT_ status themselves.
   */
  public static final Duration DEFAULT_UPLOAD_TIMEOUT = Duration.ofHours(1);

  /** A file's statuses on the way to DONE; any other is final. */
  private static final Set<String> FILE_IN_PROGRESS =
      set("WAITING_FOR_UPLOAD", "UPLOADING", "SCANNING", "TRANSFERRING_TO_STORAGE");

  /** A conversion's steps on the way to DONE; any other is final. */
  private static final Set<String> CONVERSION_IN_PROGRESS =
      set("NEW", "DOWNLOADING_ORIGINAL", "CONVERTING_AUDIO", "UPLOADING_CONVERTED");

  /** Ends the uploads that run out of time: one daemon thread for every client. */
  private static final ScheduledThreadPoolExecutor TIMERS = newTimers();

  private final Transport transport;

  /** Internal: use {@code client.audio()}. */
  public AudioFiles(Transport transport) {
    this.transport = transport;
  }

  private static Set<String> set(String... values) {
    return Collections.unmodifiableSet(new HashSet<>(Arrays.asList(values)));
  }

  private static ScheduledThreadPoolExecutor newTimers() {
    ScheduledThreadPoolExecutor timers =
        new ScheduledThreadPoolExecutor(
            1,
            runnable -> {
              Thread thread = new Thread(runnable, "ubik-upload-timeout");
              thread.setDaemon(true);
              return thread;
            });
    timers.setRemoveOnCancelPolicy(true);
    return timers;
  }

  private static String scope(String orgId) {
    return "login:" + orgId + ":rw";
  }

  /**
   * Converts a file you uploaded into an audio file the phone system can
   * play. The answer is the converted audio file, WAITING_FOR_UPLOAD until its
   * conversion is DONE (follow it with {@link #subscribe}); its id is the
   * audio file id extensions, phones, virtual receptionists and music on hold
   * take. Sending the same file id again gives the same converted audio file,
   * and retries a conversion that failed for a reason worth retrying
   * (possibly into a new audio file: use the latest answer's id).
   *
   * @param fileId the uploaded file's id, DONE
   * @throws io.ubik.NotFoundException when no file has this id in the organization
   */
  public AddAudioFileResponse add(String fileId) {
    Objects.requireNonNull(fileId, "fileId");
    String orgId = transport.getOrgId();
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    body.addProperty("file_id", fileId);
    return transport
        .send(ApiRequest.of("POST", "/api/v1/audio/file", scope(orgId)).json(body.toString()))
        .check()
        .parse(AddAudioFileResponse.class);
  }

  /**
   * Follows an audio file's conversion: the listener gets each step after the
   * subscription opens (not the step it is at): NEW, DOWNLOADING_ORIGINAL,
   * CONVERTING_AUDIO, UPLOADING_CONVERTED, then DONE or a failure
   * (CONVERSION_ERROR: retrying can't help; the others: send the same file id
   * to {@link #add} again). The subscription reconnects on its own and stays
   * open after the last step: close it. A reconnection refused with 410
   * ({@link SubscriptionListener#onError}) means the conversion is DONE.
   *
   * @param id the converted audio file's id, as {@link #add} gives it
   * @return once the websocket is open
   * @throws io.ubik.NotFoundException when no conversion of the organization has this id
   * @throws UBIKException 410 when the conversion is already DONE, 500 when it already failed
   *     or the server had an error
   * @throws ConnectionException when no opening got an answer, three times
   */
  public Subscription subscribe(String id, SubscriptionListener<ConversionUpdate> listener) {
    Objects.requireNonNull(listener, "listener");
    return ReconnectingSubscription.subscribe(
        transport, subscribeRoute(id), subscribePath(id), ConversionUpdate.class, listener);
  }

  /**
   * Uploads an audio file and converts it, in one call, with
   * {@link #DEFAULT_UPLOAD_TIMEOUT}. See {@link #upload(byte[], String, Duration)}.
   */
  public PublicGetFileResponse upload(byte[] content, String filename) {
    return upload(content, filename, DEFAULT_UPLOAD_TIMEOUT);
  }

  /**
   * Uploads an audio file and converts it, in one call: adds the file
   * (context AUDIO_FILE), follows its status, uploads the content, waits for
   * the scan (DONE), converts it, waits for the conversion (DONE), and returns
   * the converted audio file. Its id is the audio file id extensions, phones,
   * virtual receptionists and music on hold take.
   *
   * <p>To cancel, interrupt the thread: the call throws UBIKException and keeps
   * the interrupt flag. On Java 11, an upload already sending goes on in the
   * background (see {@link FileStorage#upload}).
   *
   * @param content the file's content, at most about 100 MB
   * @param filename the file's name, with its extension (Greeting.mp3)
   * @param timeout the time for everything
   * @return the converted audio file, DONE, with its size and download link
   * @throws FileStatusException when the file or its conversion ends in a failure status
   *     (FAILED_ANTIVIRUS, CONVERSION_ERROR…): {@link FileStatusException#getStatus()} names it
   * @throws ConnectionException when the timeout runs out, naming the step it was at
   * @throws IllegalArgumentException when the filename is empty, the timeout isn't positive or
   *     the content is over the limit, before anything is sent
   */
  public PublicGetFileResponse upload(byte[] content, String filename, Duration timeout) {
    Objects.requireNonNull(content, "content");
    Objects.requireNonNull(filename, "filename");
    Objects.requireNonNull(timeout, "timeout");
    if (Text.isEmptyNormalized(filename)) {
      throw new IllegalArgumentException("filename is required");
    }
    if (timeout.isNegative() || timeout.isZero()) {
      throw new IllegalArgumentException("timeout must be positive");
    }
    FileStorage.checkUploadSize(content);
    Deadline deadline = new Deadline(Thread.currentThread(), timeout);
    String[] step = {"adding the file"};
    PublicGetFileResponse converted;
    try {
      converted = upload(content, filename, step);
    } catch (UBIKException e) {
      if (deadline.stop()) {
        throw deadline.timedOut(step[0], e);
      }
      throw e;
    } catch (RuntimeException | Error e) {
      // Never left armed: it would interrupt this thread later, at other work.
      deadline.stop();
      throw e;
    }
    if (deadline.stop()) {
      // A get that answered just as the time ran out: the file is not given.
      throw deadline.timedOut(step[0], null);
    }
    return converted;
  }

  private PublicGetFileResponse upload(byte[] content, String filename, String[] step) {
    FileStorage storage = new FileStorage(transport);
    FileDescriptor file = storage.add(AddFileRequest.newBuilder(filename, "AUDIO_FILE").build());

    // Followed before the upload: no status is missed.
    step[0] = "following file " + file.getId();
    StatusWait.FinalStatus fileEnd;
    try (StatusWait<FileUpdate> fileStatus =
        StatusWait.start(
            transport,
            FileStorage.subscribeRoute(transport, file.getId()),
            "/api/v1/storage/file/" + ApiRequest.segment(file.getId(), "id") + "/subscribe",
            FileUpdate.class,
            update -> update.getFile() == null ? null : update.getFile().getStatusValue(),
            FILE_IN_PROGRESS,
            refusal -> {
              // 410: DONE or DELETED; 500: failed. The file says which.
              String status = storage.get(file.getId()).getStatusValue();
              if (refusal.getStatusCode() == 500 && FILE_IN_PROGRESS.contains(status)) {
                throw refusal;
              }
              // The read gave the status (200); a 500's request id stays, to report it.
              return new StatusWait.FinalStatus(
                  status, 200, refusal.getStatusCode() == 500 ? refusal.getRequestId() : "");
            })) {
      step[0] = "uploading file " + file.getId();
      storage.upload(file.getId(), content);
      step[0] = "waiting for file " + file.getId() + " to be scanned and stored";
      fileEnd = fileStatus.await();
    }
    if (!"DONE".equals(fileEnd.status)) {
      throw new FileStatusException(
          "File " + file.getId() + " ended in " + fileEnd.status + ": add it again",
          fileEnd.status,
          file.getId(),
          fileEnd.statusCode,
          fileEnd.requestId);
    }

    step[0] = "converting file " + file.getId();
    AddAudioFileResponse audioFile = add(file.getId());
    if (!"DONE".equals(audioFile.getStatusValue())) {
      step[0] = "waiting for the conversion of audio file " + audioFile.getId();
      StatusWait.FinalStatus conversion;
      try (StatusWait<ConversionUpdate> wait =
          StatusWait.start(
              transport,
              subscribeRoute(audioFile.getId()),
              subscribePath(audioFile.getId()),
              ConversionUpdate.class,
              ConversionUpdate::getStatusValue,
              CONVERSION_IN_PROGRESS,
              // 410: DONE; 500: failed, without saying how (or a server error).
              refusal ->
                  new StatusWait.FinalStatus(
                      refusal.getStatusCode() == 410 ? "DONE" : "",
                      refusal.getStatusCode(),
                      refusal.getRequestId()))) {
        conversion = wait.await();
      }
      if (!"DONE".equals(conversion.status)) {
        throw new FileStatusException(
            conversion.status.isEmpty()
                ? "The conversion of audio file "
                    + audioFile.getId()
                    + " failed, or the server had an error: send file id "
                    + file.getId()
                    + " to client.audio().add() again"
                : "The conversion of audio file " + audioFile.getId() + " ended in " + conversion.status,
            conversion.status,
            audioFile.getId(),
            conversion.statusCode,
            conversion.requestId);
      }
    }

    step[0] = "getting audio file " + audioFile.getId();
    return storage.get(audioFile.getId());
  }

  private ApiRequest subscribeRoute(String id) {
    String orgId = transport.getOrgId();
    return ApiRequest.of("GET", subscribePath(id), scope(orgId)).query("org_id", orgId);
  }

  private static String subscribePath(String id) {
    return "/api/v1/audio/file/" + ApiRequest.segment(id, "id") + "/subscribe";
  }

  /** Interrupts the uploading thread when the time runs out. */
  private static final class Deadline {
    private final Duration timeout;
    private final ScheduledFuture<?> timer;
    private boolean stopped;
    private boolean fired;

    Deadline(Thread thread, Duration timeout) {
      this.timeout = timeout;
      this.timer =
          TIMERS.schedule(
              () -> {
                synchronized (this) {
                  if (!stopped) {
                    fired = true;
                    thread.interrupt();
                  }
                }
              },
              timeout.toMillis(),
              TimeUnit.MILLISECONDS);
    }

    /** Stops the timer; true when it fired, and then clears its interrupt. */
    synchronized boolean stop() {
      stopped = true;
      timer.cancel(false);
      if (fired) {
        Thread.interrupted();
      }
      return fired;
    }

    ConnectionException timedOut(String step, Throwable cause) {
      return new ConnectionException(
          "client.audio().upload() timed out after " + timeout.toMillis() + " ms, " + step, "", cause);
    }
  }
}
