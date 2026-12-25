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
import java.util.Collection;
import java.util.HashSet;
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
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.logging.PerformanceTracker;
import org.javahelpers.codegen.logging.ProcessingLogger;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.AnnotationTypeDeclarationDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDto;
import org.javahelpers.codegen.model.declaration.EnumDeclarationDto;
import org.javahelpers.codegen.model.declaration.InterfaceDeclarationDto;
import org.javahelpers.codegen.model.declaration.RecordDeclarationDto;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.declaration.TypeDeclarationVisitor;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.javadoc.JavadocCodeBlockDto;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocTagDto;
import org.javahelpers.codegen.model.method.AnnotationElementDto;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.MethodCodeDto;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.type.EnumConstantDto;
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameMap;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.javahelpers.codegen.util.ImportCollector;
import org.javahelpers.codegen.util.ImportCollector.CollidingSimpleNames;
import org.javahelpers.codegen.util.ImportResolution;
import org.javahelpers.codegen.util.JavaSignatures;
import org.jboss.forge.roaster.Roaster;
import org.jboss.forge.roaster.model.source.AnnotationElementSource;
import org.jboss.forge.roaster.model.source.AnnotationSource;
import org.jboss.forge.roaster.model.source.AnnotationTargetSource;
import org.jboss.forge.roaster.model.source.EnumConstantSource;
import org.jboss.forge.roaster.model.source.FieldHolderSource;
import org.jboss.forge.roaster.model.source.FieldSource;
import org.jboss.forge.roaster.model.source.GenericCapableSource;
import org.jboss.forge.roaster.model.source.InterfaceCapableSource;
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
import org.jboss.forge.roaster.model.source.TypeHolderSource;
import org.jboss.forge.roaster.model.source.TypeVariableSource;
import org.jboss.forge.roaster.model.source.VisibilityScopedSource;

/** Roaster-based code generator for generated source files. */
public class RoasterCodeGenerator implements ClassCodeGenerator {

  /** Processing environment for accessing filer and element utilities. */
  private final GenerationEnvironment environment;

  /** Logger for debug output during code generation. */
  private final ProcessingLogger logger;

  /** Performance tracker for sub-phase timing (Source Construction, File Writing). */
  private final PerformanceTracker performanceTracker;

  /** Reporter for problems found during generation; the reporter decides the severity. */
  private final GenerationIssueReporter issueReporter;

  /** Formatter applied to every generated type, configured once for the compilation. */
  private final SourceFormatter formatter;

  /**
   * Creates a code generator using the given generation environment.
   *
   * @param environment the generation environment providing processing environment, logger,
   *     performance tracker and issue reporter
   * @param formatter formatter applied before generated source is written
   */
  public RoasterCodeGenerator(GenerationEnvironment environment, SourceFormatter formatter) {
    this.environment = Objects.requireNonNull(environment, "environment must not be null");
    this.logger = Objects.requireNonNull(environment.getLogger(), "logger must not be null");
    this.performanceTracker =
        Objects.requireNonNull(
            environment.getPerformanceTracker(), "performanceTracker must not be null");
    this.issueReporter =
        Objects.requireNonNull(environment.getIssueReporter(), "issueReporter must not be null");
    this.formatter = Objects.requireNonNull(formatter, "formatter must not be null");
  }

  /**
   * Generates a class from the given class definition.
   *
   * @param classDef DTO containing all information to create the class
   * @throws CodeGenerationException if there is an error in source code generation
   */
  @Override
  public void generateClass(GenerationTargetDto classDef) throws CodeGenerationException {
    logger.debugStartOperation(
        "Code generation for class: %s", classDef.getTypeName().getClassName());

    String sourceCode;
    try {
      performanceTracker.startPhase();
      JavaSource<?> source = buildClassSource(classDef);
      performanceTracker.startPhase();
      String unformatted = source.toUnformattedString();
      performanceTracker.endPhase(PHASE_STRING_GENERATION);
      performanceTracker.startPhase();
      sourceCode = formatSource(unformatted);
      // Roaster renders some java.lang annotations (e.g. @SuppressWarnings, @Deprecated with
      // members) with their FQN (@java.lang.SuppressWarnings) even though java.lang types don't
      // need qualification. Fix this by replacing @java.lang.Xxx with @Xxx for known annotations.
      sourceCode = sourceCode.replace("@java.lang.SuppressWarnings", "@SuppressWarnings");
      sourceCode = sourceCode.replace("@java.lang.Deprecated", "@Deprecated");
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

  private JavaSource<?> buildClassSource(GenerationTargetDto target)
      throws CodeGenerationException {
    performanceTracker.startPhase();
    ImportCollector collector =
        new ImportCollector(
                target.getTypeName(),
                logger,
                environment.getImportMemberLookup(),
                environment.getImportTypeLookup())
            .collectImports(target);
    ImportResolution resolution = collector.getImportResolution();
    JavaSource<?> source =
        target.getDeclaration().accept(new DeclarationRenderer(target, null, resolution)).render();
    performanceTracker.endPhase(PHASE_ELEMENT_BUILDING);
    return source;
  }

  // Roaster's addParameter cannot split generics on both an owner and its member.

  private String formatSource(String rawSource) {
    return formatter.format(rawSource);
  }

  private void writeClassToFile(String sourceCode, GenerationTargetDto classDef)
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

  @FunctionalInterface
  private interface RenderingOperation {
    // the wildcard is intentional: the operation renders class, interface, enum, record or
    // annotation sources depending on the visited kind, and callers only need the shared source
    @SuppressWarnings("java:S1452")
    JavaSource<?> render() throws CodeGenerationException;
  }

  private final class DeclarationRenderer implements TypeDeclarationVisitor<RenderingOperation> {
    private final GenerationTargetDto target;
    private final TypeHolderSource<?> parent;
    private final Set<ImportStatement> imports;
    private final CollidingSimpleNames collisions;
    private final ImportResolution resolution;
    private final List<String> typePath;

    private DeclarationRenderer(
        GenerationTargetDto target, TypeHolderSource<?> parent, ImportResolution resolution) {
      this(target, parent, resolution, List.of(target.getDeclaration().getName()));
    }

    private DeclarationRenderer(
        GenerationTargetDto target,
        TypeHolderSource<?> parent,
        ImportResolution resolution,
        List<String> typePath) {
      this.target = target;
      this.parent = parent;
      this.imports = resolution.imports();
      this.collisions = resolution.collisions();
      this.resolution = resolution;
      this.typePath = typePath;
    }

    private boolean isTopLevel() {
      return parent == null;
    }

    private List<String> appendPath(String name) {
      List<String> result = new ArrayList<>(typePath);
      result.add(name);
      return List.copyOf(result);
    }

    private void emitImports(JavaSource<?> source) {
      // Roaster drops a regular type import when a static-import-on-demand of the same owner
      // already exists, but accepts both when the regular import is added first. Emit regular
      // imports before static ones only when a wildcard static import is present, keeping the
      // conventional static-first order otherwise.
      boolean hasStaticWildcard =
          imports.stream()
              .filter(ImportStatement::isStatic)
              .anyMatch(value -> value.getFullyQualifiedName().endsWith(".*"));
      java.util.stream.Stream<ImportStatement> emissionOrder =
          hasStaticWildcard
              ? java.util.stream.Stream.concat(
                  imports.stream().filter(value -> !value.isStatic()),
                  imports.stream().filter(ImportStatement::isStatic))
              : imports.stream();
      emissionOrder.forEach(
          value -> {
            var imported = source.addImport(value.getFullyQualifiedName());
            if (value.isStatic()) {
              imported.setStatic(true);
            }
          });
    }

    private String qualifiedName(TypeDeclarationDto declaration) {
      return parent == null
          ? target.getTypeName().getFullQualifiedName()
          : ((JavaSource<?>) parent).getQualifiedName() + "." + declaration.getName();
    }

    private <S extends JavaSource<?>> S create(
        Class<S> sourceType, TypeDeclarationDto declaration) {
      S source = parent == null ? Roaster.create(sourceType) : parent.addNestedType(sourceType);
      source.setName(declaration.getName());
      applyVisibility(source, declaration.getVisibility());
      if (parent == null) {
        if (StringUtils.isBlank(target.getPackageName())) {
          source.setDefaultPackage();
        } else {
          source.setPackage(target.getPackageName());
        }
        emitImports(source);
      }
      return source;
    }

    private void appendInterfaces(
        InterfaceCapableSource<?> source, List<InterfaceName> interfaces) {
      for (InterfaceName value : interfaces) {
        source.addInterface(RoasterMapper.mapInterfaceToTypeName(value, collisions));
      }
    }

    private void appendFields(JavaSource<?> source, TypeDeclarationDto declaration) {
      // Records carry their instance fields as header components (rendered in appendKindMembers)
      // and static fields are rejected for them, so only the other kinds have body fields.
      if (declaration instanceof RecordDeclarationDto) {
        return;
      }
      List<ClassFieldDto> fields = JavaSignatures.fields(declaration);
      if (isTopLevel()) {
        performanceTracker.startPhase();
        if (!fields.isEmpty()) {
          logger.debugStartOperation("Generating %d fields", fields.size());
        }
      }
      // Interface and annotation constants are implicitly public static final (JLS 9.3, 9.6.1),
      // so no modifiers are rendered for them; class and enum fields carry explicit modifiers.
      boolean implicitConstants =
          declaration instanceof InterfaceDeclarationDto
              || declaration instanceof AnnotationTypeDeclarationDto;
      for (ClassFieldDto field : fields) {
        if (implicitConstants) {
          appendInterfaceConstant((FieldHolderSource<?>) source, field, collisions);
        } else {
          appendClassField((FieldHolderSource<?>) source, field, collisions);
        }
      }
      if (isTopLevel()) {
        if (!fields.isEmpty()) {
          logger.debugEndOperation("Fields added: %d fields", fields.size());
        }
        performanceTracker.endPhase(PHASE_FIELDS);
      }
    }

    private void appendConstructors(JavaSource<?> source, TypeDeclarationDto declaration) {
      if (!(source instanceof MethodHolderSource<?> methodHolder)) {
        return;
      }
      List<ConstructorDto> constructors = JavaSignatures.constructors(declaration);
      if (isTopLevel()) {
        performanceTracker.startPhase();
        if (!constructors.isEmpty()) {
          logger.debugStartOperation("Generating %d constructors", constructors.size());
        }
      }
      for (ConstructorDto constructor : constructors) {
        appendConstructor(
            methodHolder,
            constructor,
            JavaSignatures.effectiveConstructorParameters(declaration, constructor),
            collisions);
      }
      if (isTopLevel()) {
        if (!constructors.isEmpty()) {
          logger.debugEndOperation("Constructors added: %d", constructors.size());
        }
        performanceTracker.endPhase(PHASE_CONSTRUCTORS);
      }
    }

    private void appendMethods(JavaSource<?> source, TypeDeclarationDto declaration) {
      // Annotation type members are elements with optional defaults, not plain methods.
      if (declaration instanceof AnnotationTypeDeclarationDto annotationType) {
        appendAnnotationElements((JavaAnnotationSource) source, annotationType, collisions);
        return;
      }
      if (!(source instanceof MethodHolderSource<?>)) {
        return;
      }
      if (isTopLevel()) {
        performanceTracker.startPhase();
        if (!declaration.getMethods().isEmpty()) {
          logger.debugStartOperation(
              "Generating %d method candidates", declaration.getMethods().size());
        }
      }
      List<MethodDto> methods =
          resolveMethodConflicts(
              declaration.getMethods(), JavaSignatures.typeVariableUpperBounds(declaration));
      if (isTopLevel() && !declaration.getMethods().isEmpty()) {
        logger.debug("Resolved to %d methods after conflict resolution", methods.size());
      }
      for (MethodDto method : methods) {
        appendMethod(source, method, collisions);
      }
      if (isTopLevel()) {
        if (!declaration.getMethods().isEmpty()) {
          logger.debugEndOperation("Methods added: %d", methods.size());
        }
        performanceTracker.endPhase(PHASE_METHODS);
      }
    }

    private void appendNestedTypes(JavaSource<?> source, TypeDeclarationDto declaration)
        throws CodeGenerationException {
      if (isTopLevel()) {
        performanceTracker.startPhase();
        if (!declaration.getNestedTypes().isEmpty()) {
          logger.debugStartOperation(
              "Generating %d nested type(s)", declaration.getNestedTypes().size());
        }
      }
      for (TypeDeclarationDto nested : declaration.getNestedTypes()) {
        nested
            .accept(
                new DeclarationRenderer(
                    target, (TypeHolderSource<?>) source, resolution, appendPath(nested.getName())))
            .render();
        if (isTopLevel()) {
          logger.debug("Generated nested type: %s", nested.getName());
        }
      }
      if (isTopLevel()) {
        if (!declaration.getNestedTypes().isEmpty()) {
          logger.debugEndOperation("Nested types added");
        }
        performanceTracker.endPhase(PHASE_NESTED_TYPES);
      }
    }

    private void applyTypeAnnotations(JavaSource<?> source, TypeDeclarationDto declaration) {
      if (isTopLevel()) {
        performanceTracker.startPhase();
      }
      applyAnnotations(source, declaration.getAnnotations(), collisions);
      if (isTopLevel()) {
        if (!declaration.getAnnotations().isEmpty()) {
          logger.debug("Class-level annotations added");
        }
        performanceTracker.endPhase(PHASE_CLASS_ANNOTATIONS);
      }
    }

    /**
     * Renders all members of a declaration into its source in the same order for every kind,
     * mirroring the single-class flow: metadata first, then fields, constructors, methods, nested
     * types and annotations. Kind differences are localized in small type checks; member access
     * goes through {@link JavaSignatures} so the flow itself stays kind-independent.
     */
    private JavaSource<?> renderDeclaration(JavaSource<?> source, TypeDeclarationDto declaration)
        throws CodeGenerationException {
      applyTypeMetadata(source, declaration);
      appendKindMembers(source, declaration);
      appendFields(source, declaration);
      appendConstructors(source, declaration);
      appendMethods(source, declaration);
      appendNestedTypes(source, declaration);
      applyTypeAnnotations(source, declaration);
      return source;
    }

    private void applyTypeMetadata(JavaSource<?> source, TypeDeclarationDto declaration) {
      if (isTopLevel()) {
        performanceTracker.startPhase();
      }
      applyJavadoc(source, declaration.getJavadoc(), collisions);
      if (source instanceof GenericCapableSource<?, ?> genericCapable) {
        addGenericDeclarations(genericCapable, JavaSignatures.generics(declaration), collisions);
      }
      if (source instanceof InterfaceCapableSource<?> interfaceCapable) {
        appendInterfaces(interfaceCapable, JavaSignatures.interfaces(declaration));
      }
      if (declaration instanceof ClassDeclarationDto classDeclaration
          && source instanceof JavaClassSource classSource) {
        applySuperType(classSource, classDeclaration.getSuperType(), collisions);
        classSource.setStatic(classDeclaration.isStatic());
        classSource.setFinal(classDeclaration.isFinal());
      }
      if (isTopLevel()) {
        logger.debug("Class metadata added");
        performanceTracker.endPhase(PHASE_CLASS_METADATA);
      }
    }

    /**
     * Renders the members only a specific kind has: enum constants, record components and the
     * backend rejections for records and annotation types.
     */
    private void appendKindMembers(JavaSource<?> source, TypeDeclarationDto declaration)
        throws CodeGenerationException {
      if (declaration instanceof EnumDeclarationDto enumDeclaration) {
        appendEnumConstants((JavaEnumSource) source, enumDeclaration, collisions);
      } else if (declaration instanceof RecordDeclarationDto recordDeclaration) {
        validateRecordGeneratable(recordDeclaration);
        appendRecordComponents((JavaRecordSource) source, recordDeclaration, collisions);
      } else if (declaration instanceof AnnotationTypeDeclarationDto annotationType
          && !annotationType.getConstantFields().isEmpty()) {
        throw new CodeGenerationException(
            "Roaster cannot generate annotation constants for annotation type '"
                + qualifiedName(declaration)
                + "'");
      }
    }

    @Override
    public RenderingOperation visitClass(ClassDeclarationDto declaration) {
      return () -> {
        JavaClassSource source = create(JavaClassSource.class, declaration);
        if (isTopLevel()) {
          logger.debug("JavaClassSource created");
          performanceTracker.endPhase(PHASE_CLASS_CREATION);
        }
        return renderDeclaration(source, declaration);
      };
    }

    @Override
    public RenderingOperation visitInterface(InterfaceDeclarationDto declaration) {
      return () -> renderDeclaration(create(JavaInterfaceSource.class, declaration), declaration);
    }

    @Override
    public RenderingOperation visitEnum(EnumDeclarationDto declaration) {
      return () -> renderDeclaration(create(JavaEnumSource.class, declaration), declaration);
    }

    @Override
    public RenderingOperation visitRecord(RecordDeclarationDto declaration) {
      return () -> {
        // Roaster cannot create record sources directly, so an empty record is parsed and the
        // components are added through the source API afterwards.
        JavaRecordSource parsed =
            Roaster.parse(
                JavaRecordSource.class,
                "record %s%s() {}"
                    .formatted(
                        declaration.getName(),
                        renderGenericHeader(declaration.getGenerics(), collisions)));
        JavaRecordSource source;
        if (parent == null) {
          source = parsed;
          if (StringUtils.isBlank(target.getPackageName())) {
            source.setDefaultPackage();
          } else {
            source.setPackage(target.getPackageName());
          }
          emitImports(source);
        } else {
          source = parent.addNestedType(parsed);
        }
        applyVisibility(source, declaration.getVisibility());
        return renderDeclaration(source, declaration);
      };
    }

    private void validateRecordGeneratable(RecordDeclarationDto declaration)
        throws CodeGenerationException {
      for (ConstructorDto constructor : declaration.getConstructors()) {
        if (constructor.getParameters().isEmpty()) {
          throw new CodeGenerationException(
              "Roaster cannot generate compact constructors for record '"
                  + qualifiedName(declaration)
                  + "'");
        }
      }
      if (!declaration.getStaticFields().isEmpty()) {
        throw new CodeGenerationException(
            "Roaster cannot generate static fields for record '"
                + qualifiedName(declaration)
                + "'");
      }
    }

    @Override
    public RenderingOperation visitAnnotationType(AnnotationTypeDeclarationDto declaration) {
      return () -> renderDeclaration(create(JavaAnnotationSource.class, declaration), declaration);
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
        AnnotationTypeDeclarationDto nestedType,
        CollidingSimpleNames collidingSimpleNames) {
      for (MethodDto methodDto : nestedType.getMethods()) {
        AnnotationElementSource element = annotationSource.addAnnotationElement();
        element.setName(methodDto.getMethodName());
        element.setType(
            methodDto.getReturnType() == null
                ? "void"
                : RoasterMapper.mapType(methodDto.getReturnType(), collidingSimpleNames));
        if (methodDto instanceof AnnotationElementDto annotationElement
            && annotationElement.getDefaultValue() != null) {
          element
              .getDefaultValue()
              .setLiteral(
                  RoasterMapper.mapValueExpression(
                      annotationElement.getDefaultValue(), collidingSimpleNames));
        }
        applyJavadoc(element, methodDto.getJavadoc(), collidingSimpleNames);
        applyAnnotations(element, methodDto.getAnnotations(), collidingSimpleNames);
      }
    }

    private void appendClassField(
        FieldHolderSource<?> source,
        ClassFieldDto fieldDto,
        CollidingSimpleNames collidingSimpleNames) {
      FieldSource<?> field = appendFieldContent(source, fieldDto, collidingSimpleNames);
      applyVisibility(field, fieldDto.getVisibility());
      field.setStatic(fieldDto.isStatic());
      field.setFinal(fieldDto.isFinal());
    }

    private void appendInterfaceConstant(
        FieldHolderSource<?> source,
        ClassFieldDto fieldDto,
        CollidingSimpleNames collidingSimpleNames) {
      appendFieldContent(source, fieldDto, collidingSimpleNames);
    }

    private void appendEnumConstants(
        JavaEnumSource enumSource,
        EnumDeclarationDto nestedType,
        CollidingSimpleNames collidingSimpleNames) {
      for (EnumConstantDto constant : nestedType.getConstants()) {
        EnumConstantSource constantSource = enumSource.addEnumConstant(constant.getName());
        if (!constant.getArguments().isEmpty()) {
          constantSource.setConstructorArguments(
              constant.getArguments().stream()
                  .map(argument -> RoasterMapper.mapValueExpression(argument, resolution, typePath))
                  .toArray(String[]::new));
        }
        // Constant class bodies form their own lexical scope: methods declared in them hide
        // static imports only inside the body, so rendering resolves against the extended path.
        DeclarationRenderer constantScope =
            new DeclarationRenderer(target, parent, resolution, appendPath(constant.getName()));
        for (ClassFieldDto field : constant.getFields()) {
          constantScope.appendClassField(constantSource.getBody(), field, collidingSimpleNames);
        }
        for (MethodDto method : constant.getMethods()) {
          constantScope.appendMethod(constantSource.getBody(), method, collidingSimpleNames);
        }
      }
    }

    private MethodSource<?> appendConstructor(
        MethodHolderSource<?> source,
        ConstructorDto constructor,
        List<MethodParameterDto> parameters,
        CollidingSimpleNames collidingSimpleNames) {
      MethodSource<?> method = source.addMethod();
      method.setConstructor(true);
      applyVisibility(method, constructor.getVisibility());
      for (MethodParameterDto param : parameters) {
        method.addParameter(
            RoasterMapper.mapType(param.getParameterType(), collidingSimpleNames),
            param.getParameterName());
      }
      applyJavadoc(method, constructor.getJavadoc(), collidingSimpleNames);
      applyAnnotations(method, constructor.getAnnotations(), collidingSimpleNames);
      applyCodeBlock(method, constructor.getMethodCodeDto(), collidingSimpleNames);
      return method;
    }

    /**
     * Generic safety net for method conflict resolution, preventing the code generator from
     * producing invalid output (duplicate method signatures).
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

    /**
     * Appends one method. Top-level class methods carry their declared visibility and always get a
     * body; nested and interface methods follow the nested rendering rules (default methods for
     * interface implementations, abstract methods when no implementation exists).
     */
    private void appendMethod(
        JavaSource<?> source, MethodDto methodDto, CollidingSimpleNames collidingSimpleNames) {
      MethodHolderSource<?> methodHolder = (MethodHolderSource<?>) source;
      MethodSource<?> method = createMethod(methodHolder, methodDto, collidingSimpleNames);
      boolean topLevelClass = parent == null && source instanceof JavaClassSource;
      configureMethod(
          method,
          methodDto,
          !topLevelClass,
          source instanceof JavaInterfaceSource,
          collidingSimpleNames);
      if (topLevelClass) {
        applyCodeBlock(method, methodDto.getMethodCodeDto(), collidingSimpleNames);
      } else if (methodDto.getMethodCodeDto() != null
          && StringUtils.isNotBlank(methodDto.getMethodCodeDto().getCodeFormat())) {
        method.setBody(
            RoasterMapper.resolveCodeTemplate(methodDto.getMethodCodeDto(), resolution, typePath));
      } else {
        method.setAbstract(true);
      }
    }

    private void applySuperType(
        JavaClassSource source, TypeName superType, CollidingSimpleNames collidingSimpleNames) {
      if (superType != null) {
        source.setSuperType(RoasterMapper.mapType(superType, collidingSimpleNames));
      }
    }

    private void addGenericDeclarations(
        GenericCapableSource<?, ?> source,
        List<GenericParameterDto> generics,
        CollidingSimpleNames collidingSimpleNames) {
      if (CollectionUtils.isEmpty(generics)) {
        return;
      }
      for (GenericParameterDto generic : generics) {
        TypeVariableSource<?> typeVariable = source.addTypeVariable(generic.getName());
        if (CollectionUtils.isNotEmpty(generic.getUpperBounds())) {
          typeVariable.setBounds(
              generic.getUpperBounds().stream()
                  .map(type -> RoasterMapper.mapType(type, collidingSimpleNames))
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
        JavaRecordSource recordSource,
        RecordDeclarationDto nestedType,
        CollidingSimpleNames collidingSimpleNames) {
      for (ClassFieldDto component : nestedType.getComponents()) {
        recordSource.addRecordComponent(
            RoasterMapper.mapType(component.getFieldType(), collidingSimpleNames),
            component.getFieldName());
      }
    }

    /**
     * Renders a generic type-parameter header like {@code <T extends Comparable<T>, R>} for the
     * parsed record declaration. This text is needed only because {@link JavaRecordSource} does not
     * expose a type-variable mutation API; bounds are still mapped through {@link RoasterMapper}.
     */
    private String renderGenericHeader(
        List<GenericParameterDto> genericParameters, CollidingSimpleNames collidingSimpleNames) {
      if (genericParameters.isEmpty()) {
        return "";
      }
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
                  .collect(Collectors.joining(" & ")));
        }
      }
      return header.append(">").toString();
    }

    /**
     * Structured check whether a type carries annotations anywhere in its structure (on the type
     * itself or nested in generic arguments, array elements, map arguments or enclosing types),
     * because type-use annotations force the declaration-form rendering path.
     */
    private boolean hasTypeUseAnnotations(TypeName type) {
      if (type == null) {
        return false;
      } else if (!type.getAnnotations().isEmpty()) {
        return true;
      } else if (type instanceof TypeNameNested nested) {
        return hasTypeUseAnnotations(nested.getEnclosingType());
      } else if (type instanceof TypeNameArray array) {
        return hasTypeUseAnnotations(array.getTypeOfArray());
      } else if (type instanceof TypeNameMap map) {
        return map.isParameterized()
            && (hasTypeUseAnnotations(map.getKeyType())
                || hasTypeUseAnnotations(map.getValueType()));
      } else if (type instanceof TypeNameGeneric generic) {
        return hasTypeUseAnnotations(generic.getRawType())
            || generic.getInnerTypeArguments().stream().anyMatch(this::hasTypeUseAnnotations);
      }
      return false;
    }

    /**
     * Structured check whether a type is a nested type whose enclosing owner carries generic type
     * arguments (like {@code Outer<String>.Inner}), which Roaster's parameter parser cannot split.
     */
    private boolean hasGenericOwner(TypeName type) {
      if (type instanceof TypeNameNested nested) {
        return nested.getEnclosingType() instanceof TypeNameGeneric
            || hasGenericOwner(nested.getEnclosingType());
      } else if (type instanceof TypeNameGeneric generic) {
        return hasGenericOwner(generic.getRawType())
            || generic.getInnerTypeArguments().stream().anyMatch(this::hasGenericOwner);
      }
      return false;
    }

    /**
     * Structured check whether a type, or any type nested inside it, must stay fully qualified
     * because its simple name collides with another type of the generated class.
     *
     * <p>Background: {@link RoasterMapper#mapType} already renders such types fully qualified. But
     * Roaster's {@code setType}/{@code setReturnType} normalize qualified names on their own: they
     * shorten {@code java.lang} types and imported types to the simple name. Next to an imported
     * {@code z.String}, a field declared as {@code java.lang.String} would then be written as
     * {@code String} and silently refer to {@code z.String}; the code still compiles, so the error
     * only shows at runtime. When this method returns {@code true}, the caller uses the declaration
     * form ({@code addField("type name;")} or {@code addMethod("type name();")}), which keeps the
     * qualification exactly as mapped.
     *
     * <p>The check recurses into array component types, generic raw types and type arguments,
     * wildcard bounds and the enclosing types of nested types, because a collision anywhere in the
     * type is enough to need the declaration form.
     *
     * @param type the type to check, may be {@code null} (e.g. a {@code void} return type)
     * @param collisions colliding simple names with the type that may keep the simple name
     * @return {@code true} if at least one part of the type has to be rendered fully qualified
     */
    private boolean requiresQualifiedType(TypeName type, CollidingSimpleNames collisions) {
      if (type == null) {
        return false;
      } else if (type instanceof TypeNameArray array) {
        return requiresQualifiedType(array.getTypeOfArray(), collisions);
      } else if (type instanceof TypeNameGeneric generic) {
        return requiresQualifiedType(generic.getRawType(), collisions)
            || generic.getInnerTypeArguments().stream()
                .anyMatch(argument -> requiresQualifiedType(argument, collisions));
      } else if (type instanceof TypeNameWildcard wildcard) {
        return wildcard
            .getBound()
            .map(bound -> requiresQualifiedType(bound, collisions))
            .orElse(false);
      }
      return collisions.useFullQualifiedName(type)
          || (type instanceof TypeNameNested nested
              && requiresQualifiedType(nested.getEnclosingType(), collisions));
    }

    private FieldSource<?> appendFieldContent(
        FieldHolderSource<?> source,
        ClassFieldDto fieldDto,
        CollidingSimpleNames collidingSimpleNames) {
      String typeSource = RoasterMapper.mapType(fieldDto.getFieldType(), collidingSimpleNames);
      FieldSource<?> field;
      if (hasTypeUseAnnotations(fieldDto.getFieldType())
          || requiresQualifiedType(fieldDto.getFieldType(), collidingSimpleNames)) {
        // Declaration form preserves type-use annotations and required qualification.
        field = source.addField(typeSource + " " + fieldDto.getFieldName() + ";");
      } else {
        // setType normalizes fully qualified names against imports, so a colliding type that is
        // imported renders by simple name while only the non-imported one stays qualified.
        field = source.addField();
        field.setName(fieldDto.getFieldName());
        field.setType(typeSource);
      }
      applyLiteralInitializer(field, fieldDto.getLiteralInitializer(), collidingSimpleNames);
      applyJavadoc(field, fieldDto.getJavadoc(), collidingSimpleNames);
      return field;
    }

    private void applyCodeBlock(
        MethodSource<?> method, MethodCodeDto codeDto, CollidingSimpleNames collidingSimpleNames) {
      if (!codeDto.hasCode()) {
        // If implementation is missing, an empty body needs to be set
        method.setBody("");
        return;
      }
      method.setBody(RoasterMapper.resolveCodeTemplate(codeDto, resolution, typePath));
    }

    private MethodSource<?> createMethod(
        MethodHolderSource<?> source,
        MethodDto methodDto,
        CollidingSimpleNames collidingSimpleNames) {
      String returnTypeSource =
          methodDto.getReturnType() == null
              ? "void"
              : RoasterMapper.mapType(methodDto.getReturnType(), collidingSimpleNames);
      if (hasTypeUseAnnotations(methodDto.getReturnType())
          || requiresQualifiedType(methodDto.getReturnType(), collidingSimpleNames)) {
        // Signature form preserves type-use annotations and required qualification.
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
        CollidingSimpleNames collidingSimpleNames) {
      if (nestedTypeMethod) {
        boolean hasBody =
            interfaceMethod
                && methodDto.getMethodCodeDto() != null
                && StringUtils.isNotBlank(methodDto.getMethodCodeDto().getCodeFormat());
        if (hasBody && !methodDto.isStatic()) {
          method.setDefault(true);
        } else {
          method.setPublic();
        }
        if (!interfaceMethod || hasBody) {
          method.setStatic(methodDto.isStatic());
        }
        if (!interfaceMethod) {
          method.setFinal(methodDto.isFinal());
        }
      } else {
        applyVisibility(method, methodDto.getModifier().orElse(null));
        method.setStatic(methodDto.isStatic());
        method.setFinal(methodDto.isFinal());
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

    private void applyLiteralInitializer(
        FieldSource<?> field,
        ValueExpression literalInitializer,
        CollidingSimpleNames collidingSimpleNames) {
      if (literalInitializer != null) {
        field.setLiteralInitializer(
            RoasterMapper.mapValueExpression(literalInitializer, resolution, typePath));
      }
    }

    private void applyJavadoc(
        JavaDocCapableSource<?> source,
        JavadocDto javadoc,
        CollidingSimpleNames collidingSimpleNames) {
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
        String resolvedCode = RoasterMapper.resolveCodeTemplate(codeBlock, resolution);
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
        Collection<AnnotationDto> annotations,
        CollidingSimpleNames collidingSimpleNames) {
      if (CollectionUtils.isEmpty(annotations)) {
        return;
      }
      for (AnnotationDto annotationDto : annotations) {
        TypeName type = annotationDto.getAnnotationType();
        // Use the simple name for java.lang annotations (e.g. @SuppressWarnings, @Deprecated) so
        // Roaster renders them without the java.lang prefix. Other annotations use their FQN.
        String annotationName =
            type.isInJavaLangPackage() ? type.getClassName() : type.getFullQualifiedName();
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

    private void addParameter(
        MethodSource<?> method,
        MethodParameterDto paramDto,
        boolean lastParameter,
        CollidingSimpleNames collidingSimpleNames) {
      boolean varArgs = lastParameter && paramDto.getParameterType() instanceof TypeNameArray;
      TypeName parameterType =
          varArgs
              ? ((TypeNameArray) paramDto.getParameterType()).getTypeOfArray()
              : paramDto.getParameterType();
      String typeSource = RoasterMapper.mapType(parameterType, collidingSimpleNames);
      ParameterSource<?> parameter;
      if (hasGenericOwner(parameterType)) {
        parameter = addParameterWithNestedGenerics(method, typeSource, paramDto);
      } else {
        parameter = method.addParameter(typeSource, paramDto.getParameterName());
      }
      if (varArgs) {
        parameter.setVarArgs(true);
      }
      applyAnnotations(parameter, paramDto.getAnnotations(), collidingSimpleNames);
    }

    private ParameterSource<?> addParameterWithNestedGenerics(
        MethodSource<?> method, String typeSource, MethodParameterDto paramDto) {
      String existing =
          method.getParameters().stream().map(Object::toString).collect(Collectors.joining(", "));
      String parameter = String.join(" ", typeSource, paramDto.getParameterName());
      method.setParameters(existing.isEmpty() ? parameter : String.join(", ", existing, parameter));
      return method.getParameters().get(method.getParameters().size() - 1);
    }
  }
}
