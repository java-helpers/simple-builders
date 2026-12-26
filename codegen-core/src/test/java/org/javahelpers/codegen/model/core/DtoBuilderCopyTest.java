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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.javahelpers.codegen.builders.TrackedValue;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.declaration.*;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.javadoc.JavadocCodeBlockDto;
import org.javahelpers.codegen.model.javadoc.JavadocCodeBlockDtoBuilder;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.*;
import org.javahelpers.codegen.model.type.*;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Verifies that copying a DTO into a new builder via the copy constructor preserves all state,
 * including nested DTOs, collections and tracked values.
 */
class DtoBuilderCopyTest {
  @TestFactory
  Stream<DynamicTest> everyPropertySurvivesEveryCopyPath() {
    return Stream.of(
            annotation(),
            ClassFieldDtoBuilder.create()
                .fieldName("value")
                .fieldType(String.class)
                .visibility(AccessModifier.PUBLIC)
                .literalInitializer("\"value\"")
                .javadoc(javadoc())
                .fieldTypeImport(String.class)
                .build(),
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .superType(Number.class)
                .field(f -> f.fieldName("value").fieldType(String.class))
                .constructor(constructor())
                .method(method())
                .genericParameter(generic())
                .nestedType(nested())
                .annotation(annotation())
                .interfaceType(Runnable.class)
                .javadoc(javadoc())
                .build(),
            JavadocCodeBlockDtoBuilder.create()
                .codeFormat("$value:N")
                .codeArgument("value", "example")
                .codeBlockImport(String.class)
                .build(),
            javadoc(),
            CodeTemplateDtoBuilder.create()
                .codeFormat("$value:N")
                .codeArgument("value", "example")
                .codeBlockImport(String.class)
                .build(),
            constructor(),
            body(),
            method(),
            parameter(),
            generic(),
            nested(),
            configured(InterfaceDeclarationDtoBuilder.create())
                .genericParameter(generic())
                .extendedInterface(Runnable.class)
                .constantField(f -> f.fieldName("VALUE").fieldType(String.class))
                .build(),
            configured(EnumDeclarationDtoBuilder.create())
                .constant("VALUE")
                .interfaceType(Runnable.class)
                .field(f -> f.fieldName("value").fieldType(String.class))
                .constructor(constructor())
                .build(),
            configured(RecordDeclarationDtoBuilder.create())
                .genericParameter(generic())
                .component(f -> f.fieldName("value").fieldType(String.class))
                .interfaceType(Runnable.class)
                .staticField(f -> f.fieldName("VALUE").fieldType(String.class).isStatic())
                .constructor(constructor())
                .build(),
            configured(AnnotationTypeDeclarationDtoBuilder.create())
                .constantField(f -> f.fieldName("VALUE").fieldType(String.class))
                .build())
        .map(
            source ->
                DynamicTest.dynamicTest(
                    source.getClass().getSimpleName(),
                    () -> {
                      assertPopulated(source);
                      Class<?> builder = Class.forName(source.getClass().getName() + "Builder");
                      Object fromConstructor =
                          builder.getConstructor(source.getClass()).newInstance(source);
                      assertState(source, builder.getMethod("build").invoke(fromConstructor));
                      if (source.getClass() != CodeTemplateDto.class) {
                        assertState(
                            source,
                            source
                                .getClass()
                                .getMethod("with", Consumer.class)
                                .invoke(source, (Consumer<Object>) ignored -> {}));
                        Object fromWith = source.getClass().getMethod("with").invoke(source);
                        assertState(source, builder.getMethod("build").invoke(fromWith));
                      }
                    }));
  }

  @Test
  void staticFinalFlagsSurviveCopiesInBothStates() {
    // true state: copy through constructor and With must reproduce static+final
    ClassFieldDto staticFinal =
        ClassFieldDtoBuilder.create()
            .fieldName("constant")
            .fieldType(String.class)
            .isStatic()
            .isFinal()
            .build();
    ClassFieldDto constructorCopy = new ClassFieldDtoBuilder(staticFinal).build();
    assertTrue(constructorCopy.isStatic());
    assertTrue(constructorCopy.isFinal());

    // false state: an unset/false flag must not flip true through the copy either
    ClassFieldDto instanceField =
        ClassFieldDtoBuilder.create().fieldName("member").fieldType(String.class).build();
    ClassFieldDto falseCopy = new ClassFieldDtoBuilder(instanceField).build();
    assertFalse(falseCopy.isStatic());
    assertFalse(falseCopy.isFinal());

    // no-op copy: applying the copy constructor and building without changes must not flip any
    // flag — the DTOs carry no equals, so state is compared field by field
    assertEquals(staticFinal.isStatic(), constructorCopy.isStatic());
    assertEquals(staticFinal.isFinal(), constructorCopy.isFinal());
    assertEquals(instanceField.isStatic(), falseCopy.isStatic());
    assertEquals(instanceField.isFinal(), falseCopy.isFinal());
  }

  @Test
  void staticFinalFlagsSurviveCopiesOnNestedTypes() {
    ClassDeclarationDto nested =
        ClassDeclarationDtoBuilder.create().name("Member").isStatic().isFinal().build();

    ClassDeclarationDto copy = new ClassDeclarationDtoBuilder(nested).build();
    assertTrue(copy.isStatic());
    assertTrue(copy.isFinal());
    assertEquals(nested.isStatic(), copy.isStatic());
    assertEquals(nested.isFinal(), copy.isFinal());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void booleanModifierOverloadsSurviveCopies(boolean value) {
    ClassFieldDto field =
        ClassFieldDtoBuilder.create()
            .fieldName("member")
            .fieldType(String.class)
            .isStatic(value)
            .isFinal(value)
            .build();
    ClassFieldDto fieldCopy = new ClassFieldDtoBuilder(field).build();
    assertEquals(value, fieldCopy.isStatic());
    assertEquals(value, fieldCopy.isFinal());
    ClassDeclarationDto nested =
        ClassDeclarationDtoBuilder.create().name("Member").isStatic(value).isFinal(value).build();
    ClassDeclarationDto nestedCopy = new ClassDeclarationDtoBuilder(nested).build();
    assertEquals(value, nestedCopy.isStatic());
    assertEquals(value, nestedCopy.isFinal());
    assertEquals(
        value, MethodDtoBuilder.create().methodName("run").isStatic(value).build().isStatic());
    MethodDto method = MethodDtoBuilder.create().methodName("run").isFinal(value).build();
    assertEquals(value, new MethodDtoBuilder(method).build().isFinal());
  }

  @Test
  void emptyModifierAndNullableBodiesSurviveCopies() throws Exception {
    MethodDto source = MethodDtoBuilder.create().methodName("run").build();
    MethodDtoBuilder builder = new MethodDtoBuilder(source);
    Field modifier = MethodDtoBuilder.class.getDeclaredField("modifier");
    modifier.setAccessible(true);
    assertFalse(((TrackedValue<?>) modifier.get(builder)).isSet());
    assertEquals(Optional.empty(), builder.build().getModifier());
    assertNull(
        ConstructorDtoBuilder.create()
            .methodCodeDto((MethodCodeDto) null)
            .build()
            .with(b -> {})
            .getMethodCodeDto());
    assertNull(
        JavadocDtoBuilder.create()
            .description((String) null)
            .exampleUsageCodeBlock((JavadocCodeBlockDto) null)
            .build()
            .with(b -> {})
            .getExampleUsageCodeBlock());
  }

  private static <T extends TypeDeclarationDto, B extends AbstractTypeDeclarationDtoBuilder<T, B>>
      B configured(B builder) {
    return builder
        .name("Declaration")
        .visibility(AccessModifier.PUBLIC)
        .javadoc(javadoc())
        .annotation(annotation())
        .method(method())
        .nestedType(nested());
  }

  private static AnnotationDto annotation() {
    return AnnotationDtoBuilder.create()
        .annotationType(Deprecated.class)
        .member("since", "\"2\"")
        .addMemberClass("type", String.class)
        .addMemberArray("names", ValueExpression.string("a"), ValueExpression.string("b"))
        .build();
  }

  private static JavadocDto javadoc() {
    return JavadocDtoBuilder.create()
        .description("100% literal")
        .tag("return", "a value")
        .exampleUsageCodeBlock(
            b ->
                b.codeFormat("$value:N")
                    .codeArgument("value", "example")
                    .codeBlockImport(String.class))
        .build();
  }

  private static MethodParameterDto parameter() {
    return MethodParameterDtoBuilder.create()
        .parameterName("value")
        .parameterTypeName(String.class)
        .annotation(annotation())
        .build();
  }

  private static GenericParameterDto generic() {
    return GenericParameterDtoBuilder.create().name("T").upperBounds(Number.class).build();
  }

  private static MethodCodeDto body() {
    return MethodCodeDtoBuilder.create()
        .codeFormat("return $value:N;")
        .codeArgument("value", "example")
        .codeBlockImport(String.class)
        .build();
  }

  private static MethodDto method() {
    return MethodDtoBuilder.create()
        .methodName("run")
        .returnType(String.class)
        .modifier(AccessModifier.PUBLIC)
        .isStatic(true)
        .javadoc(javadoc())
        .annotation(annotation())
        .parameter(parameter())
        .genericParameter(generic())
        .methodCodeDto(body())
        .build();
  }

  private static ConstructorDto constructor() {
    return ConstructorDtoBuilder.create()
        .visibility(AccessModifier.PRIVATE)
        .javadoc(javadoc())
        .annotation(annotation())
        .parameter(parameter())
        .methodCodeDto(body())
        .build();
  }

  private static ClassDeclarationDto nested() {
    return ClassDeclarationDtoBuilder.create()
        .superType(Number.class)
        .interfaceType(Runnable.class)
        .nestedClass(c -> c.name("Child"))
        .generics(List.of(generic()))
        .name("Nested")
        .visibility(AccessModifier.PRIVATE)
        .javadoc(javadoc())
        .method(method())
        .field(f -> f.fieldName("value").fieldType(String.class))
        .constructor(constructor())
        .annotation(annotation())
        .build();
  }

  private static List<Field> fields(Object dto) {
    List<Field> fields = new ArrayList<>();
    for (Class<?> type = dto.getClass(); type != Object.class; type = type.getSuperclass()) {
      for (Field field : type.getDeclaredFields()) {
        if (!Modifier.isStatic(field.getModifiers())) {
          field.setAccessible(true);
          fields.add(field);
        }
      }
    }
    return fields;
  }

  private static void assertPopulated(Object dto) throws Exception {
    for (Field field : fields(dto)) {
      Object value = field.get(dto);
      assertNotNull(value, field.toString());
      if (value instanceof Collection<?> values) {
        assertFalse(values.isEmpty(), field.toString());
      }
      if (value instanceof Map<?, ?> values) {
        assertFalse(values.isEmpty(), field.toString());
      }
      if (value instanceof Optional<?> optional) {
        assertTrue(optional.isPresent(), field.toString());
      }
    }
  }

  @SuppressWarnings("unchecked")
  private static void assertState(Object source, Object copy) throws Exception {
    assertNotSame(source, copy);
    assertEquals(source.getClass(), copy.getClass());
    for (Field field : fields(source)) {
      Object expected = field.get(source);
      Object actual = field.get(copy);
      if (expected instanceof CodeTemplateDto body) {
        assertState(body, actual);
        String format = body.getCodeFormat();
        ((CodeTemplateDto) actual).setCodeFormat("copy changed");
        assertEquals(format, body.getCodeFormat());
        body.setCodeFormat("source changed");
        assertEquals("copy changed", ((CodeTemplateDto) actual).getCodeFormat());
        body.setCodeFormat(format);
        ((CodeTemplateDto) actual).setCodeFormat(format);
      } else {
        assertEquals(expected, actual, field.toString());
        if (expected instanceof Collection<?> values) {
          assertNotSame(expected, actual, field.toString());
          List<?> snapshot = new ArrayList<>(values);
          Collection<Object> target = (Collection<Object>) actual;
          target.clear();
          assertEquals(snapshot, new ArrayList<>(values), field.toString());
          target.addAll(snapshot);
          values.clear();
          assertEquals(snapshot, new ArrayList<>(target), field.toString());
          ((Collection<Object>) values).addAll(snapshot);
        } else if (expected instanceof Map<?, ?> values) {
          assertNotSame(expected, actual, field.toString());
          Map<Object, Object> snapshot = new LinkedHashMap<>((Map<Object, Object>) values);
          Map<Object, Object> target = (Map<Object, Object>) actual;
          target.clear();
          assertEquals(snapshot, values, field.toString());
          target.putAll(snapshot);
          values.clear();
          assertEquals(snapshot, target, field.toString());
          ((Map<Object, Object>) values).putAll(snapshot);
        }
      }
    }
  }
}
