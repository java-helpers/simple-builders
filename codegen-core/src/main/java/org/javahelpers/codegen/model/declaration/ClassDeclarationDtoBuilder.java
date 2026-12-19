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
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.ConstructorDtoBuilder;
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.codegen.model.type.GenericParameterDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameGeneric;

/**
 * Builder for {@link ClassDeclarationDto}.
 *
 * <p>Supports generics, a superclass, implemented interfaces, fields, constructors, static nesting
 * and finality, plus shared metadata, methods and nested types. Only nested classes may be static.
 *
 * <h2>Example:</h2>
 *
 * <pre>{@code
 * ClassDeclarationDto result = ClassDeclarationDtoBuilder.create()
 *     .name("Sample")
 *     .visibility(AccessModifier.PUBLIC)
 *     .field(f -> f.fieldName("name").fieldType(String.class))
 *     .build();
 * }</pre>
 */
public final class ClassDeclarationDtoBuilder
    extends AbstractTypeDeclarationDtoBuilder<ClassDeclarationDto, ClassDeclarationDtoBuilder> {

  private TrackedValue<List<GenericParameterDto>> generics = unsetValue();

  private TrackedValue<TypeName> superType = unsetValue();

  private TrackedValue<List<InterfaceName>> interfaces = unsetValue();

  private TrackedValue<List<ClassFieldDto>> fields = unsetValue();

  private TrackedValue<List<ConstructorDto>> constructors = unsetValue();

  private TrackedValue<Boolean> isStatic = unsetValue();

  private TrackedValue<Boolean> isFinal = unsetValue();

  /**
   * Creates a new empty builder.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create();
   * }</pre>
   *
   * @return a new builder
   */
  public static ClassDeclarationDtoBuilder create() {
    return new ClassDeclarationDtoBuilder();
  }

  /**
   * Creates an empty builder; configure required properties before building.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * new ClassDeclarationDtoBuilder();
   * }</pre>
   */
  public ClassDeclarationDtoBuilder() {}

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
  public ClassDeclarationDtoBuilder(ClassDeclarationDto instance) {
    super(instance);
    this.generics = initialValue(new ArrayList<>(instance.getGenerics()));
    this.superType = initialValue(instance.getSuperType());
    this.interfaces = initialValue(new ArrayList<>(instance.getInterfaces()));
    this.fields = initialValue(new ArrayList<>(instance.getFields()));
    this.constructors = initialValue(new ArrayList<>(instance.getConstructors()));
    this.isStatic = initialValue(instance.isStatic());
    this.isFinal = initialValue(instance.isFinal());
  }

  /** {@inheritDoc} */
  @Override
  protected void applyKindMembers(ClassDeclarationDto result) {
    generics.ifSet(values -> result.getGenerics().addAll(values));
    superType.ifSet(result::setSuperType);
    interfaces.ifSet(values -> result.getInterfaces().addAll(values));
    fields.ifSet(values -> result.getFields().addAll(values));
    constructors.ifSet(values -> result.getConstructors().addAll(values));
    isStatic.ifSet(result::setStatic);
    isFinal.ifSet(result::setFinal);
  }

  /**
   * Appends one entry to constructors.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").constructor(ConstructorDtoBuilder.create().visibility(AccessModifier.PRIVATE).build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder constructor(ConstructorDto value) {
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
   * ClassDeclarationDtoBuilder.create().name("Sample").constructor(c -> c.visibility(AccessModifier.PRIVATE));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public ClassDeclarationDtoBuilder constructor(Consumer<ConstructorDtoBuilder> consumer) {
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
   * ClassDeclarationDtoBuilder.create().name("Sample").constructors(List.of(ConstructorDtoBuilder.create().visibility(AccessModifier.PRIVATE).build()));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder constructors(List<ConstructorDto> values) {
    this.constructors = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Appends constructors configured by each consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").constructors(c -> c.visibility(AccessModifier.PRIVATE));
   * }</pre>
   *
   * @param consumers configure the appended values
   * @return this builder
   */
  @SafeVarargs
  public final ClassDeclarationDtoBuilder constructors(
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
   * ClassDeclarationDtoBuilder.create().name("Sample").field(ClassFieldDtoBuilder.create().fieldName("count").fieldType(int.class).build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder field(ClassFieldDto value) {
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
   * ClassDeclarationDtoBuilder.create().name("Sample").field(f -> f.fieldName("count").fieldType(int.class));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public ClassDeclarationDtoBuilder field(Consumer<ClassFieldDtoBuilder> consumer) {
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
   * ClassDeclarationDtoBuilder.create().name("Sample").fields(List.of(ClassFieldDtoBuilder.create().fieldName("count").fieldType(int.class).build()));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder fields(List<ClassFieldDto> values) {
    this.fields = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Appends fields configured by each consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").fields(f -> f.fieldName("count").fieldType(int.class));
   * }</pre>
   *
   * @param consumers configure the appended values
   * @return this builder
   */
  @SafeVarargs
  public final ClassDeclarationDtoBuilder fields(Consumer<ClassFieldDtoBuilder>... consumers) {
    for (Consumer<ClassFieldDtoBuilder> consumer : consumers) {
      field(consumer);
    }
    return this;
  }

  /**
   * Appends each supplied entry to generic parameters.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").genericParameter(GenericParameterDtoBuilder.create().name("T").build(), GenericParameterDtoBuilder.create().name("U").build());
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder genericParameter(GenericParameterDto... values) {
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
   * ClassDeclarationDtoBuilder.create().name("Sample").genericParameter(GenericParameterDtoBuilder.create().name("T").build());
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder genericParameter(GenericParameterDto value) {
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
   * ClassDeclarationDtoBuilder.create().name("Sample").genericParameter(g -> g.name("T"));
   * }</pre>
   *
   * @param consumer configures the new value
   * @return this builder
   */
  public ClassDeclarationDtoBuilder genericParameter(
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
   * ClassDeclarationDtoBuilder.create().name("Sample").genericParameterWithUpperBound("T", Number.class);
   * }</pre>
   *
   * @param name the simple name
   * @param bounds the upper bounds
   * @return this builder
   */
  public ClassDeclarationDtoBuilder genericParameterWithUpperBound(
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
   * ClassDeclarationDtoBuilder.create().name("Sample").genericParameterWithUpperBounds("T");
   * }</pre>
   *
   * @param name the simple name
   * @param bounds the upper bounds
   * @return this builder
   */
  public ClassDeclarationDtoBuilder genericParameterWithUpperBounds(
      String name, TypeName... bounds) {
    return genericParameter(g -> g.name(name).upperBounds(Arrays.asList(bounds)));
  }

  /**
   * Replaces generic parameters, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").generics(List.of(GenericParameterDtoBuilder.create().name("T").build()));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder generics(List<GenericParameterDto> values) {
    this.generics = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Appends generic parameters configured by each consumer.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").generics(g -> g.name("T"));
   * }</pre>
   *
   * @param consumers configure the appended values
   * @return this builder
   */
  @SafeVarargs
  public final ClassDeclarationDtoBuilder generics(
      Consumer<GenericParameterDtoBuilder>... consumers) {
    for (Consumer<GenericParameterDtoBuilder> consumer : consumers) {
      genericParameter(consumer);
    }
    return this;
  }

  /**
   * Appends one entry to implemented interfaces.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").interfaceType(new InterfaceName("java.io", "Serializable"));
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder interfaceType(InterfaceName value) {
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
   * ClassDeclarationDtoBuilder.create().name("Sample").interfaceType(java.io.Serializable.class);
   * }</pre>
   *
   * @param type the Java type
   * @return this builder
   */
  public ClassDeclarationDtoBuilder interfaceType(Class<?> type) {
    return interfaceType(new InterfaceName(type.getPackageName(), type.getSimpleName()));
  }

  /**
   * Appends an interface identified by its package and simple name.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").interfaceType("java.io", "Serializable");
   * }</pre>
   *
   * @param packageName the package name
   * @param simpleName the simple interface name
   * @return this builder
   */
  public ClassDeclarationDtoBuilder interfaceType(String packageName, String simpleName) {
    return interfaceType(new InterfaceName(packageName, simpleName));
  }

  /**
   * Replaces implemented interfaces, copying the collection container.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").interfaces(List.of(new InterfaceName("java.io", "Serializable")));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder interfaces(List<InterfaceName> values) {
    this.interfaces = changedValue(new ArrayList<>(Objects.requireNonNull(values)));
    return this;
  }

  /**
   * Replaces implemented interfaces, removing duplicates in encounter order.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").interfaces(new InterfaceName("java.io", "Serializable"));
   * }</pre>
   *
   * @param values the values to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder interfaces(InterfaceName... values) {
    return interfaces(new ArrayList<>(new LinkedHashSet<>(Arrays.asList(values))));
  }

  /**
   * Sets whether the class is final.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").isFinal(true);
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder isFinal(boolean value) {
    this.isFinal = changedValue(value);
    return this;
  }

  /**
   * Sets whether the class is final.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").isFinal();
   * }</pre>
   *
   * @return this builder
   */
  public ClassDeclarationDtoBuilder isFinal() {
    return isFinal(true);
  }

  /**
   * Sets whether the class is static; only nested classes may be static.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").isStatic(true);
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder isStatic(boolean value) {
    this.isStatic = changedValue(value);
    return this;
  }

  /**
   * Sets whether the class is static; only nested classes may be static.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").isStatic();
   * }</pre>
   *
   * @return this builder
   */
  public ClassDeclarationDtoBuilder isStatic() {
    return isStatic(true);
  }

  /** {@inheritDoc} */
  @Override
  protected ClassDeclarationDto newDeclaration() {
    return new ClassDeclarationDto();
  }

  /** {@inheritDoc} */
  @Override
  protected ClassDeclarationDtoBuilder self() {
    return this;
  }

  /**
   * Sets the superclass.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").superType(TypeName.of(Object.class));
   * }</pre>
   *
   * @param value the value to use
   * @return this builder
   */
  public ClassDeclarationDtoBuilder superType(TypeName value) {
    this.superType = changedValue(value);
    return this;
  }

  /**
   * Sets the superclass.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").superType(Object.class);
   * }</pre>
   *
   * @param type the Java type
   * @return this builder
   */
  public ClassDeclarationDtoBuilder superType(Class<?> type) {
    return superType(TypeName.of(type));
  }

  /**
   * Sets the superclass.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").superType("java.lang", "Object");
   * }</pre>
   *
   * @param packageName the package name
   * @param name the simple name
   * @return this builder
   */
  public ClassDeclarationDtoBuilder superType(String packageName, String name) {
    return superType(new TypeName(packageName, name));
  }

  /**
   * Sets a parameterized superclass from its raw type and type arguments.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").superTypeGeneric(java.util.ArrayList.class, String.class);
   * }</pre>
   *
   * @param outerType the raw superclass type
   * @param arguments the type or constructor arguments
   * @return this builder
   */
  public ClassDeclarationDtoBuilder superTypeGeneric(Class<?> outerType, Class<?>... arguments) {
    return superType(TypeNameGeneric.of(outerType, arguments));
  }

  /**
   * Sets a parameterized superclass from its raw type and type arguments.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").superTypeGeneric(TypeName.of(java.util.ArrayList.class), TypeName.of(String.class));
   * }</pre>
   *
   * @param outerType the raw superclass type
   * @param arguments the type or constructor arguments
   * @return this builder
   */
  public ClassDeclarationDtoBuilder superTypeGeneric(TypeName outerType, TypeName... arguments) {
    return superType(TypeNameGeneric.of(outerType, arguments));
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    ClassDeclarationDtoBuilder that = (ClassDeclarationDtoBuilder) o;
    return new EqualsBuilder()
        .appendSuper(super.equals(o))
        .append(generics, that.generics)
        .append(superType, that.superType)
        .append(interfaces, that.interfaces)
        .append(fields, that.fields)
        .append(constructors, that.constructors)
        .append(isStatic, that.isStatic)
        .append(isFinal, that.isFinal)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .appendSuper(super.hashCode())
        .append(generics)
        .append(superType)
        .append(interfaces)
        .append(fields)
        .append(constructors)
        .append(isStatic)
        .append(isFinal)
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
        .appendSuper(super.toString())
        .append("generics", generics)
        .append("superType", superType)
        .append("interfaces", interfaces)
        .append("fields", fields)
        .append("constructors", constructors)
        .append("isStatic", isStatic)
        .append("isFinal", isFinal)
        .toString();
  }

  /**
   * Copy helpers for DTO instances implementing this interface.
   *
   * <h2>Example:</h2>
   *
   * <pre>{@code
   * ClassDeclarationDtoBuilder.create().name("Sample").build().with(b -> b.name("Renamed"));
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
     * ClassDeclarationDtoBuilder.create().name("Sample").build().with();
     * }</pre>
     *
     * @return a new builder
     */
    default ClassDeclarationDtoBuilder with() {
      return new ClassDeclarationDtoBuilder((ClassDeclarationDto) this);
    }

    /**
     * Builds a modified copy using a builder initialized from this DTO.
     *
     * <h4>Example:</h4>
     *
     * <pre>{@code
     * ClassDeclarationDtoBuilder.create().name("Sample").build().with(b -> b.name("Renamed"));
     * }</pre>
     *
     * @param consumer configures the new value
     * @return the newly built DTO
     */
    default ClassDeclarationDto with(Consumer<ClassDeclarationDtoBuilder> consumer) {
      ClassDeclarationDtoBuilder builder = with();
      consumer.accept(builder);
      return builder.build();
    }
  }
}
