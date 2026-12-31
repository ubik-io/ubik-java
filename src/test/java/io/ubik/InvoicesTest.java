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
import io.ubik.invoice.BillingSchedule;
import io.ubik.invoice.Change;
import io.ubik.invoice.CostHistoryResponse;
import io.ubik.invoice.CostPeriodKind;
import io.ubik.invoice.CurrentPeriod;
import io.ubik.invoice.CustomerLineItemResponse;
import io.ubik.invoice.CustomerTaxResponse;
import io.ubik.invoice.DocumentDownload;
import io.ubik.invoice.DocumentResponse;
import io.ubik.invoice.InvoiceLineKind;
import io.ubik.invoice.InvoiceResponse;
import io.ubik.invoice.InvoiceSortField;
import io.ubik.invoice.InvoiceStatus;
import io.ubik.invoice.InvoiceSummary;
import io.ubik.invoice.InvoiceTaxBasis;
import io.ubik.invoice.Language;
import io.ubik.invoice.ListInvoiceRequest;
import io.ubik.invoice.PeriodDayKind;
import io.ubik.invoice.Rate;
import io.ubik.invoice.SubjectType;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/**
 * client.invoices() against the public invoices OpenAPI file: every request is checked against
 * the file, and the answers are its examples. A PDF download never sends the UBIK token to
 * storage.
 */
class InvoicesTest {

  private static final String LIST = "/api/v1/billing/invoice/list";
  private static final String GET = "/api/v1/billing/invoice/{invoice_id}";
  private static final String DOC = "/api/v1/billing/invoice/{invoice_id}/document";
  private static final String PDF_PATH = "/api/v1/billing/invoice/{invoice_id}/pdf";
  private static final String CN = "/api/v1/billing/invoice/{invoice_id}/credit-note/{credit_note_id}/pdf";
  private static final String PERIOD = "/api/v1/billing/current-period";
  private static final String SCHEDULE = "/api/v1/billing/schedule";
  private static final String HISTORY = "/api/v1/billing/cost-history";
  private static final String RATE = "/api/v1/billing/rate/{code}";
  private static final String I1 = "/api/v1/billing/invoice/inv-1";
  private static final String PDF1 = I1 + "/pdf";
  private static final String CN1 = I1 + "/credit-note/cn-1/pdf";
  private static final String STORAGE = "/example-bucket/invoice.pdf";
  private static final byte[] PDF = "%PDF-1.4 invented".getBytes(StandardCharsets.US_ASCII);
  private static final String READ = "billing:" + TestKeys.ORG_ID + ":r";
  private static final String ORG = "org_id=" + TestKeys.ORG_ID;
  private static final PublicOpenAPI FILE = PublicOpenAPI.BILLING_INVOICES;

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

  private String text(String method, String path, String status) {
    return FILE.responseExample(method, path, status, "text/plain", null);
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

  private JsonObject sentBody(ListInvoiceRequest request) {
    server.route(LIST, 200, "text/plain", "{\"data\":[],\"total\":0}");
    client.invoices().list(request);
    List<StubServer.Request> sent = server.requests(LIST);
    StubServer.Request last = sent.get(sent.size() - 1);
    FILE.assertValidRequest("POST", last.path, null, last.contentType, last.body);
    return JsonParser.parseString(last.body).getAsJsonObject();
  }

  /** A published link example, pointed at the test server's storage path. */
  private String link(String path) {
    JsonObject example = JsonParser.parseString(example("GET", path, "200")).getAsJsonObject();
    String url = example.get("download_url").getAsString();
    example.addProperty("download_url", server.host() + STORAGE + url.substring(url.indexOf('?')));
    return example.toString();
  }

  // list

  @Test
  void listWithoutARequestIsLatestIssuedFirst100PerPage() {
    String example = example("POST", LIST, "200");
    server.route(LIST, 200, "text/plain", example);

    Page<InvoiceSummary> page = client.invoices().list();

    StubServer.Request request = sent(LIST);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"list_query\":{"
                + "\"filter\":{\"operation_list\":[]},"
                + "\"sort\":{\"field_name\":\"issued_timestamp_milli\",\"is_ascending\":false},"
                + "\"limit\":{\"nb_per_page\":100,\"page\":1}}}"),
        JsonParser.parseString(request.body));
    JsonObject wire = JsonParser.parseString(example).getAsJsonObject();
    assertEquals(wire.get("total").getAsLong(), page.getTotal());
    CdrsTest.assertContains(wire.getAsJsonArray("data"), Json.GSON.toJsonTree(page.getData()), "$.data");
    assertEquals(InvoiceStatus.DUE, page.getData().get(0).getStatus());
    assertEquals(InvoiceStatus.PAID, page.getData().get(1).getStatus());
    assertEquals(10250, page.getData().get(0).getTotalCents());
  }

  @Test
  void listSendsEachFilterTheOrderAndThePage() {
    JsonObject query =
        sentBody(
                ListInvoiceRequest.newBuilder()
                    .setId(Operator.NOT_EQUAL, "i-1", "i-2")
                    .setStatus(Operator.EQUAL, InvoiceStatus.DUE, InvoiceStatus.OVERDUE)
                    .setKind(Operator.EQUAL, "EQUIPMENT")
                    .setOrderId(Operator.EQUAL, "o-1")
                    .setInvoiceNumber(Operator.GREATER, "261130-5H2K9-0004")
                    .setCurrency(Operator.EQUAL, "CAD")
                    .setOrgSequence(Operator.GREATER_OR_EQUAL, 2, 3)
                    .setPeriodStartTimestampMilli(Operator.GREATER_OR_EQUAL, 1793422800000L)
                    .setPeriodEndTimestampMilli(Operator.LESS, 1796014800000L)
                    .setIssuedTimestampMilli(Operator.LESS_OR_EQUAL, 1796015160000L)
                    .setTotalCents(Operator.GREATER, 0)
                    .setCreatedTimestampMilli(Operator.LESS, 1797000000000L)
                    .setSort(InvoiceSortField.TOTAL_CENTS, true)
                    .setNbPerPage(20)
                    .setPage(3)
                    .build())
            .getAsJsonObject("list_query");
    assertEquals(
        JsonParser.parseString(
            "[{\"field_name\":\"id\",\"operator\":\"!=\",\"values\":[\"i-1\",\"i-2\"]},"
                + "{\"field_name\":\"status\",\"operator\":\"=\",\"values\":[\"DUE\",\"OVERDUE\"]},"
                + "{\"field_name\":\"kind\",\"operator\":\"=\",\"values\":[\"EQUIPMENT\"]},"
                + "{\"field_name\":\"order_id\",\"operator\":\"=\",\"values\":[\"o-1\"]},"
                + "{\"field_name\":\"invoice_number\",\"operator\":\">\",\"values\":[\"261130-5H2K9-0004\"]},"
                + "{\"field_name\":\"currency\",\"operator\":\"=\",\"values\":[\"CAD\"]},"
                + "{\"field_name\":\"org_sequence\",\"operator\":\">=\",\"values\":[\"2\",\"3\"]},"
                + "{\"field_name\":\"period_start_timestamp_milli\",\"operator\":\">=\",\"values\":[\"1793422800000\"]},"
                + "{\"field_name\":\"period_end_timestamp_milli\",\"operator\":\"<\",\"values\":[\"1796014800000\"]},"
                + "{\"field_name\":\"issued_timestamp_milli\",\"operator\":\"<=\",\"values\":[\"1796015160000\"]},"
                + "{\"field_name\":\"total_cents\",\"operator\":\">\",\"values\":[\"0\"]},"
                + "{\"field_name\":\"created_timestamp_milli\",\"operator\":\"<\",\"values\":[\"1797000000000\"]}]"),
        query.getAsJsonObject("filter").get("operation_list"));
    assertEquals(JsonParser.parseString("{\"field_name\":\"total_cents\",\"is_ascending\":true}"), query.get("sort"));
    assertEquals(JsonParser.parseString("{\"nb_per_page\":20,\"page\":3}"), query.get("limit"));
  }

  @Test
  void statusNotEqualIsSent() {
    JsonObject condition =
        sentBody(ListInvoiceRequest.newBuilder().setStatus(Operator.NOT_EQUAL, InvoiceStatus.PAID).build())
            .getAsJsonObject("list_query").getAsJsonObject("filter").getAsJsonArray("operation_list")
            .get(0).getAsJsonObject();
    assertEquals(
        JsonParser.parseString("{\"field_name\":\"status\",\"operator\":\"!=\",\"values\":[\"PAID\"]}"), condition);
  }

  @Test
  void everySortFieldFollowsTheContract() {
    for (InvoiceSortField field : InvoiceSortField.values()) {
      JsonObject sort =
          sentBody(ListInvoiceRequest.newBuilder().setSort(field, false).build())
              .getAsJsonObject("list_query").getAsJsonObject("sort");
      assertEquals(field.getValue(), sort.get("field_name").getAsString());
    }
  }

  @Test
  @Timeout(10) // a page number that never moves would walk forever
  void listWalksEveryPage() {
    JsonObject invoice =
        JsonParser.parseString(example("POST", LIST, "200")).getAsJsonObject()
            .getAsJsonArray("data").get(0).getAsJsonObject();
    for (int p = 1; p <= 2; p++) {
      JsonArray data = new JsonArray();
      for (int i = 0; i < (p == 1 ? 2 : 1); i++) {
        JsonObject copy = invoice.deepCopy();
        copy.addProperty("id", "inv-" + p + "-" + i);
        data.add(copy);
      }
      JsonObject page = new JsonObject();
      page.add("data", data);
      page.addProperty("total", 3);
      server.route(LIST, 200, "text/plain", page.toString());
    }
    List<String> ids = new ArrayList<>();
    ListInvoiceRequest request =
        ListInvoiceRequest.newBuilder().setStatus(Operator.EQUAL, InvoiceStatus.DUE).setNbPerPage(2).build();
    for (InvoiceSummary s : client.invoices().list(request).iterateAll()) {
      ids.add(s.getId());
    }
    assertEquals(List.of("inv-1-0", "inv-1-1", "inv-2-0"), ids);
    List<StubServer.Request> sent = server.requests(LIST);
    assertEquals(2, sent.size());
    JsonObject second = JsonParser.parseString(sent.get(1).body).getAsJsonObject().getAsJsonObject("list_query");
    assertEquals(2, second.getAsJsonObject("limit").get("page").getAsInt());
    assertEquals(1, second.getAsJsonObject("filter").getAsJsonArray("operation_list").size(), "the filter stays");
  }

  @Test
  void theStatusFilterRefusesWhatTheAPIRefusesBeforeSending() {
    ListInvoiceRequest.Builder builder = ListInvoiceRequest.newBuilder();
    for (Operator operator :
        new Operator[] {Operator.GREATER, Operator.GREATER_OR_EQUAL, Operator.LESS, Operator.LESS_OR_EQUAL}) {
      assertThrows(IllegalArgumentException.class, () -> builder.setStatus(operator, InvoiceStatus.DUE), operator.name());
    }
    assertThrows(IllegalArgumentException.class, () -> builder.setStatus(Operator.EQUAL, InvoiceStatus.UNRECOGNIZED));
    assertThrows(
        IllegalArgumentException.class,
        () -> builder.setStatus(Operator.EQUAL, InvoiceStatus.DUE, InvoiceStatus.UNRECOGNIZED));
    assertThrows(NullPointerException.class, () -> builder.setStatus(null, InvoiceStatus.DUE));
    assertThrows(NullPointerException.class, () -> builder.setStatus(Operator.EQUAL, null));
    assertThrows(
        NullPointerException.class, () -> builder.setStatus(Operator.EQUAL, InvoiceStatus.DUE, (InvoiceStatus) null));
    assertEquals(
        0,
        sentBody(builder.build()).getAsJsonObject("list_query").getAsJsonObject("filter")
            .getAsJsonArray("operation_list").size(),
        "a refused condition isn't kept");
  }

  @Test
  void theListRequestRefusesWhatTheAPIRefuses() {
    ListInvoiceRequest.Builder builder = ListInvoiceRequest.newBuilder();
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(0));
    assertThrows(IllegalArgumentException.class, () -> builder.setNbPerPage(101));
    assertThrows(IllegalArgumentException.class, () -> builder.setPage(0));
    assertThrows(NullPointerException.class, () -> builder.setSort(null, true));
    assertThrows(NullPointerException.class, () -> builder.setIssuedTimestampMilli(null, 1));
    assertThrows(NullPointerException.class, () -> builder.setTotalCents(Operator.EQUAL, 1, (long[]) null));
    assertThrows(NullPointerException.class, () -> builder.setId(Operator.EQUAL, null));
    assertThrows(NullPointerException.class, () -> builder.setKind(Operator.EQUAL, "MONTHLY", (String) null));
    assertThrows(NullPointerException.class, () -> client.invoices().list(null));
    ListInvoiceRequest request = builder.setNbPerPage(1).setNbPerPage(100).build();
    assertEquals(InvoiceSortField.ISSUED_TIMESTAMP_MILLI, request.getSortField());
    assertFalse(request.getIsAscending());
    assertEquals(100, request.getNbPerPage());
    assertEquals(1, request.getPage());
    assertEquals(0, server.requests(LIST).size());
  }

  @Test
  void aRequestIsntChangedByItsBuilderAfterBuild() {
    ListInvoiceRequest.Builder builder = ListInvoiceRequest.newBuilder().setCurrency(Operator.EQUAL, "CAD");
    ListInvoiceRequest first = builder.build();
    builder.setTotalCents(Operator.GREATER, 0);
    assertEquals(
        1,
        sentBody(first).getAsJsonObject("list_query").getAsJsonObject("filter")
            .getAsJsonArray("operation_list").size());
  }

  @Test
  void aRefusedListKeepsItsStatus() {
    String body = text("POST", LIST, "400");
    server.route(LIST, 400, "text/plain", body);
    UBIKException e = assertThrows(UBIKException.class, () -> client.invoices().list());
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: " + body, e.getMessage());
  }

  @Test
  void aListWithoutTheRightIsDenied() {
    server.route(LIST, 403, "text/plain", text("POST", LIST, "403"));
    assertThrows(PermissionDeniedException.class, () -> client.invoices().list());
  }

  @Test
  void aKeyWithoutTheRightIsRefusedAtTheTokenStep() throws Exception {
    StubServer fresh = new StubServer();
    try {
      fresh.route(CdrsTest.TOKEN_PATH, 400, "application/json", "{\"error\":\"invalid_scope\"}");
      UBIK other = CdrsTest.newClient(fresh);
      UBIKException e = assertThrows(UBIKException.class, () -> other.invoices().list());
      assertEquals(400, e.getStatusCode());
      assertTrue(e.getMessage().contains("invalid_scope"), e.getMessage());
      assertEquals(0, fresh.requests(LIST).size());
    } finally {
      fresh.close();
    }
  }

  @Test
  void unknownValuesReadAsUnrecognizedWithTheirRawValue() {
    server.route(
        LIST, 200, "text/plain", "{\"total\":1,\"data\":[{\"id\":\"i\",\"status\":\"FORGIVEN\"}]}");
    InvoiceSummary summary = client.invoices().list().getData().get(0);
    assertEquals(InvoiceStatus.UNRECOGNIZED, summary.getStatus());
    assertEquals("FORGIVEN", summary.getStatusValue());

    server.route(
        I1, 200, "text/plain",
        "{\"id\":\"inv-1\",\"status\":\"X\",\"taxes\":[{\"basis\":\"FLAT\"}],"
            + "\"line_items\":[{\"kind\":\"GIFT\",\"line_type\":\"SATELLITE\"}]}");
    InvoiceResponse invoice = client.invoices().get("inv-1");
    assertEquals(InvoiceStatus.UNRECOGNIZED, invoice.getStatus());
    assertEquals(InvoiceTaxBasis.UNRECOGNIZED, invoice.getTaxes().get(0).getBasis());
    assertEquals("FLAT", invoice.getTaxes().get(0).getBasisValue());
    assertEquals(InvoiceLineKind.UNRECOGNIZED, invoice.getLineItems().get(0).getKind());
    assertEquals("SATELLITE", invoice.getLineItems().get(0).getLineType(), "line_type is text");

    server.route(
        PERIOD, 200, "text/plain",
        "{\"days\":[{\"kind\":\"SOMEDAY\"}],\"changes\":[{\"subject_type\":\"ROBOT\",\"change\":\"MOVED\"}]}");
    CurrentPeriod period = client.invoices().getCurrentPeriod("America/Toronto");
    assertEquals(PeriodDayKind.UNRECOGNIZED, period.getDays().get(0).getKind());
    assertEquals(SubjectType.UNRECOGNIZED, period.getChanges().get(0).getSubjectType());
    assertEquals(Change.UNRECOGNIZED, period.getChanges().get(0).getChange());
    assertEquals("MOVED", period.getChanges().get(0).getChangeValue());

    server.route(HISTORY, 200, "text/plain", "{\"periods\":[{\"kind\":\"GUESSED\"}]}");
    assertEquals(CostPeriodKind.UNRECOGNIZED, client.invoices().getCostHistory().getPeriods().get(0).getKind());

    server.route(
        "/api/v1/billing/invoice/inv-doc/document", 200, "text/plain", "{\"id\":\"inv-doc\",\"lang\":\"de\"}");
    assertEquals(Language.UNRECOGNIZED, client.invoices().getDocument("inv-doc", Language.EN).getLang());
  }

  @Test
  void emptyListsReadAsEmpty() {
    server.route(I1, 200, "text/plain", "{\"id\":\"inv-1\"}");
    InvoiceResponse invoice = client.invoices().get("inv-1");
    assertTrue(invoice.getTaxes().isEmpty());
    assertTrue(invoice.getLineItems().isEmpty());
    assertTrue(invoice.getBillingIdentities().isEmpty());
    assertThrows(UnsupportedOperationException.class, () -> invoice.getTaxes().add(null));
    server.route(LIST, 200, "text/plain", "{\"total\":0}");
    assertTrue(client.invoices().list().getData().isEmpty());
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example("GET", GET, "200");
    server.route(I1, 200, "text/plain", example);

    InvoiceResponse invoice = client.invoices().get("inv-1");

    assertEquals(ORG, sent(I1).query);
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(invoice), "$");
    assertEquals(InvoiceStatus.DUE, invoice.getStatus());
    assertEquals(9805, invoice.getSubtotalCents());
    assertEquals(1000, invoice.getDiscountTotalCents());
    CustomerTaxResponse e911 = invoice.getTaxes().get(0);
    assertEquals(InvoiceTaxBasis.PER_UNIT, e911.getBasis());
    assertEquals(55, e911.getUnitAmountCents());
    assertEquals(InvoiceTaxBasis.PERCENTAGE, invoice.getTaxes().get(1).getBasis());
    assertEquals(5000, invoice.getTaxes().get(1).getRatePer100k());
    long taxes = 0;
    for (CustomerTaxResponse tax : invoice.getTaxes()) {
      taxes += tax.getAmountCents();
    }
    assertEquals(invoice.getTotalCents(), invoice.getSubtotalCents() - invoice.getDiscountTotalCents() + taxes);
    boolean hasReduction = false;
    for (CustomerLineItemResponse line : invoice.getLineItems()) {
      hasReduction |= line.getKind() == InvoiceLineKind.REDUCTION;
      assertFalse(line.getKind() == InvoiceLineKind.UNRECOGNIZED, line.getKindValue());
    }
    assertTrue(hasReduction, "the example has a promotion line");
  }

  @Test
  void anInvoiceNotFoundIsANotFoundException() {
    server.route(I1, 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.invoices().get("inv-1"));
  }

  @Test
  void anIdThatIsNotOnePathSegmentIsRefusedBeforeSending() {
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.invoices().get(id), id);
      assertThrows(IllegalArgumentException.class, () -> client.invoices().getDocument(id, Language.FR), id);
      assertThrows(IllegalArgumentException.class, () -> client.invoices().getPdfLink(id, Language.FR), id);
      assertThrows(
          IllegalArgumentException.class,
          () -> client.invoices().downloadPdf(id, Language.FR, new ByteArrayOutputStream()), id);
      assertThrows(IllegalArgumentException.class, () -> client.invoices().getCreditNotePdfLink(id, "cn-1", Language.FR), id);
      assertThrows(IllegalArgumentException.class, () -> client.invoices().getCreditNotePdfLink("inv-1", id, Language.FR), id);
      assertThrows(
          IllegalArgumentException.class,
          () -> client.invoices().downloadCreditNotePdf("inv-1", id, Language.FR, dir.resolve("c.pdf")), id);
      assertThrows(IllegalArgumentException.class, () -> client.invoices().getRate(id), id);
    }
    assertThrows(NullPointerException.class, () -> client.invoices().get(null));
    assertThrows(NullPointerException.class, () -> client.invoices().getRate(null));
    assertThrows(NullPointerException.class, () -> client.invoices().downloadPdf("inv-1", Language.FR, (Path) null));
    assertThrows(NullPointerException.class, () -> client.invoices().downloadPdf("inv-1", Language.FR, (OutputStream) null));
    assertThrows(
        NullPointerException.class, () -> client.invoices().downloadCreditNotePdf("inv-1", "cn-1", Language.FR, (Path) null));
    assertThrows(
        NullPointerException.class,
        () -> client.invoices().downloadCreditNotePdf("inv-1", "cn-1", Language.FR, (OutputStream) null));
    assertFalse(Files.exists(dir.resolve("c.pdf")));
    assertEquals(0, server.requests().size());
  }

  @Test
  void anUnknownLanguageIsRefusedBeforeSending() {
    List<Consumer<Language>> calls =
        List.of(
            l -> client.invoices().getDocument("inv-1", l),
            l -> client.invoices().getPdfLink("inv-1", l),
            l -> client.invoices().downloadPdf("inv-1", l, new ByteArrayOutputStream()),
            l -> client.invoices().getCreditNotePdfLink("inv-1", "cn-1", l),
            l -> client.invoices().downloadCreditNotePdf("inv-1", "cn-1", l, new ByteArrayOutputStream()));
    for (Consumer<Language> call : calls) {
      assertThrows(IllegalArgumentException.class, () -> call.accept(Language.UNRECOGNIZED));
      assertThrows(NullPointerException.class, () -> call.accept(null));
    }
    assertEquals(0, server.requests().size());
  }

  // document

  @Test
  void theDocumentFollowsTheContractWithLang() {
    String example = example("GET", DOC, "200");
    server.route(I1 + "/document", 200, "text/plain", example);

    DocumentResponse document = client.invoices().getDocument("inv-1", Language.FR);

    assertEquals(ORG + "&lang=fr", sent(I1 + "/document").query);
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(document), "$");
    assertEquals(Language.FR, document.getLang());
    assertTrue(document.getHtml().startsWith("<!DOCTYPE html>"));
  }

  @Test
  void theDocumentInEnglishSendsEn() {
    server.route(I1 + "/document", 200, "text/plain", example("GET", DOC, "200"));
    client.invoices().getDocument("inv-1", Language.EN);
    assertEquals(ORG + "&lang=en", sent(I1 + "/document").query);
  }

  @Test
  void theDocumentOfOneBillingIdentitySendsItsIdAndAnEmptyOneToo() {
    for (String[] c : new String[][] {{"identity-1", "identity-1"}, {"", ""}, {"a/b", "a%2Fb"}}) {
      server.route(I1 + "/document", 200, "text/plain", example("GET", DOC, "200"));
      client.invoices().getDocument("inv-1", Language.FR, c[0]);
      List<StubServer.Request> all = server.requests(I1 + "/document");
      StubServer.Request last = all.get(all.size() - 1);
      assertEquals(ORG + "&lang=fr&billing_identity_id=" + c[1], last.query);
    }
    assertThrows(
        NullPointerException.class, () -> client.invoices().getDocument("inv-1", Language.FR, null));
  }

  @Test
  void aDocumentNotFoundIsANotFoundException() {
    server.route(I1 + "/document", 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.invoices().getDocument("inv-1", Language.EN));
  }

  // PDFs

  @Test
  void thePdfLinkFollowsTheContractWithLanguage() {
    String example = example("GET", PDF_PATH, "200");
    server.route(PDF1, 200, "text/plain", example);

    DocumentDownload link = client.invoices().getPdfLink("inv-1", Language.EN);

    assertEquals(ORG + "&language=en", sent(PDF1).query);
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(link), "$");
  }

  @Test
  void theCreditNotePdfLinkFollowsTheContract() {
    String example = example("GET", CN, "200");
    server.route(CN1, 200, "text/plain", example);

    DocumentDownload link = client.invoices().getCreditNotePdfLink("inv-1", "cn-1", Language.FR);

    assertEquals(ORG + "&language=fr", sent(CN1).query);
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(link), "$");
  }

  @Test
  void aLinkWithoutAUrlIsRefused() {
    String[] bodies = {"{\"download_url\":\"\"}", "{}"};
    for (int i = 0; i < bodies.length; i++) {
      String id = "inv-empty-" + i;
      String base = "/api/v1/billing/invoice/" + id;
      server.route(base + "/pdf", 200, "text/plain", bodies[i]);
      server.route(base + "/credit-note/cn-1/pdf", 200, "text/plain", bodies[i]);
      UBIKException e = assertThrows(UBIKException.class, () -> client.invoices().getPdfLink(id, Language.FR), bodies[i]);
      assertEquals("The response has no download_url", e.getMessage());
      e = assertThrows(
          UBIKException.class, () -> client.invoices().getCreditNotePdfLink(id, "cn-1", Language.FR), bodies[i]);
      assertEquals("The response has no download_url", e.getMessage());
    }
  }

  @Test
  void aPdfNotReadyIsA409WithTheAPIsText() {
    String body = text("GET", PDF_PATH, "409");
    server.route(PDF1, 409, "text/plain", body);
    server.route(CN1, 409, "text/plain", body);
    List<Runnable> calls =
        List.of(
            () -> client.invoices().getPdfLink("inv-1", Language.FR),
            () -> client.invoices().downloadPdf("inv-1", Language.FR, new ByteArrayOutputStream()),
            () -> client.invoices().getCreditNotePdfLink("inv-1", "cn-1", Language.FR),
            () -> client.invoices().downloadCreditNotePdf("inv-1", "cn-1", Language.FR, new ByteArrayOutputStream()));
    for (Runnable call : calls) {
      UBIKException e = assertThrows(UBIKException.class, call::run);
      assertEquals(409, e.getStatusCode());
      assertEquals("HTTP 409: " + body, e.getMessage());
    }
    Path file = dir.resolve("invoice.pdf");
    assertThrows(UBIKException.class, () -> client.invoices().downloadPdf("inv-1", Language.FR, file));
    assertThrows(UBIKException.class, () -> client.invoices().downloadCreditNotePdf("inv-1", "cn-1", Language.FR, file));
    assertFalse(Files.exists(file), "no file is created when there is no link");
  }

  @Test
  void aPdfNotFoundIsANotFoundException() {
    server.route(PDF1, 404, "text/plain", "");
    server.route(CN1, 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.invoices().getPdfLink("inv-1", Language.EN));
    assertThrows(NotFoundException.class, () -> client.invoices().downloadPdf("inv-1", Language.EN, dir.resolve("p.pdf")));
    assertThrows(NotFoundException.class, () -> client.invoices().getCreditNotePdfLink("inv-1", "cn-1", Language.EN));
    assertThrows(
        NotFoundException.class,
        () -> client.invoices().downloadCreditNotePdf("inv-1", "cn-1", Language.EN, new ByteArrayOutputStream()));
    assertFalse(Files.exists(dir.resolve("p.pdf")));
  }

  @Test
  void aServerErrorOnAPdfKeepsItsStatus() {
    server.route(PDF1, 500, "text/plain", "");
    server.route(CN1, 500, "text/plain", "");
    assertEquals(500, assertThrows(UBIKException.class, () -> client.invoices().getPdfLink("inv-1", Language.FR)).getStatusCode());
    assertEquals(
        500,
        assertThrows(UBIKException.class, () -> client.invoices().getCreditNotePdfLink("inv-1", "cn-1", Language.FR))
            .getStatusCode());
  }

  @Test
  void anExistingFileIsLeftAsItWasWhenThereIsNoLink() throws Exception {
    server.route(PDF1, 409, "text/plain", "not ready");
    server.route(CN1, 409, "text/plain", "not ready");
    Path file = dir.resolve("invoice.pdf");
    byte[] before = "an earlier copy".getBytes(StandardCharsets.US_ASCII);
    Files.write(file, before);
    assertThrows(UBIKException.class, () -> client.invoices().downloadPdf("inv-1", Language.FR, file));
    assertArrayEquals(before, Files.readAllBytes(file), "the link is asked for before the file is opened");
    assertThrows(UBIKException.class, () -> client.invoices().downloadCreditNotePdf("inv-1", "cn-1", Language.FR, file));
    assertArrayEquals(before, Files.readAllBytes(file), "the link is asked for before the file is opened");
  }

  @Test
  void downloadsThePdfToAFileWithoutTheToken() throws Exception {
    server.route(PDF1, 200, "text/plain", link(PDF_PATH));
    Path file = dir.resolve("invoice.pdf");
    client.invoices().downloadPdf("inv-1", Language.FR, file);
    assertArrayEquals(PDF, Files.readAllBytes(file));
    assertEquals(ORG + "&language=fr", server.requests(PDF1).get(0).query);
    assertNull(server.requests(STORAGE).get(0).authorization, "no UBIK token to storage");
  }

  @Test
  void downloadsTheCreditNotePdfToAFileWithoutTheToken() throws Exception {
    server.route(CN1, 200, "text/plain", link(CN));
    Path file = dir.resolve("credit-note.pdf");
    client.invoices().downloadCreditNotePdf("inv-1", "cn-1", Language.EN, file);
    assertArrayEquals(PDF, Files.readAllBytes(file));
    assertEquals(ORG + "&language=en", server.requests(CN1).get(0).query);
    assertNull(server.requests(STORAGE).get(0).authorization, "no UBIK token to storage");
  }

  @Test
  void downloadsToAStreamAskingForANewLinkEachTime() {
    server.route(PDF1, 200, "text/plain", link(PDF_PATH));
    server.route(CN1, 200, "text/plain", link(CN));
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    client.invoices().downloadPdf("inv-1", Language.FR, out);
    assertArrayEquals(PDF, out.toByteArray());
    client.invoices().downloadPdf("inv-1", Language.FR, new ByteArrayOutputStream());
    assertEquals(2, server.requests(PDF1).size());
    ByteArrayOutputStream note = new ByteArrayOutputStream();
    client.invoices().downloadCreditNotePdf("inv-1", "cn-1", Language.FR, note);
    client.invoices().downloadCreditNotePdf("inv-1", "cn-1", Language.FR, new ByteArrayOutputStream());
    assertArrayEquals(PDF, note.toByteArray());
    assertEquals(2, server.requests(CN1).size());
    for (StubServer.Request request : server.requests(STORAGE)) {
      assertNull(request.authorization, "no UBIK token to storage");
    }
  }

  @Test
  void aLinkTheClientCantUseLeavesNoFile() throws Exception {
    server.route(PDF1, 200, "text/plain", "{\"download_url\":\"not a url\"}");
    server.route(CN1, 200, "text/plain", "{\"download_url\":\"not a url\"}");
    Path file = dir.resolve("invoice.pdf");
    assertThrows(RuntimeException.class, () -> client.invoices().downloadPdf("inv-1", Language.FR, file));
    assertFalse(Files.exists(file));
    assertThrows(RuntimeException.class, () -> client.invoices().downloadCreditNotePdf("inv-1", "cn-1", Language.FR, file));
    assertFalse(Files.exists(file));
  }

  @Test
  void aStorageRefusalLeavesNoFile() throws Exception {
    StubServer storage = new StubServer();
    try {
      storage.route(STORAGE, 403, "application/xml", "<Error>SignatureDoesNotMatch</Error>");
      String url = "{\"download_url\":\"" + storage.host() + STORAGE + "?X-Goog-Signature=x\"}";
      server.route(PDF1, 200, "text/plain", url);
      server.route(CN1, 200, "text/plain", url);
      Path file = dir.resolve("invoice.pdf");
      UBIKException e = assertThrows(UBIKException.class, () -> client.invoices().downloadPdf("inv-1", Language.FR, file));
      assertEquals(403, e.getStatusCode());
      assertFalse(Files.exists(file));
      e = assertThrows(
          UBIKException.class, () -> client.invoices().downloadCreditNotePdf("inv-1", "cn-1", Language.FR, file));
      assertEquals(403, e.getStatusCode());
      assertFalse(Files.exists(file));
    } finally {
      storage.close();
    }
  }

  // current period

  @Test
  void theCurrentPeriodFollowsTheContractWithItsTimezone() {
    String example = example("GET", PERIOD, "200");
    server.route(PERIOD, 200, "text/plain", example);

    CurrentPeriod period = client.invoices().getCurrentPeriod("America/Toronto");

    assertEquals(ORG + "&timezone=America%2FToronto", sent(PERIOD).query);
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(period), "$");
    assertEquals(PeriodDayKind.ACTUAL, period.getDays().get(0).getKind());
    List<PeriodDayKind> kinds = new ArrayList<>();
    for (int i = 0; i < period.getDays().size(); i++) {
      PeriodDayKind kind = period.getDays().get(i).getKind();
      if (!kinds.contains(kind)) {
        kinds.add(kind);
      }
    }
    assertEquals(List.of(PeriodDayKind.ACTUAL, PeriodDayKind.TODAY, PeriodDayKind.FORECAST), kinds);
    assertFalse(period.getChanges().isEmpty());
    assertFalse(period.getChanges().get(0).getChange() == Change.UNRECOGNIZED);
    assertFalse(period.getChanges().get(0).getSubjectType() == SubjectType.UNRECOGNIZED);
    assertEquals("page", period.getFax().getUnit());
  }

  @Test
  void anEmptyTimezoneIsRefusedBeforeSending() {
    assertThrows(IllegalArgumentException.class, () -> client.invoices().getCurrentPeriod(""));
    assertThrows(NullPointerException.class, () -> client.invoices().getCurrentPeriod(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void anUnknownTimezoneIsTheAPIs400() {
    String body = text("GET", PERIOD, "400");
    server.route(PERIOD, 400, "text/plain", body);
    UBIKException e = assertThrows(UBIKException.class, () -> client.invoices().getCurrentPeriod("Mars/Olympus"));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: " + body, e.getMessage());
    assertEquals(ORG + "&timezone=Mars%2FOlympus", server.requests(PERIOD).get(0).query, "sent as given");
  }

  @Test
  void aPeriodThatCantBePricedIsA422() {
    server.route(PERIOD, 422, "text/plain", "billing address outside Canada");
    UBIKException e = assertThrows(UBIKException.class, () -> client.invoices().getCurrentPeriod("America/Montreal"));
    assertEquals(422, e.getStatusCode());
    assertEquals("HTTP 422: billing address outside Canada", e.getMessage());
  }

  // schedule

  @Test
  void theScheduleFollowsTheContract() {
    String example = example("GET", SCHEDULE, "200");
    server.route(SCHEDULE, 200, "text/plain", example);

    BillingSchedule schedule = client.invoices().getBillingSchedule();

    assertEquals(ORG, sent(SCHEDULE).query);
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(schedule), "$");
    assertEquals(30, schedule.getBillingPeriodDays());
    assertEquals(schedule.getCurrentPeriodEndTimestampMilli(), schedule.getNextInvoiceTimestampMilli());
  }

  // cost history

  @Test
  void theCostHistoryFollowsTheContractWithoutAnOffset() {
    String example = example("GET", HISTORY, "200");
    server.route(HISTORY, 200, "text/plain", example);

    CostHistoryResponse history = client.invoices().getCostHistory();

    assertEquals(ORG, sent(HISTORY).query, "no offset sent");
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(history), "$");
    assertEquals(CostPeriodKind.INVOICED, history.getPeriods().get(0).getKind());
    assertEquals(10080, history.getPeriods().get(0).getTotalCents());
  }

  @Test
  void theCostHistorySendsItsOffsetZeroIncluded() {
    server.route(HISTORY, 200, "text/plain", example("GET", HISTORY, "200"));
    client.invoices().getCostHistory(12);
    client.invoices().getCostHistory(0);
    List<StubServer.Request> sent = server.requests(HISTORY);
    for (StubServer.Request request : sent) {
      FILE.assertValidRequest("GET", request.path, request.query, null, null);
    }
    assertEquals(ORG + "&offset=12", sent.get(0).query);
    assertEquals(ORG + "&offset=0", sent.get(1).query);
  }

  @Test
  void aNegativeOffsetIsRefusedBeforeSending() {
    assertThrows(IllegalArgumentException.class, () -> client.invoices().getCostHistory(-1));
    assertEquals(0, server.requests().size());
  }

  // rate

  @Test
  void theRateFollowsTheContract() {
    String example = example("GET", RATE, "200");
    String path = "/api/v1/billing/rate/CALL_RECORDING";
    server.route(path, 200, "text/plain", example);

    Rate rate = client.invoices().getRate("CALL_RECORDING");

    assertEquals(ORG, sent(path).query);
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(rate), "$");
    assertEquals(500, rate.getRecurring().get(0).getAmountCents());
    assertTrue(rate.getRecurring().get(0).getSuspendable());
    assertTrue(rate.getPerUnit().isEmpty());
    assertTrue(rate.getMetered().isEmpty());
  }

  @Test
  void theOtherRateKindsReadBack() {
    String path = "/api/v1/billing/rate/FAX";
    server.route(
        path, 200, "text/plain",
        "{\"version\":11,\"currency\":\"CAD\",\"billing_period_days\":30,\"recurring\":[],"
            + "\"per_unit\":[{\"code\":\"TRUNK\",\"amount_cents\":1500,\"min_quantity\":2,\"unit\":\"channel\",\"suspendable\":false}],"
            + "\"metered\":[{\"code\":\"FAX\",\"recurring_amount_cents\":1000,\"included_quantity\":100,"
            + "\"overage_amount_cents\":5,\"unit\":\"page\",\"suspendable\":true}]}");
    Rate rate = client.invoices().getRate("FAX");
    assertEquals(2, rate.getPerUnit().get(0).getMinQuantity());
    assertEquals("channel", rate.getPerUnit().get(0).getUnit());
    assertEquals(100, rate.getMetered().get(0).getIncludedQuantity());
    assertEquals(5, rate.getMetered().get(0).getOverageAmountCents());
    assertEquals(1000, rate.getMetered().get(0).getRecurringAmountCents());
  }

  @Test
  void anUnknownRateIsANotFoundException() {
    server.route("/api/v1/billing/rate/user", 404, "text/plain", "");
    assertThrows(NotFoundException.class, () -> client.invoices().getRate("user"));
  }
}
