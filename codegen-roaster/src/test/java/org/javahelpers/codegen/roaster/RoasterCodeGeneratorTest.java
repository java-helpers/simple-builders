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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.testing.compile.Compilation;
import com.google.testing.compile.JavaFileObjects;
import java.lang.annotation.RetentionPolicy;
import java.util.List;
import java.util.function.Consumer;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.InterfaceDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.javadoc.JavadocTagDto;
import org.javahelpers.codegen.model.method.MethodCodeDto;
import org.javahelpers.codegen.model.method.MethodCodeDtoBuilder;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameList;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.javahelpers.codegen.testing.CodegenTestUtils;
import org.javahelpers.codegen.testing.TestingGenerationEnvironment;
import org.javahelpers.codegen.validation.GenerationTargetValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests for {@link RoasterCodeGenerator} driving {@link GenerationTargetDto}s directly — no
 * simple-builder types involved, the {@code GenerationEnvironment} comes from shared test support
 * ({@link TestingGenerationEnvironment}) and the emitted source is asserted as a whole text block.
 */
class RoasterCodeGeneratorTest {

  @Test
  void typeAndMethodArgumentRegistrationAddsStaticImportBeforeRendering() throws Exception {
    MethodCodeDto code = new MethodCodeDto();
    code.setCodeFormat("return $empty:T();");
    code.addArgument("empty", new TypeName("java.util", "Collections"), "emptyList");
    assertStaticMethodImportAndRendering(code);
  }

  @Test
  void qualifiedMethodArgumentRegistrationAddsStaticImportBeforeRendering() throws Exception {
    MethodCodeDto code = new MethodCodeDto();
    code.setCodeFormat("return $Collections.emptyList:T();");
    code.addStaticMethodArgument("Collections.emptyList", "java.util.Collections.emptyList");
    assertStaticMethodImportAndRendering(code);
  }

  @Test
  void builderStaticMethodArgumentRegistrationAddsStaticImportBeforeRendering() throws Exception {
    MethodCodeDto code =
        MethodCodeDtoBuilder.create()
            .codeFormat("return $Collections.emptyList:T();")
            .codeArgumentStaticMethod("Collections.emptyList", "java.util.Collections.emptyList")
            .build();
    assertStaticMethodImportAndRendering(code);
  }

  private void assertStaticMethodImportAndRendering(MethodCodeDto code) throws Exception {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("StaticMethodTarget")
            .method(
                method ->
                    method
                        .methodName("values")
                        .returnType(TypeNameList.of(TypeName.of(String.class)))
                        .methodCodeDto(code))
            .buildTarget();

    String source = generate(target).generatedSource();
    assertContaining(
        source, "import static java.util.Collections.emptyList;", "return emptyList();");
    assertFalse(source.contains("import java.util.Collections;"), source);
    Compilation compilation =
        CodegenTestUtils.createCompiler()
            .compile(JavaFileObjects.forSourceString("test.StaticMethodTarget", source));
    assertThat(compilation).succeededWithoutWarnings();
  }

  @ParameterizedTest
  @ValueSource(strings = {"java.lang", "a"})
  void skippedImportCannotWinClassLiteralCollision(String packageName) throws Exception {
    TypeName skipped = new TypeName(packageName, "String");
    TypeName imported = new TypeName("z", "String");
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("a")
            .name("Target")
            .annotation(a -> a.annotationType("meta", "Marker").addMemberClass("value", skipped))
            .field(f -> f.fieldName("local").fieldType(skipped))
            .field(f -> f.fieldName("external").fieldType(imported))
            .field(f -> f.fieldName("items").fieldType(TypeNameList.of(skipped)))
            .field(f -> f.fieldName("array").fieldType(new TypeNameArray(skipped)))
            .method(
                m ->
                    m.methodName("echo")
                        .returnType(skipped)
                        .parameter(skipped, "value")
                        .code("return value;"))
            .method(
                m ->
                    m.methodName("externalEcho")
                        .returnType(imported)
                        .parameter(imported, "value")
                        .code("return value;"))
            .method(
                m ->
                    m.methodName("echoList")
                        .returnType(TypeNameList.of(skipped))
                        .parameter(TypeNameList.of(skipped), "values")
                        .code("return values;"))
            .buildTarget();

    String source = generate(target).generatedSource();
    assertContaining(
        source,
        "import z.String;",
        "@Marker(" + packageName + ".String.class)",
        "private " + packageName + ".String local;",
        "private String external;",
        "private List<" + packageName + ".String> items;",
        "private " + packageName + ".String[] array;",
        packageName + ".String echo(" + packageName + ".String value)",
        "String externalEcho(z.String value)",
        "List<" + packageName + ".String> echoList(List<" + packageName + ".String> values)");
    Compilation compilation =
        CodegenTestUtils.createCompiler()
            .compile(
                JavaFileObjects.forSourceString("a.Target", source),
                JavaFileObjects.forSourceString(
                    "meta.Marker",
                    """
                    package meta;
                    public @interface Marker { Class<?> value(); }
                    """),
                JavaFileObjects.forSourceString("a.String", "package a; public class String {}"),
                JavaFileObjects.forSourceString("z.String", "package z; public class String {}"));
    assertThat(compilation).succeededWithoutWarnings();
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void nestedStaticMethodsCanBeCalledStatically(boolean interfaceType) throws Exception {
    var flag =
        MethodDtoBuilder.create()
            .methodName("flag")
            .returnType(TypeNamePrimitive.BOOLEAN)
            .isStatic()
            .code("return true;")
            .build();
    var nested =
        interfaceType
            ? InterfaceDeclarationDtoBuilder.create()
                .name("N")
                .visibility(AccessModifier.PUBLIC)
                .method(flag)
                .build()
            : ClassDeclarationDtoBuilder.create()
                .name("N")
                .visibility(AccessModifier.PUBLIC)
                .isStatic()
                .method(flag)
                .build();
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .visibility(AccessModifier.PUBLIC)
            .nestedType(nested)
            .buildTarget();
    String source = generate(target).generatedSource();
    Compilation compilation =
        CodegenTestUtils.createCompiler()
            .compile(
                JavaFileObjects.forSourceString("test.Target", source),
                JavaFileObjects.forSourceString(
                    "test.Caller",
                    """
            package test;
            public class Caller {
              public boolean call() {
                return Target.N.flag();
              }
            }
            """));
    assertEquals(
        Compilation.Status.SUCCESS, compilation.status(), compilation.diagnostics().toString());
  }

  @Test
  void safeVarargsFinalStaticAndPrivateMethodsCompile() throws Exception {
    record SafeVarargsCase(String modifiers, Consumer<MethodDtoBuilder> customizer) {}
    for (SafeVarargsCase testCase :
        List.of(
            new SafeVarargsCase("public final", m -> m.isFinal(true)),
            new SafeVarargsCase("public static", m -> m.isStatic(true)),
            new SafeVarargsCase("private", m -> m.modifier(AccessModifier.PRIVATE)))) {
      Consumer<MethodDtoBuilder> customizer = testCase.customizer();
      var method =
          MethodDtoBuilder.create()
              .methodName("safe")
              .returnType(TypeNamePrimitive.VOID)
              .modifier(AccessModifier.PUBLIC)
              .annotation(SafeVarargs.class)
              .parameter(
                  p ->
                      p.parameterName("values")
                          .parameterTypeNameArray(new TypeNameGeneric(List.class, String.class)));
      customizer.accept(method);
      GenerationTargetDto target =
          ClassDeclarationDtoBuilder.create()
              .packageName("test")
              .name("Host")
              .visibility(AccessModifier.PUBLIC)
              .method(method.build())
              .buildTarget();
      GenerationTargetValidator.validate(target);
      String source = generate(target).generatedSource();
      assertTrue(
          source.contains(
              """
              @SafeVarargs
              \t%s void safe(List<String>... values) {
              """
                  .formatted(testCase.modifiers())),
          source);
      assertThat(
              CodegenTestUtils.createCompiler()
                  .withOptions("-proc:none", "-Xlint:unchecked", "-Werror")
                  .compile(JavaFileObjects.forSourceString("test.Host", source)))
          .succeededWithoutWarnings();
    }
  }

  @Test
  void preservesGenericOwnersAndEarlierAnnotationsWhenParsingParameters() throws Exception {
    TypeName member = TypeName.parse("other.Outer<String>.Inner<Integer>");
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .method(
                    m ->
                        m.methodName("accept")
                            .modifier(AccessModifier.PUBLIC)
                            .parameter(
                                p ->
                                    p.parameterName("first")
                                        .parameterTypeName(String.class)
                                        .annotation(Deprecated.class))
                            .parameter(p -> p.parameterName("second").parameterTypeName(member))
                            .parameter(
                                p ->
                                    p.parameterName("rest")
                                        .parameterTypeName(new TypeNameArray(member))))
                .build());
    assertGeneratedSource(
        """
        package test;
        import other.Outer.Inner;
        public class Target {
          public void accept(@Deprecated String first,
              other.Outer<java.lang.String>.Inner<Integer> second,
              other.Outer<java.lang.String>.Inner<Integer>... rest) {
          }
        }
        """,
        classDef);
  }

  @Test
  void preservesLeadingFieldTypeAnnotation() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            annotatedClassDefinition()
                .field(
                    f ->
                        f.fieldName("value")
                            .fieldType(stringTypeNullableAnnotated())
                            .visibility(AccessModifier.PRIVATE))
                .build());

    assertAnnotatedSource(
        """
        package test;
        import test.anno.Nullable;
        public class AnnotatedTypes {
          @Nullable
          private String value;
        }
        """,
        classDef);
  }

  @Test
  void preservesLeadingReturnTypeAnnotation() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            annotatedClassDefinition()
                .method(
                    m ->
                        m.methodName("value")
                            .returnType(stringTypeNullableAnnotated())
                            .modifier(AccessModifier.PUBLIC)
                            .code("return null;")
                            .annotation(Deprecated.class))
                .build());

    assertAnnotatedSource(
        """
        package test;
        import test.anno.Nullable;
        public class AnnotatedTypes {
          @Nullable
          @Deprecated
          public String value() {
            return null;
          }
        }
        """,
        classDef);
  }

  @Test
  void preservesAnnotatedGenericReturnType() throws Exception {
    TypeName listOfStringsAnnotated =
        new TypeNameGeneric(TypeName.of(List.class), stringTypeNullableAnnotated());
    TypeName listOfListsAnnotated =
        new TypeNameGeneric(TypeName.of(List.class), listOfStringsAnnotated);
    GenerationTargetDto classDef =
        target(
            "test",
            annotatedClassDefinition()
                .method(
                    m ->
                        m.methodName("values")
                            .returnType(listOfStringsAnnotated)
                            .modifier(AccessModifier.PUBLIC)
                            .code("return null;"))
                .nestedInterface(
                    n ->
                        n.name("Nested")
                            .visibility(AccessModifier.PUBLIC)
                            .method(
                                m ->
                                    m.methodName("values")
                                        .returnType(listOfListsAnnotated)
                                        .code("return null;")))
                .build());

    assertAnnotatedSource(
        """
        package test;
        import java.util.List;
        import test.anno.Nullable;
        public class AnnotatedTypes {
          public List<@Nullable String> values() {
            return null;
          }
          public interface Nested {
            default List<List<@Nullable String>> values() {
              return null;
            }
          }
        }
        """,
        classDef);
  }

  @Test
  void generatesDelegatingBuilderFromDto() throws Exception {
    assertGeneratedSource(
        """
        package test;
        public class PersonBuilder {

          private Person target = new Person();

          public PersonBuilder name(String name) {
            target.setName(name);
            return this;
          }

          public Person build() {
            return target;
          }
        }""",
        personBuilderDefinition());
  }

  @Test
  void writesFileUnderQualifiedName() throws Exception {
    GenerationTargetDto empty =
        target(
            "com.example",
            ClassDeclarationDtoBuilder.create()
                .name("EmptyBuilder")
                .visibility(AccessModifier.PUBLIC)
                .build());

    assertEquals("mem:///com/example/EmptyBuilder.java", generate(empty).writtenUri().toString());
  }

  @Test
  void qualifiesCollidingDateTypeNames() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("DateBuilder")
                .visibility(AccessModifier.PUBLIC)
                .fields(
                    f -> f.fieldName("utilDate").fieldType("java.util", "Date"),
                    f -> f.fieldName("sqlDate").fieldType("java.sql", "Date"))
                .build());

    assertGeneratedSource(
        """
        package test;
        import java.sql.Date;
        public class DateBuilder {
          private java.util.Date utilDate;
          private Date sqlDate;
        }""",
        classDef);
  }

  @Test
  void qualifiesCollidingGenericListTypeNames() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("ListBuilder")
                .visibility(AccessModifier.PUBLIC)
                .fields(
                    f ->
                        f.fieldName("utilList")
                            .fieldTypeGeneric(java.util.List.class, String.class),
                    f -> f.fieldName("awtList").fieldType("java.awt", "List"))
                .build());

    assertGeneratedSource(
        """
        package test;
        import java.awt.List;
        public class ListBuilder {
          private java.util.List<String> utilList;
          private List awtList;
        }""",
        classDef);
  }

  @Test
  void qualifiesCollidingAnnotationAndInterfaceSimpleNames() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("AmbiguousBuilder")
                .visibility(AccessModifier.PUBLIC)
                // Two distinct NonNull annotations on different declaration sites: the one that
                // wins
                // the import renders simple, the other stays qualified.
                .annotation(a -> a.annotationType("org.a", "NonNull"))
                .method(
                    m ->
                        m.methodName("x")
                            .returnType(String.class)
                            .modifier(AccessModifier.PUBLIC)
                            .code("return null;")
                            .annotation("org.b", "NonNull")
                            .parameter(
                                p ->
                                    p.parameterName("in")
                                        .parameterTypeName(String.class)
                                        .annotation("org.a", "NonNull")))
                // Two distinct interfaces sharing a simple name.
                .interfaceType(new InterfaceName("org.a", "Cloneable"))
                .interfaceType(new InterfaceName("org.b", "Cloneable"))
                .build());

    assertGeneratedSource(
        """
        package test;
        import org.a.Cloneable;
        import org.a.NonNull;
        @NonNull
        public class AmbiguousBuilder implements Cloneable, org.b.Cloneable {
          @org.b.NonNull
          public String x(@NonNull String in) {
            return null;
          }
        }""",
        classDef);
  }

  @Test
  void qualifiesCollidingTypeUseAnnotationSimpleNames() throws Exception {
    // A field type carrying a type-use annotation whose simple name collides with a method
    // annotation type: both usages must render qualified.
    TypeName fieldType = TypeName.of(String.class);
    fieldType.addAnnotation(
        AnnotationDtoBuilder.create().annotationType("org.b", "Nullable").build());
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("AmbiguousBuilder")
                .visibility(AccessModifier.PUBLIC)
                .method(
                    m ->
                        m.methodName("x")
                            .returnType(String.class)
                            .modifier(AccessModifier.PUBLIC)
                            .code("return null;")
                            .annotation("org.a", "Nullable"))
                .field(f -> f.fieldName("value").fieldType(fieldType))
                .build());

    assertGeneratedSource(
        """
        package test;
        import org.a.Nullable;
        public class AmbiguousBuilder {
          @org.b.Nullable
          private String value;
          @Nullable
          public String x() {
            return null;
          }
        }""",
        classDef);
  }

  @Test
  void generatesClassMetadataJavadocAndAnnotations() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("AnnotatedBuilder")
                .visibility(AccessModifier.PUBLIC)
                .javadoc("Builder for {@link Person}.")
                .superType("test", "AbstractBuilder")
                .annotation(
                    a ->
                        a.annotationType("javax.annotation", "Generated")
                            .member("value", "\"simple-builders\""))
                .interfaceType(new InterfaceName("java.io", "Serializable"))
                .build());

    assertGeneratedSource(
        """
        package test;
        import java.io.Serializable;
        import javax.annotation.Generated;
        /**
         * Builder for {@link Person}.
         */
        @Generated("simple-builders")
        public class AnnotatedBuilder extends AbstractBuilder implements Serializable {
        }""",
        classDef);
  }

  @Test
  void typedValueExpressionsUseImports() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("TypedAnnotationBuilder")
                .visibility(AccessModifier.PUBLIC)
                .annotation(
                    a ->
                        a.annotationType("test", "Anno")
                            .addMemberClass("type", java.io.Serializable.class)
                            .addMemberString("text", "a\"b"))
                .build());

    assertGeneratedSource(
        """
        package test;
        import java.io.Serializable;
        import test.Anno;
        @Anno(type = Serializable.class, text = "a\\"b")
        public class TypedAnnotationBuilder {
        }""",
        classDef);
  }

  @Test
  void generatesGenericClassAndMethods() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("GenericBuilder")
                .visibility(AccessModifier.PUBLIC)
                .genericParameterWithUpperBound("T", Number.class)
                .method(
                    m ->
                        m.methodName("of")
                            .returnType(new TypeNameVariable("T"))
                            .modifier(AccessModifier.PUBLIC)
                            .isStatic(true)
                            .code("return null;")
                            .genericParameterWithUpperBound("R", Number.class)
                            .parameter(new TypeNameVariable("R"), "input"))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class GenericBuilder<T extends Number> {
          public static <R extends Number> T of(R input) {
            return null;
          }
        }""",
        classDef);
  }

  @Test
  void generatesVoidVarargsAndPackagePrivateMembers() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("MiscBuilder")
                .visibility(AccessModifier.PUBLIC)
                .method(
                    m ->
                        m.methodName("close")
                            .modifier(AccessModifier.PACKAGE_PRIVATE)
                            .parameter(
                                p -> p.parameterName("items").parameterTypeNameArray(String.class))
                            .annotation(
                                a ->
                                    a.annotationType(SuppressWarnings.class)
                                        .member("value", "\"unchecked\"")))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class MiscBuilder {
          @SuppressWarnings("unchecked")
          void close(String... items) {
          }
        }""",
        classDef);
  }

  @Test
  void generatesJavadocCodeBlockAndValuelessTag() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("DocBuilder")
                .visibility(AccessModifier.PUBLIC)
                .method(
                    m ->
                        m.methodName("apply")
                            .returnType(TypeNamePrimitive.VOID)
                            .modifier(AccessModifier.PUBLIC)
                            .javadoc(
                                javadoc ->
                                    javadoc
                                        .description("Applies the values.")
                                        .tag(JavadocTagDto.withoutValue("since"))
                                        .exampleUsageCodeBlock(
                                            b -> b.codeFormat("builder.apply();"))))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class DocBuilder {
          /**
           * Applies the values.
           <h4>Example:</h4><pre>{@code
           * builder.apply();
           * }</pre>
           * @since
           */
          public void apply() {
          }
        }""",
        classDef);
  }

  /** A javadoc example block without any description renders the example on its own. */
  @Test
  void rendersJavadocExampleWithoutDescription() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("DocBuilder")
                .visibility(AccessModifier.PUBLIC)
                .method(
                    m ->
                        m.methodName("apply")
                            .returnType(TypeNamePrimitive.VOID)
                            .modifier(AccessModifier.PUBLIC)
                            .javadoc(
                                javadoc ->
                                    javadoc.exampleUsageCodeBlock(
                                        b -> b.codeFormat("builder.apply();"))))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class DocBuilder {
          /**
           * <h4>Example:</h4><pre>{@code
           * builder.apply();
           * }</pre>
           */
          public void apply() {
          }
        }""",
        classDef);
  }

  @Test
  void generatesNestedInterfaceWithAbstractMethod() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("NestedBuilder")
                .visibility(AccessModifier.PUBLIC)
                .nestedInterface(
                    n ->
                        n.name("Callback")
                            .visibility(AccessModifier.PUBLIC)
                            .method(m -> m.methodName("onDone").returnType(TypeNamePrimitive.VOID)))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class NestedBuilder {
          public interface Callback {
            public abstract void onDone();
          }
        }""",
        classDef);
    assertThat(
            CodegenTestUtils.createCompiler()
                .compile(
                    JavaFileObjects.forSourceString(
                        "test.NestedBuilder", generate(classDef).generatedSource())))
        .succeeded();
  }

  @Test
  void generatesConstructorAndFieldVariants() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("CtorBuilder")
                .visibility(AccessModifier.PUBLIC)
                .field(
                    f ->
                        f.fieldName("DEFAULT_SIZE")
                            .fieldType(TypeNamePrimitive.INT)
                            .visibility(AccessModifier.PRIVATE)
                            .literalInitializer("42"))
                .constructor(
                    c ->
                        c.visibility(AccessModifier.PROTECTED)
                            .parameter(
                                p ->
                                    p.parameterName("capacity")
                                        .parameterTypeName(TypeNamePrimitive.INT)
                                        .annotation("test.anno", "NonNull")))
                .build());

    assertGeneratedSource(
        """
        package test;
        import test.anno.NonNull;
        public class CtorBuilder {
          private int DEFAULT_SIZE = 42;
          protected CtorBuilder(int capacity) {
          }
        }""",
        classDef);
  }

  @Test
  void generatesTemplateInitializerWithReferences() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("TemplateInit")
                .visibility(AccessModifier.PUBLIC)
                .field(
                    f ->
                        f.fieldName("values")
                            .fieldType(TypeNameList.of(TypeName.of(String.class)))
                            .visibility(AccessModifier.PRIVATE)
                            .templateInitializer(
                                builder ->
                                    builder
                                        .codeFormat("$collectionsEmptyList:T()")
                                        .codeArgumentStaticMethod(
                                            "collectionsEmptyList",
                                            "java.util.Collections.emptyList")))
                .build());

    assertGeneratedSource(
        """
        package test;
        import static java.util.Collections.emptyList;
        import java.util.List;
        public class TemplateInit {
          private List<String> values = emptyList();
        }""",
        classDef);

    Compilation compilation =
        CodegenTestUtils.createCompiler()
            .compile(
                JavaFileObjects.forSourceString(
                    "test.TemplateInit", generate(classDef).generatedSource()));
    assertThat(compilation).succeeded();
  }

  @Test
  void generatesTemplateInitializerWithTypePlaceholder() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("TemplateInitType")
                .visibility(AccessModifier.PUBLIC)
                .field(
                    f ->
                        f.fieldName("values")
                            .fieldType(TypeNameList.of(TypeName.of(String.class)))
                            .visibility(AccessModifier.PRIVATE)
                            .templateInitializer(
                                builder ->
                                    builder
                                        .codeFormat("new $arrayList:T<>()")
                                        .codeArgument(
                                            "arrayList", TypeName.of(java.util.ArrayList.class))))
                .build());

    assertGeneratedSource(
        """
        package test;
        import java.util.ArrayList;
        import java.util.List;
        public class TemplateInitType {
          private List<String> values = new ArrayList<>();
        }""",
        classDef);
  }

  @Test
  void generatesNestedTypesWithMembers() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("OuterBuilder")
                .visibility(AccessModifier.PUBLIC)
                .nestedClass(
                    n ->
                        n.name("Helper")
                            .visibility(AccessModifier.PUBLIC)
                            .javadoc(j -> j.description("Nested helper."))
                            .method(
                                m ->
                                    m.methodName("assist")
                                        .returnType(TypeNamePrimitive.VOID)
                                        .modifier(AccessModifier.PRIVATE)
                                        .code("// nothing")))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class OuterBuilder {
          /**
           * Nested helper.
           */
          public class Helper {
            public void assist() {
            }
          }
        }""",
        classDef);
  }

  @Test
  void generatesMethodWithJavadocAnnotationsAndTypedParameters() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("RichBuilder")
                .visibility(AccessModifier.PUBLIC)
                .method(
                    m ->
                        m.methodName("items")
                            .returnTypeList(String.class)
                            .modifier(AccessModifier.PUBLIC)
                            .javadoc(
                                javadoc ->
                                    javadoc
                                        .description("Adds items.")
                                        .param("values", "items to add")
                                        .returns("this builder"))
                            .code("return null;")
                            .annotation(Override.class)
                            .parameter(TypeNameList.of(String.class), "values"))
                .build());

    assertGeneratedSource(
        """
        package test;
        import java.util.List;
        public class RichBuilder {
          /**
           * Adds items.
           * @param values items to add
           * @return this builder
           */
          @Override
          public List<String> items(List<String> values) {
            return null;
          }
        }""",
        classDef);
  }

  /**
   * Generates {@code classDef} into a fresh {@link TestingGenerationEnvironment} and returns it.
   */
  private static TestingGenerationEnvironment generate(GenerationTargetDto classDef)
      throws Exception {
    TestingGenerationEnvironment env = TestingGenerationEnvironment.create();
    new RoasterCodeGenerator(
            env,
            new RoasterSourceFormatter(
                env.getLogger(), new RoasterOptions(RoasterFormattingMode.NONE, null)))
        .generateClass(classDef);
    return env;
  }

  /** Generates {@code classDef} and compares the emitted source against {@code expected}. */
  static void assertGeneratedSource(String expected, GenerationTargetDto classDef)
      throws Exception {
    assertNormalizedEquals(
        expected,
        generate(classDef).generatedSource(),
        "generated " + classDef.getTypeName().getClassName() + " must match the expected source");
  }

  /** A builder-style DTO: private target field, one delegating setter, one build method. */
  private static GenerationTargetDto personBuilderDefinition() {
    TypeName builderType = new TypeName("test", "PersonBuilder");
    TypeName personType = new TypeName("test", "Person");

    return target(
        builderType.getPackageName(),
        ClassDeclarationDtoBuilder.create()
            .name(builderType.getClassName())
            .visibility(AccessModifier.PUBLIC)
            .field(
                f ->
                    f.fieldName("target")
                        .fieldType(personType)
                        .visibility(AccessModifier.PRIVATE)
                        .literalInitializer("new Person()"))
            .methods(
                m ->
                    m.methodName("name")
                        .returnType(builderType)
                        .modifier(AccessModifier.PUBLIC)
                        .code(
                            """
                        target.setName(name);
                        return this;""")
                        .parameter(String.class, "name"),
                m ->
                    m.methodName("build")
                        .returnType(personType)
                        .modifier(AccessModifier.PUBLIC)
                        .code("return target;"))
            .build());
  }

  private static ClassDeclarationDtoBuilder annotatedClassDefinition() {
    return ClassDeclarationDtoBuilder.create()
        .name("AnnotatedTypes")
        .visibility(AccessModifier.PUBLIC);
  }

  private static TypeName stringTypeNullableAnnotated() {
    TypeName type = TypeName.of(String.class);
    type.addAnnotation(
        AnnotationDtoBuilder.create().annotationType("test.anno", "Nullable").build());
    return type;
  }

  private static void assertAnnotatedSource(String expected, GenerationTargetDto classDef)
      throws Exception {
    String source = generate(classDef).generatedSource();
    assertNormalizedEquals(expected, source, "annotated declarations must be preserved");
    Compilation compilation =
        CodegenTestUtils.createCompiler()
            .compile(
                JavaFileObjects.forSourceString("test.AnnotatedTypes", source),
                JavaFileObjects.forSourceString(
                    "test.anno.Nullable",
                    """
                    package test.anno;
                    import java.lang.annotation.ElementType;
                    import java.lang.annotation.Target;
                    @Target(ElementType.TYPE_USE)
                    public @interface Nullable {
                    }
                    """));
    assertThat(compilation).succeeded();
  }

  @Test
  void rendersWildcardTypesInFieldTypes() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .field(
                    f ->
                        f.fieldName("unbounded")
                            .fieldType(TypeNameList.of(new TypeNameWildcard()))
                            .visibility(AccessModifier.PRIVATE))
                .field(
                    f ->
                        f.fieldName("extending")
                            .fieldType(TypeNameList.of(TypeNameWildcard.extendsBound(Number.class)))
                            .visibility(AccessModifier.PRIVATE))
                .field(
                    f ->
                        f.fieldName("supering")
                            .fieldType(
                                TypeNameList.of(
                                    TypeNameWildcard.superBound(TypeName.of(Number.class))))
                            .visibility(AccessModifier.PRIVATE))
                .build());

    assertGeneratedSource(
        """
        package test;
        import java.util.List;
        public class Target {
          private List<?> unbounded;
          private List<? extends Number> extending;
          private List<? super Number> supering;
        }
        """,
        classDef);
  }

  @Test
  void rendersGenericParametersWithBoundsOnNestedTypes() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .nestedInterface(
                    n ->
                        n.name("With")
                            .visibility(AccessModifier.PUBLIC)
                            .genericParameterWithUpperBounds("T", TypeName.of(Number.class)))
                .nestedClass(
                    n ->
                        n.name("Holder")
                            .visibility(AccessModifier.PUBLIC)
                            .genericParameterWithUpperBounds("U"))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class Target {
          public interface With<T extends Number> {
          }
          public class Holder<U> {
          }
        }
        """,
        classDef);
  }

  @Test
  void rendersFieldsAndConstructorsInNestedClasses() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .nestedClass(
                    n ->
                        n.name("Holder")
                            .visibility(AccessModifier.PUBLIC)
                            .field(
                                f ->
                                    f.fieldName("value")
                                        .fieldType(String.class)
                                        .visibility(AccessModifier.PRIVATE))
                            .constructor(
                                c ->
                                    c.visibility(AccessModifier.PUBLIC)
                                        .parameter(
                                            p ->
                                                p.parameterName("value")
                                                    .parameterTypeName(String.class))))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class Target {
          public class Holder {
            private String value;
            public Holder(String value) {
            }
          }
        }
        """,
        classDef);
  }

  @Test
  void rendersConstantsInNestedInterfaces() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .nestedInterface(
                    n ->
                        n.name("With")
                            .visibility(AccessModifier.PUBLIC)
                            .constantField(
                                f ->
                                    f.fieldName("GREETING")
                                        .fieldType(String.class)
                                        .isStatic()
                                        .isFinal()
                                        .literalInitializer(
                                            """
                                        "hello"
                                        """
                                                .strip())))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class Target {
          public interface With {
            String GREETING = "hello";
          }
        }
        """,
        classDef);
  }

  @Test
  void rendersStaticFinalFieldAsConstant() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .field(
                    f ->
                        f.fieldName("DEFAULT_NAME")
                            .fieldType(String.class)
                            .visibility(AccessModifier.PUBLIC)
                            .isStatic()
                            .isFinal()
                            .literalInitializer(
                                """
                                "example"
                                """
                                    .strip()))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class Target {
          public static final String DEFAULT_NAME = "example";
        }
        """,
        classDef);
  }

  @Test
  void rendersStaticNestedType() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .nestedClass(n -> n.name("Holder").visibility(AccessModifier.PUBLIC).isStatic(true))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class Target {
          public static class Holder {
          }
        }
        """,
        classDef);
  }

  @Test
  void rendersFinalNestedType() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .nestedClass(n -> n.name("Holder").visibility(AccessModifier.PUBLIC).isFinal(true))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class Target {
          public final class Holder {
          }
        }
        """,
        classDef);
  }

  @Test
  void rendersNonStaticNestedTypeWithoutStaticModifier() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .nestedClass(n -> n.name("Holder").visibility(AccessModifier.PUBLIC))
                .build());

    assertGeneratedSource(
        """
        package test;
        public class Target {
          public class Holder {
          }
        }
        """,
        classDef);
  }

  @Test
  void rendersNestedAnnotationMembersWithCollectedImports() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .annotation(
                    a ->
                        a.annotationType("test.anno", "OuterMeta")
                            .addMemberString("value", "outer")
                            .addMemberInt("other", 1)
                            .addMemberAnnotation(
                                "inner",
                                inner ->
                                    inner
                                        .annotationType("test.anno", "InnerMeta")
                                        .addMemberString("value", "inner")
                                        .addMemberInt("other", 2)
                                        .addMemberEnum("mode", RetentionPolicy.RUNTIME)
                                        .addMemberAnnotation(
                                            "deep",
                                            deep ->
                                                deep.annotationType("test.anno", "DeepMeta")
                                                    .addMemberClass("type", String.class))))
                .build());

    assertGeneratedSource(
        """
        package test;
        import java.lang.annotation.RetentionPolicy;
        import test.anno.DeepMeta;
        import test.anno.InnerMeta;
        import test.anno.OuterMeta;
        @OuterMeta(value = "outer", other = 1, inner = @InnerMeta(value = "inner", other = 2, mode = RetentionPolicy.RUNTIME, deep = @DeepMeta(type = String.class)))
        public class Target {
        }
        """,
        classDef);
  }

  @Test
  void topLevelAnnotationWithValueAndOtherMemberCompiles() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .annotation(
                    a ->
                        a.annotationType("test.anno", "Meta")
                            .addMemberString("value", "x")
                            .addMemberInt("other", 1))
                .build());

    String source = generate(classDef).generatedSource();
    Compilation compilation =
        CodegenTestUtils.createCompiler()
            .compile(
                JavaFileObjects.forSourceString("test.Target", source),
                JavaFileObjects.forSourceString(
                    "test.anno.Meta",
                    """
                    package test.anno;
                    public @interface Meta {
                      String value();
                      int other();
                    }
                    """));
    assertThat(compilation).succeeded();
  }

  @Test
  void nestedAnnotationOutputCompiles() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .annotation(
                    a ->
                        a.annotationType("test.anno", "OuterMeta")
                            .addMemberString("value", "outer")
                            .addMemberInt("other", 1)
                            .addMemberAnnotation(
                                "inner",
                                inner ->
                                    inner
                                        .annotationType("test.anno", "InnerMeta")
                                        .addMemberString("value", "inner")
                                        .addMemberInt("other", 2)
                                        .addMemberEnum("mode", RetentionPolicy.RUNTIME)
                                        .addMemberAnnotation(
                                            "deep",
                                            deep ->
                                                deep.annotationType("test.anno", "DeepMeta")
                                                    .addMemberClass("type", String.class))))
                .build());

    String source = generate(classDef).generatedSource();
    Compilation compilation =
        CodegenTestUtils.createCompiler()
            .compile(
                JavaFileObjects.forSourceString("test.Target", source),
                JavaFileObjects.forSourceString(
                    "test.anno.OuterMeta",
                    """
                    package test.anno;
                    public @interface OuterMeta {
                      String value();
                      int other();
                      InnerMeta inner();
                    }
                    """),
                JavaFileObjects.forSourceString(
                    "test.anno.InnerMeta",
                    """
                    package test.anno;
                    public @interface InnerMeta {
                      String value();
                      int other();
                      java.lang.annotation.RetentionPolicy mode();
                      DeepMeta deep();
                    }
                    """),
                JavaFileObjects.forSourceString(
                    "test.anno.DeepMeta",
                    """
                    package test.anno;
                    public @interface DeepMeta {
                      Class<?> type();
                    }
                    """));
    assertThat(compilation).succeeded();
  }

  @Test
  void rendersArrayValuedMembersWithCollectedImports() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .annotation(
                    a ->
                        a.annotationType("test.anno", "Holders")
                            .addMemberArrayAnnotations(
                                "value",
                                h ->
                                    h.annotationType("test.anno", "Holder")
                                        .addMemberString("value", "a"),
                                h ->
                                    h.annotationType("test.anno", "Holder")
                                        .addMemberString("value", "b")))
                .build());

    assertGeneratedSource(
        """
        package test;
        import test.anno.Holder;
        import test.anno.Holders;
        @Holders({@Holder("a"), @Holder("b")})
        public class Target {
        }
        """,
        classDef);
  }

  @Test
  void repeatableHolderOutputCompiles() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .annotation(
                    a ->
                        a.annotationType("test.anno", "Holders")
                            .addMemberArrayAnnotations(
                                "value",
                                h ->
                                    h.annotationType("test.anno", "Holder")
                                        .addMemberString("value", "a"),
                                h ->
                                    h.annotationType("test.anno", "Holder")
                                        .addMemberString("value", "b")))
                .build());

    String source = generate(classDef).generatedSource();
    Compilation compilation =
        CodegenTestUtils.createCompiler()
            .compile(
                JavaFileObjects.forSourceString("test.Target", source),
                JavaFileObjects.forSourceString(
                    "test.anno.Holder",
                    """
                    package test.anno;
                    import java.lang.annotation.Repeatable;
                    @Repeatable(Holders.class)
                    public @interface Holder {
                      String value();
                    }
                    """),
                JavaFileObjects.forSourceString(
                    "test.anno.Holders",
                    """
                    package test.anno;
                    public @interface Holders {
                      Holder[] value();
                    }
                    """));
    assertThat(compilation).succeeded();
  }

  @Test
  void mixedArrayMemberTypesCompile() throws Exception {
    GenerationTargetDto classDef =
        target(
            "test",
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .visibility(AccessModifier.PUBLIC)
                .annotation(
                    a ->
                        a.annotationType("test.anno", "Meta")
                            .addMemberArray(
                                "names", ValueExpression.string("x"), ValueExpression.string("y"))
                            .member(
                                "types",
                                ValueExpression.array(
                                    new ValueExpression("String.class", TypeName.of(String.class)),
                                    new ValueExpression(
                                        "Integer.class", TypeName.of(Integer.class))))
                            .member(
                                "modes",
                                ValueExpression.array(
                                    new ValueExpression(
                                        "RetentionPolicy.RUNTIME",
                                        TypeName.of(RetentionPolicy.class),
                                        ValueExpression.Kind.ENUM_CONSTANT),
                                    new ValueExpression(
                                        "RetentionPolicy.CLASS",
                                        TypeName.of(RetentionPolicy.class),
                                        ValueExpression.Kind.ENUM_CONSTANT))))
                .build());

    String source = generate(classDef).generatedSource();
    Compilation compilation =
        CodegenTestUtils.createCompiler()
            .compile(
                JavaFileObjects.forSourceString("test.Target", source),
                JavaFileObjects.forSourceString(
                    "test.anno.Meta",
                    """
                    package test.anno;
                    public @interface Meta {
                      String[] names();
                      Class<?>[] types();
                      java.lang.annotation.RetentionPolicy[] modes();
                    }
                    """));
    assertThat(compilation).succeeded();
  }

  private static GenerationTargetDto target(String packageName, TypeDeclarationDto declaration) {
    GenerationTargetDto target = new GenerationTargetDto();
    target.setPackageName(packageName);
    target.setDeclaration(declaration);
    return target;
  }
}
