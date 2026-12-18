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

package io.ubik;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * What every test of the reference pages' examples shares: each example runs against the test
 * server, which answers with the published OpenAPI example; it sends one request (apart from the
 * token), to its page's route only, which the file accepts; and its region shows the call of its
 * page's route and no other example's call.
 */
abstract class ReferenceExamplesTestBase {

  /** The snippet ids of this group of pages. */
  abstract List<String> ids();

  /** The call the region of id must show: the service and the method of its page's route. */
  abstract String call(String id);

  /**
   * The headers a request to path must carry, by name as the file writes it, with their value:
   * the request is checked against the file with them, and each value sent must be this one.
   */
  Map<String, String> headers(String path) {
    return Map.of();
  }

  /** Whether the region of id may also show the call of other (a listener that reads again). */
  boolean mayAlsoShow(String id, String other) {
    return false;
  }

  @TempDir Path dir;

  StubServer server;
  UBIK client;

  @BeforeEach
  void setUp() throws Exception {
    server = new StubServer();
    server.route(
        CdrsTest.TOKEN_PATH, 200, "text/plain",
        PublicOpenAPI.AUTH.postResponseExample(CdrsTest.TOKEN_PATH, "200", null));
    client = CdrsTest.newClient(server);
  }

  /** A new test server and client, so each example's requests are counted alone. */
  void fresh() {
    tearDown();
    try {
      setUp();
    } catch (Exception e) {
      throw new AssertionError(e);
    }
  }

  @AfterEach
  void tearDown() {
    server.close();
  }

  /** Each id's region, as the developer site shows it. */
  private static final Map<String, String> REGIONS = regions();

  private static Map<String, String> regions() {
    Map<String, String> regions = new java.util.HashMap<>();
    java.util.regex.Pattern region =
        java.util.regex.Pattern.compile("// \\[START ([a-z-]+)\\](.*?)// \\[END \\1\\]", java.util.regex.Pattern.DOTALL);
    try (java.util.stream.Stream<Path> files = Files.walk(Path.of("src/examples/java"))) {
      for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
        java.util.regex.Matcher m = region.matcher(Files.readString(file));
        while (m.find()) {
          regions.put(m.group(1), m.group(2));
        }
      }
    } catch (java.io.IOException e) {
      throw new java.io.UncheckedIOException(e);
    }
    return regions;
  }

  @Test
  void eachRegionShowsTheCallOfItsPage() {
    for (String id : ids()) {
      String region = REGIONS.get(id);
      assertTrue(region != null, id + " has a region");
      // A call in a comment doesn't count.
      region = region.replaceAll("//[^\n]*", "");
      assertTrue(region.contains(call(id)), id + " shows " + call(id));
      for (String other : ids()) {
        if (!other.equals(id) && !mayAlsoShow(id, other) && !call(other).startsWith(call(id).substring(0, call(id).length() - 1))) {
          assertTrue(!region.contains(call(other)), id + " also shows " + call(other));
        }
      }
    }
  }

  /** Answers path with the operation's first success and its JSON example (none: an empty body). */
  void answer(PublicOpenAPI file, String method, String template, String path) {
    Operation operation = operation(file, method, template);
    for (Map.Entry<String, ApiResponse> entry : operation.getResponses().entrySet()) {
      if (!entry.getKey().startsWith("2")) {
        continue;
      }
      ApiResponse response = entry.getValue();
      MediaType json = response.getContent() == null ? null : response.getContent().get("application/json");
      String body = "";
      if (json != null && json.getExample() != null) {
        body = file.responseExample(method, template, entry.getKey(), "application/json", null);
      } else if (json != null && json.getExamples() != null && !json.getExamples().isEmpty()) {
        String first = json.getExamples().keySet().iterator().next();
        body = file.responseExample(method, template, entry.getKey(), "application/json", first);
      }
      server.route(path, Integer.parseInt(entry.getKey()), "text/plain", body);
      return;
    }
    throw new AssertionError("no success for " + method + " " + template);
  }

  private static Operation operation(PublicOpenAPI file, String method, String template) {
    PathItem item = file.model().getPaths().get(template);
    assertTrue(item != null, template + " is in the file");
    return item.readOperationsMap().get(PathItem.HttpMethod.valueOf(method));
  }

  /** The example sent exactly one request to path, with this method, and the file accepts it. */
  void sent(PublicOpenAPI file, String method, String path) {
    List<StubServer.Request> requests = new java.util.ArrayList<>();
    for (StubServer.Request request : server.requests()) {
      if (!request.path.equals(CdrsTest.TOKEN_PATH)) {
        requests.add(request);
      }
    }
    assertEquals(1, requests.size(), method + " " + path + ": one request, to this route only");
    StubServer.Request request = requests.get(0);
    assertEquals(path, request.path);
    assertEquals(method, request.method);
    file.assertValidRequest(
        request.method, request.path, request.query, request.contentType, request.body, sentHeaders(request, path));
  }

  /** The headers of headers(path) as the request sent them; each must hold the expected value. */
  private Map<String, String> sentHeaders(StubServer.Request request, String path) {
    Map<String, String> sent = new java.util.HashMap<>();
    for (Map.Entry<String, String> expected : headers(path).entrySet()) {
      String value = request.headers.get(expected.getKey().toLowerCase(java.util.Locale.ROOT));
      assertEquals(expected.getValue(), value, path + " header " + expected.getKey());
      sent.put(expected.getKey(), value);
    }
    return sent;
  }

  void check(PublicOpenAPI file, String method, String template, String path, Runnable example) {
    fresh();
    answer(file, method, template, path);
    example.run();
    sent(file, method, path);
  }
}
