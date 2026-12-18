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
import static org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils.createCompiler;
import static org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils.simpleBuilderClass;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.testing.compile.Compilation;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;
import javax.tools.JavaFileObject;
import org.junit.jupiter.api.Test;

/**
 * Tests for the processor-level {@code simplebuilder.skip} switch (issue #512): when set, the
 * processor generates nothing, emits no validation diagnostics, logs exactly one note and claims no
 * annotations so other processors keep working.
 */
class SkipOptionTest {

  private static final String PACKAGE = "pkg.skip";

  private JavaFileObject dto() {
    return simpleBuilderClass(
        PACKAGE,
        "SkippedDto",
        """
        private String name;
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        """);
  }

  @Test
  void skipTrue_generatesNothing_andLogsOneNote() {
    Compilation compilation =
        createCompiler().withOptions("-Asimplebuilder.skip=true").compile(dto());

    assertThat(compilation).succeeded();
    assertTrue(compilation.generatedSourceFile(PACKAGE + ".SkippedDtoBuilder").isEmpty());
    long notes =
        compilation.notes().stream()
            .filter(d -> d.getMessage(null).contains("skipped (simplebuilder.skip=true)"))
            .count();
    assertEquals(1, notes, "exactly one skip note");
  }

  @Test
  void skipTrue_suppressesValidationDiagnostics() {
    // a hand-written builder colliding with the generated one normally fails generation; with the
    // processor switched off not even that diagnostic may appear
    JavaFileObject colliding =
        com.google.testing.compile.JavaFileObjects.forSourceLines(
            PACKAGE + ".SkippedDtoBuilder",
            "package " + PACKAGE + ";",
            "public class SkippedDtoBuilder {}");
    Compilation compilation =
        createCompiler().withOptions("-Asimplebuilder.skip=true").compile(dto(), colliding);

    assertThat(compilation).succeeded();
    assertThat(compilation).hadWarningCount(0);
  }

  @Test
  void skipTrue_leavesAnnotationsForOtherProcessors() {
    AtomicBoolean sawSimpleBuilder = new AtomicBoolean();
    Compilation compilation =
        createCompiler(
                new BuilderProcessor(),
                new AbstractProcessor() {
                  @Override
                  public Set<String> getSupportedAnnotationTypes() {
                    return Set.of("org.javahelpers.simple.builders.core.annotations.SimpleBuilder");
                  }

                  @Override
                  public SourceVersion getSupportedSourceVersion() {
                    return SourceVersion.latestSupported();
                  }

                  @Override
                  public boolean process(
                      Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
                    if (!roundEnv.processingOver() && !annotations.isEmpty()) {
                      sawSimpleBuilder.set(true);
                    }
                    return false;
                  }
                })
            .withOptions("-Asimplebuilder.skip=true")
            .compile(dto());

    assertThat(compilation).succeeded();
    assertTrue(sawSimpleBuilder.get(), "second processor must still see @SimpleBuilder");
  }

  @Test
  void skipUnset_generatesNormally() {
    Compilation compilation = createCompiler().compile(dto());

    assertThat(compilation).succeeded();
    assertTrue(compilation.generatedSourceFile(PACKAGE + ".SkippedDtoBuilder").isPresent());
  }

  @Test
  void skipFalse_generatesNormally() {
    Compilation compilation =
        createCompiler().withOptions("-Asimplebuilder.skip=false").compile(dto());

    assertThat(compilation).succeeded();
    assertTrue(compilation.generatedSourceFile(PACKAGE + ".SkippedDtoBuilder").isPresent());
  }

  @Test
  void invalidValue_isCompileError_namingAllowedValues() {
    Compilation compilation =
        createCompiler().withOptions("-Asimplebuilder.skip=maybe").compile(dto());

    assertThat(compilation).failed();
    assertThat(compilation).hadErrorContaining("Invalid value 'maybe' for simplebuilder.skip");
    assertThat(compilation).hadErrorContaining("'true' and 'false'");
  }
}
