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
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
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
import org.javahelpers.codegen.model.method.AnnotationElementDto;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.MethodCodePlaceholder;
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

  /**
   * Creates a new ImportCollector for the specified type with debug diagnostics.
   *
   * @param currentType the type of the class being generated
   * @param logger logger receiving debug output for dropped or ineffective imports (not null)
   */
  public ImportCollector(TypeName currentType, ProcessingLogger logger) {
    this.currentType = java.util.Objects.requireNonNull(currentType, "currentType cannot be null");
    this.logger = java.util.Objects.requireNonNull(logger, "logger cannot be null");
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
    if (!visited.add(declaration)) {
      return;
    }
    JavaSignatures.generics(declaration)
        .forEach(generic -> generic.getUpperBounds().forEach(this::addTypeImports));
    JavaSignatures.interfaces(declaration).forEach(this::addInterfaceImports);
    declaration.getAnnotations().forEach(this::addAnnotationImports);
    if (declaration instanceof ClassDeclarationDto clazz) {
      addTypeImports(clazz.getSuperType());
    }
    if (declaration instanceof EnumDeclarationDto enumeration) {
      enumeration.getConstants().stream()
          .flatMap(constant -> constant.getArguments().stream())
          .forEach(this::addExpressionImports);
    }

    // Add field and constructor imports
    JavaSignatures.fields(declaration).forEach(this::addFieldImports);
    JavaSignatures.constructors(declaration).forEach(this::addConstructorImports);

    declaration.getMethods().forEach(this::addMethodImports);
    declaration.getNestedTypes().forEach(child -> collectDeclarationImports(child, visited));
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

  /** Collects imports recursively from the compilation unit and its declarations. */
  public ImportCollector collectImports(GenerationTargetDto target) {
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
    addTypeImports(expression.getReferencedType());
    if (expression.getAnnotation() != null) {
      addAnnotationImports(expression.getAnnotation());
    }
    if (expression.getTemplate() != null) {
      expression.getTemplate().getCodeBlockImports().forEach(this::addImport);
      expression.getTemplate().getCodeArguments().stream()
          .filter(MethodCodeTypePlaceholder.class::isInstance)
          .map(MethodCodeTypePlaceholder.class::cast)
          .forEach(type -> addTypeImports(type.getValue()));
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
    return shouldSkipImport(importStatement, currentType);
  }

  private static boolean shouldSkipImport(ImportStatement importStatement, TypeName currentType) {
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
    expandTypeImports(imports, type, currentType, typeUsageBySimpleName);
  }

  /**
   * Expands a type into the regular imports it requires — raw types of generics, enclosing type
   * arguments of nested types and array element types — skipping packages Java imports implicitly.
   * Static so fallback-owner expansion during resolution can reuse it without a throwaway collector
   * instance.
   *
   * @param target import set receiving the expanded imports
   * @param type the type to expand, may be null
   * @param currentType the type of the class being generated
   */
  private static void expandTypeImports(
      Set<ImportStatement> target,
      TypeName type,
      TypeName currentType,
      Map<String, Set<String>> typeUsage) {
    if (type == null) {
      return;
    }

    if (type instanceof TypeNameWildcard wildcard) {
      wildcard
          .getBound()
          .ifPresent(bound -> expandFullTypeImports(target, bound, currentType, typeUsage));
      return;
    }

    if (type instanceof TypeNameArray arrayType) {
      expandTypeImports(target, arrayType.getTypeOfArray(), currentType, typeUsage);
      return;
    }

    if (type instanceof TypeNameGeneric genericType) {
      // Add the raw generic type (without type parameters)
      expandTypeImports(target, genericType.getRawType(), currentType, typeUsage);

      // Add inner type arguments
      genericType
          .getInnerTypeArguments()
          .forEach(argument -> expandFullTypeImports(target, argument, currentType, typeUsage));
      return;
    }

    if (type instanceof TypeNameNested nestedType) {
      expandEnclosingTypeArgumentImports(
          target, nestedType.getEnclosingType(), currentType, typeUsage);
      addTypeImport(target, new RegularImport(rawNestedType(nestedType)), currentType, typeUsage);
      return;
    }

    // Add the concrete type
    addTypeImport(target, new RegularImport(type), currentType, typeUsage);
  }

  /**
   * Expands a type like a top-level usage: type-use annotation types first, then the type expansion
   * — mirroring what the collection entry point does for every registered type.
   */
  private static void expandFullTypeImports(
      Set<ImportStatement> target,
      TypeName type,
      TypeName currentType,
      Map<String, Set<String>> typeUsage) {
    if (type != null) {
      type.getAnnotations()
          .forEach(
              annotation ->
                  expandFullTypeImports(
                      target, annotation.getAnnotationType(), currentType, typeUsage));
    }
    expandTypeImports(target, type, currentType, typeUsage);
  }

  private static void addTypeImport(
      Set<ImportStatement> target,
      RegularImport importStatement,
      TypeName currentType,
      Map<String, Set<String>> typeUsage) {
    // Track every concrete type usage by its simple name so callers can detect collisions
    // between types of different packages (e.g. java.util.Date vs java.sql.Date). Tracking
    // happens before the import filter: same-package and java.lang types resolve by simple
    // name without an import and still participate in name binding.
    TypeName usedType = importStatement.getType();
    typeUsage
        .computeIfAbsent(innermostSimpleName(usedType), key -> new LinkedHashSet<>())
        .add(usedType.getRawQualifiedName());
    if (!shouldSkipImport(importStatement, currentType)) {
      target.add(importStatement);
    }
  }

  private static void expandEnclosingTypeArgumentImports(
      Set<ImportStatement> target,
      TypeName type,
      TypeName currentType,
      Map<String, Set<String>> typeUsage) {
    if (type instanceof TypeNameGeneric genericType) {
      genericType
          .getInnerTypeArguments()
          .forEach(argument -> expandFullTypeImports(target, argument, currentType, typeUsage));
      expandEnclosingTypeArgumentImports(target, genericType.getRawType(), currentType, typeUsage);
    } else if (type instanceof TypeNameNested nestedType) {
      expandEnclosingTypeArgumentImports(
          target, nestedType.getEnclosingType(), currentType, typeUsage);
    }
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

  /**
   * Returns the explicit rendering resolution for the collected compilation unit.
   *
   * <p>Backends consume this resolution to decide whether static-method references render
   * unqualified, owner-qualified or fully qualified instead of inferring correctness from the
   * physical import list.
   *
   * @return import binding and rendering resolution
   */
  public ImportResolution generateImportResolution() {
    return resolveImports(imports, typeUsageBySimpleName, currentType, logger);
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
  public CollidingSimpleNames getCollidingSimpleNames() {
    return resolveImports(imports, typeUsageBySimpleName, currentType, logger).collisions();
  }

  /**
   * Computes the explicit rendering resolution from collected imports and type usages. Static:
   * everything the resolution needs is passed in, so the computation does not depend on collector
   * instance state and can never mutate it.
   *
   * @param imports collected imports
   * @param typeUsageBySimpleName tracked type usages by simple name
   * @param currentType the type of the class being generated
   * @param logger logger receiving debug output for dropped imports
   * @return import binding and rendering resolution
   */
  private static ImportResolution resolveImports(
      Set<ImportStatement> imports,
      Map<String, Set<String>> typeUsageBySimpleName,
      TypeName currentType,
      ProcessingLogger logger) {
    Set<StaticImport> exactStaticImports =
        imports.stream()
            .filter(StaticImport.class::isInstance)
            .map(StaticImport.class::cast)
            .filter(StaticImport::isExact)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    Map<String, Set<StaticImport>> importsByMemberName =
        indexExactStaticImportsByMemberName(exactStaticImports);

    Set<StaticImport> droppedStaticImports =
        dropLosingExactStaticImports(importsByMemberName, logger);

    Set<ImportStatement> effectiveImports = new LinkedHashSet<>(imports);
    effectiveImports.removeAll(droppedStaticImports);
    Set<TypeName> fallbackOwners =
        droppedStaticImports.stream()
            .map(StaticImport::getType)
            .collect(Collectors.toCollection(LinkedHashSet::new));

    Map<String, Set<String>> effectiveTypeUsage = copyTypeUsage(typeUsageBySimpleName);
    fallbackOwners.forEach(owner -> trackTypeUsage(effectiveTypeUsage, owner));
    CollidingSimpleNames collisions =
        computeCollidingSimpleNames(effectiveImports, effectiveTypeUsage);

    // Owners without a type collision are imported for the Owner.method fallback. Colliding
    // owners are not added and will render fully qualified
    fallbackOwners.stream()
        .filter(owner -> !collisions.contains(innermostSimpleName(owner)))
        .forEach(
            owner -> expandTypeImports(effectiveImports, owner, currentType, effectiveTypeUsage));

    // regular type collisions are computed in the same pass for both outcomes: whether static
    // imports were dropped or not, every usage flows through the shared collision computation
    return new ImportResolution(
        effectiveImports, computeCollidingSimpleNames(effectiveImports, effectiveTypeUsage));
  }

  /**
   * Drops the losing exact static imports of every ambiguous member name. Like a colliding type
   * import, the deterministic first exact static import in sorted order survives and keeps binding
   * the simple member name; only the losers are dropped because an unqualified usage cannot bind to
   * them anymore. Their references render owner-qualified or fully qualified through the explicit
   * resolution instead.
   *
   * @param importsByMemberName exact static imports indexed by member name
   * @param logger logger receiving debug output for dropped imports
   * @return the dropped losing imports, empty when every member name is unambiguous
   */
  private static Set<StaticImport> dropLosingExactStaticImports(
      Map<String, Set<StaticImport>> importsByMemberName, ProcessingLogger logger) {
    Set<StaticImport> droppedStaticImports = new LinkedHashSet<>();
    for (Entry<String, Set<StaticImport>> memberImports : importsByMemberName.entrySet()) {
      droppedStaticImports.addAll(
          dropLosersOfAmbiguousMember(memberImports.getKey(), memberImports.getValue(), logger));
    }
    return droppedStaticImports;
  }

  /**
   * Indexes exact static imports by member name: a member imported from more than one distinct
   * owner cannot be used unqualified for both.
   *
   * @param exactStaticImports the exact static imports to index
   * @return exact static imports indexed by their member name, in encounter order
   */
  private static Map<String, Set<StaticImport>> indexExactStaticImportsByMemberName(
      Set<StaticImport> exactStaticImports) {
    Map<String, Set<StaticImport>> importsByMemberName = new LinkedHashMap<>();
    for (StaticImport exactImport : exactStaticImports) {
      importsByMemberName
          .computeIfAbsent(exactImport.getMemberName(), key -> new LinkedHashSet<>())
          .add(exactImport);
    }
    return importsByMemberName;
  }

  /**
   * Drops the losing exact static imports of one member name when it is ambiguous: the
   * deterministic first in sorted order survives, every other import of the same member name is
   * dropped and logged.
   *
   * @param memberName the shared member name
   * @param memberImports the exact static imports binding that member name
   * @param logger logger receiving debug output for dropped imports
   * @return the losing imports, empty when the member name is unambiguous
   */
  private static Set<StaticImport> dropLosersOfAmbiguousMember(
      String memberName, Set<StaticImport> memberImports, ProcessingLogger logger) {
    if (memberImports.size() <= 1) {
      return Set.of();
    }
    List<StaticImport> sorted =
        memberImports.stream()
            .sorted(Comparator.comparing(ImportStatement::getFullyQualifiedName))
            .toList();
    StaticImport survivor = sorted.get(0);
    List<StaticImport> losers = sorted.subList(1, sorted.size());
    losers.forEach(
        value ->
            debugDroppedImport(
                value,
                String.format(
                    "member '%s' is already imported from '%s', which takes precedence in"
                        + " sorted order; references to '%s' render owner-qualified or"
                        + " fully qualified",
                    memberName,
                    survivor.getType().getRawQualifiedName(),
                    value.getType().getRawQualifiedName()),
                logger));
    return new LinkedHashSet<>(losers);
  }

  private static void debugDroppedImport(
      StaticImport droppedImport, String reason, ProcessingLogger logger) {
    logger.debug("Dropping import static %s: %s", droppedImport.getFullyQualifiedName(), reason);
  }

  private static Map<String, Set<String>> copyTypeUsage(
      Map<String, Set<String>> typeUsageBySimpleName) {
    Map<String, Set<String>> copy = new LinkedHashMap<>();
    typeUsageBySimpleName.forEach(
        (simpleName, qualifiedNames) -> copy.put(simpleName, new LinkedHashSet<>(qualifiedNames)));
    return copy;
  }

  private static CollidingSimpleNames computeCollidingSimpleNames(
      Set<ImportStatement> importCandidates, Map<String, Set<String>> typeUsageBySimpleName) {
    CollidingSimpleNames result = new CollidingSimpleNames();
    Set<ImportStatement> sortedImports = sortImports(importCandidates);
    typeUsageBySimpleName.forEach(
        (simpleName, qualifiedNames) -> {
          if (qualifiedNames.size() > 1) {
            result.add(simpleName);
            findRegularImportBySimpleName(sortedImports, simpleName)
                .map(ImportStatement::getFullyQualifiedName)
                .ifPresent(winner -> result.addWinner(simpleName, winner));
          }
        });
    return result;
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
      Set<ImportStatement> imports, String simpleName) {
    return imports.stream()
        .filter(RegularImport.class::isInstance)
        .map(RegularImport.class::cast)
        .filter(value -> innermostSimpleName(value.getType()).equals(simpleName))
        .findFirst();
  }

  private static void trackTypeUsage(
      Map<String, Set<String>> typeUsageBySimpleName, TypeName type) {
    if (type == null || type instanceof TypeNamePrimitive || type instanceof TypeNameVariable) {
      return;
    }
    if (type instanceof TypeNameWildcard wildcard) {
      wildcard.getBound().ifPresent(bound -> trackTypeUsage(typeUsageBySimpleName, bound));
    } else if (type instanceof TypeNameArray arrayType) {
      trackTypeUsage(typeUsageBySimpleName, arrayType.getTypeOfArray());
    } else if (type instanceof TypeNameGeneric genericType) {
      trackTypeUsage(typeUsageBySimpleName, genericType.getRawType());
      genericType
          .getInnerTypeArguments()
          .forEach(argument -> trackTypeUsage(typeUsageBySimpleName, argument));
    } else {
      typeUsageBySimpleName
          .computeIfAbsent(innermostSimpleName(type), key -> new LinkedHashSet<>())
          .add(type.getRawQualifiedName());
    }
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
    return sortImports(
        resolveImports(imports, typeUsageBySimpleName, currentType, logger).imports());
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
    return new LinkedHashSet<>(
        resolveImports(imports, typeUsageBySimpleName, currentType, logger).imports());
  }

  /**
   * Collects and sorts imports for a given class definition.
   *
   * @param classDef the class definition to collect imports from
   * @return sorted set of import statements
   */
  public static Set<ImportStatement> collectAndSortImports(
      GenerationTargetDto classDef, ProcessingLogger logger) {
    return new ImportCollector(classDef.getTypeName(), logger)
        .collectImports(classDef)
        .getSortedImports();
  }
}
