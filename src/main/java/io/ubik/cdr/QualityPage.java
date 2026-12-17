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

package io.ubik.cdr;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/**
 * One page of a leg's quality graph, cut into slices.
 */
public final class QualityPage {

  @SerializedName("leg_id")
  private String legId;
  @SerializedName("page")
  private int page;
  @SerializedName("page_count")
  private int pageCount;
  @SerializedName("start_timestamp_milli")
  private long startTimestampMilli;
  @SerializedName("end_timestamp_milli")
  private long endTimestampMilli;
  @SerializedName("bucket_milli")
  private int bucketMilli;
  @SerializedName("buckets")
  private List<QualityBucket> buckets;

  private QualityPage() {}

  /**
   * The leg's id.
   */
  public String getLegId() {
    return legId;
  }

  /**
   * The page; 0 is the first.
   */
  public int getPage() {
    return page;
  }

  /**
   * How many pages the leg has.
   */
  public int getPageCount() {
    return pageCount;
  }

  /**
   * When the page starts, in Unix milliseconds.
   */
  public long getStartTimestampMilli() {
    return startTimestampMilli;
  }

  /**
   * When the page ends, in Unix milliseconds.
   */
  public long getEndTimestampMilli() {
    return endTimestampMilli;
  }

  /**
   * The size of a slice, in milliseconds.
   */
  public int getBucketMilli() {
    return bucketMilli;
  }

  /**
   * The page's slices, in time order.
   * <p>Empty when absent.
   */
  public List<QualityBucket> getBuckets() {
    return buckets == null ? Collections.emptyList() : Collections.unmodifiableList(buckets);
  }
}
