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

package io.ubik.examples;

import io.ubik.NotFoundException;
import io.ubik.Subscription;
import io.ubik.SubscriptionListener;
import io.ubik.UBIK;
import io.ubik.contact.AddContactRequest;
import io.ubik.contact.ChangeNotice;
import io.ubik.contact.Contact;
import io.ubik.contact.ListContactResponse;
import io.ubik.contact.PhoneNumber;
import io.ubik.contact.UpdateContactRequest;

/** The organization's contacts, for the reference pages. */
public final class ContactExamples {

  private ContactExamples() {}

  public static ListContactResponse search(UBIK client) {
    // [START contact-search]
    // By name, company or number: the first matches. To go through every contact, use list().
    ListContactResponse found = client.contacts().search("Tremblay");
    for (Contact contact : found.getData()) {
      System.out.println(contact.getFullname() + " " + contact.getCompanyName());
    }
    // [END contact-search]
    return found;
  }

  public static void list(UBIK client) {
    // [START contact-list]
    // Every contact, oldest first; the pages are fetched as you go.
    for (Contact contact : client.contacts().list().iterateAll()) {
      System.out.println(contact.getFullname() + " " + contact.getPhoneNumberList().get(0).getPhoneNumberE164());
    }
    // [END contact-list]
  }

  public static Contact get(UBIK client, String contactId) {
    // [START contact-get]
    Contact contact = client.contacts().get(contactId);
    System.out.println(contact.getFullname() + ": " + contact.getPhoneNumberList().size() + " numbers");
    // [END contact-get]
    return contact;
  }

  public static Contact add(UBIK client) {
    // [START contact-add]
    // Every member of the organization sees it: 1 to 10 numbers in E.164 format.
    Contact contact = client.contacts().add(
        AddContactRequest.newBuilder("Marie Tremblay", PhoneNumber.of("+15145550142", "Cell"))
            .setCompanyName("Tremblay inc.")
            .build());
    String contactId = contact.getId();
    // [END contact-add]
    System.out.println(contactId);
    return contact;
  }

  public static Contact update(UBIK client, String contactId) {
    // [START contact-update]
    // Only what is set changes: a new number list replaces every number.
    Contact contact = client.contacts().update(contactId, UpdateContactRequest.newBuilder()
        .setPhoneNumbers(PhoneNumber.of("+15145550142", "Cell"), PhoneNumber.of("+14505550187", "Office"))
        .build());
    // [END contact-update]
    return contact;
  }

  public static Subscription subscribe(UBIK client) {
    // [START contact-subscribe]
    // A notice names the contact that changed: read it again. Close the subscription when done.
    Subscription subscription = client.contacts().subscribe(new SubscriptionListener<ChangeNotice>() {
      @Override
      public void onUpdate(ChangeNotice notice) {
        try {
          Contact changed = client.contacts().get(notice.getId());
          System.out.println("changed: " + changed.getFullname());
        } catch (NotFoundException removed) {
          System.out.println("removed: " + notice.getId());
        }
      }

      @Override
      public void onReconnect() {
        // Notices may have been lost while it was down: read the list again.
      }
    });
    // [END contact-subscribe]
    return subscription;
  }

  public static void remove(UBIK client, String contactId) {
    // [START contact-remove]
    client.contacts().remove(contactId); // can't be undone
    // [END contact-remove]
  }
}
