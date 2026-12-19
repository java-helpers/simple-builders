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
import static org.javahelpers.codegen.analysis.JavaLangAnalyser.propertyNameFromAccessor;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.ElementFilter;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.analysis.JavaLangAnalyser;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.ConstructorDtoBuilder;
import org.javahelpers.codegen.model.method.MethodCodeDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.simple.builders.core.annotations.IgnoreInBuilder;
import org.javahelpers.simple.builders.processor.generators.BuilderEnhancer;
import org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil;
import org.javahelpers.simple.builders.processor.model.core.BuilderDefinitionDto;
import org.javahelpers.simple.builders.processor.model.core.BuilderFieldDto;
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
  protected ConstructorDto createEmptyConstructor(BuilderDefinitionDto builderDto) {
    String targetFullName = builderDto.getBuildingTargetTypeName().getFullQualifiedName();
    return ConstructorDtoBuilder.create()
        .visibility(builderDto.getConfiguration().getBuilderConstructorAccess())
        .javadoc(j -> j.description("Empty constructor of builder for {@code %s}.", targetFullName))
        .build();
  }

  /** Creates the from-instance constructor. */
  protected ConstructorDto createFromInstanceConstructor(BuilderDefinitionDto builderDto) {
    ConstructorDto constructor =
        ConstructorDtoBuilder.create()
            .visibility(builderDto.getConfiguration().getBuilderConstructorAccess())
            .parameter(
                el ->
                    el.parameterName("instance")
                        .parameterTypeName(
                            MethodGeneratorUtil.createGenericTypeName(
                                builderDto.getBuildingTargetTypeName(), builderDto.getGenerics())))
            .build();

    // Build constructor code body
    MethodCodeDto codeDto = new MethodCodeDto();
    constructor.setMethodCodeDto(codeDto);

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
                  codeDto.addCodeBlockImport(IllegalArgumentException.class);
                }
                codeDto.append(
                    """
                    this.%s = TrackedValue.initialValue(instance.%s());
                    """
                        .formatted(fieldName, getterName));
              });
      // If no getter available - cannot initialize this field
      // Leave it unset (will use unsetValue() from field initializer)
    }

    String targetFullName = builderDto.getBuildingTargetTypeName().getFullQualifiedName();
    constructor.setJavadoc(
        JavadocDtoBuilder.create()
            .description("Initialisation of builder for {@code %s} by a instance.", targetFullName)
            .param("instance", "object instance for initialisiation")
            .build());

    return constructor;
  }

  private static void addGetterOnlyUncopyableProperties(
      TypeElement annotatedType,
      BuilderDefinitionDto builderDto,
      BuilderProcessingContext context,
      Set<String> uncopyableProperties) {
    Set<String> builderProperties = new HashSet<>();
    for (BuilderFieldDto field : builderDto.getAllFieldsForBuilder()) {
      builderProperties.add(field.getOriginalFieldName());
      builderProperties.add(field.getFieldNameInBuilder());
    }
    for (ExecutableElement method : ElementFilter.methodsIn(context.getAllMembers(annotatedType))) {
      List<String> candidates = getterOnlyPropertyNames(method, context);
      // boolean is-getters serve both the stripped ('ready') and the prefixed ('isReady')
      // property name, matching setter-derived properties like setIsReady -> isReady
      if (!candidates.isEmpty() && Collections.disjoint(candidates, builderProperties)) {
        boolean ignored =
            candidates.stream()
                .anyMatch(candidate -> hasIgnoredSetter(annotatedType, candidate, context));
        if (!ignored) {
          uncopyableProperties.add(candidates.get(0));
        }
      }
    }
  }

  private static boolean hasIgnoredSetter(
      TypeElement annotatedType, String propertyName, BuilderProcessingContext context) {
    return JavaLangAnalyser.findSetterForField(annotatedType, propertyName, context)
        .filter(setter -> !hasNotAnnotation(IgnoreInBuilder.class, setter))
        .isPresent();
  }

  private static List<String> getterOnlyPropertyNames(
      ExecutableElement method, BuilderProcessingContext context) {
    if (!method.getParameters().isEmpty()
        || method.getReturnType().getKind() == javax.lang.model.type.TypeKind.VOID
        || method.getModifiers().contains(Modifier.STATIC)
        || method.getModifiers().contains(Modifier.PRIVATE)
        || !hasNotAnnotation(IgnoreInBuilder.class, method)
        || !context.isMemberAccessibleFromBuilderPackage(method)
        || method.getEnclosingElement() instanceof TypeElement owner
            && "java.lang.Object".equals(owner.getQualifiedName().toString())) {
      return List.of();
    }
    String name = method.getSimpleName().toString();
    if (name.startsWith("get") && name.length() > 3 && Character.isUpperCase(name.charAt(3))) {
      String propertyName = propertyNameFromAccessor(method);
      return SourceVersion.isName(propertyName) ? List.of(propertyName) : List.of();
    }
    if (name.startsWith("is")
        && name.length() > 2
        && Character.isUpperCase(name.charAt(2))
        && method.getReturnType().getKind() == javax.lang.model.type.TypeKind.BOOLEAN) {
      String stripped = StringUtils.uncapitalize(name.substring(2));
      return !stripped.isEmpty() && SourceVersion.isName(stripped)
          ? List.of(stripped, name)
          : List.of();
    }
    return List.of();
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
      context.warning(
          annotatedType,
          "%s: with()/copy constructor cannot copy %d propert%s: %s",
          annotatedType.getSimpleName(),
          uncopyableProperties.size(),
          uncopyableProperties.size() == 1 ? "y" : "ies",
          String.join(", ", uncopyableProperties));
    }
  }
}
