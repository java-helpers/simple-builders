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

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.javahelpers.codegen.enums.FormattingMode;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.type.TypeName;

/** A compilation unit containing one top-level declaration. */
public final class GenerationTargetDto implements GenerationTargetDtoBuilder.With {

  private String packageName = "";

  private final Set<ImportStatement> imports = new LinkedHashSet<>();

  private TypeDeclarationDto declaration;

  private FormattingMode formattingMode;

  public TypeDeclarationDto getDeclaration() {
    return declaration;
  }

  public void setDeclaration(TypeDeclarationDto declaration) {
    this.declaration = Objects.requireNonNull(declaration);
  }

  public FormattingMode getFormattingMode() {
    return formattingMode;
  }

  public void setFormattingMode(FormattingMode formattingMode) {
    this.formattingMode = formattingMode;
  }

  public TypeName getTypeName() {
    return new TypeName(packageName, declaration.getName());
  }

  public Set<ImportStatement> getImports() {
    return imports;
  }

  public void addImport(ImportStatement value) {
    imports.add(value);
  }

  public void addImport(TypeName value) {
    imports.addAll(ImportStatement.forType(value));
  }

  public void addImport(Class<?> value) {
    addImport(TypeName.of(value));
  }

  public String getPackageName() {
    return packageName;
  }

  public void setPackageName(String packageName) {
    this.packageName = Objects.requireNonNull(packageName);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    GenerationTargetDto that = (GenerationTargetDto) o;
    return new EqualsBuilder()
        .append(packageName, that.packageName)
        .append(imports, that.imports)
        .append(declaration, that.declaration)
        .append(formattingMode, that.formattingMode)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(packageName)
        .append(imports)
        .append(declaration)
        .append(formattingMode)
        .toHashCode();
  }

  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("packageName", packageName)
        .append("imports", imports)
        .append("declaration", declaration)
        .append("formattingMode", formattingMode)
        .toString();
  }
}
