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

import com.google.gson.JsonParser;
import io.ubik.cdr.OutboundResourceRef;
import io.ubik.cdr.OutboundResourceType;
import io.ubik.cdr.OutboundTotalsRequest;
import io.ubik.cdr.OutboundTotalsResourceType;
import io.ubik.cdr.OutboundTotalsResponse;
import io.ubik.cdr.TotalsRequest;
import io.ubik.cdr.TotalsResourceType;
import io.ubik.cdr.TotalsResponse;
import io.ubik.internal.Json;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.cdrs().getTotals() and getOutboundTotals() against the public CDR
 * OpenAPI file: each request body follows it (the period, then the resource),
 * each example reads back without losing a value, the builders refuse what
 * the API refuses, and a refusal keeps the API's message.
 */
class TotalsTest {

  private static final String TOTALS = "/api/v1/cdr/totals";
  private static final String OUTBOUND = "/api/v1/cdr/outbound/totals";
  private static final long START = 1790827200000L;
  private static final long END = 1790913600000L;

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

  private static String period() {
    return "{\"field_name\":\"start_timestamp_milli\",\"operator\":\">=\",\"values\":[\""
        + START
        + "\"]},{\"field_name\":\"start_timestamp_milli\",\"operator\":\"<\",\"values\":[\""
        + END
        + "\"]}";
  }

  @Test
  void totalsOfTheWholeOrganizationSendThePeriodOnly() {
    String example = PublicOpenAPI.CDR.postResponseExample(TOTALS, "200", null);
    server.route(TOTALS, 200, "application/json", example);

    TotalsResponse totals = client.cdrs().getTotals(TotalsRequest.newBuilder(START, END).build());

    StubServer.Request request = server.requests(TOTALS).get(0);
    PublicOpenAPI.CDR.assertValidRequest(
        "POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\","
                + "\"list_query\":{\"filter\":{\"operation_list\":[" + period() + "]}}}"),
        JsonParser.parseString(request.body));
    assertEquals(
        "login:" + TestKeys.ORG_ID + ":rw cdr:" + TestKeys.ORG_ID + ":r",
        CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).body, "scope"));
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(totals), "$");
    assertEquals(
        totals.getWaitBandListMilli().size(),
        totals.getTotalList().get(0).getWaitCountList().size());
  }

  @Test
  void totalsOfOneResourceAddItsTypeAndId() {
    server.route(
        TOTALS, 200, "application/json", PublicOpenAPI.CDR.postResponseExample(TOTALS, "200", null));

    for (TotalsResourceType type : TotalsResourceType.values()) {
      client.cdrs().getTotals(
          TotalsRequest.newBuilder(START, END)
              .setResourceType(type)
              .setResourceId("res-1")
              .build());
    }

    for (int i = 0; i < TotalsResourceType.values().length; i++) {
      StubServer.Request request = server.requests(TOTALS).get(i);
      PublicOpenAPI.CDR.assertValidRequest(
          "POST", request.path, null, request.contentType, request.body);
      assertEquals(
          JsonParser.parseString(
              "{\"org_id\":\"" + TestKeys.ORG_ID + "\","
                  + "\"resource_type\":\"" + TotalsResourceType.values()[i].getValue() + "\","
                  + "\"list_query\":{\"filter\":{\"operation_list\":[" + period() + ","
                  + "{\"field_name\":\"resource_id\",\"operator\":\"=\",\"values\":[\"res-1\"]}"
                  + "]}}}"),
          JsonParser.parseString(request.body));
    }
  }

  @Test
  void outboundTotalsFollowTheContractAndKeepEveryValue() {
    String example = PublicOpenAPI.CDR.postResponseExample(OUTBOUND, "200", null);
    server.route(OUTBOUND, 200, "application/json", example);

    OutboundTotalsResponse totals =
        client.cdrs().getOutboundTotals(OutboundTotalsRequest.newBuilder(START, END).build());

    StubServer.Request request = server.requests(OUTBOUND).get(0);
    PublicOpenAPI.CDR.assertValidRequest(
        "POST", request.path, null, request.contentType, request.body);
    assertEquals(
        JsonParser.parseString(
            "{\"org_id\":\"" + TestKeys.ORG_ID + "\","
                + "\"list_query\":{\"filter\":{\"operation_list\":[" + period() + "]}}}"),
        JsonParser.parseString(request.body));
    assertEquals(
        "login:" + TestKeys.ORG_ID + ":rw cdr:" + TestKeys.ORG_ID + ":r",
        CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).body, "scope"));
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(totals), "$");

    OutboundResourceRef user = totals.getUserTotalList().get(0).getResource();
    assertEquals(OutboundResourceType.USER, user.getResourceType());
    assertEquals(user.getResourceId(), user.getUser().getId());
    assertNull(user.getPhone());
    OutboundResourceRef phone = totals.getPhoneTotalList().get(0).getResource();
    assertEquals(OutboundResourceType.PHONE, phone.getResourceType());
    assertNull(phone.getUser());
  }

  @Test
  void outboundTotalsOfOneResourceAddItsTypeAndId() {
    server.route(
        OUTBOUND,
        200,
        "application/json",
        PublicOpenAPI.CDR.postResponseExample(OUTBOUND, "200", null));

    for (OutboundTotalsResourceType type : OutboundTotalsResourceType.values()) {
      client.cdrs().getOutboundTotals(
          OutboundTotalsRequest.newBuilder(START, END)
              .setResourceType(type)
              .setResourceId("res-1")
              .build());
    }

    for (int i = 0; i < OutboundTotalsResourceType.values().length; i++) {
      StubServer.Request request = server.requests(OUTBOUND).get(i);
      PublicOpenAPI.CDR.assertValidRequest(
          "POST", request.path, null, request.contentType, request.body);
      assertEquals(
          JsonParser.parseString(
              "{\"org_id\":\"" + TestKeys.ORG_ID + "\","
                  + "\"resource_type\":\""
                  + OutboundTotalsResourceType.values()[i].getValue() + "\","
                  + "\"list_query\":{\"filter\":{\"operation_list\":[" + period() + ","
                  + "{\"field_name\":\"resource_id\",\"operator\":\"=\",\"values\":[\"res-1\"]}"
                  + "]}}}"),
          JsonParser.parseString(request.body));
    }
  }

  @Test
  void aDeletedResourceHasNeitherUserNorPhone() {
    com.google.gson.JsonObject example =
        JsonParser.parseString(PublicOpenAPI.CDR.postResponseExample(OUTBOUND, "200", null))
            .getAsJsonObject();
    com.google.gson.JsonObject ref =
        example.getAsJsonArray("user_total_list").get(0).getAsJsonObject()
            .getAsJsonObject("resource");
    ref.addProperty("deleted", true);
    ref.add("user", null);
    ref.addProperty("resource_type", "TEAM");
    server.route(OUTBOUND, 200, "application/json", example.toString());

    OutboundResourceRef read =
        client.cdrs().getOutboundTotals(OutboundTotalsRequest.newBuilder(START, END).build())
            .getUserTotalList().get(0).getResource();

    assertEquals(true, read.getDeleted());
    assertNull(read.getUser());
    assertEquals(OutboundResourceType.UNRECOGNIZED, read.getResourceType());
    assertEquals("TEAM", read.getResourceTypeValue());
  }

  @Test
  void aTypeAndAnIdGoTogether() {
    assertThrows(
        IllegalStateException.class,
        () -> TotalsRequest.newBuilder(START, END).setResourceType(TotalsResourceType.USER).build());
    assertThrows(
        IllegalStateException.class,
        () -> TotalsRequest.newBuilder(START, END).setResourceId("res-1").build());
    assertThrows(
        IllegalStateException.class,
        () ->
            OutboundTotalsRequest.newBuilder(START, END)
                .setResourceType(OutboundTotalsResourceType.PHONE)
                .build());
    assertThrows(
        IllegalStateException.class,
        () -> OutboundTotalsRequest.newBuilder(START, END).setResourceId("res-1").build());
  }

  @Test
  void anEmptyOrNullValueIsRefused() {
    assertThrows(
        IllegalArgumentException.class,
        () -> TotalsRequest.newBuilder(START, END).setResourceId(""));
    assertThrows(
        IllegalArgumentException.class,
        () -> OutboundTotalsRequest.newBuilder(START, END).setResourceId(""));
    assertThrows(
        NullPointerException.class, () -> TotalsRequest.newBuilder(START, END).setResourceId(null));
    assertThrows(
        NullPointerException.class,
        () -> TotalsRequest.newBuilder(START, END).setResourceType(null));
    assertThrows(
        NullPointerException.class,
        () -> OutboundTotalsRequest.newBuilder(START, END).setResourceType(null));
    assertThrows(NullPointerException.class, () -> client.cdrs().getTotals(null));
    assertThrows(NullPointerException.class, () -> client.cdrs().getOutboundTotals(null));
    assertEquals(0, server.requests().size());
  }

  @Test
  void theBuilderKeepsWhatItWasGiven() {
    TotalsRequest request =
        TotalsRequest.newBuilder(START, END)
            .setResourceType(TotalsResourceType.PHONE_NUMBER)
            .setResourceId("res-1")
            .build();
    assertEquals(START, request.getPeriodStartMilli());
    assertEquals(END, request.getPeriodEndMilli());
    assertEquals(TotalsResourceType.PHONE_NUMBER, request.getResourceType());
    assertEquals("res-1", request.getResourceId());
    TotalsRequest all = TotalsRequest.newBuilder(START, END).build();
    assertNull(all.getResourceType());
    assertNull(all.getResourceId());
  }

  @Test
  void aForbiddenTotalsIsAPermissionDeniedException() {
    server.route(TOTALS, 403, "text/plain", "forbidden");
    assertThrows(
        PermissionDeniedException.class,
        () -> client.cdrs().getTotals(TotalsRequest.newBuilder(START, END).build()));
  }

  @Test
  void aRefusalKeepsTheApiMessage() {
    server.route(TOTALS, 400, "text/plain", "the start_timestamp_milli window may span at most 366 days");
    UBIKException e =
        assertThrows(
            UBIKException.class,
            () -> client.cdrs().getTotals(TotalsRequest.newBuilder(START, END).build()));
    assertEquals(400, e.getStatusCode());
    assertEquals("HTTP 400: the start_timestamp_milli window may span at most 366 days", e.getMessage());
    assertEquals(server.requests(TOTALS).get(0).requestId, e.getRequestId());

    server.route(OUTBOUND, 403, "text/plain", "forbidden");
    assertThrows(
        PermissionDeniedException.class,
        () ->
            client.cdrs().getOutboundTotals(OutboundTotalsRequest.newBuilder(START, END).build()));
  }
}
