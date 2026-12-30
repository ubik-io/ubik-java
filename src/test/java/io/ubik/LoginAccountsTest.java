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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.cdr.Operator;
import io.ubik.internal.Json;
import io.ubik.loginaccount.GetUserResponse;
import io.ubik.loginaccount.ListUserRequest;
import io.ubik.loginaccount.ListUserResponse;
import io.ubik.loginaccount.MfaMethod;
import io.ubik.loginaccount.PictureSource;
import io.ubik.loginaccount.UserSortField;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.loginAccounts() against the public authentication OpenAPI file: search,
 * list with its filters, order and pages, and one login account by email.
 */
class LoginAccountsTest {

  private static final String SEARCH = "/api/v1/auth/user/search";
  private static final String LIST = "/api/v1/auth/user/list";
  private static final String GET_TEMPLATE = "/api/v1/auth/user/{b64Email}";
  private static final String SCOPE = "login:" + TestKeys.ORG_ID + ":rw";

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

  private String tokenScope() {
    return CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).body, "scope");
  }

  // search

  @Test
  void searchFollowsTheContractAndKeepsEveryValue() {
    String example = PublicOpenAPI.AUTH.postResponseExample(SEARCH, "200", null);
    server.route(SEARCH, 200, "application/json", example);

    ListUserResponse found = client.loginAccounts().search(" julie ");

    StubServer.Request request = server.requests(SEARCH).get(0);
    assertEquals("POST", request.method);
    PublicOpenAPI.AUTH.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    JsonObject body = JsonParser.parseString(request.body).getAsJsonObject();
    assertEquals(TestKeys.ORG_ID, body.get("org_id").getAsString());
    assertEquals(" julie ", body.get("q").getAsString(), "sent as given: the API trims it");
    assertEquals(SCOPE, tokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(found), "$");
    assertFalse(found.getData().isEmpty());
  }

  @Test
  void searchRefusesAnEmptyOrBlankQBeforeSending() {
    // Go's strings.TrimSpace, the API's trim, removes these: tab, line feed, vertical tab, form
    // feed, carriage return, space, U+0085, no-break space, and the other Unicode spaces.
    String[] blanks = {
      "", " ", "\t\n\u000B\f\r", "\u0085", "\u00A0", "\u1680",
      "\u2000\u2001\u2002\u2003\u2004\u2005\u2006\u2007\u2008\u2009\u200A",
      "\u2028\u2029\u202F\u205F\u3000"
    };
    for (String q : blanks) {
      assertThrows(IllegalArgumentException.class, () -> client.loginAccounts().search(q), "q=" + q);
    }
    assertThrows(NullPointerException.class, () -> client.loginAccounts().search(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void searchSendsAQWithOnlyACharacterGoDoesNotTrim() {
    // U+200B, U+180E and U+FEFF are not spaces for Go: the API searches them.
    server.route(SEARCH, 200, "application/json", "{\"data\":[],\"total\":0}");
    client.loginAccounts().search("\u200B");
    client.loginAccounts().search("\u180E");
    client.loginAccounts().search("\uFEFF");
    assertEquals(3, server.requests(SEARCH).size());
  }

  @Test
  void eachPublishedSearch400IsAUBIKException() {
    String body = "q cannot be empty";
    server.route(SEARCH, 400, "text/plain", body);
    UBIKException e = assertThrows(UBIKException.class, () -> client.loginAccounts().search("x"));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: " + body, e.getMessage());
  }

  @Test
  void aRefusedSearchIsAPermissionDeniedException() {
    server.route(SEARCH, 403, "text/plain", "forbidden");
    assertThrows(PermissionDeniedException.class, () -> client.loginAccounts().search("x"));
  }

  // list

  @Test
  void listWithoutARequestSendsEveryUserByEmailAscending() {
    String example = PublicOpenAPI.AUTH.postResponseExample(LIST, "200", null);
    server.route(LIST, 200, "application/json", example);

    Page<GetUserResponse> page = client.loginAccounts().list();

    StubServer.Request request = server.requests(LIST).get(0);
    PublicOpenAPI.AUTH.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"list_query\":{\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"email\",\"is_ascending\":true},"
                + "\"limit\":{\"nb_per_page\":100,\"page\":1}}}"),
        JsonParser.parseString(request.body));
    assertEquals(SCOPE, tokenScope());
    JsonObject wire = JsonParser.parseString(example).getAsJsonObject();
    assertEquals(wire.get("total").getAsLong(), page.getTotal());
    CdrsTest.assertContains(
        wire.getAsJsonArray("data"), Json.GSON.toJsonTree(page.getData()), "$.data");
  }

  @Test
  void listSendsEachFilterTheOrderAndThePage() {
    server.route(LIST, 200, "application/json", "{\"data\":[],\"total\":0}");
    ListUserRequest request =
        ListUserRequest.newBuilder()
            .setEmail(Operator.EQUAL, "julie@example.com", "marc@example.com")
            .setFullname(Operator.GREATER_OR_EQUAL, "M")
            .setLastActivityTimestampMilli(Operator.GREATER, 1765000000000L)
            .setLastActivityTimestampMilli(Operator.NOT_EQUAL, 0L, 1L)
            .setSort(UserSortField.LAST_ACTIVITY_TIMESTAMP_MILLI, false)
            .setNbPerPage(25)
            .setPage(3)
            .build();

    client.loginAccounts().list(request);

    StubServer.Request sent = server.requests(LIST).get(0);
    PublicOpenAPI.AUTH.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    JsonObject query =
        JsonParser.parseString(sent.body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"email\",\"operator\":\"=\",\"values\":[\"julie@example.com\",\"marc@example.com\"]},"
                + "{\"field_name\":\"fullname\",\"operator\":\">=\",\"values\":[\"M\"]},"
                + "{\"field_name\":\"last_activity_timestamp_milli\",\"operator\":\">\",\"values\":[\"1765000000000\"]},"
                + "{\"field_name\":\"last_activity_timestamp_milli\",\"operator\":\"!=\",\"values\":[\"0\",\"1\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"last_activity_timestamp_milli\",\"is_ascending\":false}"),
        query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":25,\"page\":3}"), query.get("limit"));
  }

  @Test
  void eachSortFieldIsAcceptedByTheContract() {
    server.route(LIST, 200, "application/json", "{\"data\":[],\"total\":0}");
    for (UserSortField field : UserSortField.values()) {
      client.loginAccounts().list(ListUserRequest.newBuilder().setSort(field, true).build());
    }
    List<StubServer.Request> requests = server.requests(LIST);
    assertEquals(UserSortField.values().length, requests.size());
    for (StubServer.Request request : requests) {
      PublicOpenAPI.AUTH.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    }
  }

  @Test
  void listWalksEveryPage() {
    JsonObject user =
        JsonParser.parseString(PublicOpenAPI.AUTH.postResponseExample(LIST, "200", null))
            .getAsJsonObject().getAsJsonArray("data").get(0).getAsJsonObject();
    for (int p = 1; p <= 3; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p < 3 ? 2 : 1); i++) {
        JsonObject copy = user.deepCopy();
        copy.addProperty("email", "user" + p + "-" + i + "@example.com");
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 5);
      server.route(LIST, 200, "application/json", page.toString());
    }

    List<String> emails = new ArrayList<>();
    for (GetUserResponse u :
        client.loginAccounts().list(ListUserRequest.newBuilder().setNbPerPage(2).build()).iterateAll()) {
      emails.add(u.getEmail());
    }

    assertEquals(
        List.of(
            "user1-0@example.com",
            "user1-1@example.com",
            "user2-0@example.com",
            "user2-1@example.com",
            "user3-0@example.com"),
        emails);
    List<StubServer.Request> requests = server.requests(LIST);
    assertEquals(3, requests.size());
    for (int i = 0; i < 3; i++) {
      JsonObject limit =
          JsonParser.parseString(requests.get(i).body).getAsJsonObject()
              .getAsJsonObject("list_query").getAsJsonObject("limit");
      assertEquals(i + 1, limit.get("page").getAsInt());
      assertEquals(2, limit.get("nb_per_page").getAsInt());
    }
  }

  @Test
  void aRefusedListIsAUBIKExceptionWithTheAPIsMessage() {
    String body = "field 'nope' is not allowed";
    server.route(LIST, 400, "text/plain", body);
    UBIKException e = assertThrows(UBIKException.class, () -> client.loginAccounts().list());
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: " + body, e.getMessage());
  }

  @Test
  void theListRequestRefusesWhatTheAPIRefuses() {
    ListUserRequest.Builder builder = ListUserRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(NullPointerException.class, () -> builder.setSort(null, true));
    assertThrows(NullPointerException.class, () -> builder.setEmail(null, "a@example.com"));
    assertThrows(NullPointerException.class, () -> builder.setEmail(Operator.EQUAL, null));
    assertThrows(
        NullPointerException.class,
        () -> builder.setFullname(Operator.EQUAL, "a", (String) null));
    assertThrows(
        NullPointerException.class,
        () -> builder.setLastActivityTimestampMilli(null, 0L));
    ListUserRequest request = builder.setNbPerPage(100).setPage(1).build();
    assertEquals(100, request.getNbPerPage());
    assertEquals(UserSortField.EMAIL, request.getSortField());
    assertTrue(request.getIsAscending());
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = PublicOpenAPI.AUTH.getResponseExample(GET_TEMPLATE, "200", "application/json", null);
    String path = "/api/v1/auth/user/anVsaWVAZXhhbXBsZS5jb20=";
    server.route(path, 200, "application/json", example);

    GetUserResponse user = client.loginAccounts().get("julie@example.com");

    StubServer.Request request = server.requests(path).get(0);
    assertEquals("GET", request.method);
    PublicOpenAPI.AUTH.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(SCOPE, tokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(user), "$");
    JsonElement method =
        JsonParser.parseString(example).getAsJsonObject().getAsJsonArray("mfa_config_list")
            .get(0).getAsJsonObject().get("method");
    assertEquals(method.getAsString(), user.getMfaConfigList().get(0).getMethod().getValue());
  }

  @Test
  void getSendsThePlusAndPaddingOfTheBase64AsIs() {
    // jo~e@example.com encodes to am9+ZUBleGFtcGxlLmNvbQ==: percent-encoding the + or the = would
    // make the API's base64 decoding fail.
    String path = "/api/v1/auth/user/am9+ZUBleGFtcGxlLmNvbQ==";
    server.route(path, 200, "application/json",
        PublicOpenAPI.AUTH.getResponseExample(GET_TEMPLATE, "200", "application/json", null));

    client.loginAccounts().get("jo~e@example.com");

    StubServer.Request request = server.requests(path).get(0);
    assertEquals(path, request.rawPath);
  }

  @Test
  void getSendsTheEmailAsTypedAndEncodesItsUtf8Bytes() {
    server.respond(200, "application/json",
        PublicOpenAPI.AUTH.getResponseExample(GET_TEMPLATE, "200", "application/json", null));

    client.loginAccounts().get("Julie@Example.com");
    client.loginAccounts().get("\u00e9lise@example.com");

    List<StubServer.Request> gets = new ArrayList<>();
    for (StubServer.Request request : server.requests()) {
      if (request.method.equals("GET")) {
        gets.add(request);
      }
    }
    assertEquals("/api/v1/auth/user/SnVsaWVARXhhbXBsZS5jb20=", gets.get(0).rawPath);
    assertEquals("/api/v1/auth/user/w6lsaXNlQGV4YW1wbGUuY29t", gets.get(1).rawPath);
  }

  @Test
  void getRefusesBeforeSendingAnEmailTheAPICantRead() {
    // ab?@example.com encodes to YWI/QGV4YW1wbGUuY29t: the / would split the path.
    IllegalArgumentException slash =
        assertThrows(IllegalArgumentException.class, () -> client.loginAccounts().get("ab?@example.com"));
    assertEquals(
        "The API can't read the email \"ab?@example.com\": its base64 holds a /", slash.getMessage());
    assertThrows(IllegalArgumentException.class, () -> client.loginAccounts().get(""));
    assertThrows(NullPointerException.class, () -> client.loginAccounts().get(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aUserOutsideTheOrganizationIsANotFoundException() {
    String path = "/api/v1/auth/user/anVsaWVAZXhhbXBsZS5jb20=";
    server.route(path, 404, "text/plain", "");
    NotFoundException e =
        assertThrows(NotFoundException.class, () -> client.loginAccounts().get("julie@example.com"));
    assertEquals("HTTP 404", e.getMessage());
  }

  @Test
  void eachPublishedGetErrorKeepsItsStatus() {
    String[][] cases = {
      {"400", "not_base64"}, {"400", "invalid_email"}, {"400", "org_id_empty"}, {"401", null}, {"403", null}
    };
    int n = 0;
    for (String[] c : cases) {
      String body = PublicOpenAPI.AUTH.getResponseExample(GET_TEMPLATE, c[0], "text/plain", c[1]);
      // One email per answer: the stub server repeats a path's last answer.
      String email = "user" + n++ + "@example.com";
      String path =
          "/api/v1/auth/user/"
              + java.util.Base64.getEncoder()
                  .encodeToString(email.getBytes(java.nio.charset.StandardCharsets.UTF_8));
      server.route(path, Integer.parseInt(c[0]), "text/plain", body);
      if (c[0].equals("403")) {
        assertThrows(PermissionDeniedException.class, () -> client.loginAccounts().get(email));
        continue;
      }
      UBIKException e = assertThrows(UBIKException.class, () -> client.loginAccounts().get(email));
      assertEquals(Integer.parseInt(c[0]), e.getStatusCode(), String.valueOf(c[1]));
    }
  }

  @Test
  void anUnknownMfaMethodIsUnrecognizedAndKeepsItsValue() {
    JsonObject example =
        JsonParser.parseString(
                PublicOpenAPI.AUTH.getResponseExample(GET_TEMPLATE, "200", "application/json", null))
            .getAsJsonObject();
    example.getAsJsonArray("mfa_config_list").get(0).getAsJsonObject().addProperty("method", "SMS");
    server.route("/api/v1/auth/user/anVsaWVAZXhhbXBsZS5jb20=", 200, "application/json", example.toString());

    GetUserResponse user = client.loginAccounts().get("julie@example.com");

    assertEquals(MfaMethod.UNRECOGNIZED, user.getMfaConfigList().get(0).getMethod());
    assertEquals("SMS", user.getMfaConfigList().get(0).getMethodValue());
  }

  @Test
  void thePictureSourceReadsAsItsConstantAndKeepsItsValue() {
    Object[][] cases = {
      {"", PictureSource.UNSPECIFIED},
      {"UPLOAD", PictureSource.UPLOAD},
      {"OAUTH2_GOOGLE", PictureSource.OAUTH2_GOOGLE},
      {"OAUTH2_MICROSOFT", PictureSource.OAUTH2_MICROSOFT},
      {"OTHER", PictureSource.UNRECOGNIZED},
    };
    for (Object[] c : cases) {
      JsonObject example =
          JsonParser.parseString(
                  PublicOpenAPI.AUTH.getResponseExample(GET_TEMPLATE, "200", "application/json", null))
              .getAsJsonObject();
      example.addProperty("picture_source", (String) c[0]);

      GetUserResponse user = Json.GSON.fromJson(example, GetUserResponse.class);

      assertEquals(c[1], user.getPictureSource());
      assertEquals(c[0], user.getPictureSourceValue());
    }
  }
}
