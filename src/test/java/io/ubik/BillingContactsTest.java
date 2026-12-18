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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import io.ubik.billingcontact.Contact;
import io.ubik.billingcontact.ContactResponse;
import io.ubik.billingcontact.Language;
import io.ubik.billingcontact.Source;
import io.ubik.internal.Json;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.billingContacts() against the public billing contacts OpenAPI file: every request is
 * checked against the file, and the answers are its examples.
 */
class BillingContactsTest {

  private static final String ROUTE = "/api/v1/billing/notification/contact/{org_id}";
  private static final String PATH = "/api/v1/billing/notification/contact/" + TestKeys.ORG_ID;
  private static final PublicOpenAPI FILE = PublicOpenAPI.BILLING_CONTACTS;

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

  private String example(String method, String status) {
    return FILE.responseExample(method, ROUTE, status, "application/json", null);
  }

  private StubServer.Request sent() {
    List<StubServer.Request> requests = server.requests(PATH);
    assertEquals(1, requests.size());
    StubServer.Request request = requests.get(0);
    FILE.assertValidRequest(request.method, request.path, request.query, request.contentType, request.body);
    return request;
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", "200");
    server.route(PATH, 200, "text/plain", example);

    ContactResponse contacts = client.billingContacts().get();

    StubServer.Request request = sent();
    assertEquals("GET", request.method);
    assertEquals("billing:" + TestKeys.ORG_ID + ":r", lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(contacts), "$");
    assertEquals(Source.CUSTOMER, contacts.getSource());
    assertEquals("comptabilite@example.com", contacts.getContactList().get(0).getEmail());
    assertEquals(Language.FR, contacts.getContactList().get(0).getLanguage());
    assertEquals(Language.EN, contacts.getContactList().get(1).getLanguage());
    assertEquals(1793718900000L, contacts.getUpdatedTimestampMilli());
  }

  @Test
  void aListNeverSetIsEmpty() {
    server.route(
        PATH, 200, "text/plain",
        "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"contact_list\":[],\"source\":\"\",\"updated_by\":\"\","
            + "\"updated_timestamp_milli\":0}");
    ContactResponse contacts = client.billingContacts().get();
    assertTrue(contacts.getContactList().isEmpty());
    assertEquals(Source.UNSPECIFIED, contacts.getSource());
    assertEquals("", contacts.getSourceValue());
    assertEquals(0, contacts.getUpdatedTimestampMilli());
    assertThrows(UnsupportedOperationException.class, () -> contacts.getContactList().add(null));
  }

  @Test
  void unknownValuesReadAsUnrecognizedWithTheirRawValue() {
    server.route(
        PATH, 200, "text/plain",
        "{\"contact_list\":[{\"email\":\"a@example.com\",\"language\":\"de\"}],\"source\":\"ROBOT\"}");
    ContactResponse contacts = client.billingContacts().get();
    assertEquals(Source.UNRECOGNIZED, contacts.getSource());
    assertEquals("ROBOT", contacts.getSourceValue());
    assertEquals(Language.UNRECOGNIZED, contacts.getContactList().get(0).getLanguage());
    assertEquals("de", contacts.getContactList().get(0).getLanguageValue());
  }

  @Test
  void aGetWithoutTheRightIsDenied() {
    server.route(PATH, 403, "text/plain", "forbidden");
    assertThrows(PermissionDeniedException.class, () -> client.billingContacts().get());
  }

  @Test
  void aKeyWithoutTheRightIsRefusedAtTheTokenStep() throws Exception {
    StubServer fresh = new StubServer();
    try {
      fresh.route(CdrsTest.TOKEN_PATH, 400, "application/json", "{\"error\":\"invalid_scope\"}");
      UBIK other = CdrsTest.newClient(fresh);
      for (Runnable call :
          List.<Runnable>of(
              () -> other.billingContacts().get(),
              () -> other.billingContacts().replace(Contact.of("a@example.com", Language.EN)))) {
        UBIKException e = assertThrows(UBIKException.class, call::run);
        assertEquals(400, e.getStatusCode());
        assertTrue(e.getMessage().contains("invalid_scope"), e.getMessage());
      }
      assertEquals(0, fresh.requests(PATH).size());
    } finally {
      fresh.close();
    }
  }

  // replace

  @Test
  void replaceSendsOnlyTheListInOrderWithTheWriteScope() {
    String example = example("PUT", "200");
    server.route(PATH, 200, "text/plain", example);

    ContactResponse saved =
        client.billingContacts().replace(
            Contact.of("comptabilite@example.com", Language.FR),
            Contact.of("marc.tremblay@example.com", Language.EN),
            Contact.of("factures@example.com", Language.FR));

    StubServer.Request request = sent();
    assertEquals("PUT", request.method);
    assertEquals(
        JsonParser.parseString(
            "{\"contact_list\":[{\"email\":\"comptabilite@example.com\",\"language\":\"fr\"},"
                + "{\"email\":\"marc.tremblay@example.com\",\"language\":\"en\"},"
                + "{\"email\":\"factures@example.com\",\"language\":\"fr\"}]}"),
        JsonParser.parseString(request.body));
    assertEquals("billing:" + TestKeys.ORG_ID + ":rw", lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(saved), "$");
    assertEquals(3, saved.getContactList().size());
  }

  @Test
  void theFilesRequestExampleIsWhatReplaceSends() {
    server.route(PATH, 200, "text/plain", example("PUT", "200"));
    List<Contact> contacts =
        Arrays.asList(
            Contact.of("comptabilite@example.com", Language.FR),
            Contact.of("marc.tremblay@example.com", Language.EN),
            Contact.of("factures@example.com", Language.FR));
    client.billingContacts().replace(contacts);
    assertEquals(
        JsonParser.parseString(
            String.valueOf(
                FILE.model().getPaths().get(ROUTE).getPut().getRequestBody().getContent()
                    .get("application/json").getExample())),
        JsonParser.parseString(sent().body));
  }

  @Test
  void whatIsSureToBeRefusedIsRefusedBeforeSending() {
    assertThrows(IllegalArgumentException.class, () -> client.billingContacts().replace(Collections.emptyList()));
    assertThrows(NullPointerException.class, () -> client.billingContacts().replace((List<Contact>) null));
    assertThrows(NullPointerException.class, () -> client.billingContacts().replace((Contact) null));
    assertThrows(
        NullPointerException.class,
        () -> client.billingContacts().replace(Contact.of("a@example.com", Language.EN), (Contact) null));
    assertThrows(
        NullPointerException.class,
        () -> client.billingContacts().replace(Contact.of("a@example.com", Language.EN), (Contact[]) null));
    assertEquals(
        "contact",
        assertThrows(
                NullPointerException.class,
                () -> client.billingContacts().replace(Arrays.asList(Contact.of("a@example.com", Language.EN), null)))
            .getMessage(),
        "a null contact is named, not met while the body is built");
    assertThrows(IllegalArgumentException.class, () -> Contact.of("a@example.com", Language.UNRECOGNIZED));
    assertThrows(NullPointerException.class, () -> Contact.of(null, Language.EN));
    assertThrows(NullPointerException.class, () -> Contact.of("a@example.com", null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aRefusedListKeepsTheAPIsText() {
    String text = FILE.responseExample("PUT", ROUTE, "400", "text/plain", null);
    server.route(PATH, 400, "text/plain", text);
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.billingContacts().replace(Contact.of("not an address", Language.FR)));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: " + text, e.getMessage());
  }

  @Test
  void aReplaceWithoutTheRightIsDenied() {
    server.route(PATH, 403, "text/plain", "");
    assertThrows(
        PermissionDeniedException.class,
        () -> client.billingContacts().replace(Contact.of("a@example.com", Language.EN)));
  }
}
