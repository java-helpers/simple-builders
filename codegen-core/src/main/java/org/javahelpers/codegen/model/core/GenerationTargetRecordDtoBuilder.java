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
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.ConstructorDtoBuilder;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.codegen.model.type.GenericParameterDtoBuilder;
import org.javahelpers.codegen.model.type.NestedTypeDto;
import org.javahelpers.codegen.model.type.NestedTypeDtoBuilder;
import org.javahelpers.codegen.model.type.TypeKind;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * Builder for a generation target of kind {@link TypeKind#RECORD} (a record). Uses composition over
 * the shared target builder: only helpers that are legal for a record are exposed. Records cannot
 * extend a super type, so this builder does not expose one. Fields of a record are its components.
 */
public class GenerationTargetRecordDtoBuilder {

  private final GenerationTargetClassDtoBuilder delegate;

  /** Creates a builder with kind preset to {@link TypeKind#RECORD}. */
  public GenerationTargetRecordDtoBuilder() {
    this.delegate = new GenerationTargetClassDtoBuilder();
    this.delegate.kind(TypeKind.RECORD);
  }

  /**
   * Creates a builder initializing the delegate from the given instance.
   *
   * @param instance instance to copy
   */
  public GenerationTargetRecordDtoBuilder(GenerationTargetClassDto instance) {
    this.delegate = new GenerationTargetClassDtoBuilder(instance);
    this.delegate.kind(TypeKind.RECORD);
  }

  /**
   * Creates a builder with kind preset to {@link TypeKind#RECORD}.
   *
   * @return builder with kind preset
   */
  public static GenerationTargetRecordDtoBuilder create() {
    return new GenerationTargetRecordDtoBuilder();
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAccessModifier}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classAccessModifier(
      Supplier<AccessModifier> classAccessModifierSupplier) {
    delegate.classAccessModifier(classAccessModifierSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAccessModifier}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classAccessModifier(AccessModifier classAccessModifier) {
    delegate.classAccessModifier(classAccessModifier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classAnnotation(AnnotationDto element) {
    delegate.classAnnotation(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classAnnotation(Class<?> annotationType) {
    delegate.classAnnotation(annotationType);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classAnnotation(String packageName, String className) {
    delegate.classAnnotation(packageName, className);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotation}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classAnnotation(
      Consumer<AnnotationDtoBuilder> classAnnotationBuilderConsumer) {
    delegate.classAnnotation(classAnnotationBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotations}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classAnnotations(
      Supplier<Set<AnnotationDto>> classAnnotationsSupplier) {
    delegate.classAnnotations(classAnnotationsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classAnnotations}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classAnnotations(Set<AnnotationDto> classAnnotations) {
    delegate.classAnnotations(classAnnotations);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classField}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classField(ClassFieldDto element) {
    delegate.classField(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classField}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classField(
      Consumer<ClassFieldDtoBuilder> classFieldBuilderConsumer) {
    delegate.classField(classFieldBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classFields}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classFields(
      Supplier<List<ClassFieldDto>> classFieldsSupplier) {
    delegate.classFields(classFieldsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classFields}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classFields(List<ClassFieldDto> classFields) {
    delegate.classFields(classFields);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classJavadoc(
      Consumer<JavadocDtoBuilder> classJavadocBuilderConsumer) {
    delegate.classJavadoc(classJavadocBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classJavadoc(Supplier<JavadocDto> classJavadocSupplier) {
    delegate.classJavadoc(classJavadocSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classJavadoc(JavadocDto classJavadoc) {
    delegate.classJavadoc(classJavadoc);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classJavadoc(String description) {
    delegate.classJavadoc(description);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#classJavadoc}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder classJavadoc(String descriptionFormat, Object... args) {
    delegate.classJavadoc(descriptionFormat, args);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#constructor}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder constructor(ConstructorDto element) {
    delegate.constructor(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#constructor}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder constructor(
      Consumer<ConstructorDtoBuilder> constructorBuilderConsumer) {
    delegate.constructor(constructorBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#constructors}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder constructors(
      Supplier<List<ConstructorDto>> constructorsSupplier) {
    delegate.constructors(constructorsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#constructors}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder constructors(List<ConstructorDto> constructors) {
    delegate.constructors(constructors);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#formattingMode}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder formattingMode(
      Supplier<FormattingMode> formattingModeSupplier) {
    delegate.formattingMode(formattingModeSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#formattingMode}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder formattingMode(FormattingMode formattingMode) {
    delegate.formattingMode(formattingMode);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generic}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder generic(GenericParameterDto element) {
    delegate.generic(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generic}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder generic(
      Consumer<GenericParameterDtoBuilder> genericBuilderConsumer) {
    delegate.generic(genericBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generics}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder generics(
      Supplier<List<GenericParameterDto>> genericsSupplier) {
    delegate.generics(genericsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generics}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder generics(List<GenericParameterDto> generics) {
    delegate.generics(generics);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#importStatement}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder importStatement(ImportStatement element) {
    delegate.importStatement(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#importStatement}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder importStatement(Class<?> clazz) {
    delegate.importStatement(clazz);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#importStatement}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder importStatement(TypeName typeName) {
    delegate.importStatement(typeName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder imports(ImportStatement... imports) {
    delegate.imports(imports);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder imports(
      Consumer<HashSetBuilder<ImportStatement>> importsBuilderConsumer) {
    delegate.imports(importsBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder imports(Supplier<Set<ImportStatement>> importsSupplier) {
    delegate.imports(importsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#imports}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder imports(Set<ImportStatement> imports) {
    delegate.imports(imports);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaceName}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder interfaceName(InterfaceName element) {
    delegate.interfaceName(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaces}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder interfaces(InterfaceName... interfaces) {
    delegate.interfaces(interfaces);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaces}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder interfaces(
      Consumer<HashSetBuilder<InterfaceName>> interfacesBuilderConsumer) {
    delegate.interfaces(interfacesBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaces}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder interfaces(
      Supplier<Set<InterfaceName>> interfacesSupplier) {
    delegate.interfaces(interfacesSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaces}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder interfaces(Set<InterfaceName> interfaces) {
    delegate.interfaces(interfaces);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#method}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder method(MethodDto element) {
    delegate.method(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#method}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder method(Consumer<MethodDtoBuilder> methodBuilderConsumer) {
    delegate.method(methodBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#methods}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder methods(Supplier<List<MethodDto>> methodsSupplier) {
    delegate.methods(methodsSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#methods}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder methods(List<MethodDto> methods) {
    delegate.methods(methods);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedType}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder nestedType(NestedTypeDto element) {
    delegate.nestedType(element);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedType}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder nestedType(
      Consumer<NestedTypeDtoBuilder> nestedTypeBuilderConsumer) {
    delegate.nestedType(nestedTypeBuilderConsumer);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedTypes}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder nestedTypes(
      Supplier<List<NestedTypeDto>> nestedTypesSupplier) {
    delegate.nestedTypes(nestedTypesSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#nestedTypes}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder nestedTypes(List<NestedTypeDto> nestedTypes) {
    delegate.nestedTypes(nestedTypes);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#typeName}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder typeName(Supplier<TypeName> typeNameSupplier) {
    delegate.typeName(typeNameSupplier);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#typeName}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder typeName(TypeName typeName) {
    delegate.typeName(typeName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#typeName}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder typeName(String packageName, String className) {
    delegate.typeName(packageName, className);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#staticImport}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder staticImport(Class<?> clazz, String memberName) {
    delegate.staticImport(clazz, memberName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#staticImport}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder staticImport(TypeName type, String memberName) {
    delegate.staticImport(type, memberName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaceName}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder interfaceName(Class<?> clazz) {
    delegate.interfaceName(clazz);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#interfaceName}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder interfaceName(String packageName, String simpleName) {
    delegate.interfaceName(packageName, simpleName);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generic}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder generic(String name) {
    delegate.generic(name);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#generic}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder generic(String name, TypeName... upperBounds) {
    delegate.generic(name, upperBounds);
    return this;
  }

  /**
   * Delegates to {@link GenerationTargetClassDtoBuilder#genericWithUpperBound}.
   *
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder genericWithUpperBound(
      String name, Class<?>... upperBounds) {
    delegate.genericWithUpperBound(name, upperBounds);
    return this;
  }

  /**
   * Adds a record component, which is a field of the record rendered in the record header.
   *
   * @param componentConsumer consumer of the field builder
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder recordComponent(
      Consumer<ClassFieldDtoBuilder> componentConsumer) {
    return classField(componentConsumer);
  }

  /**
   * Conditionally applies builder modifications based on a condition evaluation. The consumer
   * receives this specialized builder, so only helpers legal for a record are reachable.
   *
   * @param condition the condition to evaluate
   * @param trueCase the consumer to apply if condition is true
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder conditional(
      BooleanSupplier condition, Consumer<GenerationTargetRecordDtoBuilder> trueCase) {
    return conditional(condition, trueCase, null);
  }

  /**
   * Conditionally applies builder modifications based on a condition evaluation. The consumers
   * receive this specialized builder, so only helpers legal for a record are reachable.
   *
   * @param condition the condition to evaluate
   * @param trueCase the consumer to apply if condition is true
   * @param falseCase the consumer to apply if condition is false (can be null)
   * @return this builder
   */
  public GenerationTargetRecordDtoBuilder conditional(
      BooleanSupplier condition,
      Consumer<GenerationTargetRecordDtoBuilder> trueCase,
      Consumer<GenerationTargetRecordDtoBuilder> falseCase) {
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
