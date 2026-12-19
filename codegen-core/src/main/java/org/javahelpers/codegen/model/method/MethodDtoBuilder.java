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

package org.javahelpers.codegen.model.method;

import static org.javahelpers.codegen.builders.TrackedValue.changedValue;
import static org.javahelpers.codegen.builders.TrackedValue.initialValue;
import static org.javahelpers.codegen.builders.TrackedValue.initialValueOf;
import static org.javahelpers.codegen.builders.TrackedValue.unsetValue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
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
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.codegen.model.type.GenericParameterDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameList;
import org.javahelpers.codegen.model.type.TypeNameMap;
import org.javahelpers.codegen.model.type.TypeNameSet;

/**
 * Builder for {@code org.javahelpers.codegen.model.method.MethodDto}.
 *
 * <p>This builder provides a fluent API for creating instances of
 * org.javahelpers.codegen.model.method.MethodDto with method chaining and validation. Use the
 * static {@code create()} method to obtain a new builder instance, configure the desired properties
 * using the setter methods, and then call {@code build()} to create the final DTO.
 *
 * <h4>Example:</h4>
 *
 * <pre>{@code
 * MethodDto result = MethodDtoBuilder.create()
 *     .methodName("example methodName")
 *     .methodName("Hello %s", "World")
 *     .methodName(() -> "example methodName")
 *     .methodName(sb -> sb.append("text"))
 *     .annotations(List.of(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build()))
 *     .annotations(() -> List.of(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build()))
 *     .annotation(element -> element.annotationType(Deprecated.class))
 *     .annotation(first -> first.annotationType(Deprecated.class), second -> second.annotationType(Deprecated.class))
 *     .annotation(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build())
 *     .code("example code")
 *     .code("Hello %s", "World")
 *     .code(() -> "example code")
 *     .code(sb -> sb.append("text"))
 *     .genericParameters(List.of(GenericParameterDtoBuilder.create().build()))
 *     .genericParameters(() -> List.of(GenericParameterDtoBuilder.create().build()))
 *     .genericParameter(element -> {})
 *     .genericParameter(first -> {}, second -> {})
 *     .genericParameter(GenericParameterDtoBuilder.create().build())
 *     .javadoc(new JavadocDto())
 *     .javadoc(JavadocDto::new)
 *     .javadoc(javadocDtoBuilder -> javadocDtoBuilder)
 *     .methodCodeDto(new MethodCodeDto())
 *     .methodCodeDto(MethodCodeDto::new)
 *     .methodCodeDto(methodCodeDtoBuilder -> methodCodeDtoBuilder)
 *     .parameters(List.of(MethodParameterDtoBuilder.create().parameterName("value").parameterTypeName(String.class).build()))
 *     .parameters(() -> List.of(MethodParameterDtoBuilder.create().parameterName("value").parameterTypeName(String.class).build()))
 *     .parameter(element -> element.parameterName("value").parameterTypeName(String.class))
 *     .parameter(first -> first.parameterName("value").parameterTypeName(String.class), second -> second.parameterName("value").parameterTypeName(String.class))
 *     .parameter(MethodParameterDtoBuilder.create().parameterName("value").parameterTypeName(String.class).build())
 *     .isStatic(true)
 *     .isStatic()
 *     .build();
 * }</pre>
 */
public class MethodDtoBuilder implements IBuilderBase<MethodDto> {

  /** Tracked value for <code>methodName</code>: methodName. */
  private TrackedValue<String> methodName = unsetValue();

  /** Tracked value for <code>returnType</code>: returnType. */
  private TrackedValue<TypeName> returnType = unsetValue();

  /** Tracked value for <code>annotations</code>: the replacement collection (not null). */
  private TrackedValue<List<AnnotationDto>> annotations = unsetValue();

  /** Tracked value for <code>code</code>: Codeformat with placeholders. */
  private TrackedValue<String> code = unsetValue();

  /** Tracked value for <code>genericParameters</code>: the replacement collection (not null). */
  private TrackedValue<List<GenericParameterDto>> genericParameters = unsetValue();

  /** Tracked value for <code>javadoc</code>: the Javadoc comment. */
  private TrackedValue<JavadocDto> javadoc = unsetValue();

  /** Tracked value for <code>methodCodeDto</code>: the structured method body (not null). */
  private TrackedValue<MethodCodeDto> methodCodeDto = unsetValue();

  /** Tracked value for <code>modifier</code>: access modifier of type {@code AccessModifier}. */
  private TrackedValue<AccessModifier> modifier = unsetValue();

  /** Tracked value for <code>parameters</code>: the replacement collection (not null). */
  private TrackedValue<List<MethodParameterDto>> parameters = unsetValue();

  /**
   * Tracked value for <code>isStatic</code>: true if the method should be static, false otherwise.
   */
  private TrackedValue<Boolean> isStatic = unsetValue();

  /** Empty constructor of builder for {@code org.javahelpers.codegen.model.method.MethodDto}. */
  public MethodDtoBuilder() {}

  /**
   * Initialisation of builder for {@code org.javahelpers.codegen.model.method.MethodDto} by a
   * instance.
   *
   * @param instance object instance for initialisiation
   */
  public MethodDtoBuilder(MethodDto instance) {
    this.methodName = initialValue(instance.getMethodName());
    this.returnType = initialValue(instance.getReturnType());
    this.annotations = initialValue(instance.getAnnotations());
    this.genericParameters = initialValue(instance.getGenericParameters());
    this.javadoc = initialValue(instance.getJavadoc());
    this.methodCodeDto = initialValue(instance.getMethodCodeDto());
    this.modifier = initialValueOf(instance.getModifier());
    this.parameters = initialValue(instance.getParameters());
    this.isStatic = initialValue(instance.isStatic());
  }

  /**
   * Creating a new builder for {@code org.javahelpers.codegen.model.method.MethodDto}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDtoBuilder builder = MethodDtoBuilder.create();
   * }</pre>
   *
   * @return builder for {@code org.javahelpers.codegen.model.method.MethodDto}
   */
  public static MethodDtoBuilder create() {
    return new MethodDtoBuilder();
  }

  /**
   * Adds a single element to <code>annotations</code>.
   *
   * <p>Configures {@link MethodDto#getAnnotations()}.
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
  public MethodDtoBuilder annotation(AnnotationDto element) {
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
  public MethodDtoBuilder annotation(Class<?> annotationType) {
    return annotation(AnnotationDtoBuilder.create().annotationType(annotationType).build());
  }

  /**
   * Adds one annotation of the given type to <code>annotations</code>.
   *
   * @param packageName package of the annotation type
   * @param className simple name of the annotation type
   * @return current instance of builder
   */
  public MethodDtoBuilder annotation(String packageName, String className) {
    return annotation(AnnotationDtoBuilder.create().annotationType(packageName, className).build());
  }

  /**
   * Appends one element to <code>annotations</code>, configured through its builder.
   *
   * @param annotationBuilderConsumer consumer configuring the new element (not null)
   * @return current instance of builder
   */
  public MethodDtoBuilder annotation(Consumer<AnnotationDtoBuilder> annotationBuilderConsumer) {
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
  public final MethodDtoBuilder annotations(
      Consumer<AnnotationDtoBuilder>... annotationBuilderConsumers) {
    for (Consumer<AnnotationDtoBuilder> consumer : annotationBuilderConsumers) {
      annotation(consumer);
    }
    return this;
  }

  /**
   * Sets the value for <code>annotations</code> by invoking the provided supplier.
   *
   * <p>Configures {@link MethodDto#getAnnotations()}.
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
  public MethodDtoBuilder annotations(Supplier<List<AnnotationDto>> annotationsSupplier) {
    this.annotations = changedValue(annotationsSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>annotations</code>.
   *
   * <p>Configures {@link MethodDto#getAnnotations()}.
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
  public MethodDtoBuilder annotations(List<AnnotationDto> annotations) {
    this.annotations = changedValue(annotations);
    return this;
  }

  /**
   * Sets the value for <code>code</code> by executing the provided consumer.
   *
   * <p>Generated from setter {@link MethodDto#setCode(String) setCode(String code)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.code(sb -> sb.append("text"));
   * }</pre>
   *
   * @param codeStringBuilderConsumer consumer providing an instance of Codeformat with placeholders
   * @return current instance of builder
   */
  public MethodDtoBuilder code(Consumer<StringBuilder> codeStringBuilderConsumer) {
    StringBuilder builder = new StringBuilder();
    codeStringBuilderConsumer.accept(builder);
    this.code = changedValue(builder.toString());
    return this;
  }

  /**
   * Sets the value for <code>code</code> by invoking the provided supplier.
   *
   * <p>Generated from setter {@link MethodDto#setCode(String) setCode(String code)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.code(() -> "example code");
   * }</pre>
   *
   * @param codeSupplier supplier for Codeformat with placeholders
   * @return current instance of builder
   */
  public MethodDtoBuilder code(Supplier<String> codeSupplier) {
    this.code = changedValue(codeSupplier.get());
    return this;
  }

  /**
   * Sets the String value for <code>code</code> by using String.format(format, args). See {@link
   * String#format(String, Object...)} for details.
   *
   * <p>Generated from setter {@link MethodDto#setCode(String) setCode(String code)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.code("Hello %s", "World");
   * }</pre>
   *
   * @param format A format string
   * @param args Arguments referenced by the format specifiers in the format string.
   * @return current instance of builder
   */
  public MethodDtoBuilder code(String format, Object... args) {
    this.code = changedValue(String.format(format, args));
    return this;
  }

  /**
   * Sets the value for <code>code</code>.
   *
   * <p>Generated from setter {@link MethodDto#setCode(String) setCode(String code)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.code("example code");
   * }</pre>
   *
   * @param code Codeformat with placeholders
   * @return current instance of builder
   */
  public MethodDtoBuilder code(String code) {
    this.code = changedValue(code);
    return this;
  }

  /**
   * Adds a single element to <code>genericParameters</code>.
   *
   * <p>Configures {@link MethodDto#getGenericParameters()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.genericParameter(GenericParameterDtoBuilder.create().build());
   * }</pre>
   *
   * @param element the element to add
   * @return current instance of builder
   */
  public MethodDtoBuilder genericParameter(GenericParameterDto element) {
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
   * Appends one element to <code>genericParameters</code>, configured through its builder.
   *
   * @param genericParameterBuilderConsumer consumer configuring the new element (not null)
   * @return current instance of builder
   */
  public MethodDtoBuilder genericParameter(
      Consumer<GenericParameterDtoBuilder> genericParameterBuilderConsumer) {
    GenericParameterDtoBuilder elementBuilder = GenericParameterDtoBuilder.create();
    genericParameterBuilderConsumer.accept(elementBuilder);
    return genericParameter(elementBuilder.build());
  }

  /**
   * Appends elements to <code>genericParameters</code>, each configured through its builder.
   *
   * @param genericParameterBuilderConsumers consumers configuring the new elements (not null)
   * @return current instance of builder
   */
  @SafeVarargs
  public final MethodDtoBuilder genericParameters(
      Consumer<GenericParameterDtoBuilder>... genericParameterBuilderConsumers) {
    for (Consumer<GenericParameterDtoBuilder> consumer : genericParameterBuilderConsumers) {
      genericParameter(consumer);
    }
    return this;
  }

  /**
   * Sets the value for <code>genericParameters</code> by invoking the provided supplier.
   *
   * <p>Configures {@link MethodDto#getGenericParameters()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.genericParameters(() -> List.of(GenericParameterDtoBuilder.create().build()));
   * }</pre>
   *
   * @param genericParametersSupplier supplier for the replacement collection (not null)
   * @return current instance of builder
   */
  public MethodDtoBuilder genericParameters(
      Supplier<List<GenericParameterDto>> genericParametersSupplier) {
    this.genericParameters = changedValue(genericParametersSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>genericParameters</code>.
   *
   * <p>Configures {@link MethodDto#getGenericParameters()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.genericParameters(List.of(GenericParameterDtoBuilder.create().build()));
   * }</pre>
   *
   * @param genericParameters the replacement collection (not null)
   * @return current instance of builder
   */
  public MethodDtoBuilder genericParameters(List<GenericParameterDto> genericParameters) {
    this.genericParameters = changedValue(genericParameters);
    return this;
  }

  /**
   * Marks the member as static by setting <code>isStatic</code> to true.
   *
   * <p>Generated from setter {@link MethodDto#setStatic(boolean)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.isStatic();
   * }</pre>
   *
   * @return current instance of builder
   */
  public MethodDtoBuilder isStatic() {
    return isStatic(true);
  }

  /**
   * Sets the value for <code>isStatic</code>.
   *
   * <p>Generated from setter {@link MethodDto#setStatic(boolean) setStatic(boolean isStatic)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.isStatic(true);
   * }</pre>
   *
   * @param isStatic true if the method should be static, false otherwise
   * @return current instance of builder
   */
  public MethodDtoBuilder isStatic(boolean isStatic) {
    this.isStatic = changedValue(isStatic);
    return this;
  }

  /**
   * Sets the value for <code>javadoc</code> using a builder consumer that produces the value.
   *
   * <p>Generated from setter {@link MethodDto#setJavadoc(JavadocDto) setJavadoc(JavadocDto
   * javadoc)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.javadoc(javadocDtoBuilder -> javadocDtoBuilder);
   * }</pre>
   *
   * @param javadocBuilderConsumer consumer providing an instance of a builder for the Javadoc
   *     comment
   * @return current instance of builder
   */
  public MethodDtoBuilder javadoc(Consumer<JavadocDtoBuilder> javadocBuilderConsumer) {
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
   * <p>Generated from setter {@link MethodDto#setJavadoc(JavadocDto) setJavadoc(JavadocDto
   * javadoc)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.javadoc(JavadocDto::new);
   * }</pre>
   *
   * @param javadocSupplier supplier for the Javadoc comment
   * @return current instance of builder
   */
  public MethodDtoBuilder javadoc(Supplier<JavadocDto> javadocSupplier) {
    this.javadoc = changedValue(javadocSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>javadoc</code>.
   *
   * <p>Generated from setter {@link MethodDto#setJavadoc(JavadocDto) setJavadoc(JavadocDto
   * javadoc)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.javadoc(new JavadocDto());
   * }</pre>
   *
   * @param javadoc the Javadoc comment
   * @return current instance of builder
   */
  public MethodDtoBuilder javadoc(JavadocDto javadoc) {
    this.javadoc = changedValue(javadoc);
    return this;
  }

  /**
   * Sets the value for <code>methodCodeDto</code> using a builder consumer that produces the value.
   *
   * <p>Configures {@link MethodDto#getMethodCodeDto()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.methodCodeDto(methodCodeDtoBuilder -> methodCodeDtoBuilder);
   * }</pre>
   *
   * @param methodCodeDtoBuilderConsumer consumer providing an instance of a builder for the
   *     structured method body (not null)
   * @return current instance of builder
   */
  public MethodDtoBuilder methodCodeDto(
      Consumer<MethodCodeDtoBuilder> methodCodeDtoBuilderConsumer) {
    MethodCodeDtoBuilder builder =
        this.methodCodeDto.isSet()
            ? new MethodCodeDtoBuilder(this.methodCodeDto.value())
            : MethodCodeDtoBuilder.create();
    methodCodeDtoBuilderConsumer.accept(builder);
    this.methodCodeDto = changedValue(builder.build());
    return this;
  }

  /**
   * Sets the value for <code>methodCodeDto</code> by invoking the provided supplier.
   *
   * <p>Configures {@link MethodDto#getMethodCodeDto()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.methodCodeDto(MethodCodeDto::new);
   * }</pre>
   *
   * @param methodCodeDtoSupplier supplier for the structured method body (not null)
   * @return current instance of builder
   */
  public MethodDtoBuilder methodCodeDto(Supplier<MethodCodeDto> methodCodeDtoSupplier) {
    this.methodCodeDto = changedValue(methodCodeDtoSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>methodCodeDto</code>.
   *
   * <p>Configures {@link MethodDto#getMethodCodeDto()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.methodCodeDto(new MethodCodeDto());
   * }</pre>
   *
   * @param methodCodeDto the structured method body (not null)
   * @return current instance of builder
   */
  public MethodDtoBuilder methodCodeDto(MethodCodeDto methodCodeDto) {
    this.methodCodeDto = changedValue(methodCodeDto);
    return this;
  }

  /**
   * Sets the value for <code>methodName</code> by executing the provided consumer.
   *
   * <p>Generated from parameter in constructor {@link MethodDto#MethodDto(String, TypeName)
   * MethodDto(String methodName, TypeName returnType)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.methodName(sb -> sb.append("text"));
   * }</pre>
   *
   * @param methodNameStringBuilderConsumer consumer providing an instance of methodName
   * @return current instance of builder
   */
  public MethodDtoBuilder methodName(Consumer<StringBuilder> methodNameStringBuilderConsumer) {
    StringBuilder builder = new StringBuilder();
    methodNameStringBuilderConsumer.accept(builder);
    this.methodName = changedValue(builder.toString());
    return this;
  }

  /**
   * Sets the value for <code>methodName</code> by invoking the provided supplier.
   *
   * <p>Generated from parameter in constructor {@link MethodDto#MethodDto(String, TypeName)
   * MethodDto(String methodName, TypeName returnType)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.methodName(() -> "example methodName");
   * }</pre>
   *
   * @param methodNameSupplier supplier for methodName
   * @return current instance of builder
   */
  public MethodDtoBuilder methodName(Supplier<String> methodNameSupplier) {
    this.methodName = changedValue(methodNameSupplier.get());
    return this;
  }

  /**
   * Sets the String value for <code>methodName</code> by using String.format(format, args). See
   * {@link String#format(String, Object...)} for details.
   *
   * <p>Generated from parameter in constructor {@link MethodDto#MethodDto(String, TypeName)
   * MethodDto(String methodName, TypeName returnType)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.methodName("Hello %s", "World");
   * }</pre>
   *
   * @param format A format string
   * @param args Arguments referenced by the format specifiers in the format string.
   * @return current instance of builder
   */
  public MethodDtoBuilder methodName(String format, Object... args) {
    this.methodName = changedValue(String.format(format, args));
    return this;
  }

  /**
   * Sets the value for <code>methodName</code>.
   *
   * <p>Generated from parameter in constructor {@link MethodDto#MethodDto(String, TypeName)
   * MethodDto(String methodName, TypeName returnType)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.methodName("example methodName");
   * }</pre>
   *
   * @param methodName methodName
   * @return current instance of builder
   */
  public MethodDtoBuilder methodName(String methodName) {
    this.methodName = changedValue(methodName);
    return this;
  }

  /**
   * Sets the value for <code>modifier</code> by invoking the provided supplier.
   *
   * <p>Generated from setter {@link MethodDto#setModifier(AccessModifier)
   * setModifier(AccessModifier modifier)}
   *
   * @param modifierSupplier supplier for access modifier of type {@code AccessModifier}
   * @return current instance of builder
   */
  public MethodDtoBuilder modifier(Supplier<AccessModifier> modifierSupplier) {
    this.modifier = changedValue(modifierSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>modifier</code>.
   *
   * <p>Generated from setter {@link MethodDto#setModifier(AccessModifier)
   * setModifier(AccessModifier modifier)}
   *
   * @param modifier access modifier of type {@code AccessModifier}
   * @return current instance of builder
   */
  public MethodDtoBuilder modifier(AccessModifier modifier) {
    this.modifier = changedValue(modifier);
    return this;
  }

  /**
   * Adds a single element to <code>parameters</code>.
   *
   * <p>Configures {@link MethodDto#getParameters()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.parameter(MethodParameterDtoBuilder.create().parameterName("value").parameterTypeName(String.class).build());
   * }</pre>
   *
   * @param element the element to add
   * @return current instance of builder
   */
  public MethodDtoBuilder parameter(MethodParameterDto element) {
    List<MethodParameterDto> newCollection;
    if (this.parameters.isSet()) {
      newCollection = new ArrayList<>(this.parameters.value());
    } else {
      newCollection = new ArrayList<>();
    }
    newCollection.add(element);
    this.parameters = changedValue(newCollection);
    return this;
  }

  /**
   * Appends one element to <code>parameters</code>, configured through its builder.
   *
   * @param parameterBuilderConsumer consumer configuring the new element (not null)
   * @return current instance of builder
   */
  public MethodDtoBuilder parameter(Consumer<MethodParameterDtoBuilder> parameterBuilderConsumer) {
    MethodParameterDtoBuilder elementBuilder = MethodParameterDtoBuilder.create();
    parameterBuilderConsumer.accept(elementBuilder);
    return parameter(elementBuilder.build());
  }

  /**
   * Appends elements to <code>parameters</code>, each configured through its builder.
   *
   * @param parameterBuilderConsumers consumers configuring the new elements (not null)
   * @return current instance of builder
   */
  @SafeVarargs
  public final MethodDtoBuilder parameters(
      Consumer<MethodParameterDtoBuilder>... parameterBuilderConsumers) {
    for (Consumer<MethodParameterDtoBuilder> consumer : parameterBuilderConsumers) {
      parameter(consumer);
    }
    return this;
  }

  /**
   * Sets the value for <code>parameters</code> by invoking the provided supplier.
   *
   * <p>Configures {@link MethodDto#getParameters()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.parameters(() -> List.of(MethodParameterDtoBuilder.create().parameterName("value").parameterTypeName(String.class).build()));
   * }</pre>
   *
   * @param parametersSupplier supplier for the replacement collection (not null)
   * @return current instance of builder
   */
  public MethodDtoBuilder parameters(Supplier<List<MethodParameterDto>> parametersSupplier) {
    this.parameters = changedValue(parametersSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>parameters</code>.
   *
   * <p>Configures {@link MethodDto#getParameters()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * builder.parameters(List.of(MethodParameterDtoBuilder.create().parameterName("value").parameterTypeName(String.class).build()));
   * }</pre>
   *
   * @param parameters the replacement collection (not null)
   * @return current instance of builder
   */
  public MethodDtoBuilder parameters(List<MethodParameterDto> parameters) {
    this.parameters = changedValue(parameters);
    return this;
  }

  /**
   * Sets the value for <code>returnType</code> by invoking the provided supplier.
   *
   * <p>Generated from parameter in constructor {@link MethodDto#MethodDto(String, TypeName)
   * MethodDto(String methodName, TypeName returnType)}
   *
   * @param returnTypeSupplier supplier for returnType
   * @return current instance of builder
   */
  public MethodDtoBuilder returnType(Supplier<TypeName> returnTypeSupplier) {
    this.returnType = changedValue(returnTypeSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>returnType</code>.
   *
   * <p>Generated from parameter in constructor {@link MethodDto#MethodDto(String, TypeName)
   * MethodDto(String methodName, TypeName returnType)}
   *
   * @param returnType returnType
   * @return current instance of builder
   */
  public MethodDtoBuilder returnType(TypeName returnType) {
    this.returnType = changedValue(returnType);
    return this;
  }

  /**
   * Sets <code>returnType</code> to a TypeNameList built from the given list element type.
   *
   * @param elementClass the list element type
   * @return fluent {@code builder} instance
   */
  public MethodDtoBuilder returnTypeList(Class<?> elementClass) {
    return returnType(TypeNameList.of(elementClass));
  }

  /**
   * Sets <code>returnType</code> to a TypeNameList built from the given list element type.
   *
   * @param elementType the list element type
   * @return fluent {@code builder} instance
   */
  public MethodDtoBuilder returnTypeList(TypeName elementType) {
    return returnType(TypeNameList.of(elementType));
  }

  /**
   * Sets <code>returnType</code> to a TypeNameSet built from the given set element type.
   *
   * @param elementClass the set element type
   * @return fluent {@code builder} instance
   */
  public MethodDtoBuilder returnTypeSet(Class<?> elementClass) {
    return returnType(TypeNameSet.of(elementClass));
  }

  /**
   * Sets <code>returnType</code> to a TypeNameSet built from the given set element type.
   *
   * @param elementType the set element type
   * @return fluent {@code builder} instance
   */
  public MethodDtoBuilder returnTypeSet(TypeName elementType) {
    return returnType(TypeNameSet.of(elementType));
  }

  /**
   * Sets <code>returnType</code> to a TypeNameArray built from the given array component type.
   *
   * @param innerClass the array component type
   * @return fluent {@code builder} instance
   */
  public MethodDtoBuilder returnTypeArray(Class<?> innerClass) {
    return returnType(TypeNameArray.of(innerClass));
  }

  /**
   * Sets <code>returnType</code> to a TypeNameArray built from the given array component type.
   *
   * @param innerType the array component type
   * @return fluent {@code builder} instance
   */
  public MethodDtoBuilder returnTypeArray(TypeName innerType) {
    return returnType(TypeNameArray.of(innerType));
  }

  /**
   * Sets <code>returnType</code> to a TypeNameGeneric built from the given generic outer type and
   * type arguments.
   *
   * @param outerType the generic outer type and type arguments
   * @param innerTypeArguments the generic outer type and type arguments
   * @return fluent {@code builder} instance
   */
  public MethodDtoBuilder returnTypeGeneric(Class<?> outerType, Class<?>... innerTypeArguments) {
    return returnType(TypeNameGeneric.of(outerType, innerTypeArguments));
  }

  /**
   * Sets <code>returnType</code> to a TypeNameGeneric built from the given generic outer type and
   * type arguments.
   *
   * @param outerType the generic outer type and type arguments
   * @param innerTypeArguments the generic outer type and type arguments
   * @return fluent {@code builder} instance
   */
  public MethodDtoBuilder returnTypeGeneric(TypeName outerType, TypeName... innerTypeArguments) {
    return returnType(TypeNameGeneric.of(outerType, innerTypeArguments));
  }

  /**
   * Sets <code>returnType</code> to a TypeNameMap built from the given map key and value types.
   *
   * @param keyClass the map key and value types
   * @param valueClass the map key and value types
   * @return fluent {@code builder} instance
   */
  public MethodDtoBuilder returnTypeMap(Class<?> keyClass, Class<?> valueClass) {
    return returnType(TypeNameMap.of(keyClass, valueClass));
  }

  /**
   * Sets <code>returnType</code> to a TypeNameMap built from the given map key and value types.
   *
   * @param keyType the map key and value types
   * @param valueType the map key and value types
   * @return fluent {@code builder} instance
   */
  public MethodDtoBuilder returnTypeMap(TypeName keyType, TypeName valueType) {
    return returnType(TypeNameMap.of(keyType, valueType));
  }

  /**
   * Sets <code>returnType</code> by class.
   *
   * @param returnType the class to set as <code>returnType</code>
   * @return fluent {@code builder} instance
   */
  public MethodDtoBuilder returnType(Class<?> returnType) {
    return returnType(TypeName.of(returnType));
  }

  /**
   * Sets the value for <code>returnType</code> from package and class name.
   *
   * @param packageName the package of the type
   * @param className the simple name of the type
   * @return current instance of builder
   */
  public MethodDtoBuilder returnType(String packageName, String className) {
    return returnType(new TypeName(packageName, className));
  }

  /**
   * Conditionally applies builder modifications if the condition is true.
   *
   * @param condition the condition to evaluate
   * @param yesCondition the consumer to apply if condition is true
   * @return this builder instance
   */
  public MethodDtoBuilder conditional(
      BooleanSupplier condition, Consumer<MethodDtoBuilder> yesCondition) {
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
  public MethodDtoBuilder conditional(
      BooleanSupplier condition,
      Consumer<MethodDtoBuilder> trueCase,
      Consumer<MethodDtoBuilder> falseCase) {
    if (condition.getAsBoolean()) {
      trueCase.accept(this);
    } else if (falseCase != null) {
      falseCase.accept(this);
    }
    return this;
  }

  /**
   * Adds a parameter with the given type and name.
   *
   * @param type the parameter type
   * @param name the parameter name
   * @return current instance of builder
   */
  public MethodDtoBuilder parameter(Class<?> type, String name) {
    return parameter(
        MethodParameterDtoBuilder.create().parameterTypeName(type).parameterName(name).build());
  }

  /**
   * Adds a parameter with the given type and name.
   *
   * @param type the parameter type
   * @param name the parameter name
   * @return current instance of builder
   */
  public MethodDtoBuilder parameter(TypeName type, String name) {
    return parameter(
        MethodParameterDtoBuilder.create().parameterTypeName(type).parameterName(name).build());
  }

  /**
   * Adds an unbounded generic parameter with the given name.
   *
   * @param name the name of the generic parameter
   * @return current instance of builder
   */
  public MethodDtoBuilder genericParameter(String name) {
    return genericParameter(GenericParameterDtoBuilder.create().name(name).build());
  }

  /**
   * Adds a generic parameter with the given name and upper bounds.
   *
   * @param name the name of the generic parameter
   * @param upperBounds the upper bounds of the generic parameter
   * @return current instance of builder
   */
  public MethodDtoBuilder genericParameter(String name, TypeName... upperBounds) {
    return genericParameter(
        GenericParameterDtoBuilder.create().name(name).upperBounds(upperBounds).build());
  }

  /**
   * Adds a generic parameter with the given name and upper bound classes.
   *
   * @param name name of the generic parameter
   * @param upperBounds upper bound classes of the generic parameter
   * @return this builder instance
   */
  public MethodDtoBuilder genericParameterWithUpperBound(String name, Class<?>... upperBounds) {
    return genericParameter(
        name, Arrays.stream(upperBounds).map(TypeName::of).toArray(TypeName[]::new));
  }

  /**
   * Creates the result instance; subclasses may override to produce specialized method types.
   *
   * @param methodName the method name
   * @param returnType the return type
   * @return the new instance
   */
  protected MethodDto createResult(String methodName, TypeName returnType) {
    return new MethodDto(methodName, returnType);
  }

  /**
   * Builds the configured DTO instance.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result = builder.build();
   * }</pre>
   */
  @Override
  public MethodDto build() {
    if (!this.methodName.isSet()) {
      throw new IllegalStateException(
          "Required field 'methodName' must be set before calling build()");
    }
    if (this.methodName.value() == null) {
      throw new IllegalStateException(
          "Field 'methodName' is marked as non-null but null value was provided");
    }
    if (this.isStatic.isSet() && this.isStatic.value() == null) {
      throw new IllegalStateException(
          "Field 'isStatic' is marked as non-null but null value was provided");
    }
    MethodDto result = createResult(this.methodName.value(), this.returnType.value());
    this.annotations.ifSet(
        values -> result.getAnnotations().addAll(Objects.requireNonNull(values)));
    this.code.ifSet(result::setCode);
    this.genericParameters.ifSet(
        values -> result.getGenericParameters().addAll(Objects.requireNonNull(values)));
    this.javadoc.ifSet(result::setJavadoc);
    this.methodCodeDto.ifSet(
        methodCode -> {
          Objects.requireNonNull(methodCode, "methodCode");
          result.getMethodCodeDto().setCodeFormat(methodCode.getCodeFormat());
          methodCode.getCodeArguments().forEach(result.getMethodCodeDto()::addCodeArgument);
          result.getMethodCodeDto().getCodeBlockImports().addAll(methodCode.getCodeBlockImports());
        });
    this.modifier.ifSet(result::setModifier);
    this.parameters.ifSet(values -> result.getParameters().addAll(Objects.requireNonNull(values)));
    this.isStatic.ifSet(result::setStatic);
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
    MethodDtoBuilder that = (MethodDtoBuilder) o;
    return new EqualsBuilder()
        .append(methodName, that.methodName)
        .append(returnType, that.returnType)
        .append(annotations, that.annotations)
        .append(code, that.code)
        .append(genericParameters, that.genericParameters)
        .append(javadoc, that.javadoc)
        .append(methodCodeDto, that.methodCodeDto)
        .append(modifier, that.modifier)
        .append(parameters, that.parameters)
        .append(isStatic, that.isStatic)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(methodName)
        .append(returnType)
        .append(annotations)
        .append(code)
        .append(genericParameters)
        .append(javadoc)
        .append(methodCodeDto)
        .append(modifier)
        .append(parameters)
        .append(isStatic)
        .toHashCode();
  }

  /**
   * Returns a string representation of this builder, including the state of each tracked field.
   *
   * @return string representation of the builder
   */
  @Override
  public String toString() {
    return new ToStringBuilder(this)
        .append("methodName", this.methodName)
        .append("returnType", this.returnType)
        .append("annotations", this.annotations)
        .append("code", this.code)
        .append("genericParameters", this.genericParameters)
        .append("javadoc", this.javadoc)
        .append("methodCodeDto", this.methodCodeDto)
        .append("modifier", this.modifier)
        .append("parameters", this.parameters)
        .append("isStatic", this.isStatic)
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
    default MethodDto with(Consumer<MethodDtoBuilder> b) {
      MethodDtoBuilder builder;
      try {
        builder = new MethodDtoBuilder(MethodDto.class.cast(this));
      } catch (ClassCastException ex) {
        throw new IllegalArgumentException(
            "The interface 'MethodDtoBuilder.With' should only be implemented by classes, which could be casted to 'MethodDto'",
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
    default MethodDtoBuilder with() {
      try {
        return new MethodDtoBuilder(MethodDto.class.cast(this));
      } catch (ClassCastException ex) {
        throw new IllegalArgumentException(
            "The interface 'MethodDtoBuilder.With' should only be implemented by classes, which could be casted to 'MethodDto'",
            ex);
      }
    }
  }
}
