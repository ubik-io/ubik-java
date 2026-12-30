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
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.cdr.Operator;
import io.ubik.internal.Json;
import io.ubik.loginaccount.GetGroupResponse;
import io.ubik.loginaccount.GroupInList;
import io.ubik.loginaccount.GroupSortField;
import io.ubik.loginaccount.ListGroupRequest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** client.groups() against the public authentication OpenAPI file. */
class GroupsTest {

  private static final String PATH = "/api/v1/auth/group";
  private static final String LIST = PATH + "/list";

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

  @Test
  void listWithoutARequestSendsEveryGroupByName100PerPage() {
    String example = PublicOpenAPI.AUTH.postResponseExample(LIST, "200", null);
    server.route(LIST, 200, "text/plain", example);

    Page<GroupInList> page = client.groups().list();

    StubServer.Request sent = server.requests(LIST).get(0);
    PublicOpenAPI.AUTH.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"list_query\":{\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"name\",\"is_ascending\":true},"
                + "\"limit\":{\"nb_per_page\":100,\"page\":1}}}"),
        JsonParser.parseString(sent.body));
    assertReadScope();
    JsonObject answer = JsonParser.parseString(example).getAsJsonObject();
    CdrsTest.assertContains(answer.get("data"), Json.GSON.toJsonTree(page.getData()), "$");
    assertEquals(answer.get("total").getAsLong(), page.getTotal());
  }

  @Test
  void listSendsEachFilterTheOrderAndThePage() {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    client.groups().list(
        ListGroupRequest.newBuilder()
            .setId(Operator.EQUAL, "id-1", "id-2")
            .setName(Operator.NOT_EQUAL, "Reception")
            .setBillingIdentityId(Operator.EQUAL, "")
            .setCreationTimestampMilli(Operator.LESS_OR_EQUAL, 1793628840000L)
            .setSort(GroupSortField.CREATION_TIMESTAMP_MILLI, false)
            .setNbPerPage(10)
            .setPage(3)
            .build());

    StubServer.Request sent = server.requests(LIST).get(0);
    PublicOpenAPI.AUTH.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    JsonObject query = JsonParser.parseString(sent.body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"id\",\"operator\":\"=\",\"values\":[\"id-1\",\"id-2\"]},"
                + "{\"field_name\":\"name\",\"operator\":\"!=\",\"values\":[\"Reception\"]},"
                + "{\"field_name\":\"billing_identity_id\",\"operator\":\"=\",\"values\":[\"\"]},"
                + "{\"field_name\":\"creation_timestamp_milli\",\"operator\":\"<=\",\"values\":[\"1793628840000\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":false}"),
        query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":10,\"page\":3}"), query.get("limit"));
  }

  @Test
  void everySortFieldIsOneTheFileAccepts() {
    for (GroupSortField field : GroupSortField.values()) {
      server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
      client.groups().list(ListGroupRequest.newBuilder().setSort(field, true).build());
    }
    assertEquals(4, server.requests(LIST).size());
    for (StubServer.Request sent : server.requests(LIST)) {
      PublicOpenAPI.AUTH.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    }
  }

  @Test
  void listWalksEveryPage() {
    server.route(LIST, 200, "text/plain", "{\"data\":[{\"id\":\"a\"},{\"id\":\"b\"}],\"total\":3}");
    server.route(LIST, 200, "text/plain", "{\"data\":[{\"id\":\"c\"}],\"total\":3}");
    List<String> ids = new ArrayList<>();
    for (GroupInList group :
        client.groups()
            .list(ListGroupRequest.newBuilder().setNbPerPage(2).build())
            .iterateAll()) {
      ids.add(group.getId());
    }
    assertEquals(List.of("a", "b", "c"), ids);
    assertEquals(2, server.requests(LIST).size());
  }

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example =
        PublicOpenAPI.AUTH.getResponseExample(
            PATH + "/{group_id}", "200", "application/json", null);
    server.route(PATH + "/id-1", 200, "text/plain", example);

    GetGroupResponse group = client.groups().get("id-1");

    StubServer.Request sent = server.requests(PATH + "/id-1").get(0);
    PublicOpenAPI.AUTH.assertValidRequest("GET", sent.path, sent.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, sent.query);
    assertReadScope();
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(group), "$");
  }

  @Test
  void aRemovedGroupIsANotFoundException() {
    server.route(PATH + "/gone", 404, "text/plain", "Group does not exist");
    assertThrows(NotFoundException.class, () -> client.groups().get("gone"));
  }

  @Test
  void anIdThatIsNotOnePathSegmentIsRefusedBeforeSending() {
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.groups().get(id), id);
    }
    assertThrows(NullPointerException.class, () -> client.groups().list(null));
    assertEquals(0, server.requests().size());
  }
}
