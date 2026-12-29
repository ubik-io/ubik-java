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

package io.ubik.contact;

import com.google.gson.annotations.SerializedName;
import io.ubik.Subscription;
import io.ubik.SubscriptionListener;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Json;
import io.ubik.internal.ReconnectingSubscription;
import io.ubik.internal.Text;
import io.ubik.internal.Transport;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Your organization's contacts, which every member sees. Get it with {@code client.contacts()}.
 *
 * <p>Reading and following need no right: every API key can. Adding, updating and removing need
 * the right "Organization contacts: Read / Write". A key without it is refused when the client
 * gets its access token, before the call: a {@link UBIKException} with status 400 whose message
 * names {@code invalid_scope}.
 */
public final class Contacts {

  private static final String SUBSCRIBE_PATH = "/api/v1/contact/list/subscribe";

  private final Transport transport;

  /** Internal: get this service with {@code client.contacts()}. */
  public Contacts(Transport transport) {
    this.transport = transport;
  }

  private static String readScope(String orgId) {
    return "login:" + orgId + ":rw";
  }

  private static String writeScope(String orgId) {
    return "login:" + orgId + ":rw contact:" + orgId + ":rw";
  }

  /**
   * Searches the contacts by name, company or phone number, as typed in a search box: the first
   * matches, and how many match in all. To go through every contact, use {@link #list()}.
   *
   * @param q the text to search for; the API removes control characters, then spaces at both ends
   * @throws IllegalArgumentException before sending, when nothing is left of q once they are removed
   * @throws UBIKException for any refusal or a network error
   */
  public ListContactResponse search(String q) {
    Objects.requireNonNull(q, "q");
    if (Text.isEmptyNormalized(q)) {
      throw new IllegalArgumentException("q can't be empty");
    }
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/contact/search", readScope(orgId))
                .query("org_id", orgId)
                .query("q", q))
        .check()
        .parse(ListContactResponse.class);
  }

  /**
   * The first page of the contacts, by creation time from the oldest, 100 per page. Use
   * {@link ContactPage#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public ContactPage list() {
    return list(ListContactRequest.newBuilder().build());
  }

  /**
   * The first page of the contacts the request selects, in its order. Use
   * {@link ContactPage#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public ContactPage list(ListContactRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * One contact.
   *
   * @throws io.ubik.NotFoundException when the contact doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error
   */
  public Contact get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("GET", contactPath(id), readScope(orgId)).query("org_id", orgId))
        .check()
        .parse(Contact.class);
  }

  /**
   * Adds a contact every member of the organization sees.
   *
   * @return the contact, as added
   * @throws UBIKException with status 400 and the reason for a value the API refuses; for any
   *     other refusal or a network error
   */
  public Contact add(AddContactRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("POST", "/api/v1/contact", writeScope(orgId)).json(request.toJson(orgId)))
        .check()
        .parse(Contact.class);
  }

  /**
   * Changes the fields the request sets; the others stay as they are. A new phone number list
   * replaces every number. An update that changes nothing returns the contact.
   *
   * @return the contact, as updated
   * @throws io.ubik.NotFoundException when the contact doesn't exist in this organization
   * @throws UBIKException with status 400 and the reason for a value the API refuses; for any
   *     other refusal or a network error
   */
  public Contact update(String id, UpdateContactRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("PATCH", contactPath(id), writeScope(orgId)).json(request.toJson(orgId)))
        .check()
        .parse(Contact.class);
  }

  /**
   * Removes a contact. It can't be undone. It leaves every contact view that held it.
   *
   * @throws io.ubik.NotFoundException when the contact doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error
   */
  public void remove(String id) {
    String orgId = transport.getOrgId();
    transport
        .send(ApiRequest.of("DELETE", contactPath(id), writeScope(orgId)).query("org_id", orgId))
        .check();
  }

  /**
   * Follows the organization's contacts: {@link SubscriptionListener#onUpdate} gets a
   * {@link ChangeNotice} each time one is added, changed or removed. A notice holds the contact's
   * id, never the contact: read it again with {@link #get}, where a
   * {@link io.ubik.NotFoundException} means it was removed.
   *
   * <p>The subscription reconnects on its own until you close it. The server renews the websocket
   * every 10 minutes: the next one opens before the old one closes, so the same notice can come
   * twice. {@link SubscriptionListener#onReconnect} is called when notices may have been lost
   * (the websocket dropped): read what you show again.
   *
   * @return once the websocket is open
   * @throws io.ubik.PermissionDeniedException when the token isn't a member of the organization
   * @throws io.ubik.ConnectionException when no opening got an answer, three times
   * @throws UBIKException for any other refusal
   */
  public Subscription subscribe(SubscriptionListener<ChangeNotice> listener) {
    return subscribe(listener, Collections.emptyMap());
  }

  /**
   * Follows the organization's contacts as {@link #subscribe(SubscriptionListener)}, and gets the
   * list's change number at each opening of the websocket ({@link ContactListener#onSeq}), so an
   * app that keeps a copy of the contacts reads them only when they changed.
   *
   * @return once the websocket is open
   * @throws io.ubik.PermissionDeniedException when the token isn't a member of the organization
   * @throws io.ubik.ConnectionException when no opening got an answer, three times
   * @throws UBIKException for any other refusal
   */
  public Subscription subscribe(ContactListener listener) {
    return subscribe(
        listener,
        Collections.singletonMap(
            "SEQ",
            data -> {
              SeqList seqList = Json.GSON.fromJson(data, SeqList.class);
              listener.onSeq(Collections.unmodifiableList(seqList.seqList));
            }));
  }

  /** A SEQ message's data. */
  private static final class SeqList {
    @SerializedName("seq_list")
    private List<ListSeq> seqList;
  }

  private Subscription subscribe(
      SubscriptionListener<ChangeNotice> listener, Map<String, Consumer<String>> onMessage) {
    Objects.requireNonNull(listener, "listener");
    String orgId = transport.getOrgId();
    return ReconnectingSubscription.subscribe(
        transport,
        ApiRequest.of("GET", SUBSCRIBE_PATH, readScope(orgId)).query("org_id", orgId),
        SUBSCRIBE_PATH,
        ChangeNotice.class,
        listener,
        onMessage);
  }

  private static String contactPath(String id) {
    return "/api/v1/contact/" + ApiRequest.segment(id, "id");
  }

  private ContactPage listPage(ListContactRequest request, int page) {
    String orgId = transport.getOrgId();
    ListContactWithSeqResponse body =
        transport
            .send(ApiRequest.of("POST", "/api/v1/contact/list", readScope(orgId)).json(request.toJson(orgId, page)))
            .check()
            .parse(ListContactWithSeqResponse.class);
    return new ContactPageImpl(
        new PageImpl<>(
            body.data, body.total, page, request.getNbPerPage(), next -> listPage(request, next)),
        body.seq);
  }
}
