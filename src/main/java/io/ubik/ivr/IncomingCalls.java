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

package io.ubik.ivr;

import com.google.gson.annotations.SerializedName;

/** Where each keypad key sends the caller. */
public final class IncomingCalls {

  @SerializedName("zero")
  private TransferConfig zero;
  @SerializedName("one")
  private TransferConfig one;
  @SerializedName("two")
  private TransferConfig two;
  @SerializedName("three")
  private TransferConfig three;
  @SerializedName("four")
  private TransferConfig four;
  @SerializedName("five")
  private TransferConfig five;
  @SerializedName("six")
  private TransferConfig six;
  @SerializedName("seven")
  private TransferConfig seven;
  @SerializedName("eight")
  private TransferConfig eight;
  @SerializedName("nine")
  private TransferConfig nine;
  @SerializedName("star")
  private TransferConfig star;
  @SerializedName("pound")
  private TransferConfig pound;

  private IncomingCalls() {}

  /**
   * Key 0.
   */
  public TransferConfig getZero() {
    return zero;
  }

  /**
   * Key 1.
   */
  public TransferConfig getOne() {
    return one;
  }

  /**
   * Key 2.
   */
  public TransferConfig getTwo() {
    return two;
  }

  /**
   * Key 3.
   */
  public TransferConfig getThree() {
    return three;
  }

  /**
   * Key 4.
   */
  public TransferConfig getFour() {
    return four;
  }

  /**
   * Key 5.
   */
  public TransferConfig getFive() {
    return five;
  }

  /**
   * Key 6.
   */
  public TransferConfig getSix() {
    return six;
  }

  /**
   * Key 7.
   */
  public TransferConfig getSeven() {
    return seven;
  }

  /**
   * Key 8.
   */
  public TransferConfig getEight() {
    return eight;
  }

  /**
   * Key 9.
   */
  public TransferConfig getNine() {
    return nine;
  }

  /**
   * Key *.
   */
  public TransferConfig getStar() {
    return star;
  }

  /**
   * Key #.
   */
  public TransferConfig getPound() {
    return pound;
  }
}
