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

import java.util.LinkedHashSet;
import java.util.Set;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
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

  /** Types to import for this field (e.g., TrackedValue, the boxed inner type). */
  private final Set<ImportStatement> fieldTypeImports = new LinkedHashSet<>();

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
   * @return the field type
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

  public AccessModifier getVisibility() {
    return visibility;
  }

  public void setVisibility(AccessModifier visibility) {
    this.visibility = visibility;
  }

  public ValueExpression getLiteralInitializer() {
    return literalInitializer;
  }

  /**
   * Sets the literal initializer of the field, e.g. a string literal or a typed reference.
   *
   * @param literalInitializer initializer value expression, e.g. {@code new
   *     ValueExpression("\"example\"")} for a String field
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

  /**
   * Returns whether the field is final.
   *
   * @return true when final
   */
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

  public JavadocDto getJavadoc() {
    return javadoc;
  }

  public void setJavadoc(JavadocDto javadoc) {
    this.javadoc = javadoc;
  }

  public Set<ImportStatement> getFieldTypeImports() {
    return fieldTypeImports;
  }

  // Convenience methods for adding imports without creating DTOs

  /**
   * Adds a regular import for this field (convenience method accepting Class).
   *
   * @param clazz the class to import
   */
  public void addImport(Class<?> clazz) {
    this.fieldTypeImports.add(new RegularImport(TypeName.of(clazz)));
  }

  /**
   * Adds a regular import for this field (convenience method accepting TypeName).
   *
   * @param typeName the type to import
   */
  public void addImport(TypeName typeName) {
    this.fieldTypeImports.addAll(ImportStatement.forType(typeName));
  }

  /**
   * Adds a static import for this field (convenience method accepting Class and member name).
   *
   * @param clazz the class containing the static member
   * @param memberName the name of the static member
   */
  public void addStaticImport(Class<?> clazz, String memberName) {
    this.fieldTypeImports.add(new StaticImport(TypeName.of(clazz), memberName));
  }

  /**
   * Adds a static import for this field (convenience method accepting TypeName and member name).
   *
   * @param type the type containing the static member
   * @param memberName the name of the static member
   */
  public void addStaticImport(TypeName type, String memberName) {
    TypeName typeRaw = new TypeName(type.getPackageName(), type.getClassName());
    this.fieldTypeImports.add(new StaticImport(typeRaw, memberName));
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
