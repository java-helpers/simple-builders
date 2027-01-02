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

package org.javahelpers.codegen.util;

import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.javahelpers.codegen.GenerationSettings;
import org.javahelpers.codegen.logging.ProcessingLogger;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.method.AnnotationElementDto;
import org.javahelpers.codegen.model.method.CodeTemplateDto;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.MethodCodePlaceholder;
import org.javahelpers.codegen.model.method.MethodCodeStaticMethodReference;
import org.javahelpers.codegen.model.method.MethodCodeTypePlaceholder;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.javahelpers.codegen.util.DeclaredMemberCollisionAnalyzer.DeclaredMembers;

/**
 * Collects the imports of one generated compilation unit and resolves how references must render
 * against them.
 *
 * <p>User-declared imports on the compilation unit are untouchable facts: never suppressed, never
 * dropped, always winning their simple or member name. When they conflict with each other, the
 * generated code keeps them as-is and the compiler shows the user the conflict — collision
 * resolution exists for the auto-detected imports of type usages and static method references,
 * which must adapt to the bindings the user's imports create: exact user imports beat wildcards per
 * Java precedence, same-package types precede on-demand types, and only then the sorted-first
 * deterministic fallback applies.
 *
 * <p>The collector works in two stages, reflected in the structure of this class:
 *
 * <ol>
 *   <li><b>Collection</b> — walking declarations and code ({@link #collectImports} and the {@code
 *       add*} methods), with one shared traversal collecting import candidates from types,
 *       annotations and annotation member values.
 *   <li><b>Resolution</b> — the terminal collision analysis ({@link #generateImportResolution}):
 *       winner selection, removal of losing exact static imports and computation of the {@link
 *       ImportResolution} backends render against.
 * </ol>
 */
public class ImportCollector {

  // The two structures of the two-level model: user declarations are untouchable facts,
  // everything the collection detects itself adapts to them. Resolution reads both.
  private final Set<ImportStatement> declaredImports = new LinkedHashSet<>();
  private final Set<ImportStatement> autoDetectedImports = new LinkedHashSet<>();

  private final TypeName currentType;
  private final Set<String> starTypePackages = new LinkedHashSet<>();
  // Used star-import types must be remembered for collision detection: they occupy their simple
  // name although no exact import is emitted for them.
  private final Set<TypeName> starCoveredTypeUsages = new LinkedHashSet<>();

  private final ProcessingLogger logger;
  private final GenerationSettings settings;

  // Usage sites are load-bearing for import minimality: whether a hidden member's owner type
  // needs a fallback import depends on whether a usage is actually located inside a hidden
  // scope — usages in outer scopes keep binding the unqualified member and need no owner import.
  private final List<StaticMethodUsage> staticMethodUsages = new ArrayList<>();
  // Everything the compilation unit declares itself: the base of hiding and shadowing
  // processing. The type index is derived once because resolution looks it up per simple name.
  private DeclaredMembers declaredMembers;

  private ImportResolution resolution;

  /**
   * Creates a new ImportCollector for the specified type with debug diagnostics.
   *
   * @param currentType the type of the class being generated
   * @param logger logger receiving debug output for removed or ineffective imports (not null)
   */
  public ImportCollector(TypeName currentType, ProcessingLogger logger) {
    this(currentType, logger, GenerationSettings.DEFAULT);
  }

  /**
   * Creates a new ImportCollector for the specified type with debug diagnostics.
   *
   * @param currentType the type of the class being generated
   * @param logger the logger for debug diagnostics
   * @param settings generation-wide settings; with automatic import creation disabled only
   *     user-declared imports of the compilation unit are emitted and every other type or static
   *     member reference renders qualified — the escape hatch when automatic import creation
   *     misbehaves
   */
  public ImportCollector(
      TypeName currentType, ProcessingLogger logger, GenerationSettings settings) {
    this.currentType = requireNonNull(currentType, "currentType cannot be null");
    this.logger = requireNonNull(logger, "logger cannot be null");
    this.settings = settings;
    this.declaredMembers = DeclaredMembers.empty(currentType.getPackageName());
  }

  // ===== stage 1: collection — declarations, code and types to import candidates =====

  /** Collects imports recursively from the compilation unit and its declarations. */
  public ImportCollector collectImports(GenerationTargetDto target) {
    // One pass dispatching user declarations like addToCandidates does for the collected ones:
    // exact type and static imports are the first level of collision resolution — an exact import
    // beats every wildcard per Java precedence and every auto-collected candidate per
    // deliberateness, so their binding can never be reassigned — while star type imports suppress
    // redundant exact imports of their package.
    target.getImports().forEach(this::categorizeUserImport);
    declaredMembers = DeclaredMemberCollisionAnalyzer.scan(target);
    if (!settings.autoImports()) {
      // No autodetection, nothing to collect: usages never become import candidates, and the
      // declared-member scan above already carries everything hiding and shadowing need — both
      // are javac semantics applying to user-declared imports exactly as to detected ones.
      return this;
    }
    TypePath basePath = TypePath.base(target.getDeclaration().getName());
    collectDeclarationImports(
        target.getDeclaration(), Collections.newSetFromMap(new IdentityHashMap<>()), basePath);
    return this;
  }

  private void collectDeclarationImports(
      TypeDeclarationDto declaration, Set<TypeDeclarationDto> visited, TypePath typePath) {
    if (!visited.add(declaration)) {
      return;
    }
    JavaSignatures.javadoc(declaration).ifPresent(javadoc -> addJavadocImports(javadoc, typePath));
    JavaSignatures.generics(declaration)
        .forEach(generic -> generic.getUpperBounds().forEach(this::addTypeImports));
    JavaSignatures.interfaces(declaration).forEach(this::addInterfaceImports);
    JavaSignatures.annotations(declaration).forEach(this::addAnnotationImports);
    JavaSignatures.superType(declaration).ifPresent(this::addTypeImports);
    JavaSignatures.enumValueExpressions(declaration)
        .forEach(expression -> addExpressionImports(expression, typePath));

    JavaSignatures.fields(declaration).forEach(field -> addFieldImports(field, typePath));
    JavaSignatures.constructors(declaration)
        .forEach(constructor -> addConstructorImports(constructor, typePath));
    JavaSignatures.methods(declaration).forEach(method -> addMethodImports(method, typePath));
    JavaSignatures.nestedTypes(declaration)
        .forEach(
            child ->
                collectDeclarationImports(
                    child, visited, TypePath.extend(typePath, child.getName())));
  }

  /**
   * Adds imports for a method parameter.
   *
   * @param parameter the parameter to add imports for
   */
  public ImportCollector addParameterImports(MethodParameterDto parameter) {
    addTypeImports(parameter.getParameterType());
    parameter.getAnnotations().forEach(this::addAnnotationImports);
    return this;
  }

  /**
   * Adds imports for an interface.
   *
   * @param interfaceName the interface to add imports for
   */
  public ImportCollector addInterfaceImports(InterfaceName interfaceName) {
    TypeName interfaceType =
        new TypeName(interfaceName.getPackageName(), interfaceName.getSimpleName());
    addTypeImports(interfaceType);
    interfaceName.getAnnotations().forEach(this::addAnnotationImports);
    interfaceName.getTypeParameters().forEach(this::addTypeImports);
    return this;
  }

  /**
   * Adds imports for a method's body and components.
   *
   * @param method the method to add imports for
   */
  public ImportCollector addMethodImports(MethodDto method) {
    return addMethodImports(method, TypePath.empty());
  }

  private ImportCollector addMethodImports(MethodDto method, TypePath typePath) {
    addJavadocImports(method.getJavadoc(), typePath);
    if (method.getReturnType() != null) {
      addTypeImports(method.getReturnType());
    }
    method
        .getGenericParameters()
        .forEach(generic -> generic.getUpperBounds().forEach(this::addTypeImports));
    method.getAnnotations().forEach(annotation -> addAnnotationImports(annotation, typePath));
    method.getParameters().forEach(this::addParameterImports);
    if (method instanceof AnnotationElementDto element) {
      addExpressionImports(element.getDefaultValue(), typePath);
    }
    addCodeImports(method.getMethodCodeDto(), typePath);
    return this;
  }

  /**
   * Adds imports required by a field: its type, additional type imports and initializer expression.
   *
   * @param field the field to analyze
   */
  private void addFieldImports(ClassFieldDto field, TypePath typePath) {
    addJavadocImports(field.getJavadoc(), typePath);
    field.getAnnotations().forEach(annotation -> addAnnotationImports(annotation, typePath));
    addTypeImports(field.getFieldType());
    addExpressionImports(field.getLiteralInitializer(), typePath);
  }

  /**
   * Adds imports required by a constructor: parameters, annotations and method code.
   *
   * @param constructor the constructor to analyze
   */
  private void addConstructorImports(ConstructorDto constructor, TypePath typePath) {
    addJavadocImports(constructor.getJavadoc(), typePath);
    constructor.getParameters().forEach(this::addParameterImports);
    constructor.getAnnotations().forEach(annotation -> addAnnotationImports(annotation, typePath));
    addCodeImports(constructor.getMethodCodeDto(), typePath);
  }

  /**
   * Adds imports carried by a code template: the types of its typed code arguments. Method bodies,
   * constructor bodies and template initializer expressions all share this shape through {@link
   * CodeTemplateDto}.
   *
   * @param code the code template to analyze, may be null
   */
  private void addCodeImports(CodeTemplateDto code, TypePath typePath) {
    if (code == null) {
      return;
    }
    for (MethodCodePlaceholder<?> argument : code.getCodeArguments()) {
      if (argument instanceof MethodCodeTypePlaceholder typePlaceholder) {
        addTypeImports(typePlaceholder.getValue());
      } else if (argument instanceof MethodCodeStaticMethodReference staticMethodReference) {
        staticMethodUsages.add(
            new StaticMethodUsage(
                staticMethodReference.getValue(), staticMethodReference.getMethodName(), typePath));
      }
    }
  }

  private void addJavadocImports(JavadocDto javadoc, TypePath typePath) {
    if (javadoc == null) {
      return;
    }
    addCodeImports(javadoc.getExampleUsageCodeBlock(), typePath);
  }

  private void addExpressionImports(ValueExpression expression, TypePath typePath) {
    if (expression == null) {
      return;
    }
    addTypeImports(expression.getReferencedType());
    if (expression.getAnnotation() != null) {
      addAnnotationImports(expression.getAnnotation(), typePath);
    }
    // array-valued annotation members carry their element expressions; each element recurses
    // through the same expression import logic
    expression.getElements().forEach(element -> addExpressionImports(element, typePath));
    addCodeImports(expression.getTemplate(), typePath);
  }

  private void addAnnotationImports(AnnotationDto annotation) {
    addAnnotationImports(annotation, TypePath.empty());
  }

  private void addAnnotationImports(AnnotationDto annotation, TypePath typePath) {
    addTypeImports(annotation.getAnnotationType());
    annotation
        .getMembers()
        .values()
        .forEach(expression -> addExpressionImports(expression, typePath));
  }

  /**
   * Collects import candidates from a type's structure, annotations and annotation member values.
   * Filtering and collision analysis happen only during resolution.
   *
   * @param type the type to visit, may be null
   */
  private void addTypeImports(TypeName type) {
    if (type == null) {
      return;
    }
    type.getAnnotations().forEach(this::addAnnotationImports);
    if (type instanceof TypeNameWildcard wildcard) {
      wildcard.getBound().ifPresent(this::addTypeImports);
    } else if (type instanceof TypeNameArray arrayType) {
      addTypeImports(arrayType.getTypeOfArray());
    } else if (type instanceof TypeNameGeneric genericType) {
      addTypeImports(genericType.getRawType());
      genericType.getInnerTypeArguments().forEach(this::addTypeImports);
    } else if (type instanceof TypeNameNested nestedType) {
      collectEnclosingTypeArguments(nestedType.getEnclosingType());
      addAutoCollectedTypeImport(rawNestedType(nestedType));
    } else if (!(type instanceof TypeNamePrimitive || type instanceof TypeNameVariable)) {
      addAutoCollectedTypeImport(type);
    }
  }

  /**
   * Collects imports for type arguments on the enclosing type chain of a nested type: {@code
   * Outer<File>.Inner} imports {@code File} even though only the raw nested type is imported
   * itself.
   */
  private void collectEnclosingTypeArguments(TypeName type) {
    if (type instanceof TypeNameGeneric genericType) {
      genericType.getInnerTypeArguments().forEach(this::addTypeImports);
      collectEnclosingTypeArguments(genericType.getRawType());
    } else if (type instanceof TypeNameNested nestedType) {
      collectEnclosingTypeArguments(nestedType.getEnclosingType());
    }
  }

  private static TypeNameNested rawNestedType(TypeNameNested type) {
    return new TypeNameNested(rawOwnerType(type.getEnclosingType()), type.getSimpleName());
  }

  private static TypeName rawOwnerType(TypeName type) {
    if (type instanceof TypeNameGeneric genericType) {
      return rawOwnerType(genericType.getRawType());
    } else if (type instanceof TypeNameNested nestedType) {
      return rawNestedType(nestedType);
    } else {
      return type;
    }
  }

  private void categorizeUserImport(ImportStatement importStatement) {
    if (importStatement == null) {
      return;
    }
    if (importStatement instanceof RegularImport regularImport && regularImport.isWildcard()) {
      starTypePackages.add(regularImport.getType().getPackageName());
    }
    declaredImports.add(importStatement);
  }

  /**
   * Keeps candidates, including same-package and java.lang usages needed for collision analysis.
   */
  private void addImport(ImportStatement importStatement) {
    if (importStatement == null) {
      return;
    }
    autoDetectedImports.add(importStatement);
  }

  // Type usages collected from the model never need an exact import when a star type import
  // covers the package: the simple name is referenceable through the star import anyway.
  // Star packages are pre-registered from the compilation unit before collection starts, so
  // suppression can happen right here. Explicitly given imports stay untouched — they may be
  // the user's deliberate disambiguation between packages whose contents are unknown without
  // host information.
  private void addAutoCollectedTypeImport(TypeName type) {
    if (starTypePackages.contains(type.getPackageName())) {
      // No exact import is needed — the simple name binds through the star import. The usage is
      // still a collision participant: it occupies the simple name, so a competing same-named
      // type can neither be exact-imported nor render simple itself.
      starCoveredTypeUsages.add(type);
      return;
    }
    addImport(new RegularImport(type));
  }

  /**
   * Determines if a regular import is unnecessary in the generated type's package.
   *
   * @param importStatement the import to check
   * @return true if the import should be skipped
   */
  private boolean shouldSkipImport(RegularImport importStatement) {
    String fqn = importStatement.getFullyQualifiedName();

    if (StringUtils.isBlank(fqn)) {
      return true;
    }

    // For regular imports, skip if in exact same package or java.lang (per Java rules).
    // Nested types still need an import when their innermost simple name is used.
    if (!importStatement.getType().isNestedType()) {
      // Skip if it's in the exact same package (but not sub-packages) - Java doesn't require
      // imports for same-package classes
      if (Strings.CI.equals(importStatement.getPackageName(), currentType.getPackageName())) {
        return true;
      }

      // Skip java.lang package (auto-imported), but NOT subpackages like java.lang.annotation
      if (Strings.CI.equals(importStatement.getPackageName(), "java.lang")) {
        return true;
      }
    }

    return false;
  }

  // ===== stage 2: resolution — collision analysis and rendering decisions =====

  /**
   * Returns the explicit rendering resolution for the collected compilation unit.
   *
   * <p>This is the terminal operation of the collector: the resolution is computed once from the
   * collected state and memoized, so collection must be finished before the first call.
   *
   * @return import binding and rendering resolution
   */
  public ImportResolution generateImportResolution() {
    if (resolution == null) {
      resolution = resolveImports();
    }
    return resolution;
  }

  /**
   * Computes the resolution as a linear pipeline over the collected state: winner selection for
   * exact static imports, fallback owner imports for the losers and collision computation for type
   * simple names.
   */
  private ImportResolution resolveImports() {
    ImportCategories userImports = ImportCategories.split(declaredImports);
    Set<ImportStatement> undeclaredImports = new LinkedHashSet<>(autoDetectedImports);
    // static method references are auto-recognized through their usages: each usage is a candidate
    // exact static import, entering winner selection like any auto-detected import
    for (StaticMethodUsage usage : staticMethodUsages) {
      undeclaredImports.add(new StaticImport(usage.owner(), usage.memberName()));
    }
    undeclaredImports.removeAll(declaredImports);
    ImportCategories candidates = ImportCategories.split(undeclaredImports);

    // 1. Keep one exact owner per member so unqualified calls have a deterministic binding.
    Map<String, String> exactOwners = selectExactStaticWinners(candidates, userImports);
    Set<StaticImport> removedStaticImports = removeLosingStaticCandidates(candidates, exactOwners);

    // 1b. A method declared at the root of the generated type hides a same-named static-imported
    // member in every scope of the compilation unit, so an auto-collected exact import of it can
    // never bind: drop it like a collision loser. User-declared imports stay untouched — they are
    // facts of the compilation unit, however ineffective.
    Set<String> rootHiddenMembers =
        declaredMembers.methods().stream()
            .filter(method -> method.declarationPath().typeNames().size() == 1)
            .map(DeclaredMemberCollisionAnalyzer.DeclaredMethod::name)
            .collect(Collectors.toSet());
    Set<StaticImport> rootHiddenImports =
        candidates.exactStaticImports().stream()
            .filter(staticImport -> rootHiddenMembers.contains(staticImport.getMemberName()))
            .collect(Collectors.toCollection(LinkedHashSet::new));
    candidates.exactStaticImports().removeAll(rootHiddenImports);
    removedStaticImports.addAll(rootHiddenImports);

    // 2. Losing static references need owner imports when their owner names remain unambiguous.
    Map<TypeName, Set<RegularImport>> fallbackImports =
        collectFallbackOwnerImports(removedStaticImports);

    // 3. Winners stay effective for outer scopes, but references inside scopes hidden by a
    // declared method render owner-qualified, so their owner must be importable as well. Only
    // usages actually located inside a hidden scope force the fallback owner import.
    for (StaticMethodUsage usage : staticMethodUsages) {
      boolean hiddenInUsageScope =
          declaredMembers.methods().stream()
              .anyMatch(
                  method ->
                      method.name().equals(usage.memberName())
                          && method.hidesIn(usage.usageTypePath()));
      if (hiddenInUsageScope) {
        fallbackImports.computeIfAbsent(
            usage.owner(),
            owner -> {
              ImportCollector ownerCollector = new ImportCollector(currentType, logger);
              ownerCollector.addTypeImports(owner);
              return ownerCollector.autoDetectedImports.stream()
                  .filter(RegularImport.class::isInstance)
                  .map(RegularImport.class::cast)
                  .collect(Collectors.toCollection(LinkedHashSet::new));
            });
      }
    }

    // 4. Count all fallback owners first so competing owners cannot each appear unique.
    // Star-covered usages take part as occupants of their simple name, although they are
    // never exact-imported themselves.
    Map<String, Set<String>> typesBySimpleName =
        collectTypeUsages(candidates, userImports, fallbackImports);
    addImportableFallbackOwners(candidates, userImports, fallbackImports, typesBySimpleName);

    // 5. Resolve declared, implicit and eligible exact type names before removing losing
    // candidates.
    Set<RegularImport> eligibleCandidates =
        candidates.allRegularImports().stream()
            .filter(candidate -> !shouldSkipImport(candidate))
            .collect(Collectors.toCollection(LinkedHashSet::new));
    CollidingSimpleNames collisions =
        computeCollidingSimpleNames(
            eligibleCandidates, userImports, typesBySimpleName, starCoveredTypeUsages);
    Set<RegularImport> removedTypeImports =
        removeCollidingTypeCandidates(eligibleCandidates, collisions);

    // 6. Log after all decisions so diagnostics name the actual replacement rendering.
    Set<ImportStatement> effectiveImports = new LinkedHashSet<>(userImports.exactStaticImports());
    effectiveImports.addAll(userImports.starStaticImports());
    userImports.allRegularImports().stream()
        .filter(userImport -> !shouldSkipImport(userImport))
        .forEach(effectiveImports::add);
    effectiveImports.addAll(candidates.exactStaticImports());
    effectiveImports.addAll(candidates.starStaticImports());
    effectiveImports.addAll(eligibleCandidates);
    ImportResolution result =
        new ImportResolution(
            sortImports(effectiveImports),
            collisions,
            declaredMembers,
            ImportCategories.split(effectiveImports));
    logRemovedImports(removedStaticImports, removedTypeImports, rootHiddenImports, result);
    return result;
  }

  private static Map<String, String> selectExactStaticWinners(
      ImportCategories candidates, ImportCategories userImports) {
    Map<String, String> exactOwners = new LinkedHashMap<>();
    // Same two levels as for types: a user-declared exact static import binds its member name
    // before any auto-detected import of the same member can.
    userImports
        .exactStaticImports()
        .forEach(
            staticImport ->
                exactOwners.putIfAbsent(
                    staticImport.getMemberName(), staticImport.getType().getRawQualifiedName()));
    for (StaticImport staticImport : candidates.exactStaticImports()) {
      exactOwners.putIfAbsent(
          staticImport.getMemberName(), staticImport.getType().getRawQualifiedName());
    }
    return exactOwners;
  }

  private static Set<StaticImport> removeLosingStaticCandidates(
      ImportCategories candidates, Map<String, String> exactOwners) {
    Set<StaticImport> removedStaticImports = new LinkedHashSet<>();
    for (StaticImport staticImport : candidates.exactStaticImports()) {
      if (!staticImport
          .getType()
          .getRawQualifiedName()
          .equals(exactOwners.get(staticImport.getMemberName()))) {
        removedStaticImports.add(staticImport);
      }
    }
    candidates.exactStaticImports().removeAll(removedStaticImports);
    return removedStaticImports;
  }

  private Map<TypeName, Set<RegularImport>> collectFallbackOwnerImports(
      Set<StaticImport> removedStaticImports) {
    Map<TypeName, Set<RegularImport>> fallbackImports = new LinkedHashMap<>();
    for (StaticImport removed : removedStaticImports) {
      fallbackImports.computeIfAbsent(
          removed.getType(),
          owner -> {
            ImportCollector ownerCollector = new ImportCollector(currentType, logger);
            ownerCollector.addTypeImports(owner);
            return ownerCollector.autoDetectedImports.stream()
                .filter(RegularImport.class::isInstance)
                .map(RegularImport.class::cast)
                .collect(Collectors.toCollection(LinkedHashSet::new));
          });
    }
    return fallbackImports;
  }

  private Map<String, Set<String>> collectTypeUsages(
      ImportCategories candidates,
      ImportCategories userImports,
      Map<TypeName, Set<RegularImport>> fallbackImports) {
    Set<RegularImport> usages = new LinkedHashSet<>(userImports.exactRegularImports());
    usages.addAll(candidates.exactRegularImports());
    starCoveredTypeUsages.stream().map(RegularImport::new).forEach(usages::add);
    fallbackImports.values().forEach(usages::addAll);
    Map<String, Set<String>> indexed = indexTypeUsages(usages);
    declaredMembers
        .typesBySimpleName()
        .forEach(
            (simpleName, type) ->
                indexed
                    .computeIfAbsent(simpleName, key -> new LinkedHashSet<>())
                    .add(type.getRawQualifiedName()));
    return indexed;
  }

  private static void addImportableFallbackOwners(
      ImportCategories candidates,
      ImportCategories userImports,
      Map<TypeName, Set<RegularImport>> fallbackImports,
      Map<String, Set<String>> typesBySimpleName) {
    fallbackImports.forEach(
        (owner, ownerImports) -> {
          if (typesBySimpleName.get(owner.getSimpleName()).size() == 1) {
            Set<RegularImport> autoImports = new LinkedHashSet<>(ownerImports);
            autoImports.removeAll(userImports.exactRegularImports());
            candidates.exactRegularImports().addAll(autoImports);
          }
        });
  }

  private static Set<RegularImport> removeCollidingTypeCandidates(
      Set<RegularImport> eligibleCandidates, CollidingSimpleNames collisions) {
    Set<RegularImport> removedTypeImports = new LinkedHashSet<>();
    for (RegularImport regularImport : eligibleCandidates) {
      if (collisions.isFullyQualified(regularImport.getType())) {
        removedTypeImports.add(regularImport);
      }
    }
    eligibleCandidates.removeAll(removedTypeImports);
    return removedTypeImports;
  }

  /**
   * Explains the final rendering after both static-member and owner-type collisions are resolved.
   */
  private void logRemovedImports(
      Set<StaticImport> staticImports,
      Set<RegularImport> typeImports,
      Set<StaticImport> rootHiddenImports,
      ImportResolution result) {
    for (StaticImport removed : staticImports) {
      TypeName owner = removed.getType();
      boolean fullyQualified = result.isFullyQualified(owner);
      String ownerName = fullyQualified ? owner.getRawQualifiedName() : owner.getSimpleName();
      if (rootHiddenImports.contains(removed)) {
        logger.debug(
            "Dropping import static %s: member '%s' is hidden by a method declared in the"
                + " generated type in every scope; rendering %s as %s.%s()",
            removed.getFullyQualifiedName(),
            removed.getMemberName(),
            fullyQualified ? "fully qualified" : "owner-qualified",
            ownerName,
            removed.getMemberName());
      } else {
        logger.debug(
            "Dropping import static %s: another exact owner wins member '%s' in sorted order;"
                + " rendering %s as %s.%s()",
            removed.getFullyQualifiedName(),
            removed.getMemberName(),
            fullyQualified ? "fully qualified" : "owner-qualified",
            ownerName,
            removed.getMemberName());
      }
    }
    for (RegularImport removed : typeImports) {
      logger.debug(
          "Dropping import %s: another type wins simple name '%s' in sorted order; rendering fully"
              + " qualified as %s",
          removed.getFullyQualifiedName(),
          removed.getType().getSimpleName(),
          removed.getFullyQualifiedName());
    }
  }

  /**
   * Computes the simple type names used with more than one distinct qualified name, together with
   * the winner metadata: declared exact imports precede same-package and on-demand types, then
   * sorted eligible exact imports. Ambiguous on-demand types have no winner.
   */
  private CollidingSimpleNames computeCollidingSimpleNames(
      Set<RegularImport> eligibleCandidates,
      ImportCategories userImports,
      Map<String, Set<String>> typesBySimpleName,
      Set<TypeName> starCoveredUsages) {
    CollidingSimpleNames result = new CollidingSimpleNames();
    List<RegularImport> sortedImports =
        eligibleCandidates.stream()
            .filter(candidate -> !candidate.isWildcard())
            .sorted(Comparator.comparing(ImportStatement::getFullyQualifiedName))
            .toList();
    typesBySimpleName.forEach(
        (simpleName, qualifiedNames) -> {
          if (qualifiedNames.size() > 1) {
            result.addCollision(simpleName);
            selectCollisionWinner(
                    simpleName, qualifiedNames, userImports, starCoveredUsages, sortedImports)
                .ifPresent(name -> result.addWinner(simpleName, name));
          }
        });
    return result;
  }

  private Optional<String> selectCollisionWinner(
      String simpleName,
      Set<String> qualifiedNames,
      ImportCategories userImports,
      Set<TypeName> starCoveredUsages,
      List<RegularImport> sortedImports) {
    Optional<String> declaredWinner =
        Optional.ofNullable(declaredMembers.typesBySimpleName().get(simpleName))
            .map(TypeName::getRawQualifiedName);
    if (declaredWinner.isPresent()) {
      return declaredWinner;
    }
    String samePackageName =
        StringUtils.isBlank(currentType.getPackageName())
            ? simpleName
            : currentType.getPackageName() + "." + simpleName;
    Optional<String> winner =
        userImports.exactRegularImports().stream()
            .filter(value -> value.getSimpleTypeName().equals(simpleName))
            .map(ImportStatement::getFullyQualifiedName)
            .min(Comparator.naturalOrder())
            .or(() -> qualifiedNames.stream().filter(samePackageName::equals).findFirst());
    if (winner.isPresent()) {
      return winner;
    }
    String javaLangName = "java.lang." + simpleName;
    Optional<String> starWinner =
        starCoveredUsages.stream()
            .filter(usage -> usage.getSimpleName().equals(simpleName))
            .map(TypeName::getRawQualifiedName)
            .filter(name -> !name.equals(javaLangName))
            .min(Comparator.naturalOrder());
    boolean hasJavaLangType = qualifiedNames.contains(javaLangName);
    // java.lang and an explicit on-demand scope have equal precedence.
    if (hasJavaLangType && starWinner.isPresent()) {
      return Optional.empty();
    }
    return hasJavaLangType
        ? Optional.of(javaLangName)
        : starWinner.or(
            () ->
                findRegularImportBySimpleName(sortedImports, simpleName)
                    .map(ImportStatement::getFullyQualifiedName));
  }

  /**
   * Finds the first regular import whose innermost simple type name matches, in sorted import order
   * — the deterministic winner of a simple-name collision.
   *
   * @param imports import candidates, sorted
   * @param simpleName innermost simple type name to look up
   * @return the matching regular import, or empty if no regular import carries that simple name
   */
  private static Optional<RegularImport> findRegularImportBySimpleName(
      List<RegularImport> imports, String simpleName) {
    return imports.stream()
        .filter(value -> value.getType().getSimpleName().equals(simpleName))
        .findFirst();
  }

  /**
   * Indexes the exact (non-wildcard) type imports by their simple type name, so collision detection
   * can find all distinct qualified types competing for the same simple name.
   *
   * @param imports regular imports of the compilation unit
   * @return simple type name to the set of distinct qualified names using it, in encounter order
   */
  private static Map<String, Set<String>> indexTypeUsages(Set<RegularImport> imports) {
    return imports.stream()
        .collect(
            Collectors.groupingBy(
                RegularImport::getSimpleTypeName,
                LinkedHashMap::new,
                Collectors.mapping(
                    value -> value.getType().getRawQualifiedName(),
                    Collectors.toCollection(LinkedHashSet::new))));
  }

  // ===== shared helpers =====

  static Set<ImportStatement> sortImports(Set<ImportStatement> values) {
    Comparator<ImportStatement> staticFirstComparator =
        Comparator.comparing(ImportStatement::isStatic).reversed();
    Comparator<ImportStatement> alphabeticalComparator =
        Comparator.comparing(ImportStatement::getFullyQualifiedName);

    return values.stream()
        .sorted(staticFirstComparator.thenComparing(alphabeticalComparator))
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  /**
   * Simple-name collisions with metadata about the one type that may keep using the simple name. At
   * most one type can win the imported simple name; all other colliding types must be rendered
   * fully qualified. Declared exact imports precede same-package and unambiguous on-demand types,
   * then sorted eligible exact imports; without a winner, every colliding type is qualified.
   */
  public static final class CollidingSimpleNames {
    private final Set<String> simpleNames = new LinkedHashSet<>();
    private final Map<String, String> winningTypes = new LinkedHashMap<>();

    /** Creates an empty collision result. */
    private CollidingSimpleNames() {}

    /**
     * Creates a copy of the given collision result, carrying the same simple names and winner
     * metadata.
     *
     * @param source the collision result to copy
     */
    CollidingSimpleNames(CollidingSimpleNames source) {
      simpleNames.addAll(source.simpleNames);
      winningTypes.putAll(source.winningTypes);
    }

    private void addWinner(String simpleName, String qualifiedName) {
      winningTypes.put(simpleName, qualifiedName);
    }

    /** Records a colliding simple name without assigning an imported winner. */
    private void addCollision(String simpleName) {
      simpleNames.add(simpleName);
    }

    public Set<String> getSimpleNames() {
      return Set.copyOf(simpleNames);
    }

    /**
     * Whether the given type must be referenced by its full qualified name because its simple name
     * collides and the type does not win the collision.
     *
     * @param type type to check
     * @return true when full qualification is required
     */
    public boolean isFullyQualified(TypeName type) {
      return isFullyQualified(type.getSimpleName(), type.getRawQualifiedName());
    }

    public boolean isFullyQualified(String simpleName, String qualifiedName) {
      return simpleNames.contains(simpleName)
          && !Objects.equals(winningTypes.get(simpleName), qualifiedName);
    }
  }

  /** A static method usage with the lexical type path of its usage site, outermost type first. */
  private record StaticMethodUsage(TypeName owner, String memberName, TypePath usageTypePath) {}
}
