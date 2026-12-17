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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.cdr.Quality;
import io.ubik.cdr.QualityBucket;
import io.ubik.cdr.QualityLeg;
import io.ubik.cdr.QualityLegSide;
import io.ubik.cdr.QualityPage;
import io.ubik.cdr.QualityState;
import io.ubik.internal.Json;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.cdrs().getQuality() and getQualityPage() against the public CDR
 * OpenAPI file: each request follows it, each example reads back without
 * losing a value, a measure the API leaves out stays null (never 0), and each
 * refusal becomes its exception.
 */
class QualityTest {

  private static final String QUALITY_TEMPLATE = "/api/v1/cdr/{id}/quality";
  private static final String PAGE_TEMPLATE = "/api/v1/cdr/{id}/quality/{leg_id}";
  private static final String QUALITY = "/api/v1/cdr/cdr-1/quality";
  private static final String PAGE = "/api/v1/cdr/cdr-1/quality/leg-1";

  private StubServer server;
  private UBIK client;
  private String qualityExample;
  private String pageExample;

  @BeforeEach
  void setUp() throws Exception {
    server = new StubServer();
    server.route(
        CdrsTest.TOKEN_PATH,
        200,
        "text/plain",
        PublicOpenAPI.AUTH.postResponseExample(CdrsTest.TOKEN_PATH, "200", null));
    client = CdrsTest.newClient(server);
    qualityExample =
        PublicOpenAPI.CDR.getResponseExample(QUALITY_TEMPLATE, "200", "application/json", null);
    pageExample =
        PublicOpenAPI.CDR.getResponseExample(PAGE_TEMPLATE, "200", "application/json", null);
  }

  @AfterEach
  void tearDown() {
    server.close();
  }

  @Test
  void getQualityFollowsTheContractAndKeepsEveryValue() {
    server.route(QUALITY, 200, "application/json", qualityExample);

    Quality quality = client.cdrs().getQuality("cdr-1");

    StubServer.Request request = server.requests(QUALITY).get(0);
    PublicOpenAPI.CDR.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(
        "login:" + TestKeys.ORG_ID + ":rw cdr:" + TestKeys.ORG_ID + ":r",
        CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).body, "scope"));
    CdrsTest.assertContains(
        JsonParser.parseString(qualityExample), Json.GSON.toJsonTree(quality), "$");
    assertEquals(QualityState.AVAILABLE, quality.getState());
    QualityLeg leg = quality.getLegs().get(0);
    assertEquals(QualityLegSide.CALLER, leg.getSide());
    assertEquals("PHONE", leg.getResource().getResourceType());
    // The example's loss_percent is 0: a measurement, read as 0, not as null.
    assertEquals(0.0, leg.getLossPercent());
    assertEquals(0L, leg.getLostPackets());
  }

  @Test
  void aLegWithoutSummaryHasNullMeasuresAndNoResource() {
    JsonObject quality = JsonParser.parseString(qualityExample).getAsJsonObject();
    JsonObject leg = quality.getAsJsonArray("legs").get(0).getAsJsonObject();
    leg.addProperty("complete", false);
    leg.add("loss_percent", null);
    leg.add("lost_packets", null);
    leg.add("jitter_milli", null);
    leg.add("resource", null);
    server.route(QUALITY, 200, "application/json", quality.toString());

    QualityLeg read = client.cdrs().getQuality("cdr-1").getLegs().get(0);

    assertEquals(false, read.getComplete());
    assertNull(read.getLossPercent());
    assertNull(read.getLostPackets());
    assertNull(read.getJitterMilli());
    assertNull(read.getResource());
  }

  @Test
  void expiredAndNoneAreAnswersWithoutLegs() {
    for (String state : new String[] {"EXPIRED", "NONE"}) {
      JsonObject quality = JsonParser.parseString(qualityExample).getAsJsonObject();
      quality.addProperty("state", state);
      quality.add("legs", new com.google.gson.JsonArray());
      // One path per answer: the stub server repeats a path's last answer.
      server.route("/api/v1/cdr/cdr-" + state + "/quality", 200, "application/json",
          quality.toString());

      Quality read = client.cdrs().getQuality("cdr-" + state);

      assertEquals(QualityState.valueOf(state), read.getState());
      assertTrue(read.getLegs().isEmpty());
    }
  }

  @Test
  void aValueThisLibraryDoesNotKnowIsKept() {
    JsonObject quality = JsonParser.parseString(qualityExample).getAsJsonObject();
    quality.addProperty("state", "PARTIAL");
    quality.getAsJsonArray("legs").get(0).getAsJsonObject().addProperty("side", "OBSERVER");
    server.route(QUALITY, 200, "application/json", quality.toString());

    Quality read = client.cdrs().getQuality("cdr-1");

    assertEquals(QualityState.UNRECOGNIZED, read.getState());
    assertEquals("PARTIAL", read.getStateValue());
    assertEquals(QualityLegSide.UNRECOGNIZED, read.getLegs().get(0).getSide());
    assertEquals("OBSERVER", read.getLegs().get(0).getSideValue());
  }

  @Test
  void getQualityRefusalsBecomeTheirExceptions() {
    String notFound =
        PublicOpenAPI.CDR.getResponseExample(QUALITY_TEMPLATE, "404", "text/plain", null);
    server.route("/api/v1/cdr/missing/quality", 404, "text/plain", notFound);
    NotFoundException e404 =
        assertThrows(NotFoundException.class, () -> client.cdrs().getQuality("missing"));
    assertEquals("HTTP 404: " + notFound, e404.getMessage());

    // The published 502 has no body.
    server.route(QUALITY, 502, "text/plain", "");
    UBIKException e502 = assertThrows(UBIKException.class, () -> client.cdrs().getQuality("cdr-1"));
    assertEquals(502, e502.getStatusCode());
    assertEquals("HTTP 502", e502.getMessage());
    assertEquals(server.requests(QUALITY).get(0).requestId, e502.getRequestId());

    server.route("/api/v1/cdr/forbidden/quality", 403, "text/plain", "forbidden");
    assertThrows(PermissionDeniedException.class, () -> client.cdrs().getQuality("forbidden"));
    server.route("/api/v1/cdr/forbidden/quality/leg-1", 403, "text/plain", "forbidden");
    assertThrows(
        PermissionDeniedException.class,
        () -> client.cdrs().getQualityPage("forbidden", "leg-1"));
  }

  @Test
  void aQualityPageWithoutArgumentsSendsNoPageNorSlice() {
    server.route(PAGE, 200, "application/json", pageExample);

    QualityPage page = client.cdrs().getQualityPage("cdr-1", "leg-1");

    StubServer.Request request = server.requests(PAGE).get(0);
    PublicOpenAPI.CDR.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(
        "login:" + TestKeys.ORG_ID + ":rw cdr:" + TestKeys.ORG_ID + ":r",
        CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).body, "scope"));
    CdrsTest.assertContains(JsonParser.parseString(pageExample), Json.GSON.toJsonTree(page), "$");
  }

  @Test
  void aQualityPageSendsThePageAndTheSlice() {
    server.route(PAGE, 200, "application/json", pageExample);
    server.route(PAGE, 200, "application/json", pageExample);

    client.cdrs().getQualityPage("cdr-1", "leg-1", 2);
    client.cdrs().getQualityPage("cdr-1", "leg-1", 0, 1000);

    StubServer.Request pageOnly = server.requests(PAGE).get(0);
    PublicOpenAPI.CDR.assertValidRequest("GET", pageOnly.path, pageOnly.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID + "&page=2", pageOnly.query);
    StubServer.Request both = server.requests(PAGE).get(1);
    PublicOpenAPI.CDR.assertValidRequest("GET", both.path, both.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID + "&page=0&bucket_milli=1000", both.query);
  }

  @Test
  void aSliceOutOfBoundsIsSentAsGivenAndTheRefusalComesBack() {
    server.route(PAGE, 400, "text/plain", "bucket_milli must be between 100 and 60000");

    UBIKException e =
        assertThrows(
            UBIKException.class, () -> client.cdrs().getQualityPage("cdr-1", "leg-1", 0, 50));

    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: bucket_milli must be between 100 and 60000", e.getMessage());
    assertEquals("org_id=" + TestKeys.ORG_ID + "&page=0&bucket_milli=50",
        server.requests(PAGE).get(0).query);
  }

  @Test
  void aNegativePageIsRefusedBeforeSending() {
    assertThrows(
        IllegalArgumentException.class, () -> client.cdrs().getQualityPage("cdr-1", "leg-1", -1));
    assertThrows(
        IllegalArgumentException.class,
        () -> client.cdrs().getQualityPage("cdr-1", "leg-1", -1, 250));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aSliceWithoutMeasureIsNullNotZero() {
    server.route(PAGE, 200, "application/json", pageExample);

    QualityPage page = client.cdrs().getQualityPage("cdr-1", "leg-1");

    // The example's first slice is measured; its second has neither measure.
    QualityBucket measured = page.getBuckets().get(0);
    assertEquals(40.0, measured.getJitterBufferMilli());
    assertEquals(1.2, measured.getNetworkMilli());
    QualityBucket empty = page.getBuckets().get(1);
    assertNull(empty.getJitterBufferMilli());
    assertNull(empty.getNetworkMilli());
    assertEquals(0, empty.getLost());
  }

  @Test
  void eachPublishedQualityPage404IsANotFoundException() {
    for (String name :
        new String[] {"cdr_not_found", "quality_expired", "leg_not_found", "page_not_found"}) {
      String body = PublicOpenAPI.CDR.getResponseExample(PAGE_TEMPLATE, "404", "text/plain", name);
      // One path per answer: the stub server repeats a path's last answer.
      server.route("/api/v1/cdr/cdr-1/quality/" + name, 404, "text/plain", body);
      NotFoundException e =
          assertThrows(
              NotFoundException.class, () -> client.cdrs().getQualityPage("cdr-1", name), name);
      assertEquals("HTTP 404: " + body, e.getMessage());
    }
    server.route(PAGE, 502, "text/plain", "");
    assertEquals(
        502,
        assertThrows(UBIKException.class, () -> client.cdrs().getQualityPage("cdr-1", "leg-1"))
            .getStatusCode());
  }

  @Test
  void anIdThatWouldChangeThePathIsRefusedBeforeSending() {
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.cdrs().getQuality(id));
      assertThrows(IllegalArgumentException.class, () -> client.cdrs().getQualityPage(id, "leg"));
      assertThrows(IllegalArgumentException.class, () -> client.cdrs().getQualityPage("cdr", id));
    }
    assertThrows(NullPointerException.class, () -> client.cdrs().getQuality(null));
    assertThrows(NullPointerException.class, () -> client.cdrs().getQualityPage("cdr", null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void idsAreEncodedInThePath() {
    server.route("/api/v1/cdr/a b/quality/l/1", 200, "application/json", pageExample);
    client.cdrs().getQualityPage("a b", "l/1");
    assertEquals(
        "/api/v1/cdr/a%20b/quality/l%2F1",
        server.requests("/api/v1/cdr/a b/quality/l/1").get(0).rawPath);
  }
}
