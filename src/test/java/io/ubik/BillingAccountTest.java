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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.billingaccount.CustomerAccountResponse;
import io.ubik.billingaccount.CustomerKind;
import io.ubik.billingaccount.CustomerLineType;
import io.ubik.billingaccount.DocumentDownload;
import io.ubik.billingaccount.EntryResponse;
import io.ubik.billingaccount.EntrySortField;
import io.ubik.billingaccount.InvoiceKind;
import io.ubik.billingaccount.Language;
import io.ubik.billingaccount.ListEntriesRequest;
import io.ubik.billingaccount.ProofKind;
import io.ubik.billingaccount.ProofStatus;
import io.ubik.billingaccount.ReceiptStatus;
import io.ubik.cdr.Operator;
import io.ubik.internal.Json;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/**
 * client.billingAccount() against the public billing account OpenAPI file: every request is
 * checked against the file, and the answers are its examples. A proof download never sends the
 * UBIK token to storage.
 */
class BillingAccountTest {

  private static final String ACCOUNT = "/api/v1/billing/account";
  private static final String LIST = "/api/v1/billing/account/entry/list";
  private static final String PROOF = "/api/v1/billing/account/payment/{id}/proof";
  private static final String P1 = "/api/v1/billing/account/payment/entry-1/proof";
  private static final String STORAGE = "/example-bucket/notice.pdf";
  private static final byte[] PDF = "%PDF-1.4 invented".getBytes(StandardCharsets.US_ASCII);
  private static final String READ = "billing:" + TestKeys.ORG_ID + ":r";
  private static final PublicOpenAPI FILE = PublicOpenAPI.BILLING_ACCOUNT;

  @TempDir Path dir;

  private StubServer server;
  private UBIK client;

  @BeforeEach
  void setUp() throws Exception {
    server = new StubServer();
    server.route(
        CdrsTest.TOKEN_PATH, 200, "text/plain",
        PublicOpenAPI.AUTH.postResponseExample(CdrsTest.TOKEN_PATH, "200", null));
    client = CdrsTest.newClient(server);
    server.route(STORAGE, 200, "application/pdf", PDF);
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

  private JsonObject sentBody(Language language, ListEntriesRequest request) {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    client.billingAccount().listEntries(language, request);
    List<StubServer.Request> sent = server.requests(LIST);
    StubServer.Request last = sent.get(sent.size() - 1);
    FILE.assertValidRequest("POST", last.path, null, last.contentType, last.body);
    return JsonParser.parseString(last.body).getAsJsonObject();
  }

  /** The published link example, pointed at the test server's storage path. */
  private String link() {
    JsonObject example = JsonParser.parseString(example("GET", PROOF, "200")).getAsJsonObject();
    String url = example.get("download_url").getAsString();
    example.addProperty("download_url", server.host() + STORAGE + url.substring(url.indexOf('?')));
    return example.toString();
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", ACCOUNT, "200");
    server.route(ACCOUNT, 200, "text/plain", example);

    CustomerAccountResponse account = client.billingAccount().get();

    StubServer.Request request = server.requests(ACCOUNT).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query, "no moment sent: now");
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(account), "$");
    assertEquals(20417, account.getBalanceCents());
    assertEquals(10080, account.getOverdueCents());
    assertEquals("CAD", account.getCurrency());
    assertNull(account.getLegacyAccountMigration());
  }

  @Test
  void getAtAMomentSendsIt() {
    server.route(ACCOUNT, 200, "text/plain", example("GET", ACCOUNT, "200"));
    client.billingAccount().get(1793505600000L);
    StubServer.Request request = server.requests(ACCOUNT).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID + "&as_of_timestamp_milli=1793505600000", request.query);
  }

  @Test
  void getAtZeroSendsZero() {
    server.route(ACCOUNT, 200, "text/plain", example("GET", ACCOUNT, "200"));
    client.billingAccount().get(0);
    StubServer.Request request = server.requests(ACCOUNT).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID + "&as_of_timestamp_milli=0", request.query);
  }

  @Test
  void aNegativeMomentIsRefusedBeforeSending() {
    assertThrows(IllegalArgumentException.class, () -> client.billingAccount().get(-1));
    assertEquals(0, server.requests().size());
  }

  @Test
  void theFormerPlatformsAccountReadsBack() {
    server.route(
        ACCOUNT, 200, "text/plain",
        "{\"as_of_timestamp_milli\":1,\"balance_cents\":-500,\"currency\":\"CAD\",\"org_id\":\"o\","
            + "\"overdue_cents\":0,\"legacy_account_migration\":{\"legacy_account_id\":\"V100000042\","
            + "\"org_id\":\"o\",\"migrated_timestamp_milli\":1793000000000}}");
    CustomerAccountResponse account = client.billingAccount().get();
    assertEquals(-500, account.getBalanceCents());
    assertEquals("V100000042", account.getLegacyAccountMigration().getLegacyAccountId());
    assertEquals("o", account.getLegacyAccountMigration().getOrgId());
    assertEquals(1793000000000L, account.getLegacyAccountMigration().getMigratedTimestampMilli());
  }

  @Test
  void aRefusedGetKeepsItsStatus() {
    server.route(ACCOUNT, 400, "text/plain", FILE.responseExample("GET", ACCOUNT, "400", "text/plain", null));
    UBIKException e = assertThrows(UBIKException.class, () -> client.billingAccount().get());
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: as_of_timestamp_milli must be a non-negative integer", e.getMessage());
  }

  @Test
  void aGetWithoutTheRightIsDenied() {
    server.route(ACCOUNT, 403, "text/plain", "forbidden");
    assertThrows(PermissionDeniedException.class, () -> client.billingAccount().get());
  }

  @Test
  void aKeyWithoutTheRightIsRefusedAtTheTokenStep() throws Exception {
    StubServer fresh = new StubServer();
    try {
      fresh.route(CdrsTest.TOKEN_PATH, 400, "application/json", "{\"error\":\"invalid_scope\"}");
      UBIK other = CdrsTest.newClient(fresh);
      UBIKException e = assertThrows(UBIKException.class, () -> other.billingAccount().get());
      assertEquals(400, e.getStatusCode());
      assertTrue(e.getMessage().contains("invalid_scope"), e.getMessage());
      assertEquals(0, fresh.requests(ACCOUNT).size());
    } finally {
      fresh.close();
    }
  }

  // listEntries

  @Test
  void listWithoutARequestSendsTheLanguageLatestFirst100PerPage() {
    String example = example("POST", LIST, "200");
    server.route(LIST, 200, "text/plain", example);

    Page<EntryResponse> page = client.billingAccount().listEntries(Language.FR);

    StubServer.Request request = server.requests(LIST).get(0);
    FILE.assertValidRequest("POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"language\":\"fr\",\"list_query\":{"
                + "\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"occurred_timestamp_milli\",\"is_ascending\":false},"
                + "\"limit\":{\"nb_per_page\":100,\"page\":1}}}"),
        JsonParser.parseString(request.body));
    assertEquals(READ, lastTokenScope());
    JsonObject wire = JsonParser.parseString(example).getAsJsonObject();
    assertEquals(wire.get("total").getAsLong(), page.getTotal());
    CdrsTest.assertContains(wire.getAsJsonArray("data"), Json.GSON.toJsonTree(page.getData()), "$.data");
  }

  @Test
  void everyValueOfTheExamplesReadsBack() {
    server.route(LIST, 200, "text/plain", example("POST", LIST, "200"));
    List<EntryResponse> entries = client.billingAccount().listEntries(Language.EN).getData();

    EntryResponse invoice = entries.get(0);
    assertEquals(CustomerKind.INVOICE, invoice.getKind());
    assertEquals(InvoiceKind.MONTHLY, invoice.getInvoiceKind());
    assertEquals(CustomerLineType.UNSPECIFIED, invoice.getLineType());
    assertEquals("", invoice.getLineTypeValue());
    assertNull(invoice.getReceipt());
    assertNull(invoice.getProof());
    assertNull(invoice.getCancellation());
    assertNull(invoice.getCancelledEntry());

    EntryResponse card = entries.get(1);
    assertEquals(CustomerKind.CARD_PAYMENT, card.getKind());
    assertEquals(InvoiceKind.UNSPECIFIED, card.getInvoiceKind());
    assertEquals(-4187, card.getAmountCents());
    assertEquals("8210", card.getCardLast4());
    assertEquals(ReceiptStatus.PROCESSING, card.getReceipt().getStatus());

    EntryResponse cancellation = entries.get(2);
    assertEquals(CustomerKind.PAYMENT_CANCELLATION, cancellation.getKind());
    assertEquals(CustomerKind.CHEQUE, cancellation.getCancelledEntry().getKind());
    assertEquals(cancellation.getCancelledEntryId(), cancellation.getCancelledEntry().getId());

    EntryResponse cheque = entries.get(3);
    assertEquals(CustomerLineType.MOBILE_CHEQUE_DEPOSIT, cheque.getLineType());
    assertEquals(cancellation.getId(), cheque.getCancellation().getId());
    assertEquals(1795700700000L, cheque.getReceipt().getCancelledTimestampMilli());

    EntryResponse transfer = entries.get(4);
    assertEquals(CustomerKind.TRANSFER, transfer.getKind());
    assertEquals(CustomerLineType.INTERAC, transfer.getLineType());
    assertEquals(ProofKind.PAYMENT_NOTICE, transfer.getProof().getKind());
    assertEquals(ProofStatus.DONE, transfer.getProof().getStatus());

    assertEquals(InvoiceKind.EQUIPMENT, entries.get(5).getInvoiceKind());
    assertEquals(CustomerKind.DEPOSIT, entries.get(6).getKind());
    assertEquals(CustomerKind.CREDIT_NOTE, entries.get(7).getKind());
    assertEquals("NC-261105-5H2K9-0001", entries.get(7).getCreditNoteNumber());
  }

  @Test
  void unknownValuesReadAsUnrecognizedWithTheirRawValue() {
    server.route(
        LIST, 200, "text/plain",
        "{\"total\":1,\"data\":[{\"id\":\"e\",\"kind\":\"GIFT\",\"invoice_kind\":\"YEARLY\","
            + "\"line_type\":\"PIGEON\",\"receipt\":{\"id\":\"r\",\"status\":\"LOST\"},"
            + "\"proof\":{\"id\":\"p\",\"kind\":\"PHOTO\",\"status\":\"GONE\"},"
            + "\"cancelled_entry\":{\"id\":\"c\",\"kind\":\"GIFT\",\"created_timestamp_milli\":1}}]}");
    EntryResponse entry = client.billingAccount().listEntries(Language.EN).getData().get(0);
    assertEquals(CustomerKind.UNRECOGNIZED, entry.getKind());
    assertEquals("GIFT", entry.getKindValue());
    assertEquals(InvoiceKind.UNRECOGNIZED, entry.getInvoiceKind());
    assertEquals(CustomerLineType.UNRECOGNIZED, entry.getLineType());
    assertEquals(ReceiptStatus.UNRECOGNIZED, entry.getReceipt().getStatus());
    assertEquals("LOST", entry.getReceipt().getStatusValue());
    assertEquals(ProofKind.UNRECOGNIZED, entry.getProof().getKind());
    assertEquals(ProofStatus.UNRECOGNIZED, entry.getProof().getStatus());
    assertEquals(CustomerKind.UNRECOGNIZED, entry.getCancelledEntry().getKind());
  }

  @Test
  void listSendsEachFilterTheOrderAndThePage() {
    JsonObject query =
        sentBody(
                Language.EN,
                ListEntriesRequest.newBuilder()
                    .setId(Operator.NOT_EQUAL, "e-1", "e-2")
                    .setKind(Operator.EQUAL, CustomerKind.TRANSFER, CustomerKind.CHEQUE)
                    .setInvoiceId(Operator.EQUAL, "inv-1")
                    .setOccurredTimestampMilli(Operator.GREATER_OR_EQUAL, 1793000000000L)
                    .setCreatedTimestampMilli(Operator.LESS_OR_EQUAL, 1796000000000L, 1797000000000L)
                    .setAmountCents(Operator.LESS, 0)
                    .setSort(EntrySortField.AMOUNT_CENTS, true)
                    .setNbPerPage(20)
                    .setPage(3)
                    .build())
            .getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"id\",\"operator\":\"!=\",\"values\":[\"e-1\",\"e-2\"]},"
                + "{\"field_name\":\"kind\",\"operator\":\"=\",\"values\":[\"TRANSFER\",\"CHEQUE\"]},"
                + "{\"field_name\":\"invoice_id\",\"operator\":\"=\",\"values\":[\"inv-1\"]},"
                + "{\"field_name\":\"occurred_timestamp_milli\",\"operator\":\">=\",\"values\":[\"1793000000000\"]},"
                + "{\"field_name\":\"created_timestamp_milli\",\"operator\":\"<=\",\"values\":[\"1796000000000\",\"1797000000000\"]},"
                + "{\"field_name\":\"amount_cents\",\"operator\":\"<\",\"values\":[\"0\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(JsonParser.parseString("{\"field_name\":\"amount_cents\",\"is_ascending\":true}"), query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":20,\"page\":3}"), query.get("limit"));
  }

  @Test
  void everySortFieldFollowsTheContract() {
    for (EntrySortField field : EntrySortField.values()) {
      JsonObject sort =
          sentBody(Language.FR, ListEntriesRequest.newBuilder().setSort(field, false).build())
              .getAsJsonObject("list_query").getAsJsonObject("sort");
      assertEquals(field.getValue(), sort.get("field_name").getAsString());
    }
  }

  @Test
  @Timeout(10) // a page number that never moves would walk forever
  void listWalksEveryPageKeepingTheLanguage() {
    JsonObject entry =
        JsonParser.parseString(example("POST", LIST, "200")).getAsJsonObject()
            .getAsJsonArray("data").get(0).getAsJsonObject();
    for (int p = 1; p <= 2; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p == 1 ? 2 : 1); i++) {
        JsonObject copy = entry.deepCopy();
        copy.addProperty("id", "entry-" + p + "-" + i);
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 3);
      server.route(LIST, 200, "text/plain", page.toString());
    }
    List<String> ids = new ArrayList<>();
    for (EntryResponse e :
        client.billingAccount().listEntries(Language.EN, ListEntriesRequest.newBuilder().setNbPerPage(2).build()).iterateAll()) {
      ids.add(e.getId());
    }
    assertEquals(List.of("entry-1-0", "entry-1-1", "entry-2-0"), ids);
    List<StubServer.Request> sent = server.requests(LIST);
    assertEquals(2, sent.size());
    JsonObject second = JsonParser.parseString(sent.get(1).body).getAsJsonObject();
    assertEquals("en", second.get("language").getAsString(), "the language stays on every page");
    assertEquals(2, second.getAsJsonObject("list_query").getAsJsonObject("limit").get("page").getAsInt());
  }

  @Test
  void anUnknownLanguageOrKindIsRefusedBeforeSending() {
    assertThrows(IllegalArgumentException.class, () -> client.billingAccount().listEntries(Language.UNRECOGNIZED));
    assertThrows(NullPointerException.class, () -> client.billingAccount().listEntries(null));
    assertThrows(NullPointerException.class, () -> client.billingAccount().listEntries(Language.FR, null));
    ListEntriesRequest.Builder builder = ListEntriesRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setKind(Operator.EQUAL, CustomerKind.UNRECOGNIZED));
    assertThrows(IllegalArgumentException.class, () -> builder.setKind(Operator.EQUAL, CustomerKind.CHEQUE, CustomerKind.UNRECOGNIZED));
    assertThrows(NullPointerException.class, () -> builder.setKind(Operator.EQUAL, null));
    assertThrows(NullPointerException.class, () -> builder.setKind(Operator.EQUAL, CustomerKind.CHEQUE, (CustomerKind) null));
    assertThrows(NullPointerException.class, () -> builder.setKind(null, CustomerKind.CHEQUE));
    assertEquals(0, server.requests().size());
  }

  @Test
  void theListRequestRefusesWhatTheAPIRefuses() {
    ListEntriesRequest.Builder builder = ListEntriesRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(NullPointerException.class, () -> builder.setSort(null, true));
    assertThrows(NullPointerException.class, () -> builder.setOccurredTimestampMilli(null, 1));
    assertThrows(NullPointerException.class, () -> builder.setCreatedTimestampMilli(Operator.EQUAL, 1, (long[]) null));
    assertThrows(NullPointerException.class, () -> builder.setAmountCents(null, 1));
    assertThrows(NullPointerException.class, () -> builder.setId(Operator.EQUAL, null));
    assertThrows(NullPointerException.class, () -> builder.setInvoiceId(Operator.EQUAL, "a", (String) null));
    ListEntriesRequest request = builder.setNbPerPage(1).setNbPerPage(100).build();
    assertEquals(EntrySortField.OCCURRED_TIMESTAMP_MILLI, request.getSortField());
    assertFalse(request.getIsAscending());
    assertEquals(100, request.getNbPerPage());
    assertEquals(1, request.getPage());
  }

  @Test
  void aRequestIsntChangedByItsBuilderAfterBuild() {
    ListEntriesRequest.Builder builder = ListEntriesRequest.newBuilder().setInvoiceId(Operator.EQUAL, "inv-1");
    ListEntriesRequest first = builder.build();
    builder.setAmountCents(Operator.GREATER, 0);
    assertEquals(
        1,
        sentBody(Language.FR, first).getAsJsonObject("list_query").getAsJsonObject("filter")
            .getAsJsonArray("operation_list").size());
  }

  @Test
  void aRefusedListKeepsItsStatus() {
    server.route(LIST, 400, "text/plain", "language must be fr or en");
    UBIKException e = assertThrows(UBIKException.class, () -> client.billingAccount().listEntries(Language.FR));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: language must be fr or en", e.getMessage());
  }

  // proof link and download

  @Test
  void theLinkFollowsTheContract() {
    String example = example("GET", PROOF, "200");
    server.route(P1, 200, "text/plain", example);

    DocumentDownload link = client.billingAccount().getPaymentProofLink("entry-1");

    StubServer.Request request = server.requests(P1).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(link), "$");
  }

  @Test
  void aLinkWithoutAUrlIsRefused() {
    String[] bodies = {"{\"download_url\":\"\"}", "{}"};
    for (int i = 0; i < bodies.length; i++) {
      String id = "entry-empty-" + i;
      server.route("/api/v1/billing/account/payment/" + id + "/proof", 200, "text/plain", bodies[i]);
      UBIKException e = assertThrows(UBIKException.class, () -> client.billingAccount().getPaymentProofLink(id), bodies[i]);
      assertEquals("The response has no download_url", e.getMessage());
    }
  }

  @Test
  void anIdThatIsNotOnePathSegmentIsRefusedBeforeSending() {
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.billingAccount().getPaymentProofLink(id), id);
      assertThrows(
          IllegalArgumentException.class,
          () -> client.billingAccount().downloadPaymentProof(id, new ByteArrayOutputStream()), id);
    }
    assertThrows(NullPointerException.class, () -> client.billingAccount().getPaymentProofLink(null));
    assertThrows(NullPointerException.class, () -> client.billingAccount().downloadPaymentProof("entry-1", (Path) null));
    assertThrows(
        NullPointerException.class,
        () -> client.billingAccount().downloadPaymentProof("entry-1", (java.io.OutputStream) null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aProofNotReadyIsA409WithTheAPIsText() {
    String text = FILE.responseExample("GET", PROOF, "409", "text/plain", null);
    server.route(P1, 409, "text/plain", text);
    for (int i = 0; i < 2; i++) {
      UBIKException e =
          assertThrows(
              UBIKException.class,
              i == 0
                  ? () -> client.billingAccount().getPaymentProofLink("entry-1")
                  : () -> client.billingAccount().downloadPaymentProof("entry-1", new ByteArrayOutputStream()));
      assertEquals(409, e.getStatusCode());
      assertEquals("HTTP 409: " + text, e.getMessage());
    }
    Path file = dir.resolve("proof.pdf");
    assertThrows(UBIKException.class, () -> client.billingAccount().downloadPaymentProof("entry-1", file));
    assertFalse(Files.exists(file), "no file is created when there is no link");
  }

  @Test
  void aPaymentWithoutAProofIsANotFoundException() {
    server.route(P1, 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.billingAccount().getPaymentProofLink("entry-1"));
    assertThrows(NotFoundException.class, () -> client.billingAccount().downloadPaymentProof("entry-1", dir.resolve("p.pdf")));
    assertThrows(NotFoundException.class, () -> client.billingAccount().downloadPaymentProof("entry-1", new ByteArrayOutputStream()));
    assertFalse(Files.exists(dir.resolve("p.pdf")));
  }

  @Test
  void aRefusedProofFileIsA500() {
    server.route(P1, 500, "text/plain", "");
    UBIKException e = assertThrows(UBIKException.class, () -> client.billingAccount().getPaymentProofLink("entry-1"));
    assertEquals(500, e.getStatusCode());
  }

  @Test
  void anExistingFileIsLeftAsItWasWhenThereIsNoLink() throws Exception {
    server.route(P1, 409, "text/plain", "not ready");
    Path file = dir.resolve("proof.pdf");
    byte[] before = "an earlier copy".getBytes(StandardCharsets.US_ASCII);
    Files.write(file, before);
    assertThrows(UBIKException.class, () -> client.billingAccount().downloadPaymentProof("entry-1", file));
    assertArrayEquals(before, Files.readAllBytes(file), "the link is asked for before the file is opened");
  }

  @Test
  void downloadsTheProofToAFileWithoutTheToken() throws Exception {
    server.route(P1, 200, "text/plain", link());
    Path file = dir.resolve("proof.pdf");
    client.billingAccount().downloadPaymentProof("entry-1", file);
    assertArrayEquals(PDF, Files.readAllBytes(file));
    assertNull(server.requests(STORAGE).get(0).authorization, "no UBIK token to storage");
  }

  @Test
  void downloadsTheProofToAStreamAskingForANewLinkEachTime() {
    server.route(P1, 200, "text/plain", link());
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    client.billingAccount().downloadPaymentProof("entry-1", out);
    assertArrayEquals(PDF, out.toByteArray());
    client.billingAccount().downloadPaymentProof("entry-1", new ByteArrayOutputStream());
    assertEquals(2, server.requests(P1).size());
    assertNull(server.requests(STORAGE).get(0).authorization, "no UBIK token to storage");
  }

  @Test
  void aLinkTheClientCantUseLeavesNoFile() throws Exception {
    server.route(P1, 200, "text/plain", "{\"download_url\":\"not a url\"}");
    Path file = dir.resolve("proof.pdf");
    assertThrows(RuntimeException.class, () -> client.billingAccount().downloadPaymentProof("entry-1", file));
    assertFalse(Files.exists(file));
  }

  @Test
  void aStorageRefusalLeavesNoFile() throws Exception {
    StubServer storage = new StubServer();
    try {
      storage.route(STORAGE, 403, "application/xml", "<Error>SignatureDoesNotMatch</Error>");
      server.route(P1, 200, "text/plain", "{\"download_url\":\"" + storage.host() + STORAGE + "?X-Goog-Signature=x\"}");
      Path file = dir.resolve("proof.pdf");
      UBIKException e = assertThrows(UBIKException.class, () -> client.billingAccount().downloadPaymentProof("entry-1", file));
      assertEquals(403, e.getStatusCode());
      assertFalse(Files.exists(file));
    } finally {
      storage.close();
    }
  }
}
