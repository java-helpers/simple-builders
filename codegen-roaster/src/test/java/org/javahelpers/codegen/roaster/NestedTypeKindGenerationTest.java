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

import static org.javahelpers.codegen.model.type.NestedTypeDto.NestedTypeKind.ANNOTATION_TYPE;
import static org.javahelpers.codegen.model.type.NestedTypeDto.NestedTypeKind.ENUM;
import static org.javahelpers.codegen.model.type.NestedTypeDto.NestedTypeKind.RECORD;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.javahelpers.codegen.enums.FormattingMode;
import org.javahelpers.codegen.model.core.GenerationTargetClassDto;
import org.javahelpers.codegen.model.core.GenerationTargetClassDtoBuilder;
import org.javahelpers.codegen.testing.TestingGenerationEnvironment;
import org.junit.jupiter.api.Test;

class NestedTypeKindGenerationTest {

  private static String generate(GenerationTargetClassDto classDef) throws Exception {
    TestingGenerationEnvironment env = TestingGenerationEnvironment.create();
    new RoasterCodeGenerator(env)
        .generateClass(classDef, new RoasterSourceFormatter(env.getLogger(), FormattingMode.NONE));
    return env.generatedSource();
  }

  @Test
  void rendersNestedEnumWithConstants() throws Exception {
    GenerationTargetClassDto classDef =
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Dto")
            .nestedType(
                n -> n.typeName("Mode").kind(ENUM).enumConstant("FAST").enumConstant("SLOW"))
            .build();

    String result = generate(classDef);
    assertTrue(result.contains("enum Mode"), () -> result);
    assertTrue(result.contains("FAST"), () -> result);
    assertTrue(result.contains("SLOW"), () -> result);
  }

  @Test
  void rendersNestedRecordWithComponents() throws Exception {
    GenerationTargetClassDto classDef =
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Dto")
            .nestedType(
                n ->
                    n.typeName("Point")
                        .kind(RECORD)
                        .classField(
                            f ->
                                f.fieldName("x")
                                    .fieldType(
                                        org.javahelpers.codegen.model.type.TypeNamePrimitive.INT))
                        .classField(
                            f ->
                                f.fieldName("y")
                                    .fieldType(
                                        org.javahelpers.codegen.model.type.TypeNamePrimitive.INT)))
            .build();

    String result = generate(classDef);
    assertTrue(result.contains("record Point"), () -> result);
    assertTrue(result.contains("int x"), () -> result);
    assertTrue(result.contains("int y"), () -> result);
  }

  @Test
  void rendersRecordConstructorAsCanonicalConstructor() throws Exception {
    GenerationTargetClassDto classDef =
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Dto")
            .nestedType(
                n ->
                    n.typeName("Point")
                        .kind(RECORD)
                        .classField(
                            f ->
                                f.fieldName("x")
                                    .fieldType(
                                        org.javahelpers.codegen.model.type.TypeNamePrimitive.INT))
                        .constructor(
                            c ->
                                c.methodCodeDto(
                                    code ->
                                        code.codeFormat(
                                            "if (x < 0) {\nthrow new IllegalArgumentException();\n}"))))
            .build();

    String result = generate(classDef);
    // compact constructors are unsupported upstream: rendered as regular canonical constructor,
    // parameters auto-completed from the record components
    assertTrue(result.contains("Point(int x)"), () -> result);
    assertTrue(result.contains("throw new IllegalArgumentException()"), () -> result);
  }

  @Test
  void rendersNestedAnnotationType() throws Exception {
    GenerationTargetClassDto classDef =
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Dto")
            .nestedType(
                n ->
                    n.typeName("Marker")
                        .kind(ANNOTATION_TYPE)
                        .method(m -> m.methodName("value").returnType(String.class)))
            .build();

    String result = generate(classDef);
    assertTrue(result.contains("@interface Marker"), () -> result);
  }

  @Test
  void autoCompletesRecordConstructorParametersFromComponents() throws Exception {
    GenerationTargetClassDto classDef =
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Dto")
            .nestedType(
                n ->
                    n.typeName("Point")
                        .kind(RECORD)
                        .classField(
                            f ->
                                f.fieldName("x")
                                    .fieldType(
                                        org.javahelpers.codegen.model.type.TypeNamePrimitive.INT))
                        .classField(
                            f ->
                                f.fieldName("y")
                                    .fieldType(
                                        org.javahelpers.codegen.model.type.TypeNamePrimitive.INT))
                        .constructor(
                            c -> c.methodCodeDto(code -> code.codeFormat("int sum = x + y;"))))
            .build();

    String result = generate(classDef);
    assertTrue(result.contains("Point(int x, int y)"), () -> result);
    assertTrue(result.contains("int sum = x + y;"), () -> result);
  }

  @Test
  void rendersNestedEnumConstantsWithConstructorArguments() throws Exception {
    GenerationTargetClassDto classDef =
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Dto")
            .nestedType(
                n ->
                    n.typeName("Speed")
                        .kind(ENUM)
                        .enumConstant("FAST", "100")
                        .enumConstant("SLOW", "10")
                        .constructor(
                            c ->
                                c.parameter(
                                        p ->
                                            p.parameterName("velocity")
                                                .parameterTypeName(
                                                    org.javahelpers.codegen.model.type
                                                        .TypeNamePrimitive.INT))
                                    .methodCodeDto(
                                        code -> code.codeFormat("this.velocity = velocity;"))))
            .build();

    String result = generate(classDef);
    assertTrue(result.contains("FAST(100)"), () -> result);
    assertTrue(result.contains("SLOW(10)"), () -> result);
  }

  @Test
  void rendersEnumConstantTypedArgumentsWithImports() throws Exception {
    GenerationTargetClassDto classDef =
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Dto")
            .nestedType(
                n ->
                    n.typeName("Mode")
                        .kind(ENUM)
                        .enumConstant(
                            "FAST",
                            new org.javahelpers.codegen.model.expression.ValueExpression(
                                "RetentionPolicy.RUNTIME",
                                org.javahelpers.codegen.model.type.TypeName.of(
                                    java.lang.annotation.RetentionPolicy.class),
                                org.javahelpers.codegen.model.expression.ValueExpression.Kind
                                    .ENUM_CONSTANT)))
            .build();

    String result = generate(classDef);
    assertTrue(result.contains("FAST(RetentionPolicy.RUNTIME)"), () -> result);
    assertTrue(result.contains("import java.lang.annotation.RetentionPolicy;"), () -> result);
  }
}
