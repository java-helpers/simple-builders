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

import java.util.ArrayList;
import java.util.List;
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
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.CodeTemplateDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameList;
import org.javahelpers.codegen.model.type.TypeNameMap;
import org.javahelpers.codegen.model.type.TypeNameSet;

/**
 * Builder for {@code org.javahelpers.codegen.model.core.ClassFieldDto}.
 *
 * <p>This builder provides a fluent API for creating instances of
 * org.javahelpers.codegen.model.core.ClassFieldDto with method chaining and validation. Use the
 * static {@code create()} method to obtain a new builder instance, configure the desired properties
 * using the setter methods, and then call {@code build()} to create the final DTO.
 *
 * <p>The examples combine compatible settings and retain distinct objects for mutually exclusive
 * overloads.
 *
 * <h4>Example:</h4>
 *
 * <pre>{@code
 * ClassFieldDto birthDateField =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName("BIRTH_DATES")
 *         .conditional(
 *             () -> Boolean.getBoolean("person.useBirthDateAlias"), b -> b.fieldName("DATES_OF_BIRTH"))
 *         .fieldType(() -> TypeNameList.of(java.time.LocalDate.class))
 *         .annotation(Deprecated.class)
 *         .annotation(
 *             b -> b.annotationType("com.example", "Validate").addMemberString("since", "2.0"))
 *         .annotations(b -> b.annotationType(java.lang.SuppressWarnings.class))
 *         .isFinal()
 *         .isStatic()
 *         .javadoc(b -> b.description("The person's birth date."))
 *         .literalInitializer(sb -> sb.append("List.of()"))
 *         .visibility(() -> AccessModifier.PUBLIC)
 *         .build();
 * ClassFieldDto birthDateFieldFromSupplier =
 *     new ClassFieldDtoBuilder()
 *         .conditional(
 *             () -> Boolean.getBoolean("person.useBirthDateAlias"),
 *             b -> b.fieldName("DATES_OF_BIRTH"),
 *             b -> b.fieldName("BIRTH_DATES"))
 *         .fieldType(TypeNameList.of(java.time.LocalDate.class))
 *         .isFinal(true)
 *         .isStatic(true)
 *         .javadoc(
 *             () -> JavadocDtoBuilder.create().description("The person's birth date.").build())
 *         .literalInitializer(() -> "List.of()")
 *         .visibility(AccessModifier.PUBLIC)
 *         .build();
 * ClassFieldDto birthDateFieldFromConsumer =
 *     new ClassFieldDtoBuilder(birthDateField)
 *         .fieldName(sb -> sb.append("BIRTH_DATE"))
 *         .fieldType(java.time.LocalDate.class)
 *         .javadoc(JavadocDtoBuilder.create().description("The person's birth date.").build())
 *         .literalInitializer("%s", "java.time.LocalDate.of(1815, 12, 10)")
 *         .build();
 * ClassFieldDto birthDateFieldByPackageAndName =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName(() -> "birthDate")
 *         .fieldType("java.time", "LocalDate")
 *         .literalInitializer("java.time.LocalDate.of(1815, 12, 10)")
 *         .build();
 * ClassFieldDto birthDatesArrayField =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName("%s", "birthDates")
 *         .fieldTypeArray(java.time.LocalDate.class)
 *         .literalInitializer(
 *             new ValueExpression("new java.time.LocalDate[0]", ValueExpression.Kind.RAW))
 *         .build();
 * ClassFieldDto birthDatesArrayFieldWithFieldName =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName("birthDates")
 *         .fieldTypeArray(TypeName.of(java.time.LocalDate.class))
 *         .build();
 * ClassFieldDto genericBirthDatesField =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName("birthDates")
 *         .fieldTypeGeneric(List.class, java.time.LocalDate.class)
 *         .build();
 * ClassFieldDto genericBirthDatesFieldFromTypeName =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName("birthDates")
 *         .fieldTypeGeneric(TypeName.of(List.class), TypeName.of(java.time.LocalDate.class))
 *         .build();
 * ClassFieldDto birthDatesField =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName("birthDates")
 *         .fieldTypeList(java.time.LocalDate.class)
 *         .build();
 * ClassFieldDto birthDatesFieldFromTypeName =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName("birthDates")
 *         .fieldTypeList(TypeName.of(java.time.LocalDate.class))
 *         .build();
 * ClassFieldDto birthDatesByRecordDateField =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName("birthDatesByRecordDate")
 *         .fieldTypeMap(java.time.LocalDate.class, java.time.LocalDate.class)
 *         .build();
 * ClassFieldDto birthDatesByRecordDateFieldFromTypeName =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName("birthDatesByRecordDate")
 *         .fieldTypeMap(
 *             TypeName.of(java.time.LocalDate.class), TypeName.of(java.time.LocalDate.class))
 *         .build();
 * ClassFieldDto uniqueBirthDatesField =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName("birthDates")
 *         .fieldTypeSet(java.time.LocalDate.class)
 *         .build();
 * ClassFieldDto uniqueBirthDatesFieldFromTypeName =
 *     ClassFieldDtoBuilder.create()
 *         .fieldName("birthDates")
 *         .fieldTypeSet(TypeName.of(java.time.LocalDate.class))
 *         .build();
 * ClassFieldDto updatedBirthDatesField =
 *     birthDateField
 *         .with(b -> b.fieldName("ARCHIVED_BIRTH_DATES"));
 * ClassFieldDto revisedBirthDatesField =
 *     birthDateField
 *         .with()
 *         .fieldName("RECORDED_BIRTH_DATES")
 *         .fieldType(String.class)
 *         .literalInitializer(ValueExpression.string("1815-12-10"))
 *         .build();
 * }</pre>
 */
public final class ClassFieldDtoBuilder implements IBuilderBase<ClassFieldDto> {

  /** Tracked value for <code>annotations</code>: the replacement collection (not null). */
  private TrackedValue<List<AnnotationDto>> annotations = unsetValue();

  /** Tracked value for <code>fieldName</code>: fieldName. */
  private TrackedValue<String> fieldName = unsetValue();

  /** Tracked value for <code>isFinal</code>: true if the field should be final, false otherwise. */
  private TrackedValue<Boolean> isFinal = unsetValue();

  /**
   * Tracked value for <code>isStatic</code>: true if the field should be static, false otherwise.
   */
  private TrackedValue<Boolean> isStatic = unsetValue();

  /** Tracked value for <code>fieldType</code>: fieldType. */
  private TrackedValue<TypeName> fieldType = unsetValue();

  /** Tracked value for <code>javadoc</code>: javadoc. */
  private TrackedValue<JavadocDto> javadoc = unsetValue();

  /** Tracked value for <code>literalInitializer</code>: literalInitializer. */
  private TrackedValue<ValueExpression> literalInitializer = unsetValue();

  /** Tracked value for <code>visibility</code>: visibility. */
  private TrackedValue<AccessModifier> visibility = unsetValue();

  /**
   * Creating a new builder for {@code org.javahelpers.codegen.model.core.ClassFieldDto}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .build();
   * }</pre>
   *
   * @return builder for {@code org.javahelpers.codegen.model.core.ClassFieldDto}
   */
  public static ClassFieldDtoBuilder create() {
    return new ClassFieldDtoBuilder();
  }

  /**
   * Empty constructor of builder for {@code org.javahelpers.codegen.model.core.ClassFieldDto}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     new ClassFieldDtoBuilder()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .build();
   * }</pre>
   */
  public ClassFieldDtoBuilder() {}

  /**
   * Initialisation of builder for {@code org.javahelpers.codegen.model.core.ClassFieldDto} by a
   * instance.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto nameField =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .build();
   * ClassFieldDto copy =
   *     new ClassFieldDtoBuilder(nameField)
   *         .build();
   * }</pre>
   *
   * @param instance object instance for initialisiation
   */
  public ClassFieldDtoBuilder(ClassFieldDto instance) {
    this.annotations = initialValue(instance.getAnnotations());
    this.fieldName = initialValue(instance.getFieldName());
    this.fieldType = initialValue(instance.getFieldType());
    this.javadoc = initialValue(instance.getJavadoc());
    this.literalInitializer = initialValue(instance.getLiteralInitializer());
    this.visibility = initialValue(instance.getVisibility());
    this.isStatic = initialValue(instance.isStatic());
    this.isFinal = initialValue(instance.isFinal());
  }

  /**
   * Conditionally applies builder modifications if the condition is true.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .conditional(
   *             () -> Boolean.getBoolean("person.useDisplayName"), b -> b.fieldName("displayName"))
   *         .build();
   * }</pre>
   *
   * @param condition the condition to evaluate
   * @param yesCondition the consumer to apply if condition is true
   * @return this builder instance
   */
  public ClassFieldDtoBuilder conditional(
      BooleanSupplier condition, Consumer<ClassFieldDtoBuilder> yesCondition) {
    return conditional(condition, yesCondition, null);
  }

  /**
   * Conditionally applies builder modifications based on a condition evaluation.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldType(String.class)
   *         .conditional(
   *             () -> Boolean.getBoolean("person.useDisplayName"),
   *             b -> b.fieldName("displayName"),
   *             b -> b.fieldName("name"))
   *         .build();
   * }</pre>
   *
   * @param condition the condition to evaluate
   * @param trueCase the consumer to apply if condition is true
   * @param falseCase the consumer to apply if condition is false (can be null)
   * @return this builder instance
   */
  public ClassFieldDtoBuilder conditional(
      BooleanSupplier condition,
      Consumer<ClassFieldDtoBuilder> trueCase,
      Consumer<ClassFieldDtoBuilder> falseCase) {
    if (condition.getAsBoolean()) {
      trueCase.accept(this);
    } else if (falseCase != null) {
      falseCase.accept(this);
    }
    return this;
  }

  /**
   * Adds a single element to <code>annotations</code>.
   *
   * <p>Configures {@link ClassFieldDto#getAnnotations()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto classFieldDto =
   *     ClassFieldDtoBuilder.create()
   *         .annotation(AnnotationDtoBuilder.create().annotationType(Deprecated.class).build())
   *         .build();
   * }</pre>
   *
   * @param element the element to add
   * @return this builder for method chaining
   */
  public ClassFieldDtoBuilder annotation(AnnotationDto element) {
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
   * <p>Configures {@link ClassFieldDto#getAnnotations()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto classFieldDto =
   *     ClassFieldDtoBuilder.create().annotation(Deprecated.class).build();
   * }</pre>
   *
   * @param annotationType the annotation type
   * @return this builder for method chaining
   */
  public ClassFieldDtoBuilder annotation(Class<?> annotationType) {
    return annotation(AnnotationDtoBuilder.create().annotationType(annotationType).build());
  }

  /**
   * Adds one annotation of the given type to <code>annotations</code>.
   *
   * <p>Configures {@link ClassFieldDto#getAnnotations()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto classFieldDto =
   *     ClassFieldDtoBuilder.create().annotation("java.lang", "Deprecated").build();
   * }</pre>
   *
   * @param packageName the package of the annotation type
   * @param className the simple name of the annotation type
   * @return this builder for method chaining
   */
  public ClassFieldDtoBuilder annotation(String packageName, String className) {
    return annotation(AnnotationDtoBuilder.create().annotationType(packageName, className).build());
  }

  /**
   * Appends one element to <code>annotations</code>, configured through its builder.
   *
   * <p>Configures {@link ClassFieldDto#getAnnotations()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto classFieldDto =
   *     ClassFieldDtoBuilder.create().annotation(b -> b.annotationType(Deprecated.class)).build();
   * }</pre>
   *
   * @param annotationBuilderConsumer consumer configuring the element builder
   * @return this builder for method chaining
   */
  public ClassFieldDtoBuilder annotation(Consumer<AnnotationDtoBuilder> annotationBuilderConsumer) {
    AnnotationDtoBuilder elementBuilder = AnnotationDtoBuilder.create();
    annotationBuilderConsumer.accept(elementBuilder);
    return annotation(elementBuilder.build());
  }

  /**
   * Appends elements to <code>annotations</code>, each configured through its builder.
   *
   * <p>Configures {@link ClassFieldDto#getAnnotations()}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto classFieldDto =
   *     ClassFieldDtoBuilder.create()
   *         .annotations(b -> b.annotationType(Deprecated.class))
   *         .build();
   * }</pre>
   *
   * @param annotationBuilderConsumers consumers configuring the element builders
   * @return this builder for method chaining
   */
  @SafeVarargs
  public final ClassFieldDtoBuilder annotations(
      Consumer<AnnotationDtoBuilder>... annotationBuilderConsumers) {
    for (Consumer<AnnotationDtoBuilder> consumer : annotationBuilderConsumers) {
      annotation(consumer);
    }
    return this;
  }

  /**
   * Sets the value for <code>annotations</code> by invoking the provided supplier.
   *
   * <p>Configures {@link ClassFieldDto#getAnnotations()}.
   *
   * @param annotationsSupplier supplier providing the value
   * @return this builder for method chaining
   */
  public ClassFieldDtoBuilder annotations(Supplier<List<AnnotationDto>> annotationsSupplier) {
    this.annotations = changedValue(annotationsSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>annotations</code>.
   *
   * <p>Configures {@link ClassFieldDto#getAnnotations()}.
   *
   * @param annotations the value
   * @return this builder for method chaining
   */
  public ClassFieldDtoBuilder annotations(List<AnnotationDto> annotations) {
    this.annotations = changedValue(annotations);
    return this;
  }

  /**
   * Sets the value for <code>fieldName</code> by executing the provided consumer.
   *
   * <p>Generated from setter {@link ClassFieldDto#setFieldName(String) setFieldName(String
   * fieldName)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldType(String.class)
   *         .fieldName(sb -> sb.append("name"))
   *         .build();
   * }</pre>
   *
   * @param fieldNameStringBuilderConsumer consumer providing an instance of fieldName
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder fieldName(Consumer<StringBuilder> fieldNameStringBuilderConsumer) {
    StringBuilder builder = new StringBuilder();
    fieldNameStringBuilderConsumer.accept(builder);
    this.fieldName = changedValue(builder.toString());
    return this;
  }

  /**
   * Sets the value for <code>fieldName</code> by invoking the provided supplier.
   *
   * <p>Generated from setter {@link ClassFieldDto#setFieldName(String) setFieldName(String
   * fieldName)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldType(String.class)
   *         .fieldName(() -> "name")
   *         .build();
   * }</pre>
   *
   * @param fieldNameSupplier supplier for fieldName
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder fieldName(Supplier<String> fieldNameSupplier) {
    this.fieldName = changedValue(fieldNameSupplier.get());
    return this;
  }

  /**
   * Sets the String value for <code>fieldName</code> by using String.format(format, args). See
   * {@link String#format(String, Object...)} for details.
   *
   * <p>Generated from setter {@link ClassFieldDto#setFieldName(String) setFieldName(String
   * fieldName)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldType(String.class)
   *         .fieldName("%s", "name")
   *         .build();
   * }</pre>
   *
   * @param format A format string
   * @param args Arguments referenced by the format specifiers in the format string.
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder fieldName(String format, Object... args) {
    this.fieldName = changedValue(String.format(format, args));
    return this;
  }

  /**
   * Sets the value for <code>fieldName</code>.
   *
   * <p>Generated from setter {@link ClassFieldDto#setFieldName(String) setFieldName(String
   * fieldName)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldType(String.class)
   *         .fieldName("name")
   *         .build();
   * }</pre>
   *
   * @param fieldName fieldName
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder fieldName(String fieldName) {
    this.fieldName = changedValue(fieldName);
    return this;
  }

  /**
   * Sets the value for <code>fieldType</code> by invoking the provided supplier.
   *
   * <p>Generated from setter {@link ClassFieldDto#setFieldType(TypeName) setFieldType(TypeName
   * fieldType)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(() -> TypeName.of(String.class))
   *         .build();
   * }</pre>
   *
   * @param fieldTypeSupplier supplier for fieldType
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder fieldType(Supplier<TypeName> fieldTypeSupplier) {
    this.fieldType = changedValue(fieldTypeSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>fieldType</code>.
   *
   * <p>Generated from setter {@link ClassFieldDto#setFieldType(TypeName) setFieldType(TypeName
   * fieldType)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(TypeName.of(String.class))
   *         .build();
   * }</pre>
   *
   * @param fieldType fieldType
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder fieldType(TypeName fieldType) {
    this.fieldType = changedValue(fieldType);
    return this;
  }

  /**
   * Sets <code>fieldType</code> by class.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .build();
   * }</pre>
   *
   * @param fieldType the class to set as <code>fieldType</code>
   * @return fluent {@code builder} instance
   */
  public ClassFieldDtoBuilder fieldType(Class<?> fieldType) {
    return fieldType(TypeName.of(fieldType));
  }

  /**
   * Sets the value for <code>fieldType</code> from package and class name.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType("java.lang", "String")
   *         .build();
   * }</pre>
   *
   * @param packageName the package of the type
   * @param className the simple name of the type
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder fieldType(String packageName, String className) {
    return fieldType(new TypeName(packageName, className));
  }

  /**
   * Sets <code>fieldType</code> to a TypeNameArray built from the given array component type.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("aliases")
   *         .fieldTypeArray(String.class)
   *         .build();
   * }</pre>
   *
   * @param innerClass the array component type
   * @return fluent {@code builder} instance
   */
  public ClassFieldDtoBuilder fieldTypeArray(Class<?> innerClass) {
    return fieldType(TypeNameArray.of(innerClass));
  }

  /**
   * Sets <code>fieldType</code> to a TypeNameArray built from the given array component type.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("aliases")
   *         .fieldTypeArray(TypeName.of(String.class))
   *         .build();
   * }</pre>
   *
   * @param innerType the array component type
   * @return fluent {@code builder} instance
   */
  public ClassFieldDtoBuilder fieldTypeArray(TypeName innerType) {
    return fieldType(TypeNameArray.of(innerType));
  }

  /**
   * Sets <code>fieldType</code> to a TypeNameGeneric built from the given generic outer type and
   * type arguments.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("aliases")
   *         .fieldTypeGeneric(List.class, String.class)
   *         .build();
   * }</pre>
   *
   * @param outerType the generic outer type and type arguments
   * @param innerTypeArguments the generic outer type and type arguments
   * @return fluent {@code builder} instance
   */
  public ClassFieldDtoBuilder fieldTypeGeneric(Class<?> outerType, Class<?>... innerTypeArguments) {
    return fieldType(TypeNameGeneric.of(outerType, innerTypeArguments));
  }

  /**
   * Sets <code>fieldType</code> to a TypeNameGeneric built from the given generic outer type and
   * type arguments.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("aliases")
   *         .fieldTypeGeneric(TypeName.of(List.class), TypeName.of(String.class))
   *         .build();
   * }</pre>
   *
   * @param outerType the generic outer type and type arguments
   * @param innerTypeArguments the generic outer type and type arguments
   * @return fluent {@code builder} instance
   */
  public ClassFieldDtoBuilder fieldTypeGeneric(TypeName outerType, TypeName... innerTypeArguments) {
    return fieldType(TypeNameGeneric.of(outerType, innerTypeArguments));
  }

  /**
   * Sets <code>fieldType</code> to a TypeNameList built from the given list element type.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("aliases")
   *         .fieldTypeList(String.class)
   *         .build();
   * }</pre>
   *
   * @param elementClass the list element type
   * @return fluent {@code builder} instance
   */
  public ClassFieldDtoBuilder fieldTypeList(Class<?> elementClass) {
    return fieldType(TypeNameList.of(elementClass));
  }

  /**
   * Sets <code>fieldType</code> to a TypeNameList built from the given list element type.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("aliases")
   *         .fieldTypeList(TypeName.of(String.class))
   *         .build();
   * }</pre>
   *
   * @param elementType the list element type
   * @return fluent {@code builder} instance
   */
  public ClassFieldDtoBuilder fieldTypeList(TypeName elementType) {
    return fieldType(TypeNameList.of(elementType));
  }

  /**
   * Sets <code>fieldType</code> to a TypeNameMap built from the given map key and value types.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("namesByLocale")
   *         .fieldTypeMap(String.class, String.class)
   *         .build();
   * }</pre>
   *
   * @param keyClass the map key and value types
   * @param valueClass the map key and value types
   * @return fluent {@code builder} instance
   */
  public ClassFieldDtoBuilder fieldTypeMap(Class<?> keyClass, Class<?> valueClass) {
    return fieldType(TypeNameMap.of(keyClass, valueClass));
  }

  /**
   * Sets <code>fieldType</code> to a TypeNameMap built from the given map key and value types.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("namesByLocale")
   *         .fieldTypeMap(TypeName.of(String.class), TypeName.of(String.class))
   *         .build();
   * }</pre>
   *
   * @param keyType the map key and value types
   * @param valueType the map key and value types
   * @return fluent {@code builder} instance
   */
  public ClassFieldDtoBuilder fieldTypeMap(TypeName keyType, TypeName valueType) {
    return fieldType(TypeNameMap.of(keyType, valueType));
  }

  /**
   * Sets <code>fieldType</code> to a TypeNameSet built from the given set element type.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("aliases")
   *         .fieldTypeSet(String.class)
   *         .build();
   * }</pre>
   *
   * @param elementClass the set element type
   * @return fluent {@code builder} instance
   */
  public ClassFieldDtoBuilder fieldTypeSet(Class<?> elementClass) {
    return fieldType(TypeNameSet.of(elementClass));
  }

  /**
   * Sets <code>fieldType</code> to a TypeNameSet built from the given set element type.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("aliases")
   *         .fieldTypeSet(TypeName.of(String.class))
   *         .build();
   * }</pre>
   *
   * @param elementType the set element type
   * @return fluent {@code builder} instance
   */
  public ClassFieldDtoBuilder fieldTypeSet(TypeName elementType) {
    return fieldType(TypeNameSet.of(elementType));
  }

  /**
   * Marks the member as final by setting <code>isFinal</code> to true.
   *
   * <p>Generated from setter {@link ClassFieldDto#setFinal(boolean)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .isFinal()
   *         .build();
   * }</pre>
   *
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder isFinal() {
    return isFinal(true);
  }

  /**
   * Sets the value for <code>isFinal</code>.
   *
   * <p>Generated from setter {@link ClassFieldDto#setFinal(boolean)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .isFinal(true)
   *         .build();
   * }</pre>
   *
   * @param isFinal true if the field should be final, false otherwise
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder isFinal(boolean isFinal) {
    this.isFinal = changedValue(isFinal);
    return this;
  }

  /**
   * Marks the member as static by setting <code>isStatic</code> to true.
   *
   * <p>Generated from setter {@link ClassFieldDto#setStatic(boolean)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .isStatic()
   *         .build();
   * }</pre>
   *
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder isStatic() {
    return isStatic(true);
  }

  /**
   * Sets the value for <code>isStatic</code>.
   *
   * <p>Generated from setter {@link ClassFieldDto#setStatic(boolean)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .isStatic(true)
   *         .build();
   * }</pre>
   *
   * @param isStatic true if the field should be static, false otherwise
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder isStatic(boolean isStatic) {
    this.isStatic = changedValue(isStatic);
    return this;
  }

  /**
   * Sets the value for <code>javadoc</code> using a builder consumer that produces the value.
   *
   * <p>Generated from setter {@link ClassFieldDto#setJavadoc(JavadocDto) setJavadoc(JavadocDto
   * javadoc)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .javadoc(b -> b.description("The person's display name."))
   *         .build();
   * }</pre>
   *
   * @param javadocBuilderConsumer consumer providing an instance of a builder for javadoc
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder javadoc(Consumer<JavadocDtoBuilder> javadocBuilderConsumer) {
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
   * <p>Generated from setter {@link ClassFieldDto#setJavadoc(JavadocDto) setJavadoc(JavadocDto
   * javadoc)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .javadoc(
   *             () -> JavadocDtoBuilder.create().description("The person's display name.").build())
   *         .build();
   * }</pre>
   *
   * @param javadocSupplier supplier for javadoc
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder javadoc(Supplier<JavadocDto> javadocSupplier) {
    this.javadoc = changedValue(javadocSupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>javadoc</code>.
   *
   * <p>Generated from setter {@link ClassFieldDto#setJavadoc(JavadocDto) setJavadoc(JavadocDto
   * javadoc)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .javadoc(JavadocDtoBuilder.create().description("The person's display name.").build())
   *         .build();
   * }</pre>
   *
   * @param javadoc javadoc
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder javadoc(JavadocDto javadoc) {
    this.javadoc = changedValue(javadoc);
    return this;
  }

  /**
   * Sets the value for <code>literalInitializer</code> by executing the provided consumer.
   *
   * <p>Generated from setter {@link ClassFieldDto#setLiteralInitializer(String)
   * setLiteralInitializer(String literalInitializer)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .literalInitializer(sb -> sb.append("\"Ada Lovelace\""))
   *         .build();
   * }</pre>
   *
   * @param literalInitializerStringBuilderConsumer consumer providing an instance of
   *     literalInitializer
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder literalInitializer(
      Consumer<StringBuilder> literalInitializerStringBuilderConsumer) {
    StringBuilder builder = new StringBuilder();
    literalInitializerStringBuilderConsumer.accept(builder);
    this.literalInitializer =
        changedValue(new ValueExpression(builder.toString(), ValueExpression.Kind.RAW));
    return this;
  }

  /**
   * Sets the value for <code>literalInitializer</code> by invoking the provided supplier.
   *
   * <p>Generated from setter {@link ClassFieldDto#setLiteralInitializer(String)
   * setLiteralInitializer(String literalInitializer)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .literalInitializer(() -> "\"Ada Lovelace\"")
   *         .build();
   * }</pre>
   *
   * @param literalInitializerSupplier supplier for literalInitializer
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder literalInitializer(Supplier<String> literalInitializerSupplier) {
    String expression = literalInitializerSupplier.get();
    this.literalInitializer =
        changedValue(
            expression == null ? null : new ValueExpression(expression, ValueExpression.Kind.RAW));
    return this;
  }

  /**
   * Sets the String value for <code>literalInitializer</code> by using String.format(format, args).
   * See {@link String#format(String, Object...)} for details.
   *
   * <p>Generated from setter {@link ClassFieldDto#setLiteralInitializer(String)
   * setLiteralInitializer(String literalInitializer)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .literalInitializer("%s", "\"Ada Lovelace\"")
   *         .build();
   * }</pre>
   *
   * @param format A format string
   * @param args Arguments referenced by the format specifiers in the format string.
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder literalInitializer(String format, Object... args) {
    this.literalInitializer =
        changedValue(new ValueExpression(String.format(format, args), ValueExpression.Kind.RAW));
    return this;
  }

  /**
   * Sets the value for <code>literalInitializer</code>.
   *
   * <p>Generated from setter {@link ClassFieldDto#setLiteralInitializer(String)
   * setLiteralInitializer(String literalInitializer)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .literalInitializer(ValueExpression.string("Ada Lovelace"))
   *         .build();
   * }</pre>
   *
   * @param literalInitializer literalInitializer
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder literalInitializer(String literalInitializer) {
    this.literalInitializer =
        changedValue(new ValueExpression(literalInitializer, ValueExpression.Kind.RAW));
    return this;
  }

  /**
   * Sets the literal initializer as value expression — same model as annotation members, including
   * typed references whose imports are collected during generation.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .literalInitializer(ValueExpression.string("Ada Lovelace"))
   *         .build();
   * }</pre>
   *
   * @param literalInitializer initializer value expression
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder literalInitializer(ValueExpression literalInitializer) {
    this.literalInitializer = changedValue(literalInitializer);
    return this;
  }

  /**
   * Sets a template initializer for code expressions by executing the provided consumer on a new
   * {@link CodeTemplateDtoBuilder}; the template is wrapped in a {@link ValueExpression} of kind
   * {@link ValueExpression.Kind#TEMPLATE} and rendered through placeholder resolution like method
   * bodies.
   *
   * @param templateInitializerBuilderConsumer consumer building the template initializer
   * @return this builder
   */
  public ClassFieldDtoBuilder templateInitializer(
      Consumer<CodeTemplateDtoBuilder> templateInitializerBuilderConsumer) {
    CodeTemplateDtoBuilder builder = CodeTemplateDtoBuilder.create();
    templateInitializerBuilderConsumer.accept(builder);
    return literalInitializer(ValueExpression.template(builder.build()));
  }

  /**
   * Sets the value for <code>visibility</code> by invoking the provided supplier.
   *
   * <p>Generated from setter {@link ClassFieldDto#setVisibility(AccessModifier)
   * setVisibility(AccessModifier visibility)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .visibility(() -> AccessModifier.PUBLIC)
   *         .build();
   * }</pre>
   *
   * @param visibilitySupplier supplier for visibility
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder visibility(Supplier<AccessModifier> visibilitySupplier) {
    this.visibility = changedValue(visibilitySupplier.get());
    return this;
  }

  /**
   * Sets the value for <code>visibility</code>.
   *
   * <p>Generated from setter {@link ClassFieldDto#setVisibility(AccessModifier)
   * setVisibility(AccessModifier visibility)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .visibility(AccessModifier.PUBLIC)
   *         .build();
   * }</pre>
   *
   * @param visibility visibility
   * @return current instance of builder
   */
  public ClassFieldDtoBuilder visibility(AccessModifier visibility) {
    this.visibility = changedValue(visibility);
    return this;
  }

  /**
   * Builds the configured DTO instance.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * ClassFieldDto result =
   *     ClassFieldDtoBuilder.create()
   *         .fieldName("name")
   *         .fieldType(String.class)
   *         .build();
   * }</pre>
   */
  @Override
  public ClassFieldDto build() {
    assertRequiredFieldIsSet("fieldName", this.fieldName);
    assertNonNullIfSet("fieldName", this.fieldName);
    assertRequiredFieldIsSet("fieldType", this.fieldType);
    assertNonNullIfSet("fieldType", this.fieldType);
    ClassFieldDto result = new ClassFieldDto();
    this.annotations.ifSet(values -> values.forEach(result::addAnnotation));
    this.fieldName.ifSet(result::setFieldName);
    this.isFinal.ifSet(result::setFinal);
    this.isStatic.ifSet(result::setStatic);
    this.fieldType.ifSet(result::setFieldType);
    this.javadoc.ifSet(result::setJavadoc);
    this.literalInitializer.ifSet(result::setLiteralInitializer);
    this.visibility.ifSet(result::setVisibility);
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
    ClassFieldDtoBuilder that = (ClassFieldDtoBuilder) o;
    return new EqualsBuilder()
        .append(fieldName, that.fieldName)
        .append(isFinal, that.isFinal)
        .append(isStatic, that.isStatic)
        .append(fieldType, that.fieldType)
        .append(javadoc, that.javadoc)
        .append(literalInitializer, that.literalInitializer)
        .append(visibility, that.visibility)
        .isEquals();
  }

  @Override
  /** {@inheritDoc} */
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(fieldName)
        .append(isFinal)
        .append(isStatic)
        .append(fieldType)
        .append(javadoc)
        .append(literalInitializer)
        .append(visibility)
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
        .append("fieldName", this.fieldName)
        .append("fieldType", this.fieldType)
        .append("javadoc", this.javadoc)
        .append("literalInitializer", this.literalInitializer)
        .append("visibility", this.visibility)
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
     * ClassFieldDto nameField =
     *     ClassFieldDtoBuilder.create()
     *         .fieldName("name")
     *         .fieldType(String.class)
     *         .build();
     * ClassFieldDto updated =
     *     nameField
     *         .with(b -> b.fieldName("displayName"));
     * }</pre>
     *
     * @param b the consumer to apply modifications
     * @return the modified instance
     */
    default ClassFieldDto with(Consumer<ClassFieldDtoBuilder> b) {
      ClassFieldDtoBuilder builder;
      try {
        builder = new ClassFieldDtoBuilder(ClassFieldDto.class.cast(this));
      } catch (ClassCastException ex) {
        throw new IllegalArgumentException(
            "The interface 'ClassFieldDtoBuilder.With' should only be implemented by classes, which could be casted to 'ClassFieldDto'",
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
     * ClassFieldDto nameField =
     *     ClassFieldDtoBuilder.create()
     *         .fieldName("name")
     *         .fieldType(String.class)
     *         .build();
     * ClassFieldDto edited =
     *     nameField
     *         .with()
     *         .fieldName("displayName")
     *         .visibility(AccessModifier.PUBLIC)
     *         .build();
     * }</pre>
     *
     * @return a builder initialized with this instance's values
     */
    default ClassFieldDtoBuilder with() {
      try {
        return new ClassFieldDtoBuilder(ClassFieldDto.class.cast(this));
      } catch (ClassCastException ex) {
        throw new IllegalArgumentException(
            "The interface 'ClassFieldDtoBuilder.With' should only be implemented by classes, which could be casted to 'ClassFieldDto'",
            ex);
      }
    }
  }
}
