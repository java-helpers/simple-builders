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

package org.javahelpers.codegen.model.declaration;

import static org.javahelpers.codegen.builders.TrackedValue.changedValue;
import static org.javahelpers.codegen.builders.TrackedValue.initialValue;
import static org.javahelpers.codegen.builders.TrackedValue.unsetValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.javahelpers.codegen.builders.IBuilderBase;
import org.javahelpers.codegen.builders.TrackedValue;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;

/**
 * Shared builder for {@link TypeDeclarationDto} names, visibility, annotations (including
 * duplicates), Javadoc, methods and nested declarations. Subclasses add kind-specific members;
 * Java-language constraints on method and field contents are validated separately.
 *
 * <h2>Example:</h2>
 *
 * <pre>{@code
 * ClassDeclarationDto result = ClassDeclarationDtoBuilder.create()
 *     .name("Sample")
 *     .visibility(AccessModifier.PUBLIC)
 *     .build();
 * }</pre>
 *
 * @param <T> the declaration type
 * @param <B> the concrete fluent builder type
 */
public abstract class AbstractTypeDeclarationDtoBuilder<
        T extends TypeDeclarationDto, B extends AbstractTypeDeclarationDtoBuilder<T, B>>
    implements IBuilderBase<T> {

  private TrackedValue<String> name = unsetValue();

  private TrackedValue<AccessModifier> visibility = unsetValue();

  private TrackedValue<JavadocDto> javadoc = unsetValue();

  private TrackedValue<List<AnnotationDto>> annotations = unsetValue();

  private TrackedValue<List<MethodDto>> methods = unsetValue();

  private TrackedValue<List<TypeDeclarationDto>> nestedTypes = unsetValue();

  /**
   * Creates an empty builder; configure required properties before building.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * new ClassDeclarationDtoBuilder();
   * }</pre>
   */
  protected AbstractTypeDeclarationDtoBuilder() {}

  /**
   * Initializes a builder from a DTO, copying collection containers but retaining references to
   * their elements.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * new ClassDeclarationDtoBuilder(ClassDeclarationDtoBuilder.create().name("Sample").build());
   * }</pre>
   *
   * @param instance the source DTO to copy
   */
  protected AbstractTypeDeclarationDtoBuilder(T instance) {
    this.name = initialValue(instance.getName());
    this.visibility = initialValue(instance.getVisibility());
    this.javadoc = initialValue(instance.getJavadoc());
    this.annotations = initialValue(new ArrayList<>(instance.getAnnotations()));
    this.methods = initialValue(new ArrayList<>(instance.getMethods()));
    this.nestedTypes = initialValue(new ArrayList<>(instance.getNestedTypes()));
  }

  /**
   * Appends one entry to annotations.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").annotation(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public B annotation(AnnotationDto value) {
    List<AnnotationDto> values = new ArrayList<>(annotations.valueOr(List.of()));
    values.add(Objects.requireNonNull(value));
    this.annotations = changedValue(values);
    return self();
  }

  /**
   * Appends annotations configured by the consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").annotation(a -> a.annotationType(Deprecated.class));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public B annotation(Consumer<AnnotationDtoBuilder> consumer) {
    AnnotationDtoBuilder builder = AnnotationDtoBuilder.create();
    consumer.accept(builder);
    return annotation(builder.build());
  }

  /**
   * Appends an annotation identified by its Java class.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").annotation(Deprecated.class);
   * }</pre>
   *
   * @param type the Java type
   * @return this builder
   */
  public B annotation(Class<?> type) {
    return annotation(AnnotationDtoBuilder.create().annotationType(type).build());
  }

  /**
   * Appends an annotation identified by its package and simple class name.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").annotation("java.lang", "Deprecated");
   * }</pre>
   *
   * @param packageName the package name
   * @param className the simple class name
   * @return this builder
   */
  public B annotation(String packageName, String className) {
    return annotation(AnnotationDtoBuilder.create().annotationType(packageName, className).build());
  }

  /**
   * Replaces annotations, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").annotations(List.of(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build()));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public B annotations(List<AnnotationDto> values) {
    this.annotations = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return self();
  }

  /**
   * Appends annotations configured by each consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").annotations(a -> a.annotationType(Deprecated.class));
   * }</pre>
   *
   * @param consumers configure the appended values
   * @return this builder
   */
  @SafeVarargs
  public final B annotations(Consumer<AnnotationDtoBuilder>... consumers) {
    for (Consumer<AnnotationDtoBuilder> consumer : consumers) {
      annotation(consumer);
    }
    return self();
  }

  /**
   * Appends a nested annotation type declaration configured by a consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").nestedAnnotationType(b -> b.name("Nested"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public B nestedAnnotationType(Consumer<AnnotationTypeDeclarationDtoBuilder> consumer) {
    AnnotationTypeDeclarationDtoBuilder builder = AnnotationTypeDeclarationDtoBuilder.create();
    consumer.accept(builder);
    return nestedType(builder.build());
  }

  /**
   * Copies configured kind-specific members into the destination declaration.
   *
   * @param result the destination declaration
   */
  protected abstract void applyKindMembers(T result);

  /**
   * Evaluates the condition once and configures this builder with the matching consumer. A null
   * false-case consumer leaves it unchanged when the condition is false.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").conditional(() -> true, b -> b.name("Enabled"));
   * }</pre>
   *
   * @param condition the condition evaluated once
   * @param trueCase configures this builder when true
   * @return this builder
   */
  public B conditional(BooleanSupplier condition, Consumer<B> trueCase) {
    return conditional(condition, trueCase, null);
  }

  /**
   * Evaluates the condition once and configures this builder with the matching consumer. A null
   * false-case consumer leaves it unchanged when the condition is false.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").conditional(() -> true, b -> b.name("Enabled"), b -> b.name("Disabled"));
   * }</pre>
   *
   * @param condition the condition evaluated once
   * @param trueCase configures this builder when true
   * @param falseCase configures this builder when false, or null
   * @return this builder
   */
  public B conditional(BooleanSupplier condition, Consumer<B> trueCase, Consumer<B> falseCase) {
    if (condition.getAsBoolean()) {
      trueCase.accept(self());
    } else if (falseCase != null) {
      falseCase.accept(self());
    }
    return self();
  }

  /**
   * Sets the declaration Javadoc.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").javadoc(JavadocDtoBuilder.create().description("A person.").build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public B javadoc(JavadocDto value) {
    this.javadoc = changedValue(value);
    return self();
  }

  /**
   * Sets the declaration Javadoc.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").javadoc(j -> j.description("A person."));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public B javadoc(Consumer<JavadocDtoBuilder> consumer) {
    JavadocDtoBuilder builder = JavadocDtoBuilder.create();
    consumer.accept(builder);
    return javadoc(builder.build());
  }

  /**
   * Sets the declaration Javadoc.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").javadoc("A person.");
   * }</pre>
   *
   * @param description the description
   * @return this builder
   */
  public B javadoc(String description) {
    return javadoc(j -> j.description(description));
  }

  /**
   * Formats the description once using String.format percent conversions and sets the Javadoc.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").javadoc("A %s at %d%%.", "person", 100);
   * }</pre>
   *
   * @param format the percent-style format string
   * @param args the format arguments
   * @return this builder
   */
  public B javadoc(String format, Object... args) {
    return javadoc(String.format(format, args));
  }

  /**
   * Appends one entry to methods.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").method(MethodDtoBuilder.create().methodName("value").returnType(String.class).build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public B method(MethodDto value) {
    List<MethodDto> values = new ArrayList<>(methods.valueOr(List.of()));
    values.add(Objects.requireNonNull(value));
    this.methods = changedValue(values);
    return self();
  }

  /**
   * Appends methods configured by the consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").method(m -> m.methodName("value").returnType(String.class));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public B method(Consumer<MethodDtoBuilder> consumer) {
    MethodDtoBuilder builder = MethodDtoBuilder.create();
    consumer.accept(builder);
    return method(builder.build());
  }

  /**
   * Replaces methods, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").methods(List.of(MethodDtoBuilder.create().methodName("value").returnType(String.class).build()));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public B methods(List<MethodDto> values) {
    this.methods = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return self();
  }

  /**
   * Appends methods configured by each consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").methods(m -> m.methodName("value").returnType(String.class));
   * }</pre>
   *
   * @param consumers configure the appended values
   * @return this builder
   */
  @SafeVarargs
  public final B methods(Consumer<MethodDtoBuilder>... consumers) {
    for (Consumer<MethodDtoBuilder> consumer : consumers) {
      method(consumer);
    }
    return self();
  }

  /**
   * Sets the simple declaration name, without a package qualifier.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").name("Person");
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public B name(String value) {
    this.name = changedValue(value);
    return self();
  }

  /**
   * Appends a nested class declaration configured by a consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").nestedClass(b -> b.name("Nested"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public B nestedClass(Consumer<ClassDeclarationDtoBuilder> consumer) {
    ClassDeclarationDtoBuilder builder = ClassDeclarationDtoBuilder.create();
    consumer.accept(builder);
    return nestedType(builder.build());
  }

  /**
   * Appends a nested enum declaration configured by a consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").nestedEnum(b -> b.name("Nested"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public B nestedEnum(Consumer<EnumDeclarationDtoBuilder> consumer) {
    EnumDeclarationDtoBuilder builder = EnumDeclarationDtoBuilder.create();
    consumer.accept(builder);
    return nestedType(builder.build());
  }

  /**
   * Appends a nested interface declaration configured by a consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").nestedInterface(b -> b.name("Nested"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public B nestedInterface(Consumer<InterfaceDeclarationDtoBuilder> consumer) {
    InterfaceDeclarationDtoBuilder builder = InterfaceDeclarationDtoBuilder.create();
    consumer.accept(builder);
    return nestedType(builder.build());
  }

  /**
   * Appends a nested record declaration configured by a consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").nestedRecord(b -> b.name("Nested"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public B nestedRecord(Consumer<RecordDeclarationDtoBuilder> consumer) {
    RecordDeclarationDtoBuilder builder = RecordDeclarationDtoBuilder.create();
    consumer.accept(builder);
    return nestedType(builder.build());
  }

  /**
   * Appends one entry to nested declarations.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").nestedType(ClassDeclarationDtoBuilder.create().name("Nested").build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public B nestedType(TypeDeclarationDto value) {
    List<TypeDeclarationDto> values = new ArrayList<>(nestedTypes.valueOr(List.of()));
    values.add(Objects.requireNonNull(value));
    this.nestedTypes = changedValue(values);
    return self();
  }

  /**
   * Replaces nested declarations, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").nestedTypes(List.of(ClassDeclarationDtoBuilder.create().name("Nested").build()));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public B nestedTypes(List<TypeDeclarationDto> values) {
    this.nestedTypes = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return self();
  }

  /**
   * Creates an empty declaration of the concrete kind.
   *
   * @return a new declaration
   */
  protected abstract T newDeclaration();

  /**
   * Returns the concrete builder for fluent chaining.
   *
   * @return this builder
   */
  protected abstract B self();

  /**
   * Sets declaration visibility; Java nesting rules are validated separately.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").visibility(AccessModifier.PUBLIC);
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public B visibility(AccessModifier value) {
    this.visibility = changedValue(value);
    return self();
  }

  /**
   * Builds a new DTO from the configured values without changing the builder.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").build();
   * }</pre>
   *
   * @return the newly built DTO
   * @throws IllegalStateException if the name is missing or blank
   */
  @Override
  public T build() {
    if (!name.isSet() || name.valueOr(null) == null || name.value().isBlank()) {
      throw new IllegalStateException("Required field 'name' must be set before calling build()");
    }
    T result = newDeclaration();
    name.ifSet(result::setName);
    visibility.ifSet(result::setVisibility);
    javadoc.ifSet(result::setJavadoc);
    annotations.ifSet(values -> result.getAnnotations().addAll(values));
    methods.ifSet(values -> result.getMethods().addAll(values));
    nestedTypes.ifSet(values -> result.getNestedTypes().addAll(values));
    applyKindMembers(result);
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
    AbstractTypeDeclarationDtoBuilder that = (AbstractTypeDeclarationDtoBuilder) o;
    return new EqualsBuilder()
        .append(name, that.name)
        .append(visibility, that.visibility)
        .append(javadoc, that.javadoc)
        .append(annotations, that.annotations)
        .append(methods, that.methods)
        .append(nestedTypes, that.nestedTypes)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(name)
        .append(visibility)
        .append(javadoc)
        .append(annotations)
        .append(methods)
        .append(nestedTypes)
        .toHashCode();
  }

  /**
   * Returns a diagnostic representation of the tracked builder state using the default
   * ToStringBuilder style.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").toString();
   * }</pre>
   *
   * @return the diagnostic representation
   */
  @Override
  public String toString() {
    return new ToStringBuilder(this)
        .append("name", name)
        .append("visibility", visibility)
        .append("javadoc", javadoc)
        .append("annotations", annotations)
        .append("methods", methods)
        .append("nestedTypes", nestedTypes)
        .toString();
  }
}
