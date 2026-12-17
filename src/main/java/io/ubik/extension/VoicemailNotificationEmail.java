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

package io.ubik.extension;

import com.google.gson.annotations.SerializedName;
import java.util.Objects;

/** An email that gets a new message. Create one with {@link #of(String, String, boolean, boolean)}. */
public final class VoicemailNotificationEmail {

  @SerializedName("email")
  private String email;
  @SerializedName("language")
  private String language;
  @SerializedName("attach_audio_file")
  private boolean attachAudioFile;
  @SerializedName("include_transcript")
  private boolean includeTranscript;

  private VoicemailNotificationEmail() {}

  /**
   * An email to notify. The API refuses an invalid email or a language other
   * than en or fr.
   *
   * @param email the email
   * @param language the email's language, en or fr
   * @param attachAudioFile true to attach the message's audio file
   * @param includeTranscript true to include the message's transcript
   */
  public static VoicemailNotificationEmail of(
      String email, String language, boolean attachAudioFile, boolean includeTranscript) {
    VoicemailNotificationEmail recipient = new VoicemailNotificationEmail();
    recipient.email = Objects.requireNonNull(email, "email");
    recipient.language = Objects.requireNonNull(language, "language");
    recipient.attachAudioFile = attachAudioFile;
    recipient.includeTranscript = includeTranscript;
    return recipient;
  }

  /**
   * The email.
   */
  public String getEmail() {
    return email;
  }

  /**
   * The email's language, en or fr.
   */
  public String getLanguage() {
    return language;
  }

  /**
   * true to attach the message's audio file.
   */
  public boolean getAttachAudioFile() {
    return attachAudioFile;
  }

  /**
   * true to include the message's transcript.
   */
  public boolean getIncludeTranscript() {
    return includeTranscript;
  }
}
