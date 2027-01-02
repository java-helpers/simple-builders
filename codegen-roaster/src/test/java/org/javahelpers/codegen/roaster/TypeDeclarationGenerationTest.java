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
import static org.javahelpers.codegen.testing.ProcessorAsserts.assertContaining;
import static org.javahelpers.codegen.testing.ProcessorAsserts.assertNormalizedEquals;
import static org.javahelpers.codegen.testing.ProcessorAsserts.assertNotContaining;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.testing.compile.Compilation;
import com.google.testing.compile.JavaFileObjects;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import javax.tools.JavaFileObject;
import org.javahelpers.codegen.CodeGenerationException;
import org.javahelpers.codegen.GenerationSettings;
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
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.method.MethodCodeDto;
import org.javahelpers.codegen.model.method.MethodCodeStaticMethodReference;
import org.javahelpers.codegen.model.type.EnumConstantDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameList;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.javahelpers.codegen.testing.CodegenTestUtils;
import org.javahelpers.codegen.testing.TestingGenerationEnvironment;
import org.javahelpers.codegen.validation.GenerationTargetValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class TypeDeclarationGenerationTest {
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

  /** A star static import of the reference owner makes the unqualified member reference legal. */
  @Test
  void bindsUniqueWildcardProviderUnqualified() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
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
                                    .codeArgumentStaticMethod("first.of", "alpha.FirstFactory.of")
                                    .codeArgumentStaticMethod(
                                        "second.of", "beta.SecondFactory.of")))
            .importStatement(StaticImport.starImport(TypeName.parse("alpha.FirstFactory")))
            .buildTarget();

    String generated = generate(target);

    assertContaining(generated, "import static alpha.FirstFactory.*;");
    assertContaining(generated, "import beta.SecondFactory;");
    assertContaining(generated, "Object first = of();");
    assertContaining(generated, "Object second = SecondFactory.of();");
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

  /**
   * Exact static imports win over star imports in Java precedence: the exact-import winner binds
   * the simple name even when star imports of both owners exist, the loser renders owner-qualified.
   */
  @Test
  void qualifiesAmbiguousWildcardProviders() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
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
                                    .codeArgumentStaticMethod("first.of", "alpha.FirstFactory.of")
                                    .codeArgumentStaticMethod(
                                        "second.of", "beta.SecondFactory.of")))
            .importStatement(StaticImport.starImport(TypeName.parse("alpha.FirstFactory")))
            .importStatement(StaticImport.starImport(TypeName.parse("beta.SecondFactory")))
            .buildTarget();

    String generated = generate(target);

    // the exact import of alpha's member survives as collision winner and legally disambiguates
    // the simple name even against both wildcard imports, because exact static imports win over
    // static-imports-on-demand in Java precedence
    assertContaining(generated, "Object first = of();");
    assertContaining(generated, "Object second = SecondFactory.of();");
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

  /** A field carries a marker annotation, rendered above the field declaration. */
  @Test
  void rendersFieldWithMarkerAnnotation() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .visibility(AccessModifier.PUBLIC)
                .field(
                    f -> f.fieldName("value").fieldType(String.class).annotation(Deprecated.class))
                .build());

    assertGeneratedSource(
        """
        package com.example;
        public class Dto {
          @Deprecated
          private String value;
        }
        """,
        classDef);
    assertCompiles(generate(classDef));
  }

  /** A field annotation with members renders the member values. */
  @Test
  void rendersFieldAnnotationWithMembers() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .visibility(AccessModifier.PUBLIC)
                .field(
                    f ->
                        f.fieldName("value")
                            .fieldType(String.class)
                            .annotation(
                                b ->
                                    b.annotationType("com.example", "Validate")
                                        .addMemberString("since", "2.0")
                                        .addMemberBoolean("required", true)))
                .build());

    String generated = generate(classDef);
    assertTrue(generated.contains("@Validate(since = \"2.0\", required = true)"), generated);
  }

  /** An annotation member holding another annotation renders nested. */
  @Test
  void rendersFieldAnnotationWithNestedAnnotation() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .visibility(AccessModifier.PUBLIC)
                .field(
                    f ->
                        f.fieldName("value")
                            .fieldType(String.class)
                            .annotation(
                                b ->
                                    b.annotationType("com.example", "Wrapper")
                                        .addMemberAnnotation(
                                            "value",
                                            n -> n.annotationType("com.example", "Inner"))))
                .build());

    String generated = generate(classDef);
    assertTrue(generated.contains("@Wrapper(@Inner)"), generated);
  }

  /** An interface constant carries annotations like class fields do. */
  @Test
  void rendersInterfaceConstantWithAnnotation() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            InterfaceDeclarationDtoBuilder.create()
                .name("Sample")
                .visibility(AccessModifier.PUBLIC)
                .constantField(
                    f ->
                        f.fieldName("COUNT")
                            .fieldType(TypeNamePrimitive.INT)
                            .isStatic()
                            .isFinal()
                            .literalInitializer("1")
                            .annotation(Deprecated.class))
                .build());

    String generated = generate(classDef);
    assertTrue(generated.contains("@Deprecated"), generated);
    assertTrue(generated.contains("int COUNT = 1;"), generated);
    assertCompilesAs("com.example.Sample", generated);
  }

  /** A record component carries annotations in the record header. */
  @Test
  void rendersRecordComponentWithAnnotation() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            RecordDeclarationDtoBuilder.create()
                .name("Point")
                .visibility(AccessModifier.PUBLIC)
                .component(
                    f ->
                        f.fieldName("x")
                            .fieldType(TypeNamePrimitive.INT)
                            .annotation(Deprecated.class))
                .build());

    String generated = generate(classDef);
    assertTrue(generated.contains("@Deprecated int x"), generated);
    assertCompilesAs("com.example.Point", generated);
  }

  /** The annotation type of a field annotation is import-collected and rendered by simple name. */
  @Test
  void collectsFieldAnnotationTypeImport() throws Exception {
    GenerationTargetDto classDef =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .visibility(AccessModifier.PUBLIC)
                .field(
                    f ->
                        f.fieldName("value")
                            .fieldType(String.class)
                            .annotation(b -> b.annotationType("com.other", "Tag")))
                .build());

    String generated = generate(classDef);
    assertTrue(generated.contains("import com.other.Tag;"), generated);
    assertTrue(generated.contains("@Tag"), generated);
  }

  @Test
  void autoImportsDisabledRendersUnimportedTypesAndStaticsFullyQualified() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("widget").fieldType(TypeName.parse("alpha.Widget")))
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("Object value = $factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .buildTarget();
    String generated = generate(target, false);

    // nothing is imported at all: every reference renders fully qualified like hand-written java
    assertNormalizedEquals(
        """
        package com.example;

        class Dto {
          private alpha.Widget widget;
          void use() {
            Object value = alpha.Factory.of();
          }
        }
        """,
        generated,
        "generated source must match the expected source");
    assertCompiles(
        generated,
        """
        package alpha;
        public class Widget {}
        """,
        """
        package alpha;
        public class Factory { public static Object of() { return null; } }
        """);
  }

  @Test
  void autoImportsDisabledKeepsSuperTypeAndInterfacesFullyQualified() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .superType("alpha", "Base")
            .interfaceType("beta", "Contract")
            .buildTarget();
    String generated = generate(target, false);

    // roaster's type-aware setters must not shorten the qualification: nothing imports Base or
    // Contract, so both have to stay fully qualified for the generated source to compile
    assertNormalizedEquals(
        """
        package com.example;

        class Dto extends alpha.Base implements beta.Contract {
        }
        """,
        generated,
        "generated source must match the expected source");
    assertCompiles(
        generated,
        """
        package alpha;
        public class Base {}
        """,
        """
        package beta;
        public interface Contract {}
        """);
  }

  @Test
  void autoImportsDisabledKeepsJavaLangAndSamePackageTypesSimple() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("name").fieldType(TypeName.parse("java.lang.String")))
            .field(f -> f.fieldName("sibling").fieldType(TypeName.parse("com.example.Sibling")))
            .field(f -> f.fieldName("widget").fieldType(TypeName.parse("alpha.Widget")))
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("Object value = $factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .buildTarget();
    target.addImport(new RegularImport(TypeName.parse("alpha.Widget")));
    target.addImport(new StaticImport(TypeName.parse("alpha.Factory"), "of"));
    String generated = generate(target, false);

    // java.lang and same-package types are referenceable without any import even in explicit mode;
    // the user-declared static import binds the member unqualified and must not confuse type
    // referenceability
    assertNormalizedEquals(
        """
        package com.example;

        import static alpha.Factory.of;
        import alpha.Widget;

        class Dto {
          private String name;
          private Sibling sibling;
          private Widget widget;
          void use() {
            Object value = of();
          }
        }
        """,
        generated,
        "generated source must match the expected source");
    assertCompiles(
        generated,
        """
        package com.example;
        public class Sibling {}
        """,
        """
        package alpha;
        public class Widget {}
        """,
        """
        package alpha;
        public class Factory { public static Object of() { return null; } }
        """);
  }

  @Test
  void autoImportsDisabledKeepsUserDeclaredImportsEffective() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("widget").fieldType(TypeName.parse("alpha.Widget")))
            .field(f -> f.fieldName("gadget").fieldType(TypeName.parse("beta.Gadget")))
            .buildTarget();
    target.addImport(new RegularImport(TypeName.parse("alpha.Widget")));
    target.addImport(RegularImport.starImport("beta"));
    String generated = generate(target, false);

    // user-declared imports survive and bind: alpha.Widget exact, beta star — both render simple
    assertNormalizedEquals(
        """
        package com.example;

        import alpha.Widget;
        import beta.*;

        class Dto {
          private Widget widget;
          private Gadget gadget;
        }
        """,
        generated,
        "generated source must match the expected source");
    assertCompiles(
        generated,
        """
        package alpha;
        public class Widget {}
        """,
        """
        package beta;
        public class Gadget {}
        """);
  }

  private static String generate(GenerationTargetDto classDef) throws Exception {
    return generate(classDef, true);
  }

  private static String generate(GenerationTargetDto classDef, boolean autoImports)
      throws Exception {
    TestingGenerationEnvironment env =
        autoImports
            ? TestingGenerationEnvironment.create()
            : TestingGenerationEnvironment.createWithSettings(new GenerationSettings(false));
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
        "generated " + classDef.getTypeName().getSimpleName() + " must match the expected source");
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

  @Test
  void nestedClassLiteralCompilesWithDirectNestedImport() throws Exception {
    var nested = new TypeNameNested(new TypeName("lib", "Outer"), "Value");
    var declaration =
        ClassDeclarationDtoBuilder.create()
            .name("Dto")
            .visibility(AccessModifier.PUBLIC)
            .annotation(a -> a.annotationType("lib", "Meta").addMemberClass("value", nested))
            .build();
    String source = generate(target("com.example", declaration));
    assertTrue(source.contains("@Meta(Value.class)"), source);
    assertCompiles(
        source,
        "package lib;\npublic class Outer { public static class Value {} }",
        "package lib;\npublic @interface Meta { Class<?> value(); }");
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void annotatedArrayInNestedOwnerCompiles(boolean arrayAnnotation) throws Exception {
    TypeName value = new TypeName("lib", "Value");
    var array = new TypeNameArray(value);
    (arrayAnnotation ? array : value)
        .addAnnotation(AnnotationDtoBuilder.create().annotationType("lib", "Mark").build());
    var owner = new TypeNameGeneric(new TypeName("lib", "Outer"), array);
    var declaration =
        ClassDeclarationDtoBuilder.create()
            .name("Dto")
            .visibility(AccessModifier.PUBLIC)
            .field(f -> f.fieldName("value").fieldType(new TypeNameNested(owner, "Inner")))
            .build();
    String source = generate(target("com.example", declaration));
    assertTrue(source.contains("[]") && source.contains("@Mark"), source);
    assertCompiles(
        source,
        "package lib;\npublic class Outer<T> { public class Inner {} }",
        "package lib;\npublic class Value {}",
        "package lib;\n@java.lang.annotation.Target(java.lang.annotation.ElementType.TYPE_USE) public @interface Mark {}");
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void staticReferencesWithParameterizedEnclosingOwnerCompile(boolean collision) throws Exception {
    TypeName owner =
        new TypeNameNested(
            new TypeNameGeneric(new TypeName("lib", "Outer"), TypeName.of(String.class)),
            "Factory");
    var code = new MethodCodeDto();
    code.setCodeFormat("$winner:T(); return $factory:T();");
    code.addStaticMethodArgument(
        new MethodCodeStaticMethodReference("winner", new TypeName("alpha", "OtherFactory"), "of"));
    code.addStaticMethodArgument(new MethodCodeStaticMethodReference("factory", owner, "of"));
    var builder =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .visibility(AccessModifier.PUBLIC)
            .method(m -> m.methodName("value").returnType(String.class).methodCodeDto(code));
    if (collision) {
      builder.field(f -> f.fieldName("other").fieldType(new TypeName("alpha", "Factory")));
    }
    String source = generate(builder.buildTarget());
    assertContaining(source, collision ? "return lib.Outer.Factory.of();" : "return Factory.of();");
    assertNotContaining(source, "Outer<String>.Factory.of", "Outer<java.lang.String>.Factory.of");
    assertCompiles(
        source,
        "package lib;\npublic class Outer<T> { public static class Factory { public static String of() { return \"ok\"; } } }",
        "package alpha;\npublic class OtherFactory { public static String of() { return \"other\"; } }",
        "package alpha;\npublic class Factory {}");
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

    // like a colliding type import, the first exact static import in sorted order survives and
    // keeps binding the simple member name; only the loser is dropped and renders owner-qualified
    assertContaining(
        generated,
        "import static alpha.FirstFactory.of;",
        "import beta.SecondFactory;",
        "Object first = of();",
        "Object second = SecondFactory.of();");
    assertNotContaining(
        generated, "import static beta.SecondFactory.of;", "import alpha.FirstFactory;");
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
  void importsAnnotationMemberValuesOnTypeArguments() throws Exception {
    assertAnnotationMemberImportsCompile(annotatedString());
  }

  @Test
  void importsAnnotationMemberValuesOnWildcardBounds() throws Exception {
    assertAnnotationMemberImportsCompile(TypeNameWildcard.extendsBound(annotatedString()));
  }

  @Test
  void preservesRegularStarScopesAndLetsAnExactTypeImportWin() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat(
                                    "Date date = new Date(0); List<String> list = new ArrayList<>(); Timestamp time = new Timestamp(0);")))
            .importStatement(RegularImport.starImport("java.util"))
            .importStatement(RegularImport.starImport("java.sql"))
            .importStatement(new RegularImport(java.util.Date.class))
            .buildTarget();
    String generated = generate(target);

    assertContaining(
        generated, "import java.util.*;", "import java.sql.*;", "import java.util.Date;");
    assertCompiles(generated);
  }

  @Test
  void leavesAmbiguousStarTemplateNamesForTheJavaCompiler() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(m -> m.methodName("use").methodCodeDto(c -> c.codeFormat("Date date = null;")))
            .importStatement(RegularImport.starImport("java.util"))
            .importStatement(RegularImport.starImport("java.sql"))
            .buildTarget();
    String generated = generate(target);

    assertContaining(generated, "import java.util.*;", "import java.sql.*;");
    Compilation compilation =
        CodegenTestUtils.createCompiler()
            .compile(JavaFileObjects.forSourceString("com.example.Dto", generated));
    assertThat(compilation).failed();
    assertThat(compilation).hadErrorContaining("reference to Date is ambiguous");
  }

  @Test
  void starCoveredTypeOccupiesSimpleNameAgainstCollidingType() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("first").fieldType(TypeName.parse("alpha.Value")))
            .field(f -> f.fieldName("second").fieldType(TypeName.parse("beta.Value")))
            .buildTarget();
    target.addImport(RegularImport.starImport("alpha"));
    String generated = generate(target);

    // the star-covered alpha.Value occupies the simple name and renders without an exact import;
    // beta.Value must neither be exact-imported (it would steal the binding) nor render simple
    assertContaining(
        generated, "import alpha.*;", "private Value first;", "private beta.Value second;");
    assertNotContaining(generated, "import alpha.Value;", "import beta.Value;");
    assertCompiles(
        generated,
        """
        package alpha;
        public class Value {}
        """,
        """
        package beta;
        public class Value {}
        """);
  }

  @Test
  void declaredMethodHidesStaticImportAndRendersOwnerQualified() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(
                m ->
                    m.methodName("of")
                        .returnType(TypeName.of(String.class))
                        .methodCodeDto(c -> c.codeFormat("return \"x\";")))
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("Object value = $factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .buildTarget();
    String generated = generate(target);

    // the declared method 'of' hides the static-imported member at the root scope in every scope,
    // so the ineffective exact import is dropped and the reference renders owner-qualified
    assertNormalizedEquals(
        """
        package com.example;

        import alpha.Factory;

        class Dto {
          String of() {
            return "x";
          }
          void use() {
            Object value = Factory.of();
          }
        }
        """,
        generated,
        "generated source must match the expected source");
    assertCompiles(
        generated,
        """
        package alpha;
        public class Factory { public static Object of() { return null; } }
        """);
  }

  @Test
  void nestedDeclaredMethodHidesStaticImportOnlyInsideNestedScope() throws Exception {
    org.javahelpers.codegen.model.declaration.ClassDeclarationDto nested =
        ClassDeclarationDtoBuilder.create()
            .name("Nested")
            .method(
                m ->
                    m.methodName("of")
                        .returnType(TypeName.of(String.class))
                        .methodCodeDto(c -> c.codeFormat("return \"x\";")))
            .method(
                m ->
                    m.methodName("inner")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("Object value = $factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .build();
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .nestedType(nested)
            .method(
                m ->
                    m.methodName("outer")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("Object value = $factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .buildTarget();
    String generated = generate(target);

    // the exact static import stays for the outer scope: outer() renders unqualified while the
    // usage inside the hidden nested scope renders owner-qualified
    assertNormalizedEquals(
        """
        package com.example;

        import static alpha.Factory.of;

        import alpha.Factory;

        class Dto {
          void outer() {
            Object value = of();
          }

          class Nested {
            public String of() {
              return "x";
            }
            public void inner() {
              Object value = Factory.of();
            }
          }
        }
        """,
        generated,
        "generated source must match the expected source");
    assertCompiles(
        generated,
        """
        package alpha;
        public class Factory { public static Object of() { return null; } }
        """);
  }

  @Test
  void nestedTypeNamedLikeStaticImportOwnerHidesMemberInsideItsScope() throws Exception {
    // mirrors hand-written code where a nested type declares a member with the same simple name as
    // a static-imported one: usages inside the nested scope must qualify, usages outside bind the
    // import
    org.javahelpers.codegen.model.declaration.ClassDeclarationDto nested =
        ClassDeclarationDtoBuilder.create()
            .name("Strings")
            .method(
                m ->
                    m.methodName("format")
                        .returnType(TypeName.of(String.class))
                        .parameter(TypeName.of(String.class), "format")
                        .parameter(TypeName.of(String.class), "argument")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("return $jdk.format:T($format:L, $argument:L);")
                                    .codeArgumentStaticMethod("jdk.format", "beta.Util.format")
                                    .codeArgument("format", "format")
                                    .codeArgument("argument", "argument")))
            .build();
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(
                m ->
                    m.methodName("format")
                        .returnType(TypeName.of(String.class))
                        .parameter(TypeName.of(String.class), "format")
                        .parameter(TypeName.of(String.class), "argument")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("return $commons.format:T($format:L, $argument:L);")
                                    .codeArgumentStaticMethod(
                                        "commons.format", "alpha.Strings.format")
                                    .codeArgument("format", "format")
                                    .codeArgument("argument", "argument")))
            .nestedType(nested)
            .buildTarget();
    String generated = generate(target);

    // the root method cannot use the member unqualified: its own declaration hides the static
    // import in every scope, and the nested type Strings shadows the owner type alpha.Strings, so
    // the only correct rendering there is the fully qualified reference; the usage inside the
    // nested scope renders owner-qualified because beta.Util is uncontested
    assertNormalizedEquals(
        """
        package com.example;

        import beta.Util;

        class Dto {
          String format(String format, String argument) {
            return alpha.Strings.format(format, argument);
          }

          class Strings {
            public String format(String format, String argument) {
              return Util.format(format, argument);
            }
          }
        }
        """,
        generated,
        "generated source must match the expected source");
    assertCompiles(
        generated,
        """
        package alpha;
        public class Strings {
          public static String format(String format, String argument) { return format; }
        }
        """,
        """
        package beta;
        public class Util {
          public static String format(String format, String argument) { return format; }
        }
        """);
  }

  @Test
  void collidingFallbackOwnersRequireFullyQualifiedReferencesWithoutImports() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$first:T(); $second:T(); $third:T();")
                                    .codeArgumentStaticMethod("first", "alpha.Source.of")
                                    .codeArgumentStaticMethod("second", "beta.Factory.of")
                                    .codeArgumentStaticMethod("third", "gamma.Factory.of")))
            .buildTarget();
    String generated = generate(target);

    assertContaining(generated, "beta.Factory.of();", "gamma.Factory.of();");
    assertNotContaining(generated, "import beta.Factory;", "import gamma.Factory;");
    assertCompiles(
        generated,
        """
        package alpha;
        public class Source { public static void of() {} }
        """,
        """
        package beta;
        public class Factory { public static void of() {} }
        """,
        """
        package gamma;
        public class Factory { public static void of() {} }
        """);
  }

  @Test
  void qualifiesStaticFallbackTypesWhenOwnerTypesCollide() throws Exception {
    GenerationTargetDto target =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("Dto")
                .field(f -> f.fieldName("text").fieldType(TypeName.parse("alpha.Text")))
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

    // the surviving exact static import binds the simple member name for the first owner; the
    // losing owner collides as a type with the first owner's type usage, so it cannot be imported
    // and renders fully qualified
    assertContaining(
        generated,
        "import static alpha.Text.of;",
        "import alpha.Text;",
        "Object first = of();",
        "Object second = beta.Text.of();");
    assertNotContaining(generated, "import beta.Text;");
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
  void declaredExactStringImportBeatsJavaLangAndCompiles() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("implicit").fieldType(String.class))
            .field(f -> f.fieldName("external").fieldType(new TypeName("z", "String")))
            .buildTarget();
    target.addImport(new RegularImport(new TypeName("z", "String")));
    String generated = generate(target);

    assertTrue(generated.contains("import z.String;"), generated);
    assertTrue(generated.contains("private java.lang.String implicit;"), generated);
    assertTrue(generated.contains("private String external;"), generated);
    assertCompiles(generated, "package z;\npublic class String {}");
  }

  @Test
  void samePackageStringBeatsJavaLangAndCompiles() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("local").fieldType(new TypeName("com.example", "String")))
            .field(f -> f.fieldName("implicit").fieldType(String.class))
            .buildTarget();
    String generated = generate(target);

    assertTrue(generated.contains("private String local;"), generated);
    assertTrue(generated.contains("private java.lang.String implicit;"), generated);
    assertFalse(generated.contains("import com.example.String;"), generated);
    assertFalse(generated.contains("import java.lang.String;"), generated);
    assertCompiles(generated, "package com.example;\npublic class String {}");
  }

  @Test
  void javaLangAndStarCoveredStringBothRenderQualifiedAndCompile() throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("implicit").fieldType(String.class))
            .field(f -> f.fieldName("external").fieldType(new TypeName("alpha", "String")))
            .field(f -> f.fieldName("other").fieldType(new TypeName("z", "String")))
            .constructor(
                c ->
                    c.parameter(
                            p ->
                                p.parameterName("first")
                                    .parameterTypeName(new TypeName("alpha", "String")))
                        .parameter(
                            p ->
                                p.parameterName("second")
                                    .parameterTypeName(TypeName.of(String.class))))
            .buildTarget();
    target.addImport(RegularImport.starImport("alpha"));
    String generated = generate(target);

    assertTrue(generated.contains("import alpha.*;"), generated);
    assertTrue(generated.contains("private java.lang.String implicit;"), generated);
    assertTrue(generated.contains("private alpha.String external;"), generated);
    assertTrue(generated.contains("private z.String other;"), generated);
    assertTrue(generated.contains("Dto(alpha.String first, java.lang.String second)"), generated);
    assertFalse(generated.contains("import z.String;"), generated);
    assertFalse(generated.contains("import alpha.String;"), generated);
    assertCompiles(
        generated, "package alpha;\npublic class String {}", "package z;\npublic class String {}");
  }

  private static TypeName annotatedString() {
    TypeName type = TypeName.of(String.class);
    type.addAnnotation(
        AnnotationDtoBuilder.create()
            .annotationType("sample", "Meta")
            .addMemberEnum("mode", RetentionPolicy.RUNTIME)
            .build());
    return type;
  }

  private static void assertAnnotationMemberImportsCompile(TypeName argument) throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("values").fieldType(TypeNameList.of(argument)))
            .buildTarget();
    String generated = generate(target);

    assertContaining(
        generated,
        "import java.lang.annotation.RetentionPolicy;",
        "@Meta(mode = RetentionPolicy.RUNTIME)");
    assertCompiles(
        generated,
        """
        package sample;
        @java.lang.annotation.Target(java.lang.annotation.ElementType.TYPE_USE)
        public @interface Meta {
          java.lang.annotation.RetentionPolicy mode();
        }
        """);
  }
}
