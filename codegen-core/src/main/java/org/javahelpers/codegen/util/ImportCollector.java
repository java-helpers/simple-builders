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
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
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

  /**
   * Creates a new ImportCollector for the specified type.
   *
   * @param currentType the type of the class being generated
   */
  public ImportCollector(TypeName currentType) {
    this.currentType = currentType;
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
    // member values are handled uniformly: referenced types, nested annotations, array
    // elements and templates all recurse through the same expression import logic
    annotation.getMembers().values().forEach(this::addExpressionImports);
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
    expression.getElements().forEach(this::addExpressionImports);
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
  public CollidingSimpleNames getCollidingSimpleNames() {
    CollidingSimpleNames result = new CollidingSimpleNames();
    Set<ImportStatement> sortedImports = getSortedImports();
    typeUsageBySimpleName.forEach(
        (simpleName, qualifiedNames) -> {
          if (qualifiedNames.size() > 1) {
            result.add(simpleName);
            sortedImports.stream()
                .filter(RegularImport.class::isInstance)
                .map(RegularImport.class::cast)
                .filter(value -> innermostSimpleName(value.getType()).equals(simpleName))
                .map(ImportStatement::getFullyQualifiedName)
                .findFirst()
                .ifPresent(winner -> result.addWinner(simpleName, winner));
          }
        });
    return result;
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
    Comparator<ImportStatement> staticFirstComparator =
        Comparator.comparing(ImportStatement::isStatic).reversed();
    Comparator<ImportStatement> alphabeticalComparator =
        Comparator.comparing(ImportStatement::getFullyQualifiedName);

    return getImports().stream()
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
   * <p>This preserves the order in which imports were added, which can be useful for maintaining a
   * specific import ordering strategy.
   *
   * @return set of import statements in insertion order
   */
  public Set<ImportStatement> getImports() {
    return new LinkedHashSet<>(imports);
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
