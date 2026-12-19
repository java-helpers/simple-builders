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

package org.javahelpers.codegen.model.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.Stream;
import org.javahelpers.codegen.builders.IBuilderBase;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.declaration.*;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;
import org.javahelpers.codegen.model.method.MethodParameterDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

/**
 * Verifies that builders throw when required DTO values are missing at build time and that all
 * mandatory properties can be set through the streamed API.
 */
class RequiredDtoValuesTest {

  private record RequiredValue(
      String field,
      IBuilderBase<?> missing,
      IBuilderBase<?> explicitNull,
      IBuilderBase<?> suppliedNull) {}

  @TestFactory
  Stream<DynamicTest> requiredValuesRejectUnsetAndExplicitNull() {
    return Stream.of(
            new RequiredValue(
                "fieldName",
                ClassFieldDtoBuilder.create().fieldType(String.class),
                ClassFieldDtoBuilder.create().fieldName((String) null).fieldType(String.class),
                ClassFieldDtoBuilder.create().fieldName(() -> null).fieldType(String.class)),
            new RequiredValue(
                "fieldType",
                ClassFieldDtoBuilder.create().fieldName("value"),
                ClassFieldDtoBuilder.create().fieldName("value").fieldType((TypeName) null),
                ClassFieldDtoBuilder.create().fieldName("value").fieldType(() -> null)),
            new RequiredValue(
                "parameterName",
                MethodParameterDtoBuilder.create().parameterTypeName(String.class),
                MethodParameterDtoBuilder.create()
                    .parameterName((String) null)
                    .parameterTypeName(String.class),
                MethodParameterDtoBuilder.create()
                    .parameterName(() -> null)
                    .parameterTypeName(String.class)),
            new RequiredValue(
                "parameterTypeName",
                MethodParameterDtoBuilder.create().parameterName("value"),
                MethodParameterDtoBuilder.create()
                    .parameterName("value")
                    .parameterTypeName((TypeName) null),
                MethodParameterDtoBuilder.create()
                    .parameterName("value")
                    .parameterTypeName(() -> null)),
            new RequiredValue(
                "methodName",
                MethodDtoBuilder.create(),
                MethodDtoBuilder.create().methodName((String) null),
                MethodDtoBuilder.create().methodName(() -> null)),
            new RequiredValue(
                "annotationType",
                AnnotationDtoBuilder.create(),
                AnnotationDtoBuilder.create().annotationType((TypeName) null),
                AnnotationDtoBuilder.create().annotationType(() -> null)))
        .map(
            value ->
                DynamicTest.dynamicTest(
                    value.field(),
                    () -> {
                      IllegalStateException missing =
                          assertThrows(IllegalStateException.class, value.missing()::build);
                      assertEquals(
                          "Required field '"
                              + value.field()
                              + "' must be set before calling build()",
                          missing.getMessage());
                      IllegalStateException explicitNull =
                          assertThrows(IllegalStateException.class, value.explicitNull()::build);
                      assertEquals(
                          "Field '"
                              + value.field()
                              + "' is marked as non-null but null value was provided",
                          explicitNull.getMessage());
                      IllegalStateException suppliedNull =
                          assertThrows(IllegalStateException.class, value.suppliedNull()::build);
                      assertEquals(explicitNull.getMessage(), suppliedNull.getMessage());
                    }));
  }

  @Test
  void parameterCopiesPreserveRequiredType() {
    var parameter =
        MethodParameterDtoBuilder.create()
            .parameterName("value")
            .parameterTypeName(String.class)
            .build();
    assertEquals(
        TypeName.of(String.class),
        new MethodParameterDtoBuilder(parameter).build().getParameterType());
    assertEquals(TypeName.of(String.class), parameter.with().build().getParameterType());
    assertEquals(
        TypeName.of(String.class), parameter.with(b -> b.parameterName("copy")).getParameterType());
  }

  @Test
  void validRequiredValuesBuildThroughConsumersAndShortcuts() {
    ClassDeclarationDto dto =
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .field(f -> f.fieldName("value").fieldType(String.class))
            .method(
                m ->
                    m.methodName("run")
                        .parameter(String.class, "value")
                        .annotation(Deprecated.class))
            .build();

    assertEquals(TypeName.of(String.class), dto.getFields().get(0).getFieldType());
    assertEquals("value", dto.getMethods().get(0).getParameters().get(0).getParameterName());
    assertEquals(
        TypeName.of(Deprecated.class),
        dto.getMethods().get(0).getAnnotations().get(0).getAnnotationType());
    assertNull(dto.getMethods().get(0).getReturnType());
    assertNull(
        MethodDtoBuilder.create()
            .methodName("run")
            .returnType((TypeName) null)
            .build()
            .getReturnType());
  }
}
