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

import io.ubik.Subscription;
import io.ubik.UBIK;
import io.ubik.storage.AddFileRequest;
import io.ubik.storage.FileDescriptor;
import io.ubik.storage.PublicGetFileResponse;

/** The files, for the reference pages. */
public final class FileExamples {

  private FileExamples() {}

  public static void list(UBIK client) {
    // [START file-list]
    // The pages are fetched as you go.
    for (FileDescriptor file : client.storage().list().iterateAll()) {
      System.out.println(file.getFilename() + " " + file.getStatus());
    }
    // [END file-list]
  }

  public static PublicGetFileResponse get(UBIK client, String fileId) {
    // [START file-get]
    // The download link works once the file is DONE, for 5 minutes: read the file again for a new one.
    PublicGetFileResponse file = client.storage().get(fileId);
    System.out.println(file.getFilename() + " " + file.getStatus() + " " + file.getDownloadUrl());
    // [END file-get]
    return file;
  }

  public static FileDescriptor add(UBIK client) {
    // [START file-add]
    // The file waits for its content: follow it with subscribe(), then upload().
    String context = "DOCUMENT"; // what the file is for: a word of your choice, kept as written
    FileDescriptor file = client.storage().add(AddFileRequest.newBuilder("Price list.pdf", context).build());
    String fileId = file.getId();
    // [END file-add]
    System.out.println(fileId);
    return file;
  }

  public static void upload(UBIK client, String fileId, byte[] content) {
    // [START file-upload]
    // content: the file's bytes, up to about 100 MB. It is then scanned for viruses and stored.
    client.storage().upload(fileId, content);
    // [END file-upload]
  }

  public static Subscription subscribe(UBIK client, String fileId) {
    // [START file-subscribe]
    // Subscribe after add() and before upload(), so no status is missed. Close it when done.
    Subscription subscription = client.storage().subscribe(fileId, update ->
        System.out.println(update.getFile().getStatus())); // UPLOADING, SCANNING... then DONE or a failure
    // [END file-subscribe]
    return subscription;
  }

  public static void remove(UBIK client, String fileId) {
    // [START file-remove]
    // Only a DONE file can be removed; its content is erased. It can't be undone.
    client.storage().remove(fileId);
    // [END file-remove]
  }
}
