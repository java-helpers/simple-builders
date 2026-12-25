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

package org.javahelpers.codegen.model.expression;

import java.util.Objects;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * A Java value expression in source syntax — used for annotation members, field initializers and
 * enum constant constructor arguments. How {@link #getValue()} has to be interpreted is defined by
 * {@link #getKind()}: for {@link Kind#STRING} the value is the unquoted string value that backends
 * escape and quote as a Java string literal when rendering; for {@link Kind#CLASS} and {@link
 * Kind#ENUM_CONSTANT} it is the simple-name source expression ({@code String.class}, {@code
 * RetentionPolicy.RUNTIME}) that gets qualified with the package of {@link #getReferencedType()}
 * when the simple name collides in the generated compilation unit; for {@link Kind#STATIC_METHOD}
 * it is the bare method name, rendered unqualified or collision-aware through the owner type; for
 * {@link Kind#RAW} the value is passed through verbatim.
 *
 * <p>So the referenced type serves two purposes: import collection and collision qualification of
 * the value at render time.
 */
public class ValueExpression {

  /** Kind of a value expression, defining how its value has to be interpreted. */
  public enum Kind {
    /** Raw Java source expression, passed through verbatim (e.g. {@code 42}, {@code \{1, 2\}}). */
    RAW,
    /**
     * String value: the value is the unquoted text; the generator escapes and quotes it as a Java
     * string literal. Pre-quoted source literals belong in {@link Kind#RAW}.
     */
    STRING,
    /** Class literal of the referenced type (e.g. {@code String.class}). */
    CLASS,
    /** Enum constant of the referenced enum type (e.g. {@code RetentionPolicy.RUNTIME}). */
    ENUM_CONSTANT,
    /** Numeric literal (e.g. {@code 42}), passed through verbatim. */
    NUMBER,
    /** Boolean literal ({@code true} or {@code false}), passed through verbatim. */
    BOOLEAN,
    /**
     * Static method invocation: the value is the bare method name, the referenced type is the
     * owner. Rendered unqualified when the owner's static import is effective in the compilation
     * unit, otherwise as collision-aware {@code Owner.method()}.
     */
    STATIC_METHOD,
    /**
     * Nested annotation value (e.g. {@code @InnerMeta(value = "x")}) — the member carries a nested
     * {@link AnnotationDto} rendered recursively, including import collection and collision
     * qualification of the nested annotation type and its typed members.
     *
     * <p>Array-valued annotation members, including repeatable holders, are unsupported (see <a
     * href="https://github.com/java-helpers/simple-builders/issues/509">#509</a>). RAW {@code
     * {...}} text is passed through verbatim and cannot contain nested ANNOTATION values.
     */
    ANNOTATION
  }

  /** The member value; interpretation depends on {@link #getKind()}. */
  private final String value;

  /** Type referenced by this member for import handling, or {@code null} if none. */
  private final TypeName referencedType;

  /** Kind of this member, defining how the value has to be interpreted. */
  private final Kind kind;

  /** Nested annotation for members of kind {@link Kind#ANNOTATION}, or {@code null}. */
  private final AnnotationDto annotation;

  /**
   * Creates a member without a referenced type.
   *
   * @param value member value; interpretation depends on the kind
   */
  public ValueExpression(String value) {
    this(value, null, Kind.RAW);
  }

  /**
   * Creates a member without a referenced type.
   *
   * @param value member value; interpretation depends on the kind
   * @param kind kind defining how the value has to be interpreted
   */
  public ValueExpression(String value, Kind kind) {
    this(value, null, kind);
  }

  /**
   * Creates a member.
   *
   * @param value member value; interpretation depends on the kind
   * @param referencedType type referenced by this member for import handling, or {@code null}
   */
  public ValueExpression(String value, TypeName referencedType) {
    this(value, referencedType, referencedType == null ? Kind.RAW : Kind.CLASS);
  }

  /**
   * Creates a member.
   *
   * @param value member value; interpretation depends on the kind
   * @param referencedType type referenced by this member for import handling, or {@code null}
   * @param kind kind defining how the value has to be interpreted
   */
  public ValueExpression(String value, TypeName referencedType, Kind kind) {
    if (kind == Kind.ANNOTATION) {
      throw new IllegalArgumentException(
          "Kind.ANNOTATION requires an annotation payload: use ValueExpression(AnnotationDto)");
    }
    this.value = java.util.Objects.requireNonNull(value, "value cannot be null");
    this.referencedType = referencedType;
    this.kind = java.util.Objects.requireNonNull(kind, "kind cannot be null");
    this.annotation = null;
  }

  /**
   * Creates a member of kind {@link Kind#ANNOTATION} carrying a nested annotation. The value is the
   * annotation type's simple name (e.g. {@code InnerMeta}); annotation syntax is supplied by the
   * rendering backend. The annotation type is referenced for imports and collision qualification.
   *
   * @param annotation nested annotation value
   */
  public ValueExpression(AnnotationDto annotation) {
    this.annotation = Objects.requireNonNull(annotation, "annotation cannot be null");
    this.value = annotation.getAnnotationType().getClassName();
    this.referencedType = annotation.getAnnotationType();
    this.kind = Kind.ANNOTATION;
  }

  public String getValue() {
    return value;
  }

  public TypeName getReferencedType() {
    return referencedType;
  }

  /**
   * Gets the kind of this member.
   *
   * @return kind defining how the value has to be interpreted
   */
  public Kind getKind() {
    return kind;
  }

  /**
   * Gets the nested annotation of this member.
   *
   * @return nested annotation for members of kind {@link Kind#ANNOTATION}, or {@code null}
   */
  public AnnotationDto getAnnotation() {
    return annotation;
  }

  /**
   * Creates a static method invocation expression: the bare method name with the owner type as
   * reference. Backends render it unqualified when the owner's static import is effective and
   * collision-aware qualified otherwise.
   *
   * @param ownerType the type owning the static method
   * @param methodName the static method name
   * @return the expression
   */
  public static ValueExpression staticMethod(TypeName ownerType, String methodName) {
    return new ValueExpression(methodName, ownerType, Kind.STATIC_METHOD);
  }

  /**
   * Creates a string-value expression for the unquoted text; backends escape and quote it when
   * rendering.
   *
   * @param value unquoted string value
   * @return expression of kind {@link Kind#STRING}
   */
  public static ValueExpression string(String value) {
    return new ValueExpression(value, Kind.STRING);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    ValueExpression that = (ValueExpression) o;
    return new EqualsBuilder()
        .append(value, that.value)
        .append(referencedType, that.referencedType)
        .append(kind, that.kind)
        .append(annotation, that.annotation)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(value)
        .append(referencedType)
        .append(kind)
        .append(annotation)
        .toHashCode();
  }

  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("value", value)
        .append("referencedType", referencedType)
        .append("kind", kind)
        .append("annotation", annotation)
        .toString();
  }
}
