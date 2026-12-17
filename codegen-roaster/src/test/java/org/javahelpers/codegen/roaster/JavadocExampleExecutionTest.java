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

import static com.google.testing.compile.CompilationSubject.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.testing.compile.JavaFileObjects;
import java.nio.file.Path;
import java.util.Set;
import org.javahelpers.codegen.enums.FormattingMode;
import org.javahelpers.codegen.model.core.GenerationTargetClassDto;
import org.javahelpers.codegen.model.core.GenerationTargetClassDtoBuilder;
import org.javahelpers.codegen.model.method.CodeTemplateDto;
import org.javahelpers.codegen.model.method.CodeTemplateDtoBuilder;
import org.javahelpers.codegen.model.method.MethodCodeDto;
import org.javahelpers.codegen.model.method.MethodCodeDtoBuilder;
import org.javahelpers.codegen.testing.CodegenTestUtils;
import org.javahelpers.codegen.testing.TestingGenerationEnvironment;
import org.junit.jupiter.api.Test;

/**
 * Executes the examples documented in the builder javadocs verbatim: the documented target of
 * {@link GenerationTargetClassDtoBuilder} is generated and compiled, and the {@link
 * CodeTemplateDtoBuilder} example is resolved to its final template text. Guards the documentation
 * against drifting away from the real API.
 */
class JavadocExampleExecutionTest {

  @Test
  void generationTargetExampleBuildsGeneratesAndCompiles() throws Exception {
    GenerationTargetClassDto result =
        executeExample(GenerationTargetClassDtoBuilder.class, GenerationTargetClassDto.class);

    TestingGenerationEnvironment env = TestingGenerationEnvironment.create();
    new RoasterCodeGenerator(env)
        .generateClass(result, new RoasterSourceFormatter(env.getLogger(), FormattingMode.NONE));
    String source = env.generatedSource();
    assertThat(
            CodegenTestUtils.createCompiler()
                .withOptions("-proc:none", "--release", "17")
                .compile(JavaFileObjects.forSourceString("org.example.PersonDto", source)))
        .succeeded();
  }

  @Test
  void codeTemplateExampleResolvesToDocumentedOutput() throws Exception {
    CodeTemplateDto result = executeExample(CodeTemplateDtoBuilder.class, CodeTemplateDto.class);

    String resolved = RoasterMapper.resolveCodeTemplate(result, Set.of());
    assertEquals(
        """
        return new PersonDto(name);""",
        resolved);
  }

  @Test
  void methodCodeExampleResolvesToDocumentedOutput() throws Exception {
    MethodCodeDto result = executeExample(MethodCodeDtoBuilder.class, MethodCodeDto.class);
    assertEquals(
        """
        this.name = name;""",
        RoasterMapper.resolveCodeTemplate(result, Set.of()));
  }

  private static <T> T executeExample(Class<?> builder, Class<T> resultType) throws Exception {
    return CodegenTestUtils.executeJavadocExample(
        Path.of("..", "codegen-core", "src", "main", "java")
            .resolve("%s.java".formatted(builder.getName().replace('.', '/'))),
        resultType);
  }
}
