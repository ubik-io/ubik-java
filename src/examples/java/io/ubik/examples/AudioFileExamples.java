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
import io.ubik.audio.AddAudioFileResponse;

/** The audio file conversion, for the reference pages. */
public final class AudioFileExamples {

  private AudioFileExamples() {}

  public static AddAudioFileResponse convert(UBIK client, String fileId) {
    // [START audio-file-convert]
    // fileId: an uploaded file (DONE). Follow the conversion with subscribe(). Or do every step
    // in one call with client.audio().upload(content, filename).
    AddAudioFileResponse audioFile = client.audio().add(fileId);
    String audioFileId = audioFile.getId();
    // [END audio-file-convert]
    System.out.println(audioFileId);
    return audioFile;
  }

  public static Subscription subscribe(UBIK client, String audioFileId) {
    // [START audio-file-subscribe]
    // Close it when done.
    Subscription subscription = client.audio().subscribe(audioFileId, update ->
        System.out.println(update.getStatus()));
    // [END audio-file-subscribe]
    return subscription;
  }
}
