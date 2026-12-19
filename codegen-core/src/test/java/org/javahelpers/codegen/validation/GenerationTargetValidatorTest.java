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
import org.javahelpers.codegen.model.core.GenerationTargetClassDto;
import org.javahelpers.codegen.model.core.GenerationTargetClassDtoBuilder;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;
import org.javahelpers.codegen.model.type.NestedTypeDto.NestedTypeKind;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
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
    var target = GenerationTargetClassDtoBuilder.create().typeName("test", "Target").build();
    var exception =
        assertThrows(
            NullPointerException.class, () -> GenerationTargetValidator.validate(target, null));
    assertEquals("resolver cannot be null", exception.getMessage());
  }

  @Test
  void validTargetPasses() {
    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.create()
                    .typeName("com.example", "Target")
                    .classField(
                        f ->
                            f.fieldName("value")
                                .fieldType(String.class)
                                .visibility(org.javahelpers.codegen.enums.AccessModifier.PRIVATE))
                    .method(
                        m ->
                            m.methodName("run")
                                .parameter(
                                    p -> p.parameterName("input").parameterTypeName(String.class)))
                    .build()));
  }

  @Test
  void blankMethodParameterFails() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .method(
                            m ->
                                m.methodName("run")
                                    .parameter(
                                        p -> p.parameterName(" ").parameterTypeName(String.class)))
                        .build()));
    assertTrue(
        thrown.getMessage().contains("Unnamed parameter in method 'run' of com.example.Target"));
  }

  @Test
  void duplicateParameterNamesFail() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .method(
                            m ->
                                m.methodName("run")
                                    .parameter(
                                        p ->
                                            p.parameterName("input")
                                                .parameterTypeName(String.class))
                                    .parameter(
                                        p ->
                                            p.parameterName("input")
                                                .parameterTypeName(Integer.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("Duplicate parameter name 'input'"));
  }

  @Test
  void duplicateMethodSignaturesFail() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .method(
                            m ->
                                m.methodName("run")
                                    .parameter(
                                        p -> p.parameterName("a").parameterTypeName(String.class)))
                        .method(
                            m ->
                                m.methodName("run")
                                    .parameter(
                                        p -> p.parameterName("b").parameterTypeName(String.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("Duplicate method signature"));
  }

  @Test
  void overloadsWithDifferentTypesPass() {
    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.create()
                    .typeName("com.example", "Target")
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
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .classField(f -> f.fieldName("value").fieldType(String.class))
                        .classField(f -> f.fieldName("value").fieldType(Integer.class))
                        .build()));
    assertTrue(thrown.getMessage().contains("Duplicate field name 'value'"));
  }

  @Test
  void duplicateNestedTypeNamesFail() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .nestedType(n -> n.typeName("With").kind(NestedTypeKind.INTERFACE))
                        .nestedType(n -> n.typeName("With").kind(NestedTypeKind.CLASS))
                        .build()));
    assertTrue(thrown.getMessage().contains("Duplicate nested type name 'With'"));
  }

  @Test
  void nestedTypeCollidingWithTargetClassFails() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .nestedType(n -> n.typeName("Target").kind(NestedTypeKind.CLASS))
                        .build()));
    assertTrue(thrown.getMessage().contains("collides with the target class name"));
  }

  @Test
  void reservedWordFieldNameFails() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .classField(f -> f.fieldName("class").fieldType(String.class))
                        .build()));
    assertTrue(thrown.getMessage().contains("'class' is a Java reserved word"));
  }

  @Test
  void illegalIdentifierParameterNameFails() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .method(
                            m ->
                                m.methodName("run")
                                    .parameter(
                                        p ->
                                            p.parameterName("1st").parameterTypeName(String.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("'1st' is not a legal Java identifier"));
  }

  /** Type references may share simple names because generators can fully qualify them. */
  @Test
  void simpleNameCollisionOfReferencedTypesPasses() {
    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.create()
                    .typeName("com.example", "Target")
                    .classField(f -> f.fieldName("utilDate").fieldType("java.util", "Date"))
                    .classField(f -> f.fieldName("sqlDate").fieldType("java.sql", "Date"))
                    .build()));
  }

  @Test
  void allViolationsCollectedInOneException() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .classField(f -> f.fieldName("value").fieldType(String.class))
                        .classField(f -> f.fieldName("value").fieldType(String.class))
                        .classField(f -> f.fieldName("class").fieldType(String.class))
                        .build()));
    assertTrue(thrown.getMessage().contains("Duplicate field name"));
    assertTrue(thrown.getMessage().contains("reserved word"));
  }

  @Test
  void blankConstructorParameterFails() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .constructor(
                            c ->
                                c.parameter(
                                    p -> p.parameterName("").parameterTypeName(String.class)))
                        .build()));
    assertTrue(
        thrown.getMessage().contains("Unnamed parameter in constructor of com.example.Target"));
  }

  @Test
  void nestedTypeMethodViolationsAreReported() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .nestedType(
                            n ->
                                n.typeName("With")
                                    .kind(NestedTypeKind.INTERFACE)
                                    .method(
                                        m ->
                                            m.methodName("with")
                                                .parameter(
                                                    p ->
                                                        p.parameterName(" ")
                                                            .parameterTypeName(String.class))))
                        .build()));
    assertTrue(thrown.getMessage().contains("Unnamed parameter in method 'with'"));
  }

  /** Nested interfaces cannot declare constructors in Java. */
  @Test
  void constructorOnNestedInterfaceFails() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .nestedType(
                            n ->
                                n.typeName("With")
                                    .kind(NestedTypeKind.INTERFACE)
                                    .constructor(c -> {}))
                        .build()));
    assertTrue(thrown.getMessage().contains("cannot have constructors"));
  }

  /** Fields on nested interfaces are implicit constants and cannot be generated as declared. */
  @Test
  void fieldOnNestedInterfaceFails() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .nestedType(
                            n ->
                                n.typeName("With")
                                    .kind(NestedTypeKind.INTERFACE)
                                    .classField(f -> f.fieldName("value").fieldType(String.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("must be static, final and initialized"));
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
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .nestedType(
                            n ->
                                n.typeName("With")
                                    .kind(NestedTypeKind.INTERFACE)
                                    .classField(
                                        f -> {
                                          f.fieldName("value")
                                              .fieldType(String.class)
                                              .isStatic(isStatic)
                                              .isFinal(isFinal);
                                          if (initialized) {
                                            f.literalInitializer(
                                                """
                                                "hi"
                                                """
                                                    .strip());
                                          }
                                        }))
                        .build()));
    assertTrue(thrown.getMessage().contains("must be static, final and initialized"));
  }

  /** Constants (static, final, initialized) are legal on nested interfaces. */
  @Test
  void constantOnNestedInterfacePasses() throws Exception {
    GenerationTargetValidator.validate(
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .nestedType(
                n ->
                    n.typeName("With")
                        .kind(NestedTypeKind.INTERFACE)
                        .classField(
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
            .build());
  }

  /** Nested classes may declare fields and constructors; their content is validated recursively. */
  @Test
  void nestedClassMemberViolationsAreReported() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .nestedType(
                            n ->
                                n.typeName("Holder")
                                    .kind(NestedTypeKind.CLASS)
                                    .classField(f -> f.fieldName("class").fieldType(String.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("class"));
  }

  /** Valid fields and constructors on nested classes pass validation. */
  @Test
  void validNestedClassMembersPass() {
    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.create()
                    .typeName("com.example", "Target")
                    .nestedType(
                        n ->
                            n.typeName("Holder")
                                .kind(NestedTypeKind.CLASS)
                                .classField(f -> f.fieldName("value").fieldType(String.class))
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
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .method(
                            m ->
                                m.methodName("run")
                                    .returnType(String.class)
                                    .modifier(AccessModifier.PUBLIC)
                                    .parameter(
                                        p -> p.parameterName("a").parameterTypeName(String.class)))
                        .method(
                            m ->
                                m.methodName("run")
                                    .returnType(Integer.class)
                                    .modifier(AccessModifier.PRIVATE)
                                    .parameter(
                                        p -> p.parameterName("b").parameterTypeName(String.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("Duplicate method signature"));
  }

  /** Generic type arguments are erased and do not make two parameter lists distinct. */
  @Test
  void genericArgumentsDoNotChangeErasedSignature() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .method(
                            m ->
                                m.methodName("run")
                                    .parameter(
                                        p ->
                                            p.parameterName("a")
                                                .parameterTypeNameGeneric(
                                                    java.util.List.class, String.class)))
                        .method(
                            m ->
                                m.methodName("run")
                                    .parameter(
                                        p ->
                                            p.parameterName("b")
                                                .parameterTypeNameGeneric(
                                                    java.util.List.class, Integer.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("Duplicate method signature"));
  }

  /** Varargs and the corresponding array type have the same Java signature. */
  @Test
  void arraySignaturesDoNotConfuseScalarAndArrayTypes() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .method(
                            m ->
                                m.methodName("run")
                                    .parameter(
                                        p ->
                                            p.parameterName("varargs")
                                                .parameterTypeNameArray(String.class)))
                        .method(
                            m ->
                                m.methodName("run")
                                    .parameter(
                                        p ->
                                            p.parameterName("array")
                                                .parameterTypeNameArray(String.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("java.lang.String[]"));

    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.create()
                    .typeName("com.example", "Target")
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
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .method(
                            m ->
                                m.methodName("run")
                                    .parameter(
                                        p ->
                                            p.parameterName(" input ")
                                                .parameterTypeName(String.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("not a legal Java identifier"));
  }

  /** Explicit imports participate in simple-name collision validation. */
  @Test
  void explicitImportCollisionFails() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .importStatement(new TypeName("java.util", "Date"))
                        .importStatement(new TypeName("java.sql", "Date"))
                        .build()));
    assertTrue(thrown.getMessage().contains("Simple name collision"));
  }

  /** Two static imports of the same member name from different owners cannot both be used. */
  @Test
  void staticImportCollisionFails() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .importStatement(new StaticImport(TypeName.of(String.class), "valueOf"))
                        .importStatement(new StaticImport(TypeName.of(Integer.class), "valueOf"))
                        .build()));
    assertTrue(thrown.getMessage().contains("Static import collision"));
  }

  /** Repeated static imports of the very same member are not a collision. */
  @Test
  void identicalStaticImportsPass() {
    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.create()
                    .typeName("com.example", "Target")
                    .importStatement(new StaticImport(TypeName.of(String.class), "valueOf"))
                    .importStatement(new StaticImport(TypeName.of(String.class), "valueOf"))
                    .build()));
  }

  /** Method type variables are name-bearing and therefore validated as well. */
  @Test
  void reservedWordMethodTypeVariableFails() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .method(m -> m.methodName("run").genericParameter(g -> g.name("class")))
                        .build()));
    assertTrue(thrown.getMessage().contains("type variable 'class' is a Java reserved word"));
  }

  /** Type-variable names do not matter after erasure; their first bounds do. */
  @Test
  void typeVariableErasureFollowsJavaSignatureRules() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .method(
                            m ->
                                m.methodName("run")
                                    .genericParameter(g -> g.name("T"))
                                    .parameter(
                                        p ->
                                            p.parameterName("a")
                                                .parameterTypeName(new TypeNameVariable("T"))))
                        .method(
                            m ->
                                m.methodName("run")
                                    .genericParameter(g -> g.name("S"))
                                    .parameter(
                                        p ->
                                            p.parameterName("b")
                                                .parameterTypeName(new TypeNameVariable("S"))))
                        .build()));
    assertTrue(thrown.getMessage().contains("Duplicate method signature"));

    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.create()
                    .typeName("com.example", "Target")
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
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .generic(g -> g.name("T").upperBound(Number.class))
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
                                    .parameter(
                                        p ->
                                            p.parameterName("raw").parameterTypeName(Number.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("Duplicate method signature"));
  }

  /** Constructor parameter names and access modifiers do not make signatures distinct. */
  @Test
  void duplicateConstructorSignaturesFail() {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Target")
                        .constructor(
                            c ->
                                c.parameter(
                                    p -> p.parameterName("first").parameterTypeName(String.class)))
                        .constructor(
                            c ->
                                c.parameter(
                                    p -> p.parameterName("second").parameterTypeName(String.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("Duplicate constructor signature"));
  }

  @Test
  void safeVarargsAcceptedOnFinalStaticAndPrivateMethods() {
    for (var method :
        List.of(
            buildSafeVarargsMethod(m -> m.isFinal(true)),
            buildSafeVarargsMethod(m -> m.isStatic(true)),
            buildSafeVarargsMethod(m -> m.modifier(AccessModifier.PRIVATE)))) {
      assertDoesNotThrow(
          () ->
              GenerationTargetValidator.validate(
                  GenerationTargetClassDtoBuilder.create()
                      .typeName("com.example", "Host")
                      .method(method)
                      .build()));
    }
  }

  @Test
  void safeVarargsRejectedOnOverridableMethod() {
    CodeGenerationException exception =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Host")
                        .method(buildSafeVarargsMethod(m -> {}))
                        .build()));
    assertTrue(exception.getMessage().contains("neither final, static nor private"));
  }

  private static MethodDto buildSafeVarargsMethod(Consumer<MethodDtoBuilder> customizer) {
    var builder =
        MethodDtoBuilder.create()
            .methodName("safe")
            .returnType(TypeNamePrimitive.VOID)
            .modifier(AccessModifier.PUBLIC)
            .annotation(AnnotationDtoBuilder.create().annotationType(SafeVarargs.class).build())
            .parameter(
                p ->
                    p.parameterName("values")
                        .parameterTypeNameArray(new TypeNameGeneric(List.class, String.class)));
    customizer.accept(builder);
    return builder.build();
  }

  @Test
  void annotationKindLiteralInitializerIsRejected() {
    GenerationTargetClassDto target =
        GenerationTargetClassDtoBuilder.create()
            .typeName("test", "Target")
            .classField(
                f ->
                    f.fieldName("marker")
                        .fieldType(org.javahelpers.codegen.model.type.TypeName.of(String.class))
                        .literalInitializer(
                            new org.javahelpers.codegen.model.expression.ValueExpression(
                                org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder
                                    .create()
                                    .annotationType("test.anno", "Marker")
                                    .build())))
            .build();

    CodeGenerationException exception =
        assertThrows(
            CodeGenerationException.class, () -> GenerationTargetValidator.validate(target));
    assertTrue(
        exception.getMessage().contains("marker"),
        "violation should name the field: " + exception.getMessage());
  }

  @Nested
  class DuplicateAnnotations {
    @TestFactory
    Stream<DynamicTest> rejectsDuplicatesOnEachElement() {
      var duplicate = annotation(Single.class);
      record Fixture(String element, Consumer<GenerationTargetClassDtoBuilder> configure) {}
      return Stream.of(
              new Fixture("class", b -> b.classAnnotation(duplicate).classAnnotation(duplicate)),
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
                  "nested type 'N'",
                  b ->
                      b.nestedType(
                          n -> n.typeName("N").annotation(duplicate).annotation(duplicate))),
              new Fixture(
                  "type-use on field 'data'",
                  b -> b.classField(f -> f.fieldName("data").fieldType(duplicateType()))),
              new Fixture(
                  "interface 'Runnable'",
                  b -> {
                    var type = new InterfaceName("java.lang", "Runnable");
                    type.addAnnotation(duplicate);
                    type.addAnnotation(duplicate);
                    b.interfaceName(type);
                  }))
          .map(
              f ->
                  DynamicTest.dynamicTest(
                      f.element(),
                      () -> {
                        var builder =
                            GenerationTargetClassDtoBuilder.create().typeName("test", "Host");
                        f.configure().accept(builder);
                        var exception =
                            assertThrows(
                                CodeGenerationException.class,
                                () ->
                                    GenerationTargetValidator.validate(
                                        builder.build(), ANNOTATION_TYPES));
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
                            GenerationTargetClassDtoBuilder.create()
                                .typeName("test", "Host")
                                .classField(f -> f.fieldName("data").fieldType(type))
                                .build();
                        assertThrows(
                            CodeGenerationException.class,
                            () -> GenerationTargetValidator.validate(target, ANNOTATION_TYPES));
                      }));
    }

    @Test
    void classAdderAndCopyRetainIdenticalAnnotations() {
      var target =
          GenerationTargetClassDtoBuilder.create()
              .typeName("test", "Host")
              .classAnnotation(annotation(Tag.class))
              .classAnnotation(annotation(Tag.class))
              .build();
      target.addClassAnnotation(annotation(Tag.class));
      assertEquals(3, target.getClassAnnotations().size());
      assertEquals(target.getClassAnnotations(), target.with(b -> {}).getClassAnnotations());
      assertDoesNotThrow(() -> GenerationTargetValidator.validate(target, ANNOTATION_TYPES));
    }

    @Test
    void repeatableAnnotationsWithDifferentMembersAreAllowed() {
      var first = annotation(Tag.class);
      var second = annotation(Tag.class);
      first.addMember("value", "1");
      second.addMember("value", "2");
      var target =
          GenerationTargetClassDtoBuilder.create()
              .typeName("test", "Host")
              .classAnnotation(first)
              .classAnnotation(second)
              .build();
      assertDoesNotThrow(() -> GenerationTargetValidator.validate(target, ANNOTATION_TYPES));
    }

    @Test
    void nonRepeatableAnnotationsWithDifferentMembersAreRejected() {
      var first = annotation(Single.class);
      var second = annotation(Single.class);
      first.addMember("value", "1");
      second.addMember("value", "2");
      var target =
          GenerationTargetClassDtoBuilder.create()
              .typeName("test", "Host")
              .classAnnotation(first)
              .classAnnotation(second)
              .build();
      assertThrows(
          CodeGenerationException.class,
          () -> GenerationTargetValidator.validate(target, ANNOTATION_TYPES));
    }

    @Test
    void differentAnnotationTypesAndSeparateElementsAreAllowed() {
      var target =
          GenerationTargetClassDtoBuilder.create()
              .typeName("test", "Host")
              .classAnnotation(annotation(Single.class))
              .classAnnotation(annotation(Deprecated.class))
              .method(m -> m.methodName("run").annotation(annotation(Single.class)))
              .build();
      assertDoesNotThrow(() -> GenerationTargetValidator.validate(target, ANNOTATION_TYPES));
    }

    @Test
    void unresolvedAnnotationTypesAreNotRejected() {
      var annotation =
          AnnotationDtoBuilder.create().annotationType("not.loadable", "Unknown").build();
      var target =
          GenerationTargetClassDtoBuilder.create()
              .typeName("test", "Host")
              .classAnnotation(annotation)
              .classAnnotation(annotation)
              .build();
      assertEquals(2, target.getClassAnnotations().size());
      assertDoesNotThrow(() -> GenerationTargetValidator.validate(target, ANNOTATION_TYPES));
    }

    @Test
    void emptyAnnotationsAreAllowed() {
      assertDoesNotThrow(
          () ->
              GenerationTargetValidator.validate(
                  GenerationTargetClassDtoBuilder.create().typeName("test", "Host").build(),
                  ANNOTATION_TYPES));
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
}
