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

package org.javahelpers.codegen.model.declaration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.method.AnnotationElementDto;

/** A Java annotation type declaration. */
public final class AnnotationTypeDeclarationDto extends TypeDeclarationDto
    implements AnnotationTypeDeclarationDtoBuilder.With {

  private final List<ClassFieldDto> constantFields = new ArrayList<>();

  @Override
  public <R> R accept(TypeDeclarationVisitor<R> visitor) {
    return visitor.visitAnnotationType(this);
  }

  public void addElement(AnnotationElementDto element) {
    addMethod(element);
  }

  public List<ClassFieldDto> getConstantFields() {
    return Collections.unmodifiableList(constantFields);
  }

  public void addConstantField(ClassFieldDto value) {
    constantFields.add(Objects.requireNonNull(value));
  }

  public List<AnnotationElementDto> getElements() {
    return getMethods().stream().map(AnnotationElementDto.class::cast).toList();
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    AnnotationTypeDeclarationDto that = (AnnotationTypeDeclarationDto) o;
    return new EqualsBuilder()
        .appendSuper(super.equals(o))
        .append(constantFields, that.constantFields)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .appendSuper(super.hashCode())
        .append(constantFields)
        .toHashCode();
  }

  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("constantFields", constantFields)
        .toString();
  }
}
