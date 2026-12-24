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

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.core.DeprecationInfoDto;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.CodeTemplateDto;
import org.javahelpers.codegen.model.method.MethodParameterDtoBuilder;
import org.javahelpers.codegen.model.type.GenericParameterDtoBuilder;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.simple.builders.core.util.TrackedValue;
import org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil;
import org.javahelpers.simple.builders.processor.model.core.BuilderFieldDtoBuilder;
import org.javahelpers.simple.builders.processor.model.core.GetterInfoDto;
import org.javahelpers.simple.builders.processor.model.core.GetterInfoDtoBuilder;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDtoBuilder;
import org.javahelpers.simple.builders.processor.model.type.BuilderNestedInterfaceDtoBuilder;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

/**
 * Verifies that copying processor DTOs into a new builder preserves all state, including nested
 * DTOs, collections and tracked values.
 */
class ProcessorDtoBuilderCopyTest {
  @TestFactory
  Stream<DynamicTest> everyPropertySurvivesEveryCopyPath() {
    return Stream.of(
            BuilderFieldDtoBuilder.create()
                .originalFieldName("value")
                .fieldNameInBuilder("trackedValue")
                .setterName("setValue")
                .defaultValue("\"default\"")
                .fieldType(String.class)
                .getterInfo(
                    GetterInfoDtoBuilder.create().getterName("getValue").deprecated(true).build())
                .originalJavaDocDescription("source description")
                .javaDoc(javadoc())
                .nonNullable(true)
                .deprecationInfo(new DeprecationInfoDto(annotation(), "use replacement"))
                .fieldGeneric(g -> g.name("T").upperBounds(Number.class))
                .parameterAnnotation(annotation())
                .method(method())
                .build(),
            GetterInfoDtoBuilder.create()
                .getterName("getValue")
                .deprecated(true)
                .optional(true)
                .build(),
            method(),
            BuilderNestedInterfaceDtoBuilder.create()
                .genericParameters(
                    List.of(
                        GenericParameterDtoBuilder.create()
                            .name("T")
                            .upperBounds(Number.class)
                            .build()))
                .typeName("Nested")
                .visibility(AccessModifier.PRIVATE)
                .javadoc(javadoc())
                .method(method())
                .annotation(annotation())
                .build())
        .map(
            source ->
                DynamicTest.dynamicTest(
                    source.getClass().getSimpleName(),
                    () -> {
                      for (Field field : fields(source)) {
                        Object value = field.get(source);
                        assertNotNull(value, field.toString());
                        if (value instanceof Collection<?> values) {
                          assertFalse(values.isEmpty(), field.toString());
                        }
                        if (value instanceof Optional<?> optional) {
                          assertTrue(optional.isPresent(), field.toString());
                        }
                      }
                      Class<?> builder = Class.forName(source.getClass().getName() + "Builder");
                      Object fromConstructor =
                          builder.getConstructor(source.getClass()).newInstance(source);
                      assertState(source, builder.getMethod("build").invoke(fromConstructor));
                      assertState(
                          source,
                          source
                              .getClass()
                              .getMethod("with", Consumer.class)
                              .invoke(source, (Consumer<Object>) ignored -> {}));
                      Object fromWith = source.getClass().getMethod("with").invoke(source);
                      assertState(source, builder.getMethod("build").invoke(fromWith));
                    }));
  }

  @Test
  void absentOptionalsRemainUnset() throws Exception {
    BuilderFieldDtoBuilder field =
        new BuilderFieldDtoBuilder(BuilderFieldDtoBuilder.create().build());
    assertUnset(field, "defaultValue");
    assertUnset(field, "setterName");
    assertTrue(field.build().getDefaultValue().isEmpty());
    assertTrue(field.build().getSetterName().isEmpty());
    BuilderMethodDtoBuilder method =
        new BuilderMethodDtoBuilder(BuilderMethodDtoBuilder.create().build());
    assertUnset(method, "modifier");
    assertTrue(method.build().getModifier().isEmpty());
  }

  @Test
  void getterOptionalityDefaultsToFalseAndCanBeClearedAfterCopy() {
    assertFalse(new GetterInfoDto("getValue", false).optional());
    assertFalse(
        GetterInfoDtoBuilder.create().getterName("getValue").deprecated(false).build().optional());
    GetterInfoDto source = new GetterInfoDto("getValue", false, true);
    assertTrue(new GetterInfoDtoBuilder(source).build().optional());
    assertTrue(source.with(ignored -> {}).optional());
    assertFalse(source.with(b -> b.optional(false)).optional());
  }

  @Test
  void copiedBodyCanBeChangedWithoutDiscardingArgumentsOrImports() {
    BuilderMethodDto source = method();
    BuilderMethodDtoBuilder builder = new BuilderMethodDtoBuilder(source).code("replacement");
    BuilderMethodDto copy = builder.build();
    assertEquals("replacement", copy.getMethodCodeDto().getCodeFormat());
    assertEquals("return $value:N;", source.getMethodCodeDto().getCodeFormat());
    assertEquals(
        source.getMethodCodeDto().getCodeArguments(), copy.getMethodCodeDto().getCodeArguments());
    assertEquals(
        source.getMethodCodeDto().getCodeBlockImports(),
        copy.getMethodCodeDto().getCodeBlockImports());
    assertNotSame(copy.getMethodCodeDto(), builder.build().getMethodCodeDto());
  }

  private static void assertUnset(Object builder, String name) throws Exception {
    Field field = builder.getClass().getDeclaredField(name);
    field.setAccessible(true);
    assertFalse(((TrackedValue<?>) field.get(builder)).isSet());
  }

  @Test
  void safeVarargsFinalitySurvivesEveryCopyPath() {
    var parameterType = new TypeNameArray(new TypeNameGeneric(List.class, String.class));
    BuilderMethodDto original =
        BuilderMethodDtoBuilder.create()
            .methodName("safe")
            .returnType(TypeNamePrimitive.VOID)
            .modifier(AccessModifier.PUBLIC)
            .parameter(p -> p.parameterName("values").parameterTypeName(parameterType))
            .build();
    MethodGeneratorUtil.applySafeVarargsIfNeeded(original, parameterType);

    for (BuilderMethodDto copy :
        List.of(
            original,
            new BuilderMethodDtoBuilder(original).build(),
            original.with(ignored -> {}),
            original.with().build())) {
      assertTrue(copy.isFinal());
      assertEquals(original.getAnnotations(), copy.getAnnotations());
      assertEquals(
          SafeVarargs.class.getName(),
          copy.getAnnotations().get(0).getAnnotationType().getFullQualifiedName());
    }
  }

  @Test
  void finalityParticipatesInMethodContracts() {
    BuilderMethodDto instanceMethod = BuilderMethodDtoBuilder.create().methodName("run").build();
    BuilderMethodDto finalMethod =
        BuilderMethodDtoBuilder.create().methodName("run").isFinal().build();

    assertNotEquals(instanceMethod, finalMethod);
    assertNotEquals(
        new BuilderMethodDtoBuilder(instanceMethod), new BuilderMethodDtoBuilder(finalMethod));
    assertEquals(
        "public final void run()",
        BuilderMethodDtoBuilder.create()
            .methodName("run")
            .modifier(AccessModifier.PUBLIC)
            .isFinal(true)
            .build()
            .toString());
  }

  @Test
  void finalityCanBeConfiguredAndCleared() {
    assertFalse(BuilderMethodDtoBuilder.create().build().isFinal());
    assertTrue(BuilderMethodDtoBuilder.create().isFinal(true).build().isFinal());
    BuilderMethodDto original = BuilderMethodDtoBuilder.create().isFinal().build();
    assertTrue(original.isFinal());
    assertFalse(new BuilderMethodDtoBuilder(original).isFinal(false).build().isFinal());
    assertFalse(original.with(b -> b.isFinal(false)).isFinal());
  }

  private static AnnotationDto annotation() {
    return AnnotationDtoBuilder.create()
        .annotationType(Deprecated.class)
        .member("since", "\"2\"")
        .build();
  }

  private static JavadocDto javadoc() {
    return JavadocDtoBuilder.create().description("100% literal").tag("return", "a value").build();
  }

  private static BuilderMethodDto method() {
    BuilderMethodDto dto =
        BuilderMethodDtoBuilder.create()
            .methodName("run")
            .returnType(String.class)
            .modifier(AccessModifier.PUBLIC)
            .isStatic(true)
            .priority(71)
            .ordering(13)
            .constructorField(true)
            .exampleChainFragment("run()")
            .sourceFieldName("value")
            .sourceDescription("source")
            .javadoc(javadoc())
            .code("return $value:N;")
            .parameter(
                MethodParameterDtoBuilder.create()
                    .parameterName("value")
                    .parameterTypeName(String.class)
                    .build())
            .genericParameter(
                GenericParameterDtoBuilder.create().name("T").upperBounds(Number.class).build())
            .annotation(annotation())
            .build();
    dto.addArgument("value", "payload");
    dto.getMethodCodeDto().addCodeBlockImport(String.class);
    return dto;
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
        }
      }
    }
  }
}
