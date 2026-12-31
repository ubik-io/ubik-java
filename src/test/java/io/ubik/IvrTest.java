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

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.cdr.Operator;
import io.ubik.internal.Json;
import io.ubik.ivr.AddIvrRequest;
import io.ubik.ivr.GetIvrResponse;
import io.ubik.ivr.IncomingCallsUpdate;
import io.ubik.ivr.IvrSortField;
import io.ubik.ivr.IvrTransferConfig;
import io.ubik.ivr.Language;
import io.ubik.ivr.ListIvrRequest;
import io.ubik.ivr.ListIvrResponse;
import io.ubik.ivr.TransferConfig;
import io.ubik.ivr.TransferType;
import io.ubik.ivr.UpdateIvrRequest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * client.ivr() against the public virtual receptionist OpenAPI file: every request is checked
 * against the file, and the answers are its examples.
 */
class IvrTest {

  private static final String SEARCH = "/api/v1/ivr/search";
  private static final String LIST = "/api/v1/ivr/list";
  private static final String ADD = "/api/v1/ivr";
  private static final String ONE = "/api/v1/ivr/{ivr_id}";
  private static final String I1 = "/api/v1/ivr/ivr-1";
  private static final String READ = "login:" + TestKeys.ORG_ID + ":rw";
  private static final String WRITE = "login:" + TestKeys.ORG_ID + ":rw ivr:" + TestKeys.ORG_ID + ":rw";
  private static final PublicOpenAPI FILE = PublicOpenAPI.IVR;

  private StubServer server;
  private UBIK client;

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

  private static JsonObject updateOf(StubServer.Request request) {
    JsonObject body = JsonParser.parseString(request.body).getAsJsonObject();
    assertEquals(TestKeys.ORG_ID, body.remove("org_id").getAsString());
    assertEquals(1, body.size(), "only org_id and update are sent");
    return body.getAsJsonObject("update");
  }

  private JsonObject sentUpdate(UpdateIvrRequest request) {
    server.route(I1, 200, "text/plain", example("PATCH", ONE, "200"));
    client.ivr().update("ivr-1", request);
    List<StubServer.Request> sent = server.requests(I1);
    StubServer.Request last = sent.get(sent.size() - 1);
    FILE.assertValidRequest("PATCH", last.path, null, last.contentType, last.body);
    return updateOf(last);
  }

  // search

  @Test
  void searchFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", SEARCH, "200");
    server.route(SEARCH, 200, "text/plain", example);

    ListIvrResponse found = client.ivr().search(" menu ");

    StubServer.Request request = server.requests(SEARCH).get(0);
    assertEquals("GET", request.method);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID + "&q=%20menu%20", request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(found), "$");
  }

  @Test
  void searchRefusesBeforeSendingAQTheAPIWouldFindEmpty() {
    for (String q : new String[] {"", " ", "\u0000", "\u0007\t\u001F", " 　\u0001"}) {
      assertThrows(IllegalArgumentException.class, () -> client.ivr().search(q), "q=" + q);
    }
    assertThrows(NullPointerException.class, () -> client.ivr().search(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aRefusedSearchKeepsItsStatus() {
    server.route(SEARCH, 400, "text/plain", "field q cannot be empty");
    UBIKException e = assertThrows(UBIKException.class, () -> client.ivr().search("menu"));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: field q cannot be empty", e.getMessage());
  }

  @Test
  void aSearchWithoutTheLoginRightIsDenied() {
    server.route(SEARCH, 403, "text/plain", FILE.responseExample("GET", SEARCH, "403", "text/plain", null));
    assertThrows(PermissionDeniedException.class, () -> client.ivr().search("menu"));
  }

  // list

  @Test
  void listWithoutARequestSendsEveryReceptionistByCreationTimeAscending100PerPage() {
    String example = example("POST", LIST, "200");
    server.route(LIST, 200, "text/plain", example);

    Page<GetIvrResponse> page = client.ivr().list();

    StubServer.Request request = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"list_query\":{\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":true},"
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
    client.ivr().list(
        ListIvrRequest.newBuilder()
            .setId(Operator.EQUAL, "ivr-1", "ivr-2")
            .setDescription(Operator.NOT_EQUAL, "Main menu")
            .setCreationTimestampMilli(Operator.LESS, 1765000000000L)
            .setSort(IvrSortField.DESCRIPTION, false)
            .setNbPerPage(100)
            .setPage(2)
            .build());

    StubServer.Request sent = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    JsonObject query = JsonParser.parseString(sent.body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"id\",\"operator\":\"=\",\"values\":[\"ivr-1\",\"ivr-2\"]},"
                + "{\"field_name\":\"description\",\"operator\":\"!=\",\"values\":[\"Main menu\"]},"
                + "{\"field_name\":\"creation_timestamp_milli\",\"operator\":\"<\",\"values\":[\"1765000000000\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(JsonParser.parseString("{\"field_name\":\"description\",\"is_ascending\":false}"), query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":100,\"page\":2}"), query.get("limit"));
  }

  @Test
  void eachSortFieldIsAcceptedByTheContract() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    for (IvrSortField field : IvrSortField.values()) {
      client.ivr().list(ListIvrRequest.newBuilder().setSort(field, true).build());
    }
    List<StubServer.Request> requests = server.requests(LIST);
    assertEquals(IvrSortField.values().length, requests.size());
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    }
  }

  @Test
  @Timeout(10) // a page number that never moves would walk forever
  void listWalksEveryPage() {
    JsonObject ivr =
        JsonParser.parseString(example("POST", LIST, "200")).getAsJsonObject()
            .getAsJsonArray("data").get(0).getAsJsonObject();
    for (int p = 1; p <= 2; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p == 1 ? 2 : 1); i++) {
        JsonObject copy = ivr.deepCopy();
        copy.addProperty("id", "ivr-" + p + "-" + i);
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 3);
      server.route(LIST, 200, "text/plain", page.toString());
    }
    List<String> ids = new ArrayList<>();
    for (GetIvrResponse r : client.ivr().list(ListIvrRequest.newBuilder().setNbPerPage(2).build()).iterateAll()) {
      ids.add(r.getId());
    }
    assertEquals(List.of("ivr-1-0", "ivr-1-1", "ivr-2-0"), ids);
    List<StubServer.Request> sent = server.requests(LIST);
    assertEquals(2, sent.size());
    assertEquals(
        2,
        JsonParser.parseString(sent.get(1).body).getAsJsonObject().getAsJsonObject("list_query")
            .getAsJsonObject("limit").get("page").getAsInt());
  }

  @Test
  void theListRequestRefusesWhatTheAPIRefuses() {
    ListIvrRequest.Builder builder = ListIvrRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(NullPointerException.class, () -> builder.setId(Operator.EQUAL, "a", (String) null));
    assertThrows(NullPointerException.class, () -> builder.setDescription(null, "a"));
    assertThrows(NullPointerException.class, () -> builder.setCreationTimestampMilli(Operator.EQUAL, 1, (long[]) null));
    assertThrows(NullPointerException.class, () -> builder.setSort(null, true));
    ListIvrRequest request = builder.build();
    assertEquals(IvrSortField.CREATION_TIMESTAMP_MILLI, request.getSortField());
    assertTrue(request.getIsAscending());
    assertEquals(100, request.getNbPerPage());
    assertEquals(1, request.getPage());
  }

  @Test
  void aListBuilderUsedAfterBuildDoesntChangeTheRequestBuilt() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    ListIvrRequest.Builder builder = ListIvrRequest.newBuilder().setDescription(Operator.EQUAL, "Main menu");
    ListIvrRequest first = builder.build();
    builder.setId(Operator.EQUAL, "ivr-1").setSort(IvrSortField.ID, false).setNbPerPage(5);
    client.ivr().list(first);
    JsonObject query =
        JsonParser.parseString(server.requests(LIST).get(0).body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString("[{\"field_name\":\"description\",\"operator\":\"=\",\"values\":[\"Main menu\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":true}"), query.get("sort"));
    assertEquals(100, query.getAsJsonObject("limit").get("nb_per_page").getAsInt());
  }

  @Test
  void aRefusedListKeepsItsStatus() {
    server.route(LIST, 400, "text/plain", "invalid field_name");
    UBIKException e = assertThrows(UBIKException.class, () -> client.ivr().list());
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: invalid field_name", e.getMessage());
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", ONE, "200");
    server.route(I1, 200, "text/plain", example);

    GetIvrResponse ivr = client.ivr().get("ivr-1");

    StubServer.Request request = server.requests(I1).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(ivr), "$");
    JsonObject wire = JsonParser.parseString(example).getAsJsonObject();
    assertEquals(Language.fromValue(wire.get("language").getAsString()), ivr.getLanguage());
    assertEquals(
        TransferType.fromValue(
            wire.getAsJsonObject("incoming_calls").getAsJsonObject("one").get("type").getAsString()),
        ivr.getIncomingCalls().getOne().getType());
  }

  @Test
  void eachKeyIsReadFromItsOwnField() {
    JsonObject example = JsonParser.parseString(example("GET", ONE, "200")).getAsJsonObject();
    JsonObject keys = example.getAsJsonObject("incoming_calls");
    String[] names = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "star", "pound"};
    for (int i = 0; i < names.length; i++) {
      JsonObject key = new JsonObject();
      key.addProperty("type", "IVR");
      key.add("destination_extension", JsonNull.INSTANCE);
      JsonObject destination = new JsonObject();
      destination.addProperty("id", "ivr-key-" + i);
      destination.addProperty("description", "");
      key.add("destination_ivr", destination);
      keys.add(names[i], key);
    }
    server.route(I1, 200, "text/plain", example.toString());
    io.ubik.ivr.IncomingCalls calls = client.ivr().get("ivr-1").getIncomingCalls();
    TransferConfig[] read = {
      calls.getZero(), calls.getOne(), calls.getTwo(), calls.getThree(), calls.getFour(), calls.getFive(),
      calls.getSix(), calls.getSeven(), calls.getEight(), calls.getNine(), calls.getStar(), calls.getPound()
    };
    for (int i = 0; i < names.length; i++) {
      assertEquals("ivr-key-" + i, read[i].getDestinationIvr().getId(), names[i]);
      assertNull(read[i].getDestinationExtension(), names[i]);
    }
  }

  @Test
  void anUnknownTypeOrLanguageReadsAsUnrecognizedAndKeepsItsValue() {
    JsonObject example = JsonParser.parseString(example("GET", ONE, "200")).getAsJsonObject();
    example.addProperty("language", "es");
    example.getAsJsonObject("after_audio_file_settings").getAsJsonObject("on_audio_complete")
        .addProperty("type", "QUEUE");
    server.route(I1, 200, "text/plain", example.toString());

    GetIvrResponse ivr = client.ivr().get("ivr-1");

    assertEquals(Language.UNRECOGNIZED, ivr.getLanguage());
    assertEquals("es", ivr.getLanguageValue());
    TransferConfig end = ivr.getAfterAudioFileSettings().getOnAudioComplete();
    assertEquals(TransferType.UNRECOGNIZED, end.getType());
    assertEquals("QUEUE", end.getTypeValue());
  }

  @Test
  void aMissingReceptionistIsANotFoundException() {
    server.route(I1, 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.ivr().get("ivr-1"));
  }

  @Test
  void anIdThatIsNotOnePathSegmentIsRefusedBeforeSending() {
    UpdateIvrRequest change = UpdateIvrRequest.newBuilder().setDescription("Main menu").build();
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.ivr().get(id), id);
      assertThrows(IllegalArgumentException.class, () -> client.ivr().update(id, change), id);
      assertThrows(IllegalArgumentException.class, () -> client.ivr().remove(id), id);
    }
    assertThrows(NullPointerException.class, () -> client.ivr().get(null));
    assertThrows(NullPointerException.class, () -> client.ivr().update(null, change));
    assertThrows(NullPointerException.class, () -> client.ivr().remove(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void anIdIsSentAsOnePathSegment() {
    server.route("/api/v1/ivr/a b", 200, "text/plain", example("GET", ONE, "200"));
    client.ivr().get("a b");
    assertEquals("/api/v1/ivr/a%20b", server.requests("/api/v1/ivr/a b").get(0).rawPath);
  }

  // add

  @Test
  void addFollowsTheContract() {
    String example = FILE.responseExample("POST", ADD, "201", "application/json", null);
    server.route(ADD, 201, "text/plain", example);

    GetIvrResponse added = client.ivr().add(AddIvrRequest.newBuilder(" Main menu ", "file-1", Language.FR).build());

    StubServer.Request request = server.requests(ADD).get(0);
    assertEquals("POST", request.method);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        // Sent as given: the API removes spaces itself.
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"description\":\" Main menu \","
                + "\"audio_file_id\":\"file-1\",\"language\":\"fr\"}"),
        JsonParser.parseString(request.body));
    assertEquals(WRITE, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(added), "$");
  }

  @Test
  void eachLanguageIsSentWithItsValue() {
    server.route(ADD, 201, "text/plain", FILE.responseExample("POST", ADD, "201", "application/json", null));
    client.ivr().add(AddIvrRequest.newBuilder("Main menu", "file-1", Language.EN).build());
    StubServer.Request request = server.requests(ADD).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals("en", JsonParser.parseString(request.body).getAsJsonObject().get("language").getAsString());
    assertEquals("{\"value\":\"en\"}", sentUpdate(UpdateIvrRequest.newBuilder().setLanguage(Language.EN).build())
        .get("language").toString());
  }

  @Test
  void anUnrecognizedLanguageOrNullIsRefusedBeforeSending() {
    assertThrows(IllegalArgumentException.class, () -> AddIvrRequest.newBuilder("Main menu", "file-1", Language.UNRECOGNIZED));
    assertThrows(IllegalArgumentException.class, () -> UpdateIvrRequest.newBuilder().setLanguage(Language.UNRECOGNIZED));
    assertThrows(NullPointerException.class, () -> AddIvrRequest.newBuilder(null, "file-1", Language.EN));
    assertThrows(NullPointerException.class, () -> AddIvrRequest.newBuilder("Main menu", null, Language.EN));
    assertThrows(NullPointerException.class, () -> AddIvrRequest.newBuilder("Main menu", "file-1", null));
    assertThrows(NullPointerException.class, () -> client.ivr().add(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aReceptionistAddedForAGroupSendsTheGroup() {
    server.route(ADD, 201, "text/plain", FILE.responseExample("POST", ADD, "201", "application/json", null));
    client.ivr().add(AddIvrRequest.newBuilder("Main menu", "file-1", Language.EN).setAuthGroupId("group-1").build());
    StubServer.Request request = server.requests(ADD).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"description\":\"Main menu\","
                + "\"audio_file_id\":\"file-1\",\"language\":\"en\",\"auth_group_id\":\"group-1\"}"),
        JsonParser.parseString(request.body));
    assertThrows(
        NullPointerException.class,
        () -> AddIvrRequest.newBuilder("Main menu", "file-1", Language.EN).setAuthGroupId(null));
  }

  @Test
  void aRefusedAddKeepsItsStatus() {
    server.route(ADD, 400, "text/plain", "audio file 'file-1' does not exist");
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.ivr().add(AddIvrRequest.newBuilder("Main menu", "file-1", Language.EN).build()));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: audio file 'file-1' does not exist", e.getMessage());
  }

  @Test
  void anAddWithoutTheRightsIsDenied() {
    server.route(ADD, 403, "text/plain", "Your access_token does not give you access to write IVRs");
    assertThrows(
        PermissionDeniedException.class,
        () -> client.ivr().add(AddIvrRequest.newBuilder("Main menu", "file-1", Language.EN).build()));
  }

  // update

  @Test
  void anUpdateWithEverySettingFollowsTheContract() {
    String example = example("PATCH", ONE, "200");
    server.route(I1, 200, "text/plain", example);

    GetIvrResponse updated =
        client.ivr().update(
            "ivr-1",
            UpdateIvrRequest.newBuilder()
                .setDescription("Main menu")
                .setAudioFileId("file-2")
                .setLanguage(Language.FR)
                .setIncomingCalls(
                    IncomingCallsUpdate.newBuilder()
                        .setZero(IvrTransferConfig.voicemail("ext-0"))
                        .setOne(IvrTransferConfig.extension("ext-1"))
                        .setTwo(IvrTransferConfig.ivr("ivr-2"))
                        .setThree(IvrTransferConfig.directory())
                        .setFour(IvrTransferConfig.hangup())
                        .setFive(IvrTransferConfig.disabled())
                        .setSix(IvrTransferConfig.extension("ext-6"))
                        .setSeven(IvrTransferConfig.extension("ext-7"))
                        .setEight(IvrTransferConfig.extension("ext-8"))
                        .setNine(IvrTransferConfig.extension("ext-9"))
                        .setStar(IvrTransferConfig.extension("ext-star"))
                        .setPound(IvrTransferConfig.extension("ext-pound"))
                        .build())
                .setAllowExtensionDialing(false)
                .setOwnerEmails("julie@example.com", "marc@example.com")
                .setOwnerAuthGroupIds("group-1", "group-2")
                .setWaitNbSeconds(5)
                .setPlayAudioNbTimes(2)
                .setOnAudioComplete(IvrTransferConfig.hangup())
                .build());

    StubServer.Request request = server.requests(I1).get(0);
    assertEquals("PATCH", request.method);
    FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"description\":{\"value\":\"Main menu\"},\"audio_file_id\":{\"value\":\"file-2\"},"
                + "\"language\":{\"value\":\"fr\"},"
                + "\"incoming_calls\":{"
                + "\"zero\":{\"type\":\"VOICEMAIL\",\"destination\":\"ext-0\"},"
                + "\"one\":{\"type\":\"EXTENSION\",\"destination\":\"ext-1\"},"
                + "\"two\":{\"type\":\"IVR\",\"destination\":\"ivr-2\"},"
                + "\"three\":{\"type\":\"DIRECTORY\",\"destination\":\"\"},"
                + "\"four\":{\"type\":\"HANGUP\",\"destination\":\"\"},"
                + "\"five\":{\"type\":\"DISABLED\",\"destination\":\"\"},"
                + "\"six\":{\"type\":\"EXTENSION\",\"destination\":\"ext-6\"},"
                + "\"seven\":{\"type\":\"EXTENSION\",\"destination\":\"ext-7\"},"
                + "\"eight\":{\"type\":\"EXTENSION\",\"destination\":\"ext-8\"},"
                + "\"nine\":{\"type\":\"EXTENSION\",\"destination\":\"ext-9\"},"
                + "\"star\":{\"type\":\"EXTENSION\",\"destination\":\"ext-star\"},"
                + "\"pound\":{\"type\":\"EXTENSION\",\"destination\":\"ext-pound\"}},"
                + "\"general_settings\":{\"allow_extension_dialing\":{\"value\":false},\"owner_email_list\":{\"value\":[\"julie@example.com\",\"marc@example.com\"]},\"owner_auth_group_id_list\":{\"value\":[\"group-1\",\"group-2\"]}},"
                + "\"after_audio_file_settings\":{\"wait_nb_seconds\":{\"value\":5},"
                + "\"play_audio_nb_times\":{\"value\":2},"
                + "\"on_audio_complete\":{\"type\":\"HANGUP\",\"destination\":\"\"}}}"),
        updateOf(request));
    assertEquals(WRITE, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(updated), "$");
  }

  @Test
  void onlyTheSettingsSetAreSent() {
    assertEquals(JsonParser.parseString("{}"), sentUpdate(UpdateIvrRequest.newBuilder().build()));
    assertEquals(
        JsonParser.parseString("{\"incoming_calls\":{\"seven\":{\"type\":\"EXTENSION\",\"destination\":\"ext-7\"}}}"),
        sentUpdate(
            UpdateIvrRequest.newBuilder()
                .setIncomingCalls(IncomingCallsUpdate.newBuilder().setSeven(IvrTransferConfig.extension("ext-7")).build())
                .build()));
    assertEquals(
        JsonParser.parseString("{\"after_audio_file_settings\":{\"play_audio_nb_times\":{\"value\":1}}}"),
        sentUpdate(UpdateIvrRequest.newBuilder().setPlayAudioNbTimes(1).build()));
    assertEquals(
        JsonParser.parseString("{\"after_audio_file_settings\":{\"wait_nb_seconds\":{\"value\":0}}}"),
        sentUpdate(UpdateIvrRequest.newBuilder().setWaitNbSeconds(0).build()));
    assertEquals(
        JsonParser.parseString(
            "{\"after_audio_file_settings\":{\"on_audio_complete\":{\"type\":\"DISABLED\",\"destination\":\"\"}}}"),
        sentUpdate(UpdateIvrRequest.newBuilder().setOnAudioComplete(IvrTransferConfig.disabled()).build()));
    assertEquals(
        JsonParser.parseString("{\"general_settings\":{\"allow_extension_dialing\":{\"value\":true}}}"),
        sentUpdate(UpdateIvrRequest.newBuilder().setAllowExtensionDialing(true).build()));
  }

  @Test
  void eachTransferFactoryKeepsItsTypeAndDestination() {
    assertTransfer(IvrTransferConfig.extension("e"), TransferType.EXTENSION, "e");
    assertTransfer(IvrTransferConfig.ivr("i"), TransferType.IVR, "i");
    assertTransfer(IvrTransferConfig.voicemail("v"), TransferType.VOICEMAIL, "v");
    assertTransfer(IvrTransferConfig.directory(), TransferType.DIRECTORY, "");
    assertTransfer(IvrTransferConfig.hangup(), TransferType.HANGUP, "");
    assertTransfer(IvrTransferConfig.disabled(), TransferType.DISABLED, "");
    assertThrows(NullPointerException.class, () -> IvrTransferConfig.extension(null));
    assertThrows(NullPointerException.class, () -> IvrTransferConfig.ivr(null));
    assertThrows(NullPointerException.class, () -> IvrTransferConfig.voicemail(null));
  }

  private static void assertTransfer(IvrTransferConfig config, TransferType type, String destination) {
    assertEquals(type, config.getType());
    assertEquals(destination, config.getDestination());
  }

  @Test
  void aBuilderUsedAfterBuildDoesntChangeTheRequestBuilt() {
    IncomingCallsUpdate.Builder keys = IncomingCallsUpdate.newBuilder().setOne(IvrTransferConfig.hangup());
    IncomingCallsUpdate firstKeys = keys.build();
    keys.setTwo(IvrTransferConfig.hangup());
    UpdateIvrRequest.Builder builder = UpdateIvrRequest.newBuilder().setIncomingCalls(firstKeys).setWaitNbSeconds(1);
    UpdateIvrRequest first = builder.build();
    builder.setDescription("Other").setPlayAudioNbTimes(3);
    assertEquals(
        JsonParser.parseString(
            "{\"incoming_calls\":{\"one\":{\"type\":\"HANGUP\",\"destination\":\"\"}},"
                + "\"after_audio_file_settings\":{\"wait_nb_seconds\":{\"value\":1}}}"),
        sentUpdate(first));
  }

  @Test
  void theUpdateRefusesNullBeforeSending() {
    UpdateIvrRequest.Builder builder = UpdateIvrRequest.newBuilder();
    assertThrows(NullPointerException.class, () -> builder.setDescription(null));
    assertThrows(NullPointerException.class, () -> builder.setAudioFileId(null));
    assertThrows(NullPointerException.class, () -> builder.setLanguage(null));
    assertThrows(NullPointerException.class, () -> builder.setIncomingCalls(null));
    assertThrows(NullPointerException.class, () -> builder.setOnAudioComplete(null));
    assertThrows(NullPointerException.class, () -> IncomingCallsUpdate.newBuilder().setStar(null));
    assertThrows(NullPointerException.class, () -> client.ivr().update("ivr-1", null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aRefusedUpdateKeepsItsStatus() {
    server.route(I1, 400, "text/plain", "field after_audio_file_settings.wait_nb_seconds cannot be greater than 5");
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.ivr().update("ivr-1", UpdateIvrRequest.newBuilder().setWaitNbSeconds(6).build()));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: field after_audio_file_settings.wait_nb_seconds cannot be greater than 5", e.getMessage());
  }

  @Test
  void anUpdateOfAMissingReceptionistIsANotFoundException() {
    server.route("/api/v1/ivr/gone", 404, "text/plain", "");
    assertThrows(
        NotFoundException.class,
        () -> client.ivr().update("gone", UpdateIvrRequest.newBuilder().setDescription("Main menu").build()));
  }

  @Test
  void aKeyWithoutTheRightIsRefusedAtTheTokenStep() throws Exception {
    StubServer fresh = new StubServer();
    try {
      fresh.route(CdrsTest.TOKEN_PATH, 400, "application/json", "{\"error\":\"invalid_scope\"}");
      UBIK other = CdrsTest.newClient(fresh);
      UBIKException e =
          assertThrows(
              UBIKException.class,
              () -> other.ivr().update("ivr-1", UpdateIvrRequest.newBuilder().setDescription("Main menu").build()));
      assertEquals(400, e.getStatusCode());
      assertTrue(e.getMessage().contains("invalid_scope"), e.getMessage());
      assertEquals(0, fresh.requests(I1).size());
    } finally {
      fresh.close();
    }
  }

  // remove

  @Test
  void removeFollowsTheContractAndAsksForLoginAndTheReceptionistRight() {
    // The service sends the JSON null as text/plain.
    server.route(I1, 200, "text/plain", "null");

    client.ivr().remove("ivr-1");

    StubServer.Request request = server.requests(I1).get(0);
    assertEquals("DELETE", request.method);
    FILE.assertValidRequest("DELETE", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(WRITE, lastTokenScope());
  }

  @Test
  void removingAMissingReceptionistOrWithoutTheRightIsRefused() {
    server.route("/api/v1/ivr/gone", 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.ivr().remove("gone"));
    server.route(I1, 403, "text/plain", "Your access_token does not give you access to this org");
    assertThrows(PermissionDeniedException.class, () -> client.ivr().remove("ivr-1"));
  }
}
