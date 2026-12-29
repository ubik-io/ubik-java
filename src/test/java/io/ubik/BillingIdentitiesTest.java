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
import io.ubik.org.BillingIdentity;
import io.ubik.org.BillingIdentitySortField;
import io.ubik.org.ListBillingIdentityRequest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** client.billingIdentities() against the public organization OpenAPI file. */
class BillingIdentitiesTest {

  private static final String TEMPLATE = "/api/v1/org/{org_id}/billing-identity";
  private static final String PATH = "/api/v1/org/" + TestKeys.ORG_ID + "/billing-identity";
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
  void listWithoutARequestSendsEveryBillingIdentityByName100PerPage() {
    String example = PublicOpenAPI.ORG.postResponseExample(TEMPLATE + "/list", "200", null);
    server.route(LIST, 200, "text/plain", example);

    Page<BillingIdentity> page = client.billingIdentities().list();

    StubServer.Request sent = server.requests(LIST).get(0);
    PublicOpenAPI.ORG.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    assertEquals(
        JsonParser.parseString(
            "{\"list_query\":{\"filter\":{\"operation_list\":[]},"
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
    client.billingIdentities().list(
        ListBillingIdentityRequest.newBuilder()
            .setId(Operator.EQUAL, "id-1", "id-2")
            .setName(Operator.NOT_EQUAL, "Garage Tremblay")
            .setCreationTimestampMilli(Operator.LESS_OR_EQUAL, 1793628840000L)
            .setSort(BillingIdentitySortField.CREATION_TIMESTAMP_MILLI, false)
            .setNbPerPage(10)
            .setPage(3)
            .build());

    StubServer.Request sent = server.requests(LIST).get(0);
    PublicOpenAPI.ORG.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    JsonObject query = JsonParser.parseString(sent.body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"id\",\"operator\":\"=\",\"values\":[\"id-1\",\"id-2\"]},"
                + "{\"field_name\":\"name\",\"operator\":\"!=\",\"values\":[\"Garage Tremblay\"]},"
                + "{\"field_name\":\"creation_timestamp_milli\",\"operator\":\"<=\",\"values\":[\"1793628840000\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":false}"),
        query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":10,\"page\":3}"), query.get("limit"));
  }

  @Test
  void everySortFieldIsOneTheFileAccepts() {
    for (BillingIdentitySortField field : BillingIdentitySortField.values()) {
      server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
      client.billingIdentities().list(ListBillingIdentityRequest.newBuilder().setSort(field, true).build());
    }
    assertEquals(3, server.requests(LIST).size());
    for (StubServer.Request sent : server.requests(LIST)) {
      PublicOpenAPI.ORG.assertValidRequest("POST", sent.path, null, sent.contentType, sent.body);
    }
  }

  @Test
  void listWalksEveryPage() {
    server.route(LIST, 200, "text/plain", "{\"data\":[{\"id\":\"a\"},{\"id\":\"b\"}],\"total\":3}");
    server.route(LIST, 200, "text/plain", "{\"data\":[{\"id\":\"c\"}],\"total\":3}");
    List<String> ids = new ArrayList<>();
    for (BillingIdentity identity :
        client.billingIdentities()
            .list(ListBillingIdentityRequest.newBuilder().setNbPerPage(2).build())
            .iterateAll()) {
      ids.add(identity.getId());
    }
    assertEquals(List.of("a", "b", "c"), ids);
    assertEquals(2, server.requests(LIST).size());
  }

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example =
        PublicOpenAPI.ORG.getResponseExample(
            TEMPLATE + "/{billing_identity_id}", "200", "application/json", null);
    server.route(PATH + "/id-1", 200, "text/plain", example);

    BillingIdentity identity = client.billingIdentities().get("id-1");

    StubServer.Request sent = server.requests(PATH + "/id-1").get(0);
    PublicOpenAPI.ORG.assertValidRequest("GET", sent.path, sent.query, null, null);
    assertEquals(null, sent.query);
    assertReadScope();
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(identity), "$");
  }

  @Test
  void aRemovedBillingIdentityIsANotFoundException() {
    server.route(PATH + "/gone", 404, "text/plain", "Billing identity does not exist");
    assertThrows(NotFoundException.class, () -> client.billingIdentities().get("gone"));
  }

  @Test
  void anIdThatIsNotOnePathSegmentIsRefusedBeforeSending() {
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.billingIdentities().get(id), id);
    }
    assertThrows(NullPointerException.class, () -> client.billingIdentities().list(null));
    assertEquals(0, server.requests().size());
  }
}
