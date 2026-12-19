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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Target;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.javahelpers.codegen.CodeGenerationException;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.core.GenerationTargetDtoBuilder;
import org.javahelpers.codegen.model.declaration.*;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests for backend-independent generation-target validation. */
class GenerationTargetValidatorTest {
  @Test
  void nullResolverIsRejected() {
    var target = ClassDeclarationDtoBuilder.create().name("Target").build();
    var exception = assertThrows(NullPointerException.class, () -> validate(target, null));
    assertEquals("resolver cannot be null", exception.getMessage());
  }

  @Test
  void validTargetPasses() {
    assertDoesNotThrow(
        () ->
            validate(
                ClassDeclarationDtoBuilder.create()
                    .name("Target")
                    .field(
                        f ->
                            f.fieldName("value")
                                .fieldType(String.class)
                                .visibility(AccessModifier.PRIVATE))
                    .method(
                        m ->
                            m.methodName("run")
                                .parameter(
                                    p -> p.parameterName("input").parameterTypeName(String.class)))
                    .build()));
  }

  @Test
  void blankMethodParameterFails() {
    assertFailsValidationWithMessage(
        "Unnamed parameter in method 'run' of com.example.Target",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .method(
                m ->
                    m.methodName("run")
                        .parameter(p -> p.parameterName(" ").parameterTypeName(String.class)))
            .build());
  }

  @Test
  void duplicateParameterNamesFail() {
    assertFailsValidationWithMessage(
        "Duplicate parameter name 'input'",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .method(
                m ->
                    m.methodName("run")
                        .parameter(p -> p.parameterName("input").parameterTypeName(String.class))
                        .parameter(p -> p.parameterName("input").parameterTypeName(Integer.class)))
            .build());
  }

  @Test
  void duplicateMethodSignaturesFail() {
    assertFailsValidationWithMessage(
        "Duplicate method signature",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .method(
                m ->
                    m.methodName("run")
                        .parameter(p -> p.parameterName("a").parameterTypeName(String.class)))
            .method(
                m ->
                    m.methodName("run")
                        .parameter(p -> p.parameterName("b").parameterTypeName(String.class)))
            .build());
  }

  @Test
  void overloadsWithDifferentTypesPass() {
    assertDoesNotThrow(
        () ->
            validate(
                ClassDeclarationDtoBuilder.create()
                    .name("Target")
                    .method(
                        m ->
                            m.methodName("run")
                                .parameter(
                                    p -> p.parameterName("a").parameterTypeName(String.class)))
                    .method(
                        m ->
                            m.methodName("run")
                                .parameter(
                                    p -> p.parameterName("a").parameterTypeName(Integer.class)))
                    .build()));
  }

  @Test
  void duplicateFieldNamesFail() {
    assertFailsValidationWithMessage(
        "Duplicate field name 'value'",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .field(f -> f.fieldName("value").fieldType(String.class))
            .field(f -> f.fieldName("value").fieldType(Integer.class))
            .build());
  }

  @Test
  void duplicateNestedTypeNamesFail() {
    assertFailsValidationWithMessage(
        "Duplicate nested type name 'With'",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .nestedInterface(n -> n.name("With"))
            .nestedClass(n -> n.name("With"))
            .build());
  }

  @Test
  void nestedTypeCollidingWithTargetClassFails() {
    assertFailsValidationWithMessage(
        "collides with an enclosing type name",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .nestedClass(n -> n.name("Target"))
            .build());
  }

  @Test
  void reservedWordFieldNameFails() {
    assertFailsValidationWithMessage(
        "'class' is a Java reserved word",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .field(f -> f.fieldName("class").fieldType(String.class))
            .build());
  }

  @Test
  void illegalIdentifierParameterNameFails() {
    assertFailsValidationWithMessage(
        "'1st' is not a legal Java identifier",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .method(
                m ->
                    m.methodName("run")
                        .parameter(p -> p.parameterName("1st").parameterTypeName(String.class)))
            .build());
  }

  /** Type references may share simple names because generators can fully qualify them. */
  @Test
  void simpleNameCollisionOfReferencedTypesPasses() {
    assertDoesNotThrow(
        () ->
            validate(
                ClassDeclarationDtoBuilder.create()
                    .name("Target")
                    .field(f -> f.fieldName("utilDate").fieldType("java.util", "Date"))
                    .field(f -> f.fieldName("sqlDate").fieldType("java.sql", "Date"))
                    .build()));
  }

  @Test
  void allViolationsCollectedInOneException() {
    // multiple violations must be collected into one exception, so this test cannot use the
    // single-message helper
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                validate(
                    ClassDeclarationDtoBuilder.create()
                        .name("Target")
                        .field(f -> f.fieldName("value").fieldType(String.class))
                        .field(f -> f.fieldName("value").fieldType(String.class))
                        .field(f -> f.fieldName("class").fieldType(String.class))
                        .build()));
    assertTrue(thrown.getMessage().contains("Duplicate field name"));
    assertTrue(thrown.getMessage().contains("reserved word"));
  }

  @Test
  void blankConstructorParameterFails() {
    assertFailsValidationWithMessage(
        "Unnamed parameter in constructor of com.example.Target",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .constructor(c -> c.parameter(p -> p.parameterName("").parameterTypeName(String.class)))
            .build());
  }

  @Test
  void nestedTypeMethodViolationsAreReported() {
    assertFailsValidationWithMessage(
        "Unnamed parameter in method 'with'",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .nestedInterface(
                n ->
                    n.name("With")
                        .method(
                            m ->
                                m.methodName("with")
                                    .parameter(
                                        p -> p.parameterName(" ").parameterTypeName(String.class))))
            .build());
  }

  @Test
  void fieldOnNestedInterfaceFails() {
    assertFailsValidationWithMessage(
        "must be static, final and initialized",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .nestedInterface(
                n ->
                    n.name("With").constantField(f -> f.fieldName("value").fieldType(String.class)))
            .build());
  }

  /** Interface fields missing any constant property are rejected. */
  @ParameterizedTest
  @CsvSource({
    "false,false,false",
    "false,false,true",
    "false,true,false",
    "false,true,true",
    "true,false,false",
    "true,false,true",
    "true,true,false"
  })
  void incompleteInterfaceConstantsFail(boolean isStatic, boolean isFinal, boolean initialized) {
    // the builder coerces the language-implied flags, so incomplete constants can only
    // exist on directly assembled DTOs: build complete, then break the flags afterwards
    org.javahelpers.codegen.model.declaration.ClassDeclarationDto target =
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .nestedInterface(
                n ->
                    n.name("With")
                        .constantField(
                            f ->
                                f.fieldName("value")
                                    .fieldType(String.class)
                                    .literalInitializer("\"hi\"")))
            .build();
    org.javahelpers.codegen.model.core.ClassFieldDto field =
        ((org.javahelpers.codegen.model.declaration.InterfaceDeclarationDto)
                target.getNestedTypes().get(0))
            .getConstantFields()
            .get(0);
    field.setStatic(isStatic);
    field.setFinal(isFinal);
    if (!initialized) {
      field.setLiteralInitializer((org.javahelpers.codegen.model.expression.ValueExpression) null);
    }
    assertFailsValidationWithMessage("must be static, final and initialized", target);
  }

  /** Constants (static, final, initialized) are legal on nested interfaces. */
  @Test
  void constantOnNestedInterfacePasses() {
    assertDoesNotThrow(
        () ->
            validate(
                ClassDeclarationDtoBuilder.create()
                    .name("Target")
                    .nestedInterface(
                        n ->
                            n.name("With")
                                .constantField(
                                    f ->
                                        f.fieldName("GREETING")
                                            .fieldType(String.class)
                                            .isStatic()
                                            .isFinal()
                                            .literalInitializer(
                                                """
                                                "hi"
                                                """
                                                    .strip())))
                    .build()));
  }

  @Test
  void nestedClassMemberViolationsAreReported() {
    assertFailsValidationWithMessage(
        "class",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .nestedClass(
                n -> n.name("Holder").field(f -> f.fieldName("class").fieldType(String.class)))
            .build());
  }

  /** Valid fields and constructors on nested classes pass validation. */
  @Test
  void validNestedClassMembersPass() {
    assertDoesNotThrow(
        () ->
            validate(
                ClassDeclarationDtoBuilder.create()
                    .name("Target")
                    .nestedClass(
                        n ->
                            n.name("Holder")
                                .field(f -> f.fieldName("value").fieldType(String.class))
                                .constructor(
                                    c ->
                                        c.parameter(
                                            p ->
                                                p.parameterName("value")
                                                    .parameterTypeName(String.class))))
                    .build()));
  }

  /** Return type and access modifier are not part of a Java method signature. */
  @Test
  void duplicateSignatureIgnoresReturnTypeAndAccess() {
    assertFailsValidationWithMessage(
        "Duplicate method signature",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .method(
                m ->
                    m.methodName("run")
                        .returnType(String.class)
                        .modifier(AccessModifier.PUBLIC)
                        .parameter(p -> p.parameterName("a").parameterTypeName(String.class)))
            .method(
                m ->
                    m.methodName("run")
                        .returnType(Integer.class)
                        .modifier(AccessModifier.PRIVATE)
                        .parameter(p -> p.parameterName("b").parameterTypeName(String.class)))
            .build());
  }

  /** Generic type arguments are erased and do not make two parameter lists distinct. */
  @Test
  void genericArgumentsDoNotChangeErasedSignature() {
    assertFailsValidationWithMessage(
        "Duplicate method signature",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .method(
                m ->
                    m.methodName("run")
                        .parameter(
                            p ->
                                p.parameterName("a")
                                    .parameterTypeNameGeneric(java.util.List.class, String.class)))
            .method(
                m ->
                    m.methodName("run")
                        .parameter(
                            p ->
                                p.parameterName("b")
                                    .parameterTypeNameGeneric(java.util.List.class, Integer.class)))
            .build());
  }

  /** Varargs and the corresponding array type have the same Java signature. */
  @Test
  void arraySignaturesDoNotConfuseScalarAndArrayTypes() {
    assertFailsValidationWithMessage(
        "java.lang.String[]",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .method(
                m ->
                    m.methodName("run")
                        .parameter(
                            p -> p.parameterName("varargs").parameterTypeNameArray(String.class)))
            .method(
                m ->
                    m.methodName("run")
                        .parameter(
                            p -> p.parameterName("array").parameterTypeNameArray(String.class)))
            .build());

    assertDoesNotThrow(
        () ->
            validate(
                ClassDeclarationDtoBuilder.create()
                    .name("Target")
                    .method(
                        m ->
                            m.methodName("run")
                                .parameter(
                                    p -> p.parameterName("scalar").parameterTypeName(String.class)))
                    .method(
                        m ->
                            m.methodName("run")
                                .parameter(
                                    p ->
                                        p.parameterName("array")
                                            .parameterTypeNameArray(String.class)))
                    .build()));
  }

  /** Leading and trailing whitespace make an identifier illegal instead of being trimmed away. */
  @Test
  void whitespacePaddedIdentifierFails() {
    assertFailsValidationWithMessage(
        "not a legal Java identifier",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .method(
                m ->
                    m.methodName("run")
                        .parameter(p -> p.parameterName(" input ").parameterTypeName(String.class)))
            .build());
  }

  /** Explicit imports participate in simple-name collision validation. */
  @Test
  void explicitImportCollisionFails() {
    assertFailsValidationWithMessage(
        "Simple name collision",
        GenerationTargetDtoBuilder.create()
            .packageName("com.example")
            .classDeclaration(c -> c.name("Target"))
            .importType(new TypeName("java.util", "Date"))
            .importType(new TypeName("java.sql", "Date"))
            .build());
  }

  /** Two static imports of the same member name from different owners cannot both be used. */
  @Test
  void staticImportCollisionFails() {
    assertFailsValidationWithMessage(
        "Static import collision",
        GenerationTargetDtoBuilder.create()
            .packageName("com.example")
            .classDeclaration(c -> c.name("Target"))
            .importStatement(new StaticImport(TypeName.of(String.class), "valueOf"))
            .importStatement(new StaticImport(TypeName.of(Integer.class), "valueOf"))
            .build());
  }

  /** Repeated static imports of the very same member are not a collision. */
  @Test
  void identicalStaticImportsPass() {
    assertDoesNotThrow(
        () ->
            validate(
                GenerationTargetDtoBuilder.create()
                    .packageName("com.example")
                    .classDeclaration(c -> c.name("Target"))
                    .importStatement(new StaticImport(TypeName.of(String.class), "valueOf"))
                    .importStatement(new StaticImport(TypeName.of(String.class), "valueOf"))
                    .build()));
  }

  /** Method type variables are name-bearing and therefore validated as well. */
  @Test
  void reservedWordMethodTypeVariableFails() {
    assertFailsValidationWithMessage(
        "type variable 'class' is a Java reserved word",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .method(m -> m.methodName("run").genericParameter(g -> g.name("class")))
            .build());
  }

  /** Type-variable names do not matter after erasure; their first bounds do. */
  @Test
  void typeVariableErasureFollowsJavaSignatureRules() {
    assertFailsValidationWithMessage(
        "Duplicate method signature",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .method(
                m ->
                    m.methodName("run")
                        .genericParameter(g -> g.name("T"))
                        .parameter(
                            p -> p.parameterName("a").parameterTypeName(new TypeNameVariable("T"))))
            .method(
                m ->
                    m.methodName("run")
                        .genericParameter(g -> g.name("S"))
                        .parameter(
                            p -> p.parameterName("b").parameterTypeName(new TypeNameVariable("S"))))
            .build());

    assertDoesNotThrow(
        () ->
            validate(
                ClassDeclarationDtoBuilder.create()
                    .name("Target")
                    .method(
                        m ->
                            m.methodName("run")
                                .genericParameter(g -> g.name("T").upperBound(Number.class))
                                .parameter(
                                    p ->
                                        p.parameterName("a")
                                            .parameterTypeName(new TypeNameVariable("T"))))
                    .method(
                        m ->
                            m.methodName("run")
                                .genericParameter(g -> g.name("T").upperBound(Integer.class))
                                .parameter(
                                    p ->
                                        p.parameterName("b")
                                            .parameterTypeName(new TypeNameVariable("T"))))
                    .build()));
  }

  /** Class type variables are erased using their first bound in member signatures. */
  @Test
  void classTypeVariableErasureFollowsJavaSignatureRules() {
    assertFailsValidationWithMessage(
        "Duplicate method signature",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .genericParameter(g -> g.name("T").upperBound(Number.class))
            .method(
                m ->
                    m.methodName("run")
                        .parameter(
                            p ->
                                p.parameterName("generic")
                                    .parameterTypeName(new TypeNameVariable("T"))))
            .method(
                m ->
                    m.methodName("run")
                        .parameter(p -> p.parameterName("raw").parameterTypeName(Number.class)))
            .build());
  }

  /** Constructor parameter names and access modifiers do not make signatures distinct. */
  @Test
  void duplicateConstructorSignaturesFail() {
    assertFailsValidationWithMessage(
        "Duplicate constructor signature",
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .constructor(
                c -> c.parameter(p -> p.parameterName("first").parameterTypeName(String.class)))
            .constructor(
                c -> c.parameter(p -> p.parameterName("second").parameterTypeName(String.class)))
            .build());
  }

  @Nested
  class DuplicateAnnotations {
    @TestFactory
    Stream<DynamicTest> rejectsDuplicatesOnEachElement() {
      var duplicate = annotation(Single.class);
      record Fixture(String element, Consumer<ClassDeclarationDtoBuilder> configure) {}
      return Stream.of(
              new Fixture("type", b -> b.annotation(duplicate).annotation(duplicate)),
              new Fixture(
                  "method 'run'",
                  b ->
                      b.method(
                          m -> m.methodName("run").annotation(duplicate).annotation(duplicate))),
              new Fixture(
                  "constructor",
                  b -> b.constructor(c -> c.annotation(duplicate).annotation(duplicate))),
              new Fixture(
                  "parameter 'input'",
                  b ->
                      b.method(
                          m ->
                              m.methodName("run")
                                  .parameter(
                                      p ->
                                          p.parameterName("input")
                                              .parameterTypeName(String.class)
                                              .annotation(duplicate)
                                              .annotation(duplicate)))),
              new Fixture(
                  "type 'N'",
                  b -> b.nestedClass(n -> n.name("N").annotation(duplicate).annotation(duplicate))),
              new Fixture(
                  "type-use on field 'data'",
                  b -> b.field(f -> f.fieldName("data").fieldType(duplicateType()))),
              new Fixture(
                  "interface 'Runnable'",
                  b -> {
                    var type = new InterfaceName("java.lang", "Runnable");
                    type.addAnnotation(duplicate);
                    type.addAnnotation(duplicate);
                    b.interfaceType(type);
                  }))
          .map(
              f ->
                  DynamicTest.dynamicTest(
                      f.element(),
                      () -> {
                        var builder = ClassDeclarationDtoBuilder.create().name("Host");
                        f.configure().accept(builder);
                        var exception =
                            assertThrows(
                                CodeGenerationException.class,
                                () -> validate(builder.build(), ANNOTATION_TYPES));
                        assertTrue(
                            exception.getMessage().contains(f.element()), exception::getMessage);
                        assertTrue(
                            exception.getMessage().contains(Single.class.getCanonicalName()),
                            exception::getMessage);
                      }));
    }

    @TestFactory
    Stream<DynamicTest> rejectsDuplicatesInsideCompositeTypes() {
      return Stream.<TypeName>of(
              TypeNameArray.of(duplicateType()),
              new TypeNameGeneric(TypeName.of(List.class), duplicateType()),
              new TypeNameNested(duplicateType(), "N"),
              new TypeNameGeneric(
                  TypeName.of(List.class), TypeNameWildcard.extendsBound(duplicateType())))
          .map(
              type ->
                  DynamicTest.dynamicTest(
                      type.getClass().getSimpleName(),
                      () -> {
                        var target =
                            ClassDeclarationDtoBuilder.create()
                                .name("Host")
                                .field(f -> f.fieldName("data").fieldType(type))
                                .build();
                        assertThrows(
                            CodeGenerationException.class,
                            () -> validate(target, ANNOTATION_TYPES));
                      }));
    }

    @Test
    void classAdderAndCopyRetainIdenticalAnnotations() {
      var target =
          ClassDeclarationDtoBuilder.create()
              .name("Host")
              .annotation(annotation(Tag.class))
              .annotation(annotation(Tag.class))
              .build();
      target.addAnnotation(annotation(Tag.class));
      assertEquals(3, target.getAnnotations().size());
      assertEquals(target.getAnnotations(), target.with(b -> {}).getAnnotations());
      assertDoesNotThrow(() -> validate(target, ANNOTATION_TYPES));
    }

    @Test
    void repeatableAnnotationsWithDifferentMembersAreAllowed() {
      var first = annotation(Tag.class);
      var second = annotation(Tag.class);
      first.addMember("value", "1");
      second.addMember("value", "2");
      var target =
          ClassDeclarationDtoBuilder.create()
              .name("Host")
              .annotation(first)
              .annotation(second)
              .build();
      assertDoesNotThrow(() -> validate(target, ANNOTATION_TYPES));
    }

    @Test
    void nonRepeatableAnnotationsWithDifferentMembersAreRejected() {
      var first = annotation(Single.class);
      var second = annotation(Single.class);
      first.addMember("value", "1");
      second.addMember("value", "2");
      var target =
          ClassDeclarationDtoBuilder.create()
              .name("Host")
              .annotation(first)
              .annotation(second)
              .build();
      assertThrows(CodeGenerationException.class, () -> validate(target, ANNOTATION_TYPES));
    }

    @Test
    void differentAnnotationTypesAndSeparateElementsAreAllowed() {
      var target =
          ClassDeclarationDtoBuilder.create()
              .name("Host")
              .annotation(annotation(Single.class))
              .annotation(annotation(Deprecated.class))
              .method(m -> m.methodName("run").annotation(annotation(Single.class)))
              .build();
      assertDoesNotThrow(() -> validate(target, ANNOTATION_TYPES));
    }

    @Test
    void unresolvedAnnotationTypesAreNotRejected() {
      var annotation =
          AnnotationDtoBuilder.create().annotationType("not.loadable", "Unknown").build();
      var target =
          ClassDeclarationDtoBuilder.create()
              .name("Host")
              .annotation(annotation)
              .annotation(annotation)
              .build();
      assertEquals(2, target.getAnnotations().size());
      assertDoesNotThrow(() -> validate(target, ANNOTATION_TYPES));
    }

    @Test
    void emptyAnnotationsAreAllowed() {
      assertDoesNotThrow(
          () ->
              validate(ClassDeclarationDtoBuilder.create().name("Host").build(), ANNOTATION_TYPES));
    }

    private static final AnnotationTypeResolver ANNOTATION_TYPES =
        name -> {
          if (name.equals(Single.class.getCanonicalName())
              || name.equals(Deprecated.class.getCanonicalName())) {
            return Optional.of(false);
          }
          if (name.equals(Tag.class.getCanonicalName())) {
            return Optional.of(true);
          }
          return Optional.empty();
        };

    @Target({
      ElementType.TYPE,
      ElementType.METHOD,
      ElementType.CONSTRUCTOR,
      ElementType.PARAMETER,
      ElementType.TYPE_USE
    })
    @interface Single {
      int value() default 0;
    }

    @Repeatable(Tags.class)
    @interface Tag {
      int value() default 0;
    }

    @interface Tags {
      Tag[] value();
    }

    private static AnnotationDto annotation(Class<?> type) {
      return AnnotationDtoBuilder.create()
          .annotationType(TypeName.parse(type.getCanonicalName()))
          .build();
    }

    private static TypeName duplicateType() {
      TypeName type = TypeName.of(String.class);
      type.addAnnotation(annotation(Single.class));
      type.addAnnotation(annotation(Single.class));
      return type;
    }
  }

  private static void validate(TypeDeclarationDto declaration) throws CodeGenerationException {
    GenerationTargetValidator.validate(target(declaration));
  }

  private static void validate(TypeDeclarationDto declaration, AnnotationTypeResolver resolver)
      throws CodeGenerationException {
    GenerationTargetValidator.validate(target(declaration), resolver);
  }

  private static void validate(GenerationTargetDto target) throws CodeGenerationException {
    GenerationTargetValidator.validate(target);
  }

  private static GenerationTargetDto target(TypeDeclarationDto declaration) {
    return GenerationTargetDtoBuilder.create()
        .packageName("com.example")
        .declaration(declaration)
        .build();
  }

  private static void assertFailsValidationWithMessage(
      String expectedMessage, TypeDeclarationDto declaration) {
    var exception = assertThrows(CodeGenerationException.class, () -> validate(declaration));
    assertTrue(exception.getMessage().contains(expectedMessage), exception::getMessage);
  }

  private static void assertFailsValidationWithMessage(
      String expectedMessage, GenerationTargetDto target) {
    var exception = assertThrows(CodeGenerationException.class, () -> validate(target));
    assertTrue(exception.getMessage().contains(expectedMessage), exception::getMessage);
  }
}
