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

/**
 * Formatting mode of the Roaster backend. Formatting is a project-wide concern of the backend, so
 * it cannot be set per generated type.
 */
public enum RoasterFormattingMode {

  /** Full Eclipse JDT formatting with the formatter profile. */
  JDT("jdt"),

  /** Lightweight formatting without a formatter profile. */
  LIGHTWEIGHT("lightweight"),

  /** No formatting at all. Returns the raw backend output without any post-processing. */
  NONE("none");

  private final String optionValue;

  RoasterFormattingMode(String optionValue) {
    this.optionValue = optionValue;
  }

  /** Returns the option string used in compiler arguments. */
  public String getOptionValue() {
    return optionValue;
  }

  /**
   * Parses the option value (case-insensitive, enum name or option string).
   *
   * @param value the raw option value
   * @return the mode, or null when the value is blank
   * @throws IllegalArgumentException when the value names no valid mode
   */
  public static RoasterFormattingMode parse(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    for (RoasterFormattingMode mode : values()) {
      if (mode.optionValue.equalsIgnoreCase(value) || mode.name().equalsIgnoreCase(value)) {
        return mode;
      }
    }
    throw new IllegalArgumentException(
        "invalid formatting mode '" + value + "': allowed values are 'jdt', 'lightweight', 'none'");
  }
}
