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
import io.ubik.contact.AddContactRequest;
import io.ubik.contact.Contact;
import io.ubik.contact.ContactPage;
import io.ubik.contact.ContactSortField;
import io.ubik.contact.ListContactRequest;
import io.ubik.contact.ListContactResponse;
import io.ubik.contact.PhoneNumber;
import io.ubik.contact.UpdateContactRequest;
import io.ubik.internal.Json;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * client.contacts() against the public contacts OpenAPI file: every request is checked against
 * the file, and the answers are its examples. The subscription is in ContactSubscriptionTest.
 */
class ContactsTest {

  private static final String SEARCH = "/api/v1/contact/search";
  private static final String LIST = "/api/v1/contact/list";
  private static final String ADD = "/api/v1/contact";
  private static final String ONE = "/api/v1/contact/{contact_id}";
  private static final String C1 = "/api/v1/contact/contact-1";
  private static final String READ = "login:" + TestKeys.ORG_ID + ":rw";
  private static final String WRITE = "login:" + TestKeys.ORG_ID + ":rw contact:" + TestKeys.ORG_ID + ":rw";
  private static final String NOT_A_MEMBER =
      "You need scope 'login:" + TestKeys.ORG_ID + ":rw' to perform this request";
  private static final String CANNOT_WRITE =
      "You need scope 'contact:" + TestKeys.ORG_ID + ":rw' to perform this request";
  private static final PublicOpenAPI FILE = PublicOpenAPI.CONTACTS;
  private static final PhoneNumber CELL = PhoneNumber.of("+15145550142", "Cellulaire");
  private static final PhoneNumber OFFICE = PhoneNumber.of("+14505550187", "Bureau");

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

  private JsonObject sentUpdate(UpdateContactRequest request) {
    server.route(C1, 200, "text/plain", example("PATCH", ONE, "200"));
    client.contacts().update("contact-1", request);
    List<StubServer.Request> sent = server.requests(C1);
    StubServer.Request last = sent.get(sent.size() - 1);
    FILE.assertValidRequest("PATCH", last.path, null, last.contentType, last.body);
    JsonObject body = JsonParser.parseString(last.body).getAsJsonObject();
    assertEquals(TestKeys.ORG_ID, body.remove("org_id").getAsString());
    assertEquals(1, body.size(), "only org_id and update are sent");
    return body.getAsJsonObject("update");
  }

  private JsonObject sentAdd(AddContactRequest request) {
    server.route(ADD, 201, "text/plain", example("POST", ADD, "201"));
    client.contacts().add(request);
    List<StubServer.Request> sent = server.requests(ADD);
    StubServer.Request last = sent.get(sent.size() - 1);
    FILE.assertValidRequest("POST", last.path, null, last.contentType, last.body);
    return JsonParser.parseString(last.body).getAsJsonObject();
  }

  // search

  @Test
  void searchFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", SEARCH, "200");
    server.route(SEARCH, 200, "text/plain", example);

    ListContactResponse found = client.contacts().search(" Marie ");

    StubServer.Request request = server.requests(SEARCH).get(0);
    assertEquals("GET", request.method);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID + "&q=%20Marie%20", request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(found), "$");
    PhoneNumber first = found.getData().get(0).getPhoneNumberList().get(0);
    assertEquals("+15145550142", first.getPhoneNumberE164());
    assertEquals("Cellulaire", first.getDescription());
  }

  @Test
  void searchRefusesBeforeSendingAQTheAPIWouldFindEmpty() {
    for (String q : new String[] {"", " ", "\u0000", "\u0007\t\u001F", " 　\u0001"}) {
      assertThrows(IllegalArgumentException.class, () -> client.contacts().search(q), "q=" + q);
    }
    assertThrows(NullPointerException.class, () -> client.contacts().search(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aSearchWithoutTheLoginRightIsDenied() {
    server.route(SEARCH, 403, "text/plain", NOT_A_MEMBER);
    assertThrows(PermissionDeniedException.class, () -> client.contacts().search("Marie"));
  }

  // list

  @Test
  void listWithoutARequestSendsEveryContactByCreationTimeAscending100PerPage() {
    String example = example("POST", LIST, "200");
    server.route(LIST, 200, "text/plain", example);

    ContactPage page = client.contacts().list();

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
    assertEquals(wire.get("seq").getAsLong(), page.getSeq());
    CdrsTest.assertContains(wire.getAsJsonArray("data"), Json.GSON.toJsonTree(page.getData()), "$.data");
  }

  @Test
  void eachPageHasItsOwnSeqAndTheLargestOneIsExact() {
    String one = "{\"id\":\"c\",\"phone_number_list\":[]}";
    ListContactRequest request = ListContactRequest.newBuilder().setNbPerPage(1).build();
    server.route(LIST, 200, "text/plain", "{\"data\":[" + one + "],\"total\":2,\"seq\":0}");
    server.route(LIST, 200, "text/plain", "{\"data\":[" + one + "],\"total\":2,\"seq\":9223372036854775807}");
    ContactPage first = client.contacts().list(request);
    ContactPage second = first.getNextPage();

    assertEquals(0, first.getSeq());
    assertEquals(Long.MAX_VALUE, second.getSeq());
    assertTrue(first.hasNextPage());
    assertNull(second.getNextPage());
    int items = 0;
    for (Contact contact : first.iterateAll()) {
      assertEquals("c", contact.getId());
      items++;
    }
    assertEquals(2, items);
  }

  @Test
  void listSendsEachFilterTheOrderAndThePage() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    client.contacts().list(
        ListContactRequest.newBuilder()
            .setId(Operator.EQUAL, "contact-1", "contact-2")
            .setFullname(Operator.NOT_EQUAL, "Marie Tremblay")
            .setCompanyName(Operator.GREATER, "M")
            .setCreationTimestampMilli(Operator.LESS_OR_EQUAL, 1765000000000L)
            .setSort(ContactSortField.FULLNAME, false)
            .setNbPerPage(10)
            .setPage(3)
            .build());

    StubServer.Request sent = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    JsonObject query = JsonParser.parseString(sent.body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"id\",\"operator\":\"=\",\"values\":[\"contact-1\",\"contact-2\"]},"
                + "{\"field_name\":\"fullname\",\"operator\":\"!=\",\"values\":[\"Marie Tremblay\"]},"
                + "{\"field_name\":\"company_name\",\"operator\":\">\",\"values\":[\"M\"]},"
                + "{\"field_name\":\"creation_timestamp_milli\",\"operator\":\"<=\",\"values\":[\"1765000000000\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(JsonParser.parseString("{\"field_name\":\"fullname\",\"is_ascending\":false}"), query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":10,\"page\":3}"), query.get("limit"));
  }

  @Test
  void eachSortFieldIsAcceptedByTheContract() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    for (ContactSortField field : ContactSortField.values()) {
      client.contacts().list(ListContactRequest.newBuilder().setSort(field, true).build());
    }
    List<StubServer.Request> requests = server.requests(LIST);
    assertEquals(ContactSortField.values().length, requests.size());
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    }
  }

  @Test
  @Timeout(10) // a page number that never moves would walk forever
  void listWalksEveryPage() {
    JsonObject contact =
        JsonParser.parseString(example("POST", LIST, "200")).getAsJsonObject()
            .getAsJsonArray("data").get(0).getAsJsonObject();
    for (int p = 1; p <= 2; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p == 1 ? 2 : 1); i++) {
        JsonObject copy = contact.deepCopy();
        copy.addProperty("id", "contact-" + p + "-" + i);
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 3);
      server.route(LIST, 200, "text/plain", page.toString());
    }
    List<String> ids = new ArrayList<>();
    for (Contact c : client.contacts().list(ListContactRequest.newBuilder().setNbPerPage(2).build()).iterateAll()) {
      ids.add(c.getId());
    }
    assertEquals(List.of("contact-1-0", "contact-1-1", "contact-2-0"), ids);
    List<StubServer.Request> sent = server.requests(LIST);
    assertEquals(2, sent.size());
    assertEquals(
        2,
        JsonParser.parseString(sent.get(1).body).getAsJsonObject().getAsJsonObject("list_query")
            .getAsJsonObject("limit").get("page").getAsInt());
  }

  @Test
  void theListRequestRefusesWhatTheAPIRefuses() {
    ListContactRequest.Builder builder = ListContactRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(NullPointerException.class, () -> builder.setId(Operator.EQUAL, "a", (String) null));
    assertThrows(NullPointerException.class, () -> builder.setFullname(null, "a"));
    assertThrows(NullPointerException.class, () -> builder.setCompanyName(Operator.EQUAL, null));
    assertThrows(NullPointerException.class, () -> builder.setCreationTimestampMilli(Operator.EQUAL, 1, (long[]) null));
    assertThrows(NullPointerException.class, () -> builder.setSort(null, true));
    ListContactRequest request = builder.build();
    assertEquals(ContactSortField.CREATION_TIMESTAMP_MILLI, request.getSortField());
    assertTrue(request.getIsAscending());
    assertEquals(100, request.getNbPerPage());
    assertEquals(1, request.getPage());
  }

  @Test
  void aRefusedListKeepsItsStatus() {
    server.route(LIST, 400, "text/plain", "invalid field_name");
    UBIKException e = assertThrows(UBIKException.class, () -> client.contacts().list());
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: invalid field_name", e.getMessage());
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", ONE, "200");
    server.route(C1, 200, "text/plain", example);

    Contact contact = client.contacts().get("contact-1");

    StubServer.Request request = server.requests(C1).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(contact), "$");
  }

  @Test
  void aMissingContactIsANotFoundException() {
    server.route(C1, 404, "text/plain", "contact not found");
    assertThrows(NotFoundException.class, () -> client.contacts().get("contact-1"));
  }

  @Test
  void anIdThatIsNotOnePathSegmentIsRefusedBeforeSending() {
    UpdateContactRequest change = UpdateContactRequest.newBuilder().setFullname("Marie").build();
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.contacts().get(id), id);
      assertThrows(IllegalArgumentException.class, () -> client.contacts().update(id, change), id);
      assertThrows(IllegalArgumentException.class, () -> client.contacts().remove(id), id);
    }
    assertThrows(NullPointerException.class, () -> client.contacts().get(null));
    assertThrows(NullPointerException.class, () -> client.contacts().update(null, change));
    assertThrows(NullPointerException.class, () -> client.contacts().remove(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void anIdIsSentAsOnePathSegment() {
    server.route("/api/v1/contact/a b", 200, "text/plain", example("GET", ONE, "200"));
    client.contacts().get("a b");
    assertEquals("/api/v1/contact/a%20b", server.requests("/api/v1/contact/a b").get(0).rawPath);
  }

  // add

  @Test
  void addFollowsTheContractAndAsksForLoginAndTheContactRight() {
    String example = example("POST", ADD, "201");
    server.route(ADD, 201, "text/plain", example);

    Contact added =
        client.contacts().add(
            AddContactRequest.newBuilder("Nathalie Roy", CELL, OFFICE).setCompanyName("Toitures Roy et fils").build());

    StubServer.Request request = server.requests(ADD).get(0);
    assertEquals("POST", request.method);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"fullname\":\"Nathalie Roy\","
                + "\"company_name\":\"Toitures Roy et fils\",\"phone_number_list\":["
                + "{\"phone_number_e164\":\"+15145550142\",\"description\":\"Cellulaire\"},"
                + "{\"phone_number_e164\":\"+14505550187\",\"description\":\"Bureau\"}]}"),
        JsonParser.parseString(request.body));
    assertEquals(WRITE, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(added), "$");
  }

  @Test
  void theCompanyIsSentOnlyWhenSetAndTheNumbersInTheirOrder() {
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"fullname\":\"Luc\",\"phone_number_list\":["
                + "{\"phone_number_e164\":\"+14505550187\",\"description\":\"Bureau\"},"
                + "{\"phone_number_e164\":\"+15145550142\",\"description\":\"Cellulaire\"}]}"),
        sentAdd(AddContactRequest.newBuilder("Luc", List.of(OFFICE, CELL)).build()));
    assertEquals(
        "",
        sentAdd(AddContactRequest.newBuilder("Luc", CELL).setCompanyName("").build()).get("company_name").getAsString());
  }

  @Test
  void anAddRefusesNullAndNoNumberBeforeSending() {
    assertThrows(IllegalArgumentException.class, () -> AddContactRequest.newBuilder("Luc", List.of()));
    assertThrows(NullPointerException.class, () -> AddContactRequest.newBuilder(null, CELL));
    assertThrows(NullPointerException.class, () -> AddContactRequest.newBuilder("Luc", (PhoneNumber) null));
    assertThrows(NullPointerException.class, () -> AddContactRequest.newBuilder("Luc", CELL, (PhoneNumber) null));
    assertThrows(NullPointerException.class, () -> AddContactRequest.newBuilder("Luc", (List<PhoneNumber>) null));
    assertThrows(NullPointerException.class, () -> AddContactRequest.newBuilder("Luc", CELL).setCompanyName(null));
    assertThrows(NullPointerException.class, () -> PhoneNumber.of(null, ""));
    assertThrows(NullPointerException.class, () -> PhoneNumber.of("+15145550142", null));
    assertThrows(NullPointerException.class, () -> client.contacts().add(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aNumberListChangedAfterTheBuilderDoesntChangeTheRequest() {
    List<PhoneNumber> numbers = new ArrayList<>(List.of(CELL));
    AddContactRequest request = AddContactRequest.newBuilder("Luc", numbers).build();
    numbers.add(OFFICE);
    assertEquals(1, sentAdd(request).getAsJsonArray("phone_number_list").size());
  }

  @Test
  void aRefusedAddKeepsItsStatus() {
    String message = FILE.responseExample("POST", ADD, "400", "text/plain", null);
    server.route(ADD, 400, "text/plain", message);
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.contacts().add(AddContactRequest.newBuilder("Luc", PhoneNumber.of("514-555-0176", "")).build()));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: " + message, e.getMessage());
  }

  @Test
  void anAddWithoutTheContactRightIsDenied() {
    server.route(ADD, 403, "text/plain", CANNOT_WRITE);
    assertThrows(
        PermissionDeniedException.class,
        () -> client.contacts().add(AddContactRequest.newBuilder("Luc", CELL).build()));
  }

  // update

  @Test
  void anUpdateWithEveryFieldFollowsTheContract() {
    String example = example("PATCH", ONE, "200");
    server.route(C1, 200, "text/plain", example);

    Contact updated =
        client.contacts().update(
            "contact-1",
            UpdateContactRequest.newBuilder()
                .setFullname("Marie Tremblay")
                .setCompanyName("")
                .setPhoneNumbers(OFFICE, CELL)
                .build());

    StubServer.Request request = server.requests(C1).get(0);
    assertEquals("PATCH", request.method);
    FILE.assertValidRequest("PATCH", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"update\":{"
                + "\"fullname\":{\"value\":\"Marie Tremblay\"},"
                + "\"company_name\":{\"value\":\"\"},"
                + "\"phone_number_list\":{\"value\":["
                + "{\"phone_number_e164\":\"+14505550187\",\"description\":\"Bureau\"},"
                + "{\"phone_number_e164\":\"+15145550142\",\"description\":\"Cellulaire\"}]}}}"),
        JsonParser.parseString(request.body));
    assertEquals(WRITE, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(updated), "$");
  }

  @Test
  void onlyTheFieldsSetAreSent() {
    assertEquals(new JsonObject(), sentUpdate(UpdateContactRequest.newBuilder().build()));
    assertEquals(
        JsonParser.parseString("{\"fullname\":{\"value\":\"Luc\"}}"),
        sentUpdate(UpdateContactRequest.newBuilder().setFullname("Luc").build()));
    assertEquals(
        JsonParser.parseString("{\"company_name\":{\"value\":\"Roy\"}}"),
        sentUpdate(UpdateContactRequest.newBuilder().setCompanyName("Roy").build()));
    assertEquals(
        JsonParser.parseString(
            "{\"phone_number_list\":{\"value\":[{\"phone_number_e164\":\"+15145550142\",\"description\":\"Cellulaire\"}]}}"),
        sentUpdate(UpdateContactRequest.newBuilder().setPhoneNumbers(List.of(CELL)).build()));
  }

  @Test
  void theUpdateRefusesNullBeforeSending() {
    UpdateContactRequest.Builder builder = UpdateContactRequest.newBuilder();
    assertThrows(NullPointerException.class, () -> builder.setFullname(null));
    assertThrows(NullPointerException.class, () -> builder.setCompanyName(null));
    assertThrows(NullPointerException.class, () -> builder.setPhoneNumbers((PhoneNumber) null));
    assertThrows(NullPointerException.class, () -> builder.setPhoneNumbers(CELL, (PhoneNumber) null));
    assertThrows(NullPointerException.class, () -> builder.setPhoneNumbers((List<PhoneNumber>) null));
    assertThrows(NullPointerException.class, () -> client.contacts().update("contact-1", null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aBuilderUsedAfterBuildDoesntChangeTheRequestBuilt() {
    UpdateContactRequest.Builder builder = UpdateContactRequest.newBuilder().setFullname("Luc");
    UpdateContactRequest first = builder.build();
    builder.setFullname("Other").setPhoneNumbers(CELL);
    assertEquals(JsonParser.parseString("{\"fullname\":{\"value\":\"Luc\"}}"), sentUpdate(first));
  }

  @Test
  void aRefusedUpdateKeepsItsStatus() {
    server.route(C1, 400, "text/plain", "field fullname cannot be empty");
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.contacts().update("contact-1", UpdateContactRequest.newBuilder().setFullname("").build()));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: field fullname cannot be empty", e.getMessage());
  }

  @Test
  void anUpdateOfAMissingContactOrWithoutTheRightIsRefused() {
    UpdateContactRequest change = UpdateContactRequest.newBuilder().setFullname("Luc").build();
    server.route("/api/v1/contact/gone", 404, "text/plain", "contact not found");
    assertThrows(NotFoundException.class, () -> client.contacts().update("gone", change));
    server.route(C1, 403, "text/plain", CANNOT_WRITE);
    assertThrows(PermissionDeniedException.class, () -> client.contacts().update("contact-1", change));
  }

  @Test
  void aKeyWithoutTheRightIsRefusedAtTheTokenStep() throws Exception {
    StubServer fresh = new StubServer();
    try {
      fresh.route(CdrsTest.TOKEN_PATH, 400, "application/json", "{\"error\":\"invalid_scope\"}");
      UBIK other = CdrsTest.newClient(fresh);
      UBIKException e =
          assertThrows(
              UBIKException.class, () -> other.contacts().add(AddContactRequest.newBuilder("Luc", CELL).build()));
      assertEquals(400, e.getStatusCode());
      assertTrue(e.getMessage().contains("invalid_scope"), e.getMessage());
      assertEquals(0, fresh.requests(ADD).size());
    } finally {
      fresh.close();
    }
  }

  // remove

  @Test
  void removeFollowsTheContractAndAsksForLoginAndTheContactRight() {
    // The service sends the JSON null as text/plain.
    server.route(C1, 200, "text/plain", "null");

    client.contacts().remove("contact-1");

    StubServer.Request request = server.requests(C1).get(0);
    assertEquals("DELETE", request.method);
    FILE.assertValidRequest("DELETE", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(WRITE, lastTokenScope());
  }

  @Test
  void removingAMissingContactOrWithoutTheRightIsRefused() {
    server.route("/api/v1/contact/gone", 404, "text/plain", "contact not found");
    assertThrows(NotFoundException.class, () -> client.contacts().remove("gone"));
    server.route(C1, 403, "text/plain", CANNOT_WRITE);
    assertThrows(PermissionDeniedException.class, () -> client.contacts().remove("contact-1"));
  }
}
