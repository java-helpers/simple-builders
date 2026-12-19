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

package org.javahelpers.codegen.testing;

import static org.javahelpers.codegen.testing.ProcessorAsserts.assertContaining;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.javahelpers.codegen.ClassCodeGenerator;
import org.javahelpers.codegen.CodeGenerationException;
import org.javahelpers.codegen.CodegenBackend;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.enums.FormattingMode;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.ClassFieldDtoBuilder;
import org.javahelpers.codegen.model.core.GenerationTargetClassDto;
import org.javahelpers.codegen.model.core.GenerationTargetClassDtoBuilder;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.ConstructorDtoBuilder;
import org.javahelpers.codegen.model.method.MethodCodeDtoBuilder;
import org.javahelpers.codegen.model.method.MethodCodeStringPlaceholder;
import org.javahelpers.codegen.model.method.MethodCodeTypePlaceholder;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.method.MethodParameterDtoBuilder;
import org.javahelpers.codegen.model.type.GenericParameterDtoBuilder;
import org.javahelpers.codegen.model.type.NestedTypeDto;
import org.javahelpers.codegen.model.type.NestedTypeDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Shared conformance suite for {@link ClassCodeGenerator} implementations.
 *
 * <p>Backends under test are discovered via {@link ServiceLoader}: each backend module registers a
 * {@link TestBackendProvider} on its test classpath (see {@link TestBackendProvider} for the
 * contract). Every test in this class then runs once per discovered backend, with the provider's
 * {@link TestBackendProvider#name() name} in the test display name — so a failure always identifies
 * the failing generator. New backends (issue #364) gain identical coverage without writing or
 * copying any test.
 *
 * <p>Each fixture is asserted on two levels:
 *
 * <ul>
 *   <li><b>Compilability</b> — the emitted source is fed through {@code javac} and must compile
 *       without errors
 *   <li><b>Semantic content</b> — exact declarations and blocks, ignoring whitespace and legal
 *       qualification variance (imported references are expanded, and unshadowed {@code java.lang}
 *       references are shortened; collision losers keep their binding-checked qualified form)
 * </ul>
 *
 * <p>Backend modules must configure surefire's {@code dependenciesToScan} to include {@code
 * codegen-testing} so this class is discovered from the dependency jar.
 */
public class GeneratorConformanceTest {

  private static final String PACKAGE = "it.conformance";
  private static final Path WORK_DIR = Path.of("target", "generator-conformance");

  /**
   * Provides all backends registered via {@link ServiceLoader}, named for the test display.
   *
   * @return one named argument per discovered {@link TestBackendProvider}
   */
  static Stream<Arguments> backends() {
    return ServiceLoader.load(TestBackendProvider.class).stream()
        .map(ServiceLoader.Provider::get)
        .map(provider -> Arguments.of(Named.of(provider.name(), provider)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void simpleClassWithFieldsMethodsAndConstructorCompiles(TestBackendProvider backend)
      throws Exception {
    GenerationTargetClassDto classDef =
        baseClass("SimpleClass")
            .classField(field("name", TypeName.of(String.class)))
            .classField(field("age", TypeNamePrimitive.INT))
            .classField(field("active", TypeNamePrimitive.BOOLEAN))
            .constructor(
                ConstructorDtoBuilder.create()
                    .visibility(AccessModifier.PUBLIC)
                    .methodCodeDto(
                        MethodCodeDtoBuilder.create()
                            .codeFormat(
                                """
                                this.name = name;
                                """)
                            .build())
                    .parameter(param("name", TypeName.of(String.class)))
                    .build())
            .method(
                MethodDtoBuilder.create()
                    .methodName("describe")
                    .returnType(TypeName.of(String.class))
                    .modifier(AccessModifier.PUBLIC)
                    .code(
                        """
                        return name + "#" + age;
                        """)
                    .build())
            .build();

    String source = generate(backend, classDef);
    for (String spelling : List.of(source, source.replaceAll("\\bString\\b", "java.lang.String"))) {
      assertCompiles(classDef, spelling);
      assertNormalizedContent(
          spelling,
          """
          public class SimpleClass {
          """,
          """
          private String name;
          """,
          """
          private int age;
          """,
          """
          private boolean active;
          """,
          """
          public SimpleClass(String name) {
            this.name = name;
          }""",
          """
          public String describe() {
            return name + "#" + age;
          }""");
    }
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void genericClassAndMethodBoundsCompile(TestBackendProvider backend) throws Exception {
    var generic =
        GenericParameterDtoBuilder.create()
            .name("T")
            .upperBounds(
                new TypeNameGeneric(TypeName.of(Comparable.class), new TypeNameVariable("T")))
            .build();

    MethodDto method =
        MethodDtoBuilder.create()
            .methodName("pick")
            .returnType(new TypeNameVariable("R"))
            .modifier(AccessModifier.PUBLIC)
            .isStatic(true)
            .code(
                """
                return first;
                """)
            .genericParameter(
                GenericParameterDtoBuilder.create()
                    .name("R")
                    .upperBounds(TypeName.of(Number.class))
                    .build())
            .parameter(param("first", new TypeNameVariable("R")))
            .parameter(param("second", new TypeNameVariable("R")))
            .build();
    GenerationTargetClassDto classDef =
        baseClass("GenericBox").generic(generic).method(method).build();

    String source = generate(backend, classDef);
    assertCompiles(classDef, source);
    assertNormalizedContent(
        source,
        """
        public class GenericBox<T extends Comparable<T>> {
        """,
        """
        public static <R extends Number> R pick(R first, R second) {
          return first;
        }""");
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void collectionArrayAndOptionalTypesCompile(TestBackendProvider backend) throws Exception {
    GenerationTargetClassDto classDef =
        baseClass("ContainerClass")
            .classField(field("names", new TypeNameGeneric(List.class, String.class)))
            .classField(
                field(
                    "scores",
                    new TypeNameGeneric(
                        TypeName.of(java.util.Map.class),
                        TypeName.of(String.class),
                        TypeName.of(Integer.class))))
            .classField(field("numbers", new TypeNameArray(TypeNamePrimitive.INT)))
            .classField(
                field("nickname", new TypeNameGeneric(java.util.Optional.class, String.class)))
            .build();

    String source = generate(backend, classDef);
    assertCompiles(classDef, source);
    assertNormalizedContent(
        source,
        """
        private java.util.List<String> names;
        """,
        """
        private java.util.Map<String, Integer> scores;
        """,
        """
        private int[] numbers;
        """,
        """
        private java.util.Optional<String> nickname;
        """);
  }

  /**
   * Two field types sharing the simple name {@code Date} from different packages must never be
   * rendered ambiguously — at least one of them has to stay fully qualified (issue #417).
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void collidingSimpleNamesAreDisambiguated(TestBackendProvider backend) throws Exception {
    MethodDto method =
        MethodDtoBuilder.create()
            .methodName("touch")
            .returnType(TypeNamePrimitive.VOID)
            .modifier(AccessModifier.PUBLIC)
            .code(
                """
                if (when == null) { return; }
                """)
            .parameter(param("when", new TypeName("java.sql", "Date")))
            .build();
    GenerationTargetClassDto classDef =
        baseClass("CollidingDates")
            .classField(field("utilDate", new TypeName("java.util", "Date")))
            .classField(field("sqlDate", new TypeName("java.sql", "Date")))
            .method(method)
            .build();

    String source = generate(backend, classDef);
    assertCompiles(classDef, source);
    // The colliding type that wins the import renders by simple name; the loser stays qualified.
    assertNormalizedContent(
        source,
        """
        private java.util.Date utilDate;
        """,
        """
        private java.sql.Date sqlDate;
        """,
        """
        public void touch(java.sql.Date when) {
          if (when == null) {
            return;
          }
        }""");
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void nestedTypesWithMembersCompile(TestBackendProvider backend) throws Exception {
    NestedTypeDto nested =
        NestedTypeDtoBuilder.create()
            .typeName("Helper")
            .kind(NestedTypeDto.NestedTypeKind.CLASS)
            .visibility(AccessModifier.PUBLIC)
            .classField(
                ClassFieldDtoBuilder.create()
                    .fieldName("count")
                    .fieldType(TypeNamePrimitive.INT)
                    .visibility(AccessModifier.PRIVATE)
                    .literalInitializer(new ValueExpression("2", ValueExpression.Kind.NUMBER))
                    .build())
            .constructor(
                ConstructorDtoBuilder.create()
                    .visibility(AccessModifier.PUBLIC)
                    .parameter(param("count", TypeNamePrimitive.INT))
                    .methodCodeDto(
                        MethodCodeDtoBuilder.create()
                            .codeFormat(
                                """
                                this.count = count;
                                """)
                            .build())
                    .build())
            .method(
                MethodDtoBuilder.create()
                    .methodName("assist")
                    .returnType(TypeNamePrimitive.INT)
                    .modifier(AccessModifier.PUBLIC)
                    .code(
                        """
                        return count;
                        """)
                    .build())
            .build();
    GenerationTargetClassDto classDef = baseClass("OuterClass").nestedType(nested).build();

    String source = generate(backend, classDef);
    assertCompiles(classDef, source);
    assertNormalizedContent(
        source,
        """
        public class Helper {
        """,
        """
        private int count = 2;
        """,
        """
        public Helper(int count) {
          this.count = count;
        }
        """,
        """
        public int assist() {
          return count;
        }""");
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void nestedInterfaceWithDefaultMethodsCompiles(TestBackendProvider backend) throws Exception {
    NestedTypeDto view =
        NestedTypeDtoBuilder.create()
            .typeName("View")
            .kind(NestedTypeDto.NestedTypeKind.INTERFACE)
            .visibility(AccessModifier.PUBLIC)
            .method(
                MethodDtoBuilder.create()
                    .methodName("value")
                    .returnType(TypeName.of(String.class))
                    .modifier(AccessModifier.PUBLIC)
                    .code(
                        """
                        return "ready";
                        """)
                    .build())
            .method(
                MethodDtoBuilder.create()
                    .methodName("isEmpty")
                    .returnType(TypeNamePrimitive.BOOLEAN)
                    .modifier(AccessModifier.PUBLIC)
                    .code(
                        """
                        return value().isEmpty();
                        """)
                    .build())
            .build();
    GenerationTargetClassDto classDef = baseClass("InterfaceOwner").nestedType(view).build();

    String source = generate(backend, classDef);
    assertCompiles(classDef, source);
    assertNormalizedContent(
        source,
        """
        public interface View {
        """,
        """
        default String value() {
          return "ready";
        }
        """,
        """
        default boolean isEmpty() {
          return value().isEmpty();
        }
        """);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void typedValueExpressionInitializersCompile(TestBackendProvider backend) throws Exception {
    GenerationTargetClassDto classDef =
        baseClass("InitializedClass")
            .classField(
                ClassFieldDtoBuilder.create()
                    .fieldName("number")
                    .fieldType(TypeNamePrimitive.INT)
                    .visibility(AccessModifier.PRIVATE)
                    .literalInitializer(new ValueExpression("42", ValueExpression.Kind.NUMBER))
                    .build())
            .classField(
                ClassFieldDtoBuilder.create()
                    .fieldName("enabled")
                    .fieldType(TypeNamePrimitive.BOOLEAN)
                    .visibility(AccessModifier.PRIVATE)
                    .literalInitializer(new ValueExpression("true", ValueExpression.Kind.BOOLEAN))
                    .build())
            .classField(
                ClassFieldDtoBuilder.create()
                    .fieldName("text")
                    .fieldType(TypeName.of(String.class))
                    .visibility(AccessModifier.PRIVATE)
                    .literalInitializer(
                        new ValueExpression(
                            """
                            "ready"
                            """
                                .strip(),
                            ValueExpression.Kind.STRING))
                    .build())
            .classField(
                ClassFieldDtoBuilder.create()
                    .fieldName("type")
                    .fieldType(new TypeNameGeneric(Class.class, String.class))
                    .visibility(AccessModifier.PRIVATE)
                    .literalInitializer(
                        new ValueExpression(
                            "String.class", TypeName.of(String.class), ValueExpression.Kind.CLASS))
                    .build())
            .classField(
                ClassFieldDtoBuilder.create()
                    .fieldName("policy")
                    .fieldType(TypeName.of(java.lang.annotation.RetentionPolicy.class))
                    .visibility(AccessModifier.PRIVATE)
                    .literalInitializer(
                        new ValueExpression(
                            "RetentionPolicy.RUNTIME",
                            TypeName.of(java.lang.annotation.RetentionPolicy.class),
                            ValueExpression.Kind.ENUM_CONSTANT))
                    .build())
            .build();

    String source = generate(backend, classDef);
    assertCompiles(classDef, source);
    assertNormalizedContent(
        source,
        """
        private int number = 42;
        """,
        """
        private boolean enabled = true;
        """,
        """
        private String text = "ready";
        """,
        """
        private Class<String> type = String.class;
        """,
        """
        private java.lang.annotation.RetentionPolicy policy = java.lang.annotation.RetentionPolicy.RUNTIME;
        """);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void annotationsOnClassMembersAndTypeUseCompile(TestBackendProvider backend) throws Exception {
    AnnotationDto deprecated =
        AnnotationDtoBuilder.create()
            .annotationType(TypeName.of(Deprecated.class))
            .addMemberString("since", "0.9")
            .addMemberBoolean("forRemoval", true)
            .build();

    AnnotationDto generated =
        AnnotationDtoBuilder.create()
            .annotationType(new TypeName("javax.annotation.processing", "Generated"))
            .addMemberString("value", "conformance")
            .build();

    TypeName annotatedString = TypeName.of(String.class);
    annotatedString.addAnnotation(
        AnnotationDtoBuilder.create()
            .annotationType(TypeName.of(TestTypeUseAnnotation.class))
            .build());
    GenerationTargetClassDto classDef =
        baseClass("AnnotatedClass")
            .classAnnotations(new LinkedHashSet<>(List.of(deprecated, generated)))
            .classField(
                ClassFieldDtoBuilder.create()
                    .fieldName("flagged")
                    .fieldType(annotatedString)
                    .visibility(AccessModifier.PACKAGE_PRIVATE)
                    .build())
            .build();

    String source = generate(backend, classDef);
    assertCompiles(classDef, source);
    assertNormalizedContent(
        source,
        """
        @Deprecated(since = "0.9", forRemoval = true)
        """,
        """
        @javax.annotation.processing.Generated("conformance")
        """,
        """
        public class AnnotatedClass {
        """,
        """
        @org.javahelpers.codegen.testing.TestTypeUseAnnotation String flagged;
        """);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void codeTemplatePlaceholdersResolve(TestBackendProvider backend) throws Exception {
    MethodDto method =
        MethodDtoBuilder.create()
            .methodName("parse")
            .returnType(TypeNamePrimitive.LONG)
            .modifier(AccessModifier.PUBLIC)
            .methodCodeDto(
                MethodCodeDtoBuilder.create()
                    .codeFormat(
                        """
                        int $l:L = 0;
                        $b:B box = null;
                        return $t:T.parseLong($s:S);
                        """)
                    .codeArguments(
                        new MethodCodeStringPlaceholder("l", "count"),
                        new MethodCodeTypePlaceholder("b", TypeNamePrimitive.INT),
                        new MethodCodeTypePlaceholder("t", TypeName.of(Long.class)),
                        new MethodCodeStringPlaceholder("s", "42"))
                    .build())
            .build();
    GenerationTargetClassDto classDef = baseClass("TemplateClass").method(method).build();

    String source = generate(backend, classDef);
    assertCompiles(classDef, source);
    assertNormalizedContent(
        source,
        """
        public long parse() {
          int count = 0;
          Integer box = null;
          return Long.parseLong("42");
        }""");
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void superTypeAndInterfacesCompile(TestBackendProvider backend) throws Exception {
    GenerationTargetClassDto classDef =
        baseClass("DerivedClass")
            .superType(new TypeNameGeneric(java.util.ArrayList.class, String.class))
            .interfaces(
                new LinkedHashSet<>(
                    List.of(
                        new InterfaceName("java.io", "Serializable"),
                        new InterfaceName("java.lang", "Cloneable"))))
            .build();

    String source = generate(backend, classDef);
    assertCompiles(classDef, source);
    assertNormalizedContent(
        source,
        """
        public class DerivedClass extends java.util.ArrayList<String> implements java.io.Serializable, Cloneable {
        }""");
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void staticImportsAndStaticFactoryCompile(TestBackendProvider backend) throws Exception {
    ClassFieldDto field =
        ClassFieldDtoBuilder.create()
            .fieldName("initial")
            .fieldType(new TypeNameGeneric(List.class, String.class))
            .visibility(AccessModifier.PRIVATE)
            .literalInitializer(
                """
                emptyList()
                """)
            .build();

    MethodDto factory =
        MethodDtoBuilder.create()
            .methodName("of")
            .returnType(TypeNamePrimitive.INT)
            .modifier(AccessModifier.PUBLIC)
            .isStatic(true)
            .code(
                """
                return names.length;
                """)
            .parameter(param("names", new TypeNameArray(TypeName.of(String.class))))
            .build();
    GenerationTargetClassDto classDef =
        baseClass("FactoryClass")
            .imports(new StaticImport(TypeName.of(java.util.Collections.class), "emptyList"))
            .classField(field)
            .method(factory)
            .build();

    String source = generate(backend, classDef);
    assertCompiles(classDef, source);
    assertNormalizedContent(
        source,
        """
        import static java.util.Collections.emptyList;
        """,
        """
        private java.util.List<String> initial = emptyList();
        """,
        """
        public static int of(String... names) {
          return names.length;
        }
        """);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("backends")
  void javadocIsEmittedForClassAndMembers(TestBackendProvider backend) throws Exception {
    var javadoc =
        JavadocDtoBuilder.create()
            .description("Echoes the value.")
            .param("value", "the input")
            .returns("the echoed value")
            .build();
    MethodDto method =
        MethodDtoBuilder.create()
            .methodName("echo")
            .returnType(TypeName.of(String.class))
            .modifier(AccessModifier.PUBLIC)
            .javadoc(javadoc)
            .code(
                """
                return value;
                """)
            .parameter(param("value", TypeName.of(String.class)))
            .build();
    GenerationTargetClassDto classDef =
        baseClass("DocumentedClass")
            .classJavadoc(
                JavadocDtoBuilder.create().description("Documented conformance class.").build())
            .method(method)
            .build();

    String source = generate(backend, classDef);
    assertCompiles(classDef, source);
    assertNormalizedContent(
        source,
        """
        /**
         * Documented conformance class.
         */
        public class DocumentedClass {
          /**
           * Echoes the value.
           * @param value the input
           * @return the echoed value
           */
          public String echo(String value) {
            return value;
          }
        }
        """);
  }

  /** Generates {@code classDef} through {@code provider}'s backend and returns the source text. */
  private String generate(TestBackendProvider provider, GenerationTargetClassDto classDef)
      throws CodeGenerationException {
    TestingGenerationEnvironment env = TestingGenerationEnvironment.create();
    CodegenBackend backend = provider.create(env, env.getLogger());
    backend.generator().generateClass(classDef, backend.formatterFor(FormattingMode.NONE));
    return env.generatedSource();
  }

  /**
   * Compiles {@code source} with the JDK compiler on the test classpath; fails when javac reports
   * an error.
   */
  private void assertCompiles(GenerationTargetClassDto classDef, String source) throws IOException {
    String qualifiedName = classDef.getTypeName().getFullQualifiedName();
    Path sourceFile = WORK_DIR.resolve("%s.java".formatted(qualifiedName.replace('.', '/')));
    Files.createDirectories(sourceFile.getParent());
    Files.writeString(sourceFile, source, StandardCharsets.UTF_8);
    Path classes = Files.createDirectories(WORK_DIR.resolve("classes"));

    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    try (StandardJavaFileManager fileManager =
        compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
      boolean ok =
          compiler
              .getTask(
                  null,
                  fileManager,
                  diagnostics,
                  List.of(
                      "-proc:none",
                      "--release",
                      "17",
                      "-classpath",
                      System.getProperty("java.class.path"),
                      "-d",
                      classes.toString()),
                  null,
                  fileManager.getJavaFileObjects(sourceFile))
              .call();
      assertTrue(
          ok,
          () ->
              """
              generated source for %s must compile:
              %s
              --- source ---
              %s"""
                  .formatted(
                      qualifiedName,
                      diagnostics.getDiagnostics().stream()
                          .map(Object::toString)
                          .collect(Collectors.joining("\n")),
                      source));
    }
  }

  /**
   * Collapses legal qualification variance out of generated source: imported types are expanded to
   * qualified names and unshadowed {@code java.lang} references are shortened. Types that lose a
   * simple-name collision stay qualified, which keeps the collision-binding checks intact. Variance
   * in which colliding type wins the import is deterministic per backend and out of scope.
   *
   * @param source generated Java source
   * @return source with equivalent type spellings normalized
   */
  static String normalizeQualificationVariance(String source) {
    // Expand imported types without changing qualified collision losers.
    Map<String, String> simpleToFq = new LinkedHashMap<>();
    java.util.regex.Matcher importStatement =
        java.util.regex.Pattern.compile("import\\s+([\\w.]+)\\s*;").matcher(source);
    StringBuilder body = new StringBuilder();
    while (importStatement.find()) {
      String fq = importStatement.group(1);
      if (!fq.substring(0, fq.lastIndexOf('.')).equals("java.lang")) {
        simpleToFq.putIfAbsent(fq.substring(fq.lastIndexOf('.') + 1), fq);
      }
      importStatement.appendReplacement(body, "");
    }
    importStatement.appendTail(body);
    java.util.regex.Matcher javaLangType =
        java.util.regex.Pattern.compile("(?<![\\w.])java\\.lang\\.([A-Z][\\w$]*)")
            .matcher(body.toString());
    StringBuilder javaLangNormalized = new StringBuilder();
    while (javaLangType.find()) {
      String simpleName = javaLangType.group(1);
      javaLangType.appendReplacement(
          javaLangNormalized,
          java.util.regex.Matcher.quoteReplacement(
              simpleToFq.containsKey(simpleName) ? javaLangType.group() : simpleName));
    }
    javaLangType.appendTail(javaLangNormalized);
    String result = javaLangNormalized.toString();
    // longest simple names first so overlapping suffixes are not partially rewritten;
    // a leading dot means the occurrence is already owner-qualified and stays untouched
    List<Map.Entry<String, String>> entries = new ArrayList<>(simpleToFq.entrySet());
    entries.sort((left, right) -> right.getKey().length() - left.getKey().length());
    for (Map.Entry<String, String> entry : entries) {
      result =
          result.replaceAll(
              "(?<![\\w.])%s\\b".formatted(entry.getKey()),
              java.util.regex.Matcher.quoteReplacement(entry.getValue()));
    }
    return result;
  }

  /**
   * Asserts semantic content of generated source independent of legal qualification variance: the
   * source is normalized with {@link #normalizeQualificationVariance(String)} first, so the
   * expectations are written in fully qualified canonical form, one fragment per member so that
   * member ordering stays free.
   *
   * @param source generated Java source
   * @param expectedBlocks expected content blocks
   */
  private static void assertNormalizedContent(String source, String... expectedBlocks) {
    assertContaining(normalizeQualificationVariance(source), expectedBlocks);
  }

  private static GenerationTargetClassDtoBuilder baseClass(String simpleName) {
    return GenerationTargetClassDtoBuilder.create()
        .typeName(new TypeName(PACKAGE, simpleName))
        .classAccessModifier(AccessModifier.PUBLIC)
        .formattingMode(FormattingMode.NONE);
  }

  private static ClassFieldDto field(String name, TypeName type) {
    return ClassFieldDtoBuilder.create()
        .fieldName(name)
        .fieldType(type)
        .visibility(AccessModifier.PRIVATE)
        .build();
  }

  private static MethodParameterDto param(String name, TypeName type) {
    return MethodParameterDtoBuilder.create().parameterName(name).parameterTypeName(type).build();
  }
}
