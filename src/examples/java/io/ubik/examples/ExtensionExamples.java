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
import io.ubik.extension.AddExtensionRequest;
import io.ubik.extension.ExtensionPhoneListConfig;
import io.ubik.extension.GetExtensionResponse;
import io.ubik.extension.IncomingCallsUpdate;
import io.ubik.extension.ListExtensionResponse;
import io.ubik.extension.UpdateExtensionRequest;

/** The extensions, for the reference pages. */
public final class ExtensionExamples {

  private ExtensionExamples() {}

  public static ListExtensionResponse search(UBIK client) {
    // [START extension-search]
    ListExtensionResponse found = client.extensions().search("sales");
    for (GetExtensionResponse extension : found.getData()) {
      System.out.println(extension.getNumber() + " " + extension.getDescription());
    }
    // [END extension-search]
    return found;
  }

  public static void list(UBIK client) {
    // [START extension-list]
    // Every extension, by number; the pages are fetched as you go.
    for (GetExtensionResponse extension : client.extensions().list().iterateAll()) {
      System.out.println(extension.getNumber() + " " + extension.getDescription());
    }
    // [END extension-list]
  }

  public static GetExtensionResponse get(UBIK client, String extensionId) {
    // [START extension-get]
    GetExtensionResponse extension = client.extensions().get(extensionId);
    System.out.println(extension.getNumber() + " " + extension.getDescription());
    // [END extension-get]
    return extension;
  }

  public static GetExtensionResponse add(UBIK client) {
    // [START extension-add]
    // Open all week, no phone, its own voicemail: change the rest with update().
    String voicemailPassword = "4321";
    GetExtensionResponse extension = client.extensions().add(
        AddExtensionRequest.newBuilder("Sales", voicemailPassword, "America/Montreal")
            .setNumber(200)
            .build());
    String extensionId = extension.getId();
    // [END extension-add]
    System.out.println(extensionId);
    return extension;
  }

  public static GetExtensionResponse update(UBIK client, String extensionId, String phoneId) {
    // [START extension-update]
    // Only the parts set change: here, ring one phone for 25 seconds during business hours.
    GetExtensionResponse extension = client.extensions().update(extensionId,
        UpdateExtensionRequest.newBuilder()
            .setIncomingCallsOpen(IncomingCallsUpdate.newBuilder()
                .setPhoneListConfig(ExtensionPhoneListConfig.of(25, phoneId))
                .build())
            .build());
    // [END extension-update]
    return extension;
  }

  public static void remove(UBIK client, String extensionId) {
    // [START extension-remove]
    client.extensions().remove(extensionId); // with its audio files; can't be undone
    // [END extension-remove]
  }
}
