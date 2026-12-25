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

import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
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
import org.javahelpers.codegen.ImportMemberLookup;
import org.javahelpers.codegen.ImportTypeLookup;
import org.javahelpers.codegen.logging.ProcessingLogger;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDto;
import org.javahelpers.codegen.model.declaration.EnumDeclarationDto;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.imports.TypeImportOnDemand;
import org.javahelpers.codegen.model.method.AnnotationElementDto;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.MethodCodePlaceholder;
import org.javahelpers.codegen.model.method.MethodCodeTypePlaceholder;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.type.EnumConstantDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.javahelpers.codegen.model.type.TypeNameWildcard;

/**
 * Utility class for collecting, deduplicating, and sorting imports for generated classes.
 *
 * <p>This class centralizes all import-related logic that was previously scattered throughout
 * RoasterCodeGenerator, providing a clean and consistent approach to import management.
 *
 * <p>Uses {@link ImportStatement} objects internally to represent both regular and static imports,
 * providing type safety and eliminating string-based import handling.
 */
public class ImportCollector {

  private final Set<ImportStatement> imports = new LinkedHashSet<>();

  private final Map<String, Set<String>> typeUsageBySimpleName = new LinkedHashMap<>();

  private final TypeName currentType;

  private final ProcessingLogger logger;

  private final ImportMemberLookup memberLookup;

  private final ImportTypeLookup typeLookup;

  private Set<DeclaredMemberCollisionAnalyzer.DeclaredMethod> declaredMethods = Set.of();

  /**
   * Creates a new ImportCollector for the specified type.
   *
   * @param currentType the type of the class being generated
   */
  public ImportCollector(TypeName currentType) {
    this(currentType, null);
  }

  /**
   * Creates a new ImportCollector for the specified type with debug diagnostics.
   *
   * @param currentType the type of the class being generated
   * @param logger logger receiving debug output for dropped or ineffective imports, may be null
   */
  public ImportCollector(TypeName currentType, ProcessingLogger logger) {
    this(currentType, logger, ImportMemberLookup.unavailable(), ImportTypeLookup.unavailable());
  }

  /**
   * Creates a new ImportCollector with debug diagnostics and host-backed member lookup.
   *
   * @param currentType the type of the class being generated
   * @param logger logger receiving debug output for dropped or ineffective imports, may be null
   * @param memberLookup host lookup for static members exposed through wildcard imports
   */
  public ImportCollector(
      TypeName currentType, ProcessingLogger logger, ImportMemberLookup memberLookup) {
    this(currentType, logger, memberLookup, ImportTypeLookup.unavailable());
  }

  /**
   * Creates a new ImportCollector with debug diagnostics and host-backed member and type lookup.
   *
   * @param currentType the type of the class being generated
   * @param logger logger receiving debug output for dropped or ineffective imports, may be null
   * @param memberLookup host lookup for static members exposed through wildcard imports
   * @param typeLookup host lookup for types exposed through type-import-on-demand
   */
  public ImportCollector(
      TypeName currentType,
      ProcessingLogger logger,
      ImportMemberLookup memberLookup,
      ImportTypeLookup typeLookup) {
    this.currentType = currentType;
    this.logger = logger;
    this.memberLookup = memberLookup;
    this.typeLookup = typeLookup;
  }

  /**
   * Adds imports for a type.
   *
   * @param type the type to add imports for
   */
  public ImportCollector addTypeImports(TypeName type) {
    if (type == null || type instanceof TypeNamePrimitive || type instanceof TypeNameVariable) {
      return this;
    }

    // Add type annotation imports
    type.getAnnotations().forEach(this::addAnnotationImports);

    // Adding the type
    addImport(type);

    return this;
  }

  /**
   * Adds imports for an annotation.
   *
   * @param annotation the annotation to add imports for
   */
  public ImportCollector addAnnotationImports(AnnotationDto annotation) {
    if (annotation.getAnnotationType() != null) {
      addTypeImports(annotation.getAnnotationType());
    }
    for (ValueExpression member : annotation.getMembers().values()) {
      if (member.getReferencedType() != null) {
        addTypeImports(member.getReferencedType());
      }
      if (member.getAnnotation() != null) {
        // nested annotations carry their own annotation type and typed members
        addAnnotationImports(member.getAnnotation());
      }
    }
    return this;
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
    // Create a TypeName from the interface's package and simple name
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
    if (method.getReturnType() != null) {
      addTypeImports(method.getReturnType());
    }

    // Add generic parameter imports
    method
        .getGenericParameters()
        .forEach(generic -> generic.getUpperBounds().forEach(this::addTypeImports));

    // Add code block imports
    method.getMethodCodeDto().getCodeBlockImports().forEach(this::addImport);

    // Add annotation imports
    method.getAnnotations().forEach(this::addAnnotationImports);

    // Add parameter imports
    method.getParameters().forEach(this::addParameterImports);

    if (method instanceof AnnotationElementDto element) {
      addExpressionImports(element.getDefaultValue());
    }

    // Add body argument imports
    addBodyImports(method);

    return this;
  }

  private void collectDeclarationImports(
      TypeDeclarationDto declaration, Set<TypeDeclarationDto> visited) {
    collectDeclarationImports(declaration, visited, List.of(declaration.getName()));
  }

  private void collectDeclarationImports(
      TypeDeclarationDto declaration, Set<TypeDeclarationDto> visited, List<String> typePath) {
    if (!visited.add(declaration)) {
      return;
    }
    currentTypePath = typePath;
    JavaSignatures.generics(declaration)
        .forEach(generic -> generic.getUpperBounds().forEach(this::addTypeImports));
    JavaSignatures.interfaces(declaration).forEach(this::addInterfaceImports);
    declaration.getAnnotations().forEach(this::addAnnotationImports);
    if (declaration instanceof ClassDeclarationDto clazz) {
      addTypeImports(clazz.getSuperType());
    }
    if (declaration instanceof EnumDeclarationDto enumeration) {
      for (EnumConstantDto constant : enumeration.getConstants()) {
        currentTypePath = appendPath(typePath, constant.getName());
        constant.getArguments().forEach(this::addExpressionImports);
        constant.getFields().forEach(this::addFieldImports);
        constant.getMethods().forEach(this::addMethodImports);
      }
      currentTypePath = typePath;
    }

    // Add field and constructor imports
    JavaSignatures.fields(declaration).forEach(this::addFieldImports);
    JavaSignatures.constructors(declaration).forEach(this::addConstructorImports);

    declaration.getMethods().forEach(this::addMethodImports);
    declaration
        .getNestedTypes()
        .forEach(
            child ->
                collectDeclarationImports(child, visited, appendPath(typePath, child.getName())));
  }

  /**
   * Adds imports required by a field: its type, additional type imports and initializer expression.
   *
   * @param field the field to analyze
   */
  private void addFieldImports(ClassFieldDto field) {
    addTypeImports(field.getFieldType());
    field.getFieldTypeImports().forEach(this::addImport);
    addExpressionImports(field.getLiteralInitializer());
  }

  /**
   * Adds imports required by a constructor: parameters, annotations, code block imports and body
   * argument types.
   *
   * @param constructor the constructor to analyze
   */
  private void addConstructorImports(ConstructorDto constructor) {
    constructor.getParameters().forEach(this::addParameterImports);
    constructor.getAnnotations().forEach(this::addAnnotationImports);
    constructor.getMethodCodeDto().getCodeBlockImports().forEach(this::addImport);
    constructor.getMethodCodeDto().getCodeArguments().stream()
        .filter(MethodCodeTypePlaceholder.class::isInstance)
        .map(MethodCodeTypePlaceholder.class::cast)
        .forEach(type -> addTypeImports(type.getValue()));
  }

  /** A static method usage with the lexical type path of its usage site. */
  private record StaticMethodUsage(String memberName, List<String> usageTypePath) {}

  private final List<StaticMethodUsage> staticMethodUsages = new ArrayList<>();

  private List<String> currentTypePath = List.of();

  private static List<String> appendPath(List<String> path, String name) {
    List<String> result = new ArrayList<>(path);
    result.add(name);
    return List.copyOf(result);
  }

  /** Collects imports recursively from the compilation unit and its declarations. */
  public ImportCollector collectImports(GenerationTargetDto target) {
    declaredMethods = DeclaredMemberCollisionAnalyzer.scanDeclaredMethods(target);
    target.getImports().forEach(this::addImport);
    collectDeclarationImports(
        target.getDeclaration(), Collections.newSetFromMap(new IdentityHashMap<>()));
    return this;
  }

  /**
   * Adds imports from method body arguments.
   *
   * @param method the method to analyze
   */
  private void addBodyImports(MethodDto method) {
    if (!method.hasCode()) {
      return;
    }

    for (MethodCodePlaceholder<?> argument : method.getMethodCodeDto().getCodeArguments()) {
      if (argument instanceof MethodCodeTypePlaceholder typePlaceholder) {
        addTypeImports(typePlaceholder.getValue());
      }
    }
  }

  private void addExpressionImports(ValueExpression expression) {
    if (expression == null) {
      return;
    }
    if (expression.getKind() == ValueExpression.Kind.STATIC_METHOD
        && expression.getReferencedType() != null) {
      addImport(new StaticImport(expression.getReferencedType(), expression.getValue()));
      staticMethodUsages.add(new StaticMethodUsage(expression.getValue(), currentTypePath));
    } else {
      addTypeImports(expression.getReferencedType());
    }
    if (expression.getAnnotation() != null) {
      addAnnotationImports(expression.getAnnotation());
    }
  }

  /**
   * Adds an import statement if it should not be skipped.
   *
   * <p>This method contains the business logic for filtering imports.
   *
   * @param importStatement the import statement to add
   */
  private void addImport(ImportStatement importStatement) {
    if (importStatement == null) {
      return;
    }
    // Track every concrete type usage by its simple name so callers can detect collisions
    // between types of different packages (e.g. java.util.Date vs java.sql.Date). Tracking
    // happens before the import filter: same-package and java.lang types resolve by simple
    // name without an import and still participate in name binding.
    if (importStatement instanceof RegularImport regularImport) {
      TypeName usedType = regularImport.getType();
      typeUsageBySimpleName
          .computeIfAbsent(innermostSimpleName(usedType), k -> new LinkedHashSet<>())
          .add(usedType.getRawQualifiedName());
    }
    if (shouldSkipImport(importStatement)) {
      return;
    }
    imports.add(importStatement);
  }

  /**
   * Determines if an import should be skipped (business logic).
   *
   * @param importStatement the import to check
   * @return true if the import should be skipped
   */
  private boolean shouldSkipImport(ImportStatement importStatement) {
    String fqn = importStatement.getFullyQualifiedName();

    if (StringUtils.isBlank(fqn)) {
      return true;
    }

    // For regular imports, skip if in exact same package or java.lang (per Java rules).
    // Nested types still need an import when their innermost simple name is used.
    boolean nestedTypeImport =
        importStatement instanceof RegularImport regularImport
            && regularImport.getType().isNestedType();
    if (!importStatement.isStatic() && !nestedTypeImport) {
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

    // Static imports are never skipped based on package
    // (they're always needed to use the static member without qualification)
    return false;
  }

  /**
   * Adds a regular import for a type.
   *
   * @param type the type to import
   */
  private void addImport(TypeName type) {
    if (type == null) {
      return;
    }

    if (type instanceof TypeNameWildcard wildcard) {
      wildcard.getBound().ifPresent(this::addTypeImports);
      return;
    }

    if (type instanceof TypeNameArray arrayType) {
      addImport(arrayType.getTypeOfArray());
      return;
    }

    if (type instanceof TypeNameGeneric genericType) {
      // Add the raw generic type (without type parameters)
      addImport(genericType.getRawType());

      // Add inner type arguments
      genericType.getInnerTypeArguments().forEach(this::addTypeImports);
      return;
    }

    if (type instanceof TypeNameNested nestedType) {
      addEnclosingTypeArgumentImports(nestedType.getEnclosingType());
      addImport(new RegularImport(rawNestedType(nestedType)));
      return;
    }

    // Add the concrete type
    addImport(new RegularImport(type));
  }

  private static TypeNameNested rawNestedType(TypeNameNested type) {
    return new TypeNameNested(rawOwnerType(type.getEnclosingType()), type.getSimpleName());
  }

  private static TypeName rawOwnerType(TypeName type) {
    if (type instanceof TypeNameGeneric genericType) {
      return rawOwnerType(genericType.getRawType());
    }
    if (type instanceof TypeNameNested nestedType) {
      return rawNestedType(nestedType);
    }
    return type;
  }

  private void addEnclosingTypeArgumentImports(TypeName type) {
    if (type instanceof TypeNameGeneric genericType) {
      genericType.getInnerTypeArguments().forEach(this::addTypeImports);
      addEnclosingTypeArgumentImports(genericType.getRawType());
    } else if (type instanceof TypeNameNested nestedType) {
      addEnclosingTypeArgumentImports(nestedType.getEnclosingType());
    }
  }

  /**
   * Returns the simple type names that are used with more than one distinct qualified name in the
   * collected class definition. The first single-type import in sorted order wins each colliding
   * simple name and may remain unqualified; other usages must be fully qualified. Types whose
   * imports are skipped cannot win. Without an eligible import, every colliding usage must be fully
   * qualified.
   *
   * @return set of colliding simple names, empty if every simple name is unambiguous
   */
  /**
   * Returns the explicit rendering resolution for the collected compilation unit.
   *
   * <p>Backends consume this resolution to decide whether static-method references render
   * unqualified, owner-qualified or fully qualified instead of inferring correctness from the
   * physical import list.
   *
   * @return import binding and rendering resolution
   */
  public ImportResolution getImportResolution() {
    return resolveImports();
  }

  public CollidingSimpleNames getCollidingSimpleNames() {
    return resolveImports().collisions();
  }

  private ImportResolution resolveImports() {
    Map<String, Set<String>> ownersByMember = new LinkedHashMap<>();
    imports.stream()
        .filter(StaticImport.class::isInstance)
        .map(StaticImport.class::cast)
        .filter(value -> !"*".equals(value.getMemberName()))
        .forEach(
            value ->
                ownersByMember
                    .computeIfAbsent(value.getMemberName(), key -> new LinkedHashSet<>())
                    .add(value.getType().getRawQualifiedName()));

    // Only exact static imports participate in exact/exact ambiguity. Static-import-on-demand
    // never makes a unique exact import ambiguous because exact imports win in Java precedence;
    // wildcard members are resolved by the explicit rendering resolution, not by dropping imports.
    Set<String> rootHiddenMembers =
        declaredMethods.stream()
            .filter(method -> method.declarationPath().size() == 1)
            .map(DeclaredMemberCollisionAnalyzer.DeclaredMethod::name)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    Set<StaticImport> droppedStaticImports =
        imports.stream()
            .filter(StaticImport.class::isInstance)
            .map(StaticImport.class::cast)
            .filter(value -> !"*".equals(value.getMemberName()))
            .filter(
                value ->
                    rootHiddenMembers.contains(value.getMemberName())
                        || ownersByMember.getOrDefault(value.getMemberName(), Set.of()).size() > 1)
            .collect(Collectors.toCollection(LinkedHashSet::new));

    droppedStaticImports.forEach(
        value ->
            debugDroppedImport(
                value,
                rootHiddenMembers.contains(value.getMemberName())
                    ? String.format(
                        "member '%s' is hidden by a method declared in the generated type;"
                            + " references render owner-qualified or fully qualified",
                        value.getMemberName())
                    : String.format(
                        "exact static imports of member '%s' from multiple owners make the"
                            + " unqualified member unusable; references render owner-qualified or"
                            + " fully qualified",
                        value.getMemberName())));

    Set<ImportStatement> effectiveImports = new LinkedHashSet<>(imports);
    effectiveImports.removeAll(droppedStaticImports);
    Set<TypeName> fallbackOwners =
        droppedStaticImports.stream()
            .map(StaticImport::getType)
            .collect(Collectors.toCollection(LinkedHashSet::new));

    // Exact static imports hidden by a declared method only in nested scopes stay effective for
    // outer scopes, but references inside the hidden scopes render owner-qualified, so the owner
    // type must be importable as well. Only usages actually located inside a hidden scope force
    // the fallback owner import; usages outside keep binding the unqualified member.
    imports.stream()
        .filter(StaticImport.class::isInstance)
        .map(StaticImport.class::cast)
        .filter(value -> !"*".equals(value.getMemberName()))
        .filter(value -> !droppedStaticImports.contains(value))
        .filter(
            value ->
                staticMethodUsages.stream()
                    .filter(usage -> usage.memberName().equals(value.getMemberName()))
                    .anyMatch(
                        usage ->
                            declaredMethods.stream()
                                .anyMatch(
                                    method ->
                                        method.name().equals(value.getMemberName())
                                            && method.hidesIn(usage.usageTypePath()))))
        .forEach(value -> fallbackOwners.add(value.getType()));

    Map<String, Set<String>> effectiveTypeUsage = copyTypeUsage(typeUsageBySimpleName);
    fallbackOwners.forEach(owner -> trackTypeUsage(effectiveTypeUsage, owner));
    CollidingSimpleNames collisions =
        computeCollidingSimpleNames(effectiveImports, effectiveTypeUsage);

    // Owners without a type collision are imported for the Owner.method fallback. Colliding
    // owners render fully qualified, so adding an import would be unused and cannot make the
    // simple name unambiguous.
    fallbackOwners.stream()
        .filter(owner -> !collisions.contains(innermostSimpleName(owner)))
        .forEach(owner -> addFallbackOwnerImport(effectiveImports, owner));

    elideOnDemandCoveredTypeImports(effectiveImports);

    return new ImportResolution(
        effectiveImports,
        computeCollidingSimpleNames(effectiveImports, effectiveTypeUsage),
        memberLookup,
        currentType.getPackageName(),
        logger,
        declaredMethods);
  }

  /**
   * Drops exact type imports that are redundant because the type's package is already imported
   * through type-import-on-demand. Elision is conservative: the simple name must not collide with
   * other type usages, the host lookup must not rule out that the package exposes the type, and no
   * other on-demand package may provide the same simple name — otherwise the exact import keeps its
   * precedence and stays.
   */
  private void elideOnDemandCoveredTypeImports(Set<ImportStatement> effectiveImports) {
    Set<String> onDemandPackages =
        effectiveImports.stream()
            .filter(TypeImportOnDemand.class::isInstance)
            .map(ImportStatement::getPackageName)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    if (onDemandPackages.isEmpty()) {
      return;
    }
    CollidingSimpleNames collisions =
        computeCollidingSimpleNames(effectiveImports, copyTypeUsage(typeUsageBySimpleName));
    Set<ImportStatement> redundant = new LinkedHashSet<>();
    effectiveImports.stream()
        .filter(RegularImport.class::isInstance)
        .map(RegularImport.class::cast)
        .forEach(
            value -> {
              TypeName type = value.getType();
              if (type instanceof TypeNameNested) {
                // Type-import-on-demand exposes top-level package members only, never nested
                // types, so a nested type import is never redundant through it.
                return;
              }
              String simpleName = innermostSimpleName(type);
              if (collisions.contains(simpleName)
                  || !onDemandPackages.contains(type.getPackageName())) {
                return;
              }
              if (isCoveredUniquelyByOnDemand(
                  simpleName, type.getPackageName(), onDemandPackages)) {
                redundant.add(value);
              }
            });
    redundant.forEach(
        value -> {
          effectiveImports.remove(value);
          if (logger != null) {
            logger.debug(
                "Dropping import %s: covered by type-import-on-demand of package %s",
                value.getFullyQualifiedName(), value.getPackageName());
          }
        });
  }

  private boolean isCoveredUniquelyByOnDemand(
      String simpleName, String typePackage, Set<String> onDemandPackages) {
    Optional<Set<String>> ownPackageTypes =
        typeLookup.findImportablePackageTypes(typePackage, currentType.getPackageName());
    if (ownPackageTypes.isPresent() && !ownPackageTypes.get().contains(simpleName)) {
      // The host proves the package does not expose the type accessibly; the exact import is
      // required and never redundant.
      return false;
    }
    int providers = 0;
    for (String packageName : onDemandPackages) {
      Optional<Set<String>> packageTypes =
          typeLookup.findImportablePackageTypes(packageName, currentType.getPackageName());
      if (packageTypes.isEmpty() || packageTypes.get().contains(simpleName)) {
        providers++;
      }
    }
    return providers == 1;
  }

  private void debugDroppedImport(StaticImport droppedImport, String reason) {
    if (logger != null) {
      logger.debug("Dropping import static %s: %s", droppedImport.getFullyQualifiedName(), reason);
    }
  }

  private void addFallbackOwnerImport(Set<ImportStatement> effectiveImports, TypeName owner) {
    ImportCollector ownerImports = new ImportCollector(currentType);
    ownerImports.addTypeImports(owner);
    effectiveImports.addAll(ownerImports.imports);
  }

  private static Map<String, Set<String>> copyTypeUsage(
      Map<String, Set<String>> typeUsageBySimpleName) {
    Map<String, Set<String>> copy = new LinkedHashMap<>();
    typeUsageBySimpleName.forEach(
        (simpleName, qualifiedNames) -> copy.put(simpleName, new LinkedHashSet<>(qualifiedNames)));
    return copy;
  }

  private CollidingSimpleNames computeCollidingSimpleNames(
      Set<ImportStatement> importCandidates, Map<String, Set<String>> typeUsageBySimpleName) {
    CollidingSimpleNames result = new CollidingSimpleNames();
    Set<ImportStatement> sortedImports = sortImports(importCandidates);
    Set<String> onDemandPackages =
        importCandidates.stream()
            .filter(TypeImportOnDemand.class::isInstance)
            .map(ImportStatement::getPackageName)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    typeUsageBySimpleName.forEach(
        (simpleName, qualifiedNames) -> {
          if (qualifiedNames.size() > 1) {
            result.add(simpleName);
            Optional<String> exactWinner =
                sortedImports.stream()
                    .filter(RegularImport.class::isInstance)
                    .map(RegularImport.class::cast)
                    .filter(value -> innermostSimpleName(value.getType()).equals(simpleName))
                    .map(ImportStatement::getFullyQualifiedName)
                    .findFirst();
            exactWinner.ifPresentOrElse(
                winner -> result.addWinner(simpleName, winner),
                () ->
                    findOnDemandWinner(simpleName, qualifiedNames, onDemandPackages)
                        .ifPresent(winner -> result.addWinner(simpleName, winner)));
          }
        });
    return result;
  }

  /**
   * Finds the single type that may bind a colliding simple name through type-import-on-demand when
   * no exact type import exists. A type wins only when its own package is on-demand imported, the
   * host lookup cannot rule out that the package exposes the type, and no other used type qualifies
   * as a provider — exact imports always win over on-demand imports and never reach this fallback.
   */
  private Optional<String> findOnDemandWinner(
      String simpleName, Set<String> qualifiedNames, Set<String> onDemandPackages) {
    Set<String> providers = new LinkedHashSet<>();
    for (String qualifiedName : qualifiedNames) {
      String packageName = StringUtils.substringBeforeLast(qualifiedName, ".");
      if (!onDemandPackages.contains(packageName)) {
        continue;
      }
      Optional<Set<String>> packageTypes =
          typeLookup.findImportablePackageTypes(packageName, currentType.getPackageName());
      if (packageTypes.isEmpty() || packageTypes.get().contains(simpleName)) {
        providers.add(qualifiedName);
      }
    }
    if (providers.size() == 1) {
      String winner = providers.iterator().next();
      if (logger != null) {
        logger.debug(
            "Type '%s' binds simple name through type-import-on-demand; colliding types render"
                + " fully qualified",
            winner);
      }
      return Optional.of(winner);
    }
    return Optional.empty();
  }

  private static void trackTypeUsage(
      Map<String, Set<String>> typeUsageBySimpleName, TypeName type) {
    if (type == null || type instanceof TypeNamePrimitive || type instanceof TypeNameVariable) {
      return;
    }
    if (type instanceof TypeNameWildcard wildcard) {
      wildcard.getBound().ifPresent(bound -> trackTypeUsage(typeUsageBySimpleName, bound));
      return;
    }
    if (type instanceof TypeNameArray arrayType) {
      trackTypeUsage(typeUsageBySimpleName, arrayType.getTypeOfArray());
      return;
    }
    if (type instanceof TypeNameGeneric genericType) {
      trackTypeUsage(typeUsageBySimpleName, genericType.getRawType());
      genericType
          .getInnerTypeArguments()
          .forEach(argument -> trackTypeUsage(typeUsageBySimpleName, argument));
      return;
    }
    typeUsageBySimpleName
        .computeIfAbsent(innermostSimpleName(type), key -> new LinkedHashSet<>())
        .add(type.getRawQualifiedName());
  }

  /**
   * Simple-name collisions with metadata about the one type that may keep using the simple name. At
   * most one type can win the imported simple name; all other colliding types must be rendered
   * fully qualified. The lexicographically first single-type import is the deterministic winner;
   * without an eligible import, there is no winner.
   */
  public static final class CollidingSimpleNames extends AbstractSet<String> {
    private final Set<String> simpleNames = new LinkedHashSet<>();
    private final Map<String, String> winningTypes = new HashMap<>();

    /** Creates an empty collision result. */
    public CollidingSimpleNames() {
      // stateless construction — collisions are collected through add/addWinner
    }

    private void addWinner(String simpleName, String qualifiedName) {
      winningTypes.put(simpleName, qualifiedName);
    }

    @Override
    public boolean add(String simpleName) {
      return simpleNames.add(simpleName);
    }

    @Override
    public Iterator<String> iterator() {
      return simpleNames.iterator();
    }

    @Override
    public int size() {
      return simpleNames.size();
    }

    /**
     * Whether the given type must be referenced by its full qualified name because its simple name
     * collides and the type does not win the collision.
     *
     * @param type type to check
     * @return true when full qualification is required
     */
    public boolean useFullQualifiedName(TypeName type) {
      return contains(innermostSimpleName(type)) && !canUseSimpleName(type);
    }

    /**
     * Returns whether the type may use its simple name despite the collision.
     *
     * @param type type to check
     * @return true for the collision winner
     */
    public boolean canUseSimpleName(TypeName type) {
      String winner = winningTypes.get(innermostSimpleName(type));
      return Objects.equals(winner, type.getRawQualifiedName());
    }

    @Override
    public boolean equals(Object other) {
      // Set-contract equality on the collision names; the winner metadata is derived state
      return simpleNames.equals(other);
    }

    @Override
    public int hashCode() {
      return simpleNames.hashCode();
    }
  }

  /**
   * Returns the collected import statements as a sorted set.
   *
   * <p>Use this method when you want imports in alphabetical order. The sorting is done here to
   * provide flexibility for the calling code.
   *
   * <p>Static imports are placed before regular imports, following Java conventions. Within each
   * group, imports are sorted alphabetically by fully qualified name.
   *
   * @return sorted set of import statements
   */
  public Set<ImportStatement> getSortedImports() {
    return sortImports(resolveImports().imports());
  }

  static Set<ImportStatement> sortImports(Set<ImportStatement> values) {
    Comparator<ImportStatement> staticFirstComparator =
        Comparator.comparing(ImportStatement::isStatic).reversed();
    Comparator<ImportStatement> alphabeticalComparator =
        Comparator.comparing(ImportStatement::getFullyQualifiedName);

    return values.stream()
        .sorted(staticFirstComparator.thenComparing(alphabeticalComparator))
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  private static String innermostSimpleName(TypeName type) {
    String simpleName = type.getSimpleName();
    return StringUtils.defaultIfEmpty(StringUtils.substringAfterLast(simpleName, "."), simpleName);
  }

  /**
   * Returns the collected import statements in insertion order.
   *
   * <p>This preserves the order in which imports were added, except that dropped colliding static
   * imports are absent and replacement owner imports are appended.
   *
   * @return set of import statements in insertion order
   */
  public Set<ImportStatement> getImports() {
    return new LinkedHashSet<>(resolveImports().imports());
  }

  /**
   * Collects and sorts imports for a given class definition.
   *
   * @param classDef the class definition to collect imports from
   * @return sorted set of import statements
   */
  public static Set<ImportStatement> collectAndSortImports(GenerationTargetDto classDef) {
    return new ImportCollector(classDef.getTypeName()).collectImports(classDef).getSortedImports();
  }
}
