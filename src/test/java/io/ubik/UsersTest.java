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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.cdr.Operator;
import io.ubik.internal.Json;
import io.ubik.user.GetUserResponse;
import io.ubik.user.ListUserRequest;
import io.ubik.user.ListUserResponse;
import io.ubik.user.UserSortField;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** client.users() against the public users OpenAPI file. */
class UsersTest {

  private static final String SEARCH = "/api/v1/user/search";
  private static final String LIST = "/api/v1/user/list";
  private static final String ONE = "/api/v1/user/{user_id}";
  private static final PublicOpenAPI FILE = PublicOpenAPI.USER;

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

  private void assertReadScope() {
    assertEquals(
        "login:" + TestKeys.ORG_ID + ":rw",
        CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).body, "scope"));
  }

  private static String example(String method, String path) {
    return FILE.responseExample(method, path, "200", "application/json", null);
  }

  @Test
  void searchFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", SEARCH);
    server.route(SEARCH, 200, "text/plain", example);

    ListUserResponse found = client.users().search(" Julie ");

    StubServer.Request sent = server.requests(SEARCH).get(0);
    assertEquals("GET", sent.method);
    FILE.assertValidRequest("GET", sent.path, sent.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID + "&q=%20Julie%20", sent.query);
    assertReadScope();
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(found), "$");
  }

  @Test
  void searchRefusesBeforeSendingAQTheAPIWouldFindEmpty() {
    for (String q : new String[] {"", " ", "\u0007\t", "\u0085 "}) {
      assertThrows(IllegalArgumentException.class, () -> client.users().search(q), "q=" + q);
    }
    assertThrows(NullPointerException.class, () -> client.users().search(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aRefusalKeepsItsStatusAndText() {
    server.route(SEARCH, 400, "text/plain", "field q cannot be empty");
    UBIKException e = assertThrows(UBIKException.class, () -> client.users().search("a"));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: field q cannot be empty", e.getMessage());
  }

  @Test
  void listWithoutARequestSendsEveryUserByName100PerPage() {
    String example = example("POST", LIST);
    server.route(LIST, 200, "text/plain", example);

    Page<GetUserResponse> page = client.users().list();

    StubServer.Request sent = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"list_query\":{\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"fullname\",\"is_ascending\":true},"
                + "\"limit\":{\"nb_per_page\":100,\"page\":1}}}"),
        JsonParser.parseString(sent.body));
    assertReadScope();
    JsonObject answer = JsonParser.parseString(example).getAsJsonObject();
    CdrsTest.assertContains(answer.get("data"), Json.GSON.toJsonTree(page.getData()), "$");
    assertEquals(answer.get("total").getAsLong(), page.getTotal());
  }

  @Test
  void aUserWithoutALoginAccountOrABillingIdentityHasNull() {
    server.route(LIST, 200, "text/plain", example("POST", LIST));
    GetUserResponse user = client.users().list().getData().get(1);
    assertEquals("Marc Tremblay", user.getFullname());
    assertEquals("", user.getAuthUserEmail());
    assertNull(user.getAuthUser());
    assertNull(user.getBillingIdentity());
  }

  @Test
  void aUserNamesThePeopleAndTheGroupsThatOwnIt() {
    server.route(LIST, 200, "text/plain",
        "{\"data\":[{\"id\":\"u1\",\"owner_list\":[{\"email\":\"sophie@example.com\",\"fullname\":\"Sophie Roy\","
            + "\"picture_url\":\"\"}],\"owner_auth_group_list\":[{\"id\":\"g1\",\"name\":\"Clinique\"}]},"
            + "{\"id\":\"u2\"}],\"total\":2}");
    List<GetUserResponse> users = client.users().list().getData();
    assertEquals("sophie@example.com", users.get(0).getOwnerList().get(0).getEmail());
    assertEquals("Sophie Roy", users.get(0).getOwnerList().get(0).getFullname());
    assertEquals("g1", users.get(0).getOwnerAuthGroupList().get(0).getId());
    assertEquals("Clinique", users.get(0).getOwnerAuthGroupList().get(0).getName());
    assertEquals(List.of(), users.get(1).getOwnerList(), "never null, even from an API without owners");
    assertEquals(List.of(), users.get(1).getOwnerAuthGroupList());
  }

  @Test
  void listSendsEachFilterTheOrderAndThePage() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    client.users().list(
        ListUserRequest.newBuilder()
            .setId(Operator.EQUAL, "id-1", "id-2")
            .setFullname(Operator.NOT_EQUAL, "Julie Gagnon")
            .setAuthUserEmail(Operator.EQUAL, "")
            .setBillingIdentityId(Operator.EQUAL, "identity-1", "")
            .setCreationTimestampMilli(Operator.LESS_OR_EQUAL, 0L)
            .setSort(UserSortField.CREATION_TIMESTAMP_MILLI, false)
            .setNbPerPage(10)
            .setPage(3)
            .build());

    StubServer.Request sent = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    JsonObject query = JsonParser.parseString(sent.body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"id\",\"operator\":\"=\",\"values\":[\"id-1\",\"id-2\"]},"
                + "{\"field_name\":\"fullname\",\"operator\":\"!=\",\"values\":[\"Julie Gagnon\"]},"
                + "{\"field_name\":\"auth_user_email\",\"operator\":\"=\",\"values\":[\"\"]},"
                + "{\"field_name\":\"billing_identity_id\",\"operator\":\"=\",\"values\":[\"identity-1\",\"\"]},"
                + "{\"field_name\":\"creation_timestamp_milli\",\"operator\":\"<=\",\"values\":[\"0\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":false}"),
        query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":10,\"page\":3}"), query.get("limit"));
  }

  @Test
  void aPageOutsideTheLimitsIsRefusedBeforeSending() {
    ListUserRequest.Builder builder = ListUserRequest.newBuilder();
    assertEquals(1, builder.setNbPerPage(1).build().getNbPerPage());
    assertEquals(100, builder.setNbPerPage(100).build().getNbPerPage());
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
  }

  @Test
  void listWalksEveryPage() {
    server.route(LIST, 200, "text/plain", "{\"data\":[{\"id\":\"a\"},{\"id\":\"b\"}],\"total\":3}");
    server.route(LIST, 200, "text/plain", "{\"data\":[{\"id\":\"c\"}],\"total\":3}");
    List<String> ids = new ArrayList<>();
    for (GetUserResponse user :
        client.users()
            .list(ListUserRequest.newBuilder().setNbPerPage(2).build())
            .iterateAll()) {
      ids.add(user.getId());
    }
    assertEquals(List.of("a", "b", "c"), ids);
    assertEquals(2, server.requests(LIST).size());
  }

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", ONE);
    server.route("/api/v1/user/user-1", 200, "text/plain", example);

    GetUserResponse user = client.users().get("user-1");

    StubServer.Request sent = server.requests("/api/v1/user/user-1").get(0);
    FILE.assertValidRequest("GET", sent.path, sent.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, sent.query);
    assertReadScope();
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(user), "$");
  }

  @Test
  void aUserThatDoesNotExistIsANotFoundException() {
    server.route("/api/v1/user/gone", 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.users().get("gone"));
  }

  @Test
  void anIdThatIsNotOnePathSegmentIsRefusedBeforeSending() {
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.users().get(id), id);
    }
    assertThrows(NullPointerException.class, () -> client.users().list(null));
    assertEquals(0, server.requests().size());
  }
}
