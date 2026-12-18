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
package io.ubik.billingcontact;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.Transport;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Your organization's billing contacts: the email addresses that receive its billing emails
 * (invoices, receipts, payment reminders), each with the language those emails are written in. Get
 * it with {@code client.billingContacts()}.
 *
 * <p>Reading needs the right "Billing: Read"; replacing needs "Billing: Read / Write". A key
 * without it is refused when the client gets its access token, before the call: a {@link
 * UBIKException} with status 400 whose message names {@code invalid_scope}.
 */
public final class BillingContacts {

  private final Transport transport;

  /** Internal: get this service with {@code client.billingContacts()}. */
  public BillingContacts(Transport transport) {
    this.transport = transport;
  }

  /**
   * The billing contacts, in their saved order, and who made the last change and when. A list
   * never set is empty, with source UNSPECIFIED.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public ContactResponse get() {
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("GET", path(orgId), "billing:" + orgId + ":r"))
        .check()
        .parse(ContactResponse.class);
  }

  /**
   * Replaces the WHOLE list of billing contacts: a contact you don't send is removed. The next
   * billing emails go to the new list. The change is recorded in your organization's activity log,
   * and its administrators receive an email when the list changes.
   *
   * <p>UBIK saves each email trimmed and in lowercase, skips an empty email, and keeps an email
   * sent twice once, with its first language. Then the list must hold 1 to 10 different emails,
   * each a valid address: UBIK checks it, since only it can count them.
   *
   * @return the list as saved, in the order sent
   * @throws UBIKException with status 400 when the list is refused (no contact, more than 10
   *     different emails, an invalid or too long email): its message names the problem, and nothing
   *     is saved; for any other refusal or a network error
   */
  public ContactResponse replace(Contact contact, Contact... moreContacts) {
    List<Contact> contacts = new ArrayList<>();
    contacts.add(Objects.requireNonNull(contact, "contact"));
    for (Contact more : Objects.requireNonNull(moreContacts, "moreContacts")) {
      contacts.add(Objects.requireNonNull(more, "contact"));
    }
    return put(contacts);
  }

  /**
   * {@link #replace(Contact, Contact...)} with a list.
   *
   * @throws IllegalArgumentException before sending, when the list is empty
   */
  public ContactResponse replace(List<Contact> contacts) {
    Objects.requireNonNull(contacts, "contacts");
    if (contacts.isEmpty()) {
      throw new IllegalArgumentException("contacts must hold at least 1 contact");
    }
    for (Contact contact : contacts) {
      Objects.requireNonNull(contact, "contact");
    }
    return put(contacts);
  }

  private ContactResponse put(List<Contact> contacts) {
    JsonArray list = new JsonArray();
    for (Contact contact : contacts) {
      list.add(contact.toJson());
    }
    JsonObject body = new JsonObject();
    body.add("contact_list", list);
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("PUT", path(orgId), "billing:" + orgId + ":rw").json(body.toString()))
        .check()
        .parse(ContactResponse.class);
  }

  private static String path(String orgId) {
    return "/api/v1/billing/notification/contact/" + ApiRequest.segment(orgId, "orgId");
  }
}
