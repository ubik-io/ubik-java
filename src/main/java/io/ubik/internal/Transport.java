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

package io.ubik.internal;

import io.ubik.ConnectionException;
import io.ubik.UBIKException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

/**
 * Sends the requests of every service, each with an access token holding the
 * scope it needs. Internal: not part of this library's API.
 */
public final class Transport {

  /** The header UBIK support finds a request by. */
  public static final String REQUEST_ID_HEADER = "UBIK-Req-Id";

  /** The timeout of a file download or upload. */
  public static final Duration FILE_TIMEOUT = Duration.ofMinutes(10);

  private final HttpClient httpClient;
  private final String host;
  private final String orgId;
  private final TokenSource tokens;
  private final String userAgent;
  private final Duration timeout;

  /** @param timeout how long each API call may take, its answer read */
  public Transport(
      HttpClient httpClient,
      String host,
      String orgId,
      TokenSource tokens,
      String userAgent,
      Duration timeout) {
    this.httpClient = httpClient;
    this.host = host;
    this.orgId = orgId;
    this.tokens = tokens;
    this.userAgent = userAgent;
    this.timeout = timeout;
  }

  /** The organization every request works in. */
  public String getOrgId() {
    return orgId;
  }

  /**
   * Sends an API call, and once more with a new token when the API refuses
   * the token. Any status comes back: see {@link ApiResponse#check()}.
   */
  public ApiResponse send(ApiRequest request) {
    String requestId = UUID.randomUUID().toString();
    ApiResponse response = sendOnce(request, requestId);
    if (response.getStatusCode() == 401) {
      tokens.invalidate(request.scope());
      response = sendOnce(request, requestId);
    }
    return response;
  }

  /**
   * Sends an API call whose answer is a file, and writes the file to out,
   * without closing it. A refusal throws as {@link ApiResponse#check()} does.
   */
  public void sendForFile(ApiRequest request, OutputStream out) {
    String requestId = UUID.randomUUID().toString();
    if (!sendForFileOnce(request, requestId, out, true)) {
      tokens.invalidate(request.scope());
      sendForFileOnce(request, requestId, out, false);
    }
  }

  /**
   * Writes the file at a signed storage link to out. The link holds its own
   * signature: the UBIK access token is never sent to it.
   */
  public void download(String url, OutputStream out) {
    HttpRequest.Builder request =
        HttpRequest.newBuilder(URI.create(url)).header("User-Agent", userAgent).GET();
    try (Http.Streamed answer = Http.sendForStream(httpClient, request, FILE_TIMEOUT)) {
      if (answer.statusCode() != 200) {
        throw new UBIKException(
            "Downloading the file failed: HTTP " + answer.statusCode(), answer.statusCode(), null);
      }
      copy(answer, out, "");
    } catch (IOException e) {
      throw new ConnectionException("Downloading the file failed: " + e.getMessage(), "", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new UBIKException("Downloading the file was interrupted", 0, e);
    }
  }

  private ApiResponse sendOnce(ApiRequest request, String requestId) {
    HttpRequest.Builder builder = newRequest(request, requestId);
    try {
      HttpResponse<String> response =
          Http.sendForText(httpClient, builder, request.timeoutOr(timeout));
      return new ApiResponse(response.statusCode(), response.body(), requestId);
    } catch (IOException e) {
      throw failed(e, requestId);
    } catch (InterruptedException e) {
      throw interrupted(e, requestId);
    }
  }

  /** Returns false, nothing written, when the API refused the token and mayRetry is true. */
  private boolean sendForFileOnce(
      ApiRequest request, String requestId, OutputStream out, boolean mayRetry) {
    HttpRequest.Builder builder = newRequest(request, requestId);
    try (Http.Streamed answer =
        Http.sendForStream(httpClient, builder, request.timeoutOr(FILE_TIMEOUT))) {
      if (answer.statusCode() == 401 && mayRetry) {
        return false;
      }
      if (answer.statusCode() < 200 || answer.statusCode() > 299) {
        new ApiResponse(answer.statusCode(), answer.readText(), requestId).check();
      }
      copy(answer, out, requestId);
      return true;
    } catch (IOException e) {
      throw failed(e, requestId);
    } catch (InterruptedException e) {
      throw interrupted(e, requestId);
    }
  }

  private HttpRequest.Builder newRequest(ApiRequest request, String requestId) {
    HttpRequest.Builder builder =
        HttpRequest.newBuilder(URI.create(host + request.pathAndQuery()))
            .setHeader("Accept", "application/json")
            .setHeader("User-Agent", userAgent)
            .setHeader(REQUEST_ID_HEADER, requestId)
            .setHeader("Authorization", "Bearer " + tokens.getAccessToken(request.scope()));
    request.applyTo(builder);
    return builder;
  }

  /** Throws IOException when reading the answer fails, and UBIKException when writing to out does. */
  private static void copy(Http.Streamed answer, OutputStream out, String requestId)
      throws IOException {
    byte[] buffer = new byte[16384];
    for (int count = answer.read(buffer); count >= 0; count = answer.read(buffer)) {
      try {
        out.write(buffer, 0, count);
      } catch (IOException e) {
        throw new UBIKException("Writing the file failed: " + e.getMessage(), 0, requestId, e);
      }
    }
  }

  private static ConnectionException failed(IOException e, String requestId) {
    return new ConnectionException("The request failed: " + e.getMessage(), requestId, e);
  }

  private static UBIKException interrupted(InterruptedException e, String requestId) {
    Thread.currentThread().interrupt();
    return new UBIKException("The request was interrupted", 0, requestId, e);
  }
}
