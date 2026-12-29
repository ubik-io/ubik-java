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
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.cdr.Operator;
import io.ubik.internal.Json;
import io.ubik.org.Address;
import io.ubik.phone.AddPhoneRequest;
import io.ubik.phone.AddPhoneResponse;
import io.ubik.phone.AnnouncementSettings;
import io.ubik.phone.ApiCallerId;
import io.ubik.phone.CallRecordingSettings;
import io.ubik.phone.ListPhoneRequest;
import io.ubik.phone.PhoneSortField;
import io.ubik.phone.PublicGetPhoneResponse;
import io.ubik.phone.PublicListPhoneResponse;
import io.ubik.phone.UpdatePhoneRequest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.phones() against the public phone OpenAPI file: every request is
 * checked against the file, and the answers are its examples.
 */
class PhonesTest {

  private static final String SEARCH = "/api/v1/phone/profile/search";
  private static final String LIST = "/api/v1/phone/profile/list";
  private static final String ADD = "/api/v1/phone/profile";
  private static final String ONE = "/api/v1/phone/profile/{phone_id}";
  private static final String P1 = "/api/v1/phone/profile/ph-1";
  private static final String READ = "login:" + TestKeys.ORG_ID + ":rw";
  private static final String WRITE = "login:" + TestKeys.ORG_ID + ":rw phone:" + TestKeys.ORG_ID + ":rw";
  private static final PublicOpenAPI FILE = PublicOpenAPI.PHONE;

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
    return body;
  }

  private static Address address() {
    return Address.newBuilder()
        .setLine1("1 Example Street")
        .setCity("Montreal")
        .setZoneCode("QC")
        .setPostalCode("H2X 1Y4")
        .setCountryCode("CA")
        .build();
  }

  // search

  @Test
  void searchFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", SEARCH, "200");
    server.route(SEARCH, 200, "text/plain", example);

    PublicListPhoneResponse found = client.phones().search(" desk ");

    StubServer.Request request = server.requests(SEARCH).get(0);
    assertEquals("GET", request.method);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID + "&q=%20desk%20", request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(found), "$");
  }

  @Test
  void searchRefusesBeforeSendingAQTheAPIWouldFindEmpty() {
    for (String q : new String[] {"", " ", "\u0000", "\u0007\t\u001F", "\u007F\u0085\u009F", " 　\u0001"}) {
      assertThrows(IllegalArgumentException.class, () -> client.phones().search(q), "q=" + q);
    }
    assertThrows(NullPointerException.class, () -> client.phones().search(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aRefusedSearchKeepsItsStatus() {
    server.route(SEARCH, 400, "text/plain", "field q cannot be empty");
    UBIKException e = assertThrows(UBIKException.class, () -> client.phones().search("desk"));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: field q cannot be empty", e.getMessage());
  }

  // list

  @Test
  void listWithoutARequestSendsEveryPhoneByDescriptionAscending() {
    String example = example("POST", LIST, "200");
    server.route(LIST, 200, "text/plain", example);

    Page<PublicGetPhoneResponse> page = client.phones().list();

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
    client.phones().list(
        ListPhoneRequest.newBuilder()
            .setId(Operator.EQUAL, "ph-1", "ph-2")
            .setDescription(Operator.GREATER_OR_EQUAL, "F")
            .setUserId(Operator.EQUAL, "")
            .setCreationTimestampMilli(Operator.LESS, 1765000000000L)
            .setSort(PhoneSortField.CREATION_TIMESTAMP_MILLI, false)
            .setNbPerPage(10)
            .setPage(2)
            .build());

    StubServer.Request sent = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    JsonObject query = JsonParser.parseString(sent.body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"id\",\"operator\":\"=\",\"values\":[\"ph-1\",\"ph-2\"]},"
                + "{\"field_name\":\"description\",\"operator\":\">=\",\"values\":[\"F\"]},"
                + "{\"field_name\":\"user_id\",\"operator\":\"=\",\"values\":[\"\"]},"
                + "{\"field_name\":\"creation_timestamp_milli\",\"operator\":\"<\",\"values\":[\"1765000000000\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":false}"),
        query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":10,\"page\":2}"), query.get("limit"));
  }

  @Test
  void eachSortFieldIsAcceptedByTheContract() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    for (PhoneSortField field : PhoneSortField.values()) {
      client.phones().list(ListPhoneRequest.newBuilder().setSort(field, true).build());
    }
    List<StubServer.Request> requests = server.requests(LIST);
    assertEquals(PhoneSortField.values().length, requests.size());
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    }
  }

  @Test
  void listWalksEveryPage() {
    JsonObject phone =
        JsonParser.parseString(example("POST", LIST, "200")).getAsJsonObject()
            .getAsJsonArray("data").get(0).getAsJsonObject();
    for (int p = 1; p <= 2; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p == 1 ? 2 : 1); i++) {
        JsonObject copy = phone.deepCopy();
        copy.addProperty("id", "ph-" + p + "-" + i);
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 3);
      server.route(LIST, 200, "text/plain", page.toString());
    }
    List<String> ids = new ArrayList<>();
    for (PublicGetPhoneResponse p :
        client.phones().list(ListPhoneRequest.newBuilder().setNbPerPage(2).build()).iterateAll()) {
      ids.add(p.getId());
    }
    assertEquals(List.of("ph-1-0", "ph-1-1", "ph-2-0"), ids);
    assertEquals(2, server.requests(LIST).size());
  }

  @Test
  void theListRequestRefusesWhatTheAPIRefuses() {
    ListPhoneRequest.Builder builder = ListPhoneRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(NullPointerException.class, () -> builder.setUserId(Operator.EQUAL, "a", (String) null));
    assertThrows(NullPointerException.class, () -> builder.setDescription(null, "a"));
    assertThrows(NullPointerException.class, () -> builder.setSort(null, true));
    ListPhoneRequest request = builder.build();
    assertEquals(PhoneSortField.DESCRIPTION, request.getSortField());
    assertTrue(request.getIsAscending());
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", ONE, "200");
    server.route(P1, 200, "text/plain", example);

    PublicGetPhoneResponse phone = client.phones().get("ph-1");

    StubServer.Request request = server.requests(P1).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(phone), "$");
  }

  @Test
  void aPhoneWithoutUserOrAddressReadsNullAndEmptyLists() {
    JsonObject example = JsonParser.parseString(example("GET", ONE, "200")).getAsJsonObject();
    example.add("user", com.google.gson.JsonNull.INSTANCE);
    example.addProperty("user_id", "");
    example.add("address", com.google.gson.JsonNull.INSTANCE);
    example.add("registration_list", com.google.gson.JsonNull.INSTANCE);
    example.getAsJsonObject("music_on_hold_class").add("audio_file_list", com.google.gson.JsonNull.INSTANCE);
    server.route(P1, 200, "text/plain", example.toString());

    PublicGetPhoneResponse phone = client.phones().get("ph-1");

    assertNull(phone.getUser());
    assertNull(phone.getAddress());
    assertEquals("", phone.getUserId());
    assertEquals(List.of(), phone.getRegistrationList());
    assertEquals(List.of(), phone.getMusicOnHoldClass().getAudioFileList());
  }

  @Test
  void aMissingPhoneIsANotFoundException() {
    server.route(P1, 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.phones().get("ph-1"));
    assertThrows(IllegalArgumentException.class, () -> client.phones().get(""));
  }

  // add

  @Test
  void addFollowsTheContract() {
    String example = FILE.responseExample("POST", ADD, "201", "application/json", null);
    server.route(ADD, 201, "text/plain", example);

    AddPhoneResponse added = client.phones().add(AddPhoneRequest.newBuilder(" Front desk ").build());

    StubServer.Request request = server.requests(ADD).get(0);
    assertEquals("POST", request.method);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        // Sent as given: the API removes control characters and spaces itself.
        JsonParser.parseString("{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"description\":\" Front desk \"}"),
        JsonParser.parseString(request.body));
    assertEquals(WRITE, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(added), "$");
  }

  @Test
  void aRefusedAddKeepsItsStatus() {
    server.route(ADD, 400, "text/plain", "field description cannot be empty");
    UBIKException e =
        assertThrows(UBIKException.class, () -> client.phones().add(AddPhoneRequest.newBuilder(" ").build()));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: field description cannot be empty", e.getMessage());
    assertThrows(NullPointerException.class, () -> AddPhoneRequest.newBuilder(null));
  }

  @Test
  void anAddWithoutTheRightIsDenied() {
    String forbidden = FILE.responseExample("POST", ADD, "403", "text/plain", "no_access");
    server.route(ADD, 403, "text/plain", forbidden);
    assertThrows(
        PermissionDeniedException.class, () -> client.phones().add(AddPhoneRequest.newBuilder("Desk").build()));
  }

  @Test
  void aPhoneAddedForAGroupSendsTheGroup() {
    server.route(ADD, 201, "text/plain", FILE.responseExample("POST", ADD, "201", "application/json", null));
    client.phones().add(AddPhoneRequest.newBuilder("Desk").setAuthGroupId("group-1").build());
    StubServer.Request request = server.requests(ADD).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"description\":\"Desk\",\"auth_group_id\":\"group-1\"}"),
        JsonParser.parseString(request.body));
    assertThrows(NullPointerException.class, () -> AddPhoneRequest.newBuilder("Desk").setAuthGroupId(null));
  }

  @Test
  void ownersSetToNoneAreSentAsEmptyListsAndNullIsRefused() {
    server.route(P1, 200, "text/plain", example("PATCH", ONE, "200"));
    client.phones().update("ph-1", UpdatePhoneRequest.newBuilder().setOwnerEmails().setOwnerAuthGroupIds().build());
    StubServer.Request request = server.requests(P1).get(0);
    FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString("{\"owner_email_list\":{\"value\":[]},\"owner_auth_group_id_list\":{\"value\":[]}}"),
        updateOf(request));
    UpdatePhoneRequest.Builder builder = UpdatePhoneRequest.newBuilder();
    assertThrows(NullPointerException.class, () -> builder.setOwnerEmails((String[]) null));
    assertThrows(NullPointerException.class, () -> builder.setOwnerAuthGroupIds("group-1", null));
  }

  // update

  @Test
  void anUpdateWithEverySettingFollowsTheContract() {
    String example = example("PATCH", ONE, "200");
    server.route(P1, 200, "text/plain", example);

    PublicGetPhoneResponse updated =
        client.phones().update(
            "ph-1",
            UpdatePhoneRequest.newBuilder()
                .setDescription("Front desk")
                .setMusicOnHoldId("moh-1")
                .setUserId("user-1")
                .setInternalCallerId(ApiCallerId.of("Front desk", "201"))
                .setExternalCallerId(ApiCallerId.anonymous())
                .setAddress(address())
                .setCallRecordingSettings(CallRecordingSettings.of(true, false))
                .setAnnouncementSettings(AnnouncementSettings.of("file-1", true))
                .setOwnerEmails("julie@example.com", "marc@example.com")
                .setOwnerAuthGroupIds("group-1", "group-2")
                .build());

    StubServer.Request request = server.requests(P1).get(0);
    assertEquals("PATCH", request.method);
    FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    assertEquals(WRITE, lastTokenScope());
    assertEquals(
        JsonParser.parseString(
            "{\"description\":{\"value\":\"Front desk\"},"
                + "\"music_on_hold_id\":{\"value\":\"moh-1\"},"
                + "\"user_id\":{\"value\":\"user-1\"},"
                + "\"internal_caller_id\":{\"value\":{\"anonymous\":false,\"name\":\"Front desk\",\"number\":\"201\"}},"
                + "\"external_caller_id\":{\"value\":{\"anonymous\":true,\"name\":\"\",\"number\":\"\"}},"
                + "\"address\":{\"value\":{\"line1\":\"1 Example Street\",\"line2\":\"\",\"city\":\"Montreal\",\"zone_code\":\"QC\",\"postal_code\":\"H2X 1Y4\",\"country_code\":\"CA\"}},"
                + "\"call_recording_settings\":{\"value\":{\"incoming_calls_enabled\":true,\"outgoing_calls_enabled\":false}},"
                + "\"announcement_settings\":{\"value\":{\"audio_file_id\":\"file-1\",\"skip_if_announcement_played\":true}},"
                + "\"owner_email_list\":{\"value\":[\"julie@example.com\",\"marc@example.com\"]},\"owner_auth_group_id_list\":{\"value\":[\"group-1\",\"group-2\"]}}"),
        updateOf(request));
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(updated), "$");
  }

  @Test
  void onlyTheSettingsSetAreSentAndEachRemoveFormFollowsTheContract() {
    server.route(P1, 200, "text/plain", example("PATCH", ONE, "200"));
    client.phones().update("ph-1", UpdatePhoneRequest.newBuilder().build());
    client.phones().update(
        "ph-1",
        UpdatePhoneRequest.newBuilder()
            .removeUser()
            .removeAddress()
            .setAnnouncementSettings(AnnouncementSettings.of("", false))
            .setMusicOnHoldId(UpdatePhoneRequest.DEFAULT_MUSIC_ON_HOLD_ID)
            .build());
    client.phones().update("ph-1", UpdatePhoneRequest.newBuilder().setUserId("").build());
    List<StubServer.Request> requests = server.requests(P1);
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    }
    assertEquals(JsonParser.parseString("{}"), updateOf(requests.get(0)));
    assertEquals(
        JsonParser.parseString(
            "{\"user_id\":{\"value\":\"\"},\"address\":{\"value\":null},"
                + "\"announcement_settings\":{\"value\":{\"audio_file_id\":\"\",\"skip_if_announcement_played\":false}},"
                + "\"music_on_hold_id\":{\"value\":\"default\"}}"),
        updateOf(requests.get(1)));
    assertEquals(JsonParser.parseString("{\"user_id\":{\"value\":\"\"}}"), updateOf(requests.get(2)));
  }

  @Test
  void theUserOfAPhoneWithoutOneCanBeSentBack() {
    JsonObject example = JsonParser.parseString(example("GET", ONE, "200")).getAsJsonObject();
    example.addProperty("user_id", "");
    server.route(P1, 200, "text/plain", example.toString());
    PublicGetPhoneResponse phone = client.phones().get("ph-1");
    UpdatePhoneRequest request = UpdatePhoneRequest.newBuilder().setUserId(phone.getUserId()).build();
    assertEquals(
        JsonParser.parseString("{\"org_id\":\"o\",\"user_id\":{\"value\":\"\"}}"),
        JsonParser.parseString(request.toJson("o")));
  }

  @Test
  void eachSettingReadCanBeSentBackUnchanged() {
    String example = example("GET", ONE, "200");
    server.route(P1, 200, "text/plain", example);
    PublicGetPhoneResponse phone = client.phones().get("ph-1");
    server.route("/api/v1/phone/profile/back", 200, "text/plain", example("PATCH", ONE, "200"));

    client.phones().update(
        "back",
        UpdatePhoneRequest.newBuilder()
            .setDescription(phone.getDescription())
            .setUserId(phone.getUserId())
            .setInternalCallerId(phone.getInternalCallerId())
            .setExternalCallerId(phone.getExternalCallerId())
            .setAddress(phone.getAddress())
            .setCallRecordingSettings(phone.getCallRecordingSettings())
            .setAnnouncementSettings(phone.getAnnouncementSettings())
            .build());

    StubServer.Request request = server.requests("/api/v1/phone/profile/back").get(0);
    FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    JsonObject read = JsonParser.parseString(example).getAsJsonObject();
    JsonObject sent = updateOf(request);
    for (String setting :
        new String[] {
          "internal_caller_id", "external_caller_id", "address", "call_recording_settings", "announcement_settings"
        }) {
      assertEquals(read.get(setting), sent.getAsJsonObject(setting).get("value"), setting);
    }
    assertEquals(read.get("user_id"), sent.getAsJsonObject("user_id").get("value"));
    assertEquals(read.get("description"), sent.getAsJsonObject("description").get("value"));
  }

  @Test
  void readsWithoutTheLoginRightAreDenied() {
    String[][] reads = {{"GET", SEARCH}, {"POST", LIST}, {"GET", ONE}};
    String[] paths = {SEARCH, LIST, P1};
    for (int i = 0; i < reads.length; i++) {
      server.route(paths[i], 403, "text/plain", FILE.responseExample(reads[i][0], reads[i][1], "403", "text/plain", null));
    }
    assertThrows(PermissionDeniedException.class, () -> client.phones().search("desk"));
    assertThrows(PermissionDeniedException.class, () -> client.phones().list());
    assertThrows(PermissionDeniedException.class, () -> client.phones().get("ph-1"));
  }

  @Test
  void aRefusedListKeepsItsStatus() {
    server.route(LIST, 400, "text/plain", "invalid field_name");
    UBIKException e = assertThrows(UBIKException.class, () -> client.phones().list());
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: invalid field_name", e.getMessage());
  }

  @Test
  void aBuilderUsedAfterBuildDoesntChangeTheRequestBuilt() {
    UpdatePhoneRequest.Builder builder = UpdatePhoneRequest.newBuilder().setDescription("Desk");
    UpdatePhoneRequest first = builder.build();
    builder.removeAddress();
    assertEquals(
        JsonParser.parseString("{\"org_id\":\"o\",\"description\":{\"value\":\"Desk\"}}"),
        JsonParser.parseString(first.toJson("o")));
  }

  @Test
  void theUpdateRefusesNullBeforeSending() {
    UpdatePhoneRequest.Builder builder = UpdatePhoneRequest.newBuilder();
    assertThrows(NullPointerException.class, () -> builder.setDescription(null));
    assertThrows(NullPointerException.class, () -> builder.setMusicOnHoldId(null));
    assertThrows(NullPointerException.class, () -> builder.setUserId(null));
    assertThrows(NullPointerException.class, () -> builder.setInternalCallerId(null));
    assertThrows(NullPointerException.class, () -> builder.setExternalCallerId(null));
    assertThrows(NullPointerException.class, () -> builder.setAddress(null));
    assertThrows(NullPointerException.class, () -> builder.setCallRecordingSettings(null));
    assertThrows(NullPointerException.class, () -> builder.setAnnouncementSettings(null));
    assertThrows(NullPointerException.class, () -> ApiCallerId.of(null, "201"));
    assertThrows(NullPointerException.class, () -> ApiCallerId.of("Desk", null));
    assertThrows(NullPointerException.class, () -> AnnouncementSettings.of(null, false));
    assertThrows(NullPointerException.class, () -> client.phones().update("ph-1", null));
  }

  @Test
  void eachPublished409IsAConflictWithTheAPIsMessage() {
    for (String name : new String[] {"no_user", "no_add_on"}) {
      String body = FILE.responseExample("PATCH", ONE, "409", "text/plain", name);
      // One path per answer: the stub server repeats a path's last answer.
      server.route("/api/v1/phone/profile/" + name, 409, "text/plain", body);
      UBIKException e =
          assertThrows(
              UBIKException.class,
              () -> client.phones().update(
                  name, UpdatePhoneRequest.newBuilder().setCallRecordingSettings(CallRecordingSettings.of(true, true)).build()));
      assertEquals(409, e.getStatusCode());
      assertEquals("HTTP 409: " + body, e.getMessage());
    }
  }

  @Test
  void anUnreachableEmergencyCentreIsA503() {
    String body = FILE.responseExample("PATCH", ONE, "503", "text/plain", null);
    server.route(P1, 503, "text/plain", body);
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.phones().update("ph-1", UpdatePhoneRequest.newBuilder().setAddress(address()).build()));
    assertEquals(503, e.getStatusCode());
    assertEquals("HTTP 503: " + body, e.getMessage());
  }

  @Test
  void anUpdateOfAMissingPhoneOrWithoutTheRightIsRefused() {
    server.route("/api/v1/phone/profile/gone", 404, "text/plain", "");
    assertThrows(
        NotFoundException.class,
        () -> client.phones().update("gone", UpdatePhoneRequest.newBuilder().setDescription("Desk").build()));
    String forbidden = FILE.responseExample("PATCH", ONE, "403", "text/plain", "no_access");
    server.route(P1, 403, "text/plain", forbidden);
    assertThrows(
        PermissionDeniedException.class,
        () -> client.phones().update("ph-1", UpdatePhoneRequest.newBuilder().setDescription("Desk").build()));
  }

  // remove

  @Test
  void removeFollowsTheContract() {
    // The service sends the JSON null as text/plain; the example parser reads that example as none.
    server.route(P1, 200, "text/plain", "null");

    client.phones().remove("ph-1");

    StubServer.Request request = server.requests(P1).get(0);
    assertEquals("DELETE", request.method);
    FILE.assertValidRequest("DELETE", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(WRITE, lastTokenScope());
  }

  @Test
  void removingAMissingPhoneOrWithoutTheRightIsRefused() {
    server.route("/api/v1/phone/profile/gone", 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.phones().remove("gone"));
    String forbidden = FILE.responseExample("DELETE", ONE, "403", "text/plain", "no_access");
    server.route(P1, 403, "text/plain", forbidden);
    assertThrows(PermissionDeniedException.class, () -> client.phones().remove("ph-1"));
  }
}
