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

package org.javahelpers.simple.builders.processor;

import static com.google.testing.compile.CompilationSubject.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.testing.compile.Compilation;
import javax.tools.JavaFileObject;
import org.javahelpers.codegen.testing.ProcessorAsserts;
import org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils;
import org.junit.jupiter.api.Test;

/**
 * Compile-level tests for issue #518: recognition of explicitly marked existing builders via
 * {@code @BuilderImplementation}, their validation, precedence and the exclusion of builder types
 * as generation targets.
 */
class MarkedBuilderRecognitionTest {

  @Test
  void annotatedBuilderWithNonDefaultNameIsUsedInOtherBuilders() {
    Compilation compilation =
        ProcessorTestUtils.createCompiler()
            .compile(
                consumingDto("ConsumingDto"),
                libraryDto(),
                annotatedMarkedBuilder("CustomFactory"));
    assertThat(compilation).succeeded();
    String generated = ProcessorTestUtils.loadGeneratedSource(compilation, "ConsumingDtoBuilder");
    // The explicitly marked builder is used for the nested consumer helper despite its
    // non-default name - the marker, not the naming convention, drives the resolution
    ProcessorAsserts.assertContaining(generated, "CustomFactory");
    ProcessorAsserts.assertContaining(generated, "new CustomFactory(this.referenced.value())");
  }

  @Test
  void markedBuilderWinsOverSuffixBasedAccidentalMatch() {
    JavaFileObject suffixCandidate =
        ProcessorTestUtils.forSource(
            """
            package lib;
            public class LibraryDtoBuilder {
              private LibraryDto value;
              public LibraryDtoBuilder() {}
              public LibraryDtoBuilder(LibraryDto value) { this.value = value; }
              public LibraryDto build() { return value != null ? value : new LibraryDto(); }
            }
            """);
    Compilation compilation =
        ProcessorTestUtils.createCompiler()
            .compile(
                consumingDto("ConsumingDto"),
                libraryDto(),
                annotatedMarkedBuilder("CustomFactory"),
                suffixCandidate);
    assertThat(compilation).succeeded();
    String generated = ProcessorTestUtils.loadGeneratedSource(compilation, "ConsumingDtoBuilder");
    ProcessorAsserts.assertContaining(generated, "new CustomFactory(this.referenced.value())");
    ProcessorAsserts.assertNotContaining(generated, "LibraryDtoBuilder");
  }

  @Test
  void contractViolatingBuilderIsRejectedWithDiagnosticNamingTheCapability() {
    JavaFileObject violating =
        ProcessorTestUtils.forSource(
            """
            package lib;
            import org.javahelpers.simple.builders.core.annotations.BuilderImplementation;
            @BuilderImplementation(forClass = LibraryDto.class)
            public class ViolatingBuilder {
              private ViolatingBuilder(String required) {}
              public LibraryDto build() { return new LibraryDto(); }
            }
            """);
    Compilation compilation =
        ProcessorTestUtils.createCompiler()
            .compile(consumingDto("ConsumingDto"), libraryDto(), violating);
    assertThat(compilation).succeeded();
    assertThat(compilation).hadWarningContainingMatch("no public way to create an empty instance");
    String generated = ProcessorTestUtils.loadGeneratedSource(compilation, "ConsumingDtoBuilder");
    ProcessorAsserts.assertNotContaining(generated, "ViolatingBuilder");
  }

  @Test
  void multipleValidMarkedBuildersProduceDeterministicDiagnosticAndNoneIsUsed() {
    Compilation compilation =
        ProcessorTestUtils.createCompiler()
            .compile(
                consumingDto("ConsumingDto"),
                libraryDto(),
                annotatedMarkedBuilder("FirstFactory"),
                annotatedMarkedBuilder("SecondFactory"));
    assertThat(compilation).succeeded();
    assertThat(compilation)
        .hadWarningContainingMatch(
            "Multiple explicitly marked builders found for 'lib.LibraryDto': lib.FirstFactory, lib.SecondFactory");
    String generated = ProcessorTestUtils.loadGeneratedSource(compilation, "ConsumingDtoBuilder");
    ProcessorAsserts.assertNotContaining(generated, "FirstFactory");
    ProcessorAsserts.assertNotContaining(generated, "SecondFactory");
  }

  @Test
  void builderTypeAnnotatedWithSimpleBuilderIsNotAGenerationTarget() {
    JavaFileObject markedTarget =
        ProcessorTestUtils.forSource(
            """
            package test;
            import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
            import org.javahelpers.simple.builders.core.annotations.BuilderImplementation;
            import lib.LibraryDto;
            @SimpleBuilder
            @BuilderImplementation(forClass = LibraryDto.class)
            public class MarkedAsBuilder {
              public MarkedAsBuilder() {}
              public LibraryDto build() { return new LibraryDto(); }
            }
            """);
    Compilation compilation =
        ProcessorTestUtils.createCompiler().compile(markedTarget, libraryDto());
    assertThat(compilation).succeeded();
    assertThat(compilation)
        .hadWarningContainingMatch("builders are excluded from builder generation");
    assertTrue(
        compilation.generatedFiles().stream()
            .noneMatch(file -> file.getName().endsWith("MarkedAsBuilderBuilder.java")));
  }

  @Test
  void explicitSimpleBuilderForEntryNamingBuilderProducesDiagnostic() {
    JavaFileObject holder =
        ProcessorTestUtils.forSource(
            """
            package test;
            import org.javahelpers.simple.builders.core.annotations.SimpleBuilderFor;
            import lib.CustomFactory;
            @SimpleBuilderFor(CustomFactory.class)
            public class Holder {}
            """);
    Compilation compilation =
        ProcessorTestUtils.createCompiler()
            .compile(holder, libraryDto(), annotatedMarkedBuilder("CustomFactory"));
    assertThat(compilation).succeeded();
    assertThat(compilation)
        .hadWarningContainingMatch("explicitly marked as a builder and builders are excluded");
    assertTrue(
        compilation.generatedFiles().stream()
            .noneMatch(file -> file.getName().endsWith("CustomFactoryBuilder.java")));
  }

  @Test
  void generationIsSkippedWhenManualMarkedBuilderExistsForTarget() {
    JavaFileObject annotatedTarget =
        ProcessorTestUtils.forSource(
            """
            package test;
            import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
            @SimpleBuilder
            public class DirectDto { public DirectDto() {} }
            """);
    JavaFileObject manualBuilder =
        ProcessorTestUtils.forSource(
            """
            package lib;
            import org.javahelpers.simple.builders.core.annotations.BuilderImplementation;
            import test.DirectDto;
            @BuilderImplementation(forClass = DirectDto.class)
            public class DirectDtoManualBuilder {
              public DirectDtoManualBuilder() {}
              public DirectDto build() { return new DirectDto(); }
            }
            """);
    Compilation compilation =
        ProcessorTestUtils.createCompiler().compile(annotatedTarget, manualBuilder);
    assertThat(compilation).succeeded();
    assertThat(compilation).hadWarningContainingMatch("an explicitly marked manual builder exists");
    assertTrue(
        compilation.generatedFiles().stream()
            .noneMatch(file -> file.getName().endsWith("DirectDtoBuilder.java")));
  }

  @Test
  void packagePrivateBuilderTypeIsRejectedEvenWithPublicMembers() {
    JavaFileObject packagePrivate =
        ProcessorTestUtils.forSource(
            """
            package lib;
            import org.javahelpers.simple.builders.core.annotations.BuilderImplementation;
            @BuilderImplementation(forClass = LibraryDto.class)
            class HiddenFactory {
              private LibraryDto value;
              public HiddenFactory() {}
              public HiddenFactory(LibraryDto value) { this.value = value; }
              public LibraryDto build() { return value != null ? value : new LibraryDto(); }
            }
            """);
    Compilation compilation =
        ProcessorTestUtils.createCompiler()
            .compile(consumingDto("ConsumingDto"), libraryDto(), packagePrivate);
    assertThat(compilation).succeeded();
    // even with public members, a package-private builder type is unreachable from generated
    // builders in other packages - the diagnostic names the missing type visibility
    assertThat(compilation).hadWarningContainingMatch("is not public");
    String generated = ProcessorTestUtils.loadGeneratedSource(compilation, "ConsumingDtoBuilder");
    ProcessorAsserts.assertNotContaining(generated, "HiddenFactory");
  }

  private static JavaFileObject consumingDto(String className) {
    return ProcessorTestUtils.forSource(
        """
        package test;
        import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
        import lib.LibraryDto;
        @SimpleBuilder
        public class %s {
          private LibraryDto referenced;
          public LibraryDto getReferenced() { return referenced; }
          public void setReferenced(LibraryDto referenced) { this.referenced = referenced; }
        }
        """
            .formatted(className));
  }

  private static JavaFileObject libraryDto() {
    return ProcessorTestUtils.forSource(
        """
        package lib;
        public class LibraryDto { public LibraryDto() {} }
        """);
  }

  private static JavaFileObject annotatedMarkedBuilder(String builderName) {
    return ProcessorTestUtils.forSource(
        """
        package lib;
        import org.javahelpers.simple.builders.core.annotations.BuilderImplementation;
        @BuilderImplementation(forClass = LibraryDto.class)
        public class %s {
          private LibraryDto value;
          public %s() {}
          public %s(LibraryDto value) { this.value = value; }
          public LibraryDto build() { return value != null ? value : new LibraryDto(); }
        }
        """
            .formatted(builderName, builderName, builderName));
  }
}
