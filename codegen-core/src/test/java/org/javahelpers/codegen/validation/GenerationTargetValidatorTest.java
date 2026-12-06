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

import org.javahelpers.codegen.CodeGenerationException;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.core.ClassFieldDtoBuilder;
import org.javahelpers.codegen.model.core.GenerationTargetClassDto;
import org.javahelpers.codegen.model.core.GenerationTargetClassDtoBuilder;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.method.ConstructorDtoBuilder;
import org.javahelpers.codegen.model.type.GenericParameterDtoBuilder;
import org.javahelpers.codegen.model.type.NestedTypeDto;
import org.javahelpers.codegen.model.type.TypeKind;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.junit.jupiter.api.Assertions;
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
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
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
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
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
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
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
    assertFailsValidationWithMessage(
        "Duplicate field name 'value'",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .classField(f -> f.fieldName("value").fieldType(String.class))
            .classField(f -> f.fieldName("value").fieldType(Integer.class))
            .build());
  }

  @Test
  void duplicateNestedTypeNamesFail() {
    assertFailsValidationWithMessage(
        "Duplicate nested type name 'With'",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .nestedType(n -> n.typeName("With").kind(NestedTypeDto.NestedTypeKind.INTERFACE))
            .nestedType(n -> n.typeName("With").kind(NestedTypeDto.NestedTypeKind.CLASS))
            .build());
  }

  @Test
  void nestedTypeCollidingWithTargetClassFails() {
    assertFailsValidationWithMessage(
        "collides with the target class name",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .nestedType(n -> n.typeName("Target").kind(NestedTypeDto.NestedTypeKind.CLASS))
            .build());
  }

  @Test
  void reservedWordFieldNameFails() {
    assertFailsValidationWithMessage(
        "'class' is a Java reserved word",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .classField(f -> f.fieldName("class").fieldType(String.class))
            .build());
  }

  @Test
  void illegalIdentifierParameterNameFails() {
    assertFailsValidationWithMessage(
        "'1st' is not a legal Java identifier",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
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
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.create()
                    .typeName("com.example", "Target")
                    .classField(f -> f.fieldName("utilDate").fieldType("java.util", "Date"))
                    .classField(f -> f.fieldName("sqlDate").fieldType("java.sql", "Date"))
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
    assertFailsValidationWithMessage(
        "Unnamed parameter in constructor of com.example.Target",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .constructor(c -> c.parameter(p -> p.parameterName("").parameterTypeName(String.class)))
            .build());
  }

  @Test
  void nestedTypeMethodViolationsAreReported() {
    assertFailsValidationWithMessage(
        "Unnamed parameter in method 'with'",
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
                                        p -> p.parameterName(" ").parameterTypeName(String.class))))
            .build());
  }

  /** Nested interfaces cannot declare constructors in Java. */
  @Test
  void constructorOnNestedInterfaceFails() {
    assertFailsValidationWithMessage(
        "cannot have constructors",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .nestedType(
                n ->
                    n.typeName("With")
                        .kind(NestedTypeDto.NestedTypeKind.INTERFACE)
                        .constructor(c -> {}))
            .build());
  }

  /** Fields on nested interfaces are implicit constants and cannot be generated as declared. */
  @Test
  void fieldOnNestedInterfaceFails() {
    assertFailsValidationWithMessage(
        "implicit constants",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .nestedType(
                n ->
                    n.typeName("With")
                        .kind(NestedTypeDto.NestedTypeKind.INTERFACE)
                        .classField(f -> f.fieldName("value").fieldType(String.class)))
            .build());
  }

  /** Nested classes may declare fields and constructors; their content is validated recursively. */
  @Test
  void nestedClassMemberViolationsAreReported() {
    assertFailsValidationWithMessage(
        "class",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .nestedType(
                n ->
                    n.typeName("Holder")
                        .kind(NestedTypeDto.NestedTypeKind.CLASS)
                        .classField(f -> f.fieldName("class").fieldType(String.class)))
            .build());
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
    assertFailsValidationWithMessage(
        "Duplicate method signature",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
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
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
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
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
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
    assertFailsValidationWithMessage(
        "not a legal Java identifier",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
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
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .importStatement(new TypeName("java.util", "Date"))
            .importStatement(new TypeName("java.sql", "Date"))
            .build());
  }

  /** Two static imports of the same member name from different owners cannot both be used. */
  @Test
  void staticImportCollisionFails() {
    assertFailsValidationWithMessage(
        "Static import collision",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .importStatement(new StaticImport(TypeName.of(String.class), "valueOf"))
            .importStatement(new StaticImport(TypeName.of(Integer.class), "valueOf"))
            .build());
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
    assertFailsValidationWithMessage(
        "type variable 'class' is a Java reserved word",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .method(m -> m.methodName("run").genericParameter(g -> g.name("class")))
            .build());
  }

  /** Type-variable names do not matter after erasure; their first bounds do. */
  @Test
  void typeVariableErasureFollowsJavaSignatureRules() {
    assertFailsValidationWithMessage(
        "Duplicate method signature",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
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
    assertFailsValidationWithMessage(
        "Duplicate method signature",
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
                        .parameter(p -> p.parameterName("raw").parameterTypeName(Number.class)))
            .build());
  }

  /** Constructor parameter names and access modifiers do not make signatures distinct. */
  @Test
  void duplicateConstructorSignaturesFail() {
    assertFailsValidationWithMessage(
        "Duplicate constructor signature",
        GenerationTargetClassDtoBuilder.create()
            .typeName("com.example", "Target")
            .constructor(
                c -> c.parameter(p -> p.parameterName("first").parameterTypeName(String.class)))
            .constructor(
                c -> c.parameter(p -> p.parameterName("second").parameterTypeName(String.class)))
            .build());
  }

  @Test
  void interfaceWithConstructorsIsRejected() {
    CodeGenerationException exception =
        assertThrows(
            CodeGenerationException.class,
            () -> GenerationTargetValidator.validate(interfaceWithConstructor()));
    assertTrue(exception.getMessage().contains("interfaces cannot have constructors"));
  }

  @Test
  void interfaceWithFieldsIsRejected() {
    CodeGenerationException exception =
        assertThrows(
            CodeGenerationException.class,
            () -> GenerationTargetValidator.validate(interfaceWithField()));
    assertTrue(exception.getMessage().contains("implicit constants"));
  }

  @Test
  void enumWithGenericsIsRejected() {
    CodeGenerationException exception =
        assertThrows(
            CodeGenerationException.class,
            () -> GenerationTargetValidator.validate(enumWithGenerics()));
    assertTrue(exception.getMessage().contains("enums cannot be generic"));
  }

  @Test
  void recordComponentFieldWithInitializerIsRejected() {
    CodeGenerationException exception =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.createRecord()
                        .typeName("com.example", "Target")
                        .recordComponent(
                            f ->
                                f.fieldName("x")
                                    .fieldType(String.class)
                                    .literalInitializer("\"init\""))
                        .build()));
    assertTrue(exception.getMessage().contains("literal initializer"));
  }

  @Test
  void recordWithPlainComponentFieldsPasses() {
    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.createRecord()
                    .typeName("com.example", "Target")
                    .recordComponent(f -> f.fieldName("x").fieldType(String.class))
                    .build()));
  }

  @Test
  void enumConstantsOnTargetAreRejected() {
    // enum constants on the target are prohibited regardless of kind: top-level enum rendering
    // is not implemented yet, constants would be silently dropped — nested enums are unaffected
    CodeGenerationException exception =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.createEnum()
                        .enumConstant("A")
                        .typeName("com.example", "Target")
                        .build()));
    assertTrue(exception.getMessage().contains("not supported yet"));
  }

  @Test
  void annotationTypeWithConstructorsIsRejected() {
    CodeGenerationException exception =
        assertThrows(
            CodeGenerationException.class,
            () -> GenerationTargetValidator.validate(annotationTypeWithConstructor()));
    assertTrue(exception.getMessage().contains("annotation types cannot have constructors"));
  }

  @Test
  void annotationElementWithVoidReturnIsRejected() {
    CodeGenerationException exception =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.createAnnotationType()
                        .typeName("com.example", "A")
                        .method(
                            m ->
                                m.methodName("broken")
                                    .returnType(
                                        org.javahelpers.codegen.model.type.TypeNamePrimitive.VOID)
                                    .modifier(AccessModifier.PUBLIC))
                        .build()));
    assertTrue(exception.getMessage().contains("must return a value"));
  }

  @Test
  void genericAnnotationElementIsRejected() {
    CodeGenerationException exception =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.createAnnotationType()
                        .typeName("com.example", "A")
                        .method(
                            m ->
                                m.methodName("broken")
                                    .returnType(String.class)
                                    .modifier(AccessModifier.PUBLIC)
                                    .genericParameter(g -> g.name("T")))
                        .build()));
    assertTrue(exception.getMessage().contains("cannot declare type parameters"));
  }

  @Test
  void nestedAnnotationElementWithParametersIsRejected() {
    CodeGenerationException exception =
        assertThrows(
            CodeGenerationException.class,
            () ->
                GenerationTargetValidator.validate(
                    GenerationTargetClassDtoBuilder.create()
                        .typeName("com.example", "Host")
                        .nestedType(
                            n ->
                                n.typeName("Marker")
                                    .kind(
                                        org.javahelpers.codegen.model.type.NestedTypeDto
                                            .NestedTypeKind.ANNOTATION_TYPE)
                                    .method(
                                        m ->
                                            m.methodName("value")
                                                .returnType(String.class)
                                                .parameter(
                                                    pa ->
                                                        pa.parameterName("illegal")
                                                            .parameterTypeName(String.class))))
                        .build()));
    assertTrue(exception.getMessage().contains("annotation elements cannot have parameters"));
  }

  @Test
  void validEnumAndRecordPass() {
    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.createEnum()
                    .typeName("com.example", "SomeEnum")
                    .build()));
    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.createRecord()
                    .typeName("com.example", "SomeRecord")
                    .recordComponent(f -> f.fieldName("x").fieldType(String.class))
                    .build()));
  }

  @Test
  void factoryMethodsPresetKind() {
    var enumTarget =
        GenerationTargetClassDtoBuilder.createEnum().typeName("com.example", "E").build();
    Assertions.assertEquals(TypeKind.ENUM, enumTarget.getKind());
    var interfaceTarget =
        GenerationTargetClassDtoBuilder.createInterface().typeName("com.example", "I").build();
    Assertions.assertEquals(TypeKind.INTERFACE, interfaceTarget.getKind());
    var recordTarget =
        GenerationTargetClassDtoBuilder.createRecord().typeName("com.example", "R").build();
    Assertions.assertEquals(TypeKind.RECORD, recordTarget.getKind());
    var annotationTarget =
        GenerationTargetClassDtoBuilder.createAnnotationType().typeName("com.example", "A").build();
    Assertions.assertEquals(TypeKind.ANNOTATION_TYPE, annotationTarget.getKind());
  }

  @Test
  void recordConstructorWithArbitraryParametersPasses() {
    // records allow overloaded constructors with any parameters as long as they delegate to the
    // canonical constructor — delegation is the user's responsibility, not validated here
    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.createRecord()
                    .typeName("com.example", "Target")
                    .recordComponent(f -> f.fieldName("x").fieldType(String.class))
                    .constructor(
                        c ->
                            c.parameter(
                                p -> p.parameterName("other").parameterTypeName(String.class)))
                    .build()));
  }

  @Test
  void recordConstructorWithoutParametersPasses() {
    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.createRecord()
                    .typeName("com.example", "Target")
                    .recordComponent(f -> f.fieldName("x").fieldType(String.class))
                    .constructor(c -> {})
                    .build()));
  }

  @Test
  void recordConstructorMatchingComponentsPasses() {
    assertDoesNotThrow(
        () ->
            GenerationTargetValidator.validate(
                GenerationTargetClassDtoBuilder.createRecord()
                    .typeName("com.example", "Target")
                    .recordComponent(f -> f.fieldName("x").fieldType(String.class))
                    .constructor(
                        c -> c.parameter(p -> p.parameterName("x").parameterTypeName(String.class)))
                    .build()));
  }

  /**
   * Asserts that validating the target fails with a {@link CodeGenerationException} containing the
   * expected message.
   *
   * @param expectedMessage expected message fragment
   * @param target generation target to validate
   */
  private static void assertFailsValidationWithMessage(
      String expectedMessage, GenerationTargetClassDto target) {
    CodeGenerationException thrown =
        assertThrows(
            CodeGenerationException.class, () -> GenerationTargetValidator.validate(target));
    assertTrue(thrown.getMessage().contains(expectedMessage));
  }

  // illegal kind states cannot be expressed through the specialized builders (by design) — the
  // negative validation tests construct them through the mutable DTO directly

  private static GenerationTargetClassDto interfaceWithConstructor() {
    GenerationTargetClassDto dto =
        GenerationTargetClassDtoBuilder.createInterface().typeName("com.example", "Target").build();
    dto.addConstructor(ConstructorDtoBuilder.create().build());
    return dto;
  }

  private static GenerationTargetClassDto interfaceWithField() {
    GenerationTargetClassDto dto =
        GenerationTargetClassDtoBuilder.createInterface().typeName("com.example", "Target").build();
    dto.addClassField(ClassFieldDtoBuilder.create().fieldName("x").fieldType(String.class).build());
    return dto;
  }

  private static GenerationTargetClassDto enumWithGenerics() {
    GenerationTargetClassDto dto =
        GenerationTargetClassDtoBuilder.createEnum().typeName("com.example", "Target").build();
    dto.addGeneric(GenericParameterDtoBuilder.create().name("T").build());
    return dto;
  }

  private static GenerationTargetClassDto annotationTypeWithConstructor() {
    GenerationTargetClassDto dto =
        GenerationTargetClassDtoBuilder.createAnnotationType()
            .typeName("com.example", "Target")
            .build();
    dto.addConstructor(ConstructorDtoBuilder.create().build());
    return dto;
  }
}
