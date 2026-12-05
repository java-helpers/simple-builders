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

package org.javahelpers.codegen.model.type;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.MethodDto;

/**
 * Rendering-side DTO for a nested type (interface or class) to be generated inside a generated
 * class.
 *
 * <p>It holds {@link MethodDto} instances (rendering-side method DTOs) and is consumed by the code
 * generator.
 *
 * <p>For example, the "With" interface that allows DTOs to implement fluent modification methods.
 */
public class NestedTypeDto implements NestedTypeDtoBuilder.With {

  /** The simple name of the nested type (e.g., "With"). */
  private String typeName;

  /** The kind of nested type (INTERFACE or CLASS). */
  private NestedTypeKind kind;

  /** Visibility of this nested type. */
  private AccessModifier visibility = AccessModifier.PUBLIC;

  /**
   * Whether the nested type is static — only meaningful inside plain classes, since member types of
   * interfaces, annotation types and records are implicitly static.
   */
  private boolean isStatic = false;

  /** Whether the nested type is final — final nested types cannot be extended. */
  private boolean isFinal = false;

  /** Methods to be generated in this nested type. */
  private final List<MethodDto> methods = new LinkedList<>();

  /**
   * Fields to be generated in this nested type. Only rendered for nested classes — nested
   * interfaces cannot declare instance fields in Java.
   */
  private final List<ClassFieldDto> classFields = new LinkedList<>();

  /**
   * Constructors to be generated in this nested type. Only rendered for nested classes — nested
   * interfaces cannot declare constructors in Java.
   */
  private final List<ConstructorDto> constructors = new LinkedList<>();

  /** Javadoc comment for this nested type. */
  private JavadocDto javadoc;

  /**
   * Type-level annotations for this nested type. Needed for cases like Jackson mixin interfaces
   * carrying {@code @JsonDeserialize(builder = ...)} — see JacksonModuleGenerator.
   */
  private final List<AnnotationDto> annotations = new ArrayList<>();

  /** Generic type parameters declared by this nested type (e.g. {@code <T>} on an interface). */
  private final List<GenericParameterDto> genericParameters = new ArrayList<>();

  public List<GenericParameterDto> getGenericParameters() {
    return genericParameters;
  }

  public void addGenericParameter(GenericParameterDto parameter) {
    genericParameters.add(parameter);
  }

  public enum NestedTypeKind {
    INTERFACE,
    CLASS
  }

  public String getTypeName() {
    return typeName;
  }

  public void setTypeName(String typeName) {
    this.typeName = typeName;
  }

  public NestedTypeKind getKind() {
    return kind;
  }

  public void setKind(NestedTypeKind kind) {
    this.kind = kind;
  }

  public AccessModifier getVisibility() {
    return visibility;
  }

  public void setVisibility(AccessModifier visibility) {
    this.visibility = visibility;
  }

  /**
   * Returns whether the nested type is static.
   *
   * @return true when static
   */
  public boolean isStatic() {
    return isStatic;
  }

  /**
   * Sets whether the nested type is static. Static nested types do not capture the outer instance —
   * inside interfaces, annotation types and records this has no effect because member types are
   * implicitly static there.
   *
   * @param isStatic true when static
   */
  public void setStatic(boolean isStatic) {
    this.isStatic = isStatic;
  }

  /**
   * Returns whether the nested type is final.
   *
   * @return true when final
   */
  public boolean isFinal() {
    return isFinal;
  }

  /**
   * Sets whether the nested type is final — final nested types cannot be extended.
   *
   * @param isFinal true when final
   */
  public void setFinal(boolean isFinal) {
    this.isFinal = isFinal;
  }

  public List<MethodDto> getMethods() {
    return methods;
  }

  public void addMethod(MethodDto method) {
    this.methods.add(method);
  }

  public List<ClassFieldDto> getClassFields() {
    return classFields;
  }

  public void addClassField(ClassFieldDto classField) {
    this.classFields.add(classField);
  }

  public List<ConstructorDto> getConstructors() {
    return constructors;
  }

  public void addConstructor(ConstructorDto constructor) {
    this.constructors.add(constructor);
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
}
