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
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.ClassFieldDtoBuilder;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDto;
import org.javahelpers.codegen.model.declaration.InterfaceDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.CodeTemplateDto;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.ConstructorDtoBuilder;
import org.javahelpers.codegen.model.method.MethodCodeDto;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.simple.builders.processor.model.method.BuilderConstructorDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDto;
import org.javahelpers.simple.builders.processor.model.method.CodeBlockArgument;
import org.javahelpers.simple.builders.processor.model.method.CodeBlockDto;
import org.javahelpers.simple.builders.processor.model.type.BuilderNestedInterfaceDto;

/**
 * Maps generation-side DTOs ({@link BuilderDefinitionDto}, {@link BuilderMethodDto}, {@link
 * BuilderNestedInterfaceDto}) to rendering-side DTOs ({@link GenerationTargetDto}, {@link
 * MethodDto}, {@link TypeDeclarationDto}).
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
  private final Consumer<String> errorReporter;

  /**
   * Creates a mapper for the given builder configuration.
   *
   * @param configuration the builder configuration (already merged with global compiler arguments)
   */
  public BuilderToGenerationTypeMapper(BuilderConfiguration configuration) {
    this(configuration, error -> {});
  }

  /**
   * Creates the mapper.
   *
   * @param configuration the builder configuration
   * @param errorReporter consumer of error messages, for example demanded imports dropped through
   *     simple-name collisions
   */
  public BuilderToGenerationTypeMapper(
      BuilderConfiguration configuration, Consumer<String> errorReporter) {
    this.configuration = configuration;
    this.errorReporter = errorReporter;
  }

  /**
   * Maps a {@link BuilderDefinitionDto} (generation DTO) to a {@link GenerationTargetDto}
   * (rendering DTO) for code generation.
   *
   * <p>This maps all rendering-relevant fields, converting {@link BuilderMethodDto} to {@link
   * MethodDto} and {@link BuilderNestedInterfaceDto} to {@link TypeDeclarationDto}.
   *
   * @param builderDto the generation DTO
   * @return the rendering DTO for code generation
   */
  public GenerationTargetDto toRenderingDto(BuilderDefinitionDto builderDto) {
    GenerationTargetDto target = new GenerationTargetDto();
    target.setPackageName(builderDto.getTypeName().getPackageName());
    ClassDeclarationDto renderingDto = new ClassDeclarationDto();
    renderingDto.setName(builderDto.getTypeName().getSimpleName());
    target.setDeclaration(renderingDto);
    renderingDto.setVisibility(builderDto.getClassAccessModifier());
    renderingDto.setFinal(configuration.shouldGenerateFinalBuilder());
    renderingDto.setSuperType(builderDto.getSuperType());
    renderingDto.setJavadoc(
        configuration.shouldGenerateJavaDoc() ? builderDto.getClassJavadoc() : null);
    // one collector per compilation unit, threading every hoisting operation of this unit
    // (issue #580) - filled during assembly, its content lands on the unit at the end
    BuilderImportsCollector importsCollector = new BuilderImportsCollector();

    // all fields of the unit flow through one uniform mapping: the tracked-value backing
    // fields are derived into the builder-domain field shape first, enhancer-contributed
    // custom fields already are in it (issue #580)
    Stream.concat(
            builderDto.getAllFieldsForBuilder().stream()
                .map(BuilderToGenerationTypeMapper::toBackingField),
            builderDto.getClassFields().stream())
        .map(this::toRenderingClassField)
        .forEach(renderingDto::addField);

    builderDto.getConstructors().stream()
        .map(constructor -> toRenderingConstructor(constructor, importsCollector))
        .forEach(renderingDto::addConstructor);

    builderDto.getGenerics().forEach(renderingDto::addGenericParameter);

    // Copy imports
    builderDto.getImports().forEach(importsCollector::addCollisionAware);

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
        .forEach(pair -> renderingDto.addMethod(toMethodDto(pair.method(), importsCollector)));

    builderDto
        .getNestedTypes()
        .forEach(
            nestedType -> renderingDto.addNestedType(toDeclaration(nestedType, importsCollector)));

    target.getImports().addAll(importsCollector.getImports());

    // demanded imports lost to a simple-name collision cannot adapt like typed references do:
    // the simple name frozen in the snippet text binds the winning type - or nothing - so the
    // generated code is broken or silently wrong; surface every such drop as an error
    importsCollector
        .getCollisions()
        .forEach(
            collision ->
                errorReporter.accept(
                    String.format(
                        "Demanded import %s collides with %s and was dropped - the simple name"
                            + " in generated code binds the wrong type or fails to compile",
                        describeImport(collision.dropped()), collision.winnerQualifiedName())));
    return target;
  }

  /**
   * Maps a {@link BuilderNestedInterfaceDto} (generation DTO) to a {@link TypeDeclarationDto}
   * (rendering DTO).
   *
   * <p>All rendering-relevant fields are copied, including type name, visibility, javadoc,
   * annotations, and methods (mapped via {@link #toMethodDto}).
   *
   * @param builderNestedType the generation DTO to map
   * @return a new {@link TypeDeclarationDto} with all rendering fields copied
   */
  public TypeDeclarationDto toDeclaration(
      BuilderNestedInterfaceDto builderNestedType, BuilderImportsCollector importsCollector) {
    return InterfaceDeclarationDtoBuilder.create()
        .generics(builderNestedType.getGenericParameters())
        .name(builderNestedType.getTypeName())
        .visibility(builderNestedType.getVisibility())
        .javadoc(configuration.shouldGenerateJavaDoc() ? builderNestedType.getJavadoc() : null)
        .annotations(builderNestedType.getAnnotations())
        .methods(
            builderNestedType.getMethods().stream()
                .map(method -> toMethodDto(method, importsCollector))
                .toList())
        .build();
  }

  /**
   * Maps a {@link BuilderMethodDto} to a {@link MethodDto}, enriching the javadoc with the
   * pre-built source description if available.
   *
   * <p>All rendering-relevant fields are copied. The code block content is copied into the core
   * method (not deep-copied), since the rendering phase only reads from it.
   *
   * @param classMethod the generation DTO to map
   * @return a new {@link MethodDto} with all rendering fields copied
   */
  private MethodDto toMethodDto(
      BuilderMethodDto classMethod, BuilderImportsCollector importsCollector) {
    // Assemble the builder-domain block into the core method - the one mechanical place where
    // builder-domain blocks meet core DTOs (issue #580): the mapper converts format and arguments
    // and hoists the snippet imports onto the compilation unit collision-aware.
    return MethodDtoBuilder.create()
        .methodName(classMethod.getMethodName())
        .returnType(classMethod.getReturnType())
        .modifier(classMethod.getModifier().orElse(null))
        .isStatic(classMethod.isStatic())
        .isFinal(classMethod.isFinal())
        .javadoc(configuration.shouldGenerateJavaDoc() ? buildMethodJavadoc(classMethod) : null)
        .annotations(classMethod.getAnnotations())
        .parameters(classMethod.getParameters())
        .genericParameters(classMethod.getGenericParameters())
        .methodCodeDto(mapCode(classMethod.getCodeBlock(), importsCollector))
        .build();
  }

  private static String describeImport(ImportStatement statement) {
    if (statement instanceof RegularImport regular) {
      return regular.getType().getRawQualifiedName();
    } else if (statement instanceof StaticImport staticImport) {
      return staticImport.getType().getRawQualifiedName() + "." + staticImport.getMemberName();
    }
    return statement.toString();
  }

  /**
   * Maps a builder-domain {@link CodeBlockDto} into core method code - format and arguments - and
   * hoists the snippet imports onto the compilation unit collision-aware (issue #580): first wins,
   * a colliding later import is skipped, and typed references to it render qualified through core's
   * resolution.
   *
   * @param block the builder-domain block
   * @param importsCollector the compilation unit's collector receiving the hoisted snippet imports
   * @return the core method code carrying the converted format and arguments; an empty method code
   *     when the block is {@code null}, matching the default of methods without a body
   */
  public static MethodCodeDto mapCode(
      CodeBlockDto block, BuilderImportsCollector importsCollector) {
    MethodCodeDto result = new MethodCodeDto();
    if (block == null) {
      return result;
    }
    convertCodeBlock(block, result);
    block.getSnippetImports().forEach(importsCollector::addCollisionAware);
    return result;
  }

  /**
   * Converts format and arguments of a builder-domain {@link CodeBlockDto} into a core {@link
   * CodeTemplateDto} - the single mapping direction from the builder domain into core, kept here so
   * the loose coupling holds: the block knows nothing of core, core knows nothing of the block.
   *
   * @param block the builder-domain block
   * @param target the core method code to fill
   */
  public static void convertCodeBlock(CodeBlockDto block, CodeTemplateDto target) {
    target.setCodeFormat(block.getCodeFormat());
    for (CodeBlockArgument argument : block.getCodeArguments()) {
      if (argument instanceof CodeBlockArgument.StringArgument stringArgument) {
        target.addArgument(stringArgument.label(), stringArgument.value());
      } else if (argument instanceof CodeBlockArgument.TypeArgument typeArgument) {
        target.addArgument(typeArgument.label(), typeArgument.value());
      } else if (argument instanceof CodeBlockArgument.StaticMethodArgument staticArgument) {
        target.addArgument(
            staticArgument.label(), staticArgument.owner(), staticArgument.methodName());
      }
    }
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
  /**
   * Derives the tracked-value backing field of a builder field in the builder domain (issue #580):
   * the initializer template carries the static method reference as typed argument, which core's
   * import collection auto-recognizes, so no import handling is needed anywhere.
   *
   * @param field the builder field to derive the backing field for
   * @return the backing field in the builder domain
   */
  private static FieldDto toBackingField(BuilderFieldDto field) {
    return FieldDtoBuilder.create()
        .fieldName(field.getFieldNameInBuilder())
        .fieldType(
            new TypeNameGeneric(
                new TypeName("org.javahelpers.simple.builders.core.util", "TrackedValue"),
                field.getFieldType()))
        .visibility(AccessModifier.PRIVATE)
        .templateInitializer(
            builder ->
                builder
                    .codeFormat("$TrackedValue.unsetValue:T()")
                    .codeArgumentStaticMethod(
                        "TrackedValue.unsetValue",
                        "org.javahelpers.simple.builders.core.util.TrackedValue.unsetValue"))
        .javaDoc(field.getJavaDoc())
        .build();
  }

  /**
   * Maps a builder-domain field into a core class field for rendering, applying the rendering
   * concerns of the unit - currently the Javadoc generation gate.
   *
   * @param field the field in the builder domain
   * @return the class field ready for rendering
   */
  private ClassFieldDto toRenderingClassField(FieldDto field) {
    return ClassFieldDtoBuilder.create()
        .fieldName(field.getFieldName())
        .fieldType(field.getFieldType())
        .visibility(field.getVisibility())
        .literalInitializer(field.getInitializer())
        .annotations(field.getAnnotations())
        .javadoc(configuration.shouldGenerateJavaDoc() ? field.getJavaDoc() : null)
        .build();
  }

  /**
   * Maps the given builder-domain constructor into a core constructor - visibility, parameters,
   * annotations and javadoc - converting its builder-domain body into core method code here, where
   * the compilation unit is created (issue #580).
   *
   * @param builderConstructor the source constructor in the builder domain
   * @param importsCollector the compilation unit's collector receiving the hoisted snippet imports
   * @return the constructor ready for rendering
   */
  private ConstructorDto toRenderingConstructor(
      BuilderConstructorDto builderConstructor, BuilderImportsCollector importsCollector) {
    // mapping of the builder-domain constructor into a core constructor happens only here, where
    // the compilation unit is created (issue #580); snippet imports are hoisted collision-aware
    return ConstructorDtoBuilder.create()
        .visibility(builderConstructor.getVisibility())
        .parameters(builderConstructor.getParameters())
        .annotations(builderConstructor.getAnnotations())
        .javadoc(configuration.shouldGenerateJavaDoc() ? builderConstructor.getJavadoc() : null)
        .methodCodeDto(mapCode(builderConstructor.getCodeBlock(), importsCollector))
        .build();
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
