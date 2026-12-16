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

/**
 * HTTP 403: the API key lacks a right this request needs. The message names
 * the missing scope.
 */
public class PermissionDeniedException extends UBIKException {

  private static final long serialVersionUID = 1L;

  public PermissionDeniedException(String message) {
    super(message, 403, null);
  }

  public PermissionDeniedException(String message, String requestId) {
    super(message, 403, requestId, null);
  }
}
