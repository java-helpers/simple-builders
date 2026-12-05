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

import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.javahelpers.codegen.builders.HashSetBuilder;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.enums.FormattingMode;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;
import org.javahelpers.codegen.model.type.NestedTypeDto;
import org.javahelpers.codegen.model.type.NestedTypeDtoBuilder;
import org.javahelpers.codegen.model.type.TypeKind;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * Builder for a generation target of kind {@link TypeKind#ANNOTATION_TYPE} (an annotation type).
 * Uses composition over the shared target builder: only helpers that are legal for an annotation
 * type are exposed. Annotation types cannot declare fields, constructors, generics, a super type or
 * interfaces, so this builder does not expose them. Their methods are the annotation elements.
 */
public class GenerationTargetAnnotationTypeDtoBuilder {

  private final GenerationTargetClassDtoBuilder delegate;

  /** Creates a builder with kind preset to {@link TypeKind#ANNOTATION_TYPE}. */
  public GenerationTargetAnnotationTypeDtoBuilder() {
    this.delegate = new GenerationTargetClassDtoBuilder();
    this.delegate.kind(TypeKind.ANNOTATION_TYPE);
  }

  /**
   * Creates a builder initializing the delegate from the given instance.
   *
   * @param instance instance to copy
   */
  public GenerationTargetAnnotationTypeDtoBuilder(GenerationTargetClassDto instance) {
    this.delegate = new GenerationTargetClassDtoBuilder(instance);
    this.delegate.kind(TypeKind.ANNOTATION_TYPE);
  }

  /**
   * Creates a builder with kind preset to {@link TypeKind#ANNOTATION_TYPE}.
   *
   * @return builder with kind preset
   */
  public static GenerationTargetAnnotationTypeDtoBuilder create() {
    return new GenerationTargetAnnotationTypeDtoBuilder();
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAccessModifier}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classAccessModifier(
      Supplier<AccessModifier> classAccessModifierSupplier) {
    delegate.classAccessModifier(classAccessModifierSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAccessModifier}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classAccessModifier(
      AccessModifier classAccessModifier) {
    delegate.classAccessModifier(classAccessModifier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classAnnotation(AnnotationDto element) {
    delegate.classAnnotation(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classAnnotation(Class<?> annotationType) {
    delegate.classAnnotation(annotationType);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classAnnotation(
      String packageName, String className) {
    delegate.classAnnotation(packageName, className);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classAnnotation(
      Consumer<AnnotationDtoBuilder> classAnnotationBuilderConsumer) {
    delegate.classAnnotation(classAnnotationBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotations}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classAnnotations(
      Supplier<Set<AnnotationDto>> classAnnotationsSupplier) {
    delegate.classAnnotations(classAnnotationsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotations}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classAnnotations(
      Set<AnnotationDto> classAnnotations) {
    delegate.classAnnotations(classAnnotations);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classJavadoc(
      Consumer<JavadocDtoBuilder> classJavadocBuilderConsumer) {
    delegate.classJavadoc(classJavadocBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classJavadoc(
      Supplier<JavadocDto> classJavadocSupplier) {
    delegate.classJavadoc(classJavadocSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classJavadoc(JavadocDto classJavadoc) {
    delegate.classJavadoc(classJavadoc);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classJavadoc(String description) {
    delegate.classJavadoc(description);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder classJavadoc(
      String descriptionFormat, Object... args) {
    delegate.classJavadoc(descriptionFormat, args);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#formattingMode}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder formattingMode(
      Supplier<FormattingMode> formattingModeSupplier) {
    delegate.formattingMode(formattingModeSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#formattingMode}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder formattingMode(FormattingMode formattingMode) {
    delegate.formattingMode(formattingMode);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#importStatement}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder importStatement(ImportStatement element) {
    delegate.importStatement(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#importStatement}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder importStatement(Class<?> clazz) {
    delegate.importStatement(clazz);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#importStatement}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder importStatement(TypeName typeName) {
    delegate.importStatement(typeName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder imports(ImportStatement... imports) {
    delegate.imports(imports);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder imports(
      Consumer<HashSetBuilder<ImportStatement>> importsBuilderConsumer) {
    delegate.imports(importsBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder imports(
      Supplier<Set<ImportStatement>> importsSupplier) {
    delegate.imports(importsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder imports(Set<ImportStatement> imports) {
    delegate.imports(imports);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#method}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder method(MethodDto element) {
    delegate.method(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#method}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder method(
      Consumer<MethodDtoBuilder> methodBuilderConsumer) {
    delegate.method(methodBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#methods}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder methods(
      Supplier<List<MethodDto>> methodsSupplier) {
    delegate.methods(methodsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#methods}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder methods(List<MethodDto> methods) {
    delegate.methods(methods);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedType}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder nestedType(NestedTypeDto element) {
    delegate.nestedType(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedType}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder nestedType(
      Consumer<NestedTypeDtoBuilder> nestedTypeBuilderConsumer) {
    delegate.nestedType(nestedTypeBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedTypes}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder nestedTypes(
      Supplier<List<NestedTypeDto>> nestedTypesSupplier) {
    delegate.nestedTypes(nestedTypesSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedTypes}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder nestedTypes(List<NestedTypeDto> nestedTypes) {
    delegate.nestedTypes(nestedTypes);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#typeName}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder typeName(Supplier<TypeName> typeNameSupplier) {
    delegate.typeName(typeNameSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#typeName}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder typeName(TypeName typeName) {
    delegate.typeName(typeName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#typeName}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder typeName(String packageName, String className) {
    delegate.typeName(packageName, className);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#staticImport}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder staticImport(Class<?> clazz, String memberName) {
    delegate.staticImport(clazz, memberName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#staticImport}.
   *
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder staticImport(TypeName type, String memberName) {
    delegate.staticImport(type, memberName);
    return this;
  }

  /**
   * Conditionally applies builder modifications based on a condition evaluation. The consumer
   * receives this specialized builder, so only helpers legal for an annotation type are reachable.
   *
   * @param condition the condition to evaluate
   * @param trueCase the consumer to apply if condition is true
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder conditional(
      BooleanSupplier condition, Consumer<GenerationTargetAnnotationTypeDtoBuilder> trueCase) {
    return conditional(condition, trueCase, null);
  }

  /**
   * Conditionally applies builder modifications based on a condition evaluation. The consumers
   * receive this specialized builder, so only helpers legal for an annotation type are reachable.
   *
   * @param condition the condition to evaluate
   * @param trueCase the consumer to apply if condition is true
   * @param falseCase the consumer to apply if condition is false (can be null)
   * @return this builder
   */
  public GenerationTargetAnnotationTypeDtoBuilder conditional(
      BooleanSupplier condition,
      Consumer<GenerationTargetAnnotationTypeDtoBuilder> trueCase,
      Consumer<GenerationTargetAnnotationTypeDtoBuilder> falseCase) {
    if (condition.getAsBoolean()) {
      trueCase.accept(this);
    } else if (falseCase != null) {
      falseCase.accept(this);
    }
    return this;
  }

  /**
   * Builds the generation target instance.
   *
   * @return new instance
   */
  public GenerationTargetClassDto build() {
    return delegate.build();
  }
}
