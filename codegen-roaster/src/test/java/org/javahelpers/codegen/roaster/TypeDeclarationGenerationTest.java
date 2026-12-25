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

package org.javahelpers.codegen.roaster;

import static com.google.testing.compile.CompilationSubject.assertThat;
import static org.javahelpers.codegen.testing.ProcessorAsserts.assertNormalizedEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.testing.compile.Compilation;
import com.google.testing.compile.JavaFileObjects;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import javax.tools.JavaFileObject;
import org.javahelpers.codegen.CodeGenerationException;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.AnnotationTypeDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.EnumDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.InterfaceDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.RecordDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.type.EnumConstantDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.javahelpers.codegen.testing.CodegenTestUtils;
import org.javahelpers.codegen.testing.TestingGenerationEnvironment;
import org.javahelpers.codegen.validation.GenerationTargetValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class TypeDeclarationGenerationTest {
  /** A nested method in scope hides the static import and the nested usage compiles qualified. */
  @Test
  void qualifiesStaticMethodHiddenInNestedType() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .nestedClass(
                    n ->
                        n.name("Nested")
                            .method(
                                m ->
                                    m.methodName("of")
                                        .returnType(TypeNamePrimitive.VOID)
                                        .code("return;"))
                            .field(
                                f ->
                                    f.fieldName("value")
                                        .fieldType(String.class)
                                        .literalInitializer(
                                            ValueExpression.staticMethod(
                                                TypeName.parse("alpha.Factory"), "of"))))
                .build());

    String generated = generate(target);

    // the exact import stays effective for outer scopes, but the initializer inside the nested
    // type renders owner-qualified because the declared method hides the unqualified member there
    assertTrue(generated.contains("import static alpha.Factory.of;"), generated);
    assertTrue(generated.contains("import alpha.Factory;"), generated);
    assertTrue(generated.contains("private String value = Factory.of();"), generated);
    assertFalse(generated.contains("private String value = of();"), generated);
    assertCompilesAs(
        "com.example.Dto",
        generated,
        """
        package alpha;
        public class Factory {
          public static String of() {
            return "x";
          }
        }
        """);
  }

  /** A method in an unrelated nested type does not suppress the top-level static import. */
  @Test
  void keepsStaticMethodOutsideNestedMethodScope() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .nestedClass(
                    n ->
                        n.name("Nested")
                            .method(
                                m ->
                                    m.methodName("of")
                                        .returnType(TypeNamePrimitive.VOID)
                                        .code("return;")))
                .field(
                    f ->
                        f.fieldName("value")
                            .fieldType(String.class)
                            .literalInitializer(
                                ValueExpression.staticMethod(
                                    TypeName.parse("alpha.Factory"), "of")))
                .build());

    String generated = generate(target);

    assertTrue(generated.contains("import static alpha.Factory.of;"), generated);
    assertTrue(generated.contains("private String value = of();"), generated);
    assertCompilesAs(
        "com.example.Dto",
        generated,
        """
        package alpha;
        public class Factory {
          public static String of() {
            return "x";
          }
        }
        """);
  }

  @ParameterizedTest
  @MethodSource("declarationCases")
  void rendersEachKindAtBothLevels(TypeDeclarationDto declaration, String expected, boolean nested)
      throws Exception {
    GenerationTargetDto target = target(declaration, nested);
    GenerationTargetValidator.validate(target);
    String source = generate(target);
    String body =
        nested
            ? """
        public class Host {
          %s
        }
        """
                .formatted(expected)
            : expected;
    assertNormalizedEquals(
        """
        package com.example;
        %s
        """
            .formatted(body),
        source,
        "same declaration renderer at either level");
    assertThat(
            CodegenTestUtils.createCompiler()
                .compile(
                    JavaFileObjects.forSourceString(
                        target.getTypeName().getFullQualifiedName(), source)))
        .succeeded();
  }

  @Test
  void qualifiesStaticMethodsWhenMemberNamesCollideAcrossOwners() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .method(
                    m ->
                        m.methodName("use")
                            .methodCodeDto(
                                c ->
                                    c.codeFormat(
                                            """
                                            Object first = $first.of:T();
                                            Object second = $second.of:T();
                                            """)
                                        .codeArgumentStaticMethod(
                                            "first.of", "alpha.FirstFactory.of")
                                        .codeArgumentStaticMethod(
                                            "second.of", "beta.SecondFactory.of")))
                .build());

    String generated = generate(target);

    assertFalse(generated.contains("import static alpha.FirstFactory.of;"), generated);
    assertFalse(generated.contains("import static beta.SecondFactory.of;"), generated);
    assertTrue(generated.contains("import alpha.FirstFactory;"), generated);
    assertTrue(generated.contains("import beta.SecondFactory;"), generated);
    assertTrue(generated.contains("Object first = FirstFactory.of();"), generated);
    assertTrue(generated.contains("Object second = SecondFactory.of();"), generated);
    assertCompilesAs(
        "com.example.Dto",
        generated,
        """
        package alpha;
        public class FirstFactory {
          public static Object of() {
            return new Object();
          }
        }
        """,
        """
        package beta;
        public class SecondFactory {
          public static Object of() {
            return new Object();
          }
        }
        """);
  }

  @Test
  void qualifiesStaticFallbackTypesWhenOwnerTypesCollide() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .method(
                    m ->
                        m.methodName("use")
                            .methodCodeDto(
                                c ->
                                    c.codeFormat(
                                            """
                                            Object first = $first.of:T();
                                            Object second = $second.of:T();
                                            """)
                                        .codeArgumentStaticMethod("first.of", "alpha.Text.of")
                                        .codeArgumentStaticMethod("second.of", "beta.Text.of")))
                .build());

    String generated = generate(target);

    assertFalse(generated.contains("import alpha.Text;"), generated);
    assertFalse(generated.contains("import beta.Text;"), generated);
    assertTrue(generated.contains("Object first = alpha.Text.of();"), generated);
    assertTrue(generated.contains("Object second = beta.Text.of();"), generated);
    assertCompilesAs(
        "com.example.Dto",
        generated,
        """
        package alpha;
        public class Text {
          public static Object of() {
            return new Object();
          }
        }
        """,
        """
        package beta;
        public class Text {
          public static Object of() {
            return new Object();
          }
        }
        """);
  }

  @Test
  void qualifiesStaticMethodCollidingWithDeclaredMethod() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .method(m -> m.methodName("of"))
                .method(
                    m ->
                        m.methodName("use")
                            .methodCodeDto(
                                c ->
                                    c.codeFormat("Object value = $factory.of:T();")
                                        .codeArgumentStaticMethod(
                                            "factory.of", "alpha.Factory.of")))
                .build());

    String generated = generate(target);

    assertFalse(generated.contains("import static alpha.Factory.of;"), generated);
    assertTrue(generated.contains("import alpha.Factory;"), generated);
    assertTrue(generated.contains("Object value = Factory.of();"), generated);
    assertCompilesAs(
        "com.example.Dto",
        generated,
        """
        package alpha;
        public class Factory {
          public static Object of() {
            return new Object();
          }
        }
        """);
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void rejectsCompactRecordConstructorsExplicitly(boolean nested) throws Exception {
    GenerationTargetDto target =
        target(
            RecordDeclarationDtoBuilder.create()
                .name("Point")
                .visibility(AccessModifier.PUBLIC)
                .constructor(c -> c.code("x = Math.abs(x);"))
                .build(),
            nested);
    GenerationTargetValidator.validate(target);
    CodeGenerationException error =
        assertThrows(CodeGenerationException.class, () -> generate(target));
    assertEquals(
        "Roaster cannot generate compact constructors for record '%s'"
            .formatted(nested ? "com.example.Host.Point" : "com.example.Point"),
        error.getMessage());
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void rejectsRecordStaticFieldsExplicitly(boolean nested) throws Exception {
    GenerationTargetDto target =
        target(
            RecordDeclarationDtoBuilder.create()
                .name("Point")
                .visibility(AccessModifier.PUBLIC)
                .staticField(f -> f.fieldName("count").fieldType(TypeNamePrimitive.INT).isStatic())
                .build(),
            nested);
    GenerationTargetValidator.validate(target);
    CodeGenerationException error =
        assertThrows(CodeGenerationException.class, () -> generate(target));
    assertEquals(
        "Roaster cannot generate static fields for record '%s'"
            .formatted(nested ? "com.example.Host.Point" : "com.example.Point"),
        error.getMessage());
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void annotationConstantsAreRejectedAtBothLevels(boolean nested) throws Exception {
    GenerationTargetDto target =
        target(
            AnnotationTypeDeclarationDtoBuilder.create()
                .name("Marker")
                .visibility(AccessModifier.PUBLIC)
                .constantField(
                    f ->
                        f.fieldName("COUNT")
                            .fieldType(TypeNamePrimitive.INT)
                            .isStatic()
                            .isFinal()
                            .literalInitializer("1"))
                .build(),
            nested);
    GenerationTargetValidator.validate(target);
    CodeGenerationException error =
        assertThrows(CodeGenerationException.class, () -> generate(target));
    assertEquals(
        "Roaster cannot generate annotation constants for annotation type '%s'"
            .formatted(nested ? "com.example.Host.Marker" : "com.example.Marker"),
        error.getMessage());
  }

  @Test
  void rejectsNestedAnnotationConstantsInsteadOfDroppingThem() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Host")
                .nestedAnnotationType(
                    n ->
                        n.name("Marker")
                            .visibility(AccessModifier.PUBLIC)
                            .constantField(
                                f ->
                                    f.fieldName("VALUE")
                                        .fieldType(String.class)
                                        .isStatic()
                                        .isFinal()
                                        .literalInitializer(
                                            """
                                        "value"
                                        """
                                                .strip())))
                .build());
    GenerationTargetValidator.validate(target);

    CodeGenerationException error =
        assertThrows(CodeGenerationException.class, () -> generate(target));

    assertEquals(
        """
        Roaster cannot generate annotation constants for annotation type 'com.example.Host.Marker'""",
        error.getMessage());
  }

  @Test
  void rendersNestedEnumWithConstants() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .nestedEnum(
                    n ->
                        n.name("Mode")
                            .visibility(AccessModifier.PUBLIC)
                            .constant(enumConstant("FAST"))
                            .constant(enumConstant("SLOW")))
                .build());

    assertGeneratedSource(
        """
        package com.example;
        class Dto {
          public enum Mode {
            FAST, SLOW
          }
        }
        """,
        classDef);
  }

  @Test
  void rendersNestedRecordWithComponents() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .nestedRecord(
                    n ->
                        n.name("Point")
                            .visibility(AccessModifier.PUBLIC)
                            .component(f -> f.fieldName("x").fieldType(TypeNamePrimitive.INT))
                            .component(f -> f.fieldName("y").fieldType(TypeNamePrimitive.INT)))
                .build());

    assertGeneratedSource(
        """
        package com.example;
        class Dto {
          public record Point(int x, int y) {
          }
        }
        """,
        classDef);
  }

  /** Record constructors render with exactly the parameters supplied by the model. */
  @Test
  void rendersRecordConstructorAsDeclared() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .nestedRecord(
                    n ->
                        n.name("Point")
                            .visibility(AccessModifier.PUBLIC)
                            .component(f -> f.fieldName("x").fieldType(TypeNamePrimitive.INT))
                            .constructor(
                                c ->
                                    c.visibility(AccessModifier.PUBLIC)
                                        .parameter(
                                            p ->
                                                p.parameterName("x")
                                                    .parameterTypeName(TypeNamePrimitive.INT))
                                        .code(
                                            """
                                        if (x < 0) {
                                          throw new IllegalArgumentException();
                                        }
                                        this.x = x;""")))
                .build());

    assertGeneratedSource(
        """
        package com.example;
        class Dto {
          public record Point(int x) {
            public Point(int x) {
              if (x < 0) {
                throw new IllegalArgumentException();
              }
              this.x = x;
            }
          }
        }
        """,
        classDef);
    assertCompiles(generate(classDef));
  }

  @Test
  void rendersNestedAnnotationType() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .nestedAnnotationType(
                    n ->
                        n.name("Marker")
                            .visibility(AccessModifier.PUBLIC)
                            .method(m -> m.methodName("value").returnType(String.class)))
                .build());

    assertGeneratedSource(
        """
        package com.example;
        class Dto {
          public @interface Marker {
            String value();
          }
        }
        """,
        classDef);
  }

  /** Element Javadoc and annotations are rendered on the annotation element. */
  @Test
  void annotationElementsPreserveJavadocAndAnnotations() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .nestedAnnotationType(
                    n ->
                        n.name("Marker")
                            .visibility(AccessModifier.PUBLIC)
                            .method(
                                m ->
                                    m.methodName("value")
                                        .returnType(String.class)
                                        .javadoc(
                                            j ->
                                                j.description(
                                                    "the marker value, see the owning annotation"))
                                        .annotation(
                                            AnnotationDtoBuilder.create()
                                                .annotationType(TypeName.of(Deprecated.class))
                                                .build())))
                .build());

    assertGeneratedSource(
        """
        package com.example;
        class Dto {
          public @interface Marker {
            /**
             * the marker value, see the owning annotation
             */
            @Deprecated
            String value();
          }
        }
        """,
        classDef);
    assertCompiles(generate(classDef));
  }

  /** A constructor declared without parameters is not silently rewritten to the canonical form. */
  @Test
  void rejectsParameterlessRecordConstructorAsCompactForm() {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .nestedRecord(
                    n ->
                        n.name("Point")
                            .visibility(AccessModifier.PUBLIC)
                            .component(f -> f.fieldName("x").fieldType(TypeNamePrimitive.INT))
                            .component(f -> f.fieldName("y").fieldType(TypeNamePrimitive.INT))
                            .constructor(
                                c ->
                                    c.code(
                                        """
                                    int sum = x + y;
                                    """)))
                .build());

    // a parameterless constructor on a record is the compact constructor (records cannot declare
    // a no-arg constructor); Roaster cannot render the compact form and must reject explicitly
    CodeGenerationException error =
        assertThrows(CodeGenerationException.class, () -> generate(classDef));
    assertEquals(
        "Roaster cannot generate compact constructors for record 'com.example.Dto.Point'",
        error.getMessage());
  }

  @Test
  void rendersNestedEnumConstantsWithConstructorArguments() throws Exception {
    GenerationTargetDto classDef = speedEnumDefinition();

    assertGeneratedSource(
        """
        package com.example;
        class Dto {
          public enum Speed {
            FAST(100), SLOW(10);

            private int velocity;

            Speed(int velocity) {
              this.velocity = velocity;
            }
          }
        }
        """,
        classDef);
  }

  @Test
  void rendersEnumConstantTypedArgumentsWithImports() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .nestedEnum(
                    n ->
                        n.name("Mode")
                            .visibility(AccessModifier.PUBLIC)
                            .constant(
                                enumConstant(
                                    "FAST",
                                    new ValueExpression(
                                        "RetentionPolicy.RUNTIME",
                                        TypeName.of(java.lang.annotation.RetentionPolicy.class),
                                        ValueExpression.Kind.ENUM_CONSTANT))))
                .build());

    assertGeneratedSource(
        """
        package com.example;
        import java.lang.annotation.RetentionPolicy;
        class Dto {
          public enum Mode {
            FAST(RetentionPolicy.RUNTIME)
          }
        }
        """,
        classDef);
  }

  /**
   * Generic records compile as generic types while their Javadoc and literal body are preserved.
   */
  @Test
  void genericNestedRecordPreservesLiteralAndJavadocText() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .visibility(AccessModifier.PUBLIC)
                .nestedRecord(
                    n ->
                        n.name("Box")
                            .visibility(AccessModifier.PUBLIC)
                            .genericParameter(g -> g.name("T"))
                            .component(
                                f -> f.fieldName("value").fieldType(new TypeNameVariable("T")))
                            .javadoc(j -> j.description("A record Box holds a value."))
                            .method(
                                m ->
                                    m.methodName("label")
                                        .returnType(String.class)
                                        .code(
                                            """
                                        return "record Box";
                                        """)))
                .build());

    GenerationTargetValidator.validate(classDef);
    assertGeneratedSource(
        """
        package com.example;
        public class Dto {
          /**
           * A record Box holds a value.
           */
          public record Box<T>(T value) {
            public String label() {
              return "record Box";
            }
          }
        }
        """,
        classDef);
    assertCompiles(
        generate(classDef),
        """
        package consumer;
        import com.example.Dto;
        public class Usage {
          public static String label() {
            return new Dto.Box<>("value").label();
          }
        }
        """);
  }

  /** A record with several type parameters renders all of them in the generic header. */
  @Test
  void multiParameterGenericRecordRendersAllTypeParameters() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .visibility(AccessModifier.PUBLIC)
                .nestedRecord(
                    n ->
                        n.name("Pair")
                            .visibility(AccessModifier.PUBLIC)
                            .genericParameter(g -> g.name("T"))
                            .genericParameter(g -> g.name("R"))
                            .component(
                                f -> f.fieldName("first").fieldType(new TypeNameVariable("T")))
                            .component(
                                f -> f.fieldName("second").fieldType(new TypeNameVariable("R"))))
                .build());

    assertGeneratedSource(
        """
        package com.example;
        public class Dto {
          public record Pair<T, R>(T first, R second) {
          }
        }
        """,
        target);
    assertCompiles(generate(target));
  }

  /** A top-level class without a package renders in the default package: no package statement. */
  @Test
  void defaultPackageClassRendersWithoutPackageStatement() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .name("Dto")
            .visibility(AccessModifier.PUBLIC)
            .field(f -> f.fieldName("value").fieldType(String.class))
            .buildTarget();

    assertGeneratedSource(
        """
        public class Dto {
          private String value;
        }
        """,
        target);
  }

  /** A top-level record without a package renders in the default package as well. */
  @Test
  void defaultPackageRecordRendersWithoutPackageStatement() throws Exception {
    GenerationTargetDto target =
        RecordDeclarationDtoBuilder.create()
            .name("Point")
            .visibility(AccessModifier.PUBLIC)
            .component(f -> f.fieldName("x").fieldType(TypeNamePrimitive.INT))
            .buildTarget();

    assertGeneratedSource(
        """
        public record Point(int x) {
        }
        """,
        target);
  }

  /** AccessModifier.DEFAULT renders as package-private: no visibility keyword in the output. */
  @Test
  void defaultAccessModifierRendersPackagePrivate() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .visibility(AccessModifier.DEFAULT)
                .field(
                    f ->
                        f.fieldName("value")
                            .fieldType(String.class)
                            .visibility(AccessModifier.DEFAULT))
                .method(
                    m ->
                        m.methodName("value")
                            .returnType(String.class)
                            .modifier(AccessModifier.DEFAULT)
                            .code("return value;"))
                .build());

    assertGeneratedSource(
        """
        package com.example;
        class Dto {
          String value;
          String value() {
            return value;
          }
        }
        """,
        target);
  }

  /** Type-variable bounds of sibling records do not leak into one another. */
  @Test
  void genericRecordBoundsAreScopedToTheirDeclaration() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .visibility(AccessModifier.PUBLIC)
                .nestedRecord(
                    n ->
                        n.name("Box")
                            .visibility(AccessModifier.PUBLIC)
                            .genericParameter(g -> g.name("T").upperBound(Number.class))
                            .component(
                                f -> f.fieldName("value").fieldType(new TypeNameVariable("T"))))
                .nestedRecord(
                    n ->
                        n.name("Boxed")
                            .visibility(AccessModifier.PUBLIC)
                            .genericParameter(g -> g.name("T").upperBound(CharSequence.class))
                            .component(
                                f -> f.fieldName("value").fieldType(new TypeNameVariable("T"))))
                .build());

    GenerationTargetValidator.validate(target);
    assertGeneratedSource(
        """
        package com.example;
        public class Dto {
          public record Box<T extends Number>(T value) {
          }
          public record Boxed<T extends CharSequence>(T value) {
          }
        }
        """,
        target);
    assertCompiles(
        generate(target),
        """
        package consumer;
        import com.example.Dto;
        public class Usage {
          Dto.Box<Integer> number = new Dto.Box<>(1);
          Dto.Boxed<String> text = new Dto.Boxed<>("value");
        }
        """);
  }

  /** A consumer can use every supported annotation element type in an annotation instance. */
  @Test
  void nestedAnnotationCanAnnotateAConsumer() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .visibility(AccessModifier.PUBLIC)
                .nestedAnnotationType(
                    n ->
                        n.name("Marker")
                            .visibility(AccessModifier.PUBLIC)
                            .annotation(
                                AnnotationDtoBuilder.create()
                                    .annotationType(java.lang.annotation.Retention.class)
                                    .addMemberEnum(
                                        "value", java.lang.annotation.RetentionPolicy.RUNTIME)
                                    .build())
                            .javadoc(j -> j.description("A usable marker."))
                            .method(
                                m ->
                                    m.methodName("value")
                                        .returnType(String.class)
                                        .annotation(Deprecated.class)
                                        .javadoc(j -> j.description("Marker text.")))
                            .method(m -> m.methodName("count").returnType(TypeNamePrimitive.INT))
                            .method(m -> m.methodName("type").returnType(Class.class))
                            .method(
                                m ->
                                    m.methodName("policy")
                                        .returnType(java.lang.annotation.RetentionPolicy.class))
                            .method(
                                m ->
                                    m.methodName("names")
                                        .returnType(new TypeNameArray(TypeName.of(String.class)))))
                .build());

    GenerationTargetValidator.validate(target);
    assertGeneratedSource(
        """
        package com.example;
        import java.lang.annotation.Retention;
        import java.lang.annotation.RetentionPolicy;
        public class Dto {
          /**
           * A usable marker.
           */
          @Retention(RetentionPolicy.RUNTIME)
          public @interface Marker {
            /**
             * Marker text.
             */
            @Deprecated
            String value();

            int count();

            Class type();

            RetentionPolicy policy();

            String[] names();
          }
        }
        """,
        target);
    assertCompiles(
        generate(target),
        """
        package consumer;
        import com.example.Dto;
        import java.lang.annotation.RetentionPolicy;
        @Dto.Marker(value = "kept", count = 2, type = String.class,
            policy = RetentionPolicy.CLASS, names = {"one", "two"})
        public class Usage {}
        """);
  }

  @Test
  void generatedEnumCompiles() throws Exception {
    assertCompiles(generate(speedEnumDefinition()));
  }

  @Test
  void generatedRecordCompiles() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .nestedRecord(
                    n ->
                        n.name("Point")
                            .visibility(AccessModifier.PUBLIC)
                            .component(f -> f.fieldName("x").fieldType(TypeNamePrimitive.INT)))
                .build());

    assertCompiles(generate(classDef));
  }

  @Test
  void rendersFinalMethodInNestedClass() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Host")
                .visibility(AccessModifier.PUBLIC)
                .nestedClass(
                    n ->
                        n.name("Holder")
                            .visibility(AccessModifier.PUBLIC)
                            .method(
                                m ->
                                    m.methodName("run")
                                        .modifier(AccessModifier.PUBLIC)
                                        .returnType(TypeNamePrimitive.VOID)
                                        .isFinal()
                                        .code("return;")))
                .build());

    String generated = generate(classDef);
    assertNormalizedEquals(
        """
        package com.example;
        public class Host {
          public class Holder {
            public final void run() {
              return;
            }
          }
        }
        """,
        generated,
        "generated nested class must retain the final method modifier");
    assertThat(
            CodegenTestUtils.createCompiler()
                .compile(JavaFileObjects.forSourceString("com.example.Host", generated)))
        .succeeded();
  }

  private static GenerationTargetDto target(TypeDeclarationDto declaration, boolean nested) {
    return target(
        "com.example",
        nested
            ? ClassDeclarationDtoBuilder.create()
                .name("Host")
                .visibility(AccessModifier.PUBLIC)
                .nestedType(declaration)
                .build()
            : declaration);
  }

  private static Stream<Arguments> declarationCases() {
    List<Arguments> cases = new ArrayList<>();
    for (boolean nested : List.of(false, true)) {
      cases.add(
          Arguments.of(
              ClassDeclarationDtoBuilder.create()
                  .name("Sample")
                  .visibility(AccessModifier.PUBLIC)
                  .isFinal()
                  .genericParameterWithUpperBounds("T")
                  .field(f -> f.fieldName("value").fieldType(new TypeNameVariable("T")))
                  .method(
                      m ->
                          m.methodName("get")
                              .modifier(AccessModifier.PUBLIC)
                              .returnType(new TypeNameVariable("T"))
                              .code("return value;"))
                  .build(),
              """
          public final class Sample<T> {
            private T value;
            public T get() {
              return value;
            }
          }
          """,
              nested));
      cases.add(
          Arguments.of(
              InterfaceDeclarationDtoBuilder.create()
                  .extendedInterface(new InterfaceName("java.lang", "AutoCloseable"))
                  .name("Sample")
                  .visibility(AccessModifier.PUBLIC)
                  .genericParameterWithUpperBounds("T")
                  .constantField(
                      f ->
                          f.fieldName("COUNT")
                              .fieldType(TypeNamePrimitive.INT)
                              .isStatic()
                              .isFinal()
                              .literalInitializer("1"))
                  .method(m -> m.methodName("get").returnType(new TypeNameVariable("T")))
                  .build(),
              """
          public interface Sample<T> extends AutoCloseable {
            int COUNT = 1;
            public abstract T get();
          }
          """,
              nested));
      cases.add(
          Arguments.of(
              EnumDeclarationDtoBuilder.create()
                  .name("Sample")
                  .visibility(AccessModifier.PUBLIC)
                  .constant("ONE")
                  .constant("TWO")
                  .build(),
              """
          public enum Sample {
            ONE, TWO
          }
          """,
              nested));
      cases.add(
          Arguments.of(
              RecordDeclarationDtoBuilder.create()
                  .name("Sample")
                  .visibility(AccessModifier.PUBLIC)
                  .genericParameterWithUpperBounds("T")
                  .component(f -> f.fieldName("value").fieldType(new TypeNameVariable("T")))
                  .method(
                      m ->
                          m.methodName("label")
                              .returnType(String.class)
                              .code(
                                  """
                  return "record Sample";
                  """))
                  .build(),
              """
          public record Sample<T>(T value) {
            public String label() {
              return "record Sample";
            }
          }
          """,
              nested));
      cases.add(
          Arguments.of(
              AnnotationTypeDeclarationDtoBuilder.create()
                  .name("Sample")
                  .visibility(AccessModifier.PUBLIC)
                  .element(
                      m ->
                          m.methodName("value")
                              .returnType(String.class)
                              .defaultValue(
                                  """
                  "kept"
                  """
                                      .strip()))
                  .nestedClass(c -> c.name("Helper").visibility(AccessModifier.PUBLIC))
                  .build(),
              """
          public @interface Sample {
            String value() default "kept";
            public class Helper {
            }
          }
          """,
              nested));
      cases.add(
          Arguments.of(
              ClassDeclarationDtoBuilder.create()
                  .name("Sample")
                  .visibility(AccessModifier.PUBLIC)
                  .build(),
              """
          public class Sample {
          }
          """,
              nested));
      cases.add(
          Arguments.of(
              InterfaceDeclarationDtoBuilder.create()
                  .name("Sample")
                  .visibility(AccessModifier.PUBLIC)
                  .build(),
              """
          public interface Sample {
          }
          """,
              nested));
      cases.add(
          Arguments.of(
              EnumDeclarationDtoBuilder.create()
                  .name("Sample")
                  .visibility(AccessModifier.PUBLIC)
                  .build(),
              """
          public enum Sample {
          }
          """,
              nested));
      cases.add(
          Arguments.of(
              RecordDeclarationDtoBuilder.create()
                  .name("Sample")
                  .visibility(AccessModifier.PUBLIC)
                  .build(),
              """
          public record Sample() {
          }
          """,
              nested));
      cases.add(
          Arguments.of(
              AnnotationTypeDeclarationDtoBuilder.create()
                  .name("Sample")
                  .visibility(AccessModifier.PUBLIC)
                  .build(),
              """
          public @interface Sample {
          }
          """,
              nested));
    }
    return cases.stream();
  }

  @Test
  void rendersStringKindInitializerQuotedAndEscaped() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .visibility(AccessModifier.PUBLIC)
                .field(
                    f ->
                        f.fieldName("label")
                            .fieldType(String.class)
                            .literalInitializer(ValueExpression.string("hello world")))
                .build());

    String generated = generate(classDef);
    assertTrue(generated.contains("= \"hello world\""), generated);
    assertCompiles(generated);
  }

  /** Host lookup proves only one wildcard owner exposes the member: it binds unqualified. */
  @Test
  void bindsUniqueWildcardProviderUnqualified() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .method(
                    m ->
                        m.methodName("use")
                            .methodCodeDto(
                                c ->
                                    c.codeFormat(
                                            """
                                            Object first = $first.of:T();
                                            Object second = $second.of:T();
                                            """)
                                        .codeArgumentStaticMethod(
                                            "first.of", "alpha.FirstFactory.of")
                                        .codeArgumentStaticMethod(
                                            "second.of", "beta.SecondFactory.of")
                                        .codeBlockImport(
                                            new StaticImport(
                                                TypeName.parse("alpha.FirstFactory"), "*"))))
                .build());

    String generated =
        generate(target, (owner, usagePackage) -> java.util.Optional.of(java.util.Set.of("of")));

    assertTrue(generated.contains("import static alpha.FirstFactory.*;"), generated);
    assertTrue(generated.contains("import beta.SecondFactory;"), generated);
    assertTrue(generated.contains("Object first = of();"), generated);
    assertTrue(generated.contains("Object second = SecondFactory.of();"), generated);
    assertCompilesAs(
        "com.example.Dto",
        generated,
        """
        package alpha;
        public class FirstFactory {
          public static Object of() {
            return new Object();
          }
        }
        """,
        """
        package beta;
        public class SecondFactory {
          public static Object of() {
            return new Object();
          }
        }
        """);
  }

  /** A type covered by type-import-on-demand renders simple without its exact import. */
  @Test
  void elidesExactTypeImportCoveredByTypeImportOnDemand() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .method(
                    m ->
                        m.methodName("use")
                            .methodCodeDto(
                                c ->
                                    c.codeFormat("Object type = $type:T.class;")
                                        .codeArgument("type", TypeName.parse("alpha.Foo"))
                                        .codeBlockImport(
                                            new org.javahelpers.codegen.model.imports
                                                .TypeImportOnDemand("alpha"))))
                .build());

    String generated = generate(target);

    assertTrue(generated.contains("import alpha.*;"), generated);
    assertFalse(generated.contains("import alpha.Foo;"), generated);
    assertTrue(generated.contains("Object type = Foo.class;"), generated);
    assertCompilesAs(
        "com.example.Dto",
        generated,
        """
        package alpha;
        public class Foo {
        }
        """);
  }

  /** Host lookup exposes the member on both wildcard owners: both render owner-qualified. */
  @Test
  void qualifiesAmbiguousWildcardProviders() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .method(
                    m ->
                        m.methodName("use")
                            .methodCodeDto(
                                c ->
                                    c.codeFormat(
                                            """
                                            Object first = $first.of:T();
                                            Object second = $second.of:T();
                                            """)
                                        .codeArgumentStaticMethod(
                                            "first.of", "alpha.FirstFactory.of")
                                        .codeArgumentStaticMethod(
                                            "second.of", "beta.SecondFactory.of")
                                        .codeBlockImport(
                                            new StaticImport(
                                                TypeName.parse("alpha.FirstFactory"), "*"))
                                        .codeBlockImport(
                                            new StaticImport(
                                                TypeName.parse("beta.SecondFactory"), "*"))))
                .build());

    String generated =
        generate(target, (owner, usagePackage) -> java.util.Optional.of(java.util.Set.of("of")));

    assertTrue(generated.contains("Object first = FirstFactory.of();"), generated);
    assertTrue(generated.contains("Object second = SecondFactory.of();"), generated);
    assertCompilesAs(
        "com.example.Dto",
        generated,
        """
        package alpha;
        public class FirstFactory {
          public static Object of() {
            return new Object();
          }
        }
        """,
        """
        package beta;
        public class SecondFactory {
          public static Object of() {
            return new Object();
          }
        }
        """);
  }

  @Test
  void rendersTopLevelEnumConstantBodyAsTextBlock() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            EnumDeclarationDtoBuilder.create()
                .name("Speed")
                .visibility(AccessModifier.PUBLIC)
                .constant(
                    c ->
                        c.name("FAST")
                            .argument("100")
                            .field(f -> f.fieldName("cache").fieldType(TypeNamePrimitive.INT))
                            .method(
                                m ->
                                    m.methodName("speed")
                                        .modifier(AccessModifier.PUBLIC)
                                        .returnType(TypeNamePrimitive.INT)
                                        .code("return 100;")))
                .constant(c -> c.name("SLOW").argument("10"))
                .constructor(
                    cn ->
                        cn.visibility(AccessModifier.PRIVATE)
                            .parameter(
                                p ->
                                    p.parameterName("velocity")
                                        .parameterTypeName(TypeNamePrimitive.INT)))
                .build());

    String generated = generate(classDef);
    assertNormalizedEquals(
        """
        package com.example;
        public enum Speed {
          FAST(100) {
            private int cache;
            public int speed() {
              return 100;
            }
          },
          SLOW(10);

          private Speed(int velocity) {
          }
        }
        """,
        generated,
        "generated enum must match the expected source");
    assertCompilesAs("com.example.Speed", generated);
  }

  @Test
  void rendersDeeplyNestedTypesAtDepthThree() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .visibility(AccessModifier.PUBLIC)
                .nestedClass(
                    n ->
                        n.name("Middle")
                            .visibility(AccessModifier.PUBLIC)
                            .isStatic(true)
                            .nestedEnum(
                                e ->
                                    e.name("Inner")
                                        .visibility(AccessModifier.PUBLIC)
                                        .constant("ONE")
                                        .constant("TWO"))
                            .nestedRecord(
                                r ->
                                    r.name("Point")
                                        .visibility(AccessModifier.PUBLIC)
                                        .component(
                                            c ->
                                                c.fieldName("x").fieldType(TypeNamePrimitive.INT))))
                .build());

    String generated = generate(classDef);
    assertTrue(generated.contains("class Middle"), generated);
    assertTrue(generated.contains("enum Inner"), generated);
    assertTrue(generated.contains("record Point"), generated);
    assertCompiles(generated);
  }

  private static EnumConstantDto enumConstant(String name, Object... arguments) {
    EnumConstantDto constant = new EnumConstantDto();
    constant.setName(name);
    for (Object argument : arguments) {
      if (argument instanceof ValueExpression expression) {
        constant.addArgument(expression);
      } else {
        constant.addArgument((String) argument);
      }
    }
    return constant;
  }

  private static String generate(GenerationTargetDto classDef) throws Exception {
    return generate(classDef, org.javahelpers.codegen.ImportMemberLookup.unavailable());
  }

  private static String generate(
      GenerationTargetDto classDef, org.javahelpers.codegen.ImportMemberLookup lookup)
      throws Exception {
    TestingGenerationEnvironment env = TestingGenerationEnvironment.create();
    env.withImportMemberLookup(lookup);
    new RoasterCodeGenerator(
            env,
            new RoasterSourceFormatter(
                env.getLogger(), new RoasterOptions(RoasterFormattingMode.NONE, null)))
        .generateClass(classDef);
    return env.generatedSource();
  }

  /** Generates {@code classDef} and compares the complete emitted source with {@code expected}. */
  private static void assertGeneratedSource(String expected, GenerationTargetDto classDef)
      throws Exception {
    assertNormalizedEquals(
        expected,
        generate(classDef),
        "generated " + classDef.getTypeName().getClassName() + " must match the expected source");
  }

  /** Compiles generated source and optional consumers with the shared compile-testing support. */
  private static void assertCompiles(String source, String... consumers) {
    assertCompilesAs("com.example.Dto", source, consumers);
  }

  private static void assertCompilesAs(String typeName, String source, String... consumers) {
    List<JavaFileObject> files = new ArrayList<>();
    files.add(JavaFileObjects.forSourceString(typeName, source));
    for (String consumer : consumers) {
      files.add(CodegenTestUtils.forSource(consumer));
    }
    Compilation compilation = CodegenTestUtils.createCompiler().compile(files);
    assertThat(compilation).succeeded();
  }

  private static GenerationTargetDto speedEnumDefinition() {
    return target(
        "com.example",
        ClassDeclarationDtoBuilder.create()
            .name("Dto")
            .nestedEnum(
                n ->
                    n.name("Speed")
                        .visibility(AccessModifier.PUBLIC)
                        .constant(enumConstant("FAST", "100"))
                        .constant(enumConstant("SLOW", "10"))
                        .field(f -> f.fieldName("velocity").fieldType(TypeNamePrimitive.INT))
                        .constructor(
                            c ->
                                c.parameter(
                                        p ->
                                            p.parameterName("velocity")
                                                .parameterTypeName(TypeNamePrimitive.INT))
                                    .code(
                                        """
                                    this.velocity = velocity;
                                    """)))
            .build());
  }

  private static GenerationTargetDto target(String packageName, TypeDeclarationDto declaration) {
    GenerationTargetDto target = new GenerationTargetDto();
    target.setPackageName(packageName);
    target.setDeclaration(declaration);
    return target;
  }
}
