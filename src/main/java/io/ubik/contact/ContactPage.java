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

/** One page of the contacts, with the list's change number. */
public interface ContactPage extends Page<Contact> {

  /**
   * The list's change number: one more each time a contact is added, changed or removed. The same
   * number means the same contacts. It counts the whole list, whatever the filter or the page:
   * pages that give different numbers are not pages of the same list.
   */
  long getSeq();

  /** The next page, from a new request; null when this is the last one. */
  @Override
  ContactPage getNextPage();
}
