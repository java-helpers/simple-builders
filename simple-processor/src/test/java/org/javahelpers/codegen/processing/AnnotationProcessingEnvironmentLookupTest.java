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

package org.javahelpers.codegen.processing;

import static com.google.testing.compile.CompilationSubject.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.testing.compile.Compilation;
import java.util.Optional;
import java.util.Set;
import org.javahelpers.codegen.ImportMemberLookup;
import org.javahelpers.codegen.logging.NoOpPerformanceTracker;
import org.javahelpers.codegen.testing.CapturingProcessingLogger;
import org.javahelpers.codegen.testing.CodegenTestUtils;
import org.junit.jupiter.api.Test;

/** Compile-tested accessibility behavior of the annotation-processing import member lookup. */
class AnnotationProcessingEnvironmentLookupTest {

  private static final String FIXTURE =
      """
      package alpha;
      public class Factory {
        public static Object of() {
          return new Object();
        }
        static Object packagePrivate() {
          return new Object();
        }
        private static Object hidden() {
          return new Object();
        }
        public Object instance() {
          return new Object();
        }
      }
      """;

  private static final String INHERITANCE_FIXTURES =
      """
      package alpha;
      public class Base {
        public static Object inherited() {
          return new Object();
        }
      }
      """;

  /** Public static methods are importable; private, package-private and instance methods not. */
  @Test
  void exposesOnlyAccessibleStaticMethods() {
    Compilation compilation =
        CodegenTestUtils.probe(
            (round, processingEnv) -> {
              CapturingProcessingLogger logger = CapturingProcessingLogger.create();
              AnnotationProcessingEnvironment environment =
                  new AnnotationProcessingEnvironment(
                      processingEnv,
                      logger.logger(),
                      new NoOpPerformanceTracker(),
                      logger.logger()::warning);
              ImportMemberLookup lookup = environment.getImportMemberLookup();
              Optional<Set<String>> methods =
                  lookup.findImportableStaticMethods("alpha.Factory", "com.example");
              assertTrue(methods.isPresent(), "fixture type must resolve");
              assertTrue(methods.get().contains("of"), "public static method is importable");
              assertFalse(
                  methods.get().contains("hidden"), "private static method is not importable");
              assertFalse(
                  methods.get().contains("packagePrivate"),
                  "package-private method of another package is not importable");
              assertFalse(
                  methods.get().contains("instance"), "instance methods are not importable");

              Optional<Set<String>> samePackage =
                  lookup.findImportableStaticMethods("alpha.Factory", "alpha");
              assertTrue(
                  samePackage.get().contains("packagePrivate"),
                  "package-private method is importable within the same package");

              assertTrue(
                  lookup.findImportableStaticMethods("alpha.Unknown", "com.example").isEmpty(),
                  "unresolvable types report empty lookup");
            },
            FIXTURE);
    assertThat(compilation).succeededWithoutWarnings();
  }

  /** Inherited static members participate in static-import-on-demand binding. */
  @Test
  void exposesInheritedStaticMethods() {
    Compilation compilation =
        CodegenTestUtils.probe(
            (round, processingEnv) -> {
              CapturingProcessingLogger logger = CapturingProcessingLogger.create();
              AnnotationProcessingEnvironment environment =
                  new AnnotationProcessingEnvironment(
                      processingEnv,
                      logger.logger(),
                      new NoOpPerformanceTracker(),
                      logger.logger()::warning);
              Optional<Set<String>> methods =
                  environment
                      .getImportMemberLookup()
                      .findImportableStaticMethods("alpha.Sub", "com.example");
              assertTrue(methods.isPresent(), "subtype must resolve");
              assertEquals(
                  Set.of("inherited"), methods.get(), "inherited static method is importable");
            },
            INHERITANCE_FIXTURES,
            """
            package alpha;
            public class Sub extends Base {
            }
            """);
    assertThat(compilation).succeededWithoutWarnings();
  }

  /**
   * Package type lookup exposes public types and filters package-private types by usage package.
   */
  @Test
  void exposesPackageTypesByUsagePackage() {
    Compilation compilation =
        CodegenTestUtils.probe(
            (round, processingEnv) -> {
              CapturingProcessingLogger logger = CapturingProcessingLogger.create();
              AnnotationProcessingEnvironment environment =
                  new AnnotationProcessingEnvironment(
                      processingEnv,
                      logger.logger(),
                      new NoOpPerformanceTracker(),
                      logger.logger()::warning);

              Optional<Set<String>> types =
                  environment
                      .getImportTypeLookup()
                      .findImportablePackageTypes("alpha", "com.example");
              assertTrue(types.isPresent(), "package must resolve");
              assertTrue(types.get().contains("Factory"), "public type is importable");
              assertFalse(
                  types.get().contains("PackagePrivateType"),
                  "package-private type of another package is not importable");

              Optional<Set<String>> samePackage =
                  environment.getImportTypeLookup().findImportablePackageTypes("alpha", "alpha");
              assertTrue(
                  samePackage.get().contains("PackagePrivateType"),
                  "package-private type is importable within the same package");

              assertTrue(
                  environment
                      .getImportTypeLookup()
                      .findImportablePackageTypes("unknown.package", "com.example")
                      .isEmpty(),
                  "unresolvable packages report empty lookup");
            },
            FIXTURE,
            """
            package alpha;
            class PackagePrivateType {
            }
            """);
    assertThat(compilation).succeededWithoutWarnings();
  }
}
