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

package org.javahelpers.simple.builders.processor.model.core;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.AbstractTypeDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.InterfaceDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.MethodCodePlaceholder;
import org.javahelpers.codegen.model.method.MethodCodeStringPlaceholder;
import org.javahelpers.codegen.model.method.MethodCodeTypePlaceholder;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDto;
import org.javahelpers.simple.builders.processor.model.type.BuilderNestedTypeDto;

/**
 * Maps generation-side DTOs ({@link BuilderDefinitionDto}, {@link BuilderMethodDto}, {@link
 * BuilderNestedTypeDto}) to rendering-side DTOs ({@link GenerationTargetDto}, {@link MethodDto},
 * {@link TypeDeclarationDto}).
 *
 * <p>This mapper copies all rendering-relevant fields from the generation DTOs to the rendering
 * DTOs. Generation-only fields ({@code sourceFieldName}, {@code constructorField}, {@code
 * exampleChainFragment}) are not mapped.
 *
 * <p>The effective {@link BuilderConfiguration} controls whether Javadoc is emitted: when {@code
 * generateJavaDoc} is disabled, all {@link JavadocDto} instances are left out of the rendering DTO
 * so the code generator can remain a pure renderer.
 */
public class BuilderToGenerationTypeMapper {

  /**
   * Emission order for generated methods, applied while mapping to the rendering DTOs: ordering
   * value (create/fluent/conditional/build/toString/helper sections), access modifier (public
   * first, private last), non-static before static, originating field (alphabetically,
   * builder-level methods last), method name, direct field setter last within a same-named overload
   * group, parameter count, non-generic first, full signature.
   */
  private static final Comparator<FieldMethod> METHOD_EMISSION_ORDER =
      BuilderToGenerationTypeMapper::compareFieldMethods;

  private final BuilderConfiguration configuration;

  /**
   * Creates a mapper for the given builder configuration.
   *
   * @param configuration the builder configuration (already merged with global compiler arguments)
   */
  public BuilderToGenerationTypeMapper(BuilderConfiguration configuration) {
    this.configuration = configuration;
  }

  /**
   * Maps a {@link BuilderDefinitionDto} (generation DTO) to a {@link GenerationTargetDto}
   * (rendering DTO) for code generation.
   *
   * <p>This maps all rendering-relevant fields, converting {@link BuilderMethodDto} to {@link
   * MethodDto} and {@link BuilderNestedTypeDto} to {@link TypeDeclarationDto}.
   *
   * @param builderDto the generation DTO
   * @return the rendering DTO for code generation
   */
  public GenerationTargetDto toRenderingDto(BuilderDefinitionDto builderDto) {
    GenerationTargetDto target = new GenerationTargetDto();
    target.setPackageName(builderDto.getTypeName().getPackageName());
    ClassDeclarationDto renderingDto = new ClassDeclarationDto();
    renderingDto.setName(builderDto.getTypeName().getClassName());
    target.setDeclaration(renderingDto);
    renderingDto.setVisibility(builderDto.getClassAccessModifier());
    renderingDto.setSuperType(builderDto.getSuperType());
    renderingDto.setJavadoc(
        configuration.shouldGenerateJavaDoc() ? builderDto.getClassJavadoc() : null);
    target.setFormattingMode(configuration.formattingModeEnum());

    builderDto.getClassFields().stream()
        .map(this::toRenderingClassField)
        .forEach(renderingDto::addField);

    builderDto.getConstructors().stream()
        .map(this::toRenderingConstructor)
        .forEach(renderingDto::addConstructor);

    builderDto.getGenerics().forEach(renderingDto::addGenericParameter);

    // Copy imports
    builderDto.getImports().forEach(target::addImport);

    // Copy class annotations
    builderDto.getClassAnnotations().forEach(renderingDto::addAnnotation);

    // Copy interfaces
    builderDto.getInterfaces().forEach(renderingDto::addInterfaceType);

    // Map and copy methods in emission order (see METHOD_EMISSION_ORDER): field-originated
    // methods stay grouped per field, builder-level methods come after grouped ones.
    Stream<FieldMethod> fieldMethods =
        Stream.concat(
            Stream.of(
                    builderDto.getConstructorFieldsForBuilder(),
                    builderDto.getSetterFieldsForBuilder())
                .flatMap(List::stream)
                .flatMap(
                    field ->
                        field.getMethods().stream().map(method -> new FieldMethod(field, method))),
            builderDto.getMethods().stream().map(method -> new FieldMethod(null, method)));
    fieldMethods
        .sorted(METHOD_EMISSION_ORDER)
        .forEach(pair -> renderingDto.addMethod(toMethodDto(pair.method())));

    builderDto
        .getNestedTypes()
        .forEach(nestedType -> renderingDto.addNestedType(toDeclaration(nestedType)));

    return target;
  }

  /**
   * Maps a {@link BuilderNestedTypeDto} (generation DTO) to a {@link TypeDeclarationDto} (rendering
   * DTO).
   *
   * <p>All rendering-relevant fields are copied, including type name, kind, visibility, javadoc,
   * annotations, and methods (mapped via {@link #toMethodDto}).
   *
   * @param builderNestedType the generation DTO to map
   * @return a new {@link TypeDeclarationDto} with all rendering fields copied
   */
  public TypeDeclarationDto toDeclaration(BuilderNestedTypeDto builderNestedType) {
    AbstractTypeDeclarationDtoBuilder<?, ?> builder =
        switch (builderNestedType.getKind()) {
          case CLASS ->
              ClassDeclarationDtoBuilder.create()
                  .generics(builderNestedType.getGenericParameters());
          case INTERFACE ->
              InterfaceDeclarationDtoBuilder.create()
                  .generics(builderNestedType.getGenericParameters());
        };
    return builder
        .name(builderNestedType.getTypeName())
        .visibility(builderNestedType.getVisibility())
        .javadoc(configuration.shouldGenerateJavaDoc() ? builderNestedType.getJavadoc() : null)
        .annotations(builderNestedType.getAnnotations())
        .methods(builderNestedType.getMethods().stream().map(this::toMethodDto).toList())
        .build();
  }

  /**
   * Maps a {@link BuilderMethodDto} to a {@link MethodDto}, enriching the javadoc with the
   * pre-built source description if available.
   *
   * <p>All rendering-relevant fields are copied. The {@code MethodCodeDto} is shared by reference
   * (not deep-copied), since the rendering phase only reads from it.
   *
   * @param classMethod the generation DTO to map
   * @return a new {@link MethodDto} with all rendering fields copied
   */
  private MethodDto toMethodDto(BuilderMethodDto classMethod) {
    MethodDto method =
        MethodDtoBuilder.create()
            .methodName(classMethod.getMethodName())
            .returnType(classMethod.getReturnType())
            .modifier(classMethod.getModifier().orElse(null))
            .isStatic(classMethod.isStatic())
            .javadoc(configuration.shouldGenerateJavaDoc() ? buildMethodJavadoc(classMethod) : null)
            .annotations(classMethod.getAnnotations())
            .parameters(classMethod.getParameters())
            .genericParameters(classMethod.getGenericParameters())
            .build();

    // Copy method code: set code format, copy all arguments, and preserve explicit code-block
    // imports
    if (classMethod.hasCode()) {
      method.setCode(classMethod.getMethodCodeDto().getCodeFormat());
      for (MethodCodePlaceholder<?> argument : classMethod.getMethodCodeDto().getCodeArguments()) {
        if (argument instanceof MethodCodeStringPlaceholder stringPlaceholder) {
          method.addArgument(stringPlaceholder.getLabel(), stringPlaceholder.getValue());
        } else if (argument instanceof MethodCodeTypePlaceholder typePlaceholder) {
          method.addArgument(typePlaceholder.getLabel(), typePlaceholder.getValue());
        }
      }
      method
          .getMethodCodeDto()
          .getCodeBlockImports()
          .addAll(classMethod.getMethodCodeDto().getCodeBlockImports());
    }

    return method;
  }

  /**
   * Pair of a builder method and the field it originates from; {@code field} is {@code null} for
   * builder-level methods created by enhancers.
   */
  private record FieldMethod(BuilderFieldDto field, BuilderMethodDto method) {}

  private static int compareFieldMethods(FieldMethod p1, FieldMethod p2) {
    BuilderMethodDto m1 = p1.method();
    BuilderMethodDto m2 = p2.method();

    int orderingCompare = Integer.compare(m1.getOrdering(), m2.getOrdering());
    if (orderingCompare != 0) {
      return orderingCompare;
    }
    int modifierCompare = Integer.compare(accessModifierRank(m1), accessModifierRank(m2));
    if (modifierCompare != 0) {
      return modifierCompare;
    }
    int staticCompare = Boolean.compare(m1.isStatic(), m2.isStatic());
    if (staticCompare != 0) {
      return staticCompare;
    }
    int groupCompare = StringUtils.compare(groupKeyOf(p1), groupKeyOf(p2), false);
    if (groupCompare != 0) {
      return groupCompare;
    }
    int nameCompare = m1.getMethodName().compareTo(m2.getMethodName());
    if (nameCompare != 0) {
      return nameCompare;
    }
    // Within a same-named overload group the direct setter is emitted last, so consumers that
    // resolve overloaded builder methods last-wins (e.g. MapStruct) bind to it.
    int directSetterCompare = Boolean.compare(isDirectFieldSetter(p1), isDirectFieldSetter(p2));
    if (directSetterCompare != 0) {
      return directSetterCompare;
    }
    int paramCountCompare = Integer.compare(m1.getParameters().size(), m2.getParameters().size());
    if (paramCountCompare != 0) {
      return paramCountCompare;
    }
    boolean m1Generic = hasGenericParameters(m1);
    boolean m2Generic = hasGenericParameters(m2);
    if (m1Generic != m2Generic) {
      return m1Generic ? 1 : -1;
    }
    return m1.getSignatureKey().compareTo(m2.getSignatureKey());
  }

  /** Group key clustering field-originated methods; {@code null} for builder-level methods. */
  private static String groupKeyOf(FieldMethod pair) {
    return pair.field() == null ? null : pair.field().getFieldNameInBuilder();
  }

  /** Visibility rank: public first, private last; absent modifier means package-private. */
  private static int accessModifierRank(BuilderMethodDto method) {
    return method
        .getModifier()
        .map(
            modifier ->
                switch (modifier) {
                  case DEFAULT, PUBLIC -> 0;
                  case PROTECTED -> 1;
                  case PACKAGE_PRIVATE -> 2;
                  case PRIVATE -> 3;
                })
        .orElse(2);
  }

  private static boolean isDirectFieldSetter(FieldMethod pair) {
    return pair.field() != null && isDirectFieldSetter(pair.method(), pair.field());
  }

  private static boolean hasGenericParameters(BuilderMethodDto method) {
    return method.getParameters().stream()
        .anyMatch(param -> param.getParameterType().getFullQualifiedName().contains("<"));
  }

  /**
   * Whether {@code method} is the direct setter of {@code field}: exactly one parameter of the
   * field's declared type.
   */
  private static boolean isDirectFieldSetter(BuilderMethodDto method, BuilderFieldDto field) {
    return method.getParameters().size() == 1
        && method
            .getParameters()
            .get(0)
            .getParameterType()
            .getFullQualifiedName()
            .equals(field.getFieldType().getFullQualifiedName());
  }

  /**
   * Returns the given class field, clearing its Javadoc when Javadoc generation is disabled.
   *
   * @param classField the source class field
   * @return the class field ready for rendering
   */
  private ClassFieldDto toRenderingClassField(ClassFieldDto classField) {
    if (!configuration.shouldGenerateJavaDoc()) {
      classField.setJavadoc(null);
    }
    return classField;
  }

  /**
   * Returns the given constructor, clearing its Javadoc when Javadoc generation is disabled.
   *
   * @param constructor the source constructor
   * @return the constructor ready for rendering
   */
  private ConstructorDto toRenderingConstructor(ConstructorDto constructor) {
    if (!configuration.shouldGenerateJavaDoc()) {
      constructor.setJavadoc(null);
    }
    return constructor;
  }

  /**
   * Builds the {@link JavadocDto} for a method, appending the pre-built source description when a
   * source field is known.
   *
   * @param classMethod the generation method DTO
   * @return the Javadoc to render, or {@code null} when none is present
   */
  private JavadocDto buildMethodJavadoc(BuilderMethodDto classMethod) {
    JavadocDto javadoc = classMethod.getJavadoc();
    if (StringUtils.isNotBlank(classMethod.getSourceFieldName())) {
      if (javadoc == null) {
        javadoc = JavadocDtoBuilder.create().build();
      }
      String sourceDescription = classMethod.getSourceDescription();
      if (sourceDescription != null) {
        javadoc.appendDescriptionLine(sourceDescription);
      }
    }
    return javadoc;
  }
}
