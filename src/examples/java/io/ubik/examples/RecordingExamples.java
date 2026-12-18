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
import io.ubik.cdr.Recording;

/** One recording of a call, for the reference pages. */
public final class RecordingExamples {

  private RecordingExamples() {}

  public static Recording get(UBIK client, String cdrId, String recordingSessionId) {
    // [START recording-get]
    Recording recording = client.recordings().get(cdrId, recordingSessionId);
    System.out.println(recording.getState() + " " + recording.getMixdownDurationMilli() + " ms");
    // [END recording-get]
    return recording;
  }
}
