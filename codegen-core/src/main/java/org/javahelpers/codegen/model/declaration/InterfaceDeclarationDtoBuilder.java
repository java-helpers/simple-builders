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
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.javahelpers.codegen.builders.TrackedValue;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.ClassFieldDtoBuilder;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.codegen.model.type.GenericParameterDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * Builder for {@link InterfaceDeclarationDto}.
 *
 * <p>Supports generics, extended interfaces and static final initialized constant fields, plus
 * shared metadata, methods and nested types. Interfaces have no constructors or superclass.
 *
 * <h2>Example:</h2>
 *
 * <pre>{@code
 * InterfaceDeclarationDto result = InterfaceDeclarationDtoBuilder.create()
 *     .name("Sample")
 *     .visibility(AccessModifier.PUBLIC)
 *     .method(m -> m.methodName("name").returnType(String.class))
 *     .build();
 * }</pre>
 */
public final class InterfaceDeclarationDtoBuilder
    extends AbstractTypeDeclarationDtoBuilder<
        InterfaceDeclarationDto, InterfaceDeclarationDtoBuilder> {

  private TrackedValue<List<GenericParameterDto>> generics = unsetValue();

  private TrackedValue<List<InterfaceName>> extendedInterfaces = unsetValue();

  private TrackedValue<List<ClassFieldDto>> constantFields = unsetValue();

  /**
   * Creates a new empty builder.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create();
   * }</pre>
   *
   * @return a new builder
   */
  public static InterfaceDeclarationDtoBuilder create() {
    return new InterfaceDeclarationDtoBuilder();
  }

  /**
   * Creates an empty builder; configure required properties before building.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * new InterfaceDeclarationDtoBuilder();
   * }</pre>
   */
  public InterfaceDeclarationDtoBuilder() {}

  /**
   * Initializes a builder from a DTO, copying collection containers but retaining references to
   * their elements.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * new InterfaceDeclarationDtoBuilder(InterfaceDeclarationDtoBuilder.create().name("Sample").build());
   * }</pre>
   *
   * @param instance the source DTO to copy
   */
  public InterfaceDeclarationDtoBuilder(InterfaceDeclarationDto instance) {
    super(instance);
    this.generics = initialValue(new ArrayList<>(instance.getGenerics()));
    this.extendedInterfaces = initialValue(new ArrayList<>(instance.getExtendedInterfaces()));
    this.constantFields = initialValue(new ArrayList<>(instance.getConstantFields()));
  }

  /** {@inheritDoc} */
  @Override
  protected void applyKindMembers(InterfaceDeclarationDto result) {
    generics.ifSet(values -> result.getGenerics().addAll(values));
    extendedInterfaces.ifSet(values -> result.getExtendedInterfaces().addAll(values));
    constantFields.ifSet(values -> values.forEach(result::addConstantField));
  }

  /**
   * Appends one entry to constant fields.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").constantField(ClassFieldDtoBuilder.create().fieldName("COUNT").fieldType(int.class).isStatic().isFinal().literalInitializer("1").build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder constantField(ClassFieldDto value) {
    // fields in interfaces and annotation types are implicitly static final: enforce the
    // flags the language implies instead of rejecting or silently generating wrong code
    value.setStatic(true);
    value.setFinal(true);
    List<ClassFieldDto> values = new ArrayList<>(constantFields.valueOr(List.of()));
    values.add(Objects.requireNonNull(value));
    this.constantFields = changedValue(values);
    return this;
  }

  /**
   * Appends a constant field with the given type, name and initializer value.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").constantField(int.class, "COUNT", new ValueExpression("1"));
   * }</pre>
   *
   * @param type the field type
   * @param name the field name
   * @param value the initializer expression
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder constantField(
      Class<?> type, String name, ValueExpression value) {
    return constantField(
        f -> f.fieldName(name).fieldType(type).isStatic().isFinal().literalInitializer(value));
  }

  /**
   * Appends constant fields configured by the consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").constantField(f -> f.fieldName("COUNT").fieldType(int.class).isStatic().isFinal().literalInitializer("1"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder constantField(Consumer<ClassFieldDtoBuilder> consumer) {
    ClassFieldDtoBuilder builder = ClassFieldDtoBuilder.create();
    consumer.accept(builder);
    return constantField(builder.build());
  }

  /**
   * Replaces constant fields, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").constantFields(List.of(ClassFieldDtoBuilder.create().fieldName("COUNT").fieldType(int.class).isStatic().isFinal().literalInitializer("1").build()));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder constantFields(List<ClassFieldDto> values) {
    this.constantFields = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Appends constant fields configured by each consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").constantFields(f -> f.fieldName("COUNT").fieldType(int.class).isStatic().isFinal().literalInitializer("1"));
   * }</pre>
   *
   * @param consumers configure the appended values
   * @return this builder
   */
  @SafeVarargs
  public final InterfaceDeclarationDtoBuilder constantFields(
      Consumer<ClassFieldDtoBuilder>... consumers) {
    for (Consumer<ClassFieldDtoBuilder> consumer : consumers) {
      constantField(consumer);
    }
    return this;
  }

  /**
   * Appends one entry to extended interfaces.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").extendedInterface(new InterfaceName("java.io", "Serializable"));
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder extendedInterface(InterfaceName value) {
    List<InterfaceName> values = new ArrayList<>(extendedInterfaces.valueOr(List.of()));
    values.add(Objects.requireNonNull(value));
    this.extendedInterfaces = changedValue(values);
    return this;
  }

  /**
   * Appends an interface identified by its Java class.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").extendedInterface(java.io.Serializable.class);
   * }</pre>
   *
   * @param type the Java type
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder extendedInterface(Class<?> type) {
    return extendedInterface(new InterfaceName(type.getPackageName(), type.getSimpleName()));
  }

  /**
   * Appends an interface identified by its package and simple name.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").extendedInterface("java.io", "Serializable");
   * }</pre>
   *
   * @param packageName the package name
   * @param simpleName the simple interface name
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder extendedInterface(String packageName, String simpleName) {
    return extendedInterface(new InterfaceName(packageName, simpleName));
  }

  /**
   * Replaces extended interfaces, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").extendedInterfaces(List.of(new InterfaceName("java.io", "Serializable")));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder extendedInterfaces(List<InterfaceName> values) {
    this.extendedInterfaces = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Replaces extended interfaces, removing duplicates in encounter order.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").extendedInterfaces(new InterfaceName("java.io", "Serializable"));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder extendedInterfaces(InterfaceName... values) {
    return extendedInterfaces(new ArrayList<>(new LinkedHashSet<>(Arrays.asList(values))));
  }

  /**
   * Appends each supplied entry to generic parameters.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").genericParameter(GenericParameterDtoBuilder.create().name("T").build(), GenericParameterDtoBuilder.create().name("U").build());
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder genericParameter(GenericParameterDto... values) {
    for (GenericParameterDto value : values) {
      genericParameter(value);
    }
    return this;
  }

  /**
   * Appends one entry to generic parameters.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").genericParameter(GenericParameterDtoBuilder.create().name("T").build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder genericParameter(GenericParameterDto value) {
    List<GenericParameterDto> values = new ArrayList<>(generics.valueOr(List.of()));
    values.add(Objects.requireNonNull(value));
    this.generics = changedValue(values);
    return this;
  }

  /**
   * Appends generic parameters configured by the consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").genericParameter(g -> g.name("T"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder genericParameter(
      Consumer<GenericParameterDtoBuilder> consumer) {
    GenericParameterDtoBuilder builder = GenericParameterDtoBuilder.create();
    consumer.accept(builder);
    return genericParameter(builder.build());
  }

  /**
   * Appends a named generic parameter with class upper bounds.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").genericParameterWithUpperBound("T", Number.class);
   * }</pre>
   *
   * @param name the simple name
   * @param bounds the upper bounds
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder genericParameterWithUpperBound(
      String name, Class<?>... bounds) {
    return genericParameterWithUpperBounds(
        name, Arrays.stream(bounds).map(TypeName::of).toArray(TypeName[]::new));
  }

  /**
   * Appends a named generic parameter with zero or more upper bounds. Passing just the name creates
   * an unbounded parameter.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").genericParameterWithUpperBounds("T");
   * }</pre>
   *
   * @param name the simple name
   * @param bounds the upper bounds
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder genericParameterWithUpperBounds(
      String name, TypeName... bounds) {
    return genericParameter(g -> g.name(name).upperBounds(Arrays.asList(bounds)));
  }

  /**
   * Replaces generic parameters, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").generics(List.of(GenericParameterDtoBuilder.create().name("T").build()));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public InterfaceDeclarationDtoBuilder generics(List<GenericParameterDto> values) {
    this.generics = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Appends generic parameters configured by each consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").generics(g -> g.name("T"));
   * }</pre>
   *
   * @param consumers configure the appended values
   * @return this builder
   */
  @SafeVarargs
  public final InterfaceDeclarationDtoBuilder generics(
      Consumer<GenericParameterDtoBuilder>... consumers) {
    for (Consumer<GenericParameterDtoBuilder> consumer : consumers) {
      genericParameter(consumer);
    }
    return this;
  }

  /** {@inheritDoc} */
  @Override
  protected InterfaceDeclarationDto newDeclaration() {
    return new InterfaceDeclarationDto();
  }

  /** {@inheritDoc} */
  @Override
  protected InterfaceDeclarationDtoBuilder self() {
    return this;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    InterfaceDeclarationDtoBuilder that = (InterfaceDeclarationDtoBuilder) o;
    return new EqualsBuilder()
        .appendSuper(super.equals(o))
        .append(generics, that.generics)
        .append(extendedInterfaces, that.extendedInterfaces)
        .append(constantFields, that.constantFields)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .appendSuper(super.hashCode())
        .append(generics)
        .append(extendedInterfaces)
        .append(constantFields)
        .toHashCode();
  }

  /**
   * Returns a diagnostic representation of the tracked builder state using the default
   * ToStringBuilder style.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").toString();
   * }</pre>
   *
   * @return the diagnostic representation
   */
  @Override
  public String toString() {
    return new ToStringBuilder(this)
        .appendSuper(super.toString())
        .append("generics", generics)
        .append("extendedInterfaces", extendedInterfaces)
        .append("constantFields", constantFields)
        .toString();
  }

  /**
   * Copy helpers for DTO instances implementing this interface.
   *
   * <h2>Example:</h2>
   *
   * <pre>{@code
   * InterfaceDeclarationDtoBuilder.create().name("Sample").build().with(b -> b.name("Renamed"));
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
     * InterfaceDeclarationDtoBuilder.create().name("Sample").build().with();
     * }</pre>
     *
     * @return a new builder
     */
    default InterfaceDeclarationDtoBuilder with() {
      return new InterfaceDeclarationDtoBuilder((InterfaceDeclarationDto) this);
    }

    /**
     * Builds a modified copy using a builder initialized from this DTO.
     *
     * <h4>Example:</h4>
     *
     * <pre>{@code
     * InterfaceDeclarationDtoBuilder.create().name("Sample").build().with(b -> b.name("Renamed"));
     * }</pre>
     *
     * @param consumer configures the new value
     * @return the newly built DTO
     */
    default InterfaceDeclarationDto with(Consumer<InterfaceDeclarationDtoBuilder> consumer) {
      InterfaceDeclarationDtoBuilder builder = with();
      consumer.accept(builder);
      return builder.build();
    }
  }
}
