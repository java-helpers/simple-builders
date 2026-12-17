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

package org.javahelpers.codegen.model.type;

import static org.javahelpers.codegen.builders.TrackedValue.changedValue;
import static org.javahelpers.codegen.builders.TrackedValue.initialValue;
import static org.javahelpers.codegen.builders.TrackedValue.unsetValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.javahelpers.codegen.builders.IBuilderBase;
import org.javahelpers.codegen.builders.TrackedValue;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.ClassFieldDtoBuilder;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.ConstructorDtoBuilder;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;

/**
 * Builder for {@code org.javahelpers.codegen.model.type.NestedTypeDto}.
 *
 * <p>This builder provides a fluent API for creating instances of
 * org.javahelpers.codegen.model.type.NestedTypeDto with method chaining and validation. Use the
 * static {@code create()} method to obtain a new builder instance, configure the desired properties
 * using the setter methods, and then call {@code build()} to create the final DTO.
 *
 * <h4>Example:</h4>
 *
 * <pre>{@code
 * NestedTypeDto result = NestedTypeDtoBuilder.create()
 *     .annotations(List.of(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build()))
 *     .annotations(() -> List.of(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build()))
 *     .annotation(element -> element.annotationType(Deprecated.class))
 *     .annotation(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build())
 *     .javadoc(new JavadocDto())
 *     .javadoc(JavadocDto::new)
 *     .javadoc(javadocDtoBuilder -> javadocDtoBuilder)
 *     .methods(List.of(MethodDtoBuilder.create().methodName("run").build()))
 *     .methods(() -> List.of(MethodDtoBuilder.create().methodName("run").build()))
 *     .method(element -> element.methodName("run"))
 *     .method(MethodDtoBuilder.create().methodName("run").build())
 *     .typeName("example typeName")
 *     .typeName("Hello %s", "World")
 *     .typeName(() -> "example typeName")
 *     .typeName(sb -> sb.append("text"))
 *     .isStatic(true)
 *     .isStatic()
 *     .isFinal(true)
 *     .isFinal()
 *     .kind(org.javahelpers.codegen.model.type.TypeKind.CLASS)
 *     .visibility(AccessModifier.PRIVATE)
 *     .classField(field -> field.fieldName("value").fieldType(String.class))
 *     .classFields(() -> List.of(ClassFieldDtoBuilder.create().fieldName("count").fieldType(Integer.class).build()))
 *     .constructor(constructor -> {})
 *     .constructors(() -> List.of(ConstructorDtoBuilder.create().build()))
 *     .genericParameter("T")
 *     .genericParameterWithUpperBound("U", Number.class)
 *     .genericParameters(() -> List.of(GenericParameterDtoBuilder.create().name("V").build()))
 *     .conditional(() -> true, builder -> builder.typeName("Conditional"))
 *     .build();
 * }</pre>
 */
public class NestedTypeDtoBuilder implements IBuilderBase<NestedTypeDto> {

  /** Tracked value for <code>genericParameters</code>: the replacement collection (not null). */
  private TrackedValue<List<GenericParameterDto>> genericParameters = unsetValue();

  /** Tracked value for <code>annotations</code>: the replacement collection (not null). */
  private TrackedValue<List<AnnotationDto>> annotations = unsetValue();

  /** Tracked value for <code>classFields</code>: the replacement collection (not null). */
  private TrackedValue<List<ClassFieldDto>> classFields = unsetValue();

  /** Tracked value for <code>constructors</code>: the replacement collection (not null). */
  private TrackedValue<List<ConstructorDto>> constructors = unsetValue();

  /** Tracked value for <code>javadoc</code>: javadoc. */
  private TrackedValue<JavadocDto> javadoc = unsetValue();

  /**
   * Tracked value for <code>isStatic</code>: true if the nested type should be static, false
   * otherwise.
   */
  private TrackedValue<Boolean> isStatic = unsetValue();

  /**
   * Tracked value for <code>isFinal</code>: true if the nested type should be final, false
   * otherwise.
   */
  private TrackedValue<Boolean> isFinal = unsetValue();

  /** Tracked value for <code>kind</code>: kind. */
  private TrackedValue<NestedTypeDto.NestedTypeKind> kind = unsetValue();

  /** Tracked value for <code>methods</code>: the replacement collection (not null). */
  private TrackedValue<List<MethodDto>> methods = unsetValue();

  /** Tracked value for <code>typeName</code>: typeName. */
  private TrackedValue<String> typeName = unsetValue();

  /** Tracked value for <code>visibility</code>: visibility. */
  private TrackedValue<AccessModifier> visibility = unsetValue();

  /** Empty constructor of builder for {@code org.javahelpers.codegen.model.type.NestedTypeDto}. */
  public NestedTypeDtoBuilder() {}

  /**
   * Initialisation of builder for {@code org.javahelpers.codegen.model.type.NestedTypeDto} by a
   * instance.
   *
   * @param instance object instance for initialisiation
   */
  public NestedTypeDtoBuilder(NestedTypeDto instance) {
    this.genericParameters = initialValue(instance.getGenericParameters());
    this.isStatic = initialValue(instance.isStatic());
    this.isFinal = initialValue(instance.isFinal());
    this.annotations = initialValue(instance.getAnnotations());
    this.classFields = initialValue(instance.getClassFields());
    this.constructors = initialValue(instance.getConstructors());
    this.javadoc = initialValue(instance.getJavadoc());
    this.kind = initialValue(instance.getKind());
    this.methods = initialValue(instance.getMethods());
    this.typeName = initialValue(instance.getTypeName());
    this.visibility = initialValue(instance.getVisibility());
  }

  /**
   * Creating a new builder for {@code org.javahelpers.codegen.model.type.NestedTypeDto}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * NestedTypeDtoBuilder builder = NestedTypeDtoBuilder.create();
   * }</pre>
   *
   * @return builder for {@code org.javahelpers.codegen.model.type.NestedTypeDto}
   */
  public static NestedTypeDtoBuilder create() {
    return new NestedTypeDtoBuilder();
  }

  /**
   * Adds a single element to <code>annotations</code>.
   *
   * <p>Configures {@link NestedTypeDto#getAnnotations()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.annotation(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build());
   * }</pre>
   *
   * @param element the element to add
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder annotation(AnnotationDto element) {
    List<AnnotationDto> newCollection;
    if (this.annotations.isSet()) {
      newCollection = new ArrayList<>(this.annotations.value());
    } else {
      newCollection = new ArrayList<>();
    }
    newCollection.add(element);
    this.annotations = changedValue(newCollection);
    return this;
  }

  /**
   * Adds one annotation of the given type to <code>annotations</code>.
   *
   * @param annotationType the annotation type (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder annotation(Class<?> annotationType) {
    return annotation(AnnotationDtoBuilder.create().annotationType(annotationType).build());
  }

  /**
   * Adds one annotation of the given type to <code>annotations</code>.
   *
   * @param packageName package of the annotation type
   * @param className simple name of the annotation type
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder annotation(String packageName, String className) {
    return annotation(AnnotationDtoBuilder.create().annotationType(packageName, className).build());
  }

  /**
   * Appends one element to <code>annotations</code>, configured through its builder.
   *
   * @param annotationBuilderConsumer consumer configuring the new element (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder annotation(Consumer<AnnotationDtoBuilder> annotationBuilderConsumer) {
    AnnotationDtoBuilder elementBuilder = AnnotationDtoBuilder.create();
    annotationBuilderConsumer.accept(elementBuilder);
    return annotation(elementBuilder.build());
  }

  /**
   * Appends elements to <code>annotations</code>, each configured through its builder.
   *
   * @param annotationBuilderConsumers consumers configuring the new elements (not null)
   * @return current instance of builder
   */
  @SafeVarargs
  public final NestedTypeDtoBuilder annotations(
      Consumer<AnnotationDtoBuilder>... annotationBuilderConsumers) {
    for (Consumer<AnnotationDtoBuilder> consumer : annotationBuilderConsumers) {
      annotation(consumer);
    }
    return this;
  }

  /**
   * Sets the value for <code>annotations</code> by invoking the provided supplier.
   *
   * <p>Configures {@link NestedTypeDto#getAnnotations()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.annotations(() -> List.of(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build()));
   * }</pre>
   *
   * @param annotationsSupplier supplier for the replacement collection (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder annotations(Supplier<List<AnnotationDto>> annotationsSupplier) {
    this.annotations = changedValue(annotationsSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>annotations</code>.
   *
   * <p>Configures {@link NestedTypeDto#getAnnotations()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.annotations(List.of(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build()));
   * }</pre>
   *
   * @param annotations the replacement collection (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder annotations(List<AnnotationDto> annotations) {
    this.annotations = changedValue(annotations);
    return this;
  }

  /**
   * Sets the value for <code>javadoc</code> using a builder consumer that produces the value.
   *
   * <p>Generated from setter {@link NestedTypeDto#setJavadoc(JavadocDto) setJavadoc(JavadocDto
   * javadoc)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.javadoc(javadocDtoBuilder -> javadocDtoBuilder);
   * }</pre>
   *
   * @param javadocBuilderConsumer consumer providing an instance of a builder for javadoc
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder javadoc(Consumer<JavadocDtoBuilder> javadocBuilderConsumer) {
    JavadocDtoBuilder builder =
        this.javadoc.isSet()
            ? new JavadocDtoBuilder(this.javadoc.value())
            : JavadocDtoBuilder.create();
    javadocBuilderConsumer.accept(builder);
    this.javadoc = changedValue(builder.build());
    return this;
  }

  /**
   * Sets the value for <code>javadoc</code> by invoking the provided supplier.
   *
   * <p>Generated from setter {@link NestedTypeDto#setJavadoc(JavadocDto) setJavadoc(JavadocDto
   * javadoc)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.javadoc(JavadocDto::new);
   * }</pre>
   *
   * @param javadocSupplier supplier for javadoc
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder javadoc(Supplier<JavadocDto> javadocSupplier) {
    this.javadoc = changedValue(javadocSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>javadoc</code>.
   *
   * <p>Generated from setter {@link NestedTypeDto#setJavadoc(JavadocDto) setJavadoc(JavadocDto
   * javadoc)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.javadoc(new JavadocDto());
   * }</pre>
   *
   * @param javadoc javadoc
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder javadoc(JavadocDto javadoc) {
    this.javadoc = changedValue(javadoc);
    return this;
  }

  /**
   * Sets the value for <code>kind</code> by invoking the provided supplier.
   *
   * <p>Generated from setter {@link NestedTypeDto#setKind(NestedTypeDto.NestedTypeKind)
   * setKind(NestedTypeDto.NestedTypeKind kind)}
   *
   * @param kindSupplier supplier for kind
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder kind(Supplier<NestedTypeDto.NestedTypeKind> kindSupplier) {
    this.kind = changedValue(kindSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>kind</code>.
   *
   * <p>Generated from setter {@link NestedTypeDto#setKind(NestedTypeDto.NestedTypeKind)
   * setKind(NestedTypeDto.NestedTypeKind kind)}
   *
   * @param kind kind
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder kind(NestedTypeDto.NestedTypeKind kind) {
    this.kind = changedValue(kind);
    return this;
  }

  /**
   * Adds a single element to <code>methods</code>.
   *
   * <p>Configures {@link NestedTypeDto#getMethods()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.method(MethodDtoBuilder.create().methodName("run").build());
   * }</pre>
   *
   * @param element the element to add
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder method(MethodDto element) {
    List<MethodDto> newCollection;
    if (this.methods.isSet()) {
      newCollection = new ArrayList<>(this.methods.value());
    } else {
      newCollection = new ArrayList<>();
    }
    newCollection.add(element);
    this.methods = changedValue(newCollection);
    return this;
  }

  /**
   * Appends one element to <code>methods</code>, configured through its builder.
   *
   * @param methodBuilderConsumer consumer configuring the new element (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder method(Consumer<MethodDtoBuilder> methodBuilderConsumer) {
    MethodDtoBuilder elementBuilder = MethodDtoBuilder.create();
    methodBuilderConsumer.accept(elementBuilder);
    return method(elementBuilder.build());
  }

  /**
   * Appends elements to <code>methods</code>, each configured through its builder.
   *
   * @param methodBuilderConsumers consumers configuring the new elements (not null)
   * @return current instance of builder
   */
  @SafeVarargs
  public final NestedTypeDtoBuilder methods(Consumer<MethodDtoBuilder>... methodBuilderConsumers) {
    for (Consumer<MethodDtoBuilder> consumer : methodBuilderConsumers) {
      method(consumer);
    }
    return this;
  }

  /**
   * Sets the value for <code>methods</code> by invoking the provided supplier.
   *
   * <p>Configures {@link NestedTypeDto#getMethods()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.methods(() -> List.of(MethodDtoBuilder.create().methodName("run").build()));
   * }</pre>
   *
   * @param methodsSupplier supplier for the replacement collection (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder methods(Supplier<List<MethodDto>> methodsSupplier) {
    this.methods = changedValue(methodsSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>methods</code>.
   *
   * <p>Configures {@link NestedTypeDto#getMethods()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.methods(List.of(MethodDtoBuilder.create().methodName("run").build()));
   * }</pre>
   *
   * @param methods the replacement collection (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder methods(List<MethodDto> methods) {
    this.methods = changedValue(methods);
    return this;
  }

  /**
   * Sets the value for <code>typeName</code> by executing the provided consumer.
   *
   * <p>Generated from setter {@link NestedTypeDto#setTypeName(String) setTypeName(String typeName)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.typeName(sb -> sb.append("text"));
   * }</pre>
   *
   * @param typeNameStringBuilderConsumer consumer providing an instance of typeName
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder typeName(Consumer<StringBuilder> typeNameStringBuilderConsumer) {
    StringBuilder builder = new StringBuilder();
    typeNameStringBuilderConsumer.accept(builder);
    this.typeName = changedValue(builder.toString());
    return this;
  }

  /**
   * Sets the value for <code>typeName</code> by invoking the provided supplier.
   *
   * <p>Generated from setter {@link NestedTypeDto#setTypeName(String) setTypeName(String typeName)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.typeName(() -> "example typeName");
   * }</pre>
   *
   * @param typeNameSupplier supplier for typeName
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder typeName(Supplier<String> typeNameSupplier) {
    this.typeName = changedValue(typeNameSupplier.get());
    return this;
  }

  /**
   * Sets the String value for <code>typeName</code> by using String.format(format, args). See
   * {@link String#format(String, Object...)} for details.
   *
   * <p>Generated from setter {@link NestedTypeDto#setTypeName(String) setTypeName(String typeName)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.typeName("Hello %s", "World");
   * }</pre>
   *
   * @param format A format string
   * @param args Arguments referenced by the format specifiers in the format string.
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder typeName(String format, Object... args) {
    this.typeName = changedValue(String.format(format, args));
    return this;
  }

  /**
   * Sets the value for <code>typeName</code>.
   *
   * <p>Generated from setter {@link NestedTypeDto#setTypeName(String) setTypeName(String typeName)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.typeName("example typeName");
   * }</pre>
   *
   * @param typeName typeName
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder typeName(String typeName) {
    this.typeName = changedValue(typeName);
    return this;
  }

  /**
   * Sets the value for <code>visibility</code> by invoking the provided supplier.
   *
   * <p>Generated from setter {@link NestedTypeDto#setVisibility(AccessModifier)
   * setVisibility(AccessModifier visibility)}
   *
   * @param visibilitySupplier supplier for visibility
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder visibility(Supplier<AccessModifier> visibilitySupplier) {
    this.visibility = changedValue(visibilitySupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>visibility</code>.
   *
   * <p>Generated from setter {@link NestedTypeDto#setVisibility(AccessModifier)
   * setVisibility(AccessModifier visibility)}
   *
   * @param visibility visibility
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder visibility(AccessModifier visibility) {
    this.visibility = changedValue(visibility);
    return this;
  }

  /**
   * Conditionally applies builder modifications if the condition is true.
   *
   * @param condition the condition to evaluate
   * @param yesCondition the consumer to apply if condition is true
   * @return this builder instance
   */
  public NestedTypeDtoBuilder conditional(
      BooleanSupplier condition, Consumer<NestedTypeDtoBuilder> yesCondition) {
    return conditional(condition, yesCondition, null);
  }

  /**
   * Conditionally applies builder modifications based on a condition evaluation.
   *
   * @param condition the condition to evaluate
   * @param trueCase the consumer to apply if condition is true
   * @param falseCase the consumer to apply if condition is false (can be null)
   * @return this builder instance
   */
  public NestedTypeDtoBuilder conditional(
      BooleanSupplier condition,
      Consumer<NestedTypeDtoBuilder> trueCase,
      Consumer<NestedTypeDtoBuilder> falseCase) {
    if (condition.getAsBoolean()) {
      trueCase.accept(this);
    } else if (falseCase != null) {
      falseCase.accept(this);
    }
    return this;
  }

  /**
   * Sets the value for <code>genericParameters</code>.
   *
   * @param parameters the replacement collection (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder genericParameters(List<GenericParameterDto> parameters) {
    this.genericParameters = changedValue(parameters);
    return this;
  }

  /**
   * Sets the value for <code>genericParameters</code> by invoking the provided supplier.
   *
   * @param parameters supplier for the replacement collection (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder genericParameters(Supplier<List<GenericParameterDto>> parameters) {
    return genericParameters(parameters.get());
  }

  /**
   * Adds a generic parameter element to <code>genericParameters</code>.
   *
   * @param element the element to add
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder genericParameter(GenericParameterDto element) {
    List<GenericParameterDto> newCollection;
    if (this.genericParameters.isSet()) {
      newCollection = new ArrayList<>(this.genericParameters.value());
    } else {
      newCollection = new ArrayList<>();
    }
    newCollection.add(element);
    this.genericParameters = changedValue(newCollection);
    return this;
  }

  /**
   * Adds a generic parameter configured through its builder.
   *
   * @param genericParameterBuilderConsumer consumer configuring the new element (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder genericParameter(
      Consumer<GenericParameterDtoBuilder> genericParameterBuilderConsumer) {
    GenericParameterDtoBuilder elementBuilder = GenericParameterDtoBuilder.create();
    genericParameterBuilderConsumer.accept(elementBuilder);
    return genericParameter(elementBuilder.build());
  }

  /**
   * Adds generic parameters, each configured through its builder.
   *
   * @param genericParameterBuilderConsumers consumers configuring the new elements (not null)
   * @return current instance of builder
   */
  @SafeVarargs
  public final NestedTypeDtoBuilder genericParameters(
      Consumer<GenericParameterDtoBuilder>... genericParameterBuilderConsumers) {
    for (Consumer<GenericParameterDtoBuilder> consumer : genericParameterBuilderConsumers) {
      genericParameter(consumer);
    }
    return this;
  }

  /**
   * Adds all elements to <code>genericParameters</code>.
   *
   * @param elements the elements to add
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder genericParameter(GenericParameterDto... elements) {
    for (GenericParameterDto element : elements) {
      genericParameter(element);
    }
    return this;
  }

  /**
   * Adds a generic parameter with the given name.
   *
   * @param name the name of the generic parameter
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder genericParameter(String name) {
    return genericParameter(GenericParameterDtoBuilder.create().name(name).build());
  }

  /**
   * Adds a generic parameter with the given name and upper bounds.
   *
   * @param name the name of the generic parameter
   * @param upperBounds the upper bounds of the generic parameter
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder genericParameter(String name, TypeName... upperBounds) {
    return genericParameter(
        GenericParameterDtoBuilder.create().name(name).upperBounds(upperBounds).build());
  }

  /**
   * Adds a generic parameter with the given name and upper bound classes.
   *
   * @param name the name of the generic parameter
   * @param upperBounds upper bound classes of the generic parameter
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder genericParameterWithUpperBound(String name, Class<?>... upperBounds) {
    return genericParameter(
        name, java.util.Arrays.stream(upperBounds).map(TypeName::of).toArray(TypeName[]::new));
  }

  /**
   * Adds a single element to <code>classFields</code>.
   *
   * <p>Configures {@link NestedTypeDto#getClassFields()}.
   *
   * @param element the element to add
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder classField(ClassFieldDto element) {
    List<ClassFieldDto> newCollection;
    if (this.classFields.isSet()) {
      newCollection = new ArrayList<>(this.classFields.value());
    } else {
      newCollection = new ArrayList<>();
    }
    newCollection.add(element);
    this.classFields = changedValue(newCollection);
    return this;
  }

  /**
   * Appends one element to <code>classFields</code>, configured through its builder.
   *
   * @param classFieldBuilderConsumer consumer configuring the new element (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder classField(Consumer<ClassFieldDtoBuilder> classFieldBuilderConsumer) {
    ClassFieldDtoBuilder elementBuilder = ClassFieldDtoBuilder.create();
    classFieldBuilderConsumer.accept(elementBuilder);
    return classField(elementBuilder.build());
  }

  /**
   * Appends elements to <code>classFields</code>, each configured through its builder.
   *
   * @param classFieldBuilderConsumers consumers configuring the new elements (not null)
   * @return current instance of builder
   */
  @SafeVarargs
  public final NestedTypeDtoBuilder classFields(
      Consumer<ClassFieldDtoBuilder>... classFieldBuilderConsumers) {
    for (Consumer<ClassFieldDtoBuilder> consumer : classFieldBuilderConsumers) {
      classField(consumer);
    }
    return this;
  }

  /**
   * Sets the value for <code>classFields</code> by invoking the provided supplier.
   *
   * <p>Configures {@link NestedTypeDto#getClassFields()}.
   *
   * @param classFieldsSupplier supplier for the replacement collection (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder classFields(Supplier<List<ClassFieldDto>> classFieldsSupplier) {
    this.classFields = changedValue(classFieldsSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>classFields</code>.
   *
   * <p>Configures {@link NestedTypeDto#getClassFields()}.
   *
   * @param classFields the replacement collection (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder classFields(List<ClassFieldDto> classFields) {
    this.classFields = changedValue(classFields);
    return this;
  }

  /**
   * Adds a single element to <code>constructors</code>.
   *
   * <p>Configures {@link NestedTypeDto#getConstructors()}.
   *
   * @param element the element to add
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder constructor(ConstructorDto element) {
    List<ConstructorDto> newCollection;
    if (this.constructors.isSet()) {
      newCollection = new ArrayList<>(this.constructors.value());
    } else {
      newCollection = new ArrayList<>();
    }
    newCollection.add(element);
    this.constructors = changedValue(newCollection);
    return this;
  }

  /**
   * Appends one element to <code>constructors</code>, configured through its builder.
   *
   * @param constructorBuilderConsumer consumer configuring the new element (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder constructor(
      Consumer<ConstructorDtoBuilder> constructorBuilderConsumer) {
    ConstructorDtoBuilder elementBuilder = ConstructorDtoBuilder.create();
    constructorBuilderConsumer.accept(elementBuilder);
    return constructor(elementBuilder.build());
  }

  /**
   * Appends elements to <code>constructors</code>, each configured through its builder.
   *
   * @param constructorBuilderConsumers consumers configuring the new elements (not null)
   * @return current instance of builder
   */
  @SafeVarargs
  public final NestedTypeDtoBuilder constructors(
      Consumer<ConstructorDtoBuilder>... constructorBuilderConsumers) {
    for (Consumer<ConstructorDtoBuilder> consumer : constructorBuilderConsumers) {
      constructor(consumer);
    }
    return this;
  }

  /**
   * Sets the value for <code>constructors</code> by invoking the provided supplier.
   *
   * <p>Configures {@link NestedTypeDto#getConstructors()}.
   *
   * @param constructorsSupplier supplier for the replacement collection (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder constructors(Supplier<List<ConstructorDto>> constructorsSupplier) {
    this.constructors = changedValue(constructorsSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>constructors</code>.
   *
   * <p>Configures {@link NestedTypeDto#getConstructors()}.
   *
   * @param constructors the replacement collection (not null)
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder constructors(List<ConstructorDto> constructors) {
    this.constructors = changedValue(constructors);
    return this;
  }

  /**
   * Marks the member as static by setting <code>isStatic</code> to true.
   *
   * <p>Generated from setter {@link NestedTypeDto#setStatic(boolean)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.isStatic();
   * }</pre>
   *
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder isStatic() {
    return isStatic(true);
  }

  /**
   * Sets the value for <code>isStatic</code>.
   *
   * <p>Generated from setter {@link NestedTypeDto#setStatic(boolean)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.isStatic(true);
   * }</pre>
   *
   * @param isStatic true if the nested type should be static — inside interfaces and annotation
   *     types this has no effect because member types are implicitly static
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder isStatic(boolean isStatic) {
    this.isStatic = changedValue(isStatic);
    return this;
  }

  /**
   * Marks the member as final by setting <code>isFinal</code> to true.
   *
   * <p>Generated from setter {@link NestedTypeDto#setFinal(boolean)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.isFinal();
   * }</pre>
   *
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder isFinal() {
    return isFinal(true);
  }

  /**
   * Sets the value for <code>isFinal</code>.
   *
   * <p>Generated from setter {@link NestedTypeDto#setFinal(boolean)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.isFinal(true);
   * }</pre>
   *
   * @param isFinal true if the nested type should be final — final nested types cannot be extended
   * @return current instance of builder
   */
  public NestedTypeDtoBuilder isFinal(boolean isFinal) {
    this.isFinal = changedValue(isFinal);
    return this;
  }

  /**
   * Builds the configured DTO instance.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * NestedTypeDto result = builder.build();
   * }</pre>
   */
  @Override
  public NestedTypeDto build() {
    NestedTypeDto result = new NestedTypeDto();
    this.genericParameters.ifSet(
        values -> result.getGenericParameters().addAll(Objects.requireNonNull(values)));
    this.annotations.ifSet(
        values -> result.getAnnotations().addAll(Objects.requireNonNull(values)));
    this.classFields.ifSet(
        values -> result.getClassFields().addAll(Objects.requireNonNull(values)));
    this.constructors.ifSet(
        values -> result.getConstructors().addAll(Objects.requireNonNull(values)));
    this.javadoc.ifSet(result::setJavadoc);
    this.kind.ifSet(result::setKind);
    this.methods.ifSet(values -> result.getMethods().addAll(Objects.requireNonNull(values)));
    this.typeName.ifSet(result::setTypeName);
    this.visibility.ifSet(result::setVisibility);
    this.isStatic.ifSet(result::setStatic);
    this.isFinal.ifSet(result::setFinal);
    return result;
  }

  /**
   * Returns a string representation of this builder, including the state of each tracked field.
   *
   * @return string representation of the builder
   */
  @Override
  public String toString() {
    return new ToStringBuilder(this)
        .append("annotations", this.annotations)
        .append("classFields", this.classFields)
        .append("constructors", this.constructors)
        .append("genericParameters", this.genericParameters)
        .append("javadoc", this.javadoc)
        .append("kind", this.kind)
        .append("methods", this.methods)
        .append("typeName", this.typeName)
        .append("visibility", this.visibility)
        .toString();
  }

  /** Interface that can be implemented by the DTO to provide fluent modification methods. */
  public interface With {
    /**
     * Initializes a builder from an instance of this class, using methods of this builder to change
     * values and returns the new built object.
     *
     * @param b the consumer to apply modifications
     * @return the modified instance
     */
    default NestedTypeDto with(Consumer<NestedTypeDtoBuilder> b) {
      NestedTypeDtoBuilder builder;
      try {
        builder = new NestedTypeDtoBuilder(NestedTypeDto.class.cast(this));
      } catch (ClassCastException ex) {
        throw new IllegalArgumentException(
            "The interface 'NestedTypeDtoBuilder.With' should only be implemented by classes, which could be casted to 'NestedTypeDto'",
            ex);
      }
      b.accept(builder);
      return builder.build();
    }

    /**
     * Creates a builder initialized from this instance.
     *
     * @return a builder initialized with this instance's values
     */
    default NestedTypeDtoBuilder with() {
      try {
        return new NestedTypeDtoBuilder(NestedTypeDto.class.cast(this));
      } catch (ClassCastException ex) {
        throw new IllegalArgumentException(
            "The interface 'NestedTypeDtoBuilder.With' should only be implemented by classes, which could be casted to 'NestedTypeDto'",
            ex);
      }
    }
  }
}
