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
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.type.GenericParameterDto;

/** A Java interface declaration. */
public final class InterfaceDeclarationDto extends TypeDeclarationDto
    implements InterfaceDeclarationDtoBuilder.With {

  private final List<GenericParameterDto> generics = new ArrayList<>();

  private final List<InterfaceName> extendedInterfaces = new ArrayList<>();

  private final List<ClassFieldDto> constantFields = new ArrayList<>();

  @Override
  public <R> R accept(TypeDeclarationVisitor<R> visitor) {
    return visitor.visitInterface(this);
  }

  public List<ClassFieldDto> getConstantFields() {
    return Collections.unmodifiableList(constantFields);
  }

  public void addConstantField(ClassFieldDto value) {
    constantFields.add(Objects.requireNonNull(value));
  }

  public List<InterfaceName> getExtendedInterfaces() {
    return extendedInterfaces;
  }

  public void addExtendedInterface(InterfaceName value) {
    extendedInterfaces.add(Objects.requireNonNull(value));
  }

  public void addGenericParameter(GenericParameterDto value) {
    generics.add(Objects.requireNonNull(value));
  }

  public List<GenericParameterDto> getGenerics() {
    return generics;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    InterfaceDeclarationDto that = (InterfaceDeclarationDto) o;
    return new EqualsBuilder()
        .appendSuper(super.equals(o))
        .append(generics, that.generics)
        .append(extendedInterfaces, that.extendedInterfaces)
        .append(constantFields, that.constantFields)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .appendSuper(super.hashCode())
        .append(generics)
        .append(extendedInterfaces)
        .append(constantFields)
        .toHashCode();
  }

  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("generics", generics)
        .append("extendedInterfaces", extendedInterfaces)
        .append("constantFields", constantFields)
        .toString();
  }
}
