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

package org.javahelpers.simple.builders.processor.model.method;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.method.MethodParameterDto;

/**
 * A constructor of the generated builder in the builder domain (issue #580): visibility,
 * parameters, javadoc and annotations as plain data, plus the body authored as builder-domain
 * {@link CodeBlockDto}. The mapping into a core constructor happens only where the compilation unit
 * is created, in {@code BuilderToGenerationTypeMapper}, so enhancers never touch core method code.
 */
public class BuilderConstructorDto {

  private final AccessModifier visibility;
  private final List<MethodParameterDto> parameters;
  private final JavadocDto javadoc;
  private final List<AnnotationDto> annotations = new ArrayList<>();
  private final CodeBlockDto codeBlock;

  /**
   * Creates a builder-domain constructor.
   *
   * @param visibility the access modifier of the constructor
   * @param parameters the constructor parameters
   * @param javadoc the constructor javadoc, or {@code null} when none
   * @param codeBlock the body authored in the builder domain, or {@code null} for a bodyless
   *     constructor
   */
  public BuilderConstructorDto(
      AccessModifier visibility,
      List<MethodParameterDto> parameters,
      JavadocDto javadoc,
      CodeBlockDto codeBlock) {
    this.visibility = visibility;
    this.parameters = parameters != null ? new ArrayList<>(parameters) : new ArrayList<>();
    this.javadoc = javadoc;
    this.codeBlock = codeBlock;
  }

  /**
   * The access modifier of the constructor.
   *
   * @return the visibility
   */
  public AccessModifier getVisibility() {
    return visibility;
  }

  /**
   * The constructor parameters.
   *
   * @return the parameters
   */
  public List<MethodParameterDto> getParameters() {
    return parameters;
  }

  /**
   * The constructor javadoc.
   *
   * @return the javadoc, or {@code null} when none
   */
  public JavadocDto getJavadoc() {
    return javadoc;
  }

  /**
   * The constructor annotations.
   *
   * @return the annotations
   */
  public List<AnnotationDto> getAnnotations() {
    return Collections.unmodifiableList(annotations);
  }

  /**
   * Adds an annotation to the constructor, used when finalization contributes one (for example a
   * deprecation).
   *
   * @param annotation the annotation to add
   */
  public void addAnnotation(AnnotationDto annotation) {
    annotations.add(annotation);
  }

  /**
   * The body authored in the builder domain.
   *
   * @return the body, or {@code null} when the constructor has none
   */
  public CodeBlockDto getCodeBlock() {
    return codeBlock;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    BuilderConstructorDto that = (BuilderConstructorDto) o;
    return new EqualsBuilder()
        .append(visibility, that.visibility)
        .append(parameters, that.parameters)
        .append(javadoc, that.javadoc)
        .append(annotations, that.annotations)
        .append(codeBlock, that.codeBlock)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(visibility)
        .append(parameters)
        .append(javadoc)
        .append(annotations)
        .append(codeBlock)
        .toHashCode();
  }

  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("visibility", visibility)
        .append("parameters", parameters)
        .append("codeBlock", codeBlock)
        .toString();
  }
}
