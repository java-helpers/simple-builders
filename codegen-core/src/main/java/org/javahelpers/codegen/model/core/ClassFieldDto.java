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

import static org.javahelpers.codegen.enums.AccessModifier.PRIVATE;

import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * Represents a field declaration in the generated class.
 *
 * <p>This DTO contains only rendering information for a field, consumed by the code generator.
 */
public class ClassFieldDto implements ClassFieldDtoBuilder.With {

  /** Field name in generated class. */
  private String fieldName;

  /** Field type. */
  private TypeName fieldType;

  /** Field visibility. */
  private AccessModifier visibility = PRIVATE;

  /**
   * Literal initializer (e.g., "exampleValue" like in {@code String field="exampleValue";}) as
   * value expression — same model as annotation members, including typed references whose imports
   * are collected during generation.
   */
  private ValueExpression literalInitializer;

  /** Whether the field is static — static final fields are constants. */
  private boolean isStatic = false;

  /** Whether the field is final. */
  private boolean isFinal = false;

  /** Field javadoc. */
  private JavadocDto javadoc;

  /** List of annotations on this field. */
  private final List<AnnotationDto> annotations = new ArrayList<>();

  public String getFieldName() {
    return fieldName;
  }

  /**
   * Sets the name of the field.
   *
   * @param fieldName name of the field, e.g. {@code "persons"}
   */
  public void setFieldName(String fieldName) {
    this.fieldName = fieldName;
  }

  /**
   * Returns the field type.
   *
   * @return the field type, e.g. {@code new TypeName("java.util", "List")}
   */
  public TypeName getFieldType() {
    return fieldType;
  }

  /**
   * Sets the type of the field.
   *
   * @param fieldType type of the field, e.g. {@code new TypeName("java.util", "List")}
   */
  public void setFieldType(TypeName fieldType) {
    this.fieldType = fieldType;
  }

  public boolean isFinal() {
    return isFinal;
  }

  /**
   * Sets whether the field is final.
   *
   * @param isFinal true when final
   */
  public void setFinal(boolean isFinal) {
    this.isFinal = isFinal;
  }

  /**
   * Returns whether the field is static.
   *
   * @return true when static
   */
  public boolean isStatic() {
    return isStatic;
  }

  /**
   * Sets whether the field is static — static final fields are constants (the only legal field kind
   * in interfaces and annotation types).
   *
   * @param isStatic true when static
   */
  public void setStatic(boolean isStatic) {
    this.isStatic = isStatic;
  }

  public JavadocDto getJavadoc() {
    return javadoc;
  }

  public void setJavadoc(JavadocDto javadoc) {
    this.javadoc = javadoc;
  }

  /**
   * Returns the list of annotations on this field.
   *
   * @return list of annotations
   */
  public List<AnnotationDto> getAnnotations() {
    return annotations;
  }

  /**
   * Adds an annotation to this field.
   *
   * @param annotation the annotation to add
   */
  public void addAnnotation(AnnotationDto annotation) {
    this.annotations.add(annotation);
  }

  public ValueExpression getLiteralInitializer() {
    return literalInitializer;
  }

  /**
   * Sets the literal initializer of the field, e.g. a string literal or a typed reference.
   *
   * @param literalInitializer initializer value expression, e.g. {@code new
   *     ValueExpression.string("example")} for a String field
   */
  public void setLiteralInitializer(ValueExpression literalInitializer) {
    this.literalInitializer = literalInitializer;
  }

  /**
   * Sets the literal initializer as raw source expression, rendered verbatim.
   *
   * @param expression initializer in source syntax
   */
  public void setLiteralInitializer(String expression) {
    setLiteralInitializer(
        expression == null ? null : new ValueExpression(expression, ValueExpression.Kind.RAW));
  }

  public AccessModifier getVisibility() {
    return visibility;
  }

  public void setVisibility(AccessModifier visibility) {
    this.visibility = visibility;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    ClassFieldDto that = (ClassFieldDto) o;
    return new EqualsBuilder()
        .append(fieldName, that.fieldName)
        .append(fieldType, that.fieldType)
        .append(visibility, that.visibility)
        .append(literalInitializer, that.literalInitializer)
        .append(isStatic, that.isStatic)
        .append(isFinal, that.isFinal)
        .append(javadoc, that.javadoc)
        .append(annotations, that.annotations)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(fieldName)
        .append(fieldType)
        .append(visibility)
        .append(literalInitializer)
        .append(isStatic)
        .append(isFinal)
        .append(javadoc)
        .append(annotations)
        .toHashCode();
  }

  /**
   * Returns a short string representation of this field using Apache Commons ToStringBuilder.
   *
   * @return concise string representation showing field name, type, and visibility
   */
  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("name", fieldName)
        .append("type", fieldType)
        .toString();
  }
}
