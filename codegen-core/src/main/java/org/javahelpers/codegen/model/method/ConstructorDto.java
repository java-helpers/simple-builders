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

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.javadoc.JavadocDto;

/**
 * Dedicated constructor representation (separate from MethodDto).
 *
 * <p>This DTO contains all information needed to render a constructor in the generated class.
 */
public class ConstructorDto implements ConstructorDtoBuilder.With {

  /** Constructor parameters. */
  private final LinkedList<MethodParameterDto> parameters = new LinkedList<>();

  /** Constructor body code with type placeholders. */
  private MethodCodeDto methodCodeDto = new MethodCodeDto();

  /** Constructor visibility. */
  private AccessModifier visibility;

  /** Constructor javadoc. */
  private JavadocDto javadoc;

  /** Constructor annotations. */
  private final List<AnnotationDto> annotations = new ArrayList<>();

  public List<MethodParameterDto> getParameters() {
    return parameters;
  }

  public void addParameter(MethodParameterDto parameter) {
    this.parameters.add(parameter);
  }

  /**
   * Gets the constructor body as MethodCodeDto.
   *
   * @return the method code DTO containing body and type placeholders
   */
  public MethodCodeDto getMethodCodeDto() {
    return methodCodeDto;
  }

  /**
   * Sets the constructor body using MethodCodeDto.
   *
   * @param methodCodeDto the method code DTO
   */
  public void setMethodCodeDto(MethodCodeDto methodCodeDto) {
    this.methodCodeDto = methodCodeDto;
  }

  /**
   * Checks if the constructor has a code block.
   *
   * @return true if the constructor has a code block, false otherwise
   */
  public boolean hasCode() {
    return methodCodeDto.hasCode();
  }

  public AccessModifier getVisibility() {
    return visibility;
  }

  public void setVisibility(AccessModifier visibility) {
    this.visibility = visibility;
  }

  public JavadocDto getJavadoc() {
    return javadoc;
  }

  public void setJavadoc(JavadocDto javadoc) {
    this.javadoc = javadoc;
  }

  public List<AnnotationDto> getAnnotations() {
    return annotations;
  }

  public void addAnnotation(AnnotationDto annotation) {
    this.annotations.add(annotation);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    ConstructorDto that = (ConstructorDto) o;
    return new EqualsBuilder()
        .append(parameters, that.parameters)
        .append(methodCodeDto, that.methodCodeDto)
        .append(visibility, that.visibility)
        .append(javadoc, that.javadoc)
        .append(annotations, that.annotations)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(parameters)
        .append(methodCodeDto)
        .append(visibility)
        .append(javadoc)
        .append(annotations)
        .toHashCode();
  }

  /**
   * Returns a string representation of this constructor using Apache Commons ToStringBuilder.
   *
   * <p>This provides a comprehensive view of the constructor including visibility, parameters,
   * annotations, javadoc, and code block information for debugging and logging purposes.
   *
   * @return detailed string representation of the constructor
   */
  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("parameters", parameters)
        .append("annotations", annotations)
        .append("hasCodeBlock", hasCode())
        .toString();
  }
}
