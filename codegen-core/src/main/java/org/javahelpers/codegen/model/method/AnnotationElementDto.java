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

import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * An annotation type element: a method-like member that may declare a default value. Only
 * annotation types can have elements, so the default value lives here and not on the general method
 * model.
 */
public class AnnotationElementDto extends MethodDto {

  /** Default expression of the element, or null when no default is declared. */
  private ValueExpression defaultValue;

  /** Default constructor. */
  public AnnotationElementDto() {
    super();
  }

  /**
   * Constructor with element name and type.
   *
   * @param methodName the name of the element
   * @param returnType the type of the element
   */
  public AnnotationElementDto(String methodName, TypeName returnType) {
    super(methodName, returnType);
  }

  /**
   * Getting the default expression of the element.
   *
   * @return the default expression, or null when no default is declared
   */
  public ValueExpression getDefaultValue() {
    return defaultValue;
  }

  /**
   * Setting the default expression of the element.
   *
   * @param defaultValue the default expression
   */
  public void setDefaultValue(ValueExpression defaultValue) {
    this.defaultValue = defaultValue;
  }

  @Override
  public MethodDto with(java.util.function.Consumer<MethodDtoBuilder> b) {
    throw new UnsupportedOperationException(
        "with(Consumer<MethodDtoBuilder>) cannot represent element defaults; use withElement instead");
  }

  @Override
  public MethodDtoBuilder with() {
    throw new UnsupportedOperationException(
        "with() cannot represent element defaults; use withElement instead");
  }

  /**
   * Initializes an element builder from this instance, applying modifications and returning the new
   * built element.
   *
   * @param b the consumer to apply modifications
   * @return the modified instance
   */
  public AnnotationElementDto withElement(
      java.util.function.Consumer<AnnotationElementDtoBuilder> b) {
    AnnotationElementDtoBuilder builder = new AnnotationElementDtoBuilder(this);
    b.accept(builder);
    return builder.build();
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    AnnotationElementDto that = (AnnotationElementDto) o;
    return new EqualsBuilder()
        .appendSuper(super.equals(o))
        .append(defaultValue, that.defaultValue)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37).appendSuper(super.hashCode()).append(defaultValue).build();
  }
}
