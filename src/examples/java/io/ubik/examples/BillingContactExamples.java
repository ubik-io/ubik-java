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

import io.ubik.UBIK;
import io.ubik.billingcontact.Contact;
import io.ubik.billingcontact.ContactResponse;
import io.ubik.billingcontact.Language;

/** Who receives the billing emails, for the reference pages. */
public final class BillingContactExamples {

  private BillingContactExamples() {}

  public static ContactResponse get(UBIK client) {
    // [START billing-contact-get]
    // Who receives the billing emails (invoices, receipts, payment reminders), and in which language.
    ContactResponse contacts = client.billingContacts().get();
    for (Contact contact : contacts.getContactList()) {
      System.out.println(contact.getEmail() + " " + contact.getLanguage());
    }
    // [END billing-contact-get]
    return contacts;
  }

  public static ContactResponse replace(UBIK client) {
    // [START billing-contact-replace]
    // Replaces the WHOLE list: a contact you don't send is removed. 1 to 10 different emails.
    ContactResponse saved = client.billingContacts().replace(
        Contact.of("accounting@example.com", Language.EN),
        Contact.of("comptabilite@example.com", Language.FR));
    // [END billing-contact-replace]
    return saved;
  }
}
