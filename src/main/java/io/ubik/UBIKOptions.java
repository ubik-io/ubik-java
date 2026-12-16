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

import java.io.IOException;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * The settings of a UBIK client.
 *
 * <pre>{@code
 * UBIK client = UBIKOptions.newBuilder()
 *     .setOrgId("7d1f3a5c-2b4e-4f6a-8c9d-0e1f2a3b4c5d")
 *     .setCredentials(credentials)
 *     .build()
 *     .getService();
 * }</pre>
 */
public final class UBIKOptions {

  /** The UBIK API's address. */
  public static final String DEFAULT_HOST = "https://ubik.io";

  /** The default timeout of each API call: the UBIK servers' own. */
  public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(60);

  /** The environment variable naming the API key file, read when setCredentials isn't called. */
  public static final String API_KEY_FILE_ENV = "UBIK_API_KEY_FILE";

  private final String orgId;
  private final ApiKeyCredentials credentials;
  private final String host;
  private final Duration timeout;

  private UBIKOptions(Builder builder, ApiKeyCredentials credentials) {
    this.orgId = builder.orgId;
    this.credentials = credentials;
    this.host = builder.host;
    this.timeout = builder.timeout;
  }

  /** Starts new options. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The organization the client works in. */
  public String getOrgId() {
    return orgId;
  }

  /** The API key the client signs in with. */
  public ApiKeyCredentials getCredentials() {
    return credentials;
  }

  /** The UBIK API's address, without a trailing slash. */
  public String getHost() {
    return host;
  }

  /** How long each API call may take. */
  public Duration getTimeout() {
    return timeout;
  }

  /**
   * Creates a client with these options. Create it once and share it: it
   * keeps its access tokens and is safe to use from several threads.
   */
  public UBIK getService() {
    return new UBIK(this);
  }

  /** Builds {@link UBIKOptions}. setOrgId is required. */
  public static final class Builder {
    private String orgId;
    private ApiKeyCredentials credentials;
    private String host = DEFAULT_HOST;
    private Duration timeout = DEFAULT_TIMEOUT;

    private Builder() {}

    /** Required. The organization the client works in: the API key's organization. */
    public Builder setOrgId(String orgId) {
      this.orgId = Objects.requireNonNull(orgId, "orgId");
      return this;
    }

    /**
     * The API key the client signs in with. Default: the key file named by the
     * {@value UBIKOptions#API_KEY_FILE_ENV} environment variable.
     */
    public Builder setCredentials(ApiKeyCredentials credentials) {
      this.credentials = Objects.requireNonNull(credentials, "credentials");
      return this;
    }

    /** The UBIK API's address. Default: {@value UBIKOptions#DEFAULT_HOST}. */
    public Builder setHost(String host) {
      Objects.requireNonNull(host, "host");
      while (host.endsWith("/")) {
        host = host.substring(0, host.length() - 1);
      }
      if (!host.startsWith("https://") && !host.startsWith("http://")) {
        throw new IllegalArgumentException("host must start with https://");
      }
      this.host = host;
      return this;
    }

    /**
     * How long each API call may take, from sending it to reading its whole
     * answer. Default: 60 seconds. Getting an access token has its own 30
     * seconds, and a file upload or download 10 minutes.
     *
     * @throws IllegalArgumentException when it isn't between 1 millisecond and 1 day
     */
    public Builder setTimeout(Duration timeout) {
      Objects.requireNonNull(timeout, "timeout");
      if (timeout.compareTo(Duration.ofMillis(1)) < 0 || timeout.compareTo(Duration.ofDays(1)) > 0) {
        throw new IllegalArgumentException("timeout must be between 1 millisecond and 1 day");
      }
      this.timeout = timeout;
      return this;
    }

    /**
     * Builds the options.
     *
     * @throws IllegalStateException when setOrgId wasn't called, or when setCredentials wasn't and
     *     the {@value UBIKOptions#API_KEY_FILE_ENV} environment variable doesn't name a key file
     */
    public UBIKOptions build() {
      return build(System::getenv);
    }

    /** @param env reads an environment variable; the tests set it */
    UBIKOptions build(UnaryOperator<String> env) {
      if (orgId == null || orgId.isEmpty()) {
        throw new IllegalStateException("setOrgId is required");
      }
      return new UBIKOptions(this, credentials != null ? credentials : readKeyFile(env));
    }

    private static ApiKeyCredentials readKeyFile(UnaryOperator<String> env) {
      String path = env.apply(API_KEY_FILE_ENV);
      if (path == null || path.isEmpty()) {
        throw new IllegalStateException(
            "setCredentials is required, or the " + API_KEY_FILE_ENV + " environment variable");
      }
      try {
        return ApiKeyCredentials.fromFile(Paths.get(path));
      } catch (IOException | IllegalArgumentException e) {
        throw new IllegalStateException(
            "The key file named by " + API_KEY_FILE_ENV + " can't be used: " + e.getMessage(), e);
      }
    }
  }
}
