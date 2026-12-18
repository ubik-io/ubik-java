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
import io.ubik.moh.AudioFileUpdate;
import io.ubik.moh.GetMohResponse;
import io.ubik.moh.ListMohResponse;
import io.ubik.moh.SystemAudioFile;
import io.ubik.moh.SystemAudioFileId;
import io.ubik.moh.UpdateMohRequest;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** The music on hold, for the reference pages. */
public final class MohExamples {

  private MohExamples() {}

  public static ListMohResponse search(UBIK client) {
    // [START moh-search]
    ListMohResponse found = client.moh().search("hold");
    for (GetMohResponse moh : found.getData()) {
      System.out.println(moh.getId() + " " + moh.getDescription());
    }
    // [END moh-search]
    return found;
  }

  public static void list(UBIK client) {
    // [START moh-list]
    // Every music on hold, the default one included; the pages are fetched as you go.
    for (GetMohResponse moh : client.moh().list().iterateAll()) {
      System.out.println(moh.getDescription() + ": " + moh.getAudioFileList().size() + " files");
    }
    // [END moh-list]
  }

  public static GetMohResponse get(UBIK client, String mohId) {
    // [START moh-get]
    GetMohResponse moh = client.moh().get(mohId);
    System.out.println(moh.getDescription() + ": " + moh.getAudioFileList().size() + " files");
    // [END moh-get]
    return moh;
  }

  public static GetMohResponse add(UBIK client) {
    // [START moh-add]
    // Give it its audio files with update().
    GetMohResponse moh = client.moh().add("Store");
    String mohId = moh.getId();
    // [END moh-add]
    System.out.println(mohId);
    return moh;
  }

  public static GetMohResponse update(UBIK client, String mohId, String audioFileId) {
    // [START moh-update]
    // The list replaces the whole list, in the order the files play.
    GetMohResponse moh = client.moh().update(mohId, UpdateMohRequest.newBuilder()
        .setAudioFiles(
            AudioFileUpdate.custom(audioFileId),
            AudioFileUpdate.system(SystemAudioFileId.JAZZ))
        .build());
    // [END moh-update]
    return moh;
  }

  public static void remove(UBIK client, String mohId) {
    // [START moh-remove]
    client.moh().remove(mohId); // can't be undone; its audio files are kept
    // [END moh-remove]
  }

  public static List<SystemAudioFile> listSystem(UBIK client) {
    // [START moh-system-list]
    List<SystemAudioFile> files = client.moh().listSystemAudio();
    for (SystemAudioFile file : files) {
      System.out.println(file.getId());
    }
    // [END moh-system-list]
    return files;
  }

  public static void downloadSystem(UBIK client, Path file) throws IOException {
    // [START moh-system-download]
    // file: where to write the WAV (9 to 22 MB), for example Paths.get("jazz.wav"); replaced when it exists.
    client.moh().downloadSystemAudio(SystemAudioFileId.JAZZ, file);
    // [END moh-system-download]
  }
}
