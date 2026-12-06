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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Consumer;
import org.javahelpers.codegen.CodeGenerationException;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.core.GenerationTargetClassDtoBuilder;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;
import org.javahelpers.codegen.model.type.NestedTypeDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.junit.jupiter.api.Test;

/** Tests for backend-independent generation-target validation. */
class GenerationTargetValidatorTest {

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
                        .nestedType(
                            n -> n.typeName("With").kind(NestedTypeDto.NestedTypeKind.INTERFACE))
                        .nestedType(
                            n -> n.typeName("With").kind(NestedTypeDto.NestedTypeKind.CLASS))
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
                        .nestedType(
                            n -> n.typeName("Target").kind(NestedTypeDto.NestedTypeKind.CLASS))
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
                                    .kind(NestedTypeDto.NestedTypeKind.INTERFACE)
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
                                    .kind(NestedTypeDto.NestedTypeKind.INTERFACE)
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
                                    .kind(NestedTypeDto.NestedTypeKind.INTERFACE)
                                    .classField(f -> f.fieldName("value").fieldType(String.class)))
                        .build()));
    assertTrue(thrown.getMessage().contains("implicit constants"));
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
                                    .kind(NestedTypeDto.NestedTypeKind.CLASS)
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
                                .kind(NestedTypeDto.NestedTypeKind.CLASS)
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
            .annotation(AnnotationDtoBuilder.create().annotationType(SafeVarargs.class).build());
    customizer.accept(builder);
    return builder.build();
  }
}
