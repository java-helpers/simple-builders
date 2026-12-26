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

package org.javahelpers.codegen.model.annotation;

import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.type.*;

/**
 * DTO representing an annotation to be generated in the output class. Contains the annotation type
 * and its members in a plain format suitable for code generation.
 */
public class AnnotationDto implements AnnotationDtoBuilder.With {

  /** The annotation type (fully qualified name). */
  private TypeName annotationType;

  /**
   * Annotation members (parameters) keyed by member name. LinkedHashMap preserves declaration
   * order.
   */
  private final Map<String, ValueExpression> members = new LinkedHashMap<>();

  /**
   * Gets the annotation type.
   *
   * @return the type of the annotation
   */
  public TypeName getAnnotationType() {
    return annotationType;
  }

  /**
   * Sets the annotation type.
   *
   * @param annotationType the type of the annotation
   */
  public void setAnnotationType(TypeName annotationType) {
    if (annotationType instanceof TypeNameGeneric
        || annotationType instanceof TypeNameArray
        || annotationType instanceof TypeNameWildcard
        || annotationType instanceof TypeNamePrimitive
        || annotationType instanceof TypeNameVariable) {
      throw new IllegalArgumentException(
          "annotationType must be a plain class type; annotations can never be "
              + annotationType.getClass().getSimpleName());
    }
    this.annotationType = annotationType;
  }

  /**
   * Gets the annotation members (parameters) keyed by member name.
   *
   * @return map of member names to their values
   */
  public Map<String, ValueExpression> getMembers() {
    return members;
  }

  /**
   * Adds an annotation member (parameter) with a raw source expression value.
   *
   * @param name the member name
   * @param value the member value as a code string
   */
  public void addMember(String name, String value) {
    this.members.put(name, new ValueExpression(value));
  }

  /**
   * Adds an annotation member (parameter).
   *
   * @param name the member name
   * @param member the member value
   */
  public void addMember(String name, ValueExpression member) {
    this.members.put(name, member);
  }

  /**
   * Adds a nested annotation as member value, e.g. {@code inner = @InnerMeta(value = "x")}. The
   * nested annotation type is imported during generation and its members are rendered recursively.
   *
   * @param name member name
   * @param annotation nested annotation value
   */
  public void addMemberAnnotation(String name, AnnotationDto annotation) {
    this.members.put(name, new ValueExpression(annotation));
  }

  /**
   * Adds an array-valued member, e.g. {@code holders = \{@Holder("a"), @Holder("b")\}}. Elements
   * may be of any kind except {@link ValueExpression.Kind#ARRAY} — nested arrays are illegal in
   * Java — and are rendered recursively with import collection and collision qualification per
   * element.
   *
   * @param name member name
   * @param elements element expressions of the array
   */
  public void addMemberArray(String name, ValueExpression... elements) {
    this.members.put(name, ValueExpression.array(elements));
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }

    if (o == null || getClass() != o.getClass()) {
      return false;
    }

    AnnotationDto that = (AnnotationDto) o;

    return new EqualsBuilder()
        .append(annotationType, that.annotationType)
        .append(members, that.members)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37).append(annotationType).append(members).toHashCode();
  }

  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("annotationType", annotationType)
        .append("members", members)
        .toString();
  }
}
