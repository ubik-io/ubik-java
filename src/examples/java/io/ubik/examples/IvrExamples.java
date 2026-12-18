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
import io.ubik.ivr.AddIvrRequest;
import io.ubik.ivr.GetIvrResponse;
import io.ubik.ivr.IncomingCallsUpdate;
import io.ubik.ivr.IvrTransferConfig;
import io.ubik.ivr.Language;
import io.ubik.ivr.ListIvrResponse;
import io.ubik.ivr.UpdateIvrRequest;

/** The virtual receptionists, for the reference pages. */
public final class IvrExamples {

  private IvrExamples() {}

  public static ListIvrResponse search(UBIK client) {
    // [START ivr-search]
    ListIvrResponse found = client.ivr().search("main menu");
    for (GetIvrResponse ivr : found.getData()) {
      System.out.println(ivr.getId() + " " + ivr.getDescription());
    }
    // [END ivr-search]
    return found;
  }

  public static void list(UBIK client) {
    // [START ivr-list]
    // Every virtual receptionist; the pages are fetched as you go.
    for (GetIvrResponse ivr : client.ivr().list().iterateAll()) {
      System.out.println(ivr.getDescription() + ": key 1 " + ivr.getIncomingCalls().getOne().getType());
    }
    // [END ivr-list]
  }

  public static GetIvrResponse get(UBIK client, String ivrId) {
    // [START ivr-get]
    GetIvrResponse ivr = client.ivr().get(ivrId);
    System.out.println(ivr.getDescription() + " " + ivr.getLanguage());
    // [END ivr-get]
    return ivr;
  }

  public static GetIvrResponse add(UBIK client, String audioFileId) {
    // [START ivr-add]
    // audioFileId: a converted audio file. Every key starts DISABLED: set them with update().
    GetIvrResponse ivr = client.ivr().add(
        AddIvrRequest.newBuilder("Main menu", audioFileId, Language.EN).build());
    String ivrId = ivr.getId();
    // [END ivr-add]
    System.out.println(ivrId);
    return ivr;
  }

  public static GetIvrResponse update(UBIK client, String ivrId, String extensionId) {
    // [START ivr-update]
    // Only what is set changes: each key set is replaced, the others stay.
    GetIvrResponse ivr = client.ivr().update(ivrId, UpdateIvrRequest.newBuilder()
        .setIncomingCalls(IncomingCallsUpdate.newBuilder()
            .setOne(IvrTransferConfig.extension(extensionId))
            .setZero(IvrTransferConfig.voicemail(extensionId))
            .build())
        .build());
    // [END ivr-update]
    return ivr;
  }

  public static void remove(UBIK client, String ivrId) {
    // [START ivr-remove]
    client.ivr().remove(ivrId); // with its greeting; can't be undone
    // [END ivr-remove]
  }
}
