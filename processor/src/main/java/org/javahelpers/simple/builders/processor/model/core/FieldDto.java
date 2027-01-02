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
 * A field of the generated builder class in the builder domain (issue #580): plain data - name,
 * type, visibility, javadoc, annotations and initializer. The mapping into a core class field
 * happens only where the compilation unit is created, in {@code BuilderToGenerationTypeMapper}.
 *
 * <p>Enhancer-contributed custom fields are plain {@code FieldDto}s; the tracked-value backing
 * fields are derived into this shape from the semantic {@link BuilderFieldDto}s, so all fields of
 * the compilation unit flow through one uniform mapping.
 */
public class FieldDto {

  /** Name of the field in the generated builder class. */
  private String fieldName;

  /** Type of the field. */
  private TypeName fieldType;

  /** Visibility of the field. */
  private AccessModifier visibility;

  /** Javadoc of the field. */
  private JavadocDto javaDoc;

  /** Annotations of the field. */
  private final List<AnnotationDto> annotations = new ArrayList<>();

  /** Initializer expression of the field, or {@code null} when uninitialized. */
  private ValueExpression initializer;

  public String getFieldName() {
    return fieldName;
  }

  public void setFieldName(String fieldName) {
    this.fieldName = fieldName;
  }

  public TypeName getFieldType() {
    return fieldType;
  }

  public void setFieldType(TypeName fieldType) {
    this.fieldType = fieldType;
  }

  public AccessModifier getVisibility() {
    return visibility;
  }

  public void setVisibility(AccessModifier visibility) {
    this.visibility = visibility;
  }

  public JavadocDto getJavaDoc() {
    return javaDoc;
  }

  public void setJavaDoc(JavadocDto javaDoc) {
    this.javaDoc = javaDoc;
  }

  public List<AnnotationDto> getAnnotations() {
    return annotations;
  }

  public ValueExpression getInitializer() {
    return initializer;
  }

  /**
   * Sets the initializer expression of the field. Types referenced in the expression are
   * auto-recognized by core's import collection, so typed references never need explicit import
   * handling; for any explicit import demanded alongside, avoid wildcards - a same-named type in
   * the generated class's own package silently shadows them and nothing can detect or repair that
   * for frozen text.
   *
   * @param initializer the initializer expression, or {@code null} for none
   */
  public void setInitializer(ValueExpression initializer) {
    this.initializer = initializer;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    FieldDto that = (FieldDto) o;
    return new EqualsBuilder()
        .append(fieldName, that.fieldName)
        .append(fieldType, that.fieldType)
        .append(visibility, that.visibility)
        .append(javaDoc, that.javaDoc)
        .append(annotations, that.annotations)
        .append(initializer, that.initializer)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(fieldName)
        .append(fieldType)
        .append(visibility)
        .append(javaDoc)
        .append(annotations)
        .append(initializer)
        .toHashCode();
  }

  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("fieldName", fieldName)
        .append("fieldType", fieldType)
        .toString();
  }
}
