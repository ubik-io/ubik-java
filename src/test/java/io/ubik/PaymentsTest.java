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
import io.ubik.cdr.Operator;
import io.ubik.internal.Json;
import io.ubik.payment.DeclinedCharge;
import io.ubik.payment.DocumentDownload;
import io.ubik.payment.Language;
import io.ubik.payment.ListPaymentMethodRequest;
import io.ubik.payment.ListReceiptRequest;
import io.ubik.payment.ListedReceipt;
import io.ubik.payment.PaymentMethodResponse;
import io.ubik.payment.PaymentMethodSortField;
import io.ubik.payment.PaymentMethodType;
import io.ubik.payment.PaymentState;
import io.ubik.payment.ReceiptSortField;
import io.ubik.payment.ReceiptStatus;
import io.ubik.payment.TriggerKind;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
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
 * client.payments() against the public payments OpenAPI file: every request is checked against
 * the file, and the answers are its examples. A receipt download never sends the UBIK token to
 * storage.
 */
class PaymentsTest {

  private static final String STATE = "/api/v1/billing/payment/state";
  private static final String RECEIPTS = "/api/v1/billing/payment/receipt/list";
  private static final String RECEIPT_PDF = "/api/v1/billing/payment/receipt/{id}/pdf";
  private static final String R1 = "/api/v1/billing/payment/receipt/entry-1/pdf";
  private static final String METHODS = "/api/v1/billing/payment-method/list";
  private static final String METHOD = "/api/v1/billing/payment-method/{id}";
  private static final String M1 = "/api/v1/billing/payment-method/pm-1";
  private static final String STORAGE = "/example-bucket/receipt.pdf";
  private static final byte[] PDF = "%PDF-1.4 invented".getBytes(StandardCharsets.US_ASCII);
  private static final String READ = "billing:" + TestKeys.ORG_ID + ":r";
  private static final String ORG = "org_id=" + TestKeys.ORG_ID;
  private static final PublicOpenAPI FILE = PublicOpenAPI.BILLING_PAYMENTS;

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

  /** The one request sent to a path, checked against the file. */
  private StubServer.Request sent(String path) {
    List<StubServer.Request> requests = server.requests(path);
    assertEquals(1, requests.size(), path);
    StubServer.Request request = requests.get(0);
    FILE.assertValidRequest(request.method, request.path, request.query, request.contentType, request.body);
    assertEquals(READ, lastTokenScope());
    return request;
  }

  private JsonObject receiptBody(Language language, ListReceiptRequest request) {
    server.route(RECEIPTS, 200, "text/plain", "{\"data\":[],\"total\":0}");
    client.payments().listReceipts(language, request);
    List<StubServer.Request> sent = server.requests(RECEIPTS);
    StubServer.Request last = sent.get(sent.size() - 1);
    FILE.assertValidRequest("POST", last.path, null, last.contentType, last.body);
    return JsonParser.parseString(last.body).getAsJsonObject();
  }

  private JsonObject methodBody(ListPaymentMethodRequest request) {
    server.route(METHODS, 200, "text/plain", "{\"data\":[],\"total\":0}");
    client.payments().listPaymentMethods(request);
    List<StubServer.Request> sent = server.requests(METHODS);
    StubServer.Request last = sent.get(sent.size() - 1);
    FILE.assertValidRequest("POST", last.path, null, last.contentType, last.body);
    return JsonParser.parseString(last.body).getAsJsonObject();
  }

  private static String[] ids(int count) {
    String[] ids = new String[count];
    for (int i = 0; i < count; i++) {
      ids[i] = "id-" + i;
    }
    return ids;
  }

  /** The published link example, pointed at the test server's storage path. */
  private String link() {
    JsonObject example = JsonParser.parseString(example("GET", RECEIPT_PDF, "200")).getAsJsonObject();
    String url = example.get("download_url").getAsString();
    example.addProperty("download_url", server.host() + STORAGE + url.substring(url.indexOf('?')));
    return example.toString();
  }

  // state

  @Test
  void theStateFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", STATE, "200");
    server.route(STATE, 200, "text/plain", example);

    PaymentState state = client.payments().getState();

    assertEquals(ORG, sent(STATE).query);
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(state), "$");
    DeclinedCharge declined = state.getDeclinedCharge();
    assertEquals(TriggerKind.INVOICE_RECORDED, declined.getTriggerKind());
    assertEquals("insufficient_funds", declined.getDeclineCode());
    assertEquals(13797, declined.getAmountCents());
    assertEquals("8210", state.getProcessingCharge().getCardLast4());
  }

  @Test
  void aStateWithNothingToSeeHasNulls() {
    server.route(STATE, 200, "text/plain", "{\"declined_charge\":null,\"processing_charge\":null}");
    PaymentState state = client.payments().getState();
    assertNull(state.getDeclinedCharge());
    assertNull(state.getProcessingCharge());
  }

  @Test
  void aKeyWithoutTheRightIsRefusedAtTheTokenStep() throws Exception {
    StubServer fresh = new StubServer();
    try {
      fresh.route(CdrsTest.TOKEN_PATH, 400, "application/json", "{\"error\":\"invalid_scope\"}");
      UBIK other = CdrsTest.newClient(fresh);
      UBIKException e = assertThrows(UBIKException.class, () -> other.payments().getState());
      assertEquals(400, e.getStatusCode());
      assertTrue(e.getMessage().contains("invalid_scope"), e.getMessage());
      assertEquals(0, fresh.requests(STATE).size());
    } finally {
      fresh.close();
    }
  }

  @Test
  void aCallWithoutTheRightIsDenied() {
    server.route(STATE, 403, "text/plain", "");
    server.route(METHODS, 403, "text/plain", "You need scope 'billing:o:r' to perform this request");
    assertThrows(PermissionDeniedException.class, () -> client.payments().getState());
    assertThrows(PermissionDeniedException.class, () -> client.payments().listPaymentMethods());
  }

  @Test
  void unknownValuesReadAsUnrecognizedWithTheirRawValue() {
    server.route(
        STATE, 200, "text/plain", "{\"declined_charge\":{\"trigger_kind\":\"GIFT_CARD\"},\"processing_charge\":null}");
    DeclinedCharge declined = client.payments().getState().getDeclinedCharge();
    assertEquals(TriggerKind.UNRECOGNIZED, declined.getTriggerKind());
    assertEquals("GIFT_CARD", declined.getTriggerKindValue());

    server.route(RECEIPTS, 200, "text/plain", "{\"total\":1,\"data\":[{\"status\":\"LOST\"}]}");
    ListedReceipt receipt = client.payments().listReceipts(Language.EN).getData().get(0);
    assertEquals(ReceiptStatus.UNRECOGNIZED, receipt.getStatus());
    assertEquals("LOST", receipt.getStatusValue());

    server.route(M1, 200, "text/plain", "{\"id\":\"pm-1\",\"type\":\"PIGEON\",\"credit_card_info\":null}");
    PaymentMethodResponse method = client.payments().getPaymentMethod("pm-1");
    assertEquals(PaymentMethodType.UNRECOGNIZED, method.getType());
    assertEquals("PIGEON", method.getTypeValue());
    assertNull(method.getCreditCardInfo());
  }

  // receipts

  @Test
  void receiptsWithoutARequestSendTheLanguageOldestMadeFirst100PerPage() {
    String example = example("POST", RECEIPTS, "200");
    server.route(RECEIPTS, 200, "text/plain", example);

    Page<ListedReceipt> page = client.payments().listReceipts(Language.FR);

    StubServer.Request request = sent(RECEIPTS);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"language\":\"fr\",\"list_query\":{"
                + "\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"\",\"is_ascending\":false},"
                + "\"limit\":{\"nb_per_page\":100,\"page\":1}}}"),
        JsonParser.parseString(request.body));
    JsonObject wire = JsonParser.parseString(example).getAsJsonObject();
    assertEquals(wire.get("total").getAsLong(), page.getTotal());
    CdrsTest.assertContains(wire.getAsJsonArray("data"), Json.GSON.toJsonTree(page.getData()), "$.data");
    assertEquals(ReceiptStatus.DONE, page.getData().get(0).getStatus());
    assertEquals(1795700700000L, page.getData().get(2).getCancelledTimestampMilli());
    boolean processing = false;
    for (ListedReceipt r : page.getData()) {
      processing |= r.getStatus() == ReceiptStatus.PROCESSING;
    }
    assertTrue(processing, "the example has a receipt still being made");
  }

  @Test
  void receiptsSendEachFilterTheOrderAndThePage() {
    JsonObject query =
        receiptBody(
                Language.EN,
                ListReceiptRequest.newBuilder()
                    .setEntryId("e-1", "e-2")
                    .setChargeId("ch-1")
                    .setSort(ReceiptSortField.CHARGE_ID, true)
                    .setNbPerPage(20)
                    .setPage(3)
                    .build())
            .getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"entry_id\",\"operator\":\"=\",\"values\":[\"e-1\",\"e-2\"]},"
                + "{\"field_name\":\"charge_id\",\"operator\":\"=\",\"values\":[\"ch-1\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(JsonParser.parseString("{\"field_name\":\"charge_id\",\"is_ascending\":true}"), query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":20,\"page\":3}"), query.get("limit"));
  }

  @Test
  void everyReceiptSortFieldFollowsTheContract() {
    for (ReceiptSortField field : ReceiptSortField.values()) {
      JsonObject sort =
          receiptBody(Language.FR, ListReceiptRequest.newBuilder().setSort(field, false).build())
              .getAsJsonObject("list_query").getAsJsonObject("sort");
      assertEquals(field.getValue(), sort.get("field_name").getAsString());
    }
    assertEquals("", ReceiptSortField.UNSPECIFIED.getValue());
  }

  @Test
  void aHundredIdsAreSentAndMoreAreRefusedBeforeSending() {
    String[] hundred = ids(100);
    JsonObject condition =
        receiptBody(
                Language.EN,
                ListReceiptRequest.newBuilder()
                    .setChargeId(hundred[0], java.util.Arrays.copyOfRange(hundred, 1, 100))
                    .build())
            .getAsJsonObject("list_query").getAsJsonObject("filter").getAsJsonArray("operation_list")
            .get(0).getAsJsonObject();
    assertEquals(100, condition.getAsJsonArray("values").size());
    ListReceiptRequest.Builder builder = ListReceiptRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setEntryId("x", hundred));
    assertThrows(IllegalArgumentException.class, () -> builder.setChargeId("x", hundred));
    assertThrows(NullPointerException.class, () -> builder.setEntryId(null));
    assertThrows(NullPointerException.class, () -> builder.setChargeId("a", (String) null));
    assertThrows(NullPointerException.class, () -> builder.setChargeId("a", (String[]) null));
    assertEquals(
        0,
        receiptBody(Language.EN, builder.build()).getAsJsonObject("list_query").getAsJsonObject("filter")
            .getAsJsonArray("operation_list").size(),
        "a refused condition isn't kept");
  }

  @Test
  @Timeout(10) // a page number that never moves would walk forever
  void receiptsWalkEveryPageKeepingTheLanguage() {
    JsonObject receipt =
        JsonParser.parseString(example("POST", RECEIPTS, "200")).getAsJsonObject()
            .getAsJsonArray("data").get(0).getAsJsonObject();
    for (int p = 1; p <= 2; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p == 1 ? 2 : 1); i++) {
        JsonObject copy = receipt.deepCopy();
        copy.addProperty("receipt_number", "R-" + p + "-" + i);
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 3);
      server.route(RECEIPTS, 200, "text/plain", page.toString());
    }
    List<String> numbers = new ArrayList<>();
    for (ListedReceipt r :
        client.payments().listReceipts(Language.EN, ListReceiptRequest.newBuilder().setNbPerPage(2).build()).iterateAll()) {
      numbers.add(r.getReceiptNumber());
    }
    assertEquals(List.of("R-1-0", "R-1-1", "R-2-0"), numbers);
    List<StubServer.Request> sent = server.requests(RECEIPTS);
    assertEquals(2, sent.size());
    JsonObject second = JsonParser.parseString(sent.get(1).body).getAsJsonObject();
    assertEquals("en", second.get("language").getAsString(), "the language stays on every page");
    assertEquals(2, second.getAsJsonObject("list_query").getAsJsonObject("limit").get("page").getAsInt());
  }

  @Test
  void theReceiptRequestRefusesWhatTheAPIRefuses() {
    assertThrows(IllegalArgumentException.class, () -> client.payments().listReceipts(Language.UNRECOGNIZED));
    assertThrows(NullPointerException.class, () -> client.payments().listReceipts(null));
    assertThrows(NullPointerException.class, () -> client.payments().listReceipts(Language.FR, null));
    ListReceiptRequest.Builder builder = ListReceiptRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(NullPointerException.class, () -> builder.setSort(null, true));
    ListReceiptRequest request = builder.setNbPerPage(1).setNbPerPage(100).build();
    assertEquals(ReceiptSortField.UNSPECIFIED, request.getSortField());
    assertFalse(request.getIsAscending());
    assertEquals(100, request.getNbPerPage());
    assertEquals(1, request.getPage());
    assertEquals(0, server.requests().size());
  }

  @Test
  void aReceiptRequestIsntChangedByItsBuilderAfterBuild() {
    ListReceiptRequest.Builder builder = ListReceiptRequest.newBuilder().setEntryId("e-1");
    ListReceiptRequest first = builder.build();
    builder.setChargeId("ch-1");
    assertEquals(
        1,
        receiptBody(Language.FR, first).getAsJsonObject("list_query").getAsJsonObject("filter")
            .getAsJsonArray("operation_list").size());
  }

  @Test
  void aRefusedReceiptListKeepsItsStatus() {
    String body = FILE.responseExample("POST", RECEIPTS, "400", "text/plain", null);
    server.route(RECEIPTS, 400, "text/plain", body);
    UBIKException e = assertThrows(UBIKException.class, () -> client.payments().listReceipts(Language.FR));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: " + body, e.getMessage());
  }

  // receipt PDF

  @Test
  void theReceiptLinkFollowsTheContract() {
    String example = example("GET", RECEIPT_PDF, "200");
    server.route(R1, 200, "text/plain", example);

    DocumentDownload link = client.payments().getReceiptPdfLink("entry-1", Language.EN);

    assertEquals(ORG + "&language=en", sent(R1).query);
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(link), "$");
  }

  @Test
  void aReceiptLinkWithoutAUrlIsRefused() {
    String[] bodies = {"{\"download_url\":\"\"}", "{}"};
    for (int i = 0; i < bodies.length; i++) {
      String id = "entry-empty-" + i;
      server.route("/api/v1/billing/payment/receipt/" + id + "/pdf", 200, "text/plain", bodies[i]);
      UBIKException e =
          assertThrows(UBIKException.class, () -> client.payments().getReceiptPdfLink(id, Language.FR), bodies[i]);
      assertEquals("The response has no download_url", e.getMessage());
    }
  }

  @Test
  void anIdThatIsNotOnePathSegmentOrALanguageNotKnownIsRefusedBeforeSending() {
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.payments().getReceiptPdfLink(id, Language.FR), id);
      assertThrows(
          IllegalArgumentException.class,
          () -> client.payments().downloadReceiptPdf(id, Language.FR, new ByteArrayOutputStream()), id);
      assertThrows(
          IllegalArgumentException.class,
          () -> client.payments().downloadReceiptPdf(id, Language.FR, dir.resolve("r.pdf")), id);
      assertThrows(IllegalArgumentException.class, () -> client.payments().getPaymentMethod(id), id);
    }
    assertThrows(IllegalArgumentException.class, () -> client.payments().getReceiptPdfLink("entry-1", Language.UNRECOGNIZED));
    assertThrows(
        IllegalArgumentException.class,
        () -> client.payments().downloadReceiptPdf("entry-1", Language.UNRECOGNIZED, new ByteArrayOutputStream()));
    assertThrows(NullPointerException.class, () -> client.payments().getReceiptPdfLink("entry-1", null));
    assertThrows(NullPointerException.class, () -> client.payments().getReceiptPdfLink(null, Language.FR));
    assertThrows(NullPointerException.class, () -> client.payments().getPaymentMethod(null));
    assertThrows(NullPointerException.class, () -> client.payments().downloadReceiptPdf("entry-1", Language.FR, (Path) null));
    assertThrows(
        NullPointerException.class, () -> client.payments().downloadReceiptPdf("entry-1", Language.FR, (OutputStream) null));
    assertFalse(Files.exists(dir.resolve("r.pdf")));
    assertEquals(0, server.requests().size());
  }

  @Test
  void aReceiptNotReadyIsA409WithTheAPIsText() {
    String text = FILE.responseExample("GET", RECEIPT_PDF, "409", "text/plain", null);
    server.route(R1, 409, "text/plain", text);
    for (int i = 0; i < 2; i++) {
      UBIKException e =
          assertThrows(
              UBIKException.class,
              i == 0
                  ? () -> client.payments().getReceiptPdfLink("entry-1", Language.FR)
                  : () -> client.payments().downloadReceiptPdf("entry-1", Language.FR, new ByteArrayOutputStream()));
      assertEquals(409, e.getStatusCode());
      assertEquals("HTTP 409: " + text, e.getMessage());
    }
    Path file = dir.resolve("receipt.pdf");
    assertThrows(UBIKException.class, () -> client.payments().downloadReceiptPdf("entry-1", Language.FR, file));
    assertFalse(Files.exists(file), "no file is created when there is no link");
  }

  @Test
  void aPaymentWithoutAReceiptIsANotFoundException() {
    server.route(R1, 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.payments().getReceiptPdfLink("entry-1", Language.EN));
    assertThrows(NotFoundException.class, () -> client.payments().downloadReceiptPdf("entry-1", Language.EN, dir.resolve("p.pdf")));
    assertThrows(
        NotFoundException.class, () -> client.payments().downloadReceiptPdf("entry-1", Language.EN, new ByteArrayOutputStream()));
    assertFalse(Files.exists(dir.resolve("p.pdf")));
  }

  @Test
  void anExistingFileIsLeftAsItWasWhenThereIsNoLink() throws Exception {
    server.route(R1, 409, "text/plain", "not ready");
    Path file = dir.resolve("receipt.pdf");
    byte[] before = "an earlier copy".getBytes(StandardCharsets.US_ASCII);
    Files.write(file, before);
    assertThrows(UBIKException.class, () -> client.payments().downloadReceiptPdf("entry-1", Language.FR, file));
    assertArrayEquals(before, Files.readAllBytes(file), "the link is asked for before the file is opened");
  }

  @Test
  void downloadsTheReceiptToAFileWithoutTheToken() throws Exception {
    server.route(R1, 200, "text/plain", link());
    Path file = dir.resolve("receipt.pdf");
    client.payments().downloadReceiptPdf("entry-1", Language.FR, file);
    assertArrayEquals(PDF, Files.readAllBytes(file));
    assertEquals(ORG + "&language=fr", server.requests(R1).get(0).query);
    assertNull(server.requests(STORAGE).get(0).authorization, "no UBIK token to storage");
  }

  @Test
  void downloadsTheReceiptToAStreamAskingForANewLinkEachTime() {
    server.route(R1, 200, "text/plain", link());
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    client.payments().downloadReceiptPdf("entry-1", Language.EN, out);
    assertArrayEquals(PDF, out.toByteArray());
    client.payments().downloadReceiptPdf("entry-1", Language.EN, new ByteArrayOutputStream());
    assertEquals(2, server.requests(R1).size());
    for (StubServer.Request request : server.requests(STORAGE)) {
      assertNull(request.authorization, "no UBIK token to storage");
    }
  }

  @Test
  void aLinkTheClientCantUseLeavesNoFile() throws Exception {
    server.route(R1, 200, "text/plain", "{\"download_url\":\"not a url\"}");
    Path file = dir.resolve("receipt.pdf");
    assertThrows(RuntimeException.class, () -> client.payments().downloadReceiptPdf("entry-1", Language.FR, file));
    assertFalse(Files.exists(file));
  }

  @Test
  void aStorageRefusalLeavesNoFile() throws Exception {
    StubServer storage = new StubServer();
    try {
      storage.route(STORAGE, 403, "application/xml", "<Error>SignatureDoesNotMatch</Error>");
      server.route(R1, 200, "text/plain", "{\"download_url\":\"" + storage.host() + STORAGE + "?X-Goog-Signature=x\"}");
      Path file = dir.resolve("receipt.pdf");
      UBIKException e =
          assertThrows(UBIKException.class, () -> client.payments().downloadReceiptPdf("entry-1", Language.FR, file));
      assertEquals(403, e.getStatusCode());
      assertFalse(Files.exists(file));
    } finally {
      storage.close();
    }
  }

  // payment methods

  @Test
  void paymentMethodsWithoutARequestAreNewestFirst100PerPage() {
    String example = example("POST", METHODS, "200");
    server.route(METHODS, 200, "text/plain", example);

    Page<PaymentMethodResponse> page = client.payments().listPaymentMethods();

    StubServer.Request request = sent(METHODS);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"list_query\":{"
                + "\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":false},"
                + "\"limit\":{\"nb_per_page\":100,\"page\":1}}}"),
        JsonParser.parseString(request.body));
    JsonObject wire = JsonParser.parseString(example).getAsJsonObject();
    assertEquals(wire.get("total").getAsLong(), page.getTotal());
    CdrsTest.assertContains(wire.getAsJsonArray("data"), Json.GSON.toJsonTree(page.getData()), "$.data");
    PaymentMethodResponse card = page.getData().get(0);
    assertEquals(PaymentMethodType.AUTOMATIC_CREDIT_CARD, card.getType());
    assertTrue(card.getIsDefault());
    assertEquals(8, card.getCreditCardInfo().getExpirationMonth());
    assertEquals(2028, card.getCreditCardInfo().getExpirationYear());
    assertEquals("4417", card.getCreditCardInfo().getLast4());
    PaymentMethodResponse manual = page.getData().get(1);
    assertEquals(PaymentMethodType.MANUAL, manual.getType());
    assertNull(manual.getCreditCardInfo());
  }

  @Test
  void paymentMethodsSendTheFilterTheOrderAndThePage() {
    JsonObject query =
        methodBody(
                ListPaymentMethodRequest.newBuilder()
                    .setCreationTimestampMilli(Operator.GREATER_OR_EQUAL, 1790859600000L)
                    .setCreationTimestampMilli(Operator.NOT_EQUAL, 1L, 2L)
                    .setSort(PaymentMethodSortField.CREATION_TIMESTAMP_MILLI, true)
                    .setNbPerPage(5)
                    .setPage(2)
                    .build())
            .getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"creation_timestamp_milli\",\"operator\":\">=\",\"values\":[\"1790859600000\"]},"
                + "{\"field_name\":\"creation_timestamp_milli\",\"operator\":\"!=\",\"values\":[\"1\",\"2\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"creation_timestamp_milli\",\"is_ascending\":true}"), query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":5,\"page\":2}"), query.get("limit"));
  }

  @Test
  void everyOperatorFollowsTheContract() {
    for (Operator operator : Operator.values()) {
      JsonObject condition =
          methodBody(ListPaymentMethodRequest.newBuilder().setCreationTimestampMilli(operator, 1L).build())
              .getAsJsonObject("list_query").getAsJsonObject("filter").getAsJsonArray("operation_list")
              .get(0).getAsJsonObject();
      assertEquals(operator.getValue(), condition.get("operator").getAsString());
    }
  }

  @Test
  @Timeout(10) // a page number that never moves would walk forever
  void paymentMethodsWalkEveryPage() {
    JsonObject method =
        JsonParser.parseString(example("POST", METHODS, "200")).getAsJsonObject()
            .getAsJsonArray("data").get(0).getAsJsonObject();
    for (int p = 1; p <= 2; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p == 1 ? 2 : 1); i++) {
        JsonObject copy = method.deepCopy();
        copy.addProperty("id", "pm-" + p + "-" + i);
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 3);
      server.route(METHODS, 200, "text/plain", page.toString());
    }
    List<String> found = new ArrayList<>();
    for (PaymentMethodResponse m :
        client.payments().listPaymentMethods(ListPaymentMethodRequest.newBuilder().setNbPerPage(2).build()).iterateAll()) {
      found.add(m.getId());
    }
    assertEquals(List.of("pm-1-0", "pm-1-1", "pm-2-0"), found);
    assertEquals(2, server.requests(METHODS).size());
  }

  @Test
  void thePaymentMethodRequestRefusesWhatTheAPIRefuses() {
    assertThrows(NullPointerException.class, () -> client.payments().listPaymentMethods(null));
    ListPaymentMethodRequest.Builder builder = ListPaymentMethodRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(NullPointerException.class, () -> builder.setSort(null, true));
    assertThrows(NullPointerException.class, () -> builder.setCreationTimestampMilli(null, 1));
    assertThrows(NullPointerException.class, () -> builder.setCreationTimestampMilli(Operator.EQUAL, 1, (long[]) null));
    ListPaymentMethodRequest request = builder.setNbPerPage(1).setNbPerPage(100).build();
    assertEquals(PaymentMethodSortField.CREATION_TIMESTAMP_MILLI, request.getSortField());
    assertFalse(request.getIsAscending());
    assertEquals(100, request.getNbPerPage());
    assertEquals(1, request.getPage());
    assertEquals(0, server.requests().size());
  }

  @Test
  void aPaymentMethodRequestIsntChangedByItsBuilderAfterBuild() {
    ListPaymentMethodRequest.Builder builder =
        ListPaymentMethodRequest.newBuilder().setCreationTimestampMilli(Operator.GREATER, 1L);
    ListPaymentMethodRequest first = builder.build();
    builder.setCreationTimestampMilli(Operator.LESS, 2L);
    assertEquals(
        1,
        methodBody(first).getAsJsonObject("list_query").getAsJsonObject("filter")
            .getAsJsonArray("operation_list").size());
  }

  @Test
  void aRefusedPaymentMethodListKeepsItsStatus() {
    String body = FILE.responseExample("POST", METHODS, "400", "text/plain", null);
    server.route(METHODS, 400, "text/plain", body);
    UBIKException e = assertThrows(UBIKException.class, () -> client.payments().listPaymentMethods());
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: " + body, e.getMessage());
  }

  @Test
  void onePaymentMethodFollowsTheContract() {
    String example = example("GET", METHOD, "200");
    server.route(M1, 200, "text/plain", example);

    PaymentMethodResponse method = client.payments().getPaymentMethod("pm-1");

    assertEquals(ORG, sent(M1).query);
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(method), "$");
    assertEquals("visa", method.getCreditCardInfo().getBrand());
  }

  @Test
  void anUnknownPaymentMethodIsANotFoundException() {
    server.route(M1, 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.payments().getPaymentMethod("pm-1"));
  }
}
