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
import io.ubik.extension.AddExtensionRequest;
import io.ubik.extension.ExtensionHoliday;
import io.ubik.extension.ExtensionPhoneListConfig;
import io.ubik.extension.ExtensionSortField;
import io.ubik.extension.ExtensionTransferConfig;
import io.ubik.extension.ExtensionVoicemailConfig;
import io.ubik.extension.ExtensionVoicemailNotification;
import io.ubik.extension.GetExtensionResponse;
import io.ubik.extension.IncomingCallsUpdate;
import io.ubik.extension.ListExtensionRequest;
import io.ubik.extension.ListExtensionResponse;
import io.ubik.extension.Owner;
import io.ubik.extension.UpdateExtensionRequest;
import io.ubik.extension.VoicemailNotificationEmail;
import io.ubik.internal.Json;
import io.ubik.phonenumber.ScheduleUpdate;
import io.ubik.phonenumber.TimeInterval;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.extensions() against the public extension OpenAPI file: every
 * request is checked against the file, and the answers are its examples.
 */
class ExtensionsTest {

  private static final String SEARCH = "/api/v1/extension/search";
  private static final String LIST = "/api/v1/extension/list";
  private static final String ADD = "/api/v1/extension";
  private static final String ONE = "/api/v1/extension/{extension_id}";
  private static final String E1 = "/api/v1/extension/ext-1";
  private static final String READ = "login:" + TestKeys.ORG_ID + ":rw";
  private static final String WRITE =
      "login:" + TestKeys.ORG_ID + ":rw extension:" + TestKeys.ORG_ID + ":rw";
  private static final PublicOpenAPI FILE = PublicOpenAPI.EXTENSION;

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

  private GetExtensionResponse update(String id, UpdateExtensionRequest request) {
    return client.extensions().update(id, request);
  }

  // search

  @Test
  void searchFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", SEARCH, "200");
    server.route(SEARCH, 200, "text/plain", example);

    ListExtensionResponse found = client.extensions().search(" sales ");

    StubServer.Request request = server.requests(SEARCH).get(0);
    assertEquals("GET", request.method);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID + "&q=%20sales%20", request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(found), "$");
  }

  @Test
  void searchRefusesBeforeSendingAQTheAPIWouldFindEmpty() {
    for (String q : new String[] {"", " ", "\u0000", "\u0007\t\u001F", "\u007F\u0085\u009F", " 　\u0001"}) {
      assertThrows(IllegalArgumentException.class, () -> client.extensions().search(q), "q=" + q);
    }
    assertThrows(NullPointerException.class, () -> client.extensions().search(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aRefusedSearchKeepsItsStatus() {
    server.route(SEARCH, 400, "text/plain", "field q cannot be empty");
    UBIKException e = assertThrows(UBIKException.class, () -> client.extensions().search("sales"));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: field q cannot be empty", e.getMessage());
  }

  @Test
  void aSearchWithoutTheLoginRightIsDenied() {
    server.route(SEARCH, 403, "text/plain", FILE.responseExample("GET", SEARCH, "403", "text/plain", null));
    assertThrows(PermissionDeniedException.class, () -> client.extensions().search("sales"));
  }

  // list

  @Test
  void listWithoutARequestSendsEveryExtensionByNumberAscending100PerPage() {
    String example = example("POST", LIST, "200");
    server.route(LIST, 200, "text/plain", example);

    Page<GetExtensionResponse> page = client.extensions().list();

    StubServer.Request request = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"list_query\":{\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"number\",\"is_ascending\":true},"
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
    client.extensions().list(
        ListExtensionRequest.newBuilder()
            .setId(Operator.EQUAL, "ext-1", "ext-2")
            .setNumber(Operator.GREATER_OR_EQUAL, 200, 300)
            .setDescription(Operator.NOT_EQUAL, "Sales")
            .setCreationTimestampMilli(Operator.LESS, 1765000000000L)
            .setSort(ExtensionSortField.CREATION_TIMESTAMP_MILLI, false)
            .setNbPerPage(1000)
            .setPage(2)
            .build());

    StubServer.Request sent = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    JsonObject query = JsonParser.parseString(sent.body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"id\",\"operator\":\"=\",\"values\":[\"ext-1\",\"ext-2\"]},"
                + "{\"field_name\":\"number\",\"operator\":\">=\",\"values\":[\"200\",\"300\"]},"
                + "{\"field_name\":\"description\",\"operator\":\"!=\",\"values\":[\"Sales\"]},"
                + "{\"field_name\":\"creation_timestamp_milli\",\"operator\":\"<\",\"values\":[\"1765000000000\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":false}"),
        query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":1000,\"page\":2}"), query.get("limit"));
  }

  @Test
  void eachSortFieldIsAcceptedByTheContract() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    for (ExtensionSortField field : ExtensionSortField.values()) {
      client.extensions().list(ListExtensionRequest.newBuilder().setSort(field, true).build());
    }
    List<StubServer.Request> requests = server.requests(LIST);
    assertEquals(ExtensionSortField.values().length, requests.size());
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    }
  }

  @Test
  void listWalksEveryPage() {
    JsonObject extension =
        JsonParser.parseString(example("POST", LIST, "200")).getAsJsonObject()
            .getAsJsonArray("data").get(0).getAsJsonObject();
    for (int p = 1; p <= 2; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p == 1 ? 2 : 1); i++) {
        JsonObject copy = extension.deepCopy();
        copy.addProperty("id", "ext-" + p + "-" + i);
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 3);
      server.route(LIST, 200, "text/plain", page.toString());
    }
    List<String> ids = new ArrayList<>();
    for (GetExtensionResponse e :
        client.extensions().list(ListExtensionRequest.newBuilder().setNbPerPage(2).build()).iterateAll()) {
      ids.add(e.getId());
    }
    assertEquals(List.of("ext-1-0", "ext-1-1", "ext-2-0"), ids);
    assertEquals(2, server.requests(LIST).size());
  }

  @Test
  void theListRequestRefusesWhatTheAPIRefuses() {
    ListExtensionRequest.Builder builder = ListExtensionRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(1001));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(NullPointerException.class, () -> builder.setId(Operator.EQUAL, "a", (String) null));
    assertThrows(NullPointerException.class, () -> builder.setDescription(null, "a"));
    assertThrows(NullPointerException.class, () -> builder.setNumber(null, 1));
    assertThrows(NullPointerException.class, () -> builder.setNumber(Operator.EQUAL, 1, (long[]) null));
    assertThrows(NullPointerException.class, () -> builder.setSort(null, true));
    ListExtensionRequest request = builder.build();
    assertEquals(ExtensionSortField.NUMBER, request.getSortField());
    assertTrue(request.getIsAscending());
    assertEquals(100, request.getNbPerPage());
    assertEquals(1, request.getPage());
  }

  @Test
  void aListBuilderUsedAfterBuildDoesntChangeTheRequestBuilt() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    ListExtensionRequest.Builder builder = ListExtensionRequest.newBuilder().setNumber(Operator.EQUAL, 200);
    ListExtensionRequest first = builder.build();
    builder.setId(Operator.EQUAL, "ext-1").setSort(ExtensionSortField.ID, false).setNbPerPage(5);
    client.extensions().list(first);
    JsonObject query =
        JsonParser.parseString(server.requests(LIST).get(0).body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString("[{\"field_name\":\"number\",\"operator\":\"=\",\"values\":[\"200\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(JsonParser.parseString("{\"field_name\":\"number\",\"is_ascending\":true}"), query.get("sort"));
    assertEquals(100, query.getAsJsonObject("limit").get("nb_per_page").getAsInt());
  }

  @Test
  void aRefusedListKeepsItsStatus() {
    server.route(LIST, 400, "text/plain", "invalid field_name");
    UBIKException e = assertThrows(UBIKException.class, () -> client.extensions().list());
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: invalid field_name", e.getMessage());
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", ONE, "200");
    server.route(E1, 200, "text/plain", example);

    GetExtensionResponse extension = client.extensions().get("ext-1");

    StubServer.Request request = server.requests(E1).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(extension), "$");
  }

  @Test
  void deletedDestinationsAndNullListsReadAsNullAndEmpty() {
    JsonObject example = JsonParser.parseString(example("GET", ONE, "200")).getAsJsonObject();
    JsonObject open = example.getAsJsonObject("incoming_calls_open");
    open.getAsJsonObject("phone_list_config").add("phone_list", JsonNull.INSTANCE);
    JsonObject transfer = open.getAsJsonObject("transfer_config");
    transfer.addProperty("type", "EXTENSION");
    transfer.add("destination_extension", JsonNull.INSTANCE);
    transfer.add("destination_cellphone", JsonNull.INSTANCE);
    transfer.add("destination_ivr", JsonNull.INSTANCE);
    example.getAsJsonObject("holidays").add("holiday_list", JsonNull.INSTANCE);
    example.getAsJsonObject("voicemail_settings").getAsJsonObject("notification")
        .getAsJsonArray("phone_list").get(0).getAsJsonObject().add("registration_list", JsonNull.INSTANCE);
    example.getAsJsonObject("general_settings").getAsJsonArray("owner_list").get(0).getAsJsonObject()
        .add("scope_list", JsonNull.INSTANCE);
    server.route("/api/v1/extension/nulls", 200, "text/plain", example.toString());
    GetExtensionResponse inner = client.extensions().get("nulls");
    assertEquals(List.of(), inner.getVoicemailSettings().getNotification().getPhoneList().get(0).getRegistrationList());
    assertEquals(List.of(), inner.getGeneralSettings().getOwnerList().get(0).getScopeList());
    example.getAsJsonObject("general_settings").add("owner_list", JsonNull.INSTANCE);
    JsonObject notification = example.getAsJsonObject("voicemail_settings").getAsJsonObject("notification");
    notification.add("email_list", JsonNull.INSTANCE);
    notification.add("phone_list", JsonNull.INSTANCE);
    server.route(E1, 200, "text/plain", example.toString());

    GetExtensionResponse extension = client.extensions().get("ext-1");

    assertEquals(List.of(), extension.getIncomingCallsOpen().getPhoneListConfig().getPhoneList());
    assertNull(extension.getIncomingCallsOpen().getTransferConfig().getDestinationExtension());
    assertNull(extension.getIncomingCallsOpen().getTransferConfig().getDestinationIvr());
    assertNull(extension.getIncomingCallsOpen().getTransferConfig().getDestinationCellphone());
    assertEquals(List.of(), extension.getHolidays().getHolidayList());
    assertEquals(List.of(), extension.getGeneralSettings().getOwnerList());
    assertEquals(List.of(), extension.getVoicemailSettings().getNotification().getEmailList());
    assertEquals(List.of(), extension.getVoicemailSettings().getNotification().getPhoneList());
  }

  @Test
  void aMissingExtensionIsANotFoundException() {
    server.route(E1, 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.extensions().get("ext-1"));
  }

  @Test
  void anIdThatIsNotOnePathSegmentIsRefusedBeforeSending() {
    UpdateExtensionRequest change = UpdateExtensionRequest.newBuilder().setDescription("Sales").build();
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.extensions().get(id), id);
      assertThrows(IllegalArgumentException.class, () -> client.extensions().update(id, change), id);
      assertThrows(IllegalArgumentException.class, () -> client.extensions().remove(id), id);
    }
    assertThrows(NullPointerException.class, () -> client.extensions().get(null));
    assertThrows(NullPointerException.class, () -> client.extensions().update(null, change));
    assertThrows(NullPointerException.class, () -> client.extensions().remove(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void anIdIsSentAsOnePathSegment() {
    server.route("/api/v1/extension/a b", 200, "text/plain", example("GET", ONE, "200"));
    client.extensions().get("a b");
    assertEquals("/api/v1/extension/a%20b", server.requests("/api/v1/extension/a b").get(0).rawPath);
  }

  // add

  @Test
  void addFollowsTheContract() {
    String example = FILE.responseExample("POST", ADD, "201", "application/json", null);
    server.route(ADD, 201, "text/plain", example);

    GetExtensionResponse added =
        client.extensions().add(
            AddExtensionRequest.newBuilder(" Sales ", "4321", "America/Montreal").setNumber(200).build());

    StubServer.Request request = server.requests(ADD).get(0);
    assertEquals("POST", request.method);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        // Sent as given: the API removes spaces itself.
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"number\":200,\"description\":\" Sales \","
                + "\"voicemail_password\":\"4321\",\"timezone\":\"America/Montreal\"}"),
        JsonParser.parseString(request.body));
    assertEquals(WRITE, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(added), "$");
  }

  @Test
  void anAddWithoutANumberLeavesItOut() {
    server.route(ADD, 201, "text/plain", FILE.responseExample("POST", ADD, "201", "application/json", null));
    client.extensions().add(AddExtensionRequest.newBuilder("Sales", "4321", "America/Montreal").build());
    StubServer.Request request = server.requests(ADD).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"description\":\"Sales\","
                + "\"voicemail_password\":\"4321\",\"timezone\":\"America/Montreal\"}"),
        JsonParser.parseString(request.body));
  }

  @Test
  void aTakenNumberIsA409WithTheAPIsMessage() {
    String body = FILE.responseExample("POST", ADD, "409", "text/plain", null);
    server.route(ADD, 409, "text/plain", body);
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.extensions().add(
                AddExtensionRequest.newBuilder("Sales", "4321", "America/Montreal").setNumber(200).build()));
    assertEquals(409, e.getStatusCode());
    assertEquals("HTTP 409: " + body, e.getMessage());
  }

  @Test
  void eachPublished403OfAddIsDenied() throws Exception {
    for (String name : new String[] {"not_a_member", "cannot_write_extensions"}) {
      // One server per answer: the stub server repeats a path's last answer.
      StubServer fresh = new StubServer();
      try {
        fresh.route(
            CdrsTest.TOKEN_PATH, 200, "text/plain",
            PublicOpenAPI.AUTH.postResponseExample(CdrsTest.TOKEN_PATH, "200", null));
        fresh.route(ADD, 403, "text/plain", FILE.responseExample("POST", ADD, "403", "text/plain", name));
        UBIK other = CdrsTest.newClient(fresh);
        assertThrows(
            PermissionDeniedException.class,
            () -> other.extensions().add(AddExtensionRequest.newBuilder("Sales", "4321", "America/Montreal").build()),
            name);
      } finally {
        fresh.close();
      }
    }
  }

  @Test
  void anExtensionAddedForAGroupSendsTheGroup() {
    server.route(ADD, 201, "text/plain", FILE.responseExample("POST", ADD, "201", "application/json", null));
    client.extensions().add(AddExtensionRequest.newBuilder("Sales", "4321", "America/Montreal").setAuthGroupId("group-1").build());
    StubServer.Request request = server.requests(ADD).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"description\":\"Sales\","
                + "\"voicemail_password\":\"4321\",\"timezone\":\"America/Montreal\",\"auth_group_id\":\"group-1\"}"),
        JsonParser.parseString(request.body));
    assertThrows(
        NullPointerException.class,
        () -> AddExtensionRequest.newBuilder("Sales", "4321", "America/Montreal").setAuthGroupId(null));
  }

  @Test
  void aRefusedAddKeepsItsStatusAndNullIsRefused() {
    server.route(ADD, 400, "text/plain", "field voicemail_password must be a number");
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.extensions().add(AddExtensionRequest.newBuilder("Sales", "abcd", "America/Montreal").build()));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: field voicemail_password must be a number", e.getMessage());
    assertThrows(NullPointerException.class, () -> AddExtensionRequest.newBuilder(null, "4321", "America/Montreal"));
    assertThrows(NullPointerException.class, () -> AddExtensionRequest.newBuilder("Sales", null, "America/Montreal"));
    assertThrows(NullPointerException.class, () -> AddExtensionRequest.newBuilder("Sales", "4321", null));
    assertThrows(NullPointerException.class, () -> client.extensions().add(null));
  }

  // update

  @Test
  void anUpdateWithEverySettingFollowsTheContract() {
    String example = example("PATCH", ONE, "200");
    server.route(E1, 200, "text/plain", example);

    GetExtensionResponse updated =
        update(
            "ext-1",
            UpdateExtensionRequest.newBuilder()
                .setDescription("Sales")
                .setIncomingCallsOpen(
                    IncomingCallsUpdate.newBuilder()
                        .setPhoneListConfig(ExtensionPhoneListConfig.of(25, "ph-1", "ph-2"))
                        .setTransferConfig(ExtensionTransferConfig.cellphone("+15145550123", 30))
                        .setVoicemailConfig(ExtensionVoicemailConfig.of("ext-1"))
                        .build())
                .setIncomingCallsClosed(
                    IncomingCallsUpdate.newBuilder()
                        .setPhoneListConfig(ExtensionPhoneListConfig.of(20))
                        .setTransferConfig(ExtensionTransferConfig.ivr("ivr-1"))
                        .setVoicemailConfig(ExtensionVoicemailConfig.disabled())
                        .build())
                .setBusinessHours(ScheduleUpdate.newBuilder().setMonday(TimeInterval.of(9, 0, 17, 0)).build())
                .setHolidays(
                    List.of(
                        ExtensionHoliday.fixed(
                            "Christmas", 1766638800000L, 1766725200000L, ExtensionTransferConfig.voicemail("ext-2")),
                        ExtensionHoliday.fixed(
                            "Boxing Day", 1766725200000L, 1766811600000L, ExtensionTransferConfig.extension("ext-3"))))
                .setVoicemailNotification(
                    ExtensionVoicemailNotification.newBuilder()
                        .setEmails(VoicemailNotificationEmail.of("sales@example.com", "en", true, false))
                        .setPhoneIds("ph-1")
                        .build())
                .setVoicemailPassword("4321")
                .setVoicemailUnavailableFileId("file-1")
                .setVoicemailTemporaryFileId("file-2")
                .setVoicemailNameFileId("file-3")
                .setInternalExtensionOnly(true)
                .setOwnerEmails("julie@example.com", "marc@example.com")
                .setOwnerAuthGroupIds("group-1", "group-2")
                .setTimezone("America/Montreal")
                .setAnnouncementAudioFileId("file-4")
                .setAnnouncementOnlyIfPhoneRecords(true)
                .setAnnouncementSkipIfAnnouncementPlayed(false)
                .build());

    StubServer.Request request = server.requests(E1).get(0);
    assertEquals("PATCH", request.method);
    FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    assertEquals(WRITE, lastTokenScope());
    assertEquals(
        JsonParser.parseString(
            "{\"description\":{\"value\":\"Sales\"},"
                + "\"incoming_calls_open\":{"
                + "\"phone_list_config\":{\"phone_list\":[{\"id\":\"ph-1\"},{\"id\":\"ph-2\"}],\"ring_time_seconds\":25},"
                + "\"transfer_config\":{\"type\":\"CELLPHONE\",\"destination\":\"+15145550123\",\"ring_time_seconds\":30},"
                + "\"voicemail_config\":{\"disabled\":false,\"extension_id\":\"ext-1\"}},"
                + "\"incoming_calls_closed\":{"
                + "\"phone_list_config\":{\"phone_list\":[],\"ring_time_seconds\":20},"
                + "\"transfer_config\":{\"type\":\"IVR\",\"destination\":\"ivr-1\",\"ring_time_seconds\":0},"
                + "\"voicemail_config\":{\"disabled\":true,\"extension_id\":\"\"}},"
                + "\"business_hours\":{\"monday\":{\"value\":[{\"start_hours\":9,\"start_minutes\":0,\"end_hours\":17,\"end_minutes\":0}]}},"
                + "\"holidays\":{\"holiday_list\":{\"value\":["
                + "{\"description\":\"Christmas\",\"type\":\"FIXED\",\"fixed_holiday\":{\"start_timestamp_milli\":1766638800000,\"end_timestamp_milli\":1766725200000},"
                + "\"transfer_config\":{\"type\":\"VOICEMAIL\",\"destination\":\"ext-2\",\"ring_time_seconds\":0}},"
                + "{\"description\":\"Boxing Day\",\"type\":\"FIXED\",\"fixed_holiday\":{\"start_timestamp_milli\":1766725200000,\"end_timestamp_milli\":1766811600000},"
                + "\"transfer_config\":{\"type\":\"EXTENSION\",\"destination\":\"ext-3\",\"ring_time_seconds\":0}}]}},"
                + "\"voicemail_settings\":{"
                + "\"notification\":{\"email_list\":[{\"email\":\"sales@example.com\",\"language\":\"en\",\"attach_audio_file\":true,\"include_transcript\":false}],"
                + "\"phone_list\":[{\"id\":\"ph-1\"}]},"
                + "\"password\":{\"value\":\"4321\"},"
                + "\"audio_files\":{\"unavailable_file_id\":{\"value\":\"file-1\"},\"temporary_file_id\":{\"value\":\"file-2\"},\"name_file_id\":{\"value\":\"file-3\"}}},"
                + "\"general_settings\":{\"internal_extension_only\":{\"value\":true},"
                + "\"owner_email_list\":{\"value\":[\"julie@example.com\",\"marc@example.com\"]},\"owner_auth_group_id_list\":{\"value\":[\"group-1\",\"group-2\"]},"
                + "\"timezone\":{\"value\":\"America/Montreal\"}},"
                + "\"announcement_settings\":{\"audio_file_id\":{\"value\":\"file-4\"},"
                + "\"only_if_phone_records\":{\"value\":true},\"skip_if_announcement_played\":{\"value\":false}}}"),
        updateOf(request));
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(updated), "$");
  }

  @Test
  void onlyTheSettingsSetAreSent() {
    server.route(E1, 200, "text/plain", example("PATCH", ONE, "200"));
    update("ext-1", UpdateExtensionRequest.newBuilder().build());
    update("ext-1", UpdateExtensionRequest.newBuilder().setAnnouncementOnlyIfPhoneRecords(false).build());
    update("ext-1", UpdateExtensionRequest.newBuilder().setVoicemailNameFileId("file-3").build());
    update(
        "ext-1",
        UpdateExtensionRequest.newBuilder()
            .setIncomingCallsOpen(
                IncomingCallsUpdate.newBuilder().setTransferConfig(ExtensionTransferConfig.disabled()).build())
            .build());
    List<StubServer.Request> requests = server.requests(E1);
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    }
    assertEquals(JsonParser.parseString("{}"), updateOf(requests.get(0)));
    assertEquals(
        JsonParser.parseString("{\"announcement_settings\":{\"only_if_phone_records\":{\"value\":false}}}"),
        updateOf(requests.get(1)));
    assertEquals(
        JsonParser.parseString("{\"voicemail_settings\":{\"audio_files\":{\"name_file_id\":{\"value\":\"file-3\"}}}}"),
        updateOf(requests.get(2)));
    assertEquals(
        JsonParser.parseString(
            "{\"incoming_calls_open\":{\"transfer_config\":{\"type\":\"DISABLED\",\"destination\":\"\",\"ring_time_seconds\":0}}}"),
        updateOf(requests.get(3)));
  }

  @Test
  void aNotificationListNotSetIsSentAsNull() {
    server.route(E1, 200, "text/plain", example("PATCH", ONE, "200"));
    update(
        "ext-1",
        UpdateExtensionRequest.newBuilder()
            .setVoicemailNotification(ExtensionVoicemailNotification.newBuilder().setPhoneIds("ph-1").build())
            .build());
    update(
        "ext-1",
        UpdateExtensionRequest.newBuilder()
            .setVoicemailNotification(ExtensionVoicemailNotification.newBuilder().build())
            .build());
    List<StubServer.Request> requests = server.requests(E1);
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    }
    assertEquals(
        JsonParser.parseString(
            "{\"voicemail_settings\":{\"notification\":{\"email_list\":null,\"phone_list\":[{\"id\":\"ph-1\"}]}}}"),
        updateOf(requests.get(0)));
    assertEquals(
        JsonParser.parseString("{\"voicemail_settings\":{\"notification\":{\"email_list\":null,\"phone_list\":null}}}"),
        updateOf(requests.get(1)));
  }

  @Test
  void eachRemoveFormFollowsTheContract() {
    server.route(E1, 200, "text/plain", example("PATCH", ONE, "200"));
    update(
        "ext-1",
        UpdateExtensionRequest.newBuilder()
            .removeHolidays()
            .removeOwners()
            .removeAnnouncement()
            .removeVoicemailUnavailableFile()
            .removeVoicemailTemporaryFile()
            .removeVoicemailNameFile()
            .setVoicemailNotification(
                ExtensionVoicemailNotification.newBuilder().removeEmails().removePhones().build())
            .build());
    update(
        "ext-1",
        UpdateExtensionRequest.newBuilder()
            .setHolidays(List.of())
            .setOwnerEmails()
            .setAnnouncementAudioFileId("")
            .setVoicemailUnavailableFileId("")
            .setVoicemailTemporaryFileId("")
            .setVoicemailNameFileId("")
            .setVoicemailNotification(ExtensionVoicemailNotification.newBuilder().setEmails().setPhoneIds().build())
            .build());
    List<StubServer.Request> requests = server.requests(E1);
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    }
    JsonObject removed =
        JsonParser.parseString(
                "{\"holidays\":{\"holiday_list\":{\"value\":[]}},"
                    + "\"general_settings\":{\"owner_email_list\":{\"value\":[]}},"
                    + "\"announcement_settings\":{\"audio_file_id\":{\"value\":\"\"}},"
                    + "\"voicemail_settings\":{\"audio_files\":{\"unavailable_file_id\":{\"value\":\"\"},"
                    + "\"temporary_file_id\":{\"value\":\"\"},\"name_file_id\":{\"value\":\"\"}},"
                    + "\"notification\":{\"email_list\":[],\"phone_list\":[]}}}")
            .getAsJsonObject();
    assertEquals(removed, updateOf(requests.get(0)));
    assertEquals(removed, updateOf(requests.get(1)));
  }

  @Test
  void eachSettingReadCanBeSentBackUnchanged() {
    String example = example("GET", ONE, "200");
    server.route(E1, 200, "text/plain", example);
    GetExtensionResponse extension = client.extensions().get("ext-1");
    server.route("/api/v1/extension/back", 200, "text/plain", example("PATCH", ONE, "200"));

    List<String> owners = new ArrayList<>();
    for (Owner owner : extension.getGeneralSettings().getOwnerList()) {
      owners.add(owner.getEmail());
    }
    update(
        "back",
        UpdateExtensionRequest.newBuilder()
            .setDescription(extension.getDescription())
            .setInternalExtensionOnly(extension.getGeneralSettings().getInternalExtensionOnly())
            .setOwnerEmails(owners.toArray(new String[0]))
            .setTimezone(extension.getGeneralSettings().getTimezone())
            .setAnnouncementAudioFileId(extension.getAnnouncementSettings().getAudioFileId())
            .setAnnouncementOnlyIfPhoneRecords(extension.getAnnouncementSettings().getOnlyIfPhoneRecords())
            .setAnnouncementSkipIfAnnouncementPlayed(
                extension.getAnnouncementSettings().getSkipIfAnnouncementPlayed())
            .setVoicemailUnavailableFileId(extension.getVoicemailSettings().getAudioFiles().getUnavailableFileId())
            .setVoicemailTemporaryFileId(extension.getVoicemailSettings().getAudioFiles().getTemporaryFileId())
            .setVoicemailNameFileId(extension.getVoicemailSettings().getAudioFiles().getNameFileId())
            .setVoicemailNotification(
                ExtensionVoicemailNotification.newBuilder()
                    .setEmails(
                        extension.getVoicemailSettings().getNotification().getEmailList()
                            .toArray(new VoicemailNotificationEmail[0]))
                    .build())
            .build());

    StubServer.Request request = server.requests("/api/v1/extension/back").get(0);
    FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    JsonObject read = JsonParser.parseString(example).getAsJsonObject();
    JsonObject sent = updateOf(request);
    assertEquals(read.get("description"), sent.getAsJsonObject("description").get("value"));
    JsonObject general = read.getAsJsonObject("general_settings");
    JsonObject sentGeneral = sent.getAsJsonObject("general_settings");
    assertEquals(general.get("timezone"), sentGeneral.getAsJsonObject("timezone").get("value"));
    assertEquals(
        general.get("internal_extension_only"), sentGeneral.getAsJsonObject("internal_extension_only").get("value"));
    JsonArray ownerEmails = new JsonArray();
    for (com.google.gson.JsonElement owner : general.getAsJsonArray("owner_list")) {
      ownerEmails.add(owner.getAsJsonObject().get("email"));
    }
    assertEquals(ownerEmails, sentGeneral.getAsJsonObject("owner_email_list").get("value"));
    JsonObject announcement = read.getAsJsonObject("announcement_settings");
    for (String leaf : new String[] {"audio_file_id", "only_if_phone_records", "skip_if_announcement_played"}) {
      assertEquals(
          announcement.get(leaf), sent.getAsJsonObject("announcement_settings").getAsJsonObject(leaf).get("value"), leaf);
    }
    JsonObject files = read.getAsJsonObject("voicemail_settings").getAsJsonObject("audio_files");
    JsonObject sentFiles = sent.getAsJsonObject("voicemail_settings").getAsJsonObject("audio_files");
    for (String leaf : new String[] {"unavailable_file_id", "temporary_file_id", "name_file_id"}) {
      assertEquals(files.get(leaf), sentFiles.getAsJsonObject(leaf).get("value"), leaf);
    }
    assertEquals(
        read.getAsJsonObject("voicemail_settings").getAsJsonObject("notification").get("email_list"),
        sent.getAsJsonObject("voicemail_settings").getAsJsonObject("notification").get("email_list"));
  }

  @Test
  void aBuilderUsedAfterBuildDoesntChangeTheRequestBuilt() {
    UpdateExtensionRequest.Builder builder =
        UpdateExtensionRequest.newBuilder().setAnnouncementOnlyIfPhoneRecords(true);
    UpdateExtensionRequest first = builder.build();
    builder.removeAnnouncement().removeOwners();
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"o\",\"update\":{\"announcement_settings\":{\"only_if_phone_records\":{\"value\":true}}}}"),
        JsonParser.parseString(first.toJson("o")));
    ExtensionVoicemailNotification.Builder notification = ExtensionVoicemailNotification.newBuilder();
    ExtensionVoicemailNotification built = notification.build();
    notification.setPhoneIds("ph-1");
    IncomingCallsUpdate.Builder calls = IncomingCallsUpdate.newBuilder();
    IncomingCallsUpdate builtCalls = calls.build();
    calls.setVoicemailConfig(ExtensionVoicemailConfig.disabled());
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"o\",\"update\":{\"incoming_calls_open\":{},"
                + "\"voicemail_settings\":{\"notification\":{\"email_list\":null,\"phone_list\":null}}}}"),
        JsonParser.parseString(
            UpdateExtensionRequest.newBuilder()
                .setIncomingCallsOpen(builtCalls)
                .setVoicemailNotification(built)
                .build()
                .toJson("o")));
  }

  @Test
  void theUpdateRefusesNullAndAnEmptyPeriodBeforeSending() {
    UpdateExtensionRequest.Builder builder = UpdateExtensionRequest.newBuilder();
    assertThrows(NullPointerException.class, () -> builder.setDescription(null));
    assertThrows(NullPointerException.class, () -> builder.setIncomingCallsOpen(null));
    assertThrows(NullPointerException.class, () -> builder.setIncomingCallsClosed(null));
    assertThrows(NullPointerException.class, () -> builder.setBusinessHours(null));
    assertThrows(NullPointerException.class, () -> builder.setHolidays(null));
    assertThrows(NullPointerException.class, () -> builder.setVoicemailNotification(null));
    assertThrows(NullPointerException.class, () -> builder.setVoicemailPassword(null));
    assertThrows(NullPointerException.class, () -> builder.setVoicemailUnavailableFileId(null));
    assertThrows(NullPointerException.class, () -> builder.setVoicemailTemporaryFileId(null));
    assertThrows(NullPointerException.class, () -> builder.setVoicemailNameFileId(null));
    assertThrows(NullPointerException.class, () -> builder.setOwnerEmails((String[]) null));
    assertThrows(NullPointerException.class, () -> builder.setOwnerEmails("a@example.com", null));
    assertThrows(NullPointerException.class, () -> builder.setTimezone(null));
    assertThrows(NullPointerException.class, () -> builder.setAnnouncementAudioFileId(null));
    assertThrows(NullPointerException.class, () -> ExtensionPhoneListConfig.of(25, (String) null));
    assertThrows(NullPointerException.class, () -> ExtensionTransferConfig.cellphone(null, 25));
    assertThrows(NullPointerException.class, () -> ExtensionTransferConfig.extension(null));
    assertThrows(NullPointerException.class, () -> ExtensionTransferConfig.ivr(null));
    assertThrows(NullPointerException.class, () -> ExtensionTransferConfig.voicemail(null));
    assertThrows(NullPointerException.class, () -> ExtensionVoicemailConfig.of(null));
    assertThrows(NullPointerException.class, () -> VoicemailNotificationEmail.of(null, "en", true, true));
    assertThrows(NullPointerException.class, () -> VoicemailNotificationEmail.of("a@example.com", null, true, true));
    assertThrows(
        NullPointerException.class, () -> ExtensionVoicemailNotification.newBuilder().setEmails((VoicemailNotificationEmail) null));
    assertThrows(NullPointerException.class, () -> ExtensionVoicemailNotification.newBuilder().setPhoneIds((String) null));
    assertThrows(NullPointerException.class, () -> IncomingCallsUpdate.newBuilder().setPhoneListConfig(null));
    assertThrows(NullPointerException.class, () -> IncomingCallsUpdate.newBuilder().setTransferConfig(null));
    assertThrows(NullPointerException.class, () -> IncomingCallsUpdate.newBuilder().setVoicemailConfig(null));
    assertThrows(NullPointerException.class, () -> ExtensionHoliday.fixed(null, 1, 2, ExtensionTransferConfig.disabled()));
    assertThrows(NullPointerException.class, () -> ExtensionHoliday.fixed("X", 1, 2, null));
    IllegalArgumentException e =
        assertThrows(
            IllegalArgumentException.class,
            () -> ExtensionHoliday.fixed("X", 2, 2, ExtensionTransferConfig.disabled()));
    assertEquals("the end must be after the start", e.getMessage());
    ExtensionHoliday.fixed("X", 1, 2, ExtensionTransferConfig.disabled());
    assertThrows(NullPointerException.class, () -> client.extensions().update("ext-1", null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aRefusedUpdateKeepsItsStatus() {
    server.route(E1, 400, "text/plain", "field update.incoming_calls_closed cannot be set when the extension is always open");
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> update(
                "ext-1",
                UpdateExtensionRequest.newBuilder()
                    .setIncomingCallsClosed(
                        IncomingCallsUpdate.newBuilder().setVoicemailConfig(ExtensionVoicemailConfig.disabled()).build())
                    .build()));
    assertEquals(400, e.getStatusCode());
    assertEquals(
        "HTTP 400: field update.incoming_calls_closed cannot be set when the extension is always open", e.getMessage());
  }

  @Test
  void anUpdateOfAMissingExtensionIsANotFoundException() {
    server.route("/api/v1/extension/gone", 404, "text/plain", "");
    assertThrows(
        NotFoundException.class,
        () -> update("gone", UpdateExtensionRequest.newBuilder().setDescription("Sales").build()));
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
              () -> other.extensions().update("ext-1", UpdateExtensionRequest.newBuilder().setDescription("Sales").build()));
      assertEquals(400, e.getStatusCode());
      assertTrue(e.getMessage().contains("invalid_scope"), e.getMessage());
      assertEquals(0, fresh.requests(E1).size());
    } finally {
      fresh.close();
    }
  }

  // remove

  @Test
  void removeFollowsTheContractAndAsksForLoginAndTheExtensionRight() {
    // The service sends the JSON null as text/plain; the example parser reads that example as none.
    server.route(E1, 200, "text/plain", "null");

    client.extensions().remove("ext-1");

    StubServer.Request request = server.requests(E1).get(0);
    assertEquals("DELETE", request.method);
    FILE.assertValidRequest("DELETE", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(WRITE, lastTokenScope());
  }

  @Test
  void removingAMissingExtensionOrWithoutTheRightIsRefused() {
    server.route("/api/v1/extension/gone", 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.extensions().remove("gone"));
    server.route(E1, 403, "text/plain", FILE.responseExample("DELETE", ONE, "403", "text/plain", "cannot_remove_extension"));
    assertThrows(PermissionDeniedException.class, () -> client.extensions().remove("ext-1"));
    assertThrows(IllegalArgumentException.class, () -> client.extensions().remove(""));
  }
}
