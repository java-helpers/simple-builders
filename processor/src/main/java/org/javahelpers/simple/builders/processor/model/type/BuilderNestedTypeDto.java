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

package org.javahelpers.simple.builders.processor.model.type;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDto;

/**
 * Generation-side DTO for a nested type (interface or class) to be generated inside the builder.
 *
 * <p>This is the generation-phase counterpart of {@link TypeDeclarationDto}. It holds {@link
 * BuilderMethodDto} instances (generation-side method DTOs) and is produced by enhancers. During
 * finalization in {@code BuilderDefinitionCreator}, it is mapped to {@link TypeDeclarationDto} (the
 * rendering DTO) via {@link
 * org.javahelpers.simple.builders.processor.model.core.BuilderToGenerationTypeMapper#toDeclaration}.
 *
 * <p>For example, the "With" interface that allows DTOs to implement fluent modification methods.
 */
public class BuilderNestedTypeDto implements BuilderNestedTypeDtoBuilder.With {

  public enum BuilderNestedKind {
    CLASS,
    INTERFACE
  }

  /** The simple name of the nested type (e.g., "With"). */
  private String typeName;

  /** The kind of nested type (INTERFACE or CLASS). */
  private BuilderNestedKind kind;

  /** Visibility of this nested type. */
  private AccessModifier visibility = AccessModifier.PUBLIC;

  /** Methods to be generated in this nested type (generation-side). */
  private final List<BuilderMethodDto> methods = new LinkedList<>();

  /** Javadoc comment for this nested type. */
  private JavadocDto javadoc;

  /** Type-level annotations for this nested type. */
  private final List<AnnotationDto> annotations = new ArrayList<>();

  private final List<GenericParameterDto> genericParameters = new ArrayList<>();

  public List<GenericParameterDto> getGenericParameters() {
    return genericParameters;
  }

  public void addGenericParameter(GenericParameterDto parameter) {
    genericParameters.add(parameter);
  }

  public String getTypeName() {
    return typeName;
  }

  public void setTypeName(String typeName) {
    this.typeName = typeName;
  }

  public BuilderNestedKind getKind() {
    return kind;
  }

  public void setKind(BuilderNestedKind kind) {
    this.kind = kind;
  }

  public AccessModifier getVisibility() {
    return visibility;
  }

  public void setVisibility(AccessModifier visibility) {
    this.visibility = visibility;
  }

  public List<BuilderMethodDto> getMethods() {
    return methods;
  }

  public void addMethod(BuilderMethodDto method) {
    this.methods.add(method);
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
    BuilderNestedTypeDto that = (BuilderNestedTypeDto) o;
    return new EqualsBuilder()
        .append(typeName, that.typeName)
        .append(kind, that.kind)
        .append(visibility, that.visibility)
        .append(methods, that.methods)
        .append(javadoc, that.javadoc)
        .append(annotations, that.annotations)
        .append(genericParameters, that.genericParameters)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(typeName)
        .append(kind)
        .append(visibility)
        .append(methods)
        .append(javadoc)
        .append(annotations)
        .append(genericParameters)
        .toHashCode();
  }

  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("typeName", typeName)
        .append("kind", kind)
        .append("visibility", visibility)
        .append("methods", methods)
        .append("javadoc", javadoc)
        .append("annotations", annotations)
        .append("genericParameters", genericParameters)
        .toString();
  }
}
