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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.cdr.Operator;
import io.ubik.internal.Json;
import io.ubik.moh.AddMohRequest;
import io.ubik.moh.AudioFile;
import io.ubik.moh.AudioFileType;
import io.ubik.moh.AudioFileUpdate;
import io.ubik.moh.GetMohResponse;
import io.ubik.moh.ListMohRequest;
import io.ubik.moh.ListMohResponse;
import io.ubik.moh.Moh;
import io.ubik.moh.MohSortField;
import io.ubik.moh.SystemAudioFile;
import io.ubik.moh.SystemAudioFileId;
import io.ubik.moh.UpdateMohRequest;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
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
 * client.moh() against the public music on hold OpenAPI file: every request is checked against
 * the file, and the answers are its examples.
 */
class MohTest {

  private static final String SEARCH = "/api/v1/moh/class/search";
  private static final String LIST = "/api/v1/moh/class/list";
  private static final String ADD = "/api/v1/moh/class";
  private static final String ONE = "/api/v1/moh/class/{moh_id}";
  private static final String M1 = "/api/v1/moh/class/moh-1";
  private static final String DEFAULT = "/api/v1/moh/class/default";
  private static final String SYSTEM = "/api/v1/moh/system-audio";
  private static final String JAZZ = "/api/v1/moh/system-audio/JAZZ";
  private static final String READ = "login:" + TestKeys.ORG_ID + ":rw";
  private static final String WRITE = "login:" + TestKeys.ORG_ID + ":rw moh:" + TestKeys.ORG_ID + ":rw";
  private static final PublicOpenAPI FILE = PublicOpenAPI.MOH;

  private StubServer server;
  private UBIK client;

  @TempDir Path dir;

  @BeforeEach
  void setUp() throws Exception {
    server = new StubServer();
    server.route(
        CdrsTest.TOKEN_PATH, 200, "text/plain",
        PublicOpenAPI.AUTH.postResponseExample(CdrsTest.TOKEN_PATH, "200", null));
    client = CdrsTest.newClient(server);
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

  private JsonObject sentUpdate(UpdateMohRequest request) {
    server.route(M1, 200, "text/plain", example("PATCH", ONE, "200"));
    client.moh().update("moh-1", request);
    List<StubServer.Request> sent = server.requests(M1);
    StubServer.Request last = sent.get(sent.size() - 1);
    FILE.assertValidRequest("PATCH", last.path, null, last.contentType, last.body);
    JsonObject body = JsonParser.parseString(last.body).getAsJsonObject();
    assertEquals(TestKeys.ORG_ID, body.remove("org_id").getAsString());
    assertEquals(1, body.size(), "only org_id and update are sent");
    return body.getAsJsonObject("update");
  }

  /** A WAV-like body of invented bytes, larger than one piece of the copy. */
  private static byte[] wav() {
    byte[] bytes = new byte[300_000];
    byte[] head = "RIFF\0\0\0\0WAVE".getBytes(StandardCharsets.US_ASCII);
    System.arraycopy(head, 0, bytes, 0, head.length);
    for (int i = head.length; i < bytes.length; i++) {
      bytes[i] = (byte) (i * 31);
    }
    return bytes;
  }

  // search

  @Test
  void searchFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", SEARCH, "200");
    server.route(SEARCH, 200, "text/plain", example);

    ListMohResponse found = client.moh().search(" hold ");

    StubServer.Request request = server.requests(SEARCH).get(0);
    assertEquals("GET", request.method);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID + "&q=%20hold%20", request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(found), "$");
    AudioFile file = found.getData().get(0).getAudioFileList().get(0).getAudioFile();
    assertEquals(AudioFileType.CUSTOM, file.getFileType());
    assertEquals("Hold music.wav", file.getFilename());
  }

  @Test
  void searchRefusesBeforeSendingAQTheAPIWouldFindEmpty() {
    for (String q : new String[] {"", " ", "\u0000", "\u0007\t\u001F", " 　\u0001"}) {
      assertThrows(IllegalArgumentException.class, () -> client.moh().search(q), "q=" + q);
    }
    assertThrows(NullPointerException.class, () -> client.moh().search(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aSearchWithoutTheLoginRightIsDenied() {
    server.route(SEARCH, 403, "text/plain", FILE.responseExample("GET", SEARCH, "403", "text/plain", null));
    assertThrows(PermissionDeniedException.class, () -> client.moh().search("hold"));
  }

  // list

  @Test
  void listWithoutARequestSendsEveryMusicOnHoldByDescriptionAscending100PerPage() {
    String example = example("POST", LIST, "200");
    server.route(LIST, 200, "text/plain", example);

    Page<GetMohResponse> page = client.moh().list();

    StubServer.Request request = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"list_query\":{\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"description\",\"is_ascending\":true},"
                + "\"limit\":{\"nb_per_page\":100,\"page\":1}}}"),
        JsonParser.parseString(request.body));
    assertEquals(READ, lastTokenScope());
    JsonObject wire = JsonParser.parseString(example).getAsJsonObject();
    assertEquals(wire.get("total").getAsLong(), page.getTotal());
    CdrsTest.assertContains(wire.getAsJsonArray("data"), Json.GSON.toJsonTree(page.getData()), "$.data");
  }

  @Test
  void listSendsEachFilterTheOrderAndThePage() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    client.moh().list(
        ListMohRequest.newBuilder()
            .setId(Operator.EQUAL, "moh-1", "default")
            .setDescription(Operator.NOT_EQUAL, "Hold music")
            .setCreationTimestampMilli(Operator.GREATER_OR_EQUAL, 1765000000000L)
            .setSort(MohSortField.CREATION_TIMESTAMP_MILLI, false)
            .setNbPerPage(10)
            .setPage(3)
            .build());

    StubServer.Request sent = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    JsonObject query = JsonParser.parseString(sent.body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"id\",\"operator\":\"=\",\"values\":[\"moh-1\",\"default\"]},"
                + "{\"field_name\":\"description\",\"operator\":\"!=\",\"values\":[\"Hold music\"]},"
                + "{\"field_name\":\"creation_timestamp_milli\",\"operator\":\">=\",\"values\":[\"1765000000000\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":false}"),
        query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":10,\"page\":3}"), query.get("limit"));
  }

  @Test
  void eachSortFieldIsAcceptedByTheContract() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    for (MohSortField field : MohSortField.values()) {
      client.moh().list(ListMohRequest.newBuilder().setSort(field, true).build());
    }
    List<StubServer.Request> requests = server.requests(LIST);
    assertEquals(MohSortField.values().length, requests.size());
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    }
  }

  @Test
  @Timeout(10) // a page number that never moves would walk forever
  void listWalksEveryPage() {
    JsonObject moh =
        JsonParser.parseString(example("POST", LIST, "200")).getAsJsonObject()
            .getAsJsonArray("data").get(0).getAsJsonObject();
    for (int p = 1; p <= 2; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p == 1 ? 2 : 1); i++) {
        JsonObject copy = moh.deepCopy();
        copy.addProperty("id", "moh-" + p + "-" + i);
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 3);
      server.route(LIST, 200, "text/plain", page.toString());
    }
    List<String> ids = new ArrayList<>();
    for (GetMohResponse m : client.moh().list(ListMohRequest.newBuilder().setNbPerPage(2).build()).iterateAll()) {
      ids.add(m.getId());
    }
    assertEquals(List.of("moh-1-0", "moh-1-1", "moh-2-0"), ids);
    List<StubServer.Request> sent = server.requests(LIST);
    assertEquals(2, sent.size());
    assertEquals(
        2,
        JsonParser.parseString(sent.get(1).body).getAsJsonObject().getAsJsonObject("list_query")
            .getAsJsonObject("limit").get("page").getAsInt());
  }

  @Test
  void theListRequestRefusesWhatTheAPIRefuses() {
    ListMohRequest.Builder builder = ListMohRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(NullPointerException.class, () -> builder.setId(Operator.EQUAL, "a", (String) null));
    assertThrows(NullPointerException.class, () -> builder.setDescription(null, "a"));
    assertThrows(NullPointerException.class, () -> builder.setCreationTimestampMilli(Operator.EQUAL, 1, (long[]) null));
    assertThrows(NullPointerException.class, () -> builder.setSort(null, true));
    ListMohRequest request = builder.build();
    assertEquals(MohSortField.DESCRIPTION, request.getSortField());
    assertTrue(request.getIsAscending());
    assertEquals(100, request.getNbPerPage());
    assertEquals(1, request.getPage());
  }

  @Test
  void aRefusedListKeepsItsStatus() {
    server.route(LIST, 400, "text/plain", "invalid field_name");
    UBIKException e = assertThrows(UBIKException.class, () -> client.moh().list());
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: invalid field_name", e.getMessage());
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", ONE, "200");
    server.route(M1, 200, "text/plain", example);

    GetMohResponse moh = client.moh().get("moh-1");

    StubServer.Request request = server.requests(M1).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(moh), "$");
  }

  @Test
  void theDefaultMusicOnHoldIsReadByItsId() {
    server.route(DEFAULT, 200, "text/plain", example("GET", ONE, "200"));
    client.moh().get(Moh.DEFAULT_ID);
    StubServer.Request request = server.requests(DEFAULT).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("default", Moh.DEFAULT_ID);
  }

  @Test
  void anUnknownFileTypeReadsAsUnrecognizedAndKeepsItsValue() {
    JsonObject example = JsonParser.parseString(example("GET", ONE, "200")).getAsJsonObject();
    example.getAsJsonArray("audio_file_list").get(0).getAsJsonObject().getAsJsonObject("audio_file")
        .addProperty("file_type", "SHARED");
    server.route(M1, 200, "text/plain", example.toString());

    AudioFile file = client.moh().get("moh-1").getAudioFileList().get(0).getAudioFile();

    assertEquals(AudioFileType.UNRECOGNIZED, file.getFileType());
    assertEquals("SHARED", file.getFileTypeValue());
  }

  @Test
  void aMissingMusicOnHoldIsANotFoundException() {
    server.route(M1, 404, "text/plain", "Moh does not exist");
    assertThrows(NotFoundException.class, () -> client.moh().get("moh-1"));
  }

  @Test
  void anIdThatIsNotOnePathSegmentIsRefusedBeforeSending() throws Exception {
    UpdateMohRequest change = UpdateMohRequest.newBuilder().setDescription("Store").build();
    Path out = dir.resolve("out.wav");
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.moh().get(id), id);
      assertThrows(IllegalArgumentException.class, () -> client.moh().update(id, change), id);
      assertThrows(IllegalArgumentException.class, () -> client.moh().remove(id), id);
      assertThrows(IllegalArgumentException.class, () -> client.moh().downloadSystemAudio(id, out), id);
      assertThrows(
          IllegalArgumentException.class,
          () -> client.moh().downloadSystemAudio(id, new ByteArrayOutputStream()), id);
    }
    assertThrows(NullPointerException.class, () -> client.moh().get(null));
    assertThrows(NullPointerException.class, () -> client.moh().update(null, change));
    assertThrows(NullPointerException.class, () -> client.moh().remove(null));
    assertThrows(NullPointerException.class, () -> client.moh().downloadSystemAudio((String) null, out));
    assertEquals(0, server.requests().size());
    assertFalse(Files.exists(out));
  }

  @Test
  void anIdIsSentAsOnePathSegment() {
    server.route("/api/v1/moh/class/a b", 200, "text/plain", example("GET", ONE, "200"));
    client.moh().get("a b");
    assertEquals("/api/v1/moh/class/a%20b", server.requests("/api/v1/moh/class/a b").get(0).rawPath);
  }

  // add

  @Test
  void addFollowsTheContractAndAsksForLoginAndTheMusicOnHoldRight() {
    String example = FILE.responseExample("POST", ADD, "201", "application/json", null);
    server.route(ADD, 201, "text/plain", example);

    GetMohResponse added = client.moh().add("Support line");

    StubServer.Request request = server.requests(ADD).get(0);
    assertEquals("POST", request.method);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString("{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"description\":\"Support line\"}"),
        JsonParser.parseString(request.body));
    assertEquals(WRITE, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(added), "$");
    assertTrue(added.getAudioFileList().isEmpty());
  }

  @Test
  void addRefusesNullBeforeSending() {
    assertThrows(NullPointerException.class, () -> client.moh().add((String) null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aMusicOnHoldAddedForAGroupSendsTheGroup() {
    server.route(ADD, 201, "text/plain", FILE.responseExample("POST", ADD, "201", "application/json", null));
    client.moh().add(AddMohRequest.newBuilder("Support line").setAuthGroupId("group-1").build());
    StubServer.Request request = server.requests(ADD).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"description\":\"Support line\",\"auth_group_id\":\"group-1\"}"),
        JsonParser.parseString(request.body));
  }

  @Test
  void aRefusedAddKeepsItsStatus() {
    server.route(ADD, 400, "text/plain", "field description cannot be empty");
    UBIKException e = assertThrows(UBIKException.class, () -> client.moh().add(" "));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: field description cannot be empty", e.getMessage());
  }

  @Test
  void anAddWithoutTheMusicOnHoldRightIsDenied() {
    server.route(
        ADD, 403, "text/plain", FILE.responseExample("POST", ADD, "403", "text/plain", "cannot_write_music_on_hold"));
    assertThrows(PermissionDeniedException.class, () -> client.moh().add("Support line"));
  }

  // update

  @Test
  void anUpdateFollowsTheContractAndNumbersTheFilesInPlayOrder() {
    String example = example("PATCH", ONE, "200");
    server.route(M1, 200, "text/plain", example);

    GetMohResponse updated =
        client.moh().update(
            "moh-1",
            UpdateMohRequest.newBuilder()
                .setDescription("Store")
                .setAudioFiles(
                    AudioFileUpdate.custom("file-greeting"),
                    AudioFileUpdate.system(SystemAudioFileId.JAZZ),
                    AudioFileUpdate.system("PIANO"))
                .setOwnerEmails("julie@example.com", "marc@example.com")
                .setOwnerAuthGroupIds("group-1", "group-2")
                .build());

    StubServer.Request request = server.requests(M1).get(0);
    assertEquals("PATCH", request.method);
    FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"update\":{"
                + "\"description\":{\"value\":\"Store\"},"
                + "\"audio_file_list\":{\"value\":["
                + "{\"audio_file\":{\"file_type\":\"CUSTOM\",\"id\":\"file-greeting\"},\"order\":1},"
                + "{\"audio_file\":{\"file_type\":\"SYSTEM\",\"id\":\"JAZZ\"},\"order\":2},"
                + "{\"audio_file\":{\"file_type\":\"SYSTEM\",\"id\":\"PIANO\"},\"order\":3}]},"
                + "\"owner_email_list\":{\"value\":[\"julie@example.com\",\"marc@example.com\"]},\"owner_auth_group_id_list\":{\"value\":[\"group-1\",\"group-2\"]}}}"),
        JsonParser.parseString(request.body));
    assertEquals(WRITE, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(updated), "$");
  }

  @Test
  void onlyThePartsSetAreSent() {
    assertEquals(new JsonObject(), sentUpdate(UpdateMohRequest.newBuilder().build()));
    assertEquals(
        JsonParser.parseString("{\"description\":{\"value\":\"Store\"}}"),
        sentUpdate(UpdateMohRequest.newBuilder().setDescription("Store").build()));
    assertEquals(
        JsonParser.parseString(
            "{\"audio_file_list\":{\"value\":[{\"audio_file\":{\"file_type\":\"SYSTEM\",\"id\":\"COUNTRY\"},\"order\":1}]}}"),
        sentUpdate(UpdateMohRequest.newBuilder().setAudioFiles(AudioFileUpdate.system(SystemAudioFileId.COUNTRY)).build()));
  }

  @Test
  void removingTheAudioFilesSendsAnEmptyListWithItsValue() {
    JsonObject empty = JsonParser.parseString("{\"audio_file_list\":{\"value\":[]}}").getAsJsonObject();
    assertEquals(empty, sentUpdate(UpdateMohRequest.newBuilder().removeAudioFiles().build()));
    assertEquals(empty, sentUpdate(UpdateMohRequest.newBuilder().setAudioFiles().build()));
    assertEquals(empty, sentUpdate(UpdateMohRequest.newBuilder().setAudioFiles(List.of()).build()));
  }

  @Test
  void aListReadIsRebuiltAndNumberedByPosition() {
    // The orders sent are the positions in the list, whatever orders were read (here 1, 3).
    JsonObject example = JsonParser.parseString(example("GET", ONE, "200")).getAsJsonObject();
    JsonArray files = new JsonArray();
    files.add(JsonParser.parseString(
        "{\"audio_file\":{\"file_type\":\"CUSTOM\",\"id\":\"file-a\",\"filename\":\"a.wav\"},\"order\":1}"));
    files.add(JsonParser.parseString(
        "{\"audio_file\":{\"file_type\":\"SYSTEM\",\"id\":\"CLASSICAL\",\"filename\":\"CLASSICAL\"},\"order\":3}"));
    example.add("audio_file_list", files);
    server.route(M1, 200, "text/plain", example.toString());

    List<AudioFileUpdate> rebuilt = new ArrayList<>();
    client.moh().get("moh-1").getAudioFileList().forEach(f -> rebuilt.add(AudioFileUpdate.of(f.getAudioFile())));
    rebuilt.add(AudioFileUpdate.custom("file-new"));

    assertEquals(
        JsonParser.parseString(
            "{\"audio_file_list\":{\"value\":["
                + "{\"audio_file\":{\"file_type\":\"CUSTOM\",\"id\":\"file-a\"},\"order\":1},"
                + "{\"audio_file\":{\"file_type\":\"SYSTEM\",\"id\":\"CLASSICAL\"},\"order\":2},"
                + "{\"audio_file\":{\"file_type\":\"CUSTOM\",\"id\":\"file-new\"},\"order\":3}]}}"),
        sentUpdate(UpdateMohRequest.newBuilder().setAudioFiles(rebuilt).build()));
  }

  @Test
  void anUnknownFileTypeReadIsCopiedAsItCame() {
    JsonObject example = JsonParser.parseString(example("GET", ONE, "200")).getAsJsonObject();
    example.getAsJsonArray("audio_file_list").get(0).getAsJsonObject().getAsJsonObject("audio_file")
        .addProperty("file_type", "SHARED");
    server.route(M1, 200, "text/plain", example.toString());
    AudioFile read = client.moh().get("moh-1").getAudioFileList().get(0).getAudioFile();

    AudioFileUpdate copy = AudioFileUpdate.of(read);

    assertEquals("SHARED", copy.getFileType());
    assertEquals(read.getId(), copy.getId());
  }

  @Test
  void eachFactoryKeepsItsTypeAndId() {
    assertFile(AudioFileUpdate.custom("file-1"), "CUSTOM", "file-1");
    for (SystemAudioFileId id : SystemAudioFileId.values()) {
      if (id != SystemAudioFileId.UNRECOGNIZED) {
        assertFile(AudioFileUpdate.system(id), "SYSTEM", id.getValue());
      }
    }
    assertFile(AudioFileUpdate.system("WALTZ"), "SYSTEM", "WALTZ");
  }

  private static void assertFile(AudioFileUpdate file, String type, String id) {
    assertEquals(type, file.getFileType());
    assertEquals(id, file.getId());
  }

  @Test
  void theUpdateRefusesNullAndUnrecognizedBeforeSending() {
    UpdateMohRequest.Builder builder = UpdateMohRequest.newBuilder();
    assertThrows(NullPointerException.class, () -> builder.setDescription(null));
    assertThrows(NullPointerException.class, () -> builder.setAudioFiles((AudioFileUpdate[]) null));
    assertThrows(NullPointerException.class, () -> builder.setAudioFiles((List<AudioFileUpdate>) null));
    assertThrows(NullPointerException.class, () -> builder.setAudioFiles(AudioFileUpdate.custom("a"), null));
    assertThrows(NullPointerException.class, () -> AudioFileUpdate.custom(null));
    assertThrows(NullPointerException.class, () -> AudioFileUpdate.system((String) null));
    assertThrows(NullPointerException.class, () -> AudioFileUpdate.system((SystemAudioFileId) null));
    assertThrows(NullPointerException.class, () -> AudioFileUpdate.of(null));
    assertThrows(IllegalArgumentException.class, () -> AudioFileUpdate.system(SystemAudioFileId.UNRECOGNIZED));
    assertThrows(NullPointerException.class, () -> client.moh().update("moh-1", null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aBuilderUsedAfterBuildDoesntChangeTheRequestBuilt() {
    UpdateMohRequest.Builder builder = UpdateMohRequest.newBuilder().setDescription("Store");
    UpdateMohRequest first = builder.build();
    builder.setDescription("Other").setAudioFiles(AudioFileUpdate.custom("file-1"));
    assertEquals(JsonParser.parseString("{\"description\":{\"value\":\"Store\"}}"), sentUpdate(first));
  }

  @Test
  void aRefusedUpdateKeepsItsStatus() {
    server.route(DEFAULT, 400, "text/plain", "Cannot rename the default MOH");
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.moh().update(Moh.DEFAULT_ID, UpdateMohRequest.newBuilder().setDescription("Store").build()));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: Cannot rename the default MOH", e.getMessage());
  }

  @Test
  void anUpdateOfAMissingMusicOnHoldOrWithoutTheRightIsRefused() {
    UpdateMohRequest change = UpdateMohRequest.newBuilder().setDescription("Store").build();
    server.route("/api/v1/moh/class/gone", 404, "text/plain", "Moh does not exist");
    assertThrows(NotFoundException.class, () -> client.moh().update("gone", change));
    server.route(
        M1, 403, "text/plain", FILE.responseExample("PATCH", ONE, "403", "text/plain", "cannot_write_music_on_hold"));
    assertThrows(PermissionDeniedException.class, () -> client.moh().update("moh-1", change));
  }

  @Test
  void aKeyWithoutTheRightIsRefusedAtTheTokenStep() throws Exception {
    StubServer fresh = new StubServer();
    try {
      fresh.route(CdrsTest.TOKEN_PATH, 400, "application/json", "{\"error\":\"invalid_scope\"}");
      UBIK other = CdrsTest.newClient(fresh);
      UBIKException e = assertThrows(UBIKException.class, () -> other.moh().add("Support line"));
      assertEquals(400, e.getStatusCode());
      assertTrue(e.getMessage().contains("invalid_scope"), e.getMessage());
      assertEquals(0, fresh.requests(ADD).size());
    } finally {
      fresh.close();
    }
  }

  // remove

  @Test
  void removeFollowsTheContractAndAsksForLoginAndTheMusicOnHoldRight() {
    // The service sends the JSON null as text/plain.
    server.route(M1, 200, "text/plain", "null");

    client.moh().remove("moh-1");

    StubServer.Request request = server.requests(M1).get(0);
    assertEquals("DELETE", request.method);
    FILE.assertValidRequest("DELETE", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(WRITE, lastTokenScope());
  }

  @Test
  void removingTheDefaultAMissingOneOrWithoutTheRightIsRefused() {
    server.route(DEFAULT, 400, "text/plain", "Cannot remove the default MOH");
    UBIKException e = assertThrows(UBIKException.class, () -> client.moh().remove(Moh.DEFAULT_ID));
    assertEquals(400, e.getStatusCode());
    server.route("/api/v1/moh/class/gone", 404, "text/plain", "Moh does not exist");
    assertThrows(NotFoundException.class, () -> client.moh().remove("gone"));
    server.route(
        M1, 403, "text/plain", FILE.responseExample("DELETE", ONE, "403", "text/plain", "cannot_write_music_on_hold"));
    assertThrows(PermissionDeniedException.class, () -> client.moh().remove("moh-1"));
  }

  // system music

  @Test
  void listSystemAudioFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", SYSTEM, "200");
    server.route(SYSTEM, 200, "text/plain", example);

    List<SystemAudioFile> files = client.moh().listSystemAudio();

    StubServer.Request request = server.requests(SYSTEM).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(files), "$");
    assertEquals(5, files.size());
    assertEquals(SystemAudioFileId.CLASSICAL, files.get(0).getId());
    assertThrows(UnsupportedOperationException.class, () -> files.set(0, files.get(0)));
  }

  @Test
  void aNewSystemMusicIsListedSetAndDownloadedByItsId() {
    server.route(SYSTEM, 200, "text/plain", "[{\"id\":\"WALTZ\",\"url\":\"/api/v1/moh/system-audio/WALTZ\"}]");
    SystemAudioFile waltz = client.moh().listSystemAudio().get(0);
    assertEquals(SystemAudioFileId.UNRECOGNIZED, waltz.getId());
    assertEquals("WALTZ", waltz.getIdValue());

    assertEquals(
        JsonParser.parseString(
            "{\"audio_file_list\":{\"value\":[{\"audio_file\":{\"file_type\":\"SYSTEM\",\"id\":\"WALTZ\"},\"order\":1}]}}"),
        sentUpdate(UpdateMohRequest.newBuilder().setAudioFiles(AudioFileUpdate.system(waltz.getIdValue())).build()));

    server.route("/api/v1/moh/system-audio/WALTZ", 200, "audio/wav", new byte[] {1, 2, 3});
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    client.moh().downloadSystemAudio(waltz.getIdValue(), out);
    assertArrayEquals(new byte[] {1, 2, 3}, out.toByteArray());
  }

  @Test
  void downloadsASystemMusicToAFileByteForByte() throws Exception {
    byte[] wav = wav();
    server.route(JAZZ, 200, "audio/wav", wav);
    Path path = dir.resolve("jazz.wav");
    Files.write(path, "an older file, longer than nothing".getBytes(StandardCharsets.UTF_8));

    client.moh().downloadSystemAudio(SystemAudioFileId.JAZZ, path);

    assertArrayEquals(wav, Files.readAllBytes(path));
    StubServer.Request request = server.requests(JAZZ).get(0);
    assertEquals("GET", request.method);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals("audio/wav", request.accept);
    assertEquals(READ, lastTokenScope());
  }

  @Test
  void downloadsASystemMusicToAStreamByteForByte() {
    byte[] wav = wav();
    server.route(JAZZ, 200, "audio/wav", wav);
    ByteArrayOutputStream out = new ByteArrayOutputStream();

    client.moh().downloadSystemAudio("JAZZ", out);

    assertArrayEquals(wav, out.toByteArray());
    assertEquals("audio/wav", server.requests(JAZZ).get(0).accept);
  }

  @Test
  void aMissingSystemMusicIsANotFoundExceptionAndLeavesNoFile() throws Exception {
    server.route(JAZZ, 404, "text/plain", "");
    Path path = dir.resolve("jazz.wav");
    Files.write(path, "an older file".getBytes(StandardCharsets.UTF_8));
    assertThrows(NotFoundException.class, () -> client.moh().downloadSystemAudio(SystemAudioFileId.JAZZ, path));
    assertFalse(Files.exists(path));
    assertThrows(NotFoundException.class, () -> client.moh().downloadSystemAudio("JAZZ", new ByteArrayOutputStream()));
  }

  @Test
  void anExpiredTokenIsRenewedOnceBeforeAnythingIsWritten() {
    server.route(JAZZ, 401, "text/plain", "Invalid access token");
    server.route(JAZZ, 200, "audio/wav", new byte[] {4, 5, 6});
    ByteArrayOutputStream out = new ByteArrayOutputStream();

    client.moh().downloadSystemAudio("JAZZ", out);

    assertArrayEquals(new byte[] {4, 5, 6}, out.toByteArray());
    assertEquals(2, server.requests(JAZZ).size());
    assertEquals(2, server.requests(CdrsTest.TOKEN_PATH).size());
  }

  @Test
  void theDownloadHasTheFileTimeoutWhateverTheClientsTimeout() throws Exception {
    UBIK quick =
        UBIKOptions.newBuilder()
            .setOrgId(TestKeys.ORG_ID)
            .setCredentials(TestKeys.credentials())
            .setHost(server.host())
            .setTimeout(java.time.Duration.ofMillis(300))
            .build()
            .getService();
    server.route(JAZZ, 200, "audio/wav", new byte[] {7, 8});
    server.delay(JAZZ, 800);
    ByteArrayOutputStream out = new ByteArrayOutputStream();

    quick.moh().downloadSystemAudio("JAZZ", out);

    assertArrayEquals(new byte[] {7, 8}, out.toByteArray());
  }

  @Test
  void aStreamThatFailsToWriteIsAUBIKException() {
    server.route(JAZZ, 200, "audio/wav", wav());
    OutputStream broken =
        new OutputStream() {
          @Override
          public void write(int b) throws IOException {
            throw new IOException("disk full");
          }

          @Override
          public void write(byte[] b, int off, int len) throws IOException {
            throw new IOException("disk full");
          }
        };
    UBIKException e = assertThrows(UBIKException.class, () -> client.moh().downloadSystemAudio("JAZZ", broken));
    assertTrue(e.getMessage().contains("Writing the file failed"), e.getMessage());
  }

  @Test
  void theDownloadRefusesNullAndUnrecognizedBeforeSending() {
    Path path = dir.resolve("x.wav");
    assertThrows(
        IllegalArgumentException.class, () -> client.moh().downloadSystemAudio(SystemAudioFileId.UNRECOGNIZED, path));
    assertThrows(
        IllegalArgumentException.class,
        () -> client.moh().downloadSystemAudio(SystemAudioFileId.UNRECOGNIZED, new ByteArrayOutputStream()));
    assertThrows(NullPointerException.class, () -> client.moh().downloadSystemAudio((SystemAudioFileId) null, path));
    assertThrows(NullPointerException.class, () -> client.moh().downloadSystemAudio("JAZZ", (Path) null));
    assertThrows(NullPointerException.class, () -> client.moh().downloadSystemAudio("JAZZ", (OutputStream) null));
    assertEquals(0, server.requests().size());
    assertFalse(Files.exists(path));
  }
}
