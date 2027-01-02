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

package org.javahelpers.simple.builders.processor.generators.builder;

import static org.javahelpers.codegen.analysis.JavaLangAnalyser.hasNotAnnotation;
import static org.javahelpers.simple.builders.processor.processing.BuilderDefinitionCreator.propertyNameByAnnotation;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.analysis.JavaLangAnalyser;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
import org.javahelpers.simple.builders.core.annotations.IgnoreInBuilder;
import org.javahelpers.simple.builders.processor.generators.BuilderEnhancer;
import org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil;
import org.javahelpers.simple.builders.processor.model.core.BuilderDefinitionDto;
import org.javahelpers.simple.builders.processor.model.core.BuilderFieldDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderConstructorDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderConstructorDtoBuilder;
import org.javahelpers.simple.builders.processor.model.method.CodeBlockDto;
import org.javahelpers.simple.builders.processor.processing.BuilderProcessingContext;

/**
 * Enhancer that adds builder constructors.
 *
 * <p>This enhancer generates the two builder constructors:
 *
 * <ul>
 *   <li>Empty constructor - for creating a new builder from scratch
 *   <li>From-instance constructor - for creating a builder initialized from an existing DTO
 *       instance
 * </ul>
 *
 * <p>Priority: 95 (runs after CoreMethodsEnhancer at 100)
 */
public class ConstructorEnhancer implements BuilderEnhancer {

  private static final int PRIORITY = 95;

  @Override
  public int getPriority() {
    return PRIORITY;
  }

  @Override
  public boolean appliesTo(
      BuilderDefinitionDto builderDto, TypeName dtoType, BuilderProcessingContext context) {
    return true; // Constructors are always needed
  }

  @Override
  public void enhanceBuilder(BuilderDefinitionDto builderDto, BuilderProcessingContext context) {
    warnAboutUncopyableProperties(builderDto, context);
    builderDto.addConstructor(createEmptyConstructor(builderDto));
    builderDto.addConstructor(createFromInstanceConstructor(builderDto));
  }

  /** Creates the empty constructor. */
  protected BuilderConstructorDto createEmptyConstructor(BuilderDefinitionDto builderDto) {
    String targetFullName = builderDto.getBuildingTargetTypeName().getFullQualifiedName();
    return BuilderConstructorDtoBuilder.create()
        .visibility(builderDto.getConfiguration().getBuilderConstructorAccess())
        .javadoc(j -> j.description("Empty constructor of builder for {@code %s}.", targetFullName))
        .build();
  }

  /** Creates the from-instance constructor. */
  protected BuilderConstructorDto createFromInstanceConstructor(BuilderDefinitionDto builderDto) {
    String targetFullName = builderDto.getBuildingTargetTypeName().getFullQualifiedName();
    BuilderConstructorDtoBuilder constructorBuilder =
        BuilderConstructorDtoBuilder.create()
            .visibility(builderDto.getConfiguration().getBuilderConstructorAccess())
            .parameter(
                el ->
                    el.parameterName("instance")
                        .parameterTypeName(
                            MethodGeneratorUtil.createGenericTypeName(
                                builderDto.getBuildingTargetTypeName(), builderDto.getGenerics())))
            .javadoc(
                j ->
                    j.description(
                            "Initialisation of builder for {@code %s} by a instance.",
                            targetFullName)
                        .param("instance", "object instance for initialisiation"));

    // Build constructor code body in a builder-domain block; conversion into core method code
    // and hoisting of the snippet imports happen in the mapper at assembly time (issue #580)
    CodeBlockDto codeDto = new CodeBlockDto();
    // Initialize fields from instance
    for (BuilderFieldDto field : builderDto.getAllFieldsForBuilder()) {
      String fieldName = field.getFieldNameInBuilder();

      // getGetterName() returns Optional<String>
      field
          .getGetterName()
          .ifPresent(
              getterName -> {
                // Field has a getter - use it
                if (field.isNonNullable() && !(field.getFieldType() instanceof TypeNamePrimitive)) {
                  // Non-nullable non-primitive field - validate not null
                  // Skip primitives as they can't be compared to null (compilation error)
                  codeDto.append(
                      """
                          if (instance.%s() == null) {
                            throw new IllegalArgumentException("Field '%s' is non-null but instance.%s() returned null");
                          }
                          """,
                      getterName, fieldName, getterName);
                  codeDto.addImport(IllegalArgumentException.class);
                }
                if (field.getGetterInfo().optional()) {
                  codeDto.addStaticMethodArgument(
                      MethodGeneratorUtil.TRACKED_VALUE_INITIAL_VALUE_OF);
                  codeDto.append(
                      """
                      this.%s = $TrackedValue.initialValueOf:T(instance.%s());
                      """
                          .formatted(fieldName, getterName));
                } else {
                  codeDto.addStaticMethodArgument(MethodGeneratorUtil.TRACKED_VALUE_INITIAL_VALUE);
                  codeDto.append(
                      """
                      this.%s = $TrackedValue.initialValue:T(instance.%s());
                      """
                          .formatted(fieldName, getterName));
                }
              });
      // If no getter available - cannot initialize this field
      // Leave it unset (will use unsetValue() from field initializer)
    }

    return constructorBuilder.codeBlock(codeDto).build();
  }

  private static void addGetterOnlyUncopyableProperties(
      TypeElement annotatedType,
      BuilderDefinitionDto builderDto,
      BuilderProcessingContext context,
      Set<String> uncopyableProperties) {
    Set<String> builderProperties =
        builderDto.getAllFieldsForBuilder().stream()
            .map(BuilderFieldDto::getOriginalFieldName)
            .collect(Collectors.toSet());
    JavaLangAnalyser.findGetterMethods(annotatedType, context).stream()
        .filter(method -> !hasIgnoreAnnotation(method))
        .map(ConstructorEnhancer::getterPropertyName)
        .flatMap(Optional::stream)
        .filter(propertyName -> !builderProperties.contains(propertyName))
        .filter(propertyName -> !hasIgnoredSetter(annotatedType, propertyName, context))
        .filter(propertyName -> !hasExplicitlyRemappedSetter(annotatedType, propertyName, context))
        .forEach(uncopyableProperties::add);
  }

  private static boolean hasIgnoreAnnotation(ExecutableElement method) {
    return !hasNotAnnotation(IgnoreInBuilder.class, method);
  }

  private static boolean hasIgnoredSetter(
      TypeElement annotatedType, String propertyName, BuilderProcessingContext context) {
    return JavaLangAnalyser.findSetterForField(annotatedType, propertyName, context)
        .filter(ConstructorEnhancer::hasIgnoreAnnotation)
        .isPresent();
  }

  /**
   * Whether the property's conventional setter is explicitly bound to a different property via
   * {@link BuilderProperty}. The getter-only shape is then intentional accessor reorganization, not
   * state the user forgot to make writable, so it must not raise the uncopyable warning.
   */
  private static boolean hasExplicitlyRemappedSetter(
      TypeElement annotatedType, String propertyName, BuilderProcessingContext context) {
    return JavaLangAnalyser.findSetterForField(annotatedType, propertyName, context)
        .filter(
            setter ->
                propertyNameByAnnotation(setter)
                    .filter(mapped -> !mapped.equals(propertyName))
                    .isPresent())
        .isPresent();
  }

  private static Optional<String> getterPropertyName(ExecutableElement method) {
    String propertyName =
        propertyNameByAnnotation(method).orElseGet(() -> JavaLangAnalyser.propertyNameOf(method));
    return propertyName.isEmpty() || !SourceVersion.isName(propertyName)
        ? Optional.empty()
        : Optional.of(propertyName);
  }

  private static void warnAboutUncopyableProperties(
      BuilderDefinitionDto builderDto, BuilderProcessingContext context) {
    TypeElement annotatedType =
        context.getTypeElement(builderDto.getBuildingTargetTypeName().getRawQualifiedName());
    if (annotatedType == null) {
      return;
    }
    Set<String> uncopyableProperties = new LinkedHashSet<>();
    builderDto.getAllFieldsForBuilder().stream()
        .filter(field -> field.getGetterInfo() == null)
        .map(BuilderFieldDto::getFieldNameInBuilder)
        .forEach(uncopyableProperties::add);
    addGetterOnlyUncopyableProperties(annotatedType, builderDto, context, uncopyableProperties);
    if (!uncopyableProperties.isEmpty()) {
      int uncopyableCount = uncopyableProperties.size();
      context.warning(
          annotatedType,
          "%s: with()/copy constructor cannot copy %d propert%s: %s",
          annotatedType.getSimpleName(),
          uncopyableCount,
          uncopyableCount == 1 ? "y" : "ies",
          StringUtils.join(uncopyableProperties, ", "));
    }
  }
}
