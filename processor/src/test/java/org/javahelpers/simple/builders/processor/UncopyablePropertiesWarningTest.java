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
import static org.javahelpers.codegen.testing.ProcessorAsserts.assertNotContaining;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.testing.compile.Compilation;
import com.google.testing.compile.JavaFileObjects;
import java.util.stream.Stream;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import org.javahelpers.simple.builders.core.annotations.IgnoreInBuilder;
import org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Compile-warning behavior for properties that copy construction cannot transfer. */
class UncopyablePropertiesWarningTest {

  /** Copyable property shapes do not produce a copy warning. */
  @ParameterizedTest
  @MethodSource("copyableFixtures")
  void copyablePropertiesNoWarning(String className, String body) {
    Compilation compilation =
        ProcessorTestUtils.compile(ProcessorTestUtils.simpleBuilderClass("test", className, body));

    assertThat(compilation).succeeded();
    assertEquals(0, copyWarnings(compilation));
  }

  @ParameterizedTest
  @MethodSource("copyableFixtures")
  void copyablePropertiesNoWarningWhenWithInterfaceDisabled(String className, String body) {
    Compilation compilation =
        ProcessorTestUtils.createCompiler()
            .withOptions("-Asimplebuilder.generateWithInterface=DISABLED")
            .compile(ProcessorTestUtils.simpleBuilderClass("test", className, body));

    assertThat(compilation).succeeded();
    assertEquals(0, copyWarnings(compilation));
  }

  @Test
  void warnsWhenWithInterfaceDisabledButCopyConstructorLosesProperties() {
    Compilation compilation =
        ProcessorTestUtils.compile(
            JavaFileObjects.forSourceString(
                "test.DisabledWithDto",
                """
                package test;
                import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
                import org.javahelpers.simple.builders.core.enums.OptionState;
                @SimpleBuilder(options = @SimpleBuilder.Options(generateWithInterface = OptionState.DISABLED))
                public class DisabledWithDto {
                  private String writeOnly;
                  public void setWriteOnly(String value) { this.writeOnly = value; }
                  public String getGetterOnly() { return "state"; }
                  public static DisabledWithDto copy(DisabledWithDto original) {
                    return new DisabledWithDtoBuilder(original).build();
                  }
                }
                """));

    assertThat(compilation).succeeded();
    assertEquals(1, copyWarnings(compilation));
    assertThat(compilation)
        .hadWarningContaining(
            """
            DisabledWithDto: with()/copy constructor cannot copy 2 properties: writeOnly, getterOnly
            """
                .strip());
    assertNotContaining(
        ProcessorTestUtils.loadGeneratedSource(compilation, "DisabledWithDtoBuilder"),
        """
        interface With
        """);
  }

  private static Stream<Arguments> copyableFixtures() {
    return Stream.of(
        Arguments.of(
            "EmptyDto",
            """
            """),
        // fully readable properties
        Arguments.of(
            "CopyableDto",
            """
                private String name;
                private int age;
                public String getName() { return name; }
                public void setName(String name) { this.name = name; }
                public int getAge() { return age; }
                public void setAge(int age) { this.age = age; }
            """));
  }

  /** All uncopyable properties are aggregated into one warning. */
  @Test
  void uncopyablePropertiesOneWarning() {
    JavaFileObject source =
        ProcessorTestUtils.simpleBuilderClassWithImport(
            "test",
            "UncopyableDto",
            IgnoreInBuilder.class,
            """
                private String writeOnly;
                private String optionalValue;
                private String ignored;
                public void setWriteOnly(String value) { this.writeOnly = value; }
                public void setOptionalValue(String value) { this.optionalValue = value; }
                public java.util.Optional<String> getOptionalValue() { return java.util.Optional.ofNullable(optionalValue); }
                public void setIgnored(String value) { this.ignored = value; }
                @IgnoreInBuilder
                public String getIgnored() { return ignored; }
                public String getGetterOnly() { return "state"; }
            """);

    Compilation compilation = ProcessorTestUtils.compile(source);

    assertThat(compilation).succeeded();
    assertEquals(1, copyWarnings(compilation));
    String warning = copyWarningText(compilation);
    // the Optional-returning getter of optionalValue is copyable since #557, so only the
    // write-only, ignored and getter-only properties remain uncopyable
    assertTrue(warning.contains("cannot copy 3 properties"), warning);
    assertTrue(warning.contains("writeOnly"), warning);
    assertTrue(warning.contains("ignored"), warning);
    assertTrue(warning.contains("getterOnly"), warning);
    // optionalValue is copied through its Optional getter (initialValueOf) and does not warn
  }

  /** Explicitly mapped getter and setter serve the same builder property and produce no warning. */
  @Test
  void explicitGetterMappingNoWarning() {
    Compilation compilation =
        ProcessorTestUtils.compile(
            ProcessorTestUtils.simpleBuilderClassWithImport(
                "test",
                "MappedCopyableDto",
                org.javahelpers.simple.builders.core.annotations.BuilderProperty.class,
                """
                    private String name;
                    @BuilderProperty("name")
                    public String readName() { return name; }
                    @BuilderProperty("name")
                    public void writeName(String value) { this.name = value; }
                """));

    assertThat(compilation).succeeded();
    assertEquals(0, copyWarnings(compilation));
  }

  /** Getter-only wrapped-Boolean properties are detected like primitive boolean getters. */
  @Test
  void warnsForGetterOnlyWrappedBooleanProperty() {
    Compilation compilation =
        ProcessorTestUtils.compile(
            ProcessorTestUtils.simpleBuilderClass(
                "test",
                "WrappedBooleanDto",
                """
                    private String name;
                    public String getName() { return name; }
                    public void setName(String name) { this.name = name; }
                    public Boolean isActive() { return Boolean.TRUE; }
                """));

    assertThat(compilation).succeeded();
    assertEquals(1, copyWarnings(compilation));
    assertTrue(copyWarningText(compilation).contains("active"), copyWarningText(compilation));
  }

  /** Ignored getter-only state is intentionally outside the builder and produces no warning. */
  @Test
  void ignoredGetterOnlyStateNoWarning() {
    Compilation compilation =
        ProcessorTestUtils.compile(
            ProcessorTestUtils.simpleBuilderClassWithImport(
                "test",
                "IgnoredGetterDto",
                IgnoreInBuilder.class,
                """
                    private String name;
                    public String getName() { return name; }
                    public void setName(String name) { this.name = name; }
                    @IgnoreInBuilder
                    public String getDerived() { return name + "!"; }
                """));

    assertThat(compilation).succeeded();
    assertEquals(0, copyWarnings(compilation));
  }

  private static long copyWarnings(Compilation compilation) {
    return compilation.diagnostics().stream()
        .filter(d -> d.getKind() == Diagnostic.Kind.WARNING)
        .filter(d -> d.getMessage(null).contains("with()/copy constructor cannot copy"))
        .count();
  }

  private static String copyWarningText(Compilation compilation) {
    return compilation.diagnostics().stream()
        .filter(d -> d.getKind() == Diagnostic.Kind.WARNING)
        .map(d -> d.getMessage(null))
        .filter(message -> message.contains("with()/copy constructor cannot copy"))
        .findFirst()
        .orElse("");
  }
}
