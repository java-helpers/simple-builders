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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.javahelpers.codegen.BackendOptions;
import org.junit.jupiter.api.Test;

/** Tests for {@link RoasterOptions} parsing from {@link BackendOptions}. */
class RoasterOptionsTest {

  private static BackendOptions options(String mode, String profile) {
    return key ->
        switch (key) {
          case RoasterOptions.FORMATTING_MODE_KEY -> Optional.ofNullable(mode);
          case RoasterOptions.FORMATTER_PROFILE_KEY -> Optional.ofNullable(profile);
          default -> Optional.empty();
        };
  }

  @Test
  void defaultsToJdtWhenUnset() {
    RoasterOptions options = RoasterOptions.parse(BackendOptions.EMPTY);
    assertEquals(RoasterFormattingMode.JDT, options.formattingMode());
    assertNull(options.formatterProfile());
  }

  @Test
  void parsesModeAndProfile() {
    RoasterOptions options = RoasterOptions.parse(options("lightweight", "my-profile.xml"));
    assertEquals(RoasterFormattingMode.LIGHTWEIGHT, options.formattingMode());
    assertEquals("my-profile.xml", options.formatterProfile());
  }

  @Test
  void modeIsCaseInsensitive() {
    assertEquals(
        RoasterFormattingMode.NONE, RoasterOptions.parse(options("NONE", null)).formattingMode());
    assertEquals(
        RoasterFormattingMode.JDT, RoasterOptions.parse(options("Jdt", null)).formattingMode());
  }

  @Test
  void blankModeFallsBackToJdt() {
    assertEquals(
        RoasterFormattingMode.JDT, RoasterOptions.parse(options("  ", null)).formattingMode());
  }

  @Test
  void invalidModeThrowsNamingAllowedValues() {
    BackendOptions bogus = options("bogus", null);
    IllegalArgumentException ex =
        assertThrows(IllegalArgumentException.class, () -> RoasterOptions.parse(bogus));
    assertTrue(ex.getMessage().contains("'jdt', 'lightweight', 'none'"), ex.getMessage());
    assertTrue(ex.getMessage().contains("bogus"), ex.getMessage());
  }
}
