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

import io.ubik.audio.AudioFiles;
import io.ubik.billingaccount.BillingAccount;
import io.ubik.billingcontact.BillingContacts;
import io.ubik.callconversation.CallConversations;
import io.ubik.cdr.Cdrs;
import io.ubik.cdr.Recordings;
import io.ubik.contact.Contacts;
import io.ubik.extension.Extensions;
import io.ubik.fax.Faxes;
import io.ubik.invoice.Invoices;
import io.ubik.ivr.Ivr;
import io.ubik.loginaccount.Groups;
import io.ubik.loginaccount.LoginAccounts;
import io.ubik.moh.Moh;
import io.ubik.internal.TokenSource;
import io.ubik.internal.Transport;
import io.ubik.org.BillingIdentities;
import io.ubik.org.Org;
import io.ubik.payment.Payments;
import io.ubik.phone.Phones;
import io.ubik.phonenumber.PhoneNumbers;
import io.ubik.storage.FileStorage;
import io.ubik.user.Users;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;

/**
 * A UBIK API client. Create it with {@link UBIKOptions#getService()}.
 *
 * <p>The client gets its access tokens itself, with the options' API key,
 * and gets a new one before each expires. Safe to use from several threads.
 */
public final class UBIK {

  private final UBIKOptions options;
  private final AccessTokenRefresher accessTokenRefresher;
  private final Cdrs cdrs;
  private final Recordings recordings;
  private final Org org;
  private final BillingIdentities billingIdentities;
  private final LoginAccounts loginAccounts;
  private final Groups groups;
  private final PhoneNumbers phoneNumbers;
  private final Phones phones;
  private final Users users;
  private final Extensions extensions;
  private final Ivr ivr;
  private final Moh moh;
  private final Contacts contacts;
  private final CallConversations callConversations;
  private final Faxes faxes;
  private final BillingAccount billingAccount;
  private final Invoices invoices;
  private final Payments payments;
  private final BillingContacts billingContacts;
  private final FileStorage storage;
  private final AudioFiles audio;

  UBIK(UBIKOptions options) {
    this.options = options;
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    this.accessTokenRefresher =
        new AccessTokenRefresher(
            options.getCredentials(), options.getHost(), httpClient, Clock.systemUTC());
    Transport transport =
        new Transport(
            httpClient,
            options.getHost(),
            options.getOrgId(),
            new TokenSource() {
              @Override
              public String getAccessToken(String scope) {
                return accessTokenRefresher.getAccessToken(scope);
              }

              @Override
              public void invalidate(String scope) {
                accessTokenRefresher.invalidate(scope);
              }
            },
            Version.USER_AGENT,
            options.getTimeout());
    this.cdrs = new Cdrs(transport);
    this.recordings = new Recordings(transport);
    this.org = new Org(transport);
    this.billingIdentities = new BillingIdentities(transport);
    this.loginAccounts = new LoginAccounts(transport);
    this.groups = new Groups(transport);
    this.phoneNumbers = new PhoneNumbers(transport);
    this.phones = new Phones(transport);
    this.users = new Users(transport);
    this.extensions = new Extensions(transport);
    this.ivr = new Ivr(transport);
    this.moh = new Moh(transport);
    this.contacts = new Contacts(transport);
    this.callConversations = new CallConversations(transport);
    this.faxes = new Faxes(transport);
    this.billingAccount = new BillingAccount(transport);
    this.invoices = new Invoices(transport);
    this.payments = new Payments(transport);
    this.billingContacts = new BillingContacts(transport);
    this.storage = new FileStorage(transport);
    this.audio = new AudioFiles(transport);
  }

  /** The CDRs of the organization: one record per call. */
  public Cdrs cdrs() {
    return cdrs;
  }

  /** The files of the CDRs' recordings. */
  public Recordings recordings() {
    return recordings;
  }

  /** Your organization. */
  public Org org() {
    return org;
  }

  /** Your organization's billing identities, which its invoices are split between. */
  public BillingIdentities billingIdentities() {
    return billingIdentities;
  }

  /**
   * The login accounts of your organization: what people sign in to UBIK with.
   * The people its phones belong to are {@link #users()}.
   */
  public LoginAccounts loginAccounts() {
    return loginAccounts;
  }

  /** The groups of login accounts of your organization, which can own users, phones, extensions and so on. */
  public Groups groups() {
    return groups;
  }

  /** The phone numbers of your organization. */
  public PhoneNumbers phoneNumbers() {
    return phoneNumbers;
  }

  /** The phones of your organization. */
  public Phones phones() {
    return phones;
  }

  /**
   * The users of your organization: the people its phones belong
   * to. The login accounts people sign in to UBIK with are {@link #loginAccounts()}.
   */
  public Users users() {
    return users;
  }

  /** The extensions of your organization. */
  public Extensions extensions() {
    return extensions;
  }

  /** The virtual receptionists of your organization. */
  public Ivr ivr() {
    return ivr;
  }

  /** Your organization's music on hold, and the system music UBIK provides. */
  public Moh moh() {
    return moh;
  }

  /** Your organization's contacts, which every member sees. */
  public Contacts contacts() {
    return contacts;
  }

  /**
   * The conversations of your organization's calls: each call's steps, voicemail and recordings,
   * and the messages people write about it.
   */
  public CallConversations callConversations() {
    return callConversations;
  }

  /** Your organization's faxes, sent and received. */
  public Faxes faxes() {
    return faxes;
  }

  /** Your organization's billing account: its balance, its entries and the proofs of its payments. */
  public BillingAccount billingAccount() {
    return billingAccount;
  }

  /** Your organization's invoices, their PDFs and credit notes, and what billing costs. */
  public Invoices invoices() {
    return invoices;
  }

  /** Your organization's payments: card payments needing attention, receipts and payment methods. */
  public Payments payments() {
    return payments;
  }

  /** Your organization's billing contacts: the email addresses that receive its billing emails. */
  public BillingContacts billingContacts() {
    return billingContacts;
  }

  /** The files of your organization: add, upload, follow, read and remove. */
  public FileStorage storage() {
    return storage;
  }

  /** The audio files of your organization: convert an uploaded file, or upload and convert in one call. */
  public AudioFiles audio() {
    return audio;
  }

  /** The options this client was created with. */
  public UBIKOptions getOptions() {
    return options;
  }
}
