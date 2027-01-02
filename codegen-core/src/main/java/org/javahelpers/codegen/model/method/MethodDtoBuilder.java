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
 * <p>The examples combine compatible settings and retain distinct objects for mutually exclusive
 * overloads.
 *
 * <h4>Example:</h4>
 *
 * <pre>{@code
 * MethodDto getter =
 *     MethodDtoBuilder.create()
 *         .annotation(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build())
 *         .code(sb -> sb.append("return name;"))
 *         .genericParameter(GenericParameterDtoBuilder.create().name("T").build())
 *         .isStatic()
 *         .isFinal()
 *         .javadoc(b -> b.description("Returns the person's display name."))
 *         .methodName(sb -> sb.append("getName"))
 *         .modifier(() -> AccessModifier.PUBLIC)
 *         .parameter(
 *             MethodParameterDtoBuilder.create()
 *                 .parameterName("name")
 *                 .parameterTypeName(String.class)
 *                 .build())
 *         .returnType(() -> TypeName.of(String.class))
 *         .build();
 * MethodDto getterByClass =
 *     new MethodDtoBuilder()
 *         .annotation(Deprecated.class)
 *         .code(() -> "return name;")
 *         .genericParameter(b -> b.name("T"))
 *         .isStatic(true)
 *         .isFinal(true)
 *         .javadoc(
 *             () -> JavadocDtoBuilder.create().description("Returns the person's display name.").build())
 *         .methodName(() -> "getName")
 *         .modifier(AccessModifier.PUBLIC)
 *         .parameter(
 *             b -> {
 *               b.parameterName("name");
 *               b.parameterTypeName(String.class);
 *             })
 *         .returnType(TypeName.of(String.class))
 *         .build();
 * MethodDto getterByPackageAndName =
 *     new MethodDtoBuilder(getter)
 *         .annotation("java.lang", "Deprecated")
 *         .code("%s", "return name;")
 *         .genericParameters(b -> b.name("T"))
 *         .javadoc(
 *             JavadocDtoBuilder.create().description("Returns the person's display name.").build())
 *         .methodName("%s", "getName")
 *         .parameters(
 *             b -> {
 *               b.parameterName("name");
 *               b.parameterTypeName(String.class);
 *             })
 *         .returnType(String.class)
 *         .build();
 * MethodDto getterFromConsumer =
 *     MethodDtoBuilder.create()
 *         .annotation(b -> b.annotationType(Deprecated.class))
 *         .code("return name;")
 *         .genericParameters(
 *             () -> List.of(GenericParameterDtoBuilder.create().name("T").build()))
 *         .methodName("getName")
 *         .parameters(
 *             () ->
 *                 List.of(
 *                     MethodParameterDtoBuilder.create()
 *                         .parameterName("name")
 *                         .parameterTypeName(String.class)
 *                         .build()))
 *         .returnType("java.lang", "String")
 *         .build();
 * MethodDto aliasesGetter =
 *     MethodDtoBuilder.create()
 *         .methodName("getAliases")
 *         .annotations(b -> b.annotationType(Deprecated.class))
 *         .genericParameters(List.of(GenericParameterDtoBuilder.create().name("T").build()))
 *         .methodCodeDto(b -> b.codeFormat("return name;"))
 *         .parameters(
 *             List.of(
 *                 MethodParameterDtoBuilder.create()
 *                     .parameterName("name")
 *                     .parameterTypeName(String.class)
 *                     .build()))
 *         .returnTypeList(String.class)
 *         .conditional(
 *             () -> Boolean.getBoolean("person.useDisplayName"), b -> b.methodName("getDisplayName"))
 *         .build();
 * MethodDto aliasesGetterFromSupplier =
 *     MethodDtoBuilder.create()
 *         .annotations(
 *             () -> List.of(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build()))
 *         .methodCodeDto(() -> MethodCodeDtoBuilder.create().codeFormat("return name;").build())
 *         .returnTypeList(TypeName.of(String.class))
 *         .conditional(
 *             () -> Boolean.getBoolean("person.useDisplayName"),
 *             b -> b.methodName("getDisplayName"),
 *             b -> b.methodName("getName"))
 *         .parameter(String.class, "name")
 *         .genericParameter("T")
 *         .build();
 * MethodDto uniqueAliasesGetter =
 *     MethodDtoBuilder.create()
 *         .methodName("getAliases")
 *         .annotations(
 *             List.of(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build()))
 *         .methodCodeDto(MethodCodeDtoBuilder.create().codeFormat("return name;").build())
 *         .returnTypeSet(String.class)
 *         .parameter(new TypeName("org.example", "Person"), "name")
 *         .genericParameter("T", TypeName.of(Number.class))
 *         .build();
 * MethodDto uniqueAliasesGetterFromTypeName =
 *     MethodDtoBuilder.create()
 *         .methodName("getAliases")
 *         .returnTypeSet(TypeName.of(String.class))
 *         .genericParameterWithUpperBound("T", Number.class)
 *         .build();
 * MethodDto aliasesArrayGetter =
 *     MethodDtoBuilder.create()
 *         .methodName("getAliases")
 *         .returnTypeArray(String.class)
 *         .build();
 * MethodDto aliasesArrayGetterFromTypeName =
 *     MethodDtoBuilder.create()
 *         .methodName("getAliases")
 *         .returnTypeArray(TypeName.of(String.class))
 *         .build();
 * MethodDto genericAliasesGetter =
 *     MethodDtoBuilder.create()
 *         .methodName("getAliases")
 *         .returnTypeGeneric(List.class, String.class)
 *         .build();
 * MethodDto genericAliasesGetterFromTypeName =
 *     MethodDtoBuilder.create()
 *         .methodName("getAliases")
 *         .returnTypeGeneric(TypeName.of(List.class), TypeName.of(String.class))
 *         .build();
 * MethodDto namesByLocaleGetter =
 *     MethodDtoBuilder.create()
 *         .methodName("getNamesByLocale")
 *         .returnTypeMap(String.class, String.class)
 *         .build();
 * MethodDto namesByLocaleGetterFromTypeName =
 *     MethodDtoBuilder.create()
 *         .methodName("getNamesByLocale")
 *         .returnTypeMap(TypeName.of(String.class), TypeName.of(String.class))
 *         .build();
 * MethodDto updatedGetter =
 *     getter
 *         .with(b -> b.methodName("getPreferredName"));
 * MethodDto revisedGetter =
 *     getter
 *         .with()
 *         .methodName("getPreferredName")
 *         .javadoc(JavadocDtoBuilder.create().description("Returns the preferred name.").build())
 *         .build();
 * }</pre>
 */
public final class MethodDtoBuilder implements IBuilderBase<MethodDto> {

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

  /** Tracked value for <code>isFinal</code>: true if the method should be final. */
  private TrackedValue<Boolean> isFinal = unsetValue();

  /**
   * Empty constructor of builder for {@code org.javahelpers.codegen.model.method.MethodDto}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     new MethodDtoBuilder()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .build();
   * }</pre>
   */
  public MethodDtoBuilder() {}

  /**
   * Initialisation of builder for {@code org.javahelpers.codegen.model.method.MethodDto} by a
   * instance.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto getter =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .build();
   * MethodDto copy =
   *     new MethodDtoBuilder(getter)
   *         .build();
   * }</pre>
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
    this.isFinal = initialValue(instance.isFinal());
  }

  /**
   * Creating a new builder for {@code org.javahelpers.codegen.model.method.MethodDto}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .annotation(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build())
   *         .build();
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .annotation(Deprecated.class)
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .annotation("java.lang", "Deprecated")
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .annotation(b -> b.annotationType(Deprecated.class))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .annotations(b -> b.annotationType(Deprecated.class))
   *         .build();
   * }</pre>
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .annotations(
   *             () -> List.of(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build()))
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .annotations(
   *             List.of(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build()))
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .code(sb -> sb.append("return name;"))
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .code(() -> "return name;")
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .code("%s", "return name;")
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .code("return name;")
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .genericParameter(GenericParameterDtoBuilder.create().name("T").build())
   *         .build();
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .genericParameter(b -> b.name("T"))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .genericParameters(b -> b.name("T"))
   *         .build();
   * }</pre>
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .genericParameters(
   *             () -> List.of(GenericParameterDtoBuilder.create().name("T").build()))
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .genericParameters(List.of(GenericParameterDtoBuilder.create().name("T").build()))
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .isStatic()
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .isStatic(true)
   *         .build();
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
   * Marks the method as final by setting <code>isFinal</code> to true.
   *
   * <p>Generated from setter {@link MethodDto#setFinal(boolean)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .isFinal()
   *         .build();
   * }</pre>
   *
   * @return current instance of builder
   */
  public MethodDtoBuilder isFinal() {
    return isFinal(true);
  }

  /**
   * Sets the value for <code>isFinal</code>.
   *
   * <p>Generated from setter {@link MethodDto#setFinal(boolean) setFinal(boolean isFinal)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .isFinal(true)
   *         .build();
   * }</pre>
   *
   * @param isFinal true if the method should be final, false otherwise
   * @return current instance of builder
   */
  public MethodDtoBuilder isFinal(boolean isFinal) {
    this.isFinal = changedValue(isFinal);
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .javadoc(b -> b.description("Returns the person's display name."))
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .javadoc(
   *             () -> JavadocDtoBuilder.create().description("Returns the person's display name.").build())
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .javadoc(
   *             JavadocDtoBuilder.create().description("Returns the person's display name.").build())
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .methodCodeDto(b -> b.codeFormat("return name;"))
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .methodCodeDto(() -> MethodCodeDtoBuilder.create().codeFormat("return name;").build())
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .methodCodeDto(MethodCodeDtoBuilder.create().codeFormat("return name;").build())
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .returnType(String.class)
   *         .methodName(sb -> sb.append("getName"))
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .returnType(String.class)
   *         .methodName(() -> "getName")
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .returnType(String.class)
   *         .methodName("%s", "getName")
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .returnType(String.class)
   *         .methodName("getName")
   *         .build();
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .modifier(() -> AccessModifier.PUBLIC)
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .modifier(AccessModifier.PUBLIC)
   *         .build();
   * }</pre>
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .parameter(
   *             MethodParameterDtoBuilder.create()
   *                 .parameterName("name")
   *                 .parameterTypeName(String.class)
   *                 .build())
   *         .build();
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .parameter(
   *             b -> {
   *               b.parameterName("name");
   *               b.parameterTypeName(String.class);
   *             })
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .parameters(
   *             b -> {
   *               b.parameterName("name");
   *               b.parameterTypeName(String.class);
   *             })
   *         .build();
   * }</pre>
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .parameters(
   *             () ->
   *                 List.of(
   *                     MethodParameterDtoBuilder.create()
   *                         .parameterName("name")
   *                         .parameterTypeName(String.class)
   *                         .build()))
   *         .build();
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .parameters(
   *             List.of(
   *                 MethodParameterDtoBuilder.create()
   *                     .parameterName("name")
   *                     .parameterTypeName(String.class)
   *                     .build()))
   *         .build();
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(() -> TypeName.of(String.class))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(TypeName.of(String.class))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getAliases")
   *         .returnTypeList(String.class)
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getAliases")
   *         .returnTypeList(TypeName.of(String.class))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getAliases")
   *         .returnTypeSet(String.class)
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getAliases")
   *         .returnTypeSet(TypeName.of(String.class))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getAliases")
   *         .returnTypeArray(String.class)
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getAliases")
   *         .returnTypeArray(TypeName.of(String.class))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getAliases")
   *         .returnTypeGeneric(List.class, String.class)
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getAliases")
   *         .returnTypeGeneric(TypeName.of(List.class), TypeName.of(String.class))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getNamesByLocale")
   *         .returnTypeMap(String.class, String.class)
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getNamesByLocale")
   *         .returnTypeMap(TypeName.of(String.class), TypeName.of(String.class))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType("java.lang", "String")
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .conditional(
   *             () -> Boolean.getBoolean("person.useDisplayName"), b -> b.methodName("getDisplayName"))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .returnType(String.class)
   *         .conditional(
   *             () -> Boolean.getBoolean("person.useDisplayName"),
   *             b -> b.methodName("getDisplayName"),
   *             b -> b.methodName("getName"))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .parameter(String.class, "name")
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .parameter(new TypeName("org.example", "Person"), "name")
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .genericParameter("T")
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .genericParameter("T", TypeName.of(Number.class))
   *         .build();
   * }</pre>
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
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .genericParameterWithUpperBound("T", Number.class)
   *         .build();
   * }</pre>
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
   * MethodDto result =
   *     MethodDtoBuilder.create()
   *         .methodName("getName")
   *         .returnType(String.class)
   *         .build();
   * }</pre>
   */
  @Override
  public MethodDto build() {
    assertRequiredFieldIsSet("methodName", this.methodName);
    assertNonNullIfSet("methodName", this.methodName);
    assertNonNullIfSet("isStatic", this.isStatic);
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
        });
    this.modifier.ifSet(result::setModifier);
    this.parameters.ifSet(values -> result.getParameters().addAll(Objects.requireNonNull(values)));
    this.isStatic.ifSet(result::setStatic);
    this.isFinal.ifSet(result::setFinal);
    return result;
  }

  /**
   * Ensures that the required field has been set on this builder.
   *
   * @param fieldName name of the field, used in the exception message
   * @param field the tracked value of the field
   * @throws IllegalStateException if the field has not been set
   */
  private static void assertRequiredFieldIsSet(String fieldName, TrackedValue<?> field) {
    if (!field.isSet()) {
      throw new IllegalStateException(
          "Required field '" + fieldName + "' must be set before calling build()");
    }
  }

  /**
   * Ensures that a non-null field, if set, does not hold a {@code null} value.
   *
   * @param fieldName name of the field, used in the exception message
   * @param field the tracked value of the field
   * @throws IllegalStateException if the field is set to {@code null}
   */
  private static void assertNonNullIfSet(String fieldName, TrackedValue<?> field) {
    if (field.isSet() && field.value() == null) {
      throw new IllegalStateException(
          "Field '" + fieldName + "' is marked as non-null but null value was provided");
    }
  }

  @Override
  /** {@inheritDoc} */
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
        .append(isFinal, that.isFinal)
        .isEquals();
  }

  @Override
  /** {@inheritDoc} */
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
        .append(isFinal)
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
        .append("isFinal", this.isFinal)
        .toString();
  }

  /** Interface that can be implemented by the DTO to provide fluent modification methods. */
  public interface With {
    /**
     * Initializes a builder from an instance of this class, using methods of this builder to change
     * values and returns the new built object.
     *
     * <h4>Example:</h4>
     *
     * <pre>{@code
     * MethodDto getter =
     *     MethodDtoBuilder.create()
     *         .methodName("getName")
     *         .returnType(String.class)
     *         .build();
     * MethodDto updated =
     *     getter
     *         .with(b -> b.methodName("getDisplayName"));
     * }</pre>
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
     * <h4>Example:</h4>
     *
     * <pre>{@code
     * MethodDto getter =
     *     MethodDtoBuilder.create()
     *         .methodName("getName")
     *         .returnType(String.class)
     *         .build();
     * MethodDto edited =
     *     getter
     *         .with()
     *         .methodName("getDisplayName")
     *         .javadoc(JavadocDtoBuilder.create().description("Returns the preferred name.").build())
     *         .build();
     * }</pre>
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
