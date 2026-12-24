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
package org.javahelpers.simple.builders.processor;

import static com.google.testing.compile.CompilationSubject.assertThat;
import static org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils.compile;
import static org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils.loadGeneratedSource;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.testing.compile.Compilation;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javax.tools.JavaFileObject;
import org.javahelpers.codegen.testing.ProcessorAsserts;
import org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Explicit property mapping and Optional getters in copy construction. */
class BuilderPropertyTest {

  /** Optional getters are unwrapped into initial values, with empty meaning unset. */
  @Test
  void optionalGetterIsCopied() {
    Compilation compilation =
        compile(
            ProcessorTestUtils.simpleBuilderClass(
                "test",
                "OptionalGetterDto",
                """
                    private String value;
                    public java.util.Optional<String> getValue() { return java.util.Optional.ofNullable(value); }
                    public void setValue(String value) { this.value = value; }
                """));

    assertThat(compilation).succeededWithoutWarnings();
    ProcessorAsserts.assertContaining(
        loadGeneratedSource(compilation, "OptionalGetterDtoBuilder"),
        """
        this.value = initialValueOf(instance.getValue());""");
  }

  /** Runtime copy fidelity: an Optional-carrying getter preserves the value through the copy. */
  @Test
  void optionalGetterCopyPreservesValueAtRuntime() throws Exception {
    ClassLoader loader =
        ProcessorTestUtils.compileToClassLoader(
            ProcessorTestUtils.forSource(
                """
                package test;
                import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
                @SimpleBuilder
                public class OptionalCopyDto implements OptionalCopyDtoBuilder.With {
                    private String value;
                    public java.util.Optional<String> getValue() { return java.util.Optional.ofNullable(value); }
                    public void setValue(String value) { this.value = value; }
                }
                """));

    Class<?> dtoClass = loader.loadClass("test.OptionalCopyDto");
    Object dto = dtoClass.getConstructor().newInstance();
    dtoClass.getMethod("setValue", String.class).invoke(dto, "kept");
    Class<?> builderClass = loader.loadClass("test.OptionalCopyDtoBuilder");
    Object builder = builderClass.getConstructor(dtoClass).newInstance(dto);
    Object copy = builderClass.getMethod("build").invoke(builder);

    assertEquals(
        java.util.Optional.of("kept"),
        dtoClass.getMethod("getValue").invoke(copy),
        () -> "copied instance lost the Optional-carried value");
    assertWithCopies(dto, "getValue", Optional.of("kept"));
  }

  /** Runtime copy fidelity: inherited generic Optional getters copy the substituted value. */
  @Test
  void inheritedGenericOptionalGetterCopyPreservesValueAtRuntime() throws Exception {
    ClassLoader loader =
        ProcessorTestUtils.compileToClassLoader(
            ProcessorTestUtils.forSource(
                """
                package test;
                public class Base<T> {
                  protected T value;
                  public java.util.Optional<T> getValue() { return java.util.Optional.ofNullable(value); }
                }
                """),
            ProcessorTestUtils.forSource(
                """
                package test;
                import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
                @SimpleBuilder
                public class ChildDto extends Base<String> implements ChildDtoBuilder.With {
                  public void setValue(String value) { this.value = value; }
                }
                """));

    Class<?> dtoClass = loader.loadClass("test.ChildDto");
    Object dto = dtoClass.getConstructor().newInstance();
    dtoClass.getMethod("setValue", String.class).invoke(dto, "kept");
    Class<?> builderClass = loader.loadClass("test.ChildDtoBuilder");
    Object builder = builderClass.getConstructor(dtoClass).newInstance(dto);
    Object copy = builderClass.getMethod("build").invoke(builder);

    assertEquals(
        java.util.Optional.of("kept"),
        dtoClass.getMethod("getValue").invoke(copy),
        () -> "inherited generic Optional getter lost the value during copy");
    assertWithCopies(dto, "getValue", Optional.of("kept"));
  }

  /**
   * Regression for issue #505: an inherited generic setter must be scanned with the receiver's
   * substituted type — before the fix the type variable leaked into the builder, which did not
   * compile at all.
   */
  @Test
  void inheritedGenericSetterCompilesWithSubstitutedType() throws Exception {
    ClassLoader loader =
        ProcessorTestUtils.compileToClassLoader(
            ProcessorTestUtils.forSource(
                """
                package test;
                public class SetterBase<T> {
                  protected T value;
                  public void setValueRaw(T value) { this.value = value; }
                  public T getValueRaw() { return value; }
                }
                """),
            ProcessorTestUtils.forSource(
                """
                package test;
                import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
                @SimpleBuilder
                public class SetterChildDto extends SetterBase<String> implements SetterChildDtoBuilder.With {
                }
                """));

    Class<?> builderClass = loader.loadClass("test.SetterChildDtoBuilder");
    // the builder method must take the substituted String, not the type variable T
    builderClass.getMethod("valueRaw", String.class);
    // and the copy constructor path must copy the inherited property end-to-end
    Class<?> dtoClass = loader.loadClass("test.SetterChildDto");
    Object dto = dtoClass.getConstructor().newInstance();
    dtoClass.getMethod("setValueRaw", Object.class).invoke(dto, "kept");
    Object builder = builderClass.getConstructor(dtoClass).newInstance(dto);
    Object copy = builderClass.getMethod("build").invoke(builder);
    assertEquals(
        "kept",
        dtoClass.getMethod("getValueRaw").invoke(copy),
        "inherited generic setter property lost the value during copy");
  }

  /** Runtime copy fidelity: an explicitly mapped getter feeds the constructor property. */
  @Test
  void explicitMappingCopyPreservesValueAtRuntime() throws Exception {
    ClassLoader loader =
        ProcessorTestUtils.compileToClassLoader(
            ProcessorTestUtils.forSource(
                """
                package test;
                import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
                import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
                @SimpleBuilder
                public class MappedCopyDto implements MappedCopyDtoBuilder.With {
                  private final String parameterTypeName;
                  public MappedCopyDto(String parameterTypeName) { this.parameterTypeName = parameterTypeName; }
                  @BuilderProperty("parameterTypeName")
                  public String getParameterType() { return parameterTypeName; }
                }
                """));

    Class<?> dtoClass = loader.loadClass("test.MappedCopyDto");
    Object dto = dtoClass.getConstructor(String.class).newInstance("kept");
    Class<?> builderClass = loader.loadClass("test.MappedCopyDtoBuilder");
    Object builder = builderClass.getConstructor(dtoClass).newInstance(dto);
    Object copy = builderClass.getMethod("build").invoke(builder);

    assertEquals(
        "kept",
        dtoClass.getMethod("getParameterType").invoke(copy),
        () -> "copied instance lost the mapped constructor property");
    assertWithCopies(dto, "getParameterType", "kept");
  }

  /** Properties whose type itself is Optional keep the existing direct copy. */
  @Test
  void optionalPropertyIsCopiedDirectly() {
    Compilation compilation =
        compile(
            ProcessorTestUtils.simpleBuilderClass(
                "test",
                "OptionalPropertyDto",
                """
                    private java.util.Optional<String> value = java.util.Optional.empty();
                    public java.util.Optional<String> getValue() { return value; }
                    public void setValue(java.util.Optional<String> value) { this.value = value; }
                """));

    assertThat(compilation).succeededWithoutWarnings();
    String generated = loadGeneratedSource(compilation, "OptionalPropertyDtoBuilder");
    ProcessorAsserts.assertContaining(
        generated,
        """
        this.value = initialValue(instance.getValue());""");
    ProcessorAsserts.assertNotContaining(
        generated,
        """
        initialValueOf(instance.getValue())""");
  }

  /** An annotated getter can use a different method name than the constructor property. */
  @Test
  void explicitGetterMappingIsCopied() {
    JavaFileObject source =
        ProcessorTestUtils.forSource(
            """
            package test;
            import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
            import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
            @SimpleBuilder
            public class MappedDto {
              private final String parameterTypeName;
              public MappedDto(String parameterTypeName) { this.parameterTypeName = parameterTypeName; }
              @BuilderProperty("parameterTypeName")
              public String getParameterType() { return parameterTypeName; }
            }
            """);

    Compilation compilation = compile(source);

    assertThat(compilation).succeededWithoutWarnings();
    ProcessorAsserts.assertContaining(
        loadGeneratedSource(compilation, "MappedDtoBuilder"),
        """
        this.parameterTypeName = initialValue(instance.getParameterType());""");
  }

  /** An annotated setter may use a non-JavaBeans method name. */
  @Test
  void explicitSetterMappingCreatesProperty() {
    Compilation compilation =
        compile(
            ProcessorTestUtils.simpleBuilderClass(
                "test",
                "ExplicitSetterDto",
                """
                    private String value;
                    public String getValue() { return value; }
                    @org.javahelpers.simple.builders.core.annotations.BuilderProperty("value")
                    public void value(String value) { this.value = value; }
                """));

    assertThat(compilation).succeededWithoutWarnings();
    ProcessorAsserts.assertContaining(
        loadGeneratedSource(compilation, "ExplicitSetterDtoBuilder"),
        """
        public ExplicitSetterDtoBuilder value(String value)""");
  }

  /** A mapped getter with an incompatible shape is a compile error. */
  @Test
  void invalidExplicitGetterIsError() {
    Compilation compilation =
        compile(
            ProcessorTestUtils.simpleBuilderClass(
                "test",
                "InvalidMappedDto",
                """
                    private String value;
                    public String getValue() { return value; }
                    public void setValue(String value) { this.value = value; }
                    @org.javahelpers.simple.builders.core.annotations.BuilderProperty("value")
                    public int wrongValue() { return 1; }
                """));

    assertThat(compilation).failed();
    assertThat(compilation)
        .hadErrorContaining("Getter mapped to builder property 'value' returns int");
  }

  /** A mapped getter without writable state produces a warning. */
  @Test
  void unmatchedExplicitGetterWarns() {
    Compilation compilation =
        compile(
            ProcessorTestUtils.simpleBuilderClass(
                "test",
                "UnmatchedMappedDto",
                """
                    @org.javahelpers.simple.builders.core.annotations.BuilderProperty("missing")
                    public String getMissing() { return ""; }
                """));

    assertThat(compilation).succeeded();
    assertThat(compilation).hadWarningContaining("no writable property with that name exists");
  }

  /** Duplicate explicit setters for one property are a compile error. */
  @Test
  void duplicateExplicitSettersAreError() {
    Compilation compilation =
        compile(
            ProcessorTestUtils.simpleBuilderClass(
                "test",
                "DuplicateSetterDto",
                """
                    private String value;
                    @org.javahelpers.simple.builders.core.annotations.BuilderProperty("value")
                    public void first(String value) { this.value = value; }
                    @org.javahelpers.simple.builders.core.annotations.BuilderProperty("value")
                    public void second(String value) { this.value = value; }
                """));

    assertThat(compilation).failed();
    assertThat(compilation)
        .hadErrorContaining("Multiple setters are mapped to builder property 'value'");
  }

  /** An explicit setter for a constructor property warns because the constructor wins. */
  @Test
  void constructorPropertyWinsWithWarning() {
    JavaFileObject source =
        ProcessorTestUtils.forSource(
            """
            package test;
            import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
            import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
            @SimpleBuilder
            public class ConstructorConflictDto {
              private final String value;
              public ConstructorConflictDto(String value) { this.value = value; }
              public String getValue() { return value; }
              @BuilderProperty("value")
              public void setValue(String value) { }
            }
            """);

    Compilation compilation = compile(source);

    assertThat(compilation).succeeded();
    assertThat(compilation).hadWarningContaining("the constructor parameter wins");
  }

  /** An annotated constructor parameter determines the builder-property name. */
  @Test
  void explicitConstructorParameterMapping() {
    JavaFileObject source =
        ProcessorTestUtils.forSource(
            """
            package test;
            import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
            import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
            @SimpleBuilder
            public class MappedConstructorDto {
              private final String internal;
              public MappedConstructorDto(@BuilderProperty("value") String internal) { this.internal = internal; }
              @BuilderProperty("value")
              public String getInternal() { return internal; }
            }
            """);

    Compilation compilation = compile(source);

    assertThat(compilation).succeededWithoutWarnings();
    String generated = loadGeneratedSource(compilation, "MappedConstructorDtoBuilder");
    ProcessorAsserts.assertContaining(
        generated,
        """
        public MappedConstructorDtoBuilder value(String value)""",
        """
        this.value = initialValue(instance.getInternal());""",
        """
        new MappedConstructorDto(this.value.value())""");
  }

  /** No-op copy: building from an unchanged instance reproduces the same property values. */
  @Test
  void noOpCopyPreservesAllValuesAtRuntime() throws Exception {
    ClassLoader loader =
        ProcessorTestUtils.compileToClassLoader(
            ProcessorTestUtils.forSource(
                """
                package test;
                import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
                @SimpleBuilder
                public class NoOpCopyDto implements NoOpCopyDtoBuilder.With {
                    private String value;
                    private int count;
                    public String getValue() { return value; }
                    public void setValue(String value) { this.value = value; }
                    public int getCount() { return count; }
                    public void setCount(int count) { this.count = count; }
                }
                """));

    Class<?> dtoClass = loader.loadClass("test.NoOpCopyDto");
    Object dto = dtoClass.getConstructor().newInstance();
    dtoClass.getMethod("setValue", String.class).invoke(dto, "kept");
    dtoClass.getMethod("setCount", int.class).invoke(dto, 7);
    Class<?> builderClass = loader.loadClass("test.NoOpCopyDtoBuilder");
    Object builder = builderClass.getConstructor(dtoClass).newInstance(dto);
    Object copy = builderClass.getMethod("build").invoke(builder);

    assertEquals("kept", dtoClass.getMethod("getValue").invoke(copy));
    assertEquals(7, dtoClass.getMethod("getCount").invoke(copy));
    assertWithCopies(dto, "getValue", "kept");
    assertWithCopies(dto, "getCount", 7);
  }

  /** Empty Optional getters leave the real builder default active. */
  @Test
  void emptyOptionalGetterFallsBackToUnsetAtRuntime() throws Exception {
    ClassLoader loader =
        ProcessorTestUtils.compileToClassLoader(
            ProcessorTestUtils.forSource(
                """
                package test;
                import org.javahelpers.simple.builders.core.annotations.Default;
                import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
                @SimpleBuilder
                public class EmptyOptionalDto implements EmptyOptionalDtoBuilder.With {
                    @Default("fallback") private String value;
                    public java.util.Optional<String> getValue() { return java.util.Optional.ofNullable(value); }
                    public void setValue(String value) { this.value = value; }
                }
                """));

    Class<?> dtoClass = loader.loadClass("test.EmptyOptionalDto");
    Object dto = dtoClass.getConstructor().newInstance();
    Class<?> builderClass = loader.loadClass("test.EmptyOptionalDtoBuilder");
    Object builder = builderClass.getConstructor(dtoClass).newInstance(dto);
    Object copy = builderClass.getMethod("build").invoke(builder);

    assertEquals(
        java.util.Optional.of("fallback"),
        dtoClass.getMethod("getValue").invoke(copy),
        () -> "empty Optional getter must fall back to unset instead of failing the copy");
    assertWithCopies(dto, "getValue", Optional.of("fallback"));
  }

  /** A private explicit getter mapping is rejected: inaccessible from the builder package. */
  @Test
  void privateExplicitGetterMappingIsRejected() {
    Compilation compilation =
        compile(
            ProcessorTestUtils.forSource(
                """
                package test;
                import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
                import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
                @SimpleBuilder
                public class PrivateGetterDto {
                  private final String value;
                  public PrivateGetterDto(String value) { this.value = value; }
                  @BuilderProperty("value")
                  private String getValue() { return value; }
                  public void setValue(String value) { }
                }
                """));

    assertThat(compilation).failed();
    assertThat(compilation).hadErrorContaining("not accessible from the builder package");
  }

  /** A protected explicit getter in another package is rejected as inaccessible. */
  @Test
  void crossPackageProtectedGetterMappingIsRejected() {
    Compilation compilation =
        compile(
            ProcessorTestUtils.forSource(
                """
                package base;
                import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
                public class ProtectedBase {
                  @BuilderProperty("value")
                  protected String getValue() { return "x"; }
                }
                """),
            ProcessorTestUtils.forSource(
                """
                package test;
                import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
                @SimpleBuilder
                public class CrossPackageDto extends base.ProtectedBase {
                  private String value;
                  public void setValue(String value) { this.value = value; }
                }
                """));

    assertThat(compilation).failed();
    assertThat(compilation).hadErrorContaining("not accessible from the builder package");
  }

  /** An ignored duplicate setter mapping does not trigger the duplicate validation error. */
  @Test
  void ignoredDuplicateSetterMappingIsAccepted() {
    Compilation compilation =
        compile(
            ProcessorTestUtils.simpleBuilderClass(
                "test",
                "IgnoredDuplicateDto",
                """
                    private String value;
                    public String getValue() { return value; }
                    @org.javahelpers.simple.builders.core.annotations.BuilderProperty("value")
                    public void setValue(String value) { this.value = value; }
                    @org.javahelpers.simple.builders.core.annotations.IgnoreInBuilder
                    @org.javahelpers.simple.builders.core.annotations.BuilderProperty("value")
                    public void setValue(Object value) { }
                """));

    assertThat(compilation).succeededWithoutWarnings();
  }

  private static void assertWithCopies(Object original, String getter, Object expected)
      throws Exception {
    Class<?> type = original.getClass();
    Object copy =
        type.getMethod("with", Consumer.class).invoke(original, (Consumer<Object>) ignored -> {});
    Object builder = type.getMethod("with").invoke(original);
    Object built = builder.getClass().getMethod("build").invoke(builder);
    for (Object result : List.of(copy, built)) {
      assertEquals(expected, type.getMethod(getter).invoke(result));
    }
  }

  @ParameterizedTest
  @MethodSource("invalidExplicitMappings")
  void invalidExplicitMappingsAreDiagnosed(String members, String diagnostic) {
    Compilation compilation =
        compile(
            ProcessorTestUtils.forSource(
                """
        package test;
        import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
        import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
        @SimpleBuilder
        public class InvalidMappingDto {
          public void setValue(String value) {}
          %s
        }
        """
                    .formatted(members)));
    assertThat(compilation).failed();
    assertThat(compilation).hadErrorContaining(diagnostic);
  }

  private static Stream<Arguments> invalidExplicitMappings() {
    return Stream.of(
        Arguments.of(
            """
            @BuilderProperty("value") public String first() { return ""; }
            @BuilderProperty("value") public String second() { return ""; }
            """,
            """
            Multiple getters are mapped to builder property 'value'"""),
        Arguments.of(
            """
            @BuilderProperty("value") public String read(int index) { return ""; }
            """,
            """
            Getter mapped to builder property 'value' must not declare parameters"""),
        Arguments.of(
            """
            @BuilderProperty("value") public void read() {}
            """,
            """
            @BuilderProperty methods must be one-argument void setters or parameterless getters"""),
        Arguments.of(
            """
            @BuilderProperty("value") public void write(String first, String second) {}
            """,
            """
            @BuilderProperty methods must be one-argument void setters or parameterless getters"""),
        Arguments.of(
            """
            @BuilderProperty("value") public java.util.Optional<Integer> read() { return java.util.Optional.empty(); }
            """,
            """
            expected java.lang.String or Optional<java.lang.String>"""));
  }

  @Test
  void inheritedExplicitOptionalGetterPreservesWithCopy() throws Exception {
    ClassLoader loader =
        ProcessorTestUtils.compileToClassLoader(
            ProcessorTestUtils.forSource(
                """
            package test;
            import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
            public class MappedBase<T> {
              protected T value;
              @BuilderProperty("value")
              public java.util.Optional<T> read() { return java.util.Optional.ofNullable(value); }
            }
            """),
            ProcessorTestUtils.forSource(
                """
            package test;
            import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
            @SimpleBuilder
            public class MappedChildDto extends MappedBase<String> implements MappedChildDtoBuilder.With {
              public void setValue(String value) { this.value = value; }
            }
            """));
    Class<?> type = loader.loadClass("test.MappedChildDto");
    Object original = type.getConstructor().newInstance();
    type.getMethod("setValue", String.class).invoke(original, "kept");
    assertWithCopies(original, "read", Optional.of("kept"));
  }

  @Test
  void mappedSetterUsesExplicitNameAndPreservesWithCopy() throws Exception {
    ClassLoader loader =
        ProcessorTestUtils.compileToClassLoader(
            ProcessorTestUtils.forSource(
                """
            package test;
            import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
            import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
            @SimpleBuilder
            public class RenamedDto implements RenamedDtoBuilder.With {
              private String internal;
              @BuilderProperty("value") public void write(String internal) { this.internal = internal; }
              @BuilderProperty("value") public String read() { return internal; }
            }
            """));
    Class<?> builderType = loader.loadClass("test.RenamedDtoBuilder");
    Object builder = builderType.getConstructor().newInstance();
    builderType.getMethod("value", String.class).invoke(builder, "kept");
    Object dto = builderType.getMethod("build").invoke(builder);
    assertEquals("kept", dto.getClass().getMethod("read").invoke(dto));
    assertWithCopies(dto, "read", "kept");
  }

  @Test
  void constructorMappingTakesPriorityOverConventionalSetterMetadata() {
    Compilation compilation =
        compile(
            ProcessorTestUtils.forSource(
                """
        package test;
        import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
        import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
        @SimpleBuilder
        public class RemappedConstructorDto {
          private final String value;
          public RemappedConstructorDto(String value) { this.value = value; }
          public String getValue() { return value; }
          @Deprecated @BuilderProperty("other") public void setValue(String other) {}
        }
        """));
    // the explicitly mapped write-only property 'other' cannot be copied and warns by design
    assertThat(compilation).succeeded();
    ProcessorAsserts.assertNotContaining(
        loadGeneratedSource(compilation, "RemappedConstructorDtoBuilder"),
        """
        @Deprecated
        public RemappedConstructorDtoBuilder value(String value)""");
  }

  @ParameterizedTest
  @MethodSource("blankMappings")
  void blankMappingFallsBackToAutomaticName(String mapping) {
    Compilation compilation =
        compile(
            ProcessorTestUtils.forSource(
                """
        package test;
        import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
        import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
        @SimpleBuilder
        public class BlankMappingDto {
          public BlankMappingDto(@BuilderProperty("%s") String value) {}
          public String getValue() { return ""; }
        }
        """
                    .formatted(mapping)));
    assertThat(compilation).succeededWithoutWarnings();
    ProcessorAsserts.assertContaining(
        loadGeneratedSource(compilation, "BlankMappingDtoBuilder"),
        """
        public BlankMappingDtoBuilder value(String value)""");
  }

  private static Stream<String> blankMappings() {
    return Stream.of("", "   ");
  }

  @Test
  void ignoredMappedGetterDoesNotSupplyCopyState() throws Exception {
    ClassLoader loader =
        ProcessorTestUtils.compileToClassLoader(
            ProcessorTestUtils.forSource(
                """
            package test;
            import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
            import org.javahelpers.simple.builders.core.annotations.Default;
            import org.javahelpers.simple.builders.core.annotations.IgnoreInBuilder;
            import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
            @SimpleBuilder
            public class IgnoredGetterDto implements IgnoredGetterDtoBuilder.With {
              @Default("fallback") private String value;
              public void setValue(String value) { this.value = value; }
              @BuilderProperty("value") @IgnoreInBuilder
              public String read() { return value; }
            }
            """));
    Class<?> type = loader.loadClass("test.IgnoredGetterDto");
    Object original = type.getConstructor().newInstance();
    type.getMethod("setValue", String.class).invoke(original, "not copied");
    assertWithCopies(original, "read", "fallback");
  }

  @Test
  void renamedConstructorParameterPreservesWithCopy() throws Exception {
    ClassLoader loader =
        ProcessorTestUtils.compileToClassLoader(
            ProcessorTestUtils.forSource(
                """
            package test;
            import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
            import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
            @SimpleBuilder
            public class ConstructorAliasDto implements ConstructorAliasDtoBuilder.With {
              private final String internal;
              public ConstructorAliasDto(@BuilderProperty("value") String internal) { this.internal = internal; }
              @BuilderProperty("value") public String read() { return internal; }
            }
            """));
    Class<?> builderType = loader.loadClass("test.ConstructorAliasDtoBuilder");
    Object builder = builderType.getConstructor().newInstance();
    builderType.getMethod("value", String.class).invoke(builder, "kept");
    Object dto = builderType.getMethod("build").invoke(builder);
    assertEquals("kept", dto.getClass().getMethod("read").invoke(dto));
    assertWithCopies(dto, "read", "kept");
  }
}
