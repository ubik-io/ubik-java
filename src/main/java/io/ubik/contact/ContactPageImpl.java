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

package io.ubik.contact;

import io.ubik.Page;
import java.util.List;

/** A page of contacts and its change number. */
final class ContactPageImpl implements ContactPage {

  private final Page<Contact> page;
  private final long seq;

  /** @param page a page whose next ones are ContactPage too */
  ContactPageImpl(Page<Contact> page, long seq) {
    this.page = page;
    this.seq = seq;
  }

  @Override
  public long getSeq() {
    return seq;
  }

  @Override
  public List<Contact> getData() {
    return page.getData();
  }

  @Override
  public long getTotal() {
    return page.getTotal();
  }

  @Override
  public boolean hasNextPage() {
    return page.hasNextPage();
  }

  @Override
  public ContactPage getNextPage() {
    return (ContactPage) page.getNextPage();
  }

  @Override
  public Iterable<Contact> iterateAll() {
    return page.iterateAll();
  }
}
