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

package org.javahelpers.simple.builders.processor.model.core;

import static org.javahelpers.simple.builders.core.util.TrackedValue.changedValue;
import static org.javahelpers.simple.builders.core.util.TrackedValue.initialValue;
import static org.javahelpers.simple.builders.core.util.TrackedValue.unsetValue;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.javahelpers.simple.builders.core.interfaces.IBuilderBase;
import org.javahelpers.simple.builders.core.util.BuilderToStringStyle;
import org.javahelpers.simple.builders.core.util.TrackedValue;

/**
 * Builder for {@code org.javahelpers.simple.builders.processor.model.core.GetterInfoDto}.
 *
 * <p>This builder provides a fluent API for creating instances of
 * org.javahelpers.simple.builders.processor.model.core.GetterInfoDto with method chaining and
 * validation. Use the static {@code create()} method to obtain a new builder instance, configure
 * the desired properties using the setter methods, and then call {@code build()} to create the
 * final DTO.
 *
 * <p>A getter name is required. Set {@code deprecated(true)} only for a legacy getter annotated
 * {@code @Deprecated}.
 *
 * <p>The examples combine compatible settings and retain distinct objects for mutually exclusive
 * overloads.
 *
 * <h4>Example:</h4>
 *
 * <pre>{@code
 * GetterInfoDto legacyGetter =
 *     GetterInfoDtoBuilder.create()
 *         .getterName("getLegacyName")
 *         .deprecated(() -> true)
 *         .build();
 * GetterInfoDto oldGetter =
 *     GetterInfoDtoBuilder.create()
 *         .getterName("getOldName")
 *         .deprecated(true)
 *         .build();
 * GetterInfoDto selectedGetter =
 *     new GetterInfoDtoBuilder()
 *         .conditional(
 *             () -> Boolean.getBoolean("person.useDisplayName"),
 *             b -> b.getterName("getDisplayName"),
 *             b -> b.getterName("getName"))
 *         .conditional(
 *             () -> Boolean.getBoolean("person.useFullName"),
 *             b -> b.getterName("getFullName"))
 *         .build();
 * GetterInfoDto displayNameGetter =
 *     GetterInfoDtoBuilder.create()
 *         .getterName(sb -> sb.append("getDisplayName"))
 *         .build();
 * GetterInfoDto firstNameGetter =
 *     GetterInfoDtoBuilder.create()
 *         .getterName(() -> "getFirstName")
 *         .build();
 * GetterInfoDto lastNameGetter =
 *     GetterInfoDtoBuilder.create()
 *         .getterName("get%s", "LastName")
 *         .build();
 * GetterInfoDto copy =
 *     new GetterInfoDtoBuilder(lastNameGetter)
 *         .build();
 * GetterInfoDto fullNameGetter =
 *     lastNameGetter
 *         .with(b -> b.getterName("getFullName"));
 * GetterInfoDto nickNameGetter =
 *     lastNameGetter
 *         .with()
 *         .getterName("getNickName")
 *         .build();
 * }</pre>
 */
public class GetterInfoDtoBuilder implements IBuilderBase<GetterInfoDto> {

  /** Tracked value for <code>getterName</code>: getterName. */
  private TrackedValue<String> getterName = unsetValue();

  /** Tracked value for <code>deprecated</code>: deprecated. */
  private TrackedValue<Boolean> deprecated = unsetValue();

  /** Tracked value for <code>optional</code>: optional. */
  private TrackedValue<Boolean> optional = unsetValue();

  /**
   * Creating a new builder for {@code
   * org.javahelpers.simple.builders.processor.model.core.GetterInfoDto}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto result =
   *     GetterInfoDtoBuilder.create()
   *         .getterName("getLegacyName")
   *         .build();
   * }</pre>
   *
   * @return builder for {@code org.javahelpers.simple.builders.processor.model.core.GetterInfoDto}
   */
  public static GetterInfoDtoBuilder create() {
    return new GetterInfoDtoBuilder();
  }

  /**
   * Empty constructor of builder for {@code
   * org.javahelpers.simple.builders.processor.model.core.GetterInfoDto}.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto result =
   *     new GetterInfoDtoBuilder()
   *         .getterName("getLegacyName")
   *         .build();
   * }</pre>
   */
  public GetterInfoDtoBuilder() {}

  /**
   * Initialisation of builder for {@code
   * org.javahelpers.simple.builders.processor.model.core.GetterInfoDto} by a instance.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto legacyGetter =
   *     GetterInfoDtoBuilder.create()
   *         .getterName("getLegacyName")
   *         .build();
   * GetterInfoDto copy =
   *     new GetterInfoDtoBuilder(legacyGetter)
   *         .build();
   * }</pre>
   *
   * @param instance object instance for initialisiation
   */
  public GetterInfoDtoBuilder(GetterInfoDto instance) {
    this.getterName = initialValue(instance.getGetterName());
    this.deprecated = initialValue(instance.deprecated());
    this.optional = initialValue(instance.optional());
  }

  /**
   * Conditionally applies builder modifications if the condition is true.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto result =
   *     GetterInfoDtoBuilder.create()
   *         .getterName("getLegacyName")
   *         .conditional(
   *             () -> Boolean.getBoolean("person.useDisplayName"),
   *             b -> b.getterName("getDisplayName"))
   *         .build();
   * }</pre>
   *
   * @param condition the condition to evaluate
   * @param yesCondition the consumer to apply if condition is true
   * @return this builder instance
   */
  public GetterInfoDtoBuilder conditional(
      BooleanSupplier condition, Consumer<GetterInfoDtoBuilder> yesCondition) {
    return conditional(condition, yesCondition, null);
  }

  /**
   * Conditionally applies builder modifications based on a condition evaluation.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto result =
   *     GetterInfoDtoBuilder.create()
   *         .conditional(
   *             () -> Boolean.getBoolean("person.useLegacyGetter"),
   *             b -> b.getterName("getLegacyName"),
   *             b -> b.getterName("getDisplayName"))
   *         .build();
   * }</pre>
   *
   * @param condition the condition to evaluate
   * @param trueCase the consumer to apply if condition is true
   * @param falseCase the consumer to apply if condition is false (can be null)
   * @return this builder instance
   */
  public GetterInfoDtoBuilder conditional(
      BooleanSupplier condition,
      Consumer<GetterInfoDtoBuilder> trueCase,
      Consumer<GetterInfoDtoBuilder> falseCase) {
    if (condition.getAsBoolean()) {
      trueCase.accept(this);
    } else if (falseCase != null) {
      falseCase.accept(this);
    }
    return this;
  }

  /**
   * Sets the value for <code>deprecated</code> by invoking the provided supplier.
   *
   * <p>Generated from parameter in constructor {@link GetterInfoDto#GetterInfoDto(String, boolean)
   * GetterInfoDto(String getterName, boolean deprecated)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto result =
   *     GetterInfoDtoBuilder.create()
   *         .getterName("getLegacyName")
   *         .deprecated(() -> true)
   *         .build();
   * }</pre>
   *
   * @param deprecatedSupplier boolean supplier for deprecated
   * @return current instance of builder
   */
  public GetterInfoDtoBuilder deprecated(BooleanSupplier deprecatedSupplier) {
    this.deprecated = changedValue(deprecatedSupplier.getAsBoolean());
    return this;
  }

  /**
   * Sets the value for <code>deprecated</code>.
   *
   * <p>Generated from parameter in constructor {@link GetterInfoDto#GetterInfoDto(String, boolean)
   * GetterInfoDto(String getterName, boolean deprecated)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto result =
   *     GetterInfoDtoBuilder.create()
   *         .getterName("getLegacyName")
   *         .deprecated(true)
   *         .build();
   * }</pre>
   *
   * @param deprecated deprecated
   * @return current instance of builder
   */
  public GetterInfoDtoBuilder deprecated(boolean deprecated) {
    this.deprecated = changedValue(deprecated);
    return this;
  }

  /**
   * Sets the value for <code>getterName</code> by executing the provided consumer.
   *
   * <p>Generated from parameter in constructor {@link GetterInfoDto#GetterInfoDto(String, boolean)
   * GetterInfoDto(String getterName, boolean deprecated)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto result =
   *     GetterInfoDtoBuilder.create()
   *         .getterName(sb -> sb.append("getDisplayName"))
   *         .build();
   * }</pre>
   *
   * @param getterNameStringBuilderConsumer consumer providing an instance of getterName
   * @return current instance of builder
   */
  public GetterInfoDtoBuilder getterName(Consumer<StringBuilder> getterNameStringBuilderConsumer) {
    StringBuilder builder = new StringBuilder();
    getterNameStringBuilderConsumer.accept(builder);
    this.getterName = changedValue(builder.toString());
    return this;
  }

  /**
   * Sets the value for <code>getterName</code> by invoking the provided supplier.
   *
   * <p>Generated from parameter in constructor {@link GetterInfoDto#GetterInfoDto(String, boolean)
   * GetterInfoDto(String getterName, boolean deprecated)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto result =
   *     GetterInfoDtoBuilder.create()
   *         .getterName(() -> "getDisplayName")
   *         .build();
   * }</pre>
   *
   * @param getterNameSupplier supplier for getterName
   * @return current instance of builder
   */
  public GetterInfoDtoBuilder getterName(Supplier<String> getterNameSupplier) {
    this.getterName = changedValue(getterNameSupplier.get());
    return this;
  }

  /**
   * Sets the String value for <code>getterName</code> by using String.format(format, args). See
   * {@link String#format(String, Object...)} for details.
   *
   * <p>Generated from parameter in constructor {@link GetterInfoDto#GetterInfoDto(String, boolean)
   * GetterInfoDto(String getterName, boolean deprecated)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto result =
   *     GetterInfoDtoBuilder.create()
   *         .getterName("get%s", "DisplayName")
   *         .build();
   * }</pre>
   *
   * @param format A format string
   * @param args Arguments referenced by the format specifiers in the format string.
   * @return current instance of builder
   */
  public GetterInfoDtoBuilder getterName(String format, Object... args) {
    this.getterName = changedValue(String.format(format, args));
    return this;
  }

  /**
   * Sets the value for <code>getterName</code>.
   *
   * <p>Generated from parameter in constructor {@link GetterInfoDto#GetterInfoDto(String, boolean)
   * GetterInfoDto(String getterName, boolean deprecated)}
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto result =
   *     GetterInfoDtoBuilder.create()
   *         .getterName("getDisplayName")
   *         .build();
   * }</pre>
   *
   * @param getterName getterName
   * @return current instance of builder
   */
  public GetterInfoDtoBuilder getterName(String getterName) {
    this.getterName = changedValue(getterName);
    return this;
  }

  /**
   * Sets whether the getter returns {@code Optional} of the property type.
   *
   * @param optional optional-return marker
   * @return this builder
   */
  public GetterInfoDtoBuilder optional(boolean optional) {
    this.optional = changedValue(optional);
    return this;
  }

  /**
   * Builds the configured DTO instance.
   *
   * <h4>Example:</h4>
   *
   * <pre>{@code
   * GetterInfoDto result =
   *     GetterInfoDtoBuilder.create()
   *         .getterName("getLegacyName")
   *         .build();
   * }</pre>
   */
  @Override
  public GetterInfoDto build() {
    return new GetterInfoDto(
        this.getterName.value(), this.deprecated.valueOr(false), this.optional.valueOr(false));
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
    GetterInfoDtoBuilder that = (GetterInfoDtoBuilder) o;
    return new EqualsBuilder()
        .append(getterName, that.getterName)
        .append(deprecated, that.deprecated)
        .isEquals();
  }

  @Override
  /** {@inheritDoc} */
  public int hashCode() {
    return new HashCodeBuilder(17, 37).append(getterName).append(deprecated).toHashCode();
  }

  /**
   * Returns a string representation of this builder, including only fields that have been set.
   *
   * @return string representation of the builder
   */
  @Override
  public String toString() {
    return new ToStringBuilder(this, BuilderToStringStyle.INSTANCE)
        .append("getterName", this.getterName)
        .append("deprecated", this.deprecated)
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
     * GetterInfoDto legacyGetter =
     *     GetterInfoDtoBuilder.create()
     *         .getterName("getLegacyName")
     *         .build();
     * GetterInfoDto updated =
     *     legacyGetter
     *         .with(b -> b.getterName("getLegacyDisplayName"));
     * }</pre>
     *
     * @param b the consumer to apply modifications
     * @return the modified instance
     */
    default GetterInfoDto with(Consumer<GetterInfoDtoBuilder> b) {
      GetterInfoDtoBuilder builder;
      try {
        builder = new GetterInfoDtoBuilder(GetterInfoDto.class.cast(this));
      } catch (ClassCastException ex) {
        throw new IllegalArgumentException(
            "The interface 'GetterInfoDtoBuilder.With' should only be implemented by classes, which could be casted to 'GetterInfoDto'",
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
     * GetterInfoDto legacyGetter =
     *     GetterInfoDtoBuilder.create()
     *         .getterName("getLegacyName")
     *         .build();
     * GetterInfoDto edited =
     *     legacyGetter
     *         .with()
     *         .getterName("getDisplayName")
     *         .build();
     * }</pre>
     *
     * @return a builder initialized with this instance's values
     */
    default GetterInfoDtoBuilder with() {
      try {
        return new GetterInfoDtoBuilder(GetterInfoDto.class.cast(this));
      } catch (ClassCastException ex) {
        throw new IllegalArgumentException(
            "The interface 'GetterInfoDtoBuilder.With' should only be implemented by classes, which could be casted to 'GetterInfoDto'",
            ex);
      }
    }
  }
}
