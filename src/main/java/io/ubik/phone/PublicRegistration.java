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

package io.ubik.phone;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** A device signed in as a phone. */
public final class PublicRegistration {

  @SerializedName("id")
  private String id;
  @SerializedName("proxy_transport")
  private String proxyTransport;
  @SerializedName("public_ip_address")
  private String publicIpAddress;
  @SerializedName("public_port")
  private long publicPort;
  @SerializedName("user_agent")
  private String userAgent;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;
  @SerializedName("expiration_timestamp_milli")
  private long expirationTimestampMilli;
  @SerializedName("datacenter")
  private String datacenter;
  @SerializedName("ping_result_list")
  private List<PingResult> pingResultList;

  private PublicRegistration() {}

  /**
   * The registration's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The transport the device signed in over, such as UDP, TCP or TLS.
   */
  public String getProxyTransport() {
    return proxyTransport;
  }

  /**
   * The public IP address the phone registers from.
   */
  public String getPublicIpAddress() {
    return publicIpAddress;
  }

  /**
   * The public port the phone registers from.
   */
  public long getPublicPort() {
    return publicPort;
  }

  /**
   * The phone's model and software, as it reports them; "" when it reports none.
   */
  public String getUserAgent() {
    return userAgent;
  }

  /**
   * When the phone last registered, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * When the registration expires unless the phone registers again, in Unix milliseconds.
   */
  public long getExpirationTimestampMilli() {
    return expirationTimestampMilli;
  }

  /**
   * The data centre the phone is registered with.
   */
  public String getDatacenter() {
    return datacenter;
  }

  /**
   * The device's keep-alive answers; filled in only by get and update, empty in lists and searches.
   */
  public List<PingResult> getPingResultList() {
    return pingResultList == null ? Collections.emptyList() : Collections.unmodifiableList(pingResultList);
  }
}
