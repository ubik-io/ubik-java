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

import io.ubik.examples.CallQualityExamples;
import io.ubik.examples.CallTotalsExamples;
import io.ubik.examples.ExtensionExamples;
import io.ubik.examples.IvrExamples;
import io.ubik.examples.LoginAccountExamples;
import io.ubik.examples.MohExamples;
import io.ubik.examples.OrgExamples;
import io.ubik.examples.PhoneExamples;
import io.ubik.examples.PhoneNumberExamples;
import io.ubik.examples.RecordingExamples;
import io.ubik.examples.UserExamples;
import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The reference pages' examples for call history, extensions, virtual receptionists, music on
 * hold, phone numbers, phones, users, the organization and its login accounts: each one runs against the test
 * server, which answers with the published OpenAPI example, and sends a request the file accepts.
 */
class TelephonyExamplesTest extends ReferenceExamplesTestBase {

  static final List<String> IDS =
      List.of(
          "cdr-quality", "cdr-quality-page", "recording-get", "cdr-totals", "cdr-outbound-totals",
          "extension-search", "extension-list", "extension-get", "extension-add", "extension-update",
          "extension-remove", "ivr-search", "ivr-list", "ivr-get", "ivr-add", "ivr-update", "ivr-remove",
          "moh-search", "moh-list", "moh-get", "moh-add", "moh-update", "moh-remove", "moh-system-list",
          "moh-system-download", "phone-number-search", "phone-number-list", "phone-number-get",
          "phone-number-update", "phone-number-remove", "phone-number-check-emergency-address",
          "phone-search", "phone-list", "phone-get", "phone-add", "phone-update", "phone-remove",
          "user-search", "user-list", "user-get",
          "org-get", "billing-identity-list", "billing-identity-get",
          "login-account-search", "login-account-list", "login-account-get",
          "group-list", "group-get");

  @Override
  List<String> ids() {
    return IDS;
  }

  @Override
  String call(String id) {
    String[][] services = {
      {"cdr-quality-page", "cdrs().getQualityPage("}, {"cdr-quality", "cdrs().getQuality("},
      {"recording-get", "recordings().get("}, {"cdr-totals", "cdrs().getTotals("},
      {"cdr-outbound-totals", "cdrs().getOutboundTotals("},
      {"moh-system-list", "moh().listSystemAudio("}, {"moh-system-download", "moh().downloadSystemAudio("},
      {"phone-number-check-emergency-address", "phoneNumbers().checkEmergencyAddress("},
      {"org-get", "org().get("},
      {"billing-identity-list", "billingIdentities().list("},
      {"billing-identity-get", "billingIdentities().get("},
      {"group-list", "groups().list("}, {"group-get", "groups().get("},
    };
    for (String[] s : services) {
      if (s[0].equals(id)) {
        return "client." + s[1];
      }
    }
    String[][] prefixes = {
      {"extension-", "extensions()"}, {"ivr-", "ivr()"}, {"moh-", "moh()"},
      {"phone-number-", "phoneNumbers()"},
      {"user-", "users()"}, {"phone-", "phones()"}, {"login-account-", "loginAccounts()"},
    };
    for (String[] p : prefixes) {
      if (id.startsWith(p[0])) {
        return "client." + p[1] + "." + id.substring(p[0].length()) + "(";
      }
    }
    throw new AssertionError("no call for " + id);
  }


  @Test
  void callHistory() {
    PublicOpenAPI cdr = PublicOpenAPI.CDR;
    check(cdr, "GET", "/api/v1/cdr/{id}/quality", "/api/v1/cdr/cdr-1/quality",
        () -> CallQualityExamples.quality(client, "cdr-1"));
    check(cdr, "GET", "/api/v1/cdr/{id}/quality/{leg_id}", "/api/v1/cdr/cdr-1/quality/leg-1",
        () -> CallQualityExamples.qualityPage(client, "cdr-1", "leg-1"));
    check(cdr, "GET", "/api/v1/cdr/{id}/recording/{recording_session_id}", "/api/v1/cdr/cdr-1/recording/rs-1",
        () -> RecordingExamples.get(client, "cdr-1", "rs-1"));
    check(cdr, "POST", "/api/v1/cdr/totals", "/api/v1/cdr/totals",
        () -> CallTotalsExamples.incoming(client, 1796000000000L, 1796086400000L));
    check(cdr, "POST", "/api/v1/cdr/outbound/totals", "/api/v1/cdr/outbound/totals",
        () -> CallTotalsExamples.outgoing(client, 1796000000000L, 1796086400000L, "user-1"));
  }

  @Test
  void extensions() {
    PublicOpenAPI f = PublicOpenAPI.EXTENSION;
    String one = "/api/v1/extension/{extension_id}";
    check(f, "GET", "/api/v1/extension/search", "/api/v1/extension/search", () -> ExtensionExamples.search(client));
    check(f, "POST", "/api/v1/extension/list", "/api/v1/extension/list", () -> ExtensionExamples.list(client));
    check(f, "GET", one, "/api/v1/extension/ext-1", () -> ExtensionExamples.get(client, "ext-1"));
    check(f, "POST", "/api/v1/extension", "/api/v1/extension", () -> ExtensionExamples.add(client));
    check(f, "PATCH", one, "/api/v1/extension/ext-2", () -> ExtensionExamples.update(client, "ext-2", "phone-1"));
    check(f, "DELETE", one, "/api/v1/extension/ext-3", () -> ExtensionExamples.remove(client, "ext-3"));
  }

  @Test
  void virtualReceptionists() {
    PublicOpenAPI f = PublicOpenAPI.IVR;
    String one = "/api/v1/ivr/{ivr_id}";
    check(f, "GET", "/api/v1/ivr/search", "/api/v1/ivr/search", () -> IvrExamples.search(client));
    check(f, "POST", "/api/v1/ivr/list", "/api/v1/ivr/list", () -> IvrExamples.list(client));
    check(f, "GET", one, "/api/v1/ivr/ivr-1", () -> IvrExamples.get(client, "ivr-1"));
    check(f, "POST", "/api/v1/ivr", "/api/v1/ivr", () -> IvrExamples.add(client, "audio-1"));
    check(f, "PATCH", one, "/api/v1/ivr/ivr-2", () -> IvrExamples.update(client, "ivr-2", "ext-1"));
    check(f, "DELETE", one, "/api/v1/ivr/ivr-3", () -> IvrExamples.remove(client, "ivr-3"));
  }

  @Test
  void musicOnHold() throws Exception {
    PublicOpenAPI f = PublicOpenAPI.MOH;
    String one = "/api/v1/moh/class/{moh_id}";
    check(f, "GET", "/api/v1/moh/class/search", "/api/v1/moh/class/search", () -> MohExamples.search(client));
    check(f, "POST", "/api/v1/moh/class/list", "/api/v1/moh/class/list", () -> MohExamples.list(client));
    check(f, "GET", one, "/api/v1/moh/class/moh-1", () -> MohExamples.get(client, "moh-1"));
    check(f, "POST", "/api/v1/moh/class", "/api/v1/moh/class", () -> MohExamples.add(client));
    check(f, "PATCH", one, "/api/v1/moh/class/moh-2", () -> MohExamples.update(client, "moh-2", "audio-1"));
    check(f, "DELETE", one, "/api/v1/moh/class/moh-3", () -> MohExamples.remove(client, "moh-3"));
    check(f, "GET", "/api/v1/moh/system-audio", "/api/v1/moh/system-audio", () -> MohExamples.listSystem(client));

    fresh();
    server.route("/api/v1/moh/system-audio/JAZZ", 200, "audio/wav", "invented wav".getBytes());
    MohExamples.downloadSystem(client, dir.resolve("jazz.wav"));
    sent(f, "GET", "/api/v1/moh/system-audio/JAZZ");
    assertEquals("invented wav", Files.readString(dir.resolve("jazz.wav")));
  }

  @Test
  void phoneNumbers() {
    PublicOpenAPI f = PublicOpenAPI.PHONE_NUMBER;
    String one = "/api/v1/phone-number/{id}";
    check(f, "GET", "/api/v1/phone-number/search", "/api/v1/phone-number/search",
        () -> PhoneNumberExamples.search(client));
    check(f, "POST", "/api/v1/phone-number/list", "/api/v1/phone-number/list",
        () -> PhoneNumberExamples.list(client));
    check(f, "GET", one, "/api/v1/phone-number/pn-1", () -> PhoneNumberExamples.get(client, "pn-1"));
    check(f, "PATCH", one, "/api/v1/phone-number/pn-2",
        () -> PhoneNumberExamples.update(client, "pn-2", "ext-1", "ivr-1"));
    check(f, "DELETE", one, "/api/v1/phone-number/pn-3", () -> PhoneNumberExamples.remove(client, "pn-3"));
    check(f, "POST", "/api/v1/phone-number/emergency-address/validate",
        "/api/v1/phone-number/emergency-address/validate",
        () -> PhoneNumberExamples.checkEmergencyAddress(client));
  }

  @Test
  void phones() {
    PublicOpenAPI f = PublicOpenAPI.PHONE;
    String one = "/api/v1/phone/profile/{phone_id}";
    check(f, "GET", "/api/v1/phone/profile/search", "/api/v1/phone/profile/search", () -> PhoneExamples.search(client));
    check(f, "POST", "/api/v1/phone/profile/list", "/api/v1/phone/profile/list", () -> PhoneExamples.list(client));
    check(f, "GET", one, "/api/v1/phone/profile/phone-1", () -> PhoneExamples.get(client, "phone-1"));
    check(f, "POST", "/api/v1/phone/profile", "/api/v1/phone/profile", () -> PhoneExamples.add(client));
    check(f, "PATCH", one, "/api/v1/phone/profile/phone-2", () -> PhoneExamples.update(client, "phone-2", "user-1"));
    check(f, "DELETE", one, "/api/v1/phone/profile/phone-3", () -> PhoneExamples.remove(client, "phone-3"));
  }

  @Test
  void users() {
    PublicOpenAPI f = PublicOpenAPI.USER;
    check(f, "GET", "/api/v1/user/search", "/api/v1/user/search", () -> UserExamples.search(client));
    check(f, "POST", "/api/v1/user/list", "/api/v1/user/list",
        () -> UserExamples.list(client, "identity-1"));
    check(f, "GET", "/api/v1/user/{user_id}", "/api/v1/user/user-1",
        () -> UserExamples.get(client, "user-1"));
  }

  @Test
  void organizationAndLoginAccounts() {
    check(PublicOpenAPI.ORG, "GET", "/api/v1/org/{org_id}", "/api/v1/org/" + TestKeys.ORG_ID,
        () -> OrgExamples.get(client));
    String identities = "/api/v1/org/" + TestKeys.ORG_ID + "/billing-identity";
    check(PublicOpenAPI.ORG, "POST", "/api/v1/org/{org_id}/billing-identity/list", identities + "/list",
        () -> OrgExamples.listBillingIdentities(client));
    check(PublicOpenAPI.ORG, "GET", "/api/v1/org/{org_id}/billing-identity/{billing_identity_id}",
        identities + "/identity-1", () -> OrgExamples.getBillingIdentity(client, "identity-1"));
    PublicOpenAPI f = PublicOpenAPI.AUTH;
    check(f, "POST", "/api/v1/auth/user/search", "/api/v1/auth/user/search", () -> LoginAccountExamples.search(client));
    check(f, "POST", "/api/v1/auth/user/list", "/api/v1/auth/user/list", () -> LoginAccountExamples.list(client));
    check(f, "GET", "/api/v1/auth/user/{b64Email}", "/api/v1/auth/user/anVsaWVAZXhhbXBsZS5jb20=",
        () -> LoginAccountExamples.get(client));
    check(f, "POST", "/api/v1/auth/group/list", "/api/v1/auth/group/list", () -> LoginAccountExamples.listGroups(client));
    check(f, "GET", "/api/v1/auth/group/{group_id}", "/api/v1/auth/group/group-1",
        () -> LoginAccountExamples.getGroup(client, "group-1"));
  }
}
