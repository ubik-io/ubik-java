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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.cdr.Operator;
import io.ubik.internal.Json;
import io.ubik.storage.AddFileRequest;
import io.ubik.storage.FileDescriptor;
import io.ubik.storage.FileSortField;
import io.ubik.storage.FileStorage;
import io.ubik.storage.ListFileRequest;
import io.ubik.storage.PublicGetFileResponse;
import io.ubik.storage.Status;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.storage() against the public files OpenAPI file: every request is
 * checked against the file, and the answers are its examples.
 */
class FilesTest {

  private static final String LIST = "/api/v1/storage/file/list";
  private static final String ADD = "/api/v1/storage/file";
  private static final String ONE = "/api/v1/storage/file/{id}";
  private static final String UPLOAD = "/api/v1/storage/upload";
  private static final String ID = "9e3c7a1f-5d2b-4c8e-a6f4-2b8d1e7c9a36";

  private WsServer server;
  private UBIK client;

  @BeforeEach
  void setUp() throws Exception {
    server = new WsServer();
    client = SubscriptionsTest.newClient(server);
  }

  @AfterEach
  void tearDown() {
    server.close();
  }

  private static String listExample() {
    return PublicOpenAPI.FILES.postResponseExample(LIST, "200", null);
  }

  @Test
  void listFollowsTheContractAndKeepsEveryValue() {
    server.route(LIST, 200, "application/json", listExample());

    Page<FileDescriptor> page = client.storage().list();

    WsServer.Request request = server.requests(LIST).get(0);
    PublicOpenAPI.FILES.assertValidRequest("POST", LIST, "application/json", request.text());
    JsonObject body = JsonParser.parseString(request.text()).getAsJsonObject();
    assertEquals(TestKeys.ORG_ID, body.get("org_id").getAsString());
    JsonObject query = body.getAsJsonObject("list_query");
    assertEquals("id", query.getAsJsonObject("sort").get("field_name").getAsString());
    assertTrue(query.getAsJsonObject("sort").get("is_ascending").getAsBoolean());
    assertEquals(100, query.getAsJsonObject("limit").get("nb_per_page").getAsInt());
    assertEquals(1, query.getAsJsonObject("limit").get("page").getAsInt());
    assertEquals(
        "login:" + TestKeys.ORG_ID + ":rw",
        CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).text(), "scope"));

    JsonObject expected = JsonParser.parseString(listExample()).getAsJsonObject();
    assertEquals(expected.get("total").getAsLong(), page.getTotal());
    JsonArray data = expected.getAsJsonArray("data");
    assertEquals(data.size(), page.getData().size());
    CdrsTest.assertContains(data.get(0), JsonParser.parseString(Json.GSON.toJson(page.getData().get(0))), "$");
  }

  @Test
  void listSendsTheFiltersTheSortAndThePage() {
    server.route(LIST, 200, "application/json", listExample());
    ListFileRequest.Builder builder =
        ListFileRequest.newBuilder()
            .setId(Operator.EQUAL, "a", "b")
            .setId(Operator.NOT_EQUAL, "c")
            .setSort(FileSortField.ID, false)
            .setNbPerPage(5)
            .setPage(3);
    ListFileRequest request = builder.build();
    builder.setId(Operator.EQUAL, "added after build");

    client.storage().list(request);

    String text = server.requests(LIST).get(0).text();
    PublicOpenAPI.FILES.assertValidRequest("POST", LIST, "application/json", text);
    JsonObject query = JsonParser.parseString(text).getAsJsonObject().getAsJsonObject("list_query");
    JsonArray operations = query.getAsJsonObject("filter").getAsJsonArray("operation_list");
    assertEquals(2, operations.size());
    assertEquals("id", operations.get(0).getAsJsonObject().get("field_name").getAsString());
    assertEquals(Operator.EQUAL.getValue(), operations.get(0).getAsJsonObject().get("operator").getAsString());
    assertEquals(
        "[\"a\",\"b\"]", operations.get(0).getAsJsonObject().get("values").toString());
    assertEquals(Operator.NOT_EQUAL.getValue(), operations.get(1).getAsJsonObject().get("operator").getAsString());
    assertFalse(query.getAsJsonObject("sort").get("is_ascending").getAsBoolean());
    assertEquals(5, query.getAsJsonObject("limit").get("nb_per_page").getAsInt());
    assertEquals(3, query.getAsJsonObject("limit").get("page").getAsInt());
    assertEquals(FileSortField.ID, request.getSortField());
    assertFalse(request.getIsAscending());
    assertEquals(5, request.getNbPerPage());
    assertEquals(3, request.getPage());
  }

  @Test
  void listGoesToTheNextPage() {
    JsonObject full = JsonParser.parseString(listExample()).getAsJsonObject();
    full.addProperty("total", 2);
    JsonArray one = new JsonArray();
    one.add(full.getAsJsonArray("data").get(0));
    full.add("data", one);
    server.route(LIST, 200, "application/json", full.toString());

    Page<FileDescriptor> page = client.storage().list(ListFileRequest.newBuilder().setNbPerPage(1).build());
    page.getNextPage();

    JsonObject second = JsonParser.parseString(server.requests(LIST).get(1).text()).getAsJsonObject();
    assertEquals(2, second.getAsJsonObject("list_query").getAsJsonObject("limit").get("page").getAsInt());
  }

  @Test
  void listRefusesAPageSizeOrPageOutOfRange() {
    assertThrows(IllegalArgumentException.class, () -> ListFileRequest.newBuilder().setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> ListFileRequest.newBuilder().setNbPerPage(101));
    ListFileRequest.newBuilder().setNbPerPage(1).setNbPerPage(100);
    assertThrows(IllegalArgumentException.class, () -> ListFileRequest.newBuilder().setPage(0));
    assertThrows(NullPointerException.class, () -> ListFileRequest.newBuilder().setId(null, "a"));
    assertThrows(NullPointerException.class, () -> ListFileRequest.newBuilder().setId(Operator.EQUAL, null));
    assertThrows(
        NullPointerException.class, () -> ListFileRequest.newBuilder().setId(Operator.EQUAL, "a", (String) null));
    assertThrows(NullPointerException.class, () -> ListFileRequest.newBuilder().setSort(null, true));
  }

  @Test
  void addFollowsTheContractAndKeepsEveryValue() {
    String example = PublicOpenAPI.FILES.postResponseExample(ADD, "201", null);
    server.route(ADD, 201, "application/json", example);

    FileDescriptor file =
        client.storage().add(
            AddFileRequest.newBuilder("Support menu greeting.wav", "AUDIO_FILE")
                .setShareWithScopes("extension:" + TestKeys.ORG_ID + ":r")
                .setShareWithUserIds("u1", "u2")
                .setMetadata("menu 2")
                .build());

    String text = server.requests(ADD).get(0).text();
    PublicOpenAPI.FILES.assertValidRequest("POST", ADD, "application/json", text);
    JsonObject body = JsonParser.parseString(text).getAsJsonObject();
    assertEquals(TestKeys.ORG_ID, body.get("org_id").getAsString());
    assertEquals("Support menu greeting.wav", body.get("filename").getAsString());
    assertEquals("AUDIO_FILE", body.get("context").getAsString());
    assertEquals("[\"extension:" + TestKeys.ORG_ID + ":r\"]", body.get("share_with_scope_list").toString());
    assertEquals("[\"u1\",\"u2\"]", body.get("share_with_user_id_list").toString());
    assertEquals("menu 2", body.get("metadata").getAsString());
    CdrsTest.assertContains(JsonParser.parseString(example), JsonParser.parseString(Json.GSON.toJson(file)), "$");
    assertEquals(Status.WAITING_FOR_UPLOAD, file.getStatus());
  }

  @Test
  void addSendsOnlyWhatIsSet() {
    server.route(ADD, 201, "application/json", PublicOpenAPI.FILES.postResponseExample(ADD, "201", null));
    AddFileRequest.Builder builder = AddFileRequest.newBuilder("a.pdf", "DOCUMENT");
    AddFileRequest request = builder.build();
    builder.setMetadata("set after build");

    client.storage().add(request);

    String text = server.requests(ADD).get(0).text();
    PublicOpenAPI.FILES.assertValidRequest("POST", ADD, "application/json", text);
    assertEquals(
        "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"filename\":\"a.pdf\",\"context\":\"DOCUMENT\"}", text);
  }

  @Test
  void addRefusesNulls() {
    assertThrows(NullPointerException.class, () -> AddFileRequest.newBuilder(null, "X"));
    assertThrows(NullPointerException.class, () -> AddFileRequest.newBuilder("a", null));
    AddFileRequest.Builder builder = AddFileRequest.newBuilder("a", "X");
    assertThrows(NullPointerException.class, () -> builder.setShareWithScopes((String[]) null));
    assertThrows(NullPointerException.class, () -> builder.setShareWithScopes("a", null));
    assertThrows(NullPointerException.class, () -> builder.setShareWithUserIds((String[]) null));
    assertThrows(NullPointerException.class, () -> builder.setShareWithUserIds((String) null));
    assertThrows(NullPointerException.class, () -> builder.setMetadata(null));
    assertThrows(NullPointerException.class, () -> client.storage().add(null));
    assertThrows(NullPointerException.class, () -> client.storage().list(null));
  }

  @Test
  void addCopiesTheArraysItIsGiven() {
    server.route(ADD, 201, "application/json", PublicOpenAPI.FILES.postResponseExample(ADD, "201", null));
    String[] ids = {"u1"};
    AddFileRequest request = AddFileRequest.newBuilder("a", "X").setShareWithUserIds(ids).build();
    ids[0] = "changed";
    client.storage().add(request);
    assertTrue(server.requests(ADD).get(0).text().contains("\"u1\""));
  }

  @Test
  void addAnswersEachRefusal() {
    server.route(ADD, 404, "text/plain", "Unknown user\n");
    assertSame(NotFoundException.class, assertThrows(UBIKException.class,
        () -> client.storage().add(AddFileRequest.newBuilder("a", "X").build())).getClass());
  }

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = PublicOpenAPI.FILES.getResponseExample(ONE, "200", "application/json", null);
    String id = JsonParser.parseString(example).getAsJsonObject().get("id").getAsString();
    server.route("/api/v1/storage/file/" + id, 200, "application/json", example);

    PublicGetFileResponse file = client.storage().get(id);

    WsServer.Request request = server.requests("/api/v1/storage/file/" + id).get(0);
    assertEquals("GET", request.method);
    PublicOpenAPI.FILES.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    CdrsTest.assertContains(JsonParser.parseString(example), JsonParser.parseString(Json.GSON.toJson(file)), "$");
    assertEquals(Status.DONE, file.getStatus());
  }

  @Test
  void anIdIsSentAsOnePathSegment() {
    server.route("/api/v1/storage/file/a b", 200, "application/json",
        PublicOpenAPI.FILES.getResponseExample(ONE, "200", "application/json", null));
    client.storage().get("a b");
    assertEquals("/api/v1/storage/file/a%20b", server.requests("/api/v1/storage/file/a b").get(0).rawPath);
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.storage().get(id));
      assertThrows(IllegalArgumentException.class, () -> client.storage().remove(id));
      assertThrows(IllegalArgumentException.class, () -> client.storage().upload(id, new byte[1]));
    }
  }

  @Test
  void getAnswersNotFound() {
    server.route("/api/v1/storage/file/" + ID, 404, "text/plain", "Not found\n");
    assertThrows(NotFoundException.class, () -> client.storage().get(ID));
  }

  @Test
  void removeFollowsTheContract() {
    server.route("/api/v1/storage/file/" + ID, 200, "application/json", "{}");
    client.storage().remove(ID);
    WsServer.Request request = server.requests("/api/v1/storage/file/" + ID).get(0);
    assertEquals("DELETE", request.method);
    PublicOpenAPI.FILES.assertValidRequest("DELETE", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
  }

  @Test
  void removeAnswersEachRefusal() {
    server.route("/api/v1/storage/file/" + ID, 404, "text/plain", "Not found\n");
    assertThrows(NotFoundException.class, () -> client.storage().remove(ID));
    // A file that isn't DONE is refused with a 404 and an empty body.
    server.route("/api/v1/storage/file/x", 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.storage().remove("x"));
  }

  @Test
  void uploadSendsTheContentAsOneMultipartPartWithItsHeaders() {
    server.route(UPLOAD, 200, "application/json", "{}");
    byte[] content = "RIFF fake audio".getBytes(StandardCharsets.UTF_8);

    client.storage().upload(ID, content);

    WsServer.Request request = server.requests(UPLOAD).get(0);
    assertEquals("POST", request.method);
    assertEquals(ID, request.header("FileID"));
    assertEquals(TestKeys.ORG_ID, request.header("OrgID"));
    String contentType = request.header("content-type");
    assertTrue(contentType.startsWith("multipart/form-data; boundary=ubik-"), contentType);
    String boundary = contentType.substring(contentType.indexOf("boundary=") + 9);
    PublicOpenAPI.FILES.assertValidRequest(
        "POST",
        UPLOAD,
        null,
        contentType,
        new String(request.body, StandardCharsets.ISO_8859_1),
        Map.of("FileID", ID, "OrgID", TestKeys.ORG_ID));
    byte[] head =
        ("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"file\"\r\n"
                + "Content-Type: application/octet-stream\r\n\r\n")
            .getBytes(StandardCharsets.US_ASCII);
    byte[] tail = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.US_ASCII);
    assertArrayEquals(head, Arrays.copyOfRange(request.body, 0, head.length));
    assertArrayEquals(content, Arrays.copyOfRange(request.body, head.length, head.length + content.length));
    assertArrayEquals(tail, Arrays.copyOfRange(request.body, head.length + content.length, request.body.length));
    assertEquals(
        "login:" + TestKeys.ORG_ID + ":rw",
        CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).text(), "scope"));
  }

  @Test
  void uploadAcceptsTheLimitExactlyAndRefusesOneByteMore() {
    server.route(UPLOAD, 200, "application/json", "{}");
    // The envelope: the boundary is "ubik-" and a 36-character UUID.
    int envelope =
        ("--ubik-" + "x".repeat(36) + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"file\"\r\n"
                + "Content-Type: application/octet-stream\r\n\r\n").length()
            + ("\r\n--ubik-" + "x".repeat(36) + "--\r\n").length();
    IllegalArgumentException over =
        assertThrows(IllegalArgumentException.class,
            () -> client.storage().upload(ID, new byte[FileStorage.UPLOAD_LIMIT_BYTES - envelope + 1]));
    assertEquals(
        "The upload is 104857601 bytes, multipart envelope included: the limit is 104857600", over.getMessage());
    assertTrue(server.requests(UPLOAD).isEmpty(), "nothing sent");

    client.storage().upload(ID, new byte[FileStorage.UPLOAD_LIMIT_BYTES - envelope]);
    assertEquals(FileStorage.UPLOAD_LIMIT_BYTES, server.requests(UPLOAD).get(0).body.length);
  }

  @Test
  void uploadHasTenMinutesWhateverTheClientsTimeout() throws Exception {
    UBIK quick =
        UBIKOptions.newBuilder()
            .setOrgId(TestKeys.ORG_ID)
            .setCredentials(TestKeys.credentials())
            .setHost(server.host())
            .setTimeout(java.time.Duration.ofMillis(300))
            .build()
            .getService();
    server.route(UPLOAD, 200, "application/json", "{}");
    server.delay(UPLOAD, 800);
    quick.storage().upload(ID, new byte[] {1});
    assertEquals(1, server.requests(UPLOAD).size());
  }

  @Test
  void uploadAnswersEachRefusal() {
    server.route(UPLOAD, 400, "text/plain", "Not WAITING_FOR_UPLOAD\n");
    server.route(UPLOAD, 403, "text/plain", "Forbidden\n");
    server.route(UPLOAD, 404, "text/plain", "Not found\n");
    server.route(UPLOAD, 413, "text/plain", "Too large\n");
    server.route(UPLOAD, 503, "text/plain", "");
    byte[] content = {1};
    UBIKException e400 = assertThrows(UBIKException.class, () -> client.storage().upload(ID, content));
    assertEquals(400, e400.getStatusCode());
    assertThrows(PermissionDeniedException.class, () -> client.storage().upload(ID, content));
    assertThrows(NotFoundException.class, () -> client.storage().upload(ID, content));
    assertEquals(413, assertThrows(UBIKException.class, () -> client.storage().upload(ID, content)).getStatusCode());
    assertEquals(503, assertThrows(UBIKException.class, () -> client.storage().upload(ID, content)).getStatusCode());
    assertThrows(NullPointerException.class, () -> client.storage().upload(ID, null));
  }

  @Test
  void anUnknownStatusIsKeptAsSent() {
    JsonObject file = JsonParser.parseString(PublicOpenAPI.FILES.getResponseExample(ONE, "200", "application/json", null))
        .getAsJsonObject();
    file.addProperty("status", "SOMETHING_NEW");
    file.add("share_with_scope_list", com.google.gson.JsonNull.INSTANCE);
    file.add("share_with_user_id_list", com.google.gson.JsonNull.INSTANCE);
    server.route("/api/v1/storage/file/" + ID, 200, "application/json", file.toString());
    PublicGetFileResponse read = client.storage().get(ID);
    assertEquals(Status.UNRECOGNIZED, read.getStatus());
    assertEquals("SOMETHING_NEW", read.getStatusValue());
    assertTrue(read.getShareWithScopeList().isEmpty());
    assertTrue(read.getShareWithUserIdList().isEmpty());
    assertThrows(UnsupportedOperationException.class, () -> read.getShareWithScopeList().add("x"));
    assertEquals(null, Status.fromValue(null));
    assertEquals(Status.UNSPECIFIED, Status.fromValue(""));
  }
}
