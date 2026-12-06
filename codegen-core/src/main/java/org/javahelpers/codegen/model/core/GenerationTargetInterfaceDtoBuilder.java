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
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.codegen.model.type.GenericParameterDtoBuilder;
import org.javahelpers.codegen.model.type.NestedTypeDto;
import org.javahelpers.codegen.model.type.NestedTypeDtoBuilder;
import org.javahelpers.codegen.model.type.TypeKind;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * Builder for a generation target of kind {@link TypeKind#INTERFACE} (an interface). Uses
 * composition over the shared target builder: only helpers that are legal for an interface are
 * exposed. Interfaces cannot declare fields, constructors or a super type, so this builder does not
 * expose them. Interfaces may extend other interfaces and declare generics.
 */
public class GenerationTargetInterfaceDtoBuilder {

  private final GenerationTargetClassDtoBuilder delegate;

  /** Creates a builder with kind preset to {@link TypeKind#INTERFACE}. */
  public GenerationTargetInterfaceDtoBuilder() {
    this.delegate = new GenerationTargetClassDtoBuilder();
    this.delegate.kind(TypeKind.INTERFACE);
  }

  /**
   * Creates a builder initializing the delegate from the given instance.
   *
   * @param instance instance to copy
   */
  public GenerationTargetInterfaceDtoBuilder(GenerationTargetClassDto instance) {
    this.delegate = new GenerationTargetClassDtoBuilder(instance);
    this.delegate.kind(TypeKind.INTERFACE);
  }

  /**
   * Creates a builder with kind preset to {@link TypeKind#INTERFACE}.
   *
   * @return builder with kind preset
   */
  public static GenerationTargetInterfaceDtoBuilder create() {
    return new GenerationTargetInterfaceDtoBuilder();
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAccessModifier}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classAccessModifier(
      Supplier<AccessModifier> classAccessModifierSupplier) {
    delegate.classAccessModifier(classAccessModifierSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAccessModifier}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classAccessModifier(
      AccessModifier classAccessModifier) {
    delegate.classAccessModifier(classAccessModifier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classAnnotation(AnnotationDto element) {
    delegate.classAnnotation(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classAnnotation(Class<?> annotationType) {
    delegate.classAnnotation(annotationType);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classAnnotation(String packageName, String className) {
    delegate.classAnnotation(packageName, className);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classAnnotation(
      Consumer<AnnotationDtoBuilder> classAnnotationBuilderConsumer) {
    delegate.classAnnotation(classAnnotationBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotations}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classAnnotations(
      Supplier<Set<AnnotationDto>> classAnnotationsSupplier) {
    delegate.classAnnotations(classAnnotationsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotations}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classAnnotations(Set<AnnotationDto> classAnnotations) {
    delegate.classAnnotations(classAnnotations);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classJavadoc(
      Consumer<JavadocDtoBuilder> classJavadocBuilderConsumer) {
    delegate.classJavadoc(classJavadocBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classJavadoc(
      Supplier<JavadocDto> classJavadocSupplier) {
    delegate.classJavadoc(classJavadocSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classJavadoc(JavadocDto classJavadoc) {
    delegate.classJavadoc(classJavadoc);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classJavadoc(String description) {
    delegate.classJavadoc(description);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder classJavadoc(
      String descriptionFormat, Object... args) {
    delegate.classJavadoc(descriptionFormat, args);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#formattingMode}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder formattingMode(
      Supplier<FormattingMode> formattingModeSupplier) {
    delegate.formattingMode(formattingModeSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#formattingMode}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder formattingMode(FormattingMode formattingMode) {
    delegate.formattingMode(formattingMode);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generic}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder generic(GenericParameterDto element) {
    delegate.generic(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generic}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder generic(
      Consumer<GenericParameterDtoBuilder> genericBuilderConsumer) {
    delegate.generic(genericBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generics}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder generics(
      Supplier<List<GenericParameterDto>> genericsSupplier) {
    delegate.generics(genericsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generics}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder generics(List<GenericParameterDto> generics) {
    delegate.generics(generics);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#importStatement}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder importStatement(ImportStatement element) {
    delegate.importStatement(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#importStatement}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder importStatement(Class<?> clazz) {
    delegate.importStatement(clazz);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#importStatement}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder importStatement(TypeName typeName) {
    delegate.importStatement(typeName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder imports(ImportStatement... imports) {
    delegate.imports(imports);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder imports(
      Consumer<HashSetBuilder<ImportStatement>> importsBuilderConsumer) {
    delegate.imports(importsBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder imports(
      Supplier<Set<ImportStatement>> importsSupplier) {
    delegate.imports(importsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder imports(Set<ImportStatement> imports) {
    delegate.imports(imports);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaceName}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder interfaceName(InterfaceName element) {
    delegate.interfaceName(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaces}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder interfaces(InterfaceName... interfaces) {
    delegate.interfaces(interfaces);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaces}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder interfaces(
      Consumer<HashSetBuilder<InterfaceName>> interfacesBuilderConsumer) {
    delegate.interfaces(interfacesBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaces}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder interfaces(
      Supplier<Set<InterfaceName>> interfacesSupplier) {
    delegate.interfaces(interfacesSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaces}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder interfaces(Set<InterfaceName> interfaces) {
    delegate.interfaces(interfaces);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#method}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder method(MethodDto element) {
    delegate.method(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#method}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder method(
      Consumer<MethodDtoBuilder> methodBuilderConsumer) {
    delegate.method(methodBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#methods}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder methods(Supplier<List<MethodDto>> methodsSupplier) {
    delegate.methods(methodsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#methods}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder methods(List<MethodDto> methods) {
    delegate.methods(methods);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedType}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder nestedType(NestedTypeDto element) {
    delegate.nestedType(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedType}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder nestedType(
      Consumer<NestedTypeDtoBuilder> nestedTypeBuilderConsumer) {
    delegate.nestedType(nestedTypeBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedTypes}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder nestedTypes(
      Supplier<List<NestedTypeDto>> nestedTypesSupplier) {
    delegate.nestedTypes(nestedTypesSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedTypes}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder nestedTypes(List<NestedTypeDto> nestedTypes) {
    delegate.nestedTypes(nestedTypes);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#typeName}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder typeName(Supplier<TypeName> typeNameSupplier) {
    delegate.typeName(typeNameSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#typeName}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder typeName(TypeName typeName) {
    delegate.typeName(typeName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#typeName}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder typeName(String packageName, String className) {
    delegate.typeName(packageName, className);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#staticImport}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder staticImport(Class<?> clazz, String memberName) {
    delegate.staticImport(clazz, memberName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#staticImport}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder staticImport(TypeName type, String memberName) {
    delegate.staticImport(type, memberName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaceName}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder interfaceName(Class<?> clazz) {
    delegate.interfaceName(clazz);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaceName}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder interfaceName(String packageName, String simpleName) {
    delegate.interfaceName(packageName, simpleName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generic}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder generic(String name) {
    delegate.generic(name);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generic}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder generic(String name, TypeName... upperBounds) {
    delegate.generic(name, upperBounds);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#genericWithUpperBound}.
   *
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder genericWithUpperBound(
      String name, Class<?>... upperBounds) {
    delegate.genericWithUpperBound(name, upperBounds);
    return this;
  }

  /**
   * Conditionally applies builder modifications based on a condition evaluation. The consumer
   * receives this specialized builder, so only helpers legal for an interface are reachable.
   *
   * @param condition the condition to evaluate
   * @param trueCase the consumer to apply if condition is true
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder conditional(
      BooleanSupplier condition, Consumer<GenerationTargetInterfaceDtoBuilder> trueCase) {
    return conditional(condition, trueCase, null);
  }

  /**
   * Conditionally applies builder modifications based on a condition evaluation. The consumers
   * receive this specialized builder, so only helpers legal for an interface are reachable.
   *
   * @param condition the condition to evaluate
   * @param trueCase the consumer to apply if condition is true
   * @param falseCase the consumer to apply if condition is false (can be null)
   * @return this builder
   */
  public GenerationTargetInterfaceDtoBuilder conditional(
      BooleanSupplier condition,
      Consumer<GenerationTargetInterfaceDtoBuilder> trueCase,
      Consumer<GenerationTargetInterfaceDtoBuilder> falseCase) {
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
