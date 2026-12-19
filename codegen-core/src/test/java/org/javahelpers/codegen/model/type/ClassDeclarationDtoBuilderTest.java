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

package org.javahelpers.codegen.model.type;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.javahelpers.codegen.model.declaration.*;
import org.junit.jupiter.api.Test;

/** Tests for the generic-parameter helpers of {@link ClassDeclarationDtoBuilder}. */
class ClassDeclarationDtoBuilderTest {

  /** Copied enum constants stay tracked, so additions append without changing the original. */
  @Test
  void copiedEnumConstantsRemainAppendable() {
    EnumDeclarationDto original =
        EnumDeclarationDtoBuilder.create().name("Mode").constant("FIRST").build();

    EnumDeclarationDto copy = new EnumDeclarationDtoBuilder(original).constant("SECOND").build();

    assertEquals(
        List.of("FIRST"), original.getConstants().stream().map(EnumConstantDto::getName).toList());
    assertEquals(
        List.of("FIRST", "SECOND"),
        copy.getConstants().stream().map(EnumConstantDto::getName).toList());
  }

  @Test
  void genericParameterSingularAddsElement() {
    GenericParameterDto param = GenericParameterDtoBuilder.create().name("T").build();
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create().name("With").genericParameter(param).build();
    assertEquals(1, result.getGenerics().size());
    assertEquals("T", result.getGenerics().get(0).getName());
  }

  @Test
  void genericParameterConsumerAddsElement() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create().name("With").genericParameter(g -> g.name("T")).build();
    assertEquals(1, result.getGenerics().size());
    assertEquals("T", result.getGenerics().get(0).getName());
  }

  @Test
  void genericParametersVarargsConsumerAddsAll() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create()
            .name("With")
            .generics(g -> g.name("T"), g -> g.name("U"))
            .build();
    assertEquals(2, result.getGenerics().size());
  }

  @Test
  void genericParameterVarargsElementsAddsAll() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create()
            .name("With")
            .genericParameter(
                GenericParameterDtoBuilder.create().name("T").build(),
                GenericParameterDtoBuilder.create().name("U").build())
            .build();
    assertEquals(2, result.getGenerics().size());
  }

  @Test
  void genericParameterByNameAddsElement() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create()
            .name("With")
            .genericParameterWithUpperBounds("T")
            .build();
    assertEquals("T", result.getGenerics().get(0).getName());
    assertTrue(result.getGenerics().get(0).getUpperBounds().isEmpty());
  }

  @Test
  void genericParameterByNameWithTypeNameBounds() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create()
            .name("With")
            .genericParameterWithUpperBounds("T", TypeName.of(Number.class))
            .build();
    assertEquals(1, result.getGenerics().get(0).getUpperBounds().size());
  }

  @Test
  void genericParameterWithUpperBoundClasses() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create()
            .name("With")
            .genericParameterWithUpperBound("T", Number.class)
            .build();
    assertEquals(1, result.getGenerics().get(0).getUpperBounds().size());
    assertEquals(
        "java.lang.Number",
        result.getGenerics().get(0).getUpperBounds().get(0).getFullQualifiedName());
  }

  @Test
  void genericParametersWholesaleListReplaces() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create()
            .name("With")
            .generics(List.of(GenericParameterDtoBuilder.create().name("T").build()))
            .build();
    assertEquals(1, result.getGenerics().size());
  }

  @Test
  void genericParametersConsumerAppends() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create().name("With").generics(g -> g.name("T")).build();
    assertEquals(1, result.getGenerics().size());
  }

  @Test
  void copyConstructorPreservesGenericParameters() {
    ClassDeclarationDto original =
        ClassDeclarationDtoBuilder.create()
            .name("With")
            .genericParameterWithUpperBounds("T")
            .build();
    ClassDeclarationDto copy = new ClassDeclarationDtoBuilder(original).build();
    assertEquals(1, copy.getGenerics().size());
  }

  @Test
  void classFieldConsumerAddsField() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create()
            .name("Holder")
            .field(f -> f.fieldName("value").fieldType(String.class))
            .build();
    assertEquals(1, result.getFields().size());
    assertEquals("value", result.getFields().get(0).getFieldName());
  }

  @Test
  void classFieldsVarargsConsumersAddAll() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create()
            .name("Holder")
            .fields(
                f -> f.fieldName("first").fieldType(String.class),
                f -> f.fieldName("second").fieldType(String.class))
            .build();
    assertEquals(2, result.getFields().size());
  }

  @Test
  void constructorConsumerAddsConstructor() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create()
            .name("Holder")
            .constructor(
                c -> c.parameter(p -> p.parameterName("value").parameterTypeName(String.class)))
            .build();
    assertEquals(1, result.getConstructors().size());
    assertEquals(1, result.getConstructors().get(0).getParameters().size());
  }

  @Test
  void constructorsVarargsConsumersAddAll() {
    ClassDeclarationDto result =
        ClassDeclarationDtoBuilder.create().name("Holder").constructors(c -> {}, c -> {}).build();
    assertEquals(2, result.getConstructors().size());
  }

  @Test
  void copyConstructorPreservesFieldsAndConstructors() {
    ClassDeclarationDto original =
        ClassDeclarationDtoBuilder.create()
            .name("Holder")
            .field(f -> f.fieldName("value").fieldType(String.class))
            .constructor(c -> {})
            .build();
    ClassDeclarationDto copy = new ClassDeclarationDtoBuilder(original).build();
    assertEquals(1, copy.getFields().size());
    assertEquals(1, copy.getConstructors().size());
  }
}
