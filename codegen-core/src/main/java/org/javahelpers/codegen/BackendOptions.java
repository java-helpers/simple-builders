/*
 * MIT License
 *
 * Copyright (c) 2025-2026 Andreas Igel
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package org.javahelpers.codegen;

import java.util.Optional;

/**
 * Minimal read-only view of the compiler options scoped to one backend (the keys below {@code
 * <prefix>.<backend-id>.}). The backend reads and validates its own settings through this view; the
 * processing framework supplies the scoping. The full backend-provider SPI follows in #366.
 */
@FunctionalInterface
public interface BackendOptions {

  /** A view without any options. */
  BackendOptions EMPTY = key -> Optional.empty();

  /**
   * Reads one scoped option value.
   *
   * @param key the option key below the backend's scope (e.g. {@code "formattingMode"})
   * @return the trimmed value, or empty when the option is not set
   */
  Optional<String> get(String key);
}
