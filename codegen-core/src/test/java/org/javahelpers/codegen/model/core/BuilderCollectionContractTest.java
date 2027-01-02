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

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.declaration.*;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.javadoc.JavadocCodeBlockDtoBuilder;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.javadoc.JavadocTagDto;
import org.javahelpers.codegen.model.method.AnnotationElementDto;
import org.javahelpers.codegen.model.method.CodeTemplateDto;
import org.javahelpers.codegen.model.method.CodeTemplateDtoBuilder;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.ConstructorDtoBuilder;
import org.javahelpers.codegen.model.method.MethodCodeDtoBuilder;
import org.javahelpers.codegen.model.method.MethodCodeStringPlaceholder;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.method.MethodParameterDtoBuilder;
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.codegen.model.type.GenericParameterDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class BuilderCollectionContractTest {

  @TestFactory
  Stream<DynamicTest> collectionsKeepDefaultsRejectNullAndCopy() {
    return Stream.of(
            AnnotationDtoBuilder.class,
            ClassFieldDtoBuilder.class,
            InterfaceDeclarationDtoBuilder.class,
            EnumDeclarationDtoBuilder.class,
            RecordDeclarationDtoBuilder.class,
            AnnotationTypeDeclarationDtoBuilder.class,
            JavadocDtoBuilder.class,
            CodeTemplateDtoBuilder.class,
            MethodCodeDtoBuilder.class,
            JavadocCodeBlockDtoBuilder.class,
            ConstructorDtoBuilder.class,
            MethodDtoBuilder.class,
            MethodParameterDtoBuilder.class,
            GenericParameterDtoBuilder.class,
            ClassDeclarationDtoBuilder.class)
        .flatMap(
            type ->
                Arrays.stream(type.getMethods())
                    .filter(m -> m.getParameterCount() == 1)
                    .filter(
                        method ->
                            (Collection.class.isAssignableFrom(method.getParameterTypes()[0])
                                    || Map.class.isAssignableFrom(method.getParameterTypes()[0]))
                                && !(method.getName().equals("imports")
                                    && AbstractTypeDeclarationDtoBuilder.class.isAssignableFrom(
                                        type)))
                    .map(
                        property ->
                            DynamicTest.dynamicTest(
                                type.getSimpleName() + "." + property.getName(),
                                () -> assertCollectionContract(type, property))));
  }

  private static void assertCollectionContract(Class<?> type, Method property) throws Exception {
    Object builder = validBuilder(type);
    Method build = type.getMethod("build");
    Object emptyDto = build.invoke(builder);
    Method getter =
        emptyDto
            .getClass()
            .getMethod(
                "get"
                    + Character.toUpperCase(property.getName().charAt(0))
                    + property.getName().substring(1));
    Object input = input(property);
    Object expected = snapshot(input);
    Object empty = snapshot(input);
    clear(empty);
    assertEquals(empty, getter.invoke(emptyDto));

    property.invoke(builder, input);
    Object dto = build.invoke(builder);
    Object copied = build.invoke(type.getConstructor(dto.getClass()).newInstance(dto));
    if (type != CodeTemplateDtoBuilder.class) {
      Object withCopy =
          dto.getClass()
              .getMethod("with", Consumer.class)
              .invoke(dto, (Consumer<Object>) ignored -> {});
      assertEquals(expected, getter.invoke(withCopy));
      assertNotSame(getter.invoke(dto), getter.invoke(withCopy));
      Object copyBuilder = dto.getClass().getMethod("with").invoke(dto);
      Object withBuilderCopy = build.invoke(copyBuilder);
      assertEquals(expected, getter.invoke(withBuilderCopy));
      assertNotSame(getter.invoke(dto), getter.invoke(withBuilderCopy));
    }
    clear(input);
    assertEquals(expected, getter.invoke(dto));
    assertEquals(expected, getter.invoke(copied));
    assertNotSame(getter.invoke(dto), getter.invoke(copied));

    property.invoke(builder, getter.invoke(dto));
    Object selfCopy = build.invoke(builder);
    assertEquals(expected, getter.invoke(selfCopy));
    assertNotSame(getter.invoke(dto), getter.invoke(selfCopy));
    property.invoke(builder, input);
    assertEquals(input, getter.invoke(build.invoke(builder)));
    assertEquals(expected, getter.invoke(dto));

    InvocationTargetException explicitNull =
        assertThrows(InvocationTargetException.class, () -> buildWithNull(type, property, false));
    assertInstanceOf(NullPointerException.class, explicitNull.getCause());
    if (!AbstractTypeDeclarationDtoBuilder.class.isAssignableFrom(type)) {
      InvocationTargetException suppliedNull =
          assertThrows(InvocationTargetException.class, () -> buildWithNull(type, property, true));
      assertInstanceOf(NullPointerException.class, suppliedNull.getCause());
    }
  }

  private static Object validBuilder(Class<?> type) throws Exception {
    Object builder = type.getMethod("create").invoke(null);
    if (builder instanceof ClassFieldDtoBuilder field) {
      field.fieldName("value").fieldType(String.class);
    } else if (builder instanceof MethodDtoBuilder method) {
      method.methodName("run");
    } else if (builder instanceof MethodParameterDtoBuilder parameter) {
      parameter.parameterName("value").parameterTypeName(String.class);
    } else if (builder instanceof AnnotationDtoBuilder annotation) {
      annotation.annotationType(Deprecated.class);
    }
    if (builder instanceof AbstractTypeDeclarationDtoBuilder<?, ?> declaration) {
      declaration.name("Target");
    }
    return builder;
  }

  private static void buildWithNull(Class<?> type, Method property, boolean supplied)
      throws Exception {
    Object builder = validBuilder(type);
    if (supplied) {
      type.getMethod(property.getName(), Supplier.class)
          .invoke(builder, (Supplier<Object>) () -> null);
    } else {
      property.invoke(builder, new Object[] {null});
    }
    type.getMethod("build").invoke(builder);
  }

  private static Object input(Method property) {
    if (Map.class.isAssignableFrom(property.getParameterTypes()[0])) {
      return new LinkedHashMap<>(Map.of("value", "\"marker\""));
    }
    Object element =
        switch (property.getName()) {
          case "annotations", "classAnnotations" ->
              AnnotationDtoBuilder.create().annotationType(Deprecated.class).build();
          case "fields", "constantFields", "components", "staticFields" ->
              ClassFieldDtoBuilder.create().fieldName("value").fieldType(String.class).build();
          case "constructors" -> new ConstructorDto();
          case "methods" -> new MethodDto("run", null);
          case "elements" -> new AnnotationElementDto("run", null);
          case "parameters" ->
              MethodParameterDtoBuilder.create()
                  .parameterName("value")
                  .parameterTypeName(String.class)
                  .build();
          case "generics", "genericParameters" ->
              GenericParameterDtoBuilder.create().name("T").build();
          case "nestedTypes" -> new ClassDeclarationDto();
          case "interfaces", "extendedInterfaces" -> new InterfaceName("java.lang", "Runnable");
          case "imports" -> new RegularImport(TypeName.of(List.class));
          case "constants" ->
              EnumDeclarationDtoBuilder.create()
                  .name("E")
                  .constant("VALUE")
                  .build()
                  .getConstants()
                  .get(0);
          case "tags" -> new JavadocTagDto("return", "value");
          case "upperBounds" -> TypeName.of(String.class);
          case "codeArguments" -> new MethodCodeStringPlaceholder("value", "marker");
          default -> throw new AssertionError(property);
        };
    if (Set.class.isAssignableFrom(property.getParameterTypes()[0])) {
      return new LinkedHashSet<>(Set.of(element));
    }
    return new ArrayList<>(List.of(element));
  }

  private static Object snapshot(Object values) {
    if (values instanceof Map<?, ?> map) {
      return new LinkedHashMap<>(map);
    } else if (values instanceof Set<?> set) {
      return new LinkedHashSet<>(set);
    }
    return new ArrayList<>((Collection<?>) values);
  }

  private static void clear(Object values) {
    if (values instanceof Map<?, ?> map) {
      map.clear();
    } else {
      ((Collection<?>) values).clear();
    }
  }

  @Test
  void upperBoundsRetainNullElementsWhileAddUpperBoundIgnoresThem() {
    TypeName bound = TypeName.of(Number.class);
    var dto = GenericParameterDtoBuilder.create().upperBounds(Arrays.asList(bound, null)).build();
    assertEquals(Arrays.asList(bound, null), dto.getUpperBounds());
    assertEquals(dto.getUpperBounds(), dto.with(b -> {}).getUpperBounds());
    dto.addUpperBound(null);
    assertEquals(Arrays.asList(bound, null), dto.getUpperBounds());
  }

  @Test
  void collectionReferencesAreFinal() {
    Stream.of(
            AnnotationDto.class,
            ClassFieldDto.class,
            ClassDeclarationDto.class,
            JavadocDto.class,
            CodeTemplateDto.class,
            ConstructorDto.class,
            MethodDto.class,
            MethodParameterDto.class,
            GenericParameterDto.class,
            ClassDeclarationDto.class)
        .flatMap(type -> Arrays.stream(type.getDeclaredFields()))
        .filter(
            field ->
                Collection.class.isAssignableFrom(field.getType())
                    || Map.class.isAssignableFrom(field.getType()))
        .forEach(field -> assertTrue(Modifier.isFinal(field.getModifiers()), field.toString()));
  }
}
