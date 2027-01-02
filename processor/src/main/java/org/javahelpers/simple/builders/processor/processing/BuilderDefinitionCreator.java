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

package org.javahelpers.simple.builders.processor.processing;

import static java.util.stream.Collectors.toSet;
import static org.javahelpers.codegen.analysis.JavaLangAnalyser.*;
import static org.javahelpers.codegen.analysis.JavaLangMapper.map2MethodParameter;
import static org.javahelpers.codegen.analysis.JavaLangMapper.map2TypeName;
import static org.javahelpers.simple.builders.processor.processing.AnnotationValidator.validateAnnotatedElement;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.analysis.FieldAnnotationExtractor;
import org.javahelpers.codegen.analysis.JavaLangAnalyser;
import org.javahelpers.codegen.analysis.JavaLangMapper;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.core.DeprecationInfoDto;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.util.JavaSignatures;
import org.javahelpers.simple.builders.core.annotations.BuilderProperty;
import org.javahelpers.simple.builders.core.annotations.IgnoreInBuilder;
import org.javahelpers.simple.builders.core.annotations.SimpleBuilderConstructor;
import org.javahelpers.simple.builders.processor.exceptions.BuilderException;
import org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil;
import org.javahelpers.simple.builders.processor.model.core.BuilderDefinitionDto;
import org.javahelpers.simple.builders.processor.model.core.BuilderFieldDto;
import org.javahelpers.simple.builders.processor.model.core.BuilderFieldDtoBuilder;
import org.javahelpers.simple.builders.processor.model.core.GetterInfoDtoBuilder;
import org.javahelpers.simple.builders.processor.model.method.BuilderConstructorDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDto;
import org.javahelpers.simple.builders.processor.util.BuilderSignatures;

/** Class for creating a specific BuilderDefinitionDto for an annotated DTO class. */
public class BuilderDefinitionCreator {

  /** Annotation simple names recognized as default-value annotations, regardless of package. */
  private static final Set<String> DEFAULT_ANNOTATION_NAMES = Set.of("Default", "DefaultValue");

  /** TypeName for {@link Deprecated}. */
  private static final TypeName DEPRECATED_TYPE = map2TypeName(Deprecated.class);

  private BuilderDefinitionCreator() {
    // Private constructor to prevent instantiation
  }

  /**
   * Extracts a BuilderDefinition from the annotated element.
   *
   * @param annotatedElement the annotated type element to extract the builder definition from
   * @param context the processing context for annotations processing
   * @return the builder definition
   * @throws BuilderException if validation or generation failed
   */
  public static BuilderDefinitionDto extractFromElement(
      Element annotatedElement, BuilderProcessingContext context) throws BuilderException {
    validateAnnotatedElement(annotatedElement);
    TypeElement annotatedType = (TypeElement) annotatedElement;

    context.debugStartOperation(
        "Extracting builder definition from: %s", annotatedType.getQualifiedName());

    // The generated builder is a separate top-level class; it can only reference the target
    // type itself and constructors that are accessible from the builder's package.
    if (!context.isMemberAccessibleFromBuilderPackage(annotatedType)) {
      throw new BuilderException(
          annotatedElement,
          "The type '%s' is not accessible from the package '%s' its builder is generated in. "
              + "Only types constructible through accessible Java APIs can get a builder.",
          annotatedType.getQualifiedName(),
          context.getBuilderPackageName());
    }
    BuilderDefinitionDto result = initializeBuilderDefinition(annotatedType, context);

    // Track field names to resolve conflicts during field creation
    Map<String, BuilderFieldDto> fieldNameRegistry = new HashMap<>();

    validateMethodsWithPropertyAnnotation(annotatedType, context);
    ExecutableElement constructor = findConstructorForBuilder(annotatedType, context);

    List<BuilderFieldDto> constructorFields =
        extractConstructorFields(annotatedType, constructor, result, context, fieldNameRegistry);
    result.addAllFieldsInConstructor(constructorFields);

    List<BuilderFieldDto> setterFields =
        extractSetterFields(annotatedType, result, context, fieldNameRegistry);
    result.addAllFields(setterFields);
    warnAboutUnmatchedPropertyDefinedGetters(annotatedType, result, context);

    // Apply builder enhancers (including With interface generation)
    context.initGeneratorRegistry().enhanceBuilder(result, result.getBuildingTargetTypeName());

    // Propagate @Deprecated from the DTO type to the generated builder class and its factory
    // methods. Done after enhancement so the class javadoc, create() method and constructors
    // already exist and can be annotated.
    applyDtoDeprecation(result, annotatedType, context);

    // Suppress deprecation warnings inside generated code that legitimately calls deprecated
    // DTO members (e.g. build() calls deprecated setters/constructor, from-instance constructor
    // calls deprecated getters).
    applyDeprecationSuppressions(result, annotatedType, constructor, context);

    // Finalize the definition - convert to generic class representation
    finalizeDefinition(result, context);

    context.debugEndOperation(
        "Builder definition extracted: %s", result.getBuilderTypeName().getSimpleName());

    return result;
  }

  /**
   * Finalizes the builder definition by converting builder-specific data into generic class
   * generation data.
   *
   * <p>This step:
   *
   * <ul>
   *   <li>Converts BuilderFieldDto instances to ClassFieldDto instances
   *   <li>Sets origin info (sourceFieldName, constructorField) on each BuilderMethodDto
   *   <li>Performs pre-conflict resolution at BuilderMethodDto level with origin logging
   *   <li>Maps all BuilderMethodDto to MethodDto via BuilderToGenerationTypeMapper
   *   <li>Collects all mapped methods from fields and class-level enhancer methods
   *   <li>Sets class access modifier
   * </ul>
   *
   * @param builderDto the builder definition to finalize
   * @param context the processing context
   */
  private static void finalizeDefinition(
      BuilderDefinitionDto builderDto, BuilderProcessingContext context) {
    context.debugStartOperation("Finalizing builder definition");

    // 1. Set origin info on BuilderMethodDto for javadoc enrichment
    setConstructorOriginInfo(builderDto);
    addSetterOriginInfo(builderDto);

    // 2. Builder-specific conflict resolution: resolve by priority, log with field origin
    resolveMethodConflicts(builderDto, context);

    // 3. Set class access modifier
    builderDto.setClassAccessModifier(builderDto.getConfiguration().getBuilderAccess());

    context.debugEndOperation(
        "Finalized: %d builder fields, %d builder-level methods, %d constructors",
        builderDto.getAllFieldsForBuilder().size(),
        builderDto.getMethods().size(),
        builderDto.getConstructors().size());
  }

  /**
   * Sets origin info (source field name, source description, constructor flag) on all {@link
   * BuilderMethodDto}s associated with constructor fields.
   *
   * <p>For constructor parameters, the full constructor signature is built once and shared across
   * all constructor-field methods. The origin line includes an {@code {@link}} tag with types-only
   * link target and full display label.
   *
   * @param builderDto the builder definition containing constructor fields
   */
  private static void setConstructorOriginInfo(BuilderDefinitionDto builderDto) {
    String sourceDescription = buildConstructorSourceDescription(builderDto);
    for (BuilderFieldDto field : builderDto.getConstructorFieldsForBuilder()) {
      for (BuilderMethodDto method : field.getMethods()) {
        method.setSourceFieldName(field.getOriginalFieldName());
        method.setSourceDescription(sourceDescription);
        method.setConstructorField(true);
      }
    }
  }

  /**
   * Sets origin info (source field name, source description, constructor flag) on all {@link
   * BuilderMethodDto}s associated with setter fields.
   *
   * <p>For each setter field, the signature is built per-field and the origin line includes an
   * {@code {@link}} tag with types-only link target and full display label.
   *
   * @param builderDto the builder definition containing setter fields
   */
  private static void addSetterOriginInfo(BuilderDefinitionDto builderDto) {
    String sourceClassName =
        builderDto.getBuildingTargetTypeName() != null
            ? builderDto.getBuildingTargetTypeName().getSimpleName()
            : null;
    for (BuilderFieldDto field : builderDto.getSetterFieldsForBuilder()) {
      String sourceDescription = buildSetterSourceDescription(field, sourceClassName);
      for (BuilderMethodDto method : field.getMethods()) {
        method.setSourceFieldName(field.getOriginalFieldName());
        method.setSourceDescription(sourceDescription);
        method.setConstructorField(false);
      }
    }
  }

  /**
   * Renders a type for use inside a {@code {@link}} method signature: simple name of the erasure,
   * with array dimensions. Types in origin links are the builder's own field types, which the
   * generated builder imports anyway.
   *
   * @param type the parameter type to render
   * @return link signature rendering, e.g. {@code SponsorDto[]} or {@code List}
   */
  private static String linkTypeName(TypeName type) {
    if (type instanceof TypeNameArray arrayType) {
      return linkTypeName(arrayType.getTypeOfArray()) + "[]";
    }
    return type.getRawType().getSimpleName();
  }

  /**
   * Builds the javadoc origin line for constructor-based methods.
   *
   * <p>The full constructor signature is built from all constructor fields, e.g. {@code
   * <p>Generated from parameter in constructor {@link PersonDto#PersonDto(String, int)
   * PersonDto(String name, int age)}}.
   *
   * @param builderDto the builder definition containing constructor fields and target type name
   * @return the complete origin line, or {@code null} if no constructor fields or target type
   */
  private static String buildConstructorSourceDescription(BuilderDefinitionDto builderDto) {
    if (builderDto.getConstructorFieldsForBuilder().isEmpty()
        || builderDto.getBuildingTargetTypeName() == null) {
      return null;
    }
    String className = builderDto.getBuildingTargetTypeName().getSimpleName();
    String displayParams =
        builderDto.getConstructorFieldsForBuilder().stream()
            .map(
                f ->
                    "%s %s"
                        .formatted(
                            f.getFieldType().getSimpleNameWithGenerics(), f.getOriginalFieldName()))
            .collect(Collectors.joining(", "));
    String linkParams =
        builderDto.getConstructorFieldsForBuilder().stream()
            .map(f -> linkTypeName(f.getFieldType()))
            .collect(Collectors.joining(", "));
    return "<p>Generated from parameter in constructor {@link %s#%s(%s) %s(%s)}"
        .formatted(className, className, linkParams, className, displayParams);
  }

  /**
   * Builds the javadoc origin line for setter-based methods.
   *
   * <p>The signature is built from the field's setter name and type, e.g. {@code <p>Generated from
   * setter {@link PersonDto#setAuthor(String) setAuthor(String author)}}.
   *
   * @param field the setter field to build the description for
   * @param sourceClassName the simple class name of the source DTO, or {@code null} if unknown
   * @return the complete origin line
   */
  static String buildSetterSourceDescription(BuilderFieldDto field, String sourceClassName) {
    // Only called for setter-based fields, which always have a resolved setter name.
    if (field.getSetterName().isEmpty()) {
      throw BuilderFieldDto.missingSetterName(field);
    }
    String setterName = field.getSetterName().get();
    String displaySignature =
        "%s(%s %s)"
            .formatted(
                setterName,
                field.getFieldType().getSimpleNameWithGenerics(),
                field.getOriginalFieldName());
    String linkSignature = "%s(%s)".formatted(setterName, linkTypeName(field.getFieldType()));
    if (sourceClassName != null) {
      return "<p>Generated from setter {@link %s#%s %s}"
          .formatted(sourceClassName, linkSignature, displaySignature);
    } else {
      return "<p>Generated from setter <code>%s</code>".formatted(displaySignature);
    }
  }

  /**
   * Builder-specific conflict resolution at the BuilderMethodDto level, using priority-based
   * resolution with field-origin logging.
   *
   * <p>This is the primary place for conflict resolution because only here the field-origin
   * metadata ({@code sourceFieldName}, {@code constructorField}) is available. Methods with the
   * same signature key are resolved by keeping the highest-priority one; losers are removed from
   * their field/class method lists so they are never mapped to the rendering DTO.
   *
   * <p>A generic safety net in the code generator's method-conflict resolution (see {@code
   * RoasterCodeGenerator#resolveMethodConflicts} in the codegen-roaster backend) handles any
   * remaining duplicates (e.g., from enhancer methods added after this step) by keeping the first
   * occurrence.
   *
   * @param builderDto the builder definition containing all methods
   * @param context the processing context for logging
   */
  private static void resolveMethodConflicts(
      BuilderDefinitionDto builderDto, BuilderProcessingContext context) {
    context.debugStartOperation("Resolving method conflicts");

    // Collect all BuilderMethodDto instances grouped by signature key
    Map<String, List<BuilderMethodDto>> methodsBySignature = collectMethodsBySignature(builderDto);

    // Resolve conflicts: keep highest priority, remove losers
    Set<BuilderMethodDto> methodsToRemove = new HashSet<>();
    for (Map.Entry<String, List<BuilderMethodDto>> entry : methodsBySignature.entrySet()) {
      List<BuilderMethodDto> methodsWithSameSignature = entry.getValue();
      boolean isConflicting = methodsWithSameSignature.size() > 1;
      if (isConflicting) {
        // Sort by priority (descending), then ordering, then name, etc. for deterministic winner
        methodsWithSameSignature.sort(new BuilderMethodDto.BuilderMethodComparator());
        BuilderMethodDto winner = methodsWithSameSignature.get(0);
        context.warning(
            context.getCurrentTask().element(),
            "Method conflict resolved for signature '%s': %d methods found. "
                + "Kept: priority=%d, sourceField='%s', constructorField=%b. "
                + "Dropped: %s",
            entry.getKey(),
            methodsWithSameSignature.size(),
            winner.getPriority(),
            winner.getSourceFieldName(),
            winner.isConstructorField(),
            methodsWithSameSignature.stream()
                .skip(1)
                .map(
                    m ->
                        String.format(
                            "[priority=%d, sourceField='%s', constructorField=%b]",
                            m.getPriority(), m.getSourceFieldName(), m.isConstructorField()))
                .toList());
        // Mark losers for removal
        methodsWithSameSignature.stream().skip(1).forEach(methodsToRemove::add);
      }
    }

    // Remove losing methods from their field/class method lists
    removeMethodsFromBuilder(builderDto, methodsToRemove);

    context.debugEndOperation(
        "Resolved: %d signatures, %d conflicts, %d methods removed",
        methodsBySignature.size(),
        methodsBySignature.values().stream().filter(l -> l.size() > 1).count(),
        methodsToRemove.size());
  }

  /**
   * Collects all {@link BuilderMethodDto} instances from the builder definition, grouped by their
   * signature key. This includes methods from constructor fields, setter fields, and builder-level
   * enhancer methods.
   *
   * @param builderDto the builder definition containing all methods
   * @return map from signature key to list of methods with that signature
   */
  private static Map<String, List<BuilderMethodDto>> collectMethodsBySignature(
      BuilderDefinitionDto builderDto) {
    Map<String, List<BuilderMethodDto>> methodsBySignature = new HashMap<>();
    Map<String, TypeName> typeVariableUpperBounds =
        JavaSignatures.typeVariableUpperBounds(builderDto.getGenerics());

    for (BuilderFieldDto field : builderDto.getConstructorFieldsForBuilder()) {
      for (BuilderMethodDto method : field.getMethods()) {
        methodsBySignature
            .computeIfAbsent(
                BuilderSignatures.methodSignature(method, typeVariableUpperBounds),
                k -> new ArrayList<>())
            .add(method);
      }
    }
    for (BuilderFieldDto field : builderDto.getSetterFieldsForBuilder()) {
      for (BuilderMethodDto method : field.getMethods()) {
        methodsBySignature
            .computeIfAbsent(
                BuilderSignatures.methodSignature(method, typeVariableUpperBounds),
                k -> new ArrayList<>())
            .add(method);
      }
    }
    for (BuilderMethodDto classMethod : builderDto.getMethods()) {
      methodsBySignature
          .computeIfAbsent(
              BuilderSignatures.methodSignature(classMethod, typeVariableUpperBounds),
              k -> new ArrayList<>())
          .add(classMethod);
    }

    return methodsBySignature;
  }

  /**
   * Removes the given methods from all field method lists and builder-level methods in the builder
   * definition.
   *
   * @param builderDto the builder definition containing all methods
   * @param methodsToRemove the set of methods to remove
   */
  private static void removeMethodsFromBuilder(
      BuilderDefinitionDto builderDto, Set<BuilderMethodDto> methodsToRemove) {
    for (BuilderFieldDto field : builderDto.getConstructorFieldsForBuilder()) {
      field.removeMethods(methodsToRemove);
    }
    for (BuilderFieldDto field : builderDto.getSetterFieldsForBuilder()) {
      field.removeMethods(methodsToRemove);
    }
    builderDto.removeMethods(methodsToRemove);
  }

  /**
   * Fully qualified names of annotations the builder domain does not copy onto generated code:
   *
   * <ul>
   *   <li>{@code @Deprecated} on parameters — deprecation is propagated to the generated method
   *       itself via {@code DeprecationInfoDto}, not to the generated method's parameter (which is
   *       a new declaration, not the original deprecated source parameter)
   *   <li>{@code @Valid} cascading validation — only meaningful on fields or method return types,
   *       not on generated method parameters where individual values are set
   *   <li>{@code @Generated} markers — the generated code is annotated by the generator itself, not
   *       by copying markers from the source
   *   <li>{@code @SuppressWarnings} — compiler-only, not relevant on generated parameters
   * </ul>
   */
  private static final java.util.Set<String> SKIPPED_COPIED_ANNOTATIONS =
      java.util.Set.of(
          "java.lang.Deprecated",
          "jakarta.validation.Valid",
          "javax.validation.Valid",
          "javax.annotation.Generated",
          "javax.annotation.processing.Generated",
          "java.lang.SuppressWarnings");

  /**
   * Whether an annotation must not be copied onto generated code: either a simple-builders
   * framework annotation (e.g. {@code @Default}, {@code @IgnoreForBuilderGeneration}) — those
   * configure generation — or one of {@link #SKIPPED_COPIED_ANNOTATIONS}.
   *
   * @param annotation the annotation DTO
   * @return {@code true} if the annotation is skipped for the generated code
   */
  private static boolean isSkippedCopiedAnnotation(AnnotationDto annotation) {
    if (annotation.getAnnotationType() == null) {
      return false;
    }
    String qualifiedName = annotation.getAnnotationType().getFullQualifiedName();
    return qualifiedName.startsWith("org.javahelpers.simple.builders.")
        || SKIPPED_COPIED_ANNOTATIONS.contains(qualifiedName);
  }

  /** Initializes the builder definition with package, class name, and generics. */
  private static BuilderDefinitionDto initializeBuilderDefinition(
      TypeElement annotatedType, BuilderProcessingContext context) {
    BuilderDefinitionDto result = new BuilderDefinitionDto();
    String packageName = context.getPackageName(annotatedType);
    String builderPackageName = context.getBuilderPackageName();
    String simpleClassName = annotatedType.getSimpleName().toString();
    String builderSuffix = context.getConfiguration().getBuilderSuffix();
    result.setBuilderTypeName(new TypeName(builderPackageName, simpleClassName + builderSuffix));
    result.setBuildingTargetTypeName(new TypeName(packageName, simpleClassName));
    result.setConfiguration(context.getConfiguration());

    context.debug(
        "Builder will be generated as: %s.%s", builderPackageName, simpleClassName + builderSuffix);

    // Extract generics from the annotated type via mapper (stream-based)
    JavaLangMapper.map2GenericParameterDtos(annotatedType, context).forEach(result::addGeneric);

    return result;
  }

  /**
   * Extracts fields from the constructor parameters.
   *
   * @param annotatedType the type being processed
   * @param constructor the constructor selected for builder initialization
   * @param builderDef the builder definition being constructed
   * @param context processing context
   * @param fieldNameRegistry registry to track field names and resolve conflicts
   * @return list of fields extracted from constructor parameters
   */
  private static List<BuilderFieldDto> extractConstructorFields(
      TypeElement annotatedType,
      ExecutableElement constructor,
      BuilderDefinitionDto builderDef,
      BuilderProcessingContext context,
      Map<String, BuilderFieldDto> fieldNameRegistry) {
    List<BuilderFieldDto> constructorFields = new LinkedList<>();
    List<? extends VariableElement> constructorParameters = constructor.getParameters();
    if (!constructorParameters.isEmpty()) {
      context.debugStartOperation(
          "Analyzing constructor with %d parameter(s)", constructorParameters.size());

      TypeName builderType =
          MethodGeneratorUtil.createGenericTypeName(
              builderDef.getBuilderTypeName(), builderDef.getGenerics());

      for (VariableElement param : constructorParameters) {
        context.debugStartOperation("Analyzing parameter: %s", param.getSimpleName());
        Optional<BuilderFieldDto> fieldFromCtor =
            createFieldFromConstructor(
                annotatedType, param, builderType, context, fieldNameRegistry);
        if (fieldFromCtor.isPresent()) {
          BuilderFieldDto field = fieldFromCtor.get();
          logFieldAddition(field, context);
          constructorFields.add(field);
        }
      }

      context.debugEndOperation();
    }
    return constructorFields;
  }

  /**
   * Extracts fields from setter methods, avoiding duplicates from constructor fields.
   *
   * @param result the builder definition containing constructor fields to check for duplicates
   * @return list of fields extracted from setter methods
   */
  private static List<BuilderFieldDto> extractSetterFields(
      TypeElement annotatedType,
      BuilderDefinitionDto result,
      BuilderProcessingContext context,
      Map<String, BuilderFieldDto> fieldNameRegistry) {
    context.debugStartOperation("Analysing setters for finding fields");
    List<BuilderFieldDto> setterFields = new LinkedList<>();

    // Build a set of constructor field names to avoid duplicates from setters
    Set<String> ctorFieldNames =
        result.getConstructorFieldsForBuilder().stream()
            .map(BuilderFieldDto::getFieldNameInBuilder)
            .collect(toSet());

    List<ExecutableElement> methods = new ArrayList<>(findSetterMethods(annotatedType, context));
    findSettersMappedByAnnotation(annotatedType, context).stream()
        .filter(method -> !methods.contains(method))
        .forEach(methods::add);
    int processedCount = 0;
    int addedCount = 0;
    int skippedCount = 0;

    TypeName builderType =
        MethodGeneratorUtil.createGenericTypeName(
            result.getBuilderTypeName(), result.getGenerics());

    List<ExecutableElement> relevantMethods = new ArrayList<>();
    for (ExecutableElement mth : methods) {
      context.debugStartOperation("Analyzing method: %s", mth.toString());
      // relevance is evaluated once per method and reused for extraction and validation;
      // the check itself logs the skip reason for irrelevant setters
      if (!isMethodRelevantForBuilder(mth, context)) {
        skippedCount++;
      } else {
        relevantMethods.add(mth);
        Optional<BuilderFieldDto> maybeField =
            extractFieldFromRelevantSetter(
                mth, annotatedType, builderType, context, fieldNameRegistry, ctorFieldNames);
        if (maybeField.isPresent()) {
          processedCount++;
          BuilderFieldDto field = maybeField.get();
          addedCount++;
          logFieldAddition(field, context);
          setterFields.add(field);
        } else {
          skippedCount++;
        }
      }
    }
    validateUniqueSetterForField(relevantMethods, context);

    if (addedCount != 0 || skippedCount != 0) {
      context.debugEndOperation(
          "Processed %d possible setters: added %d fields, skipped %d",
          processedCount, addedCount, skippedCount);
    } else {
      context.debugEndOperation("No setters found");
    }

    return setterFields;
  }

  /**
   * Extracts the builder field of one relevant setter, or empty when the setter is already handled
   * by a constructor property. Callers must only pass relevant setters.
   */
  private static Optional<BuilderFieldDto> extractFieldFromRelevantSetter(
      ExecutableElement mth,
      TypeElement annotatedType,
      TypeName builderType,
      BuilderProcessingContext context,
      Map<String, BuilderFieldDto> fieldNameRegistry,
      Set<String> ctorFieldNames) {
    // Extract the original field name from the setter method (before any renaming)
    Optional<String> annotatedName = propertyNameByAnnotation(mth);
    String originalFieldName = annotatedName.orElseGet(() -> propertyNameFromAccessor(mth));

    // Skip if constructor already handles this field
    if (ctorFieldNames.contains(originalFieldName)) {
      if (annotatedName.isPresent()) {
        context.warning(
            mth,
            "Setter is mapped to constructor property '%s'; the constructor parameter wins. "
                + "Constructor selection can be modified with @SimpleBuilderConstructor or "
                + "@IgnoreInBuilder",
            originalFieldName);
      } else {
        context.debug(
            "Skipping setter field '%s' - already handled by constructor", originalFieldName);
      }
      return Optional.empty();
    }
    return createFieldFromSetter(
        mth, annotatedType, builderType, context, fieldNameRegistry, ctorFieldNames);
  }

  /** Logs the addition of a field with its type information. */
  private static void logFieldAddition(BuilderFieldDto field, BuilderProcessingContext context) {
    String fieldTypeName = field.getFieldType().getRawQualifiedName();
    context.debugEndOperation(
        "Adding field: %s (type: %s)", field.getFieldNameInBuilder(), fieldTypeName);
  }

  private static boolean isMethodRelevantForBuilder(
      ExecutableElement mth, BuilderProcessingContext context) {
    if (!hasNoThrowablesDeclared(mth)) {
      context.debug("Skipping: declares throwables");
      return false;
    }
    if (!hasNoReturnValue(mth)) {
      context.debug("Skipping: has return value");
      return false;
    }
    if (!shouldMethodBeIncludedInBuilder(mth)) {
      context.debug("Skipping: has @IgnoreInBuilder annotation");
      return false;
    }
    if (!isNotPrivate(mth)) {
      context.debug("Skipping: is private");
      return false;
    }
    if (!isNotStatic(mth)) {
      context.debug("Skipping: is static");
      return false;
    }
    if (!context.isMemberAccessibleFromBuilderPackage(mth)) {
      context.debug("Skipping: not accessible from the generated builder's package");
      return false;
    }
    return true;
  }

  private static boolean shouldMethodBeIncludedInBuilder(ExecutableElement method) {
    return hasNotAnnotation(IgnoreInBuilder.class, method);
  }

  private static Optional<String> resolveBuilderPropertyName(
      ExecutableElement setter, TypeElement dtoType, BuilderProcessingContext context) {
    String propertyName = propertyNameFromAccessor(setter);
    if (SourceVersion.isName(propertyName)) {
      return Optional.of(propertyName);
    }
    return JavaLangAnalyser.findGettersForField(
            dtoType, propertyName, setter.getParameters().get(0).asType(), context)
        .stream()
        .filter(BuilderDefinitionCreator::shouldMethodBeIncludedInBuilder)
        .map(JavaLangAnalyser::propertyNameFromAccessor)
        .filter(SourceVersion::isName)
        .findFirst();
  }

  private static Optional<ExecutableElement> findBuilderSetterForProperty(
      TypeElement dtoType,
      String fieldName,
      TypeMirror fieldType,
      BuilderProcessingContext context) {
    if (dtoType == null) {
      return Optional.empty();
    }
    Optional<ExecutableElement> conventional =
        JavaLangAnalyser.findSetterForField(dtoType, fieldName, context)
            .filter(method -> isMethodRelevantForBuilder(method, context))
            .filter(method -> isPropertyNameDefinedByAnnotation(method, fieldName))
            .filter(
                method -> context.isSameType(method.getParameters().get(0).asType(), fieldType));
    if (conventional.isPresent()) {
      return conventional;
    }
    return JavaLangAnalyser.findSetterMethods(dtoType, context).stream()
        .filter(method -> isMethodRelevantForBuilder(method, context))
        .filter(method -> isPropertyNameDefinedByAnnotation(method, fieldName))
        .filter(method -> context.isSameType(method.getParameters().get(0).asType(), fieldType))
        .filter(
            method ->
                resolveBuilderPropertyName(method, dtoType, context)
                    .map(fieldName::equals)
                    .orElse(false))
        .findFirst();
  }

  private static boolean isPropertyNameDefinedByAnnotation(
      ExecutableElement method, String fieldName) {
    return propertyNameByAnnotation(method).map(fieldName::equals).orElse(true);
  }

  private static Optional<BuilderFieldDto> createFieldFromSetter(
      ExecutableElement mth,
      TypeElement annotatedType,
      TypeName builderType,
      BuilderProcessingContext context,
      Map<String, BuilderFieldDto> fieldNameRegistry,
      Set<String> ctorFieldNames) {
    String methodName = mth.getSimpleName().toString();
    String fieldName = propertyNameByMethod(mth);

    List<? extends VariableElement> parameters = mth.getParameters();
    if (parameters.size() != 1) {
      // Should never happen, just to be sure here
      context.warning(mth, "Unexpected state of method.");
      return Optional.empty();
    }

    // Finding generics declared on the setter itself (field-specific), e.g., <T extends
    // Serializable>
    // If there are field-specific generics, no field in builder could be generated for it, so it
    // needs to be ignored
    if (JavaLangAnalyser.hasGenericTypes(mth)) {
      context.warning(
          mth.getEnclosingElement(),
          "Field '%s' has field-specific generics, so it will be ignored",
          fieldName);
      return Optional.empty();
    }

    VariableElement fieldParameter = parameters.get(0);
    // inherited generic setters must have their parameter type resolved in the receiver's
    // declared-type context, otherwise the type variable leaks uncompilable into the builder;
    // getters are likewise searched on the annotated type, not the declaring base
    TypeElement dtoTypeElement = annotatedType;
    TypeName dtoType = JavaLangMapper.map2TypeName(dtoTypeElement, context);
    TypeMirror parameterType = fieldParameter.asType();
    if (annotatedType != null && annotatedType.asType() instanceof DeclaredType receiver) {
      parameterType = context.memberParameterType(receiver, mth, 0);
    }

    // Extract only the @param Javadoc for the single setter parameter (if present)
    String fullJavaDoc = context.getDocComment(mth);
    String javaDocDescription = JavaLangAnalyser.extractParamJavaDoc(fullJavaDoc, fieldParameter);

    if (!SourceVersion.isName(fieldName)) {
      Optional<String> resolvedFieldName = resolveBuilderPropertyName(mth, dtoTypeElement, context);
      if (resolvedFieldName.isEmpty()) {
        context.reportBasedOnStrictMode(
            mth,
            "Setter '%s' derives property name '%s', which is not a legal Java identifier. "
                + "No getter yielding a legal name was found, so this property is skipped. "
                + "Rename the setter, add a getter, or use @IgnoreInBuilder to silence "
                + "this message.",
            methodName,
            fieldName);
        return Optional.empty();
      }
      context.debug(
          "Setter '%s' derives property name '%s', which is not a legal Java identifier - "
              + "using getter-derived name '%s' for builder members",
          methodName, fieldName, resolvedFieldName.get());
      fieldName = resolvedFieldName.get();

      // The getter-derived name may resolve to a property already handled by a constructor
      // parameter (e.g. ctor arg "isStatic" matched by setter "setStatic") — skip the duplicate.
      if (ctorFieldNames.contains(fieldName)) {
        context.debug("Skipping setter field '%s' - already handled by constructor", fieldName);
        return Optional.empty();
      }
    }

    // Check for field name conflicts and rename if necessary
    String finalFieldName =
        resolveFieldNameConflict(fieldName, fieldParameter, fieldNameRegistry, context);

    // Pass both original field name (for methods) and final field name (for builder field)
    FieldDefinition fieldDefinition =
        new FieldDefinition(
            fieldName, finalFieldName, javaDocDescription, fieldParameter, parameterType);
    Optional<BuilderFieldDto> result =
        createFieldDto(fieldDefinition, dtoType, builderType, context);

    if (result.isEmpty()) {
      return result;
    }

    BuilderFieldDto field = result.get();
    // Setter-based fields retain the discovering setter's name without another lookup.
    field.setSetterName(mth.getSimpleName().toString());

    // If no default was found on the setter parameter, check the field element itself
    // (annotations like @Default may be placed on the field rather than the setter param)
    if (field.getDefaultValue().isEmpty()) {
      tryApplyDefaultFromField(field, dtoTypeElement, fieldName);
    }

    fieldNameRegistry.put(finalFieldName, field);

    return result;
  }

  /**
   * Creates a BuilderFieldDto from a constructor parameter, including a simple builder setter to
   * supply the constructor argument.
   */
  private static Optional<BuilderFieldDto> createFieldFromConstructor(
      TypeElement annotatedType,
      VariableElement param,
      TypeName builderType,
      BuilderProcessingContext context,
      Map<String, BuilderFieldDto> fieldNameRegistry) {
    String fieldName =
        propertyNameByAnnotation(param).orElseGet(() -> param.getSimpleName().toString());
    // Extract javadoc from constructor parameter (if present)
    String javaDocDescription =
        JavaLangAnalyser.extractParamJavaDoc(context.getDocComment(annotatedType), param);

    // Convert TypeElement to TypeName once
    TypeName dtoType = JavaLangMapper.map2TypeName(annotatedType, context);

    // Check for field name conflicts and rename if necessary
    String finalFieldName = resolveFieldNameConflict(fieldName, param, fieldNameRegistry, context);

    // Pass both original field name (for methods) and final field name (for builder field)
    // constructor parameters are never inherited - their declared type is already correct
    FieldDefinition fieldDefinition =
        new FieldDefinition(fieldName, finalFieldName, javaDocDescription, param, param.asType());
    Optional<BuilderFieldDto> result =
        createFieldDto(fieldDefinition, dtoType, builderType, context);

    if (result.isPresent()) {
      BuilderFieldDto field = result.get();
      // Constructor parameters need a property-aware lookup: the setter name may deviate
      // from JavaBeans conventions (e.g. "setStatic" for property "isStatic"). When no setter
      // exists, no setter name is stored — the field is populated via constructor.
      findBuilderSetterForProperty(
              context.getTypeElement(dtoType), fieldName, param.asType(), context)
          .map(ExecutableElement::getSimpleName)
          .map(Object::toString)
          .ifPresent(field::setSetterName);
      fieldNameRegistry.put(finalFieldName, field);
    }

    return result;
  }

  /**
   * Resolves field name conflicts by checking the registry and renaming if necessary. If a field
   * with the same name already exists but has a different type, the new field is renamed by
   * appending the simple type name.
   *
   * @param fieldName the proposed field name
   * @param param the parameter element (to get type information)
   * @param fieldNameRegistry the registry tracking existing field names
   * @param context the processing context for logging warnings
   * @return the final field name (either original or renamed)
   */
  private static String resolveFieldNameConflict(
      String fieldName,
      VariableElement param,
      Map<String, BuilderFieldDto> fieldNameRegistry,
      BuilderProcessingContext context) {

    BuilderFieldDto existing = fieldNameRegistry.get(fieldName);
    if (existing == null) {
      // No conflict
      return fieldName;
    }

    // Conflict detected: rename the new field by appending the simple type name
    MethodParameterDto paramDto = map2MethodParameter(param, context);
    if (paramDto == null) {
      // If we can't determine the type, just return the original name
      return fieldName;
    }

    TypeName newType = paramDto.getParameterType();
    String existingTypeName = existing.getFieldType().getSimpleName();
    String newTypeName = newType.getSimpleName();
    String renamedFieldName = fieldName + newTypeName;
    int suffix = 2;
    while (fieldNameRegistry.containsKey(renamedFieldName)) {
      renamedFieldName = fieldName + newTypeName + suffix++;
    }

    context.warning(
        param,
        """
        Builder field conflict: field '%s' (type %s) renamed to '%s' in builder to avoid conflict with existing field (type %s). \
        The reason could be having helperfunctions in the DTO or a mistake in the DTO (e.g., two setters with the same name but different field types). \
        Please check it and if the DTO is correct, you can get rid of this warning by setting the IgnoreInBuilder annotation on one of the setters for this field.\
        """,
        fieldName,
        newTypeName,
        renamedFieldName,
        existingTypeName);

    return renamedFieldName;
  }

  /**
   * Finds setter-shaped methods (one parameter, void return) explicitly mapped to a builder
   * property via {@link BuilderProperty}, including inherited ones. Conventional setters are
   * detected separately by name, so explicitly mapped setters must be collected by annotation.
   */
  private static List<ExecutableElement> findSettersMappedByAnnotation(
      TypeElement annotatedType, BuilderProcessingContext context) {
    return ElementFilter.methodsIn(context.getAllMembers(annotatedType)).stream()
        .filter(method -> propertyNameByAnnotation(method).isPresent())
        .filter(method -> method.getParameters().size() == 1)
        .filter(method -> method.getReturnType().getKind() == javax.lang.model.type.TypeKind.VOID)
        .toList();
  }

  /**
   * Finds getter-shaped methods (no parameters, non-void return) explicitly mapped to a builder
   * property via {@link BuilderProperty}, including inherited ones. Conventional getters are
   * detected separately by name, so explicitly mapped getters must be collected by annotation.
   */
  private static List<ExecutableElement> findGettersMappedByAnnotation(
      TypeElement annotatedType, BuilderProcessingContext context) {
    return ElementFilter.methodsIn(context.getAllMembers(annotatedType)).stream()
        .filter(method -> propertyNameByAnnotation(method).isPresent())
        .filter(method -> method.getParameters().isEmpty())
        .filter(method -> method.getReturnType().getKind() != javax.lang.model.type.TypeKind.VOID)
        .toList();
  }

  private static void validateMethodsWithPropertyAnnotation(
      TypeElement annotatedType, BuilderProcessingContext context) {
    for (ExecutableElement method : ElementFilter.methodsIn(context.getAllMembers(annotatedType))) {
      if (propertyNameByAnnotation(method).isEmpty()) {
        continue;
      }
      boolean couldBeSetter =
          method.getParameters().size() == 1
              && method.getReturnType().getKind() == javax.lang.model.type.TypeKind.VOID;
      boolean couldBeGetter =
          method.getParameters().isEmpty()
              && method.getReturnType().getKind() != javax.lang.model.type.TypeKind.VOID;
      // a misshaped mapping is a user error in the annotated DTO (e.g. two parameters or a
      // void parameterless method), so it is reported as an error, not silently ignored
      if (!couldBeSetter && !couldBeGetter) {
        context.error(
            method,
            "@BuilderProperty methods must be one-argument void setters or parameterless getters");
      }
    }
  }

  /**
   * Returns the property name explicitly defined by {@link BuilderProperty} on the element, or
   * empty when the annotation is absent or carries a blank value (blank falls back to automatic
   * name detection).
   *
   * @param element element to inspect
   * @return property name defined by annotation
   */
  public static Optional<String> propertyNameByAnnotation(Element element) {
    return Optional.ofNullable(element.getAnnotation(BuilderProperty.class))
        .map(BuilderProperty::value)
        .filter(StringUtils::isNotBlank);
  }

  /**
   * Returns the effective property name of an accessor method: the name defined by {@link
   * BuilderProperty} when present, otherwise the name derived from the method name by JavaBeans
   * conventions.
   *
   * @param method accessor method to inspect
   * @return effective property name
   */
  private static String propertyNameByMethod(ExecutableElement method) {
    return propertyNameByAnnotation(method)
        .orElseGet(() -> JavaLangAnalyser.propertyNameFromAccessor(method));
  }

  private static void validateUniqueSetterForField(
      List<ExecutableElement> methods, BuilderProcessingContext context) {
    Map<String, List<ExecutableElement>> byProperty = new HashMap<>();
    for (ExecutableElement method : methods) {
      // the effective property name decides collisions: an explicitly mapped setter competes
      // with conventional setters deriving the same name, not only with other explicit mappings
      String effectiveName = propertyNameByMethod(method);
      byProperty.computeIfAbsent(effectiveName, key -> new ArrayList<>()).add(method);
    }
    byProperty.forEach(
        (name, matches) -> {
          // pure overloads of conventional setters are handled by field-conflict renaming; once
          // a property is explicitly mapped, competing write access is a user error
          boolean explicitlyMapped =
              matches.stream().anyMatch(method -> propertyNameByAnnotation(method).isPresent());
          if (matches.size() > 1 && explicitlyMapped) {
            context.error(
                matches.get(1), "Multiple setters are mapped to builder property '%s'", name);
          }
        });
  }

  /**
   * Warns about getters annotated with {@link BuilderProperty} whose defined property name does not
   * match any writable builder property. The annotation intent would otherwise be silently ignored:
   * the builder is still correct, just not what the user expressed.
   */
  private static void warnAboutUnmatchedPropertyDefinedGetters(
      TypeElement annotatedType, BuilderDefinitionDto result, BuilderProcessingContext context) {
    Set<String> writableProperties = new HashSet<>();
    for (BuilderFieldDto field : result.getAllFieldsForBuilder()) {
      writableProperties.add(field.getOriginalFieldName());
      writableProperties.add(field.getFieldNameInBuilder());
    }
    for (ExecutableElement method : findGettersMappedByAnnotation(annotatedType, context)) {
      String propertyName = propertyNameByAnnotation(method).orElseThrow();
      if (!writableProperties.contains(propertyName)) {
        context.warning(
            method,
            "Getter is mapped to builder property '%s', but no writable property with that name exists",
            propertyName);
      }
    }
  }

  private static Optional<ExecutableElement> findGetterByPropertyAnnotation(
      TypeElement dtoType,
      String fieldName,
      String fieldNameInBuilder,
      TypeMirror fieldType,
      BuilderProcessingContext context) {
    if (dtoType == null) {
      return Optional.empty();
    }
    List<ExecutableElement> matches =
        findGettersMappedByAnnotation(dtoType, context).stream()
            .filter(
                method ->
                    propertyNameByAnnotation(method)
                        .filter(name -> name.equals(fieldName) || name.equals(fieldNameInBuilder))
                        .isPresent())
            .toList();
    if (matches.size() > 1) {
      context.error(
          matches.get(1), "Multiple getters are mapped to builder property '%s'", fieldName);
      return Optional.empty();
    }
    if (matches.isEmpty()) {
      return Optional.empty();
    }
    ExecutableElement mth = matches.get(0);
    if (!isCompatibleGetterType(mth.getReturnType(), fieldType, context)) {
      context.error(
          mth,
          "Getter mapped to builder property '%s' returns %s, expected %s or Optional<%s>",
          fieldName,
          mth.getReturnType(),
          fieldType,
          fieldType);
      return Optional.empty();
    } else if (!context.isAccessibleFromGeneratedPackage(mth)) {
      context.error(
          mth,
          "Getter mapped to builder property '%s' is not accessible from the builder package",
          fieldName);
      return Optional.empty();
    }
    return Optional.of(mth);
  }

  private static Optional<ExecutableElement> findCompatibleGetter(
      TypeElement dtoType,
      String fieldName,
      TypeMirror fieldType,
      BuilderProcessingContext context) {
    return JavaLangAnalyser.findGettersForField(dtoType, fieldName, fieldType, context).stream()
        .filter(candidate -> propertyNameByAnnotation(candidate).isEmpty())
        .findFirst();
  }

  /**
   * The inputs describing the property source element a builder field is created from. Bundled
   * because constructor parameters and setter parameters funnel through the same creation pipeline
   * while differing only in where the parameter type comes from: declared for constructors (never
   * inherited), receiver-substituted for setters (inherited generic setters resolve the type
   * variable in the annotated type's context).
   */
  private record FieldDefinition(
      String fieldName,
      String fieldNameInBuilder,
      String javaDocDescription,
      VariableElement param,
      TypeMirror parameterType) {}

  /**
   * Common method to create a BuilderFieldDto with all builder methods (setter, supplier, consumer,
   * helpers).
   *
   * <p>This method handles the complete creation of a BuilderFieldDto including:
   *
   * <ul>
   *   <li>Parameter type mapping and validation
   *   <li>Field name resolution and conflict handling
   *   <li>Non-null constraint detection
   *   <li>Method generation via MethodGeneratorRegistry
   * </ul>
   *
   * @param fieldDefinition the property source element inputs - names, javadoc, parameter and its
   *     type
   * @param dtoType the DTO type containing this field
   * @param builderType the builder type (may include generic type parameters)
   * @param context processing context
   * @return Optional containing the BuilderFieldDto, or empty if field cannot be created
   */
  private static Optional<BuilderFieldDto> createFieldDto(
      FieldDefinition fieldDefinition,
      TypeName dtoType,
      TypeName builderType,
      BuilderProcessingContext context) {
    String fieldName = fieldDefinition.fieldName();
    String fieldNameInBuilder = fieldDefinition.fieldNameInBuilder();
    String javaDocDescription = fieldDefinition.javaDocDescription();
    VariableElement param = fieldDefinition.param();
    TypeMirror parameterType = fieldDefinition.parameterType();
    MethodParameterDto paramDto = map2MethodParameter(param, parameterType, context);
    if (paramDto == null || dtoType == null) {
      return Optional.empty();
    }

    TypeName fieldType = paramDto.getParameterType();
    TypeMirror fieldTypeMirror = parameterType;

    // Framework annotations configure generation and are not copied onto generated code.
    fieldType.getAnnotations().removeIf(BuilderDefinitionCreator::isSkippedCopiedAnnotation);

    // Extract annotations from the field parameter and exclude the framework's own
    // annotations — they configure generation and are not copied onto generated code.
    List<AnnotationDto> annotations = FieldAnnotationExtractor.extractAnnotations(param, context);
    annotations.removeIf(BuilderDefinitionCreator::isSkippedCopiedAnnotation);

    // Annotations could be assigned to Type or Parameter.
    // To avoid duplication in generated code, we need to remove the duplications here.
    annotations.removeAll(fieldType.getAnnotations());

    BuilderFieldDto field =
        BuilderFieldDtoBuilder.create()
            .fieldNameInBuilder(fieldNameInBuilder)
            .originalFieldName(fieldName)
            .fieldType(fieldType)
            .originalJavaDocDescription(StringUtils.trimToNull(javaDocDescription))
            .parameterAnnotations(annotations)
            .build();

    // Create javadoc for the tracked value field in the builder (description derives from the
    // just-built field, so it is applied after build)
    field.setJavaDoc(
        JavadocDtoBuilder.create()
            .description(
                "Tracked value for <code>%s</code>: %s.",
                fieldNameInBuilder, field.getJavaDocDescriptionOrFieldName())
            .build());

    // Find matching getter on the DTO type using the builder field name
    TypeElement dtoTypeElement = context.getTypeElement(dtoType);

    Optional<ExecutableElement> getter =
        findGetterByPropertyAnnotation(
                dtoTypeElement, fieldName, fieldNameInBuilder, fieldTypeMirror, context)
            .or(
                () ->
                    findCompatibleGetter(
                        dtoTypeElement, fieldNameInBuilder, fieldTypeMirror, context))
            .filter(BuilderDefinitionCreator::shouldMethodBeIncludedInBuilder);
    getter.ifPresent(
        g ->
            field.setGetterInfo(
                GetterInfoDtoBuilder.create()
                    .getterName(g.getSimpleName().toString())
                    .deprecated(g.getAnnotation(Deprecated.class) != null)
                    .optional(
                        JavaLangAnalyser.isOptionalOf(
                            JavaLangAnalyser.resolveReturnType(dtoTypeElement, g, context),
                            fieldTypeMirror,
                            context))
                    .build()));
    // Check if field has non-null constraint (annotation or primitive type)
    if (FieldAnnotationExtractor.hasNonNullConstraint(param)
        || fieldTypeMirror.getKind().isPrimitive()) {
      field.setNonNullable(true);
    }

    // Extract default value from @Default or @DefaultValue annotation (if present)
    FieldAnnotationExtractor.extractAnnotationValue(param, DEFAULT_ANNOTATION_NAMES)
        .ifPresent(
            rawDefault ->
                field.setDefaultValue(
                    FieldAnnotationExtractor.formatDefaultExpression(rawDefault, fieldType)));

    // Detect @Deprecated on relevant property elements (constructor parameter, record
    // component, setter method, or the field type itself) and propagate it to all generated
    // builder methods for this field.
    detectAndApplyFieldDeprecation(field, param, fieldTypeMirror, dtoTypeElement, context);

    // Builder and constructor information is now set when TypeName is created in JavaLangMapper

    // Use GeneratorRegistry to generate all methods for this field
    List<BuilderMethodDto> generatedMethods =
        context.initGeneratorRegistry().generateAllMethods(field, dtoType, builderType);
    generatedMethods.forEach(field::addMethod);

    // Apply @Deprecated annotation and @deprecated javadoc to every generated builder method for
    // this field (basic setter, supplier, consumer, collection helpers, varargs, with…).
    if (field.isDeprecated()) {
      generatedMethods.forEach(
          method -> applyDeprecationToMethod(method, field.getDeprecationInfo()));
    }

    return Optional.of(field);
  }

  /**
   * Detects {@code @Deprecated} on relevant property elements (constructor parameter, record
   * component, setter method, field type) and records the result as a {@link DeprecationInfoDto} on
   * the {@link BuilderFieldDto}.
   *
   * <p>The first element that carries {@code @Deprecated} (in the order: parameter, record
   * component, setter, field type) provides the annotation DTO (preserving {@code since} and {@code
   * forRemoval} attributes). The {@code @deprecated} javadoc text is extracted from the enclosing
   * executable (setter method or constructor) of the parameter, falling back to the record
   * component or the field type's Javadoc.
   *
   * <p>Note: getter methods and backing fields are intentionally <em>not</em> propagation sources.
   * A deprecated getter means "don't call this accessor directly anymore", but the builder does not
   * expose a get-API — only the from-instance constructor calls the getter internally, which is
   * covered by the class-level {@code @SuppressWarnings}. The backing field is not checked because
   * it is uncommon to deprecate a field without also deprecating the setter or constructor
   * parameter. The setter, however, IS a propagation source because the builder's fluent methods
   * replace the setter as the write API for the property. The field type is also a propagation
   * source because the builder method exposes the deprecated type in its parameter — consumers
   * calling the method would get deprecation warnings.
   *
   * @param field the field DTO to update
   * @param param the constructor or setter parameter element
   * @param fieldTypeMirror the type mirror of the field/parameter type
   * @param dtoTypeElement the DTO type element
   * @param context processing context
   */
  private static void detectAndApplyFieldDeprecation(
      BuilderFieldDto field,
      VariableElement param,
      TypeMirror fieldTypeMirror,
      TypeElement dtoTypeElement,
      BuilderProcessingContext context) {
    if (dtoTypeElement == null) {
      return;
    }
    String fieldName = field.getOriginalFieldName();

    Optional<? extends Element> recordComponent =
        JavaLangAnalyser.findRecordComponent(dtoTypeElement, fieldName);
    // Property-aware lookup also covers setters whose name deviates from the JavaBeans
    // convention (e.g. "setStatic" for property "isStatic"). For setter-based fields it always
    // finds the discovering setter itself, so no enclosing-element fallback is needed.
    Optional<ExecutableElement> setter =
        findBuilderSetterForProperty(dtoTypeElement, fieldName, param.asType(), context);

    // Search the relevant elements in priority order for the @Deprecated annotation to propagate.
    // Note: the backing field is intentionally NOT checked — it is uncommon to deprecate a
    // field without also deprecating the setter or constructor parameter, and checking the
    // field adds complexity without practical value.
    record DeprecationMatch(Element source, AnnotationDto annotation) {}

    Optional<DeprecationMatch> match =
        presentElements(
                Optional.of(param),
                recordComponent,
                setter,
                resolveFieldTypeElement(fieldTypeMirror))
            .map(
                element ->
                    FieldAnnotationExtractor.extractDeprecatedAnnotation(element, context)
                        .map(annot -> new DeprecationMatch(element, annot)))
            .flatMap(Optional::stream)
            .findFirst();

    if (match.isEmpty()) {
      return;
    }
    DeprecationMatch deprecation = match.get();

    // Extract the @deprecated javadoc text. Prefer the enclosing executable (setter/constructor)
    // of the parameter, then the setter method, then the record component, then the field type.
    Element enclosing = param.getEnclosingElement();
    String deprecatedJavaDoc =
        presentElements(
                Optional.ofNullable(enclosing),
                setter,
                recordComponent,
                asTypeElement(deprecation.source()))
            .map(
                element ->
                    JavaLangAnalyser.extractDeprecatedJavaDoc(context.getDocComment(element)))
            .filter(java.util.Objects::nonNull)
            .findFirst()
            .orElse(null);

    field.setDeprecationInfo(new DeprecationInfoDto(deprecation.annotation(), deprecatedJavaDoc));

    context.debug(
        "Field '%s' is deprecated (source: %s)", fieldName, deprecation.source().getSimpleName());
  }

  /**
   * Filters out empty optionals and returns a stream of present elements.
   *
   * @param optionals variable number of optional elements
   * @return stream of elements that are present in their optionals
   */
  @SafeVarargs
  private static Stream<Element> presentElements(Optional<? extends Element>... optionals) {
    return Stream.of(optionals).flatMap(Optional::stream).map(e -> (Element) e);
  }

  /**
   * Returns the element as an {@link Optional} if it is a {@link TypeElement}, otherwise empty.
   *
   * @param element the element to check
   * @return optional containing the element if it is a TypeElement, otherwise empty
   */
  private static Optional<TypeElement> asTypeElement(Element element) {
    return element instanceof TypeElement typeElement ? Optional.of(typeElement) : Optional.empty();
  }

  /**
   * Resolves the {@link TypeElement} of a field type if it is a declared type.
   *
   * @param fieldTypeMirror the field type mirror
   * @return optional containing the type element, or empty if not a declared type
   */
  private static Optional<TypeElement> resolveFieldTypeElement(TypeMirror fieldTypeMirror) {
    if (fieldTypeMirror instanceof DeclaredType declaredType
        && declaredType.asElement() instanceof TypeElement typeElement) {
      return Optional.of(typeElement);
    }
    return Optional.empty();
  }

  /**
   * Applies the {@code @Deprecated} annotation and {@code @deprecated} javadoc tag to a generated
   * builder method for a deprecated field.
   *
   * @param method the generated builder method to annotate
   * @param deprecationInfo the deprecation info providing the annotation and javadoc text
   */
  private static void applyDeprecationToMethod(
      BuilderMethodDto method, DeprecationInfoDto deprecationInfo) {
    deprecationInfo.getDeprecatedAnnotation().ifPresent(method::addAnnotation);
    deprecationInfo
        .getDeprecatedJavaDoc()
        .ifPresent(text -> method.getJavadoc().addDeprecated(text));
  }

  /**
   * Propagates {@code @Deprecated} from the DTO type to the generated builder class and its factory
   * methods (static {@code create()} and constructors).
   *
   * <p>When the DTO type is deprecated, the builder class itself, the {@code create()} factory
   * method and all constructors are annotated with {@code @Deprecated} and the {@code @deprecated}
   * javadoc text from the DTO is copied into their javadoc.
   *
   * @param builderDto the builder definition to update
   * @param annotatedType the annotated DTO type element
   * @param context processing context
   */
  private static void applyDtoDeprecation(
      BuilderDefinitionDto builderDto,
      TypeElement annotatedType,
      BuilderProcessingContext context) {
    Optional<AnnotationDto> deprecatedAnnot =
        FieldAnnotationExtractor.extractDeprecatedAnnotation(annotatedType, context);
    if (deprecatedAnnot.isEmpty()) {
      return;
    }
    AnnotationDto deprecated = deprecatedAnnot.get();
    String deprecatedJavaDoc =
        JavaLangAnalyser.extractDeprecatedJavaDoc(context.getDocComment(annotatedType));

    // Annotate the builder class
    builderDto.addClassAnnotation(deprecated);
    addDeprecatedJavadoc(builderDto.getClassJavadoc(), deprecatedJavaDoc);

    // Annotate the static create() factory method
    for (BuilderMethodDto method : builderDto.getMethods()) {
      if (method.isStatic() && "create".equals(method.getMethodName())) {
        method.addAnnotation(deprecated);
        addDeprecatedJavadoc(method.getJavadoc(), deprecatedJavaDoc);
      }
    }

    // Annotate constructors (factory entry points)
    for (BuilderConstructorDto constructor : builderDto.getConstructors()) {
      constructor.addAnnotation(deprecated);
      addDeprecatedJavadoc(constructor.getJavadoc(), deprecatedJavaDoc);
    }

    context.debug("DTO type is deprecated; builder class and factory methods annotated");
  }

  /**
   * Adds the {@code @deprecated} javadoc tag to the given javadoc.
   *
   * <p>The javadoc is guaranteed to be non-null because this method is called after the generation
   * pipeline has run, which always creates javadoc for the builder class, factory methods, and
   * constructors.
   *
   * @param javadoc the existing javadoc (non-null)
   * @param deprecatedJavaDoc the deprecated text, or {@code null} to do nothing
   */
  private static void addDeprecatedJavadoc(JavadocDto javadoc, String deprecatedJavaDoc) {
    if (deprecatedJavaDoc == null) {
      return;
    }
    javadoc.addDeprecated(deprecatedJavaDoc);
  }

  /**
   * Adds a class-level {@code @SuppressWarnings({"deprecation", "removal"})} to the generated
   * builder when any internal code legitimately calls deprecated DTO members or uses deprecated
   * types, so the generated builder compiles without deprecation warnings.
   *
   * <p>A single class-level annotation covers all internal call sites at once:
   *
   * <ul>
   *   <li>{@code build()} calls the DTO constructor and setter methods.
   *   <li>{@code create()} instantiates the builder class (deprecated when the DTO is).
   *   <li>The from-instance constructor calls the DTO getter methods.
   *   <li>Nested types (e.g. the {@code With} interface) reference the deprecated DTO/builder types
   *       in their default method implementations.
   *   <li>Collection helper methods call {@code create()} on deprecated element builders.
   *   <li>Builder methods for fields with deprecated types internally use the deprecated type.
   * </ul>
   *
   * <p>The class-level suppression only silences warnings about deprecated members <em>used
   * inside</em> the builder; it does <strong>not</strong> affect warnings shown to callers of the
   * builder's own {@code @Deprecated} methods.
   *
   * @param builderDto the builder definition to update
   * @param annotatedType the annotated DTO type element
   * @param constructor the constructor selected for builder initialization
   * @param context processing context
   */
  private static void applyDeprecationSuppressions(
      BuilderDefinitionDto builderDto,
      TypeElement annotatedType,
      ExecutableElement constructor,
      BuilderProcessingContext context) {
    boolean dtoDeprecated = annotatedType.getAnnotation(Deprecated.class) != null;
    boolean constructorDeprecated = constructor.getAnnotation(Deprecated.class) != null;
    // Check getter method deprecation from the flag stored during field creation — a deprecated
    // getter triggers compiler warnings in generated code (the from-instance constructor calls
    // getters). Getter deprecation is intentionally NOT propagated to builder methods, so it
    // must be checked separately from anyMethodDeprecated.
    boolean anyGetterMethodDeprecated =
        builderDto.getAllFieldsForBuilder().stream().anyMatch(BuilderFieldDto::isGetterDeprecated);
    // If any generated builder method is @Deprecated (e.g. because the field type, parameter,
    // setter, or record component is deprecated), other generated methods within the builder
    // (varargs helpers, add-to-collection helpers, etc.) may call that deprecated method
    // internally, so class-level suppression is needed. Deprecated setters are covered here
    // because setter deprecation propagates to the generated builder methods.
    boolean anyMethodDeprecated =
        builderDto.getAllFieldsForBuilder().stream()
            .flatMap(f -> f.getMethods().stream())
            .flatMap(m -> m.getAnnotations().stream())
            .map(AnnotationDto::getAnnotationType)
            .anyMatch(DEPRECATED_TYPE::equals);
    // Check if any collection field's element type is @Deprecated. The generated collection
    // helper calls the element builder's create() method internally, which would produce
    // deprecation warnings if the element builder is @Deprecated (which it will be if the
    // element DTO is @Deprecated). May over-match slightly (element type deprecated but no
    // element builder generated), but the extra @SuppressWarnings is harmless.
    boolean anyElementTypeDeprecated =
        builderDto.getAllFieldsForBuilder().stream()
            .filter(f -> f.getFieldType() instanceof TypeNameGeneric)
            .map(f -> ((TypeNameGeneric) f.getFieldType()).getInnerType())
            .filter(Optional::isPresent)
            .map(Optional::get)
            .map(context::getTypeElement)
            .filter(java.util.Objects::nonNull)
            .anyMatch(elementType -> elementType.getAnnotation(Deprecated.class) != null);

    boolean needsSuppress =
        dtoDeprecated
            || constructorDeprecated
            || anyMethodDeprecated
            || anyGetterMethodDeprecated
            || anyElementTypeDeprecated;

    if (!needsSuppress) {
      return;
    }

    AnnotationDto suppressWarnings = createSuppressWarningsAnnotation();
    builderDto.addClassAnnotation(suppressWarnings);

    context.debug(
        "Added class-level @SuppressWarnings for deprecation (dtoDeprecated=%s, ctorDeprecated=%s, methodDeprecated=%s, getterDeprecated=%s, elementTypeDeprecated=%s)",
        dtoDeprecated,
        constructorDeprecated,
        anyMethodDeprecated,
        anyGetterMethodDeprecated,
        anyElementTypeDeprecated);
  }

  /**
   * Determines which constructor to use for builder initialization. Constructors annotated with
   * {@link SimpleBuilderConstructor} are the explicit selection: an accessible one is returned
   * directly; one that is not accessible from the generated builder's package raises a {@link
   * BuilderException} instead of silently falling back to the heuristic. Without an annotated
   * constructor, the accessible constructor carrying the most parameters wins (first declared on
   * ties).
   *
   * @param annotatedType the type element to search for constructors
   * @param context processing context
   * @return the constructor selected for builder initialization, never {@code null}
   * @throws BuilderException if a constructor is annotated with {@link SimpleBuilderConstructor}
   *     but is not accessible from the generated builder's package, or if no accessible constructor
   *     exists
   */
  private static ExecutableElement findConstructorForBuilder(
      TypeElement annotatedType, BuilderProcessingContext context) throws BuilderException {
    List<ExecutableElement> annotatedConstructors =
        JavaLangAnalyser.findConstructorsAnnotatedWith(
            annotatedType, SimpleBuilderConstructor.class, context);
    for (ExecutableElement constructor : annotatedConstructors) {
      if (!shouldMethodBeIncludedInBuilder(constructor)) {
        throw new BuilderException(
            constructor,
            "Constructor on '%s' must not be annotated with both @SimpleBuilderConstructor "
                + "and @IgnoreInBuilder.",
            annotatedType.getQualifiedName());
      }
    }
    if (!annotatedConstructors.isEmpty()) {
      ExecutableElement annotatedCtor = annotatedConstructors.get(0);
      if (annotatedConstructors.size() > 1) {
        context.warning(
            annotatedCtor,
            "Multiple constructors annotated with @%s found on '%s'; the first declared is "
                + "used.",
            SimpleBuilderConstructor.class.getSimpleName(),
            annotatedType.getQualifiedName());
      }
      if (!context.isMemberAccessibleFromBuilderPackage(annotatedCtor)) {
        throw new BuilderException(
            annotatedCtor,
            "Constructor annotated with @%s on '%s' is not accessible from the generated "
                + "builder's package. Make it public or package-visible, or remove the "
                + "annotation.",
            SimpleBuilderConstructor.class.getSimpleName(),
            annotatedType.getQualifiedName());
      }
      return annotatedCtor;
    }
    List<ExecutableElement> candidates =
        JavaLangAnalyser.findAccessibleConstructors(annotatedType, context).stream()
            .filter(BuilderDefinitionCreator::shouldMethodBeIncludedInBuilder)
            .toList();
    int maxParameterCount =
        candidates.stream().mapToInt(ctor -> ctor.getParameters().size()).max().orElse(-1);
    List<ExecutableElement> tiedConstructors =
        candidates.stream()
            .filter(ctor -> ctor.getParameters().size() == maxParameterCount)
            .toList();
    ExecutableElement selected = tiedConstructors.isEmpty() ? null : tiedConstructors.get(0);
    if (tiedConstructors.size() > 1) {
      context.warning(
          annotatedType,
          "Multiple accessible constructors with %d parameter(s) found on '%s': %s. Using '%s'. "
              + "Choose explicitly with @SimpleBuilderConstructor, or constructorParameterTypes "
              + "in @SimpleBuilderFor for external types.",
          maxParameterCount,
          annotatedType.getQualifiedName(),
          tiedConstructors.stream().map(Object::toString).collect(Collectors.joining(", ")),
          selected);
    }
    if (selected == null) {
      throw new BuilderException(
          annotatedType,
          "No accessible constructor found on '%s'. A builder can only be generated for types "
              + "that can be constructed through accessible Java APIs (e.g. a public or "
              + "package-visible constructor reachable from the generated builder). "
              + "Constructors annotated with @IgnoreInBuilder are not considered.",
          annotatedType.getQualifiedName());
    }
    return selected;
  }

  /**
   * Creates a {@code @SuppressWarnings("deprecation")} annotation DTO.
   *
   * <p>Note: when {@code @Deprecated(forRemoval = true)} is used, the compiler emits "removal"
   * warnings instead of (or in addition to) "deprecation" warnings. To cover both cases, the
   * suppression includes both {@code "deprecation"} and {@code "removal"}.
   *
   * @return the annotation DTO
   */
  private static AnnotationDto createSuppressWarningsAnnotation() {
    return AnnotationDtoBuilder.create()
        .annotationType(SuppressWarnings.class)
        .member("value", "{\"deprecation\", \"removal\"}")
        .build();
  }

  /**
   * Attempts to extract and apply a default value from the field declaration itself, if the field
   * carries a recognized default annotation (e.g. {@code @Default}). Used as a fallback when no
   * default was found on the setter parameter.
   *
   * @param field the field DTO to update with a default value if one is found
   * @param dtoTypeElement the enclosing class element to search for the field
   * @param fieldName the simple field name to look for
   */
  private static void tryApplyDefaultFromField(
      BuilderFieldDto field, TypeElement dtoTypeElement, String fieldName) {
    Optional<VariableElement> fieldElement = findFieldElement(dtoTypeElement, fieldName);
    if (fieldElement.isEmpty()) {
      return;
    }
    Optional<String> rawDefault =
        FieldAnnotationExtractor.extractAnnotationValue(
            fieldElement.get(), DEFAULT_ANNOTATION_NAMES);
    if (rawDefault.isEmpty()) {
      return;
    }
    field.setDefaultValue(
        FieldAnnotationExtractor.formatDefaultExpression(rawDefault.get(), field.getFieldType()));
  }
}
