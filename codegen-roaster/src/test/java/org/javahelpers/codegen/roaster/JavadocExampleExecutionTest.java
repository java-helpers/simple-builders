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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.core.GenerationTargetClassDto;
import org.javahelpers.codegen.model.core.GenerationTargetClassDtoBuilder;
import org.javahelpers.codegen.model.method.CodeTemplateDto;
import org.javahelpers.codegen.model.method.CodeTemplateDtoBuilder;
import org.javahelpers.codegen.enums.FormattingMode;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.testing.TestingGenerationEnvironment;
import org.junit.jupiter.api.Test;

/**
 * Executes the examples documented in the builder javadocs verbatim: the documented target of
 * {@link GenerationTargetClassDtoBuilder} is generated and compiled, and the
 * {@link CodeTemplateDtoBuilder} example is resolved to its final template text. Guards the
 * documentation against drifting away from the real API.
 */
class JavadocExampleExecutionTest {

  @Test
  void generationTargetExampleBuildsGeneratesAndCompiles() throws Exception {
    // verbatim example from the GenerationTargetClassDtoBuilder javadoc
    GenerationTargetClassDto result =
        GenerationTargetClassDtoBuilder.create()
            .typeName("org.example", "PersonDto")
            .classAccessModifier(AccessModifier.PUBLIC)
            .classField(field -> field.fieldName("name").fieldType(String.class))
            .method(
                method ->
                    method
                        .methodName("getName")
                        .returnType(String.class)
                        .code("return this.name;"))
            .build();

    // the documented target must generate and compile
    TestingGenerationEnvironment env = TestingGenerationEnvironment.create();
    new RoasterCodeGenerator(env)
        .generateClass(result, new RoasterSourceFormatter(env.getLogger(), FormattingMode.NONE));
    String source = env.generatedSource();
    assertTrue(source.contains("class PersonDto"), () -> source);
    compile(source, "PersonDto");
  }

  @Test
  void codeTemplateExampleResolvesToDocumentedOutput() {
    // verbatim example from the CodeTemplateDtoBuilder javadoc
    CodeTemplateDto result =
        CodeTemplateDtoBuilder.create()
            .codeFormat("return new $type:T($arg:N);")
            .codeArgument("type", new TypeName("org.example", "PersonDto"))
            .codeArgument("arg", "name")
            .build();

    String resolved = RoasterMapper.resolveCodeTemplate(result, Set.of());
    assertEquals("return new PersonDto(name);", resolved);
  }

  private static void compile(String source, String className) throws Exception {
    java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("example-compile");
    java.nio.file.Path sourceFile = dir.resolve(className + ".java");
    java.nio.file.Files.writeString(sourceFile, source);
    javax.tools.JavaCompiler compiler = javax.tools.ToolProvider.getSystemJavaCompiler();
    javax.tools.DiagnosticCollector<javax.tools.JavaFileObject> diagnostics =
        new javax.tools.DiagnosticCollector<>();
    boolean ok;
    try (javax.tools.StandardJavaFileManager fileManager =
        compiler.getStandardFileManager(diagnostics, null, null)) {
      ok =
          compiler
              .getTask(
                  null,
                  fileManager,
                  diagnostics,
                  null,
                  null,
                  fileManager.getJavaFileObjects(sourceFile.toFile()))
              .call();
    }
    assertTrue(
        ok,
        () ->
            """
            %s
            --- source ---
            %s"""
                .formatted(
                    diagnostics.getDiagnostics().stream()
                        .map(Object::toString)
                        .collect(java.util.stream.Collectors.joining("\n")),
                    source));
  }
}
