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

package io.ubik.billingaccount;

import com.google.gson.annotations.SerializedName;

/** The proof of a bank transfer or a cheque. */
public final class PaymentProof {

  @SerializedName("id")
  private String id;
  @SerializedName("kind")
  private String kind;
  @SerializedName("status")
  private String status;

  private PaymentProof() {}

  /**
   * The proof's own id. The proof link takes the entry's id, not this one.
   */
  public String getId() {
    return id;
  }

  /**
   * What the proof is: a PDF or a JPEG.
   *
   * <p>ProofKind.UNRECOGNIZED for a value this library doesn't know; getKindValue() gives it.
   */
  public ProofKind getKind() {
    return ProofKind.fromValue(kind);
  }

  /** The kind as the API sent it. */
  public String getKindValue() {
    return kind;
  }

  /**
   * Whether the proof's file is stored.
   *
   * <p>ProofStatus.UNRECOGNIZED for a value this library doesn't know; getStatusValue() gives it.
   */
  public ProofStatus getStatus() {
    return ProofStatus.fromValue(status);
  }

  /** The status as the API sent it. */
  public String getStatusValue() {
    return status;
  }
}
