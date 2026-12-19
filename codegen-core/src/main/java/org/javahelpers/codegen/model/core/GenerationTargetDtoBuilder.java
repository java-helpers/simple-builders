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

package org.javahelpers.codegen.model.core;

import static org.javahelpers.codegen.builders.TrackedValue.changedValue;
import static org.javahelpers.codegen.builders.TrackedValue.initialValue;
import static org.javahelpers.codegen.builders.TrackedValue.unsetValue;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.javahelpers.codegen.builders.IBuilderBase;
import org.javahelpers.codegen.builders.TrackedValue;
import org.javahelpers.codegen.enums.FormattingMode;
import org.javahelpers.codegen.model.declaration.AnnotationTypeDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.EnumDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.InterfaceDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.RecordDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * Builder for {@link GenerationTargetDto}.
 *
 * <p>Supports a package, imports (including static imports), a formatting mode and exactly one
 * top-level class, interface, enum, record or annotation declaration. Configure members on the
 * declaration builder.
 *
 * <h2>Example:</h2>
 *
 * <pre>{@code
 * GenerationTargetDto result = GenerationTargetDtoBuilder.create()
 *     .packageName("com.example")
 *     .classDeclaration(c -> c
 *         .name("Person")
 *         .visibility(AccessModifier.PUBLIC))
 *     .build();
 *
 * GenerationTargetDto interfaceTarget = GenerationTargetDtoBuilder.create()
 *     .packageName("com.example")
 *     .interfaceDeclaration(i -> i
 *         .name("Greeting")
 *         .visibility(AccessModifier.PUBLIC))
 *     .build();
 *
 * GenerationTargetDto enumTarget = GenerationTargetDtoBuilder.create()
 *     .packageName("com.example")
 *     .enumDeclaration(e -> e
 *         .name("Speed")
 *         .visibility(AccessModifier.PUBLIC)
 *         .constant("FAST"))
 *     .build();
 *
 * GenerationTargetDto recordTarget = GenerationTargetDtoBuilder.create()
 *     .packageName("com.example")
 *     .recordDeclaration(r -> r
 *         .name("Point")
 *         .visibility(AccessModifier.PUBLIC)
 *         .component(c -> c.fieldName("x").fieldType(int.class)))
 *     .build();
 *
 * GenerationTargetDto annotationTarget = GenerationTargetDtoBuilder.create()
 *     .packageName("com.example")
 *     .annotationTypeDeclaration(a -> a
 *         .name("Meta")
 *         .visibility(AccessModifier.PUBLIC))
 *     .build();
 * }</pre>
 */
public final class GenerationTargetDtoBuilder implements IBuilderBase<GenerationTargetDto> {

  private TrackedValue<String> packageName = unsetValue();

  private TrackedValue<Set<ImportStatement>> imports = unsetValue();

  private TrackedValue<TypeDeclarationDto> declaration = unsetValue();

  private TrackedValue<FormattingMode> formattingMode = unsetValue();

  /**
   * Creates a new empty builder.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create();
   * }</pre>
   *
   * @return a new builder
   */
  public static GenerationTargetDtoBuilder create() {
    return new GenerationTargetDtoBuilder();
  }

  /**
   * Creates an empty builder; configure required properties before building.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * new GenerationTargetDtoBuilder();
   * }</pre>
   */
  public GenerationTargetDtoBuilder() {}

  /**
   * Initializes a builder from a DTO, copying collection containers but retaining references to
   * their elements.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * new GenerationTargetDtoBuilder(GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).build());
   * }</pre>
   *
   * @param instance the source DTO to copy
   */
  public GenerationTargetDtoBuilder(GenerationTargetDto instance) {
    packageName = initialValue(instance.getPackageName());
    imports = initialValue(new LinkedHashSet<>(instance.getImports()));
    declaration = initialValue(instance.getDeclaration());
    formattingMode = initialValue(instance.getFormattingMode());
  }

  /**
   * Evaluates the condition once and configures this builder with the matching consumer. A null
   * false-case consumer leaves it unchanged when the condition is false.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).conditional(() -> true, b -> b.packageName("com.example"));
   * }</pre>
   *
   * @param condition the condition evaluated once
   * @param trueCase configures this builder when true
   * @return this builder
   */
  public GenerationTargetDtoBuilder conditional(
      BooleanSupplier condition, Consumer<GenerationTargetDtoBuilder> trueCase) {
    return conditional(condition, trueCase, null);
  }

  /**
   * Evaluates the condition once and configures this builder with the matching consumer. A null
   * false-case consumer leaves it unchanged when the condition is false.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).conditional(() -> true, b -> b.packageName("com.example"), b -> b.packageName("com.example.other"));
   * }</pre>
   *
   * @param condition the condition evaluated once
   * @param trueCase configures this builder when true
   * @param falseCase configures this builder when false, or null
   * @return this builder
   */
  public GenerationTargetDtoBuilder conditional(
      BooleanSupplier condition,
      Consumer<GenerationTargetDtoBuilder> trueCase,
      Consumer<GenerationTargetDtoBuilder> falseCase) {
    if (condition.getAsBoolean()) {
      trueCase.accept(this);
    } else if (falseCase != null) {
      falseCase.accept(this);
    }
    return this;
  }

  /**
   * Replaces the top-level annotation type declaration configured by a consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).annotationTypeDeclaration(b -> b.name("Nested"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public GenerationTargetDtoBuilder annotationTypeDeclaration(
      Consumer<AnnotationTypeDeclarationDtoBuilder> consumer) {
    AnnotationTypeDeclarationDtoBuilder builder = AnnotationTypeDeclarationDtoBuilder.create();
    consumer.accept(builder);
    return declaration(builder.build());
  }

  /**
   * Replaces the top-level class declaration configured by a consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).classDeclaration(b -> b.name("Nested"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public GenerationTargetDtoBuilder classDeclaration(
      Consumer<ClassDeclarationDtoBuilder> consumer) {
    ClassDeclarationDtoBuilder builder = ClassDeclarationDtoBuilder.create();
    consumer.accept(builder);
    return declaration(builder.build());
  }

  /**
   * Sets the single top-level declaration, replacing any previous declaration.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).declaration(ClassDeclarationDtoBuilder.create().name("Person").build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public GenerationTargetDtoBuilder declaration(TypeDeclarationDto value) {
    declaration = changedValue(Objects.requireNonNull(value));
    return this;
  }

  /**
   * Replaces the top-level enum declaration configured by a consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).enumDeclaration(b -> b.name("Nested"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public GenerationTargetDtoBuilder enumDeclaration(Consumer<EnumDeclarationDtoBuilder> consumer) {
    EnumDeclarationDtoBuilder builder = EnumDeclarationDtoBuilder.create();
    consumer.accept(builder);
    return declaration(builder.build());
  }

  /**
   * Replaces the top-level interface declaration configured by a consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).interfaceDeclaration(b -> b.name("Nested"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public GenerationTargetDtoBuilder interfaceDeclaration(
      Consumer<InterfaceDeclarationDtoBuilder> consumer) {
    InterfaceDeclarationDtoBuilder builder = InterfaceDeclarationDtoBuilder.create();
    consumer.accept(builder);
    return declaration(builder.build());
  }

  /**
   * Replaces the top-level record declaration configured by a consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).recordDeclaration(b -> b.name("Nested"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public GenerationTargetDtoBuilder recordDeclaration(
      Consumer<RecordDeclarationDtoBuilder> consumer) {
    RecordDeclarationDtoBuilder builder = RecordDeclarationDtoBuilder.create();
    consumer.accept(builder);
    return declaration(builder.build());
  }

  /**
   * Sets the source formatting mode requested from the backend.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).formattingMode(FormattingMode.NONE);
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public GenerationTargetDtoBuilder formattingMode(FormattingMode value) {
    formattingMode = changedValue(value);
    return this;
  }

  /**
   * Appends one entry to imports.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).importStatement(new StaticImport(TypeName.of(Math.class), "PI"));
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public GenerationTargetDtoBuilder importStatement(ImportStatement value) {
    Set<ImportStatement> values = new LinkedHashSet<>(imports.valueOr(Set.of()));
    values.add(value);
    imports = changedValue(values);
    return this;
  }

  /**
   * Adds a static import for the named member.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).importStatic(TypeName.of(Math.class), "PI");
   * }</pre>
   *
   * @param type the Java type
   * @param member the static member name
   * @return this builder
   */
  public GenerationTargetDtoBuilder importStatic(TypeName type, String member) {
    return importStatement(new StaticImport(type, member));
  }

  /**
   * Adds a static import for the named member.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).importStatic(Math.class, "PI");
   * }</pre>
   *
   * @param type the Java type
   * @param member the static member name
   * @return this builder
   */
  public GenerationTargetDtoBuilder importStatic(Class<?> type, String member) {
    return importStatic(TypeName.of(type), member);
  }

  /**
   * Adds the imports required by the supplied type.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).importType(TypeName.of(java.util.List.class));
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public GenerationTargetDtoBuilder importType(TypeName value) {
    Set<ImportStatement> values = new LinkedHashSet<>(imports.valueOr(Set.of()));
    values.addAll(ImportStatement.forType(value));
    imports = changedValue(values);
    return this;
  }

  /**
   * Adds the imports required by the supplied type.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).importType(java.util.List.class);
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public GenerationTargetDtoBuilder importType(Class<?> value) {
    return importType(TypeName.of(value));
  }

  /**
   * Replaces imports, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).imports(Set.of(new StaticImport(TypeName.of(Math.class), "PI")));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public GenerationTargetDtoBuilder imports(Set<ImportStatement> values) {
    imports = changedValue(new LinkedHashSet<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Replaces imports, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).imports(new StaticImport(TypeName.of(Math.class), "PI"));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public GenerationTargetDtoBuilder imports(ImportStatement... values) {
    return imports(new LinkedHashSet<>(Arrays.asList(values)));
  }

  /**
   * Sets the package name; an empty string selects the default package.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).packageName("com.example");
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public GenerationTargetDtoBuilder packageName(String value) {
    packageName = changedValue(Objects.requireNonNull(value));
    return this;
  }

  /**
   * Builds a new DTO from the configured values without changing the builder.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).build();
   * }</pre>
   *
   * @return the newly built DTO
   * @throws IllegalStateException if no declaration is configured
   */
  @Override
  public GenerationTargetDto build() {
    if (!declaration.isSet()) {
      throw new IllegalStateException(
          "Required field 'declaration' must be set before calling build()");
    }
    GenerationTargetDto result = new GenerationTargetDto();
    packageName.ifSet(result::setPackageName);
    imports.ifSet(values -> result.getImports().addAll(values));
    declaration.ifSet(result::setDeclaration);
    formattingMode.ifSet(result::setFormattingMode);
    return result;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    GenerationTargetDtoBuilder that = (GenerationTargetDtoBuilder) o;
    return new EqualsBuilder()
        .append(packageName, that.packageName)
        .append(imports, that.imports)
        .append(declaration, that.declaration)
        .append(formattingMode, that.formattingMode)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(packageName)
        .append(imports)
        .append(declaration)
        .append(formattingMode)
        .toHashCode();
  }

  /**
   * Returns a diagnostic representation of the tracked builder state using the default
   * ToStringBuilder style.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).toString();
   * }</pre>
   *
   * @return the diagnostic representation
   */
  @Override
  public String toString() {
    return new ToStringBuilder(this)
        .append("packageName", packageName)
        .append("imports", imports)
        .append("declaration", declaration)
        .append("formattingMode", formattingMode)
        .toString();
  }

  /**
   * Copy helpers for DTO instances implementing this interface.
   *
   * <h2>Example:</h2>
   *
   * <pre>{@code
   * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).build().with(b -> b.packageName("com.example.copy"));
   * }</pre>
   */
  public interface With {
    /**
     * Creates a builder initialized from this DTO; collection containers are copied, not their
     * elements.
     *
     * <h4>Example:</h4>
     *
     * <pre>{@code
     * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).build().with();
     * }</pre>
     *
     * @return a new builder
     */
    default GenerationTargetDtoBuilder with() {
      return new GenerationTargetDtoBuilder((GenerationTargetDto) this);
    }

    /**
     * Builds a modified copy using a builder initialized from this DTO.
     *
     * <h4>Example:</h4>
     *
     * <pre>{@code
     * GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Sample")).build().with(b -> b.packageName("com.example.copy"));
     * }</pre>
     *
     * @param consumer configures the new value
     * @return the newly built DTO
     */
    default GenerationTargetDto with(Consumer<GenerationTargetDtoBuilder> consumer) {
      GenerationTargetDtoBuilder builder = with();
      consumer.accept(builder);
      return builder.build();
    }
  }
}
