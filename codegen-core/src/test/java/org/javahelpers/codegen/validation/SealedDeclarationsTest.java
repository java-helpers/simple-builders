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
package org.javahelpers.codegen.validation;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.stream.Stream;
import org.javahelpers.codegen.CodeGenerationException;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.core.*;
import org.javahelpers.codegen.model.declaration.*;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.method.*;
import org.javahelpers.codegen.model.type.*;
import org.javahelpers.codegen.util.JavaSignatures;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class SealedDeclarationsTest {
  @TestFactory
  Stream<DynamicTest> allKindsSupportEmptyTopLevelAndArbitrarilyNestedDeclarations() {
    return builders()
        .map(
            builder ->
                DynamicTest.dynamicTest(
                    builder.getClass().getSimpleName(),
                    () -> {
                      assertThrows(IllegalStateException.class, builder::build);
                      TypeDeclarationDto declaration = builder.name("Declaration").build();
                      assertTrue(declaration.getAnnotations().isEmpty());
                      assertTrue(declaration.getMethods().isEmpty());
                      assertTrue(declaration.getNestedTypes().isEmpty());
                      assertDoesNotThrow(() -> validate(declaration));
                      TypeDeclarationDto host =
                          ClassDeclarationDtoBuilder.create()
                              .name("Host")
                              .nestedClass(c -> c.name("Container").nestedType(declaration))
                              .build();
                      assertDoesNotThrow(() -> validate(host));
                      declaration.setName("");
                      assertThrows(CodeGenerationException.class, () -> validate(host));
                    }));
  }

  @ParameterizedTest
  @CsvSource({
    "false,false,false",
    "false,false,true",
    "false,true,false",
    "false,true,true",
    "true,false,false",
    "true,false,true",
    "true,true,false",
    "true,true,true"
  })
  void constantsOnInterfacesAndAnnotationsRequireAllThreeProperties(
      boolean isStatic, boolean isFinal, boolean initialized) {
    for (TypeDeclarationDto declaration :
        List.of(
            InterfaceDeclarationDtoBuilder.create()
                .name("Contract")
                .constantField(
                    f ->
                        f.fieldName("VALUE")
                            .fieldType(String.class)
                            .literalInitializer("\"value\""))
                .build(),
            AnnotationTypeDeclarationDtoBuilder.create()
                .name("Marker")
                .constantField(
                    f ->
                        f.fieldName("VALUE")
                            .fieldType(String.class)
                            .literalInitializer("\"value\""))
                .build())) {
      // the builders coerce the language-implied flags, so incomplete constants can only
      // exist on directly assembled DTOs: build complete, then break the flags afterwards
      ClassFieldDto field =
          declaration instanceof InterfaceDeclarationDto iface
              ? iface.getConstantFields().get(0)
              : ((AnnotationTypeDeclarationDto) declaration).getConstantFields().get(0);
      field.setStatic(isStatic);
      field.setFinal(isFinal);
      if (!initialized) {
        field.setLiteralInitializer(
            (org.javahelpers.codegen.model.expression.ValueExpression) null);
      }
      for (boolean nested : List.of(false, true)) {
        TypeDeclarationDto input =
            nested
                ? ClassDeclarationDtoBuilder.create().name("Host").nestedType(declaration).build()
                : declaration;
        if (isStatic && isFinal && initialized) {
          assertDoesNotThrow(() -> validate(input));
        } else {
          fails("must be static, final and initialized", input);
        }
      }
    }
  }

  @ParameterizedTest
  @EnumSource(AccessModifier.class)
  void enumConstructorVisibilityIsLanguageSpecific(AccessModifier visibility) {
    EnumDeclarationDto declaration =
        EnumDeclarationDtoBuilder.create()
            .name("Mode")
            .constant("FIRST")
            .constructor(c -> c.visibility(visibility))
            .build();
    // DEFAULT renders as public, unlike PACKAGE_PRIVATE.
    if (visibility == AccessModifier.PUBLIC
        || visibility == AccessModifier.PROTECTED
        || visibility == AccessModifier.DEFAULT) {
      fails("constructors cannot be public or protected", declaration);
      fails(
          "constructors cannot be public or protected",
          ClassDeclarationDtoBuilder.create().name("Host").nestedType(declaration).build());
    } else assertDoesNotThrow(() -> validate(declaration));
  }

  @Test
  void duplicateEnumConstantAndFieldNamesFailAtBothLevels() {
    EnumDeclarationDto duplicate =
        EnumDeclarationDtoBuilder.create().name("Mode").constant("FIRST").constant("FIRST").build();
    fails("Duplicate enum constant", duplicate);
    fails(
        "Duplicate enum constant",
        ClassDeclarationDtoBuilder.create().name("Host").nestedType(duplicate).build());
    EnumDeclarationDto conflict =
        EnumDeclarationDtoBuilder.create()
            .name("Mode")
            .constant("FIRST")
            .field(f -> f.fieldName("FIRST").fieldType(String.class))
            .build();
    fails("Duplicate enum constant", conflict);
  }

  @Test
  void staticClassIsLegalOnlyWhenNested() {
    ClassDeclarationDto declaration =
        ClassDeclarationDtoBuilder.create().name("Member").isStatic().isFinal().build();
    fails("cannot be static", declaration);
    assertDoesNotThrow(
        () ->
            validate(
                ClassDeclarationDtoBuilder.create().name("Host").nestedType(declaration).build()));
  }

  @ParameterizedTest
  @EnumSource(
      value = AccessModifier.class,
      names = {"PRIVATE", "PROTECTED"})
  void visibilityRequiresAnEnclosingType(AccessModifier visibility) {
    builders()
        .forEach(
            builder -> {
              TypeDeclarationDto declaration =
                  builder.name("Member").visibility(visibility).build();
              fails("cannot be private or protected", declaration);
              assertDoesNotThrow(
                  () ->
                      validate(
                          ClassDeclarationDtoBuilder.create()
                              .name("Host")
                              .nestedType(declaration)
                              .build()));
            });
  }

  @Test
  void recordComponentsCannotBeInitializedAndFieldsMustBeStatic() {
    RecordDeclarationDto declaration =
        RecordDeclarationDtoBuilder.create()
            .name("Value")
            .component(c -> c.fieldName("value").fieldType(String.class))
            .staticField(f -> f.fieldName("COUNT").fieldType(Integer.class).isStatic())
            .build();
    assertDoesNotThrow(() -> validate(declaration));
    declaration.getComponents().get(0).setLiteralInitializer("\"initial\"");
    fails("cannot be static or initialized", declaration);
    declaration.getComponents().get(0).setLiteralInitializer((ValueExpression) null);
    declaration.getStaticFields().get(0).setStatic(false);
    fails("must be static", declaration);
    fails(
        "must be static",
        ClassDeclarationDtoBuilder.create().name("Host").nestedType(declaration).build());
    declaration.getStaticFields().get(0).setStatic(true);
    declaration.getComponents().get(0).setStatic(true);
    fails("cannot be static or initialized", declaration);
  }

  @Test
  void zeroParameterConstructorsOnRecordsAreCompactAndCollideWithTheCanonicalSignature() {
    // a constructor without parameters on a record is the compact constructor: inference needs
    // no flag, and it collides with the canonical constructor signature
    ConstructorDto compact = ConstructorDtoBuilder.create().code("value = value.trim();").build();
    RecordDeclarationDto recordDeclaration =
        RecordDeclarationDtoBuilder.create()
            .name("Value")
            .component(c -> c.fieldName("value").fieldType(String.class))
            .constructor(compact)
            .build();
    assertDoesNotThrow(() -> validate(recordDeclaration));
    recordDeclaration.addConstructor(
        ConstructorDtoBuilder.create().parameter(String.class, "value").build());
    fails("Duplicate constructor signature", recordDeclaration);
  }

  private static AnnotationElementDto element() {
    return AnnotationElementDtoBuilder.create()
        .methodName("value")
        .returnType(String.class)
        .build();
  }

  @TestFactory
  Stream<DynamicTest> annotationElementRestrictionsApplyAtBothLevels() {
    // the element builder exposes only legal element configuration, so the illegal variants are
    // assembled directly on the DTO, exactly like consumer code bypassing the builders could
    AnnotationElementDto voidElement = element();
    voidElement.setReturnType(TypeNamePrimitive.VOID);
    AnnotationElementDto parameterElement = element();
    parameterElement.addParameter(
        org.javahelpers.codegen.model.method.MethodParameterDtoBuilder.create()
            .parameterName("input")
            .parameterTypeName(String.class)
            .build());
    AnnotationElementDto genericElement = element();
    genericElement.addGenericParameter(
        org.javahelpers.codegen.model.type.GenericParameterDtoBuilder.create().name("T").build());
    AnnotationElementDto codeElement = element();
    codeElement.setCode("return \"value\";");
    AnnotationElementDto staticElement = element();
    staticElement.setStatic(true);
    return Stream.of(voidElement, parameterElement, genericElement, codeElement, staticElement)
        .map(
            element ->
                DynamicTest.dynamicTest(
                    element.toString(),
                    () -> {
                      AnnotationTypeDeclarationDto declaration =
                          AnnotationTypeDeclarationDtoBuilder.create()
                              .name("Marker")
                              .element(element)
                              .build();
                      assertThrows(CodeGenerationException.class, () -> validate(declaration));
                      assertThrows(
                          CodeGenerationException.class,
                          () ->
                              validate(
                                  ClassDeclarationDtoBuilder.create()
                                      .name("Host")
                                      .nestedType(declaration)
                                      .build()));
                    }));
  }

  @Test
  void annotationElementDefaultsCopyAndClear() {
    AnnotationElementDto element =
        AnnotationElementDtoBuilder.create()
            .methodName("value")
            .returnType(Class.class)
            .defaultValue(new ValueExpression("Instant.class", TypeName.parse("java.time.Instant")))
            .build();
    for (AnnotationElementDto copy :
        List.of(
            new AnnotationElementDtoBuilder(element).build(),
            element.withElement(b -> {}),
            element.withElement(b -> b.methodName("value")))) {
      assertSame(element.getDefaultValue(), copy.getDefaultValue());
    }
    assertNull(element.withElement(b -> b.defaultValue((ValueExpression) null)).getDefaultValue());
    AnnotationElementDto raw = element.withElement(b -> b.defaultValue("String.class"));
    assertEquals("String.class", raw.getDefaultValue().getValue());
    AnnotationTypeDeclarationDto declaration =
        AnnotationTypeDeclarationDtoBuilder.create().name("Marker").element(element).build();
    assertEquals(declaration.getMethods(), declaration.getElements());
    assertDoesNotThrow(() -> validate(declaration));
  }

  @Test
  void signaturesUseDeclarationGenericsForEveryGenericKind() {
    for (TypeDeclarationDto declaration :
        List.of(
            ClassDeclarationDtoBuilder.create()
                .name("C")
                .genericParameterWithUpperBounds("T", TypeName.of(Number.class))
                .build(),
            InterfaceDeclarationDtoBuilder.create()
                .name("I")
                .genericParameterWithUpperBounds("T", TypeName.of(Number.class))
                .build(),
            RecordDeclarationDtoBuilder.create()
                .name("R")
                .genericParameterWithUpperBounds("T", TypeName.of(Number.class))
                .build())) {
      assertEquals(
          TypeName.of(Number.class), JavaSignatures.typeVariableUpperBounds(declaration).get("T"));
      MethodDto method =
          MethodDtoBuilder.create()
              .methodName("apply")
              .parameter(new TypeNameVariable("T"), "value")
              .build();
      assertEquals(
          JavaSignatures.methodSignature(
              MethodDtoBuilder.create()
                  .methodName("apply")
                  .parameter(Number.class, "value")
                  .build()),
          JavaSignatures.methodSignature(
              method, JavaSignatures.typeVariableUpperBounds(target(declaration))));
    }
    assertTrue(
        JavaSignatures.typeVariableUpperBounds(EnumDeclarationDtoBuilder.create().name("E").build())
            .isEmpty());
    assertTrue(
        JavaSignatures.typeVariableUpperBounds(
                AnnotationTypeDeclarationDtoBuilder.create().name("A").build())
            .isEmpty());
  }

  @Test
  void cyclicDeclarationsFailWithoutRecursingForever() {
    ClassDeclarationDto declaration = ClassDeclarationDtoBuilder.create().name("Host").build();
    declaration.addNestedType(declaration);
    fails("Cyclic nested declaration", declaration);
  }

  private static Stream<AbstractTypeDeclarationDtoBuilder<?, ?>> builders() {
    return Stream.of(
        ClassDeclarationDtoBuilder.create(),
        InterfaceDeclarationDtoBuilder.create(),
        EnumDeclarationDtoBuilder.create(),
        RecordDeclarationDtoBuilder.create(),
        AnnotationTypeDeclarationDtoBuilder.create());
  }

  private static GenerationTargetDto target(TypeDeclarationDto declaration) {
    return GenerationTargetDtoBuilder.create()
        .packageName("example")
        .declaration(declaration)
        .build();
  }

  private static void validate(TypeDeclarationDto declaration) throws CodeGenerationException {
    GenerationTargetValidator.validate(target(declaration));
  }

  private static void fails(String message, TypeDeclarationDto declaration) {
    CodeGenerationException exception =
        assertThrows(CodeGenerationException.class, () -> validate(declaration));
    assertTrue(exception.getMessage().contains(message), exception::getMessage);
  }
}
