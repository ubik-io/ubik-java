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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A client never starts half set up: without an org id or an API key, build() fails. */
class UBIKOptionsTest {

  @Test
  void buildsAClient() {
    ApiKeyCredentials credentials = TestKeys.credentials();
    UBIKOptions options =
        UBIKOptions.newBuilder().setOrgId(TestKeys.ORG_ID).setCredentials(credentials).build();
    assertEquals(TestKeys.ORG_ID, options.getOrgId());
    assertSame(credentials, options.getCredentials());
    assertEquals("https://ubik.io", options.getHost());
    assertSame(options, options.getService().getOptions());
  }

  @Test
  void requiresTheOrgId() {
    UBIKOptions.Builder builder = UBIKOptions.newBuilder().setCredentials(TestKeys.credentials());
    IllegalStateException e = assertThrows(IllegalStateException.class, builder::build);
    assertEquals("setOrgId is required", e.getMessage());
  }

  @Test
  void requiresAnOrgIdThatIsntEmpty() {
    UBIKOptions.Builder builder =
        UBIKOptions.newBuilder().setOrgId("").setCredentials(TestKeys.credentials());
    IllegalStateException e = assertThrows(IllegalStateException.class, builder::build);
    assertEquals("setOrgId is required", e.getMessage());
  }

  @Test
  void requiresTheCredentials() {
    UBIKOptions.Builder builder = UBIKOptions.newBuilder().setOrgId(TestKeys.ORG_ID);
    for (String value : new String[] {null, ""}) {
      IllegalStateException e =
          assertThrows(IllegalStateException.class, () -> builder.build(name -> value));
      assertEquals(
          "setCredentials is required, or the UBIK_API_KEY_FILE environment variable",
          e.getMessage());
    }
  }

  @Test
  void readsTheKeyFileTheEnvironmentNames(@TempDir Path dir) throws Exception {
    Path file = dir.resolve("key.json");
    Files.write(file, TestKeys.keyFileJson().getBytes(StandardCharsets.UTF_8));
    UBIKOptions options =
        UBIKOptions.newBuilder()
            .setOrgId(TestKeys.ORG_ID)
            .build(name -> name.equals("UBIK_API_KEY_FILE") ? file.toString() : null);
    assertEquals(TestKeys.KEY_ID, options.getCredentials().getKeyId());
  }

  @Test
  void setCredentialsWinsOverTheEnvironment() {
    ApiKeyCredentials credentials = TestKeys.credentials();
    UBIKOptions options =
        UBIKOptions.newBuilder()
            .setOrgId(TestKeys.ORG_ID)
            .setCredentials(credentials)
            .build(name -> "/no/such/file");
    assertSame(credentials, options.getCredentials());
  }

  @Test
  void aKeyFileFromTheEnvironmentThatCantBeUsedSaysWhichVariable(@TempDir Path dir)
      throws Exception {
    UBIKOptions.Builder builder = UBIKOptions.newBuilder().setOrgId(TestKeys.ORG_ID);
    IllegalStateException missing =
        assertThrows(
            IllegalStateException.class,
            () -> builder.build(name -> dir.resolve("none.json").toString()));
    assertTrue(missing.getMessage().contains("UBIK_API_KEY_FILE"), missing.getMessage());
    assertTrue(missing.getCause() instanceof IOException);

    Path notAKey = dir.resolve("other.json");
    Files.write(notAKey, "{}".getBytes(StandardCharsets.UTF_8));
    IllegalStateException wrong =
        assertThrows(IllegalStateException.class, () -> builder.build(name -> notAKey.toString()));
    assertTrue(wrong.getMessage().contains("The key file has no id"), wrong.getMessage());
  }

  @Test
  void theTimeoutIsAMinuteUnlessSet() {
    UBIKOptions.Builder builder =
        UBIKOptions.newBuilder().setOrgId(TestKeys.ORG_ID).setCredentials(TestKeys.credentials());
    assertEquals(Duration.ofSeconds(60), builder.build().getTimeout());
    assertEquals(Duration.ofSeconds(5), builder.setTimeout(Duration.ofSeconds(5)).build().getTimeout());
    assertThrows(IllegalArgumentException.class, () -> builder.setTimeout(Duration.ZERO));
    assertThrows(IllegalArgumentException.class, () -> builder.setTimeout(Duration.ofSeconds(-1)));
    assertThrows(IllegalArgumentException.class, () -> builder.setTimeout(Duration.ofDays(2)));
  }

  @Test
  void hostLosesItsTrailingSlash() {
    UBIKOptions options =
        UBIKOptions.newBuilder()
            .setOrgId(TestKeys.ORG_ID)
            .setCredentials(TestKeys.credentials())
            .setHost("https://ubik.example/")
            .build();
    assertEquals("https://ubik.example", options.getHost());
  }

  @Test
  void hostNeedsAScheme() {
    assertThrows(IllegalArgumentException.class, () -> UBIKOptions.newBuilder().setHost("ubik.io"));
  }
}
