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

package org.javahelpers.codegen.model.declaration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.GenerationTargetDtoBuilder;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.type.TypeName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class DeclarationBuilderHelpersTest {
  @TestFactory
  Stream<DynamicTest> sharedHelpersAreSelfTypedForEveryKind() {
    return builders()
        .map(
            builder ->
                DynamicTest.dynamicTest(
                    builder.getClass().getSimpleName(),
                    () -> {
                      AtomicInteger evaluations = new AtomicInteger();
                      assertSame(
                          builder,
                          builder.conditional(
                              () -> {
                                evaluations.incrementAndGet();
                                return true;
                              },
                              b -> b.name("Enabled").annotation("java.lang", "Deprecated")));
                      builder.conditional(() -> false, b -> fail("wrong branch"));
                      builder.conditional(() -> false, b -> fail("wrong branch"), null);
                      builder.conditional(
                          () -> false,
                          b -> fail("wrong branch"),
                          b -> b.visibility(AccessModifier.PUBLIC));
                      builder.javadoc("A %s at %d%%.", "type", 100);
                      TypeDeclarationDto result = builder.build();
                      assertEquals(1, evaluations.get());
                      assertEquals("Enabled", result.getName());
                      assertEquals(AccessModifier.PUBLIC, result.getVisibility());
                      assertEquals(1, result.getAnnotations().size());
                      assertEquals("A type at 100%.", result.getJavadoc().getDescription());
                      assertTrue(builder.toString().contains("name="));
                      assertTrue(
                          builder.toString().contains(builder.getClass().getSimpleName() + "@"));
                      assertThrows(
                          IllegalArgumentException.class,
                          () ->
                              builder.conditional(
                                  () -> true,
                                  b -> {
                                    throw new IllegalArgumentException("selected branch");
                                  }));
                    }));
  }

  @Test
  void conditionalsExposeKindSpecificMethodsAndPreserveCopies() {
    EnumDeclarationDto original =
        EnumDeclarationDtoBuilder.create()
            .name("State")
            .conditional(() -> true, b -> b.constant("READY"))
            .conditional(() -> false, b -> fail("wrong branch"), b -> b.constant("DONE"))
            .build();
    EnumDeclarationDto copy =
        original.with(b -> b.conditional(() -> true, c -> c.constant("OTHER")));
    assertEquals(2, original.getConstants().size());
    assertEquals(3, copy.getConstants().size());
    assertTrue(new EnumDeclarationDtoBuilder(original).toString().contains("constants="));
    assertSame(original.getConstants().get(0), copy.getConstants().get(0));
  }

  @Test
  void interfaceHelpersReplaceCollectionsAndSupportQualifiedNames() {
    InterfaceName marker = new InterfaceName("java.io", "Serializable");
    InterfaceName[] input = {marker, marker};
    ClassDeclarationDtoBuilder builder =
        ClassDeclarationDtoBuilder.create()
            .name("Sample")
            .interfaceType("java.lang", "Runnable")
            .interfaces(input);
    input[0] = new InterfaceName("java.lang", "Cloneable");
    assertEquals(List.of(marker), builder.build().getInterfaces());
    assertEquals(
        1,
        EnumDeclarationDtoBuilder.create()
            .name("State")
            .interfaceType("java.io", "Serializable")
            .interfaces(marker, marker)
            .build()
            .getInterfaces()
            .size());
    assertEquals(
        1,
        RecordDeclarationDtoBuilder.create()
            .name("Point")
            .interfaceType("java.io", "Serializable")
            .interfaces(marker, marker)
            .build()
            .getInterfaces()
            .size());
    assertEquals(
        List.of(marker),
        InterfaceDeclarationDtoBuilder.create()
            .name("Marker")
            .extendedInterface("java.lang", "Runnable")
            .extendedInterfaces(marker, marker)
            .build()
            .getExtendedInterfaces());
    assertTrue(builder.interfaces(new InterfaceName[0]).build().getInterfaces().isEmpty());
    assertTrue(
        InterfaceDeclarationDtoBuilder.create()
            .name("Empty")
            .extendedInterfaces(new InterfaceName[0])
            .build()
            .getExtendedInterfaces()
            .isEmpty());
    assertThrows(NullPointerException.class, () -> builder.interfaces((InterfaceName[]) null));
  }

  @Test
  void genericSuperclassOverloadsAndUnboundedParametersWork() {
    ClassDeclarationDto first =
        ClassDeclarationDtoBuilder.create()
            .name("Names")
            .superTypeGeneric(ArrayList.class, String.class)
            .genericParameterWithUpperBounds("T")
            .build();
    ClassDeclarationDto second =
        ClassDeclarationDtoBuilder.create()
            .name("Names")
            .superTypeGeneric(TypeName.of(ArrayList.class), TypeName.of(String.class))
            .build();
    assertEquals(first.getSuperType(), second.getSuperType());
    assertEquals(first.getSuperType(), first.with().build().getSuperType());
    assertTrue(first.getGenerics().get(0).getUpperBounds().isEmpty());
    assertTrue(
        InterfaceDeclarationDtoBuilder.create()
            .name("Marker")
            .genericParameterWithUpperBounds("T")
            .build()
            .getGenerics()
            .get(0)
            .getUpperBounds()
            .isEmpty());
    assertTrue(
        RecordDeclarationDtoBuilder.create()
            .name("Box")
            .genericParameterWithUpperBounds("T")
            .build()
            .getGenerics()
            .get(0)
            .getUpperBounds()
            .isEmpty());
  }

  @Test
  void enumConstantsRetainRawAndStructuredArgumentsAndRejectNulls() {
    ValueExpression argument =
        new ValueExpression("String.class", TypeName.of(String.class), ValueExpression.Kind.CLASS);
    EnumDeclarationDto value =
        EnumDeclarationDtoBuilder.create()
            .name("State")
            .constant("RAW", "1", "\"ready\"")
            .constant("TYPED", argument)
            .constant("EMPTY_RAW", new String[0])
            .constant("EMPTY_TYPED", new ValueExpression[0])
            .build();
    assertEquals(
        List.of("1", "\"ready\""),
        value.getConstants().get(0).getArguments().stream()
            .map(ValueExpression::getValue)
            .toList());
    assertSame(argument, value.getConstants().get(1).getArguments().get(0));
    assertTrue(value.getConstants().get(2).getArguments().isEmpty());
    assertTrue(value.getConstants().get(3).getArguments().isEmpty());
    EnumDeclarationDtoBuilder enumBuilder = EnumDeclarationDtoBuilder.create();
    assertThrows(
        NullPointerException.class, () -> enumBuilder.constant("BAD", (ValueExpression) null));
  }

  @Test
  void targetHelpersReplaceImportsAndEvaluateOnlySelectedBranches() {
    StaticImport pi = new StaticImport(TypeName.of(Math.class), "PI");
    ImportStatement[] input = {pi, pi};
    GenerationTargetDtoBuilder builder =
        GenerationTargetDtoBuilder.create()
            .classDeclaration(c -> c.name("Sample"))
            .importStatic(Math.class, "E")
            .imports(input);
    input[0] = new StaticImport(TypeName.of(Math.class), "E");
    assertEquals(1, builder.build().getImports().size());
    assertTrue(builder.build().getImports().contains(pi));
    assertSame(builder, builder.conditional(() -> true, b -> b.packageName("selected")));
    builder.conditional(() -> false, b -> fail("wrong branch"));
    builder.conditional(() -> false, b -> fail("wrong branch"), null);
    builder.conditional(() -> false, b -> fail("wrong branch"), b -> b.packageName("other"));
    assertEquals("other", builder.build().getPackageName());
    assertTrue(builder.toString().contains("imports="));
    assertEquals(builder.build().getImports(), builder.build().with().build().getImports());
    assertTrue(builder.imports(new ImportStatement[0]).build().getImports().isEmpty());
    assertThrows(NullPointerException.class, () -> builder.imports((ImportStatement[]) null));
  }

  @TestFactory
  Stream<DynamicTest> supplierOverloadsStayRemoved() {
    return Stream.concat(
            builders().map(Object::getClass), Stream.of(GenerationTargetDtoBuilder.class))
        .map(
            type ->
                DynamicTest.dynamicTest(
                    type.getSimpleName(),
                    () ->
                        assertFalse(
                            Arrays.stream(type.getMethods())
                                .anyMatch(
                                    method ->
                                        Arrays.asList(method.getParameterTypes())
                                            .contains(Supplier.class)))));
  }

  private static Stream<AbstractTypeDeclarationDtoBuilder<?, ?>> builders() {
    return Stream.of(
        ClassDeclarationDtoBuilder.create(),
        InterfaceDeclarationDtoBuilder.create(),
        EnumDeclarationDtoBuilder.create(),
        RecordDeclarationDtoBuilder.create(),
        AnnotationTypeDeclarationDtoBuilder.create());
  }
}
