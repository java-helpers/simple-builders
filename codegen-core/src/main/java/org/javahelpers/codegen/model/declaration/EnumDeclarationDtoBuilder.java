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
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.ConstructorDtoBuilder;
import org.javahelpers.codegen.model.type.EnumConstantDto;

/**
 * Builder for {@link EnumDeclarationDto}.
 *
 * <p>Supports constants, implemented interfaces, fields and constructors, plus shared metadata,
 * methods and nested types. Enums have neither generics nor an explicit superclass.
 *
 * <h2>Example:</h2>
 *
 * <pre>{@code
 * EnumDeclarationDto result = EnumDeclarationDtoBuilder.create()
 *     .name("Sample")
 *     .visibility(AccessModifier.PUBLIC)
 *     .constant("READY").constant("DONE")
 *     .build();
 * }</pre>
 */
public final class EnumDeclarationDtoBuilder
    extends AbstractTypeDeclarationDtoBuilder<EnumDeclarationDto, EnumDeclarationDtoBuilder> {

  private TrackedValue<List<EnumConstantDto>> constants = unsetValue();

  private TrackedValue<List<InterfaceName>> interfaces = unsetValue();

  private TrackedValue<List<ClassFieldDto>> fields = unsetValue();

  private TrackedValue<List<ConstructorDto>> constructors = unsetValue();

  /**
   * Creates a new empty builder.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create();
   * }</pre>
   *
   * @return a new builder
   */
  public static EnumDeclarationDtoBuilder create() {
    return new EnumDeclarationDtoBuilder();
  }

  /**
   * Creates an empty builder; configure required properties before building.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * new EnumDeclarationDtoBuilder();
   * }</pre>
   */
  public EnumDeclarationDtoBuilder() {}

  /**
   * Initializes a builder from a DTO, copying collection containers but retaining references to
   * their elements.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * new EnumDeclarationDtoBuilder(EnumDeclarationDtoBuilder.create().name("Sample").build());
   * }</pre>
   *
   * @param instance the source DTO to copy
   */
  public EnumDeclarationDtoBuilder(EnumDeclarationDto instance) {
    super(instance);
    this.constants = initialValue(new ArrayList<>(instance.getConstants()));
    this.interfaces = initialValue(new ArrayList<>(instance.getInterfaces()));
    this.fields = initialValue(new ArrayList<>(instance.getFields()));
    this.constructors = initialValue(new ArrayList<>(instance.getConstructors()));
  }

  /** {@inheritDoc} */
  @Override
  protected void applyKindMembers(EnumDeclarationDto result) {
    constants.ifSet(values -> result.getConstants().addAll(values));
    interfaces.ifSet(values -> result.getInterfaces().addAll(values));
    fields.ifSet(values -> result.getFields().addAll(values));
    constructors.ifSet(values -> result.getConstructors().addAll(values));
  }

  /**
   * Appends one entry to enum constants.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").constant(EnumDeclarationDtoBuilder.create().name("State").constant("READY").build().getConstants().get(0));
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public EnumDeclarationDtoBuilder constant(EnumConstantDto value) {
    List<EnumConstantDto> values = new ArrayList<>(constants.valueOr(List.of()));
    values.add(Objects.requireNonNull(value));
    this.constants = changedValue(values);
    return this;
  }

  /**
   * Appends an enum constant without constructor arguments.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").constant("READY");
   * }</pre>
   *
   * @param name the simple name
   * @return this builder
   */
  public EnumDeclarationDtoBuilder constant(String name) {
    EnumConstantDto value = new EnumConstantDto();
    value.setName(name);
    return constant(value);
  }

  /**
   * Appends an enum constant with raw Java constructor argument expressions.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").constant("READY", "1");
   * }</pre>
   *
   * @param name the simple name
   * @param arguments the type or constructor arguments
   * @return this builder
   */
  public EnumDeclarationDtoBuilder constant(String name, String... arguments) {
    EnumConstantDto value = new EnumConstantDto();
    value.setName(name);
    for (String argument : arguments) value.addArgument(argument);
    return constant(value);
  }

  /**
   * Appends an enum constant with structured constructor argument expressions.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").constant("READY", new ValueExpression("1", ValueExpression.Kind.RAW));
   * }</pre>
   *
   * @param name the simple name
   * @param arguments the type or constructor arguments
   * @return this builder
   */
  public EnumDeclarationDtoBuilder constant(String name, ValueExpression... arguments) {
    EnumConstantDto value = new EnumConstantDto();
    value.setName(name);
    for (ValueExpression argument : arguments) value.addArgument(argument);
    return constant(value);
  }

  /**
   * Replaces enum constants, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").constants(List.of(EnumDeclarationDtoBuilder.create().name("State").constant("READY").build().getConstants().get(0)));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public EnumDeclarationDtoBuilder constants(List<EnumConstantDto> values) {
    this.constants = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Appends one entry to constructors.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").constructor(ConstructorDtoBuilder.create().visibility(AccessModifier.PRIVATE).build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public EnumDeclarationDtoBuilder constructor(ConstructorDto value) {
    List<ConstructorDto> values = new ArrayList<>(constructors.valueOr(List.of()));
    values.add(Objects.requireNonNull(value));
    this.constructors = changedValue(values);
    return this;
  }

  /**
   * Appends constructors configured by the consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").constructor(c -> c.visibility(AccessModifier.PRIVATE));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public EnumDeclarationDtoBuilder constructor(Consumer<ConstructorDtoBuilder> consumer) {
    ConstructorDtoBuilder builder = ConstructorDtoBuilder.create();
    consumer.accept(builder);
    return constructor(builder.build());
  }

  /**
   * Replaces constructors, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").constructors(List.of(ConstructorDtoBuilder.create().visibility(AccessModifier.PRIVATE).build()));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public EnumDeclarationDtoBuilder constructors(List<ConstructorDto> values) {
    this.constructors = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Appends constructors configured by each consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").constructors(c -> c.visibility(AccessModifier.PRIVATE));
   * }</pre>
   *
   * @param consumers configure the appended values
   * @return this builder
   */
  @SafeVarargs
  public final EnumDeclarationDtoBuilder constructors(
      Consumer<ConstructorDtoBuilder>... consumers) {
    for (Consumer<ConstructorDtoBuilder> consumer : consumers) {
      constructor(consumer);
    }
    return this;
  }

  /**
   * Appends one entry to fields.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").field(ClassFieldDtoBuilder.create().fieldName("count").fieldType(int.class).build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public EnumDeclarationDtoBuilder field(ClassFieldDto value) {
    List<ClassFieldDto> values = new ArrayList<>(fields.valueOr(List.of()));
    values.add(Objects.requireNonNull(value));
    this.fields = changedValue(values);
    return this;
  }

  /**
   * Appends fields configured by the consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").field(f -> f.fieldName("count").fieldType(int.class));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public EnumDeclarationDtoBuilder field(Consumer<ClassFieldDtoBuilder> consumer) {
    ClassFieldDtoBuilder builder = ClassFieldDtoBuilder.create();
    consumer.accept(builder);
    return field(builder.build());
  }

  /**
   * Replaces fields, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").fields(List.of(ClassFieldDtoBuilder.create().fieldName("count").fieldType(int.class).build()));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public EnumDeclarationDtoBuilder fields(List<ClassFieldDto> values) {
    this.fields = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Appends fields configured by each consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").fields(f -> f.fieldName("count").fieldType(int.class));
   * }</pre>
   *
   * @param consumers configure the appended values
   * @return this builder
   */
  @SafeVarargs
  public final EnumDeclarationDtoBuilder fields(Consumer<ClassFieldDtoBuilder>... consumers) {
    for (Consumer<ClassFieldDtoBuilder> consumer : consumers) {
      field(consumer);
    }
    return this;
  }

  /**
   * Appends one entry to implemented interfaces.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").interfaceType(new InterfaceName("java.io", "Serializable"));
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public EnumDeclarationDtoBuilder interfaceType(InterfaceName value) {
    List<InterfaceName> values = new ArrayList<>(interfaces.valueOr(List.of()));
    values.add(Objects.requireNonNull(value));
    this.interfaces = changedValue(values);
    return this;
  }

  /**
   * Appends an interface identified by its Java class.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").interfaceType(java.io.Serializable.class);
   * }</pre>
   *
   * @param type the Java type
   * @return this builder
   */
  public EnumDeclarationDtoBuilder interfaceType(Class<?> type) {
    return interfaceType(new InterfaceName(type.getPackageName(), type.getSimpleName()));
  }

  /**
   * Appends an interface identified by its package and simple name.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").interfaceType("java.io", "Serializable");
   * }</pre>
   *
   * @param packageName the package name
   * @param simpleName the simple interface name
   * @return this builder
   */
  public EnumDeclarationDtoBuilder interfaceType(String packageName, String simpleName) {
    return interfaceType(new InterfaceName(packageName, simpleName));
  }

  /**
   * Replaces implemented interfaces, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").interfaces(List.of(new InterfaceName("java.io", "Serializable")));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public EnumDeclarationDtoBuilder interfaces(List<InterfaceName> values) {
    this.interfaces = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Replaces implemented interfaces, removing duplicates in encounter order.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").interfaces(new InterfaceName("java.io", "Serializable"));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public EnumDeclarationDtoBuilder interfaces(InterfaceName... values) {
    return interfaces(new ArrayList<>(new LinkedHashSet<>(Arrays.asList(values))));
  }

  /** {@inheritDoc} */
  @Override
  protected EnumDeclarationDto newDeclaration() {
    return new EnumDeclarationDto();
  }

  /** {@inheritDoc} */
  @Override
  protected EnumDeclarationDtoBuilder self() {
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
    EnumDeclarationDtoBuilder that = (EnumDeclarationDtoBuilder) o;
    return new EqualsBuilder()
        .appendSuper(super.equals(o))
        .append(constants, that.constants)
        .append(interfaces, that.interfaces)
        .append(fields, that.fields)
        .append(constructors, that.constructors)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .appendSuper(super.hashCode())
        .append(constants)
        .append(interfaces)
        .append(fields)
        .append(constructors)
        .toHashCode();
  }

  /**
   * Returns a diagnostic representation of the tracked builder state using the default
   * ToStringBuilder style.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").toString();
   * }</pre>
   *
   * @return the diagnostic representation
   */
  @Override
  public String toString() {
    return new ToStringBuilder(this)
        .appendSuper(super.toString())
        .append("constants", constants)
        .append("interfaces", interfaces)
        .append("fields", fields)
        .append("constructors", constructors)
        .toString();
  }

  /**
   * Copy helpers for DTO instances implementing this interface.
   *
   * <h2>Example:</h2>
   *
   * <pre>{@code
   * EnumDeclarationDtoBuilder.create().name("Sample").build().with(b -> b.name("Renamed"));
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
     * EnumDeclarationDtoBuilder.create().name("Sample").build().with();
     * }</pre>
     *
     * @return a new builder
     */
    default EnumDeclarationDtoBuilder with() {
      return new EnumDeclarationDtoBuilder((EnumDeclarationDto) this);
    }

    /**
     * Builds a modified copy using a builder initialized from this DTO.
     *
     * <h4>Example:</h4>
     *
     * <pre>{@code
     * EnumDeclarationDtoBuilder.create().name("Sample").build().with(b -> b.name("Renamed"));
     * }</pre>
     *
     * @param consumer configures the new value
     * @return the newly built DTO
     */
    default EnumDeclarationDto with(Consumer<EnumDeclarationDtoBuilder> consumer) {
      EnumDeclarationDtoBuilder builder = with();
      consumer.accept(builder);
      return builder.build();
    }
  }
}
