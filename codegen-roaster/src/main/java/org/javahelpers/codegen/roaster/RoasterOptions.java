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

package org.javahelpers.codegen.roaster;

import java.util.Optional;
import org.javahelpers.codegen.BackendOptions;

/**
 * Settings of the Roaster backend, read and validated by the backend itself from the {@code
 * <prefix>.roaster.} compiler options.
 *
 * @param formattingMode the formatting mode, default {@link RoasterFormattingMode#JDT}
 * @param formatterProfile the formatter profile resource or path, or null for the default profile
 */
public record RoasterOptions(RoasterFormattingMode formattingMode, String formatterProfile) {

  /** Compiler option key (below {@code <prefix>.roaster.}) for the formatting mode. */
  public static final String FORMATTING_MODE_KEY = "formattingMode";

  /** Compiler option key (below {@code <prefix>.roaster.}) for the formatter profile. */
  public static final String FORMATTER_PROFILE_KEY = "formatterProfile";

  /** The default options: JDT formatting with the default profile. */
  public static final RoasterOptions DEFAULT = new RoasterOptions(RoasterFormattingMode.JDT, null);

  /**
   * Reads and validates the backend options.
   *
   * @param options the read-only view of the options below {@code <prefix>.roaster.}
   * @return the parsed options
   * @throws IllegalArgumentException when a value is invalid; the message names the allowed values
   */
  public static RoasterOptions parse(BackendOptions options) {
    Optional<String> modeValue = options.get(FORMATTING_MODE_KEY);
    if (modeValue.isEmpty() || modeValue.get().isBlank()) {
      return new RoasterOptions(
          RoasterFormattingMode.JDT, options.get(FORMATTER_PROFILE_KEY).orElse(null));
    }
    RoasterFormattingMode mode = RoasterFormattingMode.parse(modeValue.get().trim());
    return new RoasterOptions(mode, options.get(FORMATTER_PROFILE_KEY).orElse(null));
  }
}
