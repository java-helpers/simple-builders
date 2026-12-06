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

package org.javahelpers.codegen.roaster;

import static org.javahelpers.codegen.GenerationPhases.*;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.ClassCodeGenerator;
import org.javahelpers.codegen.CodeGenerationException;
import org.javahelpers.codegen.GeneratedSourceFile;
import org.javahelpers.codegen.GenerationEnvironment;
import org.javahelpers.codegen.GenerationIssueReporter;
import org.javahelpers.codegen.SourceFormatter;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.logging.PerformanceTracker;
import org.javahelpers.codegen.logging.ProcessingLogger;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.GenerationTargetClassDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.javadoc.JavadocCodeBlockDto;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocTagDto;
import org.javahelpers.codegen.model.method.CodeTemplateDto;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.MethodCodeDto;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.type.EnumConstantDto;
import org.javahelpers.codegen.model.type.NestedTypeDto;
import org.javahelpers.codegen.model.type.TypeKind;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.util.ImportCollector;
import org.javahelpers.codegen.util.JavaSignatures;
import org.jboss.forge.roaster.Roaster;
import org.jboss.forge.roaster.model.source.AnnotationElementSource;
import org.jboss.forge.roaster.model.source.AnnotationSource;
import org.jboss.forge.roaster.model.source.AnnotationTargetSource;
import org.jboss.forge.roaster.model.source.EnumConstantSource;
import org.jboss.forge.roaster.model.source.FieldHolderSource;
import org.jboss.forge.roaster.model.source.FieldSource;
import org.jboss.forge.roaster.model.source.JavaAnnotationSource;
import org.jboss.forge.roaster.model.source.JavaClassSource;
import org.jboss.forge.roaster.model.source.JavaDocCapableSource;
import org.jboss.forge.roaster.model.source.JavaEnumSource;
import org.jboss.forge.roaster.model.source.JavaInterfaceSource;
import org.jboss.forge.roaster.model.source.JavaRecordSource;
import org.jboss.forge.roaster.model.source.JavaSource;
import org.jboss.forge.roaster.model.source.MethodHolderSource;
import org.jboss.forge.roaster.model.source.MethodSource;
import org.jboss.forge.roaster.model.source.ParameterSource;
import org.jboss.forge.roaster.model.source.TypeVariableSource;
import org.jboss.forge.roaster.model.source.VisibilityScopedSource;

/** Roaster-based code generator for generated source files. */
public class RoasterCodeGenerator implements ClassCodeGenerator {

  /**
   * Generic headers of nested records pending injection into the rendered source. Roaster cannot
   * model type variables on records, so {@link #generateClass} patches the emulated headers into
   * the record declarations after rendering. Cleared at the start of every generation.
   */
  private final Map<String, String> pendingRecordGenericHeaders = new LinkedHashMap<>();

  /** Processing environment for accessing filer and element utilities. */
  private final GenerationEnvironment environment;

  /** Logger for debug output during code generation. */
  private final ProcessingLogger logger;

  /** Performance tracker for sub-phase timing (Source Construction, File Writing). */
  private final PerformanceTracker performanceTracker;

  /** Reporter for problems found during generation; the reporter decides the severity. */
  private final GenerationIssueReporter issueReporter;

  /**
   * Creates a code generator using the given generation environment.
   *
   * @param environment the generation environment providing processing environment, logger,
   *     performance tracker and issue reporter
   */
  public RoasterCodeGenerator(GenerationEnvironment environment) {
    this.environment = Objects.requireNonNull(environment, "environment must not be null");
    this.logger = Objects.requireNonNull(environment.getLogger(), "logger must not be null");
    this.performanceTracker =
        Objects.requireNonNull(
            environment.getPerformanceTracker(), "performanceTracker must not be null");
    this.issueReporter =
        Objects.requireNonNull(environment.getIssueReporter(), "issueReporter must not be null");
  }

  /**
   * Generates a class from the given class definition.
   *
   * @param classDef DTO containing all information to create the class
   * @param formatter formats the generated source before it is written
   * @throws CodeGenerationException if there is an error in source code generation
   */
  @Override
  public void generateClass(GenerationTargetClassDto classDef, SourceFormatter formatter)
      throws CodeGenerationException {
    logger.debugStartOperation(
        "Code generation for class: %s", classDef.getTypeName().getClassName());

    String sourceCode;
    try {
      pendingRecordGenericHeaders.clear();
      performanceTracker.startPhase();
      JavaClassSource source = buildClassSource(classDef);
      performanceTracker.startPhase();
      String unformatted = source.toUnformattedString();
      performanceTracker.endPhase(PHASE_STRING_GENERATION);
      performanceTracker.startPhase();
      sourceCode = formatSource(unformatted, formatter);
      // Roaster renders some java.lang annotations (e.g. @SuppressWarnings, @Deprecated with
      // members) with their FQN (@java.lang.SuppressWarnings) even though java.lang types don't
      // need qualification. Fix this by replacing @java.lang.Xxx with @Xxx for known annotations.
      sourceCode = sourceCode.replace("@java.lang.SuppressWarnings", "@SuppressWarnings");
      sourceCode = sourceCode.replace("@java.lang.Deprecated", "@Deprecated");
      sourceCode = injectRecordGenericHeaders(sourceCode);
      performanceTracker.endPhase(PHASE_FORMATTING);
      performanceTracker.endPhase(PHASE_SOURCE_CONSTRUCTION);
    } catch (RuntimeException ex) {
      // Rendering failures (e.g. RoasterMapperException) are RuntimeExceptions. Convert them
      // into a CodeGenerationException so callers can isolate the failure to this single class and
      // keep generating the remaining classes instead of aborting the whole processing round.
      throw new CodeGenerationException(ex);
    }
    performanceTracker.startPhase();
    writeClassToFile(sourceCode, classDef);
    performanceTracker.endPhase(PHASE_FILE_WRITING);

    // The generation scope stays open — the caller's post-generation step (onTaskGenerated in the
    // task driver) closes it with its summary line (see AbstractCodegenProcessor.generateTarget).
    logger.debug("Successfully generated class: %s", classDef.getTypeName().getClassName());
  }

  private JavaClassSource buildClassSource(GenerationTargetClassDto classDef)
      throws CodeGenerationException {
    if (classDef.getKind() != TypeKind.CLASS) {
      throw new CodeGenerationException(
          ("Top-level %s generation is not supported yet (deferred to stage 2 of type kinds); "
                  + "only nested types of kind CLASS can be generated")
              .formatted(classDef.getKind()));
    }
    performanceTracker.startPhase();
    ImportCollector importCollector =
        new ImportCollector(classDef.getTypeName()).collectImports(classDef);
    Set<String> collidingSimpleNames = importCollector.getCollidingSimpleNames();
    JavaClassSource source =
        createJavaClassSource(classDef, importCollector.getSortedImports(), collidingSimpleNames);
    addClassMetadata(source, classDef, collidingSimpleNames);
    appendFields(source, classDef, collidingSimpleNames);
    appendConstructors(source, classDef, collidingSimpleNames);
    appendMethods(source, classDef, collidingSimpleNames);
    appendNestedTypes(source, classDef, collidingSimpleNames);
    applyClassAnnotations(source, classDef, collidingSimpleNames);
    performanceTracker.endPhase(PHASE_ELEMENT_BUILDING);
    return source;
  }

  private void applyClassAnnotations(
      JavaClassSource source, GenerationTargetClassDto classDef, Set<String> collidingSimpleNames) {
    performanceTracker.startPhase();
    if (CollectionUtils.isNotEmpty(classDef.getClassAnnotations())) {
      // Adding class annotations
      applyAnnotations(source, classDef.getClassAnnotations(), collidingSimpleNames);
      logger.debug("Class-level annotations added");
    }
    performanceTracker.endPhase(PHASE_CLASS_ANNOTATIONS);
  }

  private JavaClassSource createJavaClassSource(
      GenerationTargetClassDto classDef,
      Set<ImportStatement> importStmts,
      Set<String> collidingSimpleNames) {
    performanceTracker.startPhase();
    if (CollectionUtils.isNotEmpty(classDef.getGenerics())) {
      logger.debug("Class has %d generic type parameter(s)", classDef.getGenerics().size());
    }

    JavaClassSource source = Roaster.create(JavaClassSource.class);
    String packageName = classDef.getTypeName().getPackageName();
    if (StringUtils.isNotBlank(packageName)) {
      source.setPackage(packageName);
    } else {
      source.setDefaultPackage();
    }
    source.setName(classDef.getTypeName().getClassName());
    addGenericDeclarations(source, classDef.getGenerics(), collidingSimpleNames);

    // Collect and add imports early (before elements are added)
    for (ImportStatement importStmt : importStmts) {
      if (importStmt.isStatic()) {
        source.addImport(importStmt.getFullyQualifiedName()).setStatic(true);
      } else {
        source.addImport(importStmt.getFullyQualifiedName());
      }
    }

    logger.debug("JavaClassSource created");
    performanceTracker.endPhase(PHASE_CLASS_CREATION);
    return source;
  }

  private void addClassMetadata(
      JavaClassSource source, GenerationTargetClassDto classDef, Set<String> collidingSimpleNames) {
    performanceTracker.startPhase();
    applyJavadoc(source, classDef.getClassJavadoc(), collidingSimpleNames);
    applyVisibility(source, classDef.getClassAccessModifier());
    applySuperType(source, classDef.getSuperType(), collidingSimpleNames);

    // Add interfaces
    for (InterfaceName interfaceName : classDef.getInterfaces()) {
      source.addInterface(
          RoasterMapper.mapInterfaceToTypeName(interfaceName, collidingSimpleNames));
    }

    logger.debug("Class metadata added");
    performanceTracker.endPhase(PHASE_CLASS_METADATA);
  }

  private void appendFields(
      JavaClassSource source, GenerationTargetClassDto classDef, Set<String> collidingSimpleNames) {
    performanceTracker.startPhase();
    if (CollectionUtils.isEmpty(classDef.getClassFields())) {
      performanceTracker.endPhase(PHASE_FIELDS);
      return;
    }
    logger.debugStartOperation("Generating %d fields", classDef.getClassFields().size());
    for (ClassFieldDto fieldDto : classDef.getClassFields()) {
      appendField(source, fieldDto, collidingSimpleNames);
    }
    logger.debugEndOperation("Fields added: %d fields", source.getFields().size());
    performanceTracker.endPhase(PHASE_FIELDS);
  }

  private void appendField(
      FieldHolderSource<?> source, ClassFieldDto fieldDto, Set<String> collidingSimpleNames) {
    String typeSource = mapType(fieldDto.getFieldType(), collidingSimpleNames);
    FieldSource<?> field;
    if (typeSource.contains("@")) {
      // Declaration form is needed for type-use annotations, but keeps qualified names literal
      // (no normalization against imports).
      field = source.addField(typeSource + " " + fieldDto.getFieldName() + ";");
    } else {
      // setType normalizes fully qualified names against imports, so a colliding type that is
      // imported renders by simple name while only the non-imported one stays qualified.
      field = source.addField();
      field.setName(fieldDto.getFieldName());
      field.setType(typeSource);
    }
    applyVisibility(field, fieldDto.getVisibility());
    applyLiteralInitializer(field, fieldDto.getLiteralInitializer(), collidingSimpleNames);
    applyJavadoc(field, fieldDto.getJavadoc(), collidingSimpleNames);
  }

  private void appendConstructors(
      JavaClassSource source, GenerationTargetClassDto classDef, Set<String> collidingSimpleNames) {
    performanceTracker.startPhase();
    if (CollectionUtils.isEmpty(classDef.getConstructors())) {
      performanceTracker.endPhase(PHASE_CONSTRUCTORS);
      return;
    }
    logger.debugStartOperation("Generating %d constructors", classDef.getConstructors().size());
    for (ConstructorDto constructor : classDef.getConstructors()) {
      appendConstructor(source, constructor, collidingSimpleNames);
    }
    logger.debugEndOperation("Constructors added: %d", classDef.getConstructors().size());
    performanceTracker.endPhase(PHASE_CONSTRUCTORS);
  }

  private void appendConstructor(
      MethodHolderSource<?> source, ConstructorDto constructor, Set<String> collidingSimpleNames) {
    appendConstructor(source, constructor, constructor.getParameters(), collidingSimpleNames);
  }

  private MethodSource<?> appendConstructor(
      MethodHolderSource<?> source,
      ConstructorDto constructor,
      List<MethodParameterDto> parameters,
      Set<String> collidingSimpleNames) {
    MethodSource<?> method = source.addMethod();
    method.setConstructor(true);
    applyVisibility(method, constructor.getVisibility());
    for (MethodParameterDto param : parameters) {
      method.addParameter(
          mapType(param.getParameterType(), collidingSimpleNames), param.getParameterName());
    }
    applyJavadoc(method, constructor.getJavadoc(), collidingSimpleNames);
    applyAnnotations(method, constructor.getAnnotations(), collidingSimpleNames);
    applyCodeBlock(method, constructor.getMethodCodeDto(), collidingSimpleNames);
    return method;
  }

  private void appendMethods(
      JavaClassSource source, GenerationTargetClassDto classDef, Set<String> collidingSimpleNames) {
    performanceTracker.startPhase();
    if (CollectionUtils.isEmpty(classDef.getMethods())) {
      performanceTracker.endPhase(PHASE_METHODS);
      return;
    }
    logger.debugStartOperation("Generating %d method candidates", classDef.getMethods().size());

    // Resolve method conflicts by signature and priority
    Map<String, TypeName> classGenerics = JavaSignatures.typeVariableUpperBounds(classDef);
    List<MethodDto> resolvedMethods = resolveMethodConflicts(classDef.getMethods(), classGenerics);
    logger.debug("Resolved to %d methods after conflict resolution", resolvedMethods.size());

    for (MethodDto methodDto : resolvedMethods) {
      appendMethod(source, methodDto, false, false, collidingSimpleNames);
    }

    logger.debugEndOperation("Methods added: %d", resolvedMethods.size());
    performanceTracker.endPhase(PHASE_METHODS);
  }

  /**
   * Generic safety net for method conflict resolution, preventing the code generator from producing
   * invalid output (duplicate method signatures).
   *
   * <p>This is a generation-level check that operates on {@link MethodDto} (rendering-side DTO)
   * which no longer carries field-origin metadata. Domain-specific conflict resolution with
   * field-origin logging is expected to happen earlier, before the rendering DTOs reach this
   * generator.
   *
   * <p>Since conflicts should already be resolved by the domain-specific step, this safety net
   * simply keeps the first occurrence for any remaining duplicate signatures and reports it as a
   * warning (an error in strict mode).
   */
  private List<MethodDto> resolveMethodConflicts(
      List<MethodDto> methods, Map<String, TypeName> typeVariableUpperBounds) {
    Set<String> seenSignatures = new HashSet<>();
    List<MethodDto> deduplicated = new ArrayList<>(methods.size());
    for (MethodDto method : methods) {
      String signature = JavaSignatures.methodSignature(method, typeVariableUpperBounds);
      if (seenSignatures.add(signature)) {
        deduplicated.add(method);
      } else {
        issueReporter.report(
            "Unexpected duplicate method signature: '%s' — keeping first occurrence (safety net)",
            signature);
      }
    }
    return deduplicated;
  }

  private void appendMethod(
      JavaClassSource source,
      MethodDto methodDto,
      boolean nestedTypeMethod,
      boolean interfaceMethod,
      Set<String> collidingSimpleNames) {
    MethodSource<?> method = createMethod(source, methodDto, collidingSimpleNames);
    configureMethod(method, methodDto, nestedTypeMethod, interfaceMethod, collidingSimpleNames);
    applyCodeBlock(method, methodDto.getMethodCodeDto(), collidingSimpleNames);
  }

  private void appendNestedTypes(
      JavaClassSource source, GenerationTargetClassDto classDef, Set<String> collidingSimpleNames) {
    performanceTracker.startPhase();
    if (CollectionUtils.isNotEmpty(classDef.getNestedTypes())) {
      logger.debugStartOperation("Generating %d nested type(s)", classDef.getNestedTypes().size());
      for (NestedTypeDto nestedType : classDef.getNestedTypes()) {
        appendNestedType(source, nestedType, collidingSimpleNames);
        logger.debug("Generated nested type: %s", nestedType.getTypeName());
      }
      logger.debugEndOperation("Nested types added");
    }
    performanceTracker.endPhase(PHASE_NESTED_TYPES);
  }

  private void appendNestedGenerics(
      JavaSource<?> nestedSource, NestedTypeDto nestedType, Set<String> collidingSimpleNames) {
    for (var generic : nestedType.getGenericParameters()) {
      TypeVariableSource<?> variable;
      if (nestedSource instanceof JavaRecordSource) {
        // records cannot carry type variables: Roaster's JavaRecordSource has no generics support.
        // Generic records are emulated instead — the header is injected into the rendered
        // declaration afterwards — so no type variable is modelled here.
        return;
      }
      if (nestedSource instanceof JavaInterfaceSource iface) {
        variable = iface.addTypeVariable(generic.getName());
      } else if (nestedSource instanceof JavaClassSource classSource) {
        variable = classSource.addTypeVariable(generic.getName());
      } else {
        throw new CodeGenerationException(
            "Type variables are not supported for nested "
                + nestedType.getKind()
                + " '"
                + nestedType.getTypeName()
                + "'");
      }
      if (!generic.getUpperBounds().isEmpty()) {
        variable.setBounds(
            generic.getUpperBounds().stream()
                .map(type -> mapType(type, collidingSimpleNames))
                .toArray(String[]::new));
      }
    }
  }

  private void appendNestedType(
      JavaClassSource source, NestedTypeDto nestedType, Set<String> collidingSimpleNames) {
    JavaSource<?> nestedSource = createNestedSource(source, nestedType, collidingSimpleNames);
    nestedSource.setName(nestedType.getTypeName());
    appendNestedGenerics(nestedSource, nestedType, collidingSimpleNames);
    applyVisibility(nestedSource, nestedType.getVisibility());
    applyAnnotations(nestedSource, nestedType.getAnnotations(), collidingSimpleNames);
    applyJavadoc(nestedSource, nestedType.getJavadoc(), collidingSimpleNames);
    appendNestedMembers(nestedSource, nestedType, collidingSimpleNames);
  }

  /** Creates the roaster source of a nested type in its kind, including kind-specific headers. */
  private JavaSource<?> createNestedSource(
      JavaClassSource source, NestedTypeDto nestedType, Set<String> collidingSimpleNames) {
    return switch (nestedType.getKind()) {
      case INTERFACE -> source.addNestedType(JavaInterfaceSource.class);
      case ENUM -> {
        JavaEnumSource enumSource = source.addNestedType(JavaEnumSource.class);
        appendEnumConstants(enumSource, nestedType, collidingSimpleNames);
        yield enumSource;
      }
      case RECORD -> {
        if (!nestedType.getGenericParameters().isEmpty()) {
          // Roaster's JavaRecordSource has no generics support, so the type-parameter header
          // cannot be modelled. Emulate it instead: the record is rendered plain and the
          // generic header is injected into the declaration afterwards (see generateClass).
          pendingRecordGenericHeaders.put(
              nestedType.getTypeName(),
              renderGenericHeader(nestedType.getGenericParameters(), collidingSimpleNames));
        }
        JavaRecordSource recordSource = source.addNestedType(JavaRecordSource.class);
        appendRecordComponents(recordSource, nestedType, collidingSimpleNames);
        if (!nestedType.getConstructors().isEmpty()) {
          warnCompactConstructorWorkaround(nestedType.getTypeName());
        }
        yield recordSource;
      }
      case ANNOTATION_TYPE -> source.addNestedType(JavaAnnotationSource.class);
      default -> source.addNestedType(JavaClassSource.class);
    };
  }

  /** Adds fields, constructors and methods of a nested type appropriate to its kind. */
  private void appendNestedMembers(
      JavaSource<?> nestedSource, NestedTypeDto nestedType, Set<String> collidingSimpleNames) {
    if (nestedSource instanceof JavaClassSource nestedClass) {
      appendFieldsAndConstructors(nestedClass, nestedType, collidingSimpleNames);
    } else if (nestedSource instanceof JavaEnumSource enumSource) {
      // enums may declare fields and constructors: constructor arguments of the constants bind to
      // them, e.g. FAST(100) requires a constructor taking int
      appendFieldsAndConstructors(enumSource, nestedType, collidingSimpleNames);
    } else if (nestedSource instanceof JavaRecordSource recordSource) {
      appendRecordConstructors(recordSource, nestedType, collidingSimpleNames);
    }
    appendNestedMethodsOrElements(nestedSource, nestedType, collidingSimpleNames);
  }

  /** Adds the fields and constructors of a nested class or enum. */
  private <T extends FieldHolderSource<?> & MethodHolderSource<?>> void appendFieldsAndConstructors(
      T nestedClass, NestedTypeDto nestedType, Set<String> collidingSimpleNames) {
    for (ClassFieldDto fieldDto : nestedType.getClassFields()) {
      appendField(nestedClass, fieldDto, collidingSimpleNames);
    }
    for (ConstructorDto constructor : nestedType.getConstructors()) {
      appendConstructor(nestedClass, constructor, collidingSimpleNames);
    }
  }

  /** Adds the methods of a nested type, or annotation elements for annotation types. */
  private void appendNestedMethodsOrElements(
      JavaSource<?> nestedSource, NestedTypeDto nestedType, Set<String> collidingSimpleNames) {
    if (nestedSource instanceof JavaAnnotationSource annotationSource) {
      appendAnnotationElements(annotationSource, nestedType, collidingSimpleNames);
      return;
    }
    boolean isInterface =
        nestedType.getKind() == NestedTypeDto.NestedTypeKind.INTERFACE
            || nestedType.getKind() == NestedTypeDto.NestedTypeKind.ANNOTATION_TYPE;
    for (MethodDto methodDto : nestedType.getMethods()) {
      appendNestedMethod(nestedSource, methodDto, isInterface, collidingSimpleNames);
    }
  }

  /**
   * Adds the enum constants of a nested enum.
   *
   * @param enumSource roaster enum source
   * @param nestedType nested type model
   * @param collidingSimpleNames simple names that must not be imported
   */
  private void appendEnumConstants(
      JavaEnumSource enumSource, NestedTypeDto nestedType, Set<String> collidingSimpleNames) {
    for (EnumConstantDto constant : nestedType.getEnumConstants()) {
      EnumConstantSource constantSource = enumSource.addEnumConstant(constant.getName());
      if (!constant.getArguments().isEmpty()) {
        constantSource.setConstructorArguments(
            constant.getArguments().stream()
                .map(argument -> RoasterMapper.mapValueExpression(argument, collidingSimpleNames))
                .toArray(String[]::new));
      }
    }
  }

  /**
   * Adds the record components of a nested record: the fields of a record are its components (JLS
   * 8.10), so they are rendered in the record header instead of as field declarations.
   *
   * @param recordSource roaster record source
   * @param nestedType nested type model
   * @param collidingSimpleNames simple names that must not be imported
   */
  private void appendRecordComponents(
      JavaRecordSource recordSource, NestedTypeDto nestedType, Set<String> collidingSimpleNames) {
    for (ClassFieldDto component : nestedType.getClassFields()) {
      recordSource.addRecordComponent(
          RoasterMapper.mapType(component.getFieldType(), collidingSimpleNames),
          component.getFieldName());
    }
  }

  /**
   * Adds the constructors of a nested record. Constructors on records have compact-constructor
   * semantics: their parameter list is predetermined by the record components — when the
   * constructor declares no parameters, they are auto-completed from the fields; the result is
   * rendered as a regular canonical constructor because Roaster cannot render the compact form, see
   * <a href="https://github.com/forge/roaster/issues/275">forge/roaster#275</a>.
   *
   * @param recordSource roaster record source
   * @param nestedType nested type model
   * @param collidingSimpleNames simple names that must not be imported
   */
  private void appendRecordConstructors(
      JavaRecordSource recordSource, NestedTypeDto nestedType, Set<String> collidingSimpleNames) {
    for (ConstructorDto constructor : nestedType.getConstructors()) {
      boolean compactEmulation = constructor.getParameters().isEmpty();
      List<MethodParameterDto> parameters =
          compactEmulation
              ? nestedType.getClassFields().stream()
                  .map(
                      field -> {
                        MethodParameterDto param = new MethodParameterDto();
                        param.setParameterName(field.getFieldName());
                        param.setParameterTypeName(field.getFieldType());
                        return param;
                      })
                  .toList()
              : constructor.getParameters();
      MethodSource<?> method =
          appendConstructor(recordSource, constructor, parameters, collidingSimpleNames);
      if (compactEmulation) {
        // a compact constructor implicitly carries the record's access modifier — emulate that on
        // the canonical rendering, or javac rejects it as stricter than the record
        if (constructor.getVisibility() == null) {
          method.setVisibility(
              org.jboss.forge.roaster.model.Visibility.valueOf(nestedType.getVisibility().name()));
        }
        // a canonical constructor must assign the components explicitly — the compact form does
        // that implicitly at the end of the body
        String assignments =
            nestedType.getClassFields().stream()
                .map(field -> "this.%s = %s;".formatted(field.getFieldName(), field.getFieldName()))
                .collect(java.util.stream.Collectors.joining("\n"));
        String body = method.getBody();
        method.setBody((body == null || body.isBlank() ? "" : body + "\n") + assignments);
      }
    }
  }

  /**
   * Injects the emulated generic headers into the declarations of nested records. Matches the
   * record keyword followed by the simple record name; constructor invocations or component types
   * never carry that shape, so only the declaration is patched.
   */
  private String injectRecordGenericHeaders(String sourceCode) {
    for (Map.Entry<String, String> header : pendingRecordGenericHeaders.entrySet()) {
      sourceCode =
          sourceCode.replaceAll(
              "\\brecord\\s+" + java.util.regex.Pattern.quote(header.getKey()) + "\\b",
              java.util.regex.Matcher.quoteReplacement(
                  "record " + header.getKey() + header.getValue()));
    }
    return sourceCode;
  }

  /**
   * Renders a generic type-parameter header like {@code <T extends Comparable<T>, R>} for the
   * emulated record declaration.
   */
  private String renderGenericHeader(
      List<org.javahelpers.codegen.model.type.GenericParameterDto> genericParameters,
      Set<String> collidingSimpleNames) {
    StringBuilder header = new StringBuilder("<");
    for (int i = 0; i < genericParameters.size(); i++) {
      if (i > 0) {
        header.append(", ");
      }
      var generic = genericParameters.get(i);
      header.append(generic.getName());
      if (!generic.getUpperBounds().isEmpty()) {
        header.append(" extends ");
        header.append(
            generic.getUpperBounds().stream()
                .map(bound -> RoasterMapper.mapType(bound, collidingSimpleNames))
                .collect(java.util.stream.Collectors.joining(" & ")));
      }
    }
    return header.append(">").toString();
  }

  /**
   * Adds the methods of a nested annotation type as annotation elements.
   *
   * @param annotationSource roaster annotation source
   * @param nestedType nested type model
   * @param collidingSimpleNames simple names that must not be imported
   */
  private void appendAnnotationElements(
      JavaAnnotationSource annotationSource,
      NestedTypeDto nestedType,
      Set<String> collidingSimpleNames) {
    for (MethodDto methodDto : nestedType.getMethods()) {
      AnnotationElementSource element = annotationSource.addAnnotationElement();
      element.setName(methodDto.getMethodName());
      element.setType(
          methodDto.getReturnType() == null
              ? "void"
              : RoasterMapper.mapType(methodDto.getReturnType(), collidingSimpleNames));
      applyJavadoc(element, methodDto.getJavadoc(), collidingSimpleNames);
      applyAnnotations(element, methodDto.getAnnotations(), collidingSimpleNames);
    }
  }

  /**
   * Warns that constructors of a record are rendered as regular canonical constructors instead of
   * the compact form, because Roaster cannot render compact constructors yet — see <a
   * href="https://github.com/forge/roaster/issues/275">forge/roaster#275</a>. The workaround is
   * source-compatible: a compact constructor is just syntactic sugar for the canonical one.
   *
   * @param recordName name of the record declaring constructors
   */
  private void warnCompactConstructorWorkaround(String recordName) {
    logger.warning(
        "Nested record '%s' declares constructors: rendered as regular canonical constructors"
            + " because Roaster does not support compact constructors"
            + " (https://github.com/forge/roaster/issues/275)",
        recordName);
  }

  private void appendNestedMethod(
      JavaSource<?> source,
      MethodDto methodDto,
      boolean isInterface,
      Set<String> collidingSimpleNames) {
    MethodHolderSource<?> methodHolder = (MethodHolderSource<?>) source;
    MethodSource<?> method = createMethod(methodHolder, methodDto, collidingSimpleNames);
    configureMethod(method, methodDto, true, isInterface, collidingSimpleNames);
    if (methodDto.getMethodCodeDto() != null
        && StringUtils.isNotBlank(methodDto.getMethodCodeDto().getCodeFormat())) {
      method.setBody(resolveCodeTemplate(methodDto.getMethodCodeDto(), collidingSimpleNames));
    } else {
      method.setAbstract(true);
      method.setBody("");
    }
  }

  private void applyVisibility(VisibilityScopedSource<?> source, AccessModifier modifier) {
    if (modifier == null) {
      source.setPackagePrivate();
      return;
    }
    switch (modifier) {
      case PUBLIC -> source.setPublic();
      case PROTECTED -> source.setProtected();
      case PRIVATE -> source.setPrivate();
      case PACKAGE_PRIVATE -> source.setPackagePrivate();
      case DEFAULT -> source.setPackagePrivate(); // DEFAULT maps to PACKAGE_PRIVATE
    }
  }

  private void applySuperType(
      JavaClassSource source, TypeName superType, Set<String> collidingSimpleNames) {
    if (superType != null) {
      source.setSuperType(mapType(superType, collidingSimpleNames));
    }
  }

  private void applyLiteralInitializer(
      FieldSource<?> field,
      ValueExpression literalInitializer,
      java.util.Set<String> collidingSimpleNames) {
    if (literalInitializer != null) {
      field.setLiteralInitializer(
          RoasterMapper.mapValueExpression(literalInitializer, collidingSimpleNames));
    }
  }

  private void addGenericDeclarations(
      JavaClassSource source,
      List<org.javahelpers.codegen.model.type.GenericParameterDto> generics,
      Set<String> collidingSimpleNames) {
    if (CollectionUtils.isEmpty(generics)) {
      return;
    }
    for (org.javahelpers.codegen.model.type.GenericParameterDto generic : generics) {
      TypeVariableSource<JavaClassSource> typeVariable = source.addTypeVariable(generic.getName());
      if (CollectionUtils.isNotEmpty(generic.getUpperBounds())) {
        typeVariable.setBounds(
            generic.getUpperBounds().stream()
                .map(type -> mapType(type, collidingSimpleNames))
                .toArray(String[]::new));
      }
    }
  }

  private void addGenericDeclarations(
      MethodSource<?> source,
      List<org.javahelpers.codegen.model.type.GenericParameterDto> generics,
      Set<String> collidingSimpleNames) {
    if (CollectionUtils.isEmpty(generics)) {
      return;
    }
    for (org.javahelpers.codegen.model.type.GenericParameterDto generic : generics) {
      TypeVariableSource<?> typeVariable = source.addTypeVariable(generic.getName());
      if (CollectionUtils.isNotEmpty(generic.getUpperBounds())) {
        typeVariable.setBounds(
            generic.getUpperBounds().stream()
                .map(type -> mapType(type, collidingSimpleNames))
                .toArray(String[]::new));
      }
    }
  }

  private void applyCodeBlock(
      MethodSource<?> method, MethodCodeDto codeDto, Set<String> collidingSimpleNames) {
    if (!codeDto.hasCode()) {
      // If implementation is missing, an empty body needs to be set
      method.setBody("");
      return;
    }
    method.setBody(resolveCodeTemplate(codeDto, collidingSimpleNames));
  }

  private void applyJavadoc(
      JavaDocCapableSource<?> source, JavadocDto javadoc, Set<String> collidingSimpleNames) {
    if (javadoc == null || !javadoc.hasContent()) {
      return;
    }

    // Note: source.getJavaDoc() never returns null - Roaster creates the JavaDoc if it doesn't
    // exist
    // The early return above ensures we only create JavaDoc when there's actual content to set

    // Set description text
    if (StringUtils.isNotBlank(javadoc.getDescription())) {
      source.getJavaDoc().setText(javadoc.getDescription());
    }

    // Remove existing tags and add new ones
    source.getJavaDoc().removeAllTags();
    for (JavadocTagDto tag : javadoc.getTags()) {
      if (tag.hasValue()) {
        source.getJavaDoc().addTagValue(tag.getFullTagName(), tag.tagValue());
      } else {
        source.getJavaDoc().addTagValue(tag.getFullTagName(), "");
      }
    }

    // Render the code example block
    JavadocCodeBlockDto codeBlock = javadoc.getExampleUsageCodeBlock();
    if (codeBlock != null && codeBlock.hasCode()) {
      // Resolve placeholders in the code block
      String resolvedCode = resolveCodeTemplate(codeBlock, collidingSimpleNames);
      // Pre-prefix every line of the code body with " * " so it survives Roaster's
      // preformatted-block handling (Roaster does not auto-add asterisk prefix inside <pre>).
      String prefixedCode =
          Arrays.stream(resolvedCode.split("\n", -1))
              .map(line -> " * " + line)
              .collect(Collectors.joining("\n"));
      // Add the code example to the Javadoc with a blank line separator before <h4>.
      String currentText = source.getJavaDoc().getText();
      String exampleText = "<h4>Example:</h4><pre>{@code\n" + prefixedCode + "\n * }</pre>";
      if (StringUtils.isNotBlank(currentText)) {
        source.getJavaDoc().setText(currentText + "\n\n" + exampleText);
      } else {
        source.getJavaDoc().setText(exampleText);
      }
    }
  }

  private void applyAnnotations(
      AnnotationTargetSource<?, ?> source,
      java.util.Collection<AnnotationDto> annotations,
      Set<String> collidingSimpleNames) {
    if (CollectionUtils.isEmpty(annotations)) {
      return;
    }
    for (AnnotationDto annotationDto : annotations) {
      TypeName type = annotationDto.getAnnotationType();
      // Use the simple name for java.lang annotations (e.g. @SuppressWarnings, @Deprecated) so
      // Roaster renders them without the java.lang prefix. Other annotations use their FQN.
      String annotationName =
          "java.lang".equals(type.getPackageName())
              ? type.getClassName()
              : type.getFullQualifiedName();
      AnnotationSource<?> annotation = source.addAnnotation(annotationName);
      for (Map.Entry<String, ValueExpression> member : annotationDto.getMembers().entrySet()) {
        String value = RoasterMapper.mapAnnotationMemberValue(member, collidingSimpleNames);
        if ("value".equals(member.getKey())) {
          annotation.setLiteralValue(value);
        } else {
          annotation.setLiteralValue(member.getKey(), value);
        }
      }
    }
  }

  private MethodSource<?> createMethod(
      MethodHolderSource<?> source, MethodDto methodDto, Set<String> collidingSimpleNames) {
    String returnTypeSource =
        methodDto.getReturnType() == null
            ? "void"
            : mapType(methodDto.getReturnType(), collidingSimpleNames);
    if (returnTypeSource.contains("@")) {
      // Signature form is needed for type-use annotations, but keeps qualified names literal
      // (no normalization against imports).
      return source.addMethod(returnTypeSource + " " + methodDto.getMethodName() + "();");
    }
    // setReturnType normalizes qualified names against imports, like the field path.
    MethodSource<?> method = source.addMethod();
    if (methodDto.getReturnType() == null) {
      method.setReturnTypeVoid();
    } else {
      method.setReturnType(returnTypeSource);
    }
    method.setName(methodDto.getMethodName());
    return method;
  }

  private void configureMethod(
      MethodSource<?> method,
      MethodDto methodDto,
      boolean nestedTypeMethod,
      boolean interfaceMethod,
      Set<String> collidingSimpleNames) {
    if (nestedTypeMethod) {
      boolean hasBody =
          interfaceMethod
              && methodDto.getMethodCodeDto() != null
              && StringUtils.isNotBlank(methodDto.getMethodCodeDto().getCodeFormat());
      if (hasBody) {
        method.setDefault(true);
      } else {
        method.setPublic();
      }
    } else {
      applyVisibility(method, methodDto.getModifier().orElse(null));
      method.setStatic(methodDto.isStatic());
    }

    addGenericDeclarations(method, methodDto.getGenericParameters(), collidingSimpleNames);
    applyJavadoc(method, methodDto.getJavadoc(), collidingSimpleNames);
    applyAnnotations(method, methodDto.getAnnotations(), collidingSimpleNames);

    for (int i = 0; i < methodDto.getParameters().size(); i++) {
      MethodParameterDto paramDto = methodDto.getParameters().get(i);
      boolean lastParameter = i == methodDto.getParameters().size() - 1;
      addParameter(method, paramDto, lastParameter, collidingSimpleNames);
    }
  }

  private void addParameter(
      MethodSource<?> method,
      MethodParameterDto paramDto,
      boolean lastParameter,
      Set<String> collidingSimpleNames) {
    boolean varArgs = lastParameter && paramDto.getParameterType() instanceof TypeNameArray;
    TypeName parameterType =
        varArgs
            ? ((TypeNameArray) paramDto.getParameterType()).getTypeOfArray()
            : paramDto.getParameterType();
    String typeSource = mapType(parameterType, collidingSimpleNames);
    ParameterSource<?> parameter;
    if (typeSource.contains(">.")) {
      parameter = addParameterWithNestedGenerics(method, typeSource, paramDto);
    } else {
      parameter = method.addParameter(typeSource, paramDto.getParameterName());
    }
    if (varArgs) {
      parameter.setVarArgs(true);
    }
    applyAnnotations(parameter, paramDto.getAnnotations(), collidingSimpleNames);
  }

  // Roaster's addParameter cannot split generics on both an owner and its member.
  private ParameterSource<?> addParameterWithNestedGenerics(
      MethodSource<?> method, String typeSource, MethodParameterDto paramDto) {
    String existing =
        method.getParameters().stream().map(Object::toString).collect(Collectors.joining(", "));
    String parameter = String.join(" ", typeSource, paramDto.getParameterName());
    method.setParameters(existing.isEmpty() ? parameter : String.join(", ", existing, parameter));
    return method.getParameters().get(method.getParameters().size() - 1);
  }

  private String mapType(TypeName typeName, Set<String> collidingSimpleNames) {
    return RoasterMapper.mapType(typeName, collidingSimpleNames);
  }

  private String resolveCodeTemplate(CodeTemplateDto codeDto, Set<String> collidingSimpleNames) {
    return RoasterMapper.resolveCodeTemplate(codeDto, collidingSimpleNames);
  }

  private String formatSource(String rawSource, SourceFormatter formatter) {
    return formatter.format(rawSource);
  }

  private void writeClassToFile(String sourceCode, GenerationTargetClassDto classDef)
      throws CodeGenerationException {
    String qualifiedName = classDef.getTypeName().getFullQualifiedName();
    logger.debug("Creating JavaFileObject: %s", qualifiedName);
    try {
      GeneratedSourceFile file = environment.createSourceFile(qualifiedName);
      logger.debug("Writing class to file: %s", file.toUri().getPath());
      try (Writer writer = file.openWriter()) {
        writer.write(sourceCode);
      }
    } catch (IOException ex) {
      String message = ex.getMessage();
      String errorMessage =
          """
          Unable to create target class '%s': %s.
          Check the build environment and ensure all necessary directories are accessible.
          """
              .formatted(
                  qualifiedName, StringUtils.isNotBlank(message) ? message : "Unknown error");
      throw new CodeGenerationException(errorMessage);
    }
  }
}
