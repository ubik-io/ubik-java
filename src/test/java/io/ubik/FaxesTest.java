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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.cdr.Operator;
import io.ubik.fax.Direction;
import io.ubik.fax.FailureReason;
import io.ubik.fax.FaxResponse;
import io.ubik.fax.GetFaxDownloadResponse;
import io.ubik.fax.ListFaxRequest;
import io.ubik.fax.Status;
import io.ubik.internal.Json;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/**
 * client.faxes() against the public fax OpenAPI file: every request is checked against the file,
 * and the answers are its examples. A PDF download never sends the UBIK token to storage.
 */
class FaxesTest {

  private static final String LIST = "/api/v1/fax/list";
  private static final String ONE = "/api/v1/fax/{id}";
  private static final String DL = "/api/v1/fax/{id}/dl";
  private static final String F1 = "/api/v1/fax/fax-1";
  private static final String F1_DL = "/api/v1/fax/fax-1/dl";
  private static final String STORAGE = "/example-bucket/facture.pdf";
  private static final byte[] PDF = "%PDF-1.4 invented".getBytes(StandardCharsets.US_ASCII);
  private static final String READ = "login:" + TestKeys.ORG_ID + ":rw fax:" + TestKeys.ORG_ID + ":r";
  private static final String LINK = "fax:" + TestKeys.ORG_ID + ":r";
  private static final PublicOpenAPI FILE = PublicOpenAPI.FAX;

  @TempDir Path dir;

  private StubServer server;
  private UBIK client;

  @BeforeEach
  void setUp() throws Exception {
    server = new StubServer();
    server.route(
        CdrsTest.TOKEN_PATH, 200, "text/plain",
        PublicOpenAPI.AUTH.postResponseExample(CdrsTest.TOKEN_PATH, "200", null));
    client = CdrsTest.newClient(server);
    server.route(STORAGE, 200, "application/pdf", PDF);
  }

  @AfterEach
  void tearDown() {
    server.close();
  }

  private String lastTokenScope() {
    List<StubServer.Request> tokens = server.requests(CdrsTest.TOKEN_PATH);
    return CdrsTest.form(tokens.get(tokens.size() - 1).body, "scope");
  }

  private String example(String method, String path, String status) {
    return FILE.responseExample(method, path, status, "application/json", null);
  }

  private JsonObject sentQuery(Direction direction, ListFaxRequest request) {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    client.faxes().list(direction, request);
    List<StubServer.Request> sent = server.requests(LIST);
    StubServer.Request last = sent.get(sent.size() - 1);
    FILE.assertValidRequest("POST", last.path, null, last.contentType, last.body);
    return JsonParser.parseString(last.body).getAsJsonObject();
  }

  /** The published link example, pointed at the test server's storage path. */
  private String link() {
    JsonObject example = JsonParser.parseString(example("GET", DL, "200")).getAsJsonObject();
    String url = example.get("download_url").getAsString();
    example.addProperty("download_url", server.host() + STORAGE + url.substring(url.indexOf('?')));
    return example.toString();
  }

  // list

  @Test
  void listWithoutARequestSendsTheDirectionNewestFirst100PerPage() {
    String example = example("POST", LIST, "200");
    server.route(LIST, 200, "text/plain", example);

    Page<FaxResponse> page = client.faxes().list(Direction.SENT);

    StubServer.Request request = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"direction\":\"SENT\",\"list_query\":{"
                + "\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":false},"
                + "\"limit\":{\"nb_per_page\":100,\"page\":1}}}"),
        JsonParser.parseString(request.body));
    assertEquals(READ, lastTokenScope());
    JsonObject wire = JsonParser.parseString(example).getAsJsonObject();
    assertEquals(wire.get("total").getAsLong(), page.getTotal());
    CdrsTest.assertContains(wire.getAsJsonArray("data"), Json.GSON.toJsonTree(page.getData()), "$.data");
  }

  @Test
  void everyValueOfTheExamplesReadsBack() {
    server.route(LIST, 200, "text/plain", example("POST", LIST, "200"));
    List<FaxResponse> faxes = client.faxes().list(Direction.SENT).getData();

    FaxResponse inProgress = faxes.get(0);
    assertEquals(Direction.SENT, inProgress.getDirection());
    assertEquals(Status.IN_PROGRESS, inProgress.getStatus());
    assertEquals(FailureReason.UNSPECIFIED, inProgress.getFailureReason());
    assertEquals("", inProgress.getFailureReasonValue());
    assertEquals(30, inProgress.getPages());
    assertEquals(12, inProgress.getPagesComplete());
    assertEquals(0, inProgress.getCompletionTimestampMilli());
    assertEquals("Roger Tremblay", inProgress.getSentByUser().getFullname());
    assertEquals(FailureReason.NO_ANSWER, faxes.get(2).getFailureReason());
    assertEquals(Status.FAILED, faxes.get(2).getStatus());
    assertNull(faxes.get(3).getSentByUser(), "sent_by_user is null for a person no longer readable");
    assertEquals("julie@acme.example", faxes.get(3).getSentByEmail());
  }

  @Test
  void receivedIsSentAsItsDirection() {
    assertEquals("RECEIVED", sentQuery(Direction.RECEIVED, ListFaxRequest.newBuilder().build()).get("direction").getAsString());
  }

  @Test
  void listSendsEachFilterTheOrderAndThePage() {
    JsonObject query =
        sentQuery(
                Direction.SENT,
                ListFaxRequest.newBuilder()
                    .setCreationTimestampMilli(Operator.GREATER_OR_EQUAL, 1796000000000L)
                    .setCreationTimestampMilli(Operator.LESS, 1796700000000L)
                    .setStatus(Operator.EQUAL, Status.DONE, Status.FAILED)
                    .setPhoneNumberId(Operator.EQUAL, "number-1")
                    .setSrc(Operator.NOT_EQUAL, "+15145550123")
                    .setDst(Operator.EQUAL, "+14185550199", "+16135550142")
                    .setSentByEmail(Operator.EQUAL, "roger@acme.example")
                    .setIsAscending(true)
                    .setNbPerPage(10)
                    .setPage(3)
                    .build())
            .getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"creation_timestamp_milli\",\"operator\":\">=\",\"values\":[\"1796000000000\"]},"
                + "{\"field_name\":\"creation_timestamp_milli\",\"operator\":\"<\",\"values\":[\"1796700000000\"]},"
                + "{\"field_name\":\"status\",\"operator\":\"=\",\"values\":[\"DONE\",\"FAILED\"]},"
                + "{\"field_name\":\"phone_number_id\",\"operator\":\"=\",\"values\":[\"number-1\"]},"
                + "{\"field_name\":\"src\",\"operator\":\"!=\",\"values\":[\"+15145550123\"]},"
                + "{\"field_name\":\"dst\",\"operator\":\"=\",\"values\":[\"+14185550199\",\"+16135550142\"]},"
                + "{\"field_name\":\"sent_by_email\",\"operator\":\"=\",\"values\":[\"roger@acme.example\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":true}"),
        query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":10,\"page\":3}"), query.get("limit"));
  }

  @Test
  @Timeout(10) // a page number that never moves would walk forever
  void listWalksEveryPage() {
    JsonObject fax =
        JsonParser.parseString(example("POST", LIST, "200")).getAsJsonObject()
            .getAsJsonArray("data").get(1).getAsJsonObject();
    for (int p = 1; p <= 2; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p == 1 ? 2 : 1); i++) {
        JsonObject copy = fax.deepCopy();
        copy.addProperty("id", "fax-" + p + "-" + i);
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 3);
      server.route(LIST, 200, "text/plain", page.toString());
    }
    List<String> ids = new ArrayList<>();
    for (FaxResponse f :
        client.faxes().list(Direction.RECEIVED, ListFaxRequest.newBuilder().setNbPerPage(2).build()).iterateAll()) {
      ids.add(f.getId());
    }
    assertEquals(List.of("fax-1-0", "fax-1-1", "fax-2-0"), ids);
    List<StubServer.Request> sent = server.requests(LIST);
    assertEquals(2, sent.size());
    JsonObject second = JsonParser.parseString(sent.get(1).body).getAsJsonObject();
    assertEquals("RECEIVED", second.get("direction").getAsString(), "the direction stays on every page");
    assertEquals(2, second.getAsJsonObject("list_query").getAsJsonObject("limit").get("page").getAsInt());
  }

  @Test
  void anUnknownDirectionOrStatusIsRefusedBeforeSending() {
    assertThrows(IllegalArgumentException.class, () -> client.faxes().list(Direction.UNRECOGNIZED));
    assertThrows(NullPointerException.class, () -> client.faxes().list(null));
    assertThrows(NullPointerException.class, () -> client.faxes().list(Direction.SENT, null));
    ListFaxRequest.Builder builder = ListFaxRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setStatus(Operator.EQUAL, Status.UNRECOGNIZED));
    assertThrows(IllegalArgumentException.class, () -> builder.setStatus(Operator.EQUAL, Status.DONE, Status.UNRECOGNIZED));
    assertThrows(NullPointerException.class, () -> builder.setStatus(Operator.EQUAL, null));
    assertThrows(NullPointerException.class, () -> builder.setStatus(null, Status.DONE));
    assertEquals(0, server.requests().size());
  }

  @Test
  void theListRequestRefusesWhatTheAPIRefuses() {
    ListFaxRequest.Builder builder = ListFaxRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(NullPointerException.class, () -> builder.setCreationTimestampMilli(null, 1));
    assertThrows(NullPointerException.class, () -> builder.setPhoneNumberId(Operator.EQUAL, null));
    assertThrows(NullPointerException.class, () -> builder.setSrc(Operator.EQUAL, "a", (String) null));
    assertThrows(NullPointerException.class, () -> builder.setDst(null, "a"));
    assertThrows(NullPointerException.class, () -> builder.setSentByEmail(Operator.EQUAL, "a", (String[]) null));
    ListFaxRequest request = builder.build();
    assertFalse(request.getIsAscending());
    assertEquals(100, request.getNbPerPage());
    assertEquals(1, request.getPage());
  }

  @Test
  void aRequestIsntChangedByItsBuilderAfterBuild() {
    ListFaxRequest.Builder builder = ListFaxRequest.newBuilder().setSrc(Operator.EQUAL, "+15145550123");
    ListFaxRequest first = builder.build();
    builder.setDst(Operator.EQUAL, "+14185550199");
    assertEquals(
        1,
        sentQuery(Direction.SENT, first).getAsJsonObject("list_query").getAsJsonObject("filter")
            .getAsJsonArray("operation_list").size());
  }

  @Test
  void aRefusedListKeepsItsStatus() {
    server.route(LIST, 400, "text/plain", "the period is longer than 93 days");
    UBIKException e = assertThrows(UBIKException.class, () -> client.faxes().list(Direction.SENT));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: the period is longer than 93 days", e.getMessage());
  }

  @Test
  void aListWithoutTheRightIsDenied() {
    server.route(LIST, 403, "text/plain", "You need scope 'fax:" + TestKeys.ORG_ID + ":r' to perform this request");
    assertThrows(PermissionDeniedException.class, () -> client.faxes().list(Direction.SENT));
  }

  @Test
  void aKeyWithoutTheRightIsRefusedAtTheTokenStep() throws Exception {
    StubServer fresh = new StubServer();
    try {
      fresh.route(CdrsTest.TOKEN_PATH, 400, "application/json", "{\"error\":\"invalid_scope\"}");
      UBIK other = CdrsTest.newClient(fresh);
      UBIKException e = assertThrows(UBIKException.class, () -> other.faxes().get("fax-1"));
      assertEquals(400, e.getStatusCode());
      assertTrue(e.getMessage().contains("invalid_scope"), e.getMessage());
      assertEquals(0, fresh.requests(F1).size());
    } finally {
      fresh.close();
    }
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", ONE, "200");
    server.route(F1, 200, "text/plain", example);

    FaxResponse fax = client.faxes().get("fax-1");

    StubServer.Request request = server.requests(F1).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(fax), "$");
  }

  @Test
  void aMissingFaxIsANotFoundException() {
    server.route(F1, 404, "text/plain", FILE.responseExample("GET", ONE, "404", "text/plain", null));
    assertThrows(NotFoundException.class, () -> client.faxes().get("fax-1"));
  }

  @Test
  void anIdThatIsNotOnePathSegmentIsRefusedBeforeSending() {
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.faxes().get(id), id);
      assertThrows(IllegalArgumentException.class, () -> client.faxes().getPdfLink(id), id);
      assertThrows(IllegalArgumentException.class, () -> client.faxes().downloadPdf(id, new ByteArrayOutputStream()), id);
    }
    assertThrows(NullPointerException.class, () -> client.faxes().get(null));
    assertThrows(NullPointerException.class, () -> client.faxes().getPdfLink(null));
    assertThrows(NullPointerException.class, () -> client.faxes().downloadPdf("fax-1", (Path) null));
    assertThrows(NullPointerException.class, () -> client.faxes().downloadPdf("fax-1", (java.io.OutputStream) null));
    assertEquals(0, server.requests().size());
  }

  // PDF link and download

  @Test
  void theLinkFollowsTheContractAndAsksOnlyForTheFaxRight() {
    String example = example("GET", DL, "200");
    server.route(F1_DL, 200, "text/plain", example);

    GetFaxDownloadResponse link = client.faxes().getPdfLink("fax-1");

    StubServer.Request request = server.requests(F1_DL).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(LINK, lastTokenScope());
    assertEquals(
        JsonParser.parseString(example).getAsJsonObject().get("download_url").getAsString(),
        link.getDownloadUrl());
  }

  @Test
  void aLinkWithoutAUrlIsRefused() {
    String[] bodies = {"{\"download_url\":\"\"}", "{}"};
    for (int i = 0; i < bodies.length; i++) {
      String id = "fax-empty-" + i;
      server.route("/api/v1/fax/" + id + "/dl", 200, "text/plain", bodies[i]);
      UBIKException e = assertThrows(UBIKException.class, () -> client.faxes().getPdfLink(id), bodies[i]);
      assertEquals("The response has no download_url", e.getMessage());
    }
  }

  @Test
  void aDeletedPdfIsA409WithTheAPIsText() throws Exception {
    String text = FILE.responseExample("GET", DL, "409", "text/plain", null);
    server.route(F1_DL, 409, "text/plain", text);
    for (int i = 0; i < 2; i++) {
      UBIKException e =
          assertThrows(
              UBIKException.class,
              i == 0
                  ? () -> client.faxes().getPdfLink("fax-1")
                  : () -> client.faxes().downloadPdf("fax-1", new ByteArrayOutputStream()));
      assertEquals(409, e.getStatusCode());
      assertEquals("HTTP 409: " + text, e.getMessage());
    }
    Path file = dir.resolve("fax.pdf");
    assertThrows(UBIKException.class, () -> client.faxes().downloadPdf("fax-1", file));
    assertFalse(Files.exists(file), "no file is created when there is no link");
  }

  @Test
  void aMissingFaxOnTheLinkOrTheDownloadIsANotFoundException() {
    server.route(F1_DL, 404, "text/plain", "fax not found");
    assertThrows(NotFoundException.class, () -> client.faxes().getPdfLink("fax-1"));
    assertThrows(NotFoundException.class, () -> client.faxes().downloadPdf("fax-1", dir.resolve("fax.pdf")));
    assertThrows(NotFoundException.class, () -> client.faxes().downloadPdf("fax-1", new ByteArrayOutputStream()));
    assertFalse(Files.exists(dir.resolve("fax.pdf")));
  }

  @Test
  void anExistingFileIsLeftAsItWasWhenThereIsNoLink() throws Exception {
    server.route(F1_DL, 409, "text/plain", "the fax's PDF was deleted");
    Path file = dir.resolve("fax.pdf");
    byte[] before = "an earlier copy".getBytes(StandardCharsets.US_ASCII);
    Files.write(file, before);
    assertThrows(UBIKException.class, () -> client.faxes().downloadPdf("fax-1", file));
    assertArrayEquals(before, Files.readAllBytes(file), "the link is asked for before the file is opened");
  }

  @Test
  void downloadsThePdfToAFileWithoutTheToken() throws Exception {
    server.route(F1_DL, 200, "text/plain", link());
    Path file = dir.resolve("fax.pdf");
    client.faxes().downloadPdf("fax-1", file);
    assertArrayEquals(PDF, Files.readAllBytes(file));
    assertNull(server.requests(STORAGE).get(0).authorization, "no UBIK token to storage");
  }

  @Test
  void downloadsThePdfToAStreamAskingForANewLinkEachTime() {
    server.route(F1_DL, 200, "text/plain", link());
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    client.faxes().downloadPdf("fax-1", out);
    assertArrayEquals(PDF, out.toByteArray());
    client.faxes().downloadPdf("fax-1", new ByteArrayOutputStream());
    assertEquals(2, server.requests(F1_DL).size());
    assertNull(server.requests(STORAGE).get(0).authorization, "no UBIK token to storage");
  }

  @Test
  void aLinkTheClientCantUseLeavesNoFile() throws Exception {
    server.route(F1_DL, 200, "text/plain", "{\"download_url\":\"not a url\"}");
    Path file = dir.resolve("fax.pdf");
    assertThrows(RuntimeException.class, () -> client.faxes().downloadPdf("fax-1", file));
    assertFalse(Files.exists(file));
  }

  @Test
  void aStorageRefusalLeavesNoFile() throws Exception {
    StubServer storage = new StubServer();
    try {
      storage.route(STORAGE, 403, "application/xml", "<Error>SignatureDoesNotMatch</Error>");
      server.route(F1_DL, 200, "text/plain", "{\"download_url\":\"" + storage.host() + STORAGE + "?X-Goog-Signature=x\"}");
      Path file = dir.resolve("fax.pdf");
      UBIKException e = assertThrows(UBIKException.class, () -> client.faxes().downloadPdf("fax-1", file));
      assertEquals(403, e.getStatusCode());
      assertFalse(Files.exists(file));
    } finally {
      storage.close();
    }
  }
}
