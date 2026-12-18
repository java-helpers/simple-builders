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

import static org.javahelpers.codegen.testing.FormatterProfileTestUtils.createFormatterProfile;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;
import org.javahelpers.codegen.testing.CapturingProcessingLogger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Unit tests for {@link RoasterSourceFormatter}.
 *
 * <p>Tests cover:
 *
 * <ul>
 *   <li>{@code lightweightFormat()} edge cases: tab conversion, blank line collapsing, javadoc
 *       fixup, concatenated import/javadoc splitting
 *   <li>{@code format()} dispatch logic for NONE, LIGHTWEIGHT, and JDT modes
 *   <li>Fallback behavior when JDT formatter profile is unavailable
 * </ul>
 */
class RoasterSourceFormatterTest {

  /** Minimal compilable input used when a test only needs to trigger profile initialization. */
  private static final String TESTDATA_CODE = "class A {}";

  private RoasterSourceFormatter createFormatter(RoasterFormattingMode mode) {
    return new RoasterSourceFormatter(CapturingProcessingLogger.create().logger(), mode);
  }

  @Test
  void format_noneMode_returnsRawSourceUnchanged() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.NONE);
    // Input is intentionally misformatted so that any active formatter would change it;
    // NONE mode must return it verbatim.
    String raw =
        """
        package   test;
        public    class   Foo   {
        }""";
    assertEquals(raw, formatter.format(raw));
  }

  @Test
  void lightweightFormat_convertsTabsToSpaces() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String input =
        """
        package test;
        public class Foo {
        \tpublic void bar() {
        \t\treturn;
        \t}
        }
        """;
    String result = formatter.lightweightFormat(input);
    assertFalse(result.contains("\t"), "No tabs should remain in output");
    String expected =
        """
        package test;
        public class Foo {
          public void bar() {
            return;
          }
        }
        """;
    assertEquals(expected, result);
  }

  @Test
  void lightweightFormat_collapsesConsecutiveBlankLines() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String input =
        """
        package test;



        public class Foo {
        }
        """;
    String result = formatter.lightweightFormat(input);
    long blankCount = result.lines().filter(String::isBlank).count();
    assertEquals(1, blankCount, "Multiple consecutive blank lines should collapse to 1");
  }

  @Test
  void lightweightFormat_preservesSingleBlankLine() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String input =
        """
        package test;

        public class Foo {
        }
        """;
    String result = formatter.lightweightFormat(input);
    long blankCount = result.lines().filter(String::isBlank).count();
    assertEquals(1, blankCount, "Single blank line should be preserved");
  }

  @ParameterizedTest(name = "{2}")
  @MethodSource("javadocFormattingCases")
  void lightweightFormat_javadocFormatting(String input, String expected, String description) {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String result = formatter.lightweightFormat(input);
    assertEquals(expected, result.strip(), "Case: " + description);
  }

  static Stream<Arguments> javadocFormattingCases() {
    return Stream.of(
        // Multi-line javadoc: body lines get ' * ' prefix, blank lines get ' *'
        Arguments.of(
            """
            package test;
            /**
            First line.

            Second line.
             */
            public class Foo {
            }
            """,
            """
            package test;
            /**
             * First line.
             *
             * Second line.
             */
            public class Foo {
            }""",
            "multi-line javadoc with blank line gets ' * ' prefixes"),
        // Already-prefixed lines are preserved
        Arguments.of(
            """
            package test;
            /**
             * Already has prefix.
             */
            public class Foo {
            }
            """,
            """
            package test;
            /**
             * Already has prefix.
             */
            public class Foo {
            }""",
            "already-prefixed lines keep ' * ' prefix"),
        // Star-only prefix (no space) is preserved as-is
        Arguments.of(
            """
            package test;
            /**
            *Body line without space.
             */
            public class Foo {
            }
            """,
            """
            package test;
            /**
            *Body line without space.
             */
            public class Foo {
            }""",
            "star-only prefix without space is preserved"),
        // Line ending with */ gets ' * ' prefix
        Arguments.of(
            """
            package test;
            /**
            Some description text */
            public class Foo {
            }
            """,
            """
            package test;
            /**
             * Some description text */
            public class Foo {
            }""",
            "line ending with */ gets ' * ' prefix"),
        // Inline one-line javadoc is preserved as-is
        Arguments.of(
            """
            package test;
            /** This is a one-line javadoc. */
            public class Foo {
            }
            """,
            """
            package test;
            /** This is a one-line javadoc. */
            public class Foo {
            }""",
            "inline one-line javadoc is preserved"),
        Arguments.of(
            """
            package test;
            /** Short. */
            public class Foo {
            }
            """,
            """
            package test;
            /** Short. */
            public class Foo {
            }""",
            "short inline javadoc is preserved"),
        Arguments.of(
            """
            package test;
            /** Multi word inline javadoc with several words. */
            public class Foo {
            }
            """,
            """
            package test;
            /** Multi word inline javadoc with several words. */
            public class Foo {
            }""",
            "multi-word inline javadoc is preserved"),
        // Javadoc tag lines get ' * ' prefix
        Arguments.of(
            """
            package test;
            /**
            Description.
            @param value the value
            @return the result
             */
            public class Foo {
            }
            """,
            """
            package test;
            /**
             * Description.
             * @param value the value
             * @return the result
             */
            public class Foo {
            }""",
            "javadoc tag lines get ' * ' prefix"),
        // Multiple javadoc blocks at different indentation levels
        Arguments.of(
            """
            package test;
            /**
            Class-level javadoc.
             */
            public class Foo {
              /**
              Method javadoc.
              */
              public void bar() {
              }
            }
            """,
            """
            package test;
            /**
             * Class-level javadoc.
             */
            public class Foo {
              /**
               * Method javadoc.
              */
              public void bar() {
              }
            }""",
            "multiple javadoc blocks at different indentation levels"),
        // Javadoc inside a method gets indented to match enclosing member
        Arguments.of(
            """
            package test;
            public class Foo {
              /**
              Body line.
              */
              public void bar() {
              }
            }
            """,
            """
            package test;
            public class Foo {
              /**
               * Body line.
              */
              public void bar() {
              }
            }""",
            "javadoc body lines indented to match enclosing member"),
        // Concatenated import and javadoc are split into separate lines
        Arguments.of(
            """
            package test;import java.util.List;/**
             * This is a javadoc.
             */
            public class Foo {
            }
            """,
            """
            package test;
            import java.util.List;
            /**
             * This is a javadoc.
             */
            public class Foo {
            }""",
            "concatenated import and javadoc are split"));
  }

  @Test
  void lightweightFormat_handlesEmptyInput() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String result = formatter.lightweightFormat("");
    assertEquals("", result, "Empty input should produce empty output");
  }

  @Test
  void lightweightFormat_handlesMixedTabsAndSpaces() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String input =
        """
        package test;
        public class Foo {
        \t  public void bar() {
        \t  \treturn;
        \t  }
        }
        """;
    String result = formatter.lightweightFormat(input);
    assertTrue(
        result.contains("    public void bar()"),
        "Mixed tab+space indentation should be converted (tab=2 spaces, then existing spaces)");
    assertFalse(result.contains("\t"), "No tabs should remain in output");
  }

  @Test
  void lightweightFormat_splitsConcatenatedImportAndClassDeclaration() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String input =
        """
        package test;
        import java.util.List;public class Foo {
          private List<String> items;
        }
        """;
    String result = formatter.lightweightFormat(input);
    String[] lines = result.split("\n", -1);
    int importIdx = -1;
    int classIdx = -1;
    for (int i = 0; i < lines.length; i++) {
      if (lines[i].equals("import java.util.List;")) {
        importIdx = i;
      }
      if (lines[i].equals("public class Foo {")) {
        classIdx = i;
      }
    }
    assertTrue(importIdx >= 0, "Import should be on its own line");
    assertTrue(classIdx >= 0, "Class declaration should be on its own line");
    assertEquals(
        importIdx + 1,
        classIdx,
        "Class declaration should be on the line immediately after the import");
  }

  @Test
  void lightweightFormat_splitsConcatenatedClosingBraces() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String input =
        """
        package test;
        public class Foo {
          public void bar() {
            return;
          } }""";
    String result = formatter.lightweightFormat(input);
    String[] lines = result.split("\n", -1);
    int methodCloseIdx = -1;
    int classCloseIdx = -1;
    for (int i = 0; i < lines.length; i++) {
      if (lines[i].equals("  }")) {
        methodCloseIdx = i;
      }
      if (lines[i].equals("}")) {
        classCloseIdx = i;
      }
    }
    assertTrue(methodCloseIdx >= 0, "Method closing brace should be on its own line");
    assertTrue(classCloseIdx >= 0, "Class closing brace should be on its own line");
    assertEquals(
        methodCloseIdx + 1,
        classCloseIdx,
        "Class closing brace should be on the line immediately after method closing brace");
  }

  @Test
  void lightweightFormat_splitsConcatenatedPackageAndImport() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String input =
        """
        package test;import java.util.List;
        public class Foo {
        }
        """;
    String result = formatter.lightweightFormat(input);
    String[] lines = result.split("\n", -1);
    int pkgIdx = -1;
    int importIdx = -1;
    for (int i = 0; i < lines.length; i++) {
      if (lines[i].equals("package test;")) {
        pkgIdx = i;
      }
      if (lines[i].equals("import java.util.List;")) {
        importIdx = i;
      }
    }
    assertTrue(pkgIdx >= 0, "Package declaration should be on its own line");
    assertTrue(importIdx >= 0, "Import should be on its own line");
    assertEquals(
        pkgIdx + 1,
        importIdx,
        "Import should be on the line immediately after package declaration");
  }

  @Test
  void lightweightFormat_splitsTripleConcatenatedClosingBraces() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String input =
        """
        package test;
        public class Foo {
          public void bar() {
            if (true) {
              return;
            } } }""";
    String result = formatter.lightweightFormat(input);
    // After splitting, each brace ends up on its own line. The first brace
    // retains its original indentation; subsequent braces are stripped to bare "}".
    String[] lines = result.split("\n", -1);
    assertTrue(lines.length >= 3, "Should have at least 3 lines for 3 closing braces");
    assertTrue(
        lines[lines.length - 3].endsWith("}"), "Third-to-last line should end with closing brace");
    assertEquals(
        "}", lines[lines.length - 2], "Second-to-last line should be a bare closing brace");
    assertEquals("}", lines[lines.length - 1], "Last line should be a bare closing brace");
  }

  @Test
  void lightweightFormat_splitsConcatenatedImportAndJavadocWithPrecedingLine() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String input =
        """
        package test;
        import java.util.List;/**
         * Test javadoc.
         */
        public class Foo {
        }
        """;
    String result = formatter.lightweightFormat(input);
    String expected =
        """
        import java.util.List;
        /**""";
    assertTrue(
        result.contains(expected),
        "Concatenated import and javadoc should be split into separate lines with newline between");
  }

  @Test
  void format_lightweightMode_usesLightweightFormat() {
    RoasterSourceFormatter formatter = createFormatter(RoasterFormattingMode.LIGHTWEIGHT);
    String input =
        """
        package test;
        \tpublic class Foo {
        }
        """;
    String result = formatter.format(input);
    assertFalse(result.contains("\t"), "LIGHTWEIGHT mode should convert tabs");
  }

  @Test
  void format_noneMode_doesNotConvertTabs() {
    CapturingProcessingLogger capturing = CapturingProcessingLogger.createDebugEnabled();
    RoasterSourceFormatter formatter =
        new RoasterSourceFormatter(
            capturing.logger(), RoasterFormattingMode.NONE, "nonexistent-profile.xml");
    String input =
        """
        package test;
        \tpublic class Foo {
        }
        """;
    String result = formatter.format(input);
    assertTrue(result.contains("\t"), "NONE mode should preserve tabs");
    capturing.assertMessage("OTHER: [DEBUG] Source formatting is disabled.");
    assertTrue(
        capturing.messages().stream().noneMatch(m -> m.startsWith("WARNING")),
        "NONE mode must not attempt to load a formatter profile");
  }

  @Test
  void format_jdtMode_withProfile_producesFormattedOutput() {
    CapturingProcessingLogger capturing = CapturingProcessingLogger.createDebugEnabled();
    RoasterSourceFormatter formatter =
        new RoasterSourceFormatter(capturing.logger(), RoasterFormattingMode.JDT);
    String input =
        """
        package test;
        \tpublic class Foo {
        }
        """;
    String result = formatter.format(input);
    assertNotNull(result, "Format should always return a non-null string");
    capturing.assertMessage(
        "OTHER: [DEBUG] Using JDT source formatting with Eclipse formatter profile 'eclipse-java-format.xml'.");
  }

  @Test
  void constructor_lightweightMode_missingProfile_noFallbackWarning() {
    CapturingProcessingLogger capturing = CapturingProcessingLogger.createDebugEnabled();
    new RoasterSourceFormatter(
            capturing.logger(), RoasterFormattingMode.LIGHTWEIGHT, "nonexistent-profile.xml")
        .format(TESTDATA_CODE);
    capturing.assertMessage("OTHER: [DEBUG] Using lightweight source formatting.");
  }

  @Test
  void constructor_missingProfile_logsProfileNotFoundWarning() {
    CapturingProcessingLogger capturing = CapturingProcessingLogger.create();
    new RoasterSourceFormatter(
            capturing.logger(), RoasterFormattingMode.JDT, "nonexistent-profile.xml")
        .format(TESTDATA_CODE);
    capturing.assertMessage(
        "WARNING: Eclipse formatter profile 'nonexistent-profile.xml' was not found as a file or classpath resource; falling back to the bundled profile.");
  }

  @Test
  void constructor_fileSystemProfile_isUsedForFormatting(@TempDir Path tempDir) throws IOException {
    Path profilePath =
        createFormatterProfile(
            tempDir,
            Map.of(
                "org.eclipse.jdt.core.formatter.tabulation.char", "tab",
                "org.eclipse.jdt.core.formatter.tabulation.size", "4"));

    CapturingProcessingLogger capturing = CapturingProcessingLogger.createDebugEnabled();
    RoasterSourceFormatter formatter =
        new RoasterSourceFormatter(
            capturing.logger(), RoasterFormattingMode.JDT, profilePath.toString());
    RoasterSourceFormatter defaultFormatter = createFormatter(RoasterFormattingMode.JDT);
    String input =
        """
        package test;
        \tpublic class Foo {
        \tpublic void bar() {
        \t}
        }
        """;
    String result = formatter.format(input);
    String defaultResult = defaultFormatter.format(input);
    assertTrue(result.contains("\t"), "Custom tab profile should produce tab indentation");
    assertFalse(defaultResult.contains("\t"), "Bundled profile should produce spaces");
    capturing.assertMessage(
        "OTHER: [DEBUG] Using JDT source formatting with Eclipse formatter profile '"
            + profilePath
            + "'.");
  }

  @Test
  void constructor_classpathProfile_explicitDefaultName_noWarning() {
    CapturingProcessingLogger capturing = CapturingProcessingLogger.createDebugEnabled();
    new RoasterSourceFormatter(
            capturing.logger(),
            RoasterFormattingMode.JDT,
            RoasterSourceFormatter.DEFAULT_FORMATTER_PROFILE_RESOURCE)
        .format(TESTDATA_CODE);
    capturing.assertMessage(
        "OTHER: [DEBUG] Using JDT source formatting with Eclipse formatter profile 'eclipse-java-format.xml'.");
  }

  @Test
  void constructor_missingProfile_fallsBackToBundledProfile() {
    CapturingProcessingLogger capturing = CapturingProcessingLogger.createDebugEnabled();
    RoasterSourceFormatter formatter =
        new RoasterSourceFormatter(
            capturing.logger(), RoasterFormattingMode.JDT, "does/not/exist.xml");
    String input =
        """
        package test;
        \tpublic class Foo {
        \t}
        """;
    String result = formatter.format(input);
    capturing.assertMessage(
        "WARNING:      Eclipse formatter profile 'does/not/exist.xml' was not found as a file or classpath resource; falling back to the bundled profile.");
    capturing.assertMessage(
        "OTHER: [DEBUG] Using JDT source formatting with Eclipse formatter profile 'eclipse-java-format.xml'.");
    assertFalse(result.contains("\t"), "Bundled profile should produce spaces");
  }

  @Test
  void constructor_blankProfile_usesBundledDefault() {
    CapturingProcessingLogger capturing = CapturingProcessingLogger.createDebugEnabled();
    new RoasterSourceFormatter(capturing.logger(), RoasterFormattingMode.JDT, "  ")
        .format(TESTDATA_CODE);
    capturing.assertMessage(
        "OTHER: [DEBUG] Using JDT source formatting with Eclipse formatter profile 'eclipse-java-format.xml'.");
  }

  @Test
  void constructor_malformedProfile_logsLoadFailureWarning() {
    CapturingProcessingLogger capturing = CapturingProcessingLogger.createDebugEnabled();
    new RoasterSourceFormatter(
            capturing.logger(), RoasterFormattingMode.JDT, "eclipse-java-format-malformed.xml")
        .format(TESTDATA_CODE);
    capturing.assertMessageMatching(
        w ->
            w.startsWith(
                    "WARNING:      Failed to load Eclipse formatter profile 'eclipse-java-format-malformed.xml': ")
                && w.contains("java.io.IOException")
                && w.endsWith("; falling back to the bundled profile."),
        "a 'Failed to load' warning for the malformed formatter profile");
    capturing.assertMessage(
        "OTHER: [DEBUG] Using JDT source formatting with Eclipse formatter profile 'eclipse-java-format.xml'.");
  }
}
