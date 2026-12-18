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
import io.ubik.fax.Direction;
import io.ubik.fax.FaxResponse;
import io.ubik.fax.GetFaxDownloadResponse;

/** The faxes, for the reference pages. */
public final class FaxExamples {

  private FaxExamples() {}

  public static void list(UBIK client) {
    // [START fax-list]
    // The faxes sent in the last 31 days, newest first; the pages are fetched as you go.
    for (FaxResponse fax : client.faxes().list(Direction.SENT).iterateAll()) {
      System.out.println(fax.getDst() + " " + fax.getStatus() + " " + fax.getPagesComplete() + "/" + fax.getPages());
    }
    // [END fax-list]
  }

  public static FaxResponse get(UBIK client, String faxId) {
    // [START fax-get]
    FaxResponse fax = client.faxes().get(faxId);
    System.out.println(fax.getDirection() + " " + fax.getStatus());
    // [END fax-get]
    return fax;
  }

  public static GetFaxDownloadResponse link(UBIK client, String faxId) {
    // [START fax-link]
    // A short-lived link to the fax's PDF: ask for a new one each time.
    GetFaxDownloadResponse link = client.faxes().getPdfLink(faxId);
    System.out.println(link.getDownloadUrl());
    // [END fax-link]
    return link;
  }
}
