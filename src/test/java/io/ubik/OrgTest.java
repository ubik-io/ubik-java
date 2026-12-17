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
import io.ubik.internal.Json;
import io.ubik.org.Activation;
import io.ubik.org.GetOrgResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** client.org() against the public organization OpenAPI file. */
class OrgTest {

  private static final String TEMPLATE = "/api/v1/org/{org_id}";
  private static final String PATH = "/api/v1/org/" + TestKeys.ORG_ID;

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

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = PublicOpenAPI.ORG.getResponseExample(TEMPLATE, "200", "application/json", null);
    server.route(PATH, 200, "application/json", example);

    GetOrgResponse org = client.org().get();

    StubServer.Request request = server.requests(PATH).get(0);
    assertEquals("GET", request.method);
    PublicOpenAPI.ORG.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals(null, request.query);
    assertEquals(
        "login:" + TestKeys.ORG_ID + ":rw",
        CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).body, "scope"));
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(org), "$");
    assertEquals(
        JsonParser.parseString(example).getAsJsonObject().get("activation").getAsString(),
        org.getActivation().getValue());
  }

  @Test
  void anUnknownActivationIsUnrecognizedAndKeepsItsValue() {
    JsonObject example =
        JsonParser.parseString(
                PublicOpenAPI.ORG.getResponseExample(TEMPLATE, "200", "application/json", null))
            .getAsJsonObject();
    example.addProperty("activation", "SOMETHING_NEW");
    server.route(PATH, 200, "application/json", example.toString());

    GetOrgResponse org = client.org().get();

    assertEquals(Activation.UNRECOGNIZED, org.getActivation());
    assertEquals("SOMETHING_NEW", org.getActivationValue());
  }

  @Test
  void aMissingOrganizationIsANotFoundException() {
    server.route(PATH, 404, "text/plain", "Org does not exist");
    NotFoundException e = assertThrows(NotFoundException.class, () -> client.org().get());
    assertEquals("HTTP 404: Org does not exist", e.getMessage());
  }

  @Test
  void aRefusedGetIsAPermissionDeniedException() {
    server.route(PATH, 403, "text/plain", "forbidden");
    assertThrows(PermissionDeniedException.class, () -> client.org().get());
  }

  @Test
  void anotherErrorIsAUBIKExceptionWithItsStatus() {
    server.route(PATH, 500, "text/plain", "");
    UBIKException e = assertThrows(UBIKException.class, () -> client.org().get());
    assertEquals(500, e.getStatusCode());
  }
}
