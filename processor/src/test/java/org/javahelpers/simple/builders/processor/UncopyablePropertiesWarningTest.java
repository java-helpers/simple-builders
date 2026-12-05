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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.testing.compile.Compilation;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import org.javahelpers.simple.builders.core.annotations.IgnoreInBuilder;
import org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils;
import org.junit.jupiter.api.Test;

/** Compile-warning behavior for properties that copy construction cannot transfer. */
class UncopyablePropertiesWarningTest {

  /** Fully readable properties do not produce a copy warning. */
  @Test
  void copyablePropertiesNoWarning() {
    Compilation compilation =
        ProcessorTestUtils.compile(
            ProcessorTestUtils.simpleBuilderClass(
                "test",
                "CopyableDto",
                """
                    private String name;
                    private int age;
                    public String getName() { return name; }
                    public void setName(String name) { this.name = name; }
                    public int getAge() { return age; }
                    public void setAge(int age) { this.age = age; }
                """));

    assertThat(compilation).succeeded();
    assertEquals(0, copyWarnings(compilation));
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
    assertTrue(warning.contains("cannot copy 4 properties"), warning);
    assertTrue(warning.contains("writeOnly"), warning);
    assertTrue(warning.contains("optionalValue"), warning);
    assertTrue(warning.contains("ignored"), warning);
    assertTrue(warning.contains("getterOnly"), warning);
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
