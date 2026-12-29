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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.cdr.Operator;
import io.ubik.internal.Json;
import io.ubik.org.Address;
import io.ubik.phonenumber.DestinationType;
import io.ubik.phonenumber.FaxNotificationEmail;
import io.ubik.phonenumber.GetPhoneNumberResponse;
import io.ubik.phonenumber.Holiday;
import io.ubik.phonenumber.IncomingCalls;
import io.ubik.phonenumber.IncomingCallsUpdate;
import io.ubik.phonenumber.Jurisdiction;
import io.ubik.phonenumber.ListPhoneNumberRequest;
import io.ubik.phonenumber.PhoneNumberSortField;
import io.ubik.phonenumber.PhoneNumberStatus;
import io.ubik.phonenumber.PhoneNumberType;
import io.ubik.phonenumber.PublicListPhoneNumberResponse;
import io.ubik.phonenumber.ScheduleUpdate;
import io.ubik.phonenumber.TimeInterval;
import io.ubik.phonenumber.UpdatePhoneNumberRequest;
import io.ubik.phonenumber.ValidateEmergencyAddressRequest;
import io.ubik.phonenumber.ValidateEmergencyAddressResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.phoneNumbers() against the public phone number OpenAPI file: every
 * request is checked against the file, and the answers are its examples.
 */
class PhoneNumbersTest {

  private static final String SEARCH = "/api/v1/phone-number/search";
  private static final String LIST = "/api/v1/phone-number/list";
  private static final String ONE = "/api/v1/phone-number/{id}";
  private static final String PN1 = "/api/v1/phone-number/pn-1";
  private static final String VALIDATE = "/api/v1/phone-number/emergency-address/validate";
  private static final String READ = "login:" + TestKeys.ORG_ID + ":rw";
  private static final String WRITE =
      "login:" + TestKeys.ORG_ID + ":rw phone-number:" + TestKeys.ORG_ID + ":rw";
  private static final PublicOpenAPI FILE = PublicOpenAPI.PHONE_NUMBER;

  private StubServer server;
  private UBIK client;

  @BeforeEach
  void setUp() throws Exception {
    server = new StubServer();
    server.route(
        CdrsTest.TOKEN_PATH,
        200,
        "text/plain",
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

    PublicListPhoneNumberResponse found = client.phoneNumbers().search(" 514 ");

    StubServer.Request request = server.requests(SEARCH).get(0);
    assertEquals("GET", request.method);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID + "&q=%20514%20", request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(found), "$");
  }

  @Test
  void searchRefusesBeforeSendingAQTheAPIWouldFindEmpty() {
    // The API removes control characters, then Go's spaces: nothing would be left of these.
    String[] empty = {"", " ", "\u0000", "\u0007\t\u001F", "\u007F\u0085\u009F", " 　\u0001"};
    for (String q : empty) {
      assertThrows(IllegalArgumentException.class, () -> client.phoneNumbers().search(q), "q=" + q);
    }
    assertThrows(NullPointerException.class, () -> client.phoneNumbers().search(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aRefusedSearchKeepsItsStatus() {
    String body = FILE.responseExample("GET", SEARCH, "400", "text/plain", null);
    server.route(SEARCH, 400, "text/plain", body);
    UBIKException e = assertThrows(UBIKException.class, () -> client.phoneNumbers().search("514"));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: " + body, e.getMessage());
  }

  // list

  @Test
  void listWithoutARequestSendsEveryNumberByNumberAscending() {
    String example = example("POST", LIST, "200");
    server.route(LIST, 200, "text/plain", example);

    Page<GetPhoneNumberResponse> page = client.phoneNumbers().list();

    StubServer.Request request = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"list_query\":{\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"phone_number_e164\",\"is_ascending\":true},"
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
    client.phoneNumbers().list(
        ListPhoneNumberRequest.newBuilder()
            .setId(Operator.EQUAL, "pn-1", "pn-2")
            .setPhoneNumberE164(Operator.NOT_EQUAL, "+15145550123")
            .setDescription(Operator.GREATER_OR_EQUAL, "M")
            .setCreationTimestampMilli(Operator.LESS, 1765000000000L)
            .setStatus(Operator.EQUAL, PhoneNumberStatus.ACTIVE)
            .setType(Operator.EQUAL, PhoneNumberType.VOICE, PhoneNumberType.FAX)
            .setBillingIdentityId(Operator.EQUAL, "", "identity-1")
            .setSort(PhoneNumberSortField.CREATION_TIMESTAMP_MILLI, false)
            .setNbPerPage(10)
            .setPage(2)
            .build());

    StubServer.Request sent = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    JsonObject query = JsonParser.parseString(sent.body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"id\",\"operator\":\"=\",\"values\":[\"pn-1\",\"pn-2\"]},"
                + "{\"field_name\":\"phone_number_e164\",\"operator\":\"!=\",\"values\":[\"+15145550123\"]},"
                + "{\"field_name\":\"description\",\"operator\":\">=\",\"values\":[\"M\"]},"
                + "{\"field_name\":\"creation_timestamp_milli\",\"operator\":\"<\",\"values\":[\"1765000000000\"]},"
                + "{\"field_name\":\"status\",\"operator\":\"=\",\"values\":[\"ACTIVE\"]},"
                + "{\"field_name\":\"type\",\"operator\":\"=\",\"values\":[\"VOICE\",\"FAX\"]},"
                + "{\"field_name\":\"billing_identity_id\",\"operator\":\"=\",\"values\":[\"\",\"identity-1\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":false}"),
        query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":10,\"page\":2}"), query.get("limit"));
  }

  @Test
  void eachSortFieldIsAcceptedByTheContract() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    for (PhoneNumberSortField field : PhoneNumberSortField.values()) {
      client.phoneNumbers().list(ListPhoneNumberRequest.newBuilder().setSort(field, true).build());
    }
    List<StubServer.Request> requests = server.requests(LIST);
    assertEquals(PhoneNumberSortField.values().length, requests.size());
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    }
  }

  @Test
  void listWalksEveryPage() {
    JsonObject number =
        JsonParser.parseString(example("POST", LIST, "200")).getAsJsonObject()
            .getAsJsonArray("data").get(0).getAsJsonObject();
    for (int p = 1; p <= 2; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p == 1 ? 2 : 1); i++) {
        JsonObject copy = number.deepCopy();
        copy.addProperty("id", "pn-" + p + "-" + i);
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 3);
      server.route(LIST, 200, "text/plain", page.toString());
    }
    List<String> ids = new ArrayList<>();
    for (GetPhoneNumberResponse n :
        client.phoneNumbers().list(ListPhoneNumberRequest.newBuilder().setNbPerPage(2).build()).iterateAll()) {
      ids.add(n.getId());
    }
    assertEquals(List.of("pn-1-0", "pn-1-1", "pn-2-0"), ids);
    assertEquals(2, server.requests(LIST).size());
  }

  @Test
  void theListRequestRefusesWhatTheAPIRefuses() {
    ListPhoneNumberRequest.Builder builder = ListPhoneNumberRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(
        IllegalArgumentException.class,
        () -> builder.setStatus(Operator.EQUAL, PhoneNumberStatus.UNRECOGNIZED));
    assertThrows(
        IllegalArgumentException.class,
        () -> builder.setType(Operator.EQUAL, PhoneNumberType.VOICE, PhoneNumberType.UNRECOGNIZED));
    assertThrows(NullPointerException.class, () -> builder.setId(Operator.EQUAL, "a", (String) null));
    assertThrows(NullPointerException.class, () -> builder.setDescription(null, "a"));
    assertThrows(NullPointerException.class, () -> builder.setSort(null, true));
    ListPhoneNumberRequest request = builder.build();
    assertEquals(PhoneNumberSortField.PHONE_NUMBER_E164, request.getSortField());
    assertTrue(request.getIsAscending());
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", ONE, "200");
    server.route(PN1, 200, "text/plain", example);

    GetPhoneNumberResponse number = client.phoneNumbers().get("pn-1");

    StubServer.Request request = server.requests(PN1).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(number), "$");
    JsonObject wire = JsonParser.parseString(example).getAsJsonObject();
    assertEquals(wire.get("type").getAsString(), number.getType().getValue());
    assertEquals(wire.get("status").getAsString(), number.getStatus().getValue());
    assertEquals(
        wire.getAsJsonObject("incoming_calls_open").get("destination_type").getAsString(),
        number.getIncomingCallsOpen().getDestinationType().getValue());
  }

  @Test
  void unknownEnumValuesAreUnrecognizedAndKeepTheirValue() {
    JsonObject example = JsonParser.parseString(example("GET", ONE, "200")).getAsJsonObject();
    example.addProperty("type", "SMS");
    example.addProperty("status", "PORTING");
    example.getAsJsonObject("incoming_calls_open").addProperty("destination_type", "QUEUE");
    server.route(PN1, 200, "text/plain", example.toString());

    GetPhoneNumberResponse number = client.phoneNumbers().get("pn-1");

    assertEquals(PhoneNumberType.UNRECOGNIZED, number.getType());
    assertEquals("SMS", number.getTypeValue());
    assertEquals(PhoneNumberStatus.UNRECOGNIZED, number.getStatus());
    assertEquals("PORTING", number.getStatusValue());
    assertEquals(DestinationType.UNRECOGNIZED, number.getIncomingCallsOpen().getDestinationType());
    assertEquals("QUEUE", number.getIncomingCallsOpen().getDestinationTypeValue());
  }

  @Test
  void aMissingNumberIsANotFoundException() {
    server.route(PN1, 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.phoneNumbers().get("pn-1"));
    assertThrows(IllegalArgumentException.class, () -> client.phoneNumbers().get(""));
  }

  // update

  @Test
  void anUpdateWithEveryPartFollowsTheContract() {
    String example = example("PATCH", ONE, "200");
    server.route(PN1, 200, "text/plain", example);

    GetPhoneNumberResponse updated =
        client.phoneNumbers().update(
            "pn-1",
            UpdatePhoneNumberRequest.newBuilder()
                .setDescription("Main line")
                .setIncomingCallsOpen(IncomingCallsUpdate.extension("ext-1"))
                .setIncomingCallsClosed(IncomingCallsUpdate.hangup())
                .setBusinessHours(
                    ScheduleUpdate.newBuilder()
                        .setMonday(TimeInterval.of(9, 0, 12, 0), TimeInterval.of(13, 0, 17, 30))
                        .setSunday()
                        .build())
                .setHolidays(
                    List.of(
                        Holiday.fixed("Christmas", 1766638800000L, 1766725200000L, IncomingCalls.voicemail("ext-1")),
                        Holiday.fixed("Boxing day", 1766725200000L, 1766811600000L, IncomingCalls.hangup())))
                .setTimezone("America/Montreal")
                .setLanguage("fr")
                .setOwnerEmails("julie@example.com", "marc@example.com")
                .setOwnerAuthGroupIds("group-1", "group-2")
                .setEmergencyAddress(address())
                .setFaxNotificationEmails(FaxNotificationEmail.of("fax@example.com", "en"))
                .build());

    StubServer.Request request = server.requests(PN1).get(0);
    assertEquals("PATCH", request.method);
    FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    assertEquals(WRITE, lastTokenScope());
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"update\":{"
                + "\"description\":{\"value\":\"Main line\"},"
                + "\"incoming_calls_open\":{\"destination_type\":{\"value\":\"EXTENSION\"},\"destination\":{\"value\":\"ext-1\"}},"
                + "\"incoming_calls_closed\":{\"destination_type\":{\"value\":\"HANGUP\"}},"
                + "\"business_hours\":{\"monday\":{\"value\":["
                + "{\"start_hours\":9,\"start_minutes\":0,\"end_hours\":12,\"end_minutes\":0},"
                + "{\"start_hours\":13,\"start_minutes\":0,\"end_hours\":17,\"end_minutes\":30}]},"
                + "\"sunday\":{\"value\":[]}},"
                + "\"holidays\":{\"holiday_list\":{\"value\":["
                + "{\"description\":\"Christmas\",\"type\":\"FIXED\",\"fixed_holiday\":{\"start_timestamp_milli\":1766638800000,\"end_timestamp_milli\":1766725200000},"
                + "\"incoming_calls\":{\"destination_type\":\"VOICEMAIL\",\"destination\":\"ext-1\"}},"
                + "{\"description\":\"Boxing day\",\"type\":\"FIXED\",\"fixed_holiday\":{\"start_timestamp_milli\":1766725200000,\"end_timestamp_milli\":1766811600000},"
                + "\"incoming_calls\":{\"destination_type\":\"HANGUP\",\"destination\":\"\"}}]}},"
                + "\"general_settings\":{\"timezone\":{\"value\":\"America/Montreal\"},\"language\":{\"value\":\"fr\"},\"owner_email_list\":{\"value\":[\"julie@example.com\",\"marc@example.com\"]},\"owner_auth_group_id_list\":{\"value\":[\"group-1\",\"group-2\"]}},"
                + "\"emergency_address\":{\"line1\":\"1 Example Street\",\"line2\":\"\",\"city\":\"Montreal\",\"zone_code\":\"QC\",\"postal_code\":\"H2X 1Y4\",\"country_code\":\"CA\"},"
                + "\"fax_settings\":{\"notification\":{\"email_list\":[{\"email\":\"fax@example.com\",\"language\":\"en\"}]}}}}"),
        JsonParser.parseString(request.body));
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(updated), "$");
  }

  @Test
  void eachDestinationFollowsTheContract() {
    server.route(PN1, 200, "text/plain", example("PATCH", ONE, "200"));
    IncomingCallsUpdate[] destinations = {
      IncomingCallsUpdate.hangup(),
      IncomingCallsUpdate.extension("ext-1"),
      IncomingCallsUpdate.phoneNumber("pn-2"),
      IncomingCallsUpdate.ivr("ivr-1")
    };
    IncomingCalls[] holidayDestinations = {
      IncomingCalls.hangup(),
      IncomingCalls.extension("ext-1"),
      IncomingCalls.phoneNumber("pn-2"),
      IncomingCalls.ivr("ivr-1"),
      IncomingCalls.voicemail("ext-1")
    };
    for (IncomingCallsUpdate destination : destinations) {
      client.phoneNumbers().update(
          "pn-1", UpdatePhoneNumberRequest.newBuilder().setIncomingCallsOpen(destination).build());
    }
    for (IncomingCalls destination : holidayDestinations) {
      client.phoneNumbers().update(
          "pn-1",
          UpdatePhoneNumberRequest.newBuilder()
              .setHolidays(List.of(Holiday.fixed("Day", 1L, 2L, destination)))
              .build());
    }
    List<StubServer.Request> requests = server.requests(PN1);
    assertEquals(9, requests.size());
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    }
    assertEquals(
        JsonParser.parseString("{\"destination_type\":{\"value\":\"IVR\"},\"destination\":{\"value\":\"ivr-1\"}}"),
        JsonParser.parseString(requests.get(3).body).getAsJsonObject().getAsJsonObject("update").get("incoming_calls_open"));
    assertEquals(
        JsonParser.parseString("{\"destination_type\":\"PHONE_NUMBER\",\"destination\":\"pn-2\"}"),
        JsonParser.parseString(requests.get(6).body).getAsJsonObject().getAsJsonObject("update")
            .getAsJsonObject("holidays").getAsJsonObject("holiday_list").getAsJsonArray("value")
            .get(0).getAsJsonObject().get("incoming_calls"));
  }

  @Test
  void onlyThePartsSetAreSentAndRemoveSendsAnEmptyList() {
    server.route(PN1, 200, "text/plain", example("PATCH", ONE, "200"));
    client.phoneNumbers().update("pn-1", UpdatePhoneNumberRequest.newBuilder().build());
    client.phoneNumbers().update(
        "pn-1",
        UpdatePhoneNumberRequest.newBuilder().removeHolidays().removeFaxNotificationEmails().setLanguage("en").build());
    List<StubServer.Request> requests = server.requests(PN1);
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    }
    assertEquals(
        JsonParser.parseString("{}"),
        JsonParser.parseString(requests.get(0).body).getAsJsonObject().get("update"));
    assertEquals(
        JsonParser.parseString(
            "{\"holidays\":{\"holiday_list\":{\"value\":[]}},"
                + "\"fax_settings\":{\"notification\":{\"email_list\":[]}},"
                + "\"general_settings\":{\"language\":{\"value\":\"en\"}}}"),
        JsonParser.parseString(requests.get(1).body).getAsJsonObject().get("update"));
  }

  @Test
  void eachWeekdayIsSentUnderItsOwnName() {
    server.route(PN1, 200, "text/plain", example("PATCH", ONE, "200"));
    TimeInterval nine = TimeInterval.of(9, 0, 17, 0);
    client.phoneNumbers().update(
        "pn-1",
        UpdatePhoneNumberRequest.newBuilder()
            .setBusinessHours(
                ScheduleUpdate.newBuilder()
                    .setMonday(nine)
                    .setTuesday(nine)
                    .setWednesday(nine)
                    .setThursday(nine)
                    .setFriday(nine)
                    .setSaturday()
                    .setSunday()
                    .build())
            .build());
    StubServer.Request request = server.requests(PN1).get(0);
    FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    String open = "{\"value\":[{\"start_hours\":9,\"start_minutes\":0,\"end_hours\":17,\"end_minutes\":0}]}";
    String closed = "{\"value\":[]}";
    assertEquals(
        JsonParser.parseString(
            "{\"monday\":" + open + ",\"tuesday\":" + open + ",\"wednesday\":" + open
                + ",\"thursday\":" + open + ",\"friday\":" + open + ",\"saturday\":" + closed
                + ",\"sunday\":" + closed + "}"),
        JsonParser.parseString(request.body).getAsJsonObject().getAsJsonObject("update").get("business_hours"));
  }

  @Test
  void aBuilderUsedAfterBuildDoesntChangeTheRequestBuilt() {
    UpdatePhoneNumberRequest.Builder builder = UpdatePhoneNumberRequest.newBuilder().setLanguage("en");
    UpdatePhoneNumberRequest first = builder.build();
    builder.setTimezone("America/Montreal").setDescription("Changed");
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"o\",\"update\":{\"general_settings\":{\"language\":{\"value\":\"en\"}}}}"),
        JsonParser.parseString(first.toJson("o")));
  }

  @Test
  void theUpdateRefusesBeforeSendingWhatCantBeRight() {
    UpdatePhoneNumberRequest.Builder builder = UpdatePhoneNumberRequest.newBuilder();
    assertThrows(NullPointerException.class, () -> builder.setDescription(null));
    assertThrows(NullPointerException.class, () -> builder.setIncomingCallsOpen(null));
    assertThrows(NullPointerException.class, () -> builder.setEmergencyAddress(null));
    assertThrows(NullPointerException.class, () -> builder.setHolidays(Collections.singletonList(null)));
    FaxNotificationEmail[] eleven = new FaxNotificationEmail[11];
    for (int i = 0; i < 11; i++) {
      eleven[i] = FaxNotificationEmail.of("fax" + i + "@example.com", "en");
    }
    assertThrows(IllegalArgumentException.class, () -> builder.setFaxNotificationEmails(eleven));
    builder.setFaxNotificationEmails(java.util.Arrays.copyOf(eleven, 10));
    assertThrows(IllegalArgumentException.class, () -> IncomingCallsUpdate.extension(""));
    assertThrows(NullPointerException.class, () -> IncomingCalls.voicemail(null));
    assertIntervalRefused("startHours must be between 0 and 23", 24, 0, 24, 30);
    assertIntervalRefused("startHours must be between 0 and 23", -1, 0, 10, 0);
    assertIntervalRefused("startMinutes must be between 0 and 59", 9, 60, 10, 0);
    assertIntervalRefused("endHours must be between 0 and 23", 9, 0, 24, 0);
    assertIntervalRefused("endMinutes must be between 0 and 59", 9, 0, 10, 60);
    assertThrows(IllegalArgumentException.class, () -> TimeInterval.of(9, 0, 9, 0));
    assertThrows(IllegalArgumentException.class, () -> TimeInterval.of(10, 0, 9, 59));
    assertEquals(59, TimeInterval.of(0, 0, 23, 59).getEndMinutes());
    assertThrows(IllegalArgumentException.class, () -> Holiday.fixed("Day", 2L, 2L, IncomingCalls.hangup()));
    assertThrows(NullPointerException.class, () -> ScheduleUpdate.newBuilder().setMonday((TimeInterval) null));
    assertThrows(NullPointerException.class, () -> Holiday.fixed(null, 1L, 2L, IncomingCalls.hangup()));
    assertThrows(NullPointerException.class, () -> Holiday.fixed("Day", 1L, 2L, null));
    assertThrows(
        NullPointerException.class,
        () -> ValidateEmergencyAddressRequest.newBuilder(address()).setPhoneNumberE164(null));
    assertThrows(
        NullPointerException.class,
        () -> ValidateEmergencyAddressRequest.newBuilder(address()).setJurisdiction(null));
  }

  @Test
  void eachPublishedUpdate404IsANotFoundExceptionWithItsMessage() {
    String[] names = {"unknown_extension", "unknown_virtual_receptionist", "unknown_phone_number", "org_not_found"};
    for (String name : names) {
      String body = FILE.responseExample("PATCH", ONE, "404", "text/plain", name);
      // One path per answer: the stub server repeats a path's last answer.
      server.route("/api/v1/phone-number/" + name, 404, "text/plain", body);
      NotFoundException e =
          assertThrows(
              NotFoundException.class,
              () -> client.phoneNumbers().update(name, UpdatePhoneNumberRequest.newBuilder().setLanguage("en").build()));
      assertEquals("HTTP 404: " + body, e.getMessage());
    }
  }

  @Test
  void anUnreachableEmergencyProviderIsA503() {
    String body = FILE.responseExample("PATCH", ONE, "503", "text/plain", null);
    server.route(PN1, 503, "text/plain", body);
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.phoneNumbers().update("pn-1", UpdatePhoneNumberRequest.newBuilder().setEmergencyAddress(address()).build()));
    assertEquals(503, e.getStatusCode());
  }

  @Test
  void aKeyWithoutTheWriteRightIsAPermissionDeniedException() {
    server.route(PN1, 403, "text/plain", "forbidden");
    assertThrows(
        PermissionDeniedException.class,
        () -> client.phoneNumbers().update("pn-1", UpdatePhoneNumberRequest.newBuilder().setLanguage("en").build()));
  }

  private static void assertIntervalRefused(String message, int sh, int sm, int eh, int em) {
    IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> TimeInterval.of(sh, sm, eh, em));
    assertEquals(message, e.getMessage());
  }

  // remove

  @Test
  void removeFollowsTheContract() {
    // The service sends the JSON null as text/plain; the example parser reads that example as none.
    server.route(PN1, 200, "text/plain", "null");

    client.phoneNumbers().remove("pn-1");

    StubServer.Request request = server.requests(PN1).get(0);
    assertEquals("DELETE", request.method);
    FILE.assertValidRequest("DELETE", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(WRITE, lastTokenScope());
  }

  @Test
  void removingTheLastNumberIsA409WithTheAPIsMessage() {
    String body = FILE.responseExample("DELETE", ONE, "409", "text/plain", null);
    server.route(PN1, 409, "text/plain", body);
    UBIKException e = assertThrows(UBIKException.class, () -> client.phoneNumbers().remove("pn-1"));
    assertEquals(409, e.getStatusCode());
    assertEquals("HTTP 409: " + body, e.getMessage());
  }

  @Test
  void eachPublishedRemove403IsAPermissionDeniedException() {
    for (String name : new String[] {"not_a_member", "cannot_write_phone_numbers"}) {
      String body = FILE.responseExample("DELETE", ONE, "403", "text/plain", name);
      server.route("/api/v1/phone-number/" + name, 403, "text/plain", body);
      assertThrows(PermissionDeniedException.class, () -> client.phoneNumbers().remove(name));
    }
    server.route(PN1, 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.phoneNumbers().remove("pn-1"));
  }

  // check an emergency address

  @Test
  void aCheckWithoutJurisdictionFollowsTheContract() {
    String accepted = FILE.responseExample("POST", VALIDATE, "200", "application/json", "accepted");
    server.route(VALIDATE, 200, "text/plain", accepted);

    ValidateEmergencyAddressResponse answer =
        client.phoneNumbers().checkEmergencyAddress(
            ValidateEmergencyAddressRequest.newBuilder(address()).setPhoneNumberE164("+15145550123").build());

    StubServer.Request request = server.requests(VALIDATE).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    JsonObject body = JsonParser.parseString(request.body).getAsJsonObject();
    assertEquals(TestKeys.ORG_ID, body.get("org_id").getAsString());
    assertEquals("+15145550123", body.get("phone_number_e164").getAsString());
    assertFalse(body.has("jurisdiction"), "left out: checked as a phone number's emergency address");
    assertEquals(Json.GSON.toJsonTree(address()), body.get("address"));
    assertEquals(READ, lastTokenScope());
    assertTrue(answer.getValid());
    assertNull(answer.getMessage());
    assertNull(answer.getSuggestion());
  }

  @Test
  void aRefusedAddressIsAnAnswerWithTheProvidersWords() {
    String refused = FILE.responseExample("POST", VALIDATE, "200", "application/json", "refused");
    server.route(VALIDATE, 200, "text/plain", refused);

    ValidateEmergencyAddressResponse answer =
        client.phoneNumbers().checkEmergencyAddress(
            ValidateEmergencyAddressRequest.newBuilder(address()).setJurisdiction(Jurisdiction.CA).build());

    StubServer.Request request = server.requests(VALIDATE).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals("CA", JsonParser.parseString(request.body).getAsJsonObject().get("jurisdiction").getAsString());
    assertFalse(JsonParser.parseString(request.body).getAsJsonObject().has("phone_number_e164"));
    assertFalse(answer.getValid());
    CdrsTest.assertContains(JsonParser.parseString(refused), Json.GSON.toJsonTree(answer), "$");
  }

  @Test
  void anAddressTheAPIRefusesIsA400() {
    assertCheckStatus("400");
  }

  @Test
  void anUnreachableProviderOnACheckIsA503() {
    assertCheckStatus("503");
    assertThrows(NullPointerException.class, () -> ValidateEmergencyAddressRequest.newBuilder(null));
  }

  private void assertCheckStatus(String status) {
    String body = FILE.responseExample("POST", VALIDATE, status, "text/plain", null);
    server.route(VALIDATE, Integer.parseInt(status), "text/plain", body);
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.phoneNumbers().checkEmergencyAddress(ValidateEmergencyAddressRequest.newBuilder(address()).build()));
    assertEquals(Integer.parseInt(status), e.getStatusCode());
    assertEquals("HTTP " + status + ": " + body, e.getMessage());
  }
}
