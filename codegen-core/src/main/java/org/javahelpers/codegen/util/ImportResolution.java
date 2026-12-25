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

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.javahelpers.codegen.ImportMemberLookup;
import org.javahelpers.codegen.logging.ProcessingLogger;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.util.ImportCollector.CollidingSimpleNames;

/**
 * Explicit rendering resolution for the imports of one generated compilation unit.
 *
 * <p>Import emission and reference rendering are consequences of the binding decisions captured
 * here, so a backend never infers correctness from the physical import list alone. The resolution
 * answers for every structured static-method reference whether it must be rendered unqualified
 * ({@code of()}), owner-qualified ({@code Factory.of()}) or fully qualified ({@code
 * alpha.Factory.of()}).
 */
public final class ImportResolution {

  /** Rendering decision for one static-method reference. */
  public enum StaticMethodRendering {
    /** The simple member name is bound to the intended owner: render {@code of()}. */
    UNQUALIFIED,
    /** The owner simple name is unambiguous: render {@code Factory.of()}. */
    OWNER_QUALIFIED,
    /** Even the owner simple name collides: render {@code alpha.Factory.of()}. */
    FULLY_QUALIFIED
  }

  private final Set<ImportStatement> imports;
  private final CollidingSimpleNames collisions;
  private final Map<String, Set<String>> exactStaticOwnersByMember;
  private final Set<String> wildcardStaticOwners;
  private final ImportMemberLookup memberLookup;
  private final String usagePackageName;
  private final ProcessingLogger logger;
  private final Set<DeclaredMemberCollisionAnalyzer.DeclaredMethod> declaredMethods;
  private final Set<String> loggedDecisions = new LinkedHashSet<>();

  /**
   * Creates a resolution from effective imports and type collisions.
   *
   * @param imports effective imports of the compilation unit after collision filtering
   * @param collisions colliding simple type names with winner metadata
   */
  public ImportResolution(Set<ImportStatement> imports, CollidingSimpleNames collisions) {
    this(imports, collisions, ImportMemberLookup.unavailable(), "");
  }

  /**
   * Creates a resolution with host-backed member lookup for wildcard binding decisions.
   *
   * @param imports effective imports of the compilation unit after collision filtering
   * @param collisions colliding simple type names with winner metadata
   * @param memberLookup host lookup for static members exposed through wildcard imports
   * @param usagePackageName package of the generated type using the imports
   */
  public ImportResolution(
      Set<ImportStatement> imports,
      CollidingSimpleNames collisions,
      ImportMemberLookup memberLookup,
      String usagePackageName) {
    this(imports, collisions, memberLookup, usagePackageName, null);
  }

  /**
   * Creates a resolution with host-backed member lookup and debug diagnostics.
   *
   * @param imports effective imports of the compilation unit after collision filtering
   * @param collisions colliding simple type names with winner metadata
   * @param memberLookup host lookup for static members exposed through wildcard imports
   * @param usagePackageName package of the generated type using the imports
   * @param logger logger receiving debug output for fallback rendering decisions, may be null
   */
  public ImportResolution(
      Set<ImportStatement> imports,
      CollidingSimpleNames collisions,
      ImportMemberLookup memberLookup,
      String usagePackageName,
      ProcessingLogger logger) {
    this(imports, collisions, memberLookup, usagePackageName, logger, Set.of());
  }

  /**
   * Creates a resolution with host-backed lookup, debug diagnostics and declared-member hiding.
   *
   * @param imports effective imports of the compilation unit after collision filtering
   * @param collisions colliding simple type names with winner metadata
   * @param memberLookup host lookup for static members exposed through wildcard imports
   * @param usagePackageName package of the generated type using the imports
   * @param logger logger receiving debug output for fallback rendering decisions, may be null
   * @param declaredMethods methods declared in the generated compilation unit with lexical type
   *     paths, hiding same-named static imports in their scopes
   */
  public ImportResolution(
      Set<ImportStatement> imports,
      CollidingSimpleNames collisions,
      ImportMemberLookup memberLookup,
      String usagePackageName,
      ProcessingLogger logger,
      Set<DeclaredMemberCollisionAnalyzer.DeclaredMethod> declaredMethods) {
    this.imports = ImportCollector.sortImports(imports);
    this.collisions = collisions;
    this.exactStaticOwnersByMember = indexExactStaticImports(imports);
    this.wildcardStaticOwners = indexWildcardStaticOwners(imports);
    this.memberLookup = memberLookup;
    this.usagePackageName = usagePackageName;
    this.logger = logger;
    this.declaredMethods = declaredMethods;
  }

  private static Set<String> indexWildcardStaticOwners(Set<ImportStatement> imports) {
    Set<String> result = new LinkedHashSet<>();
    imports.stream()
        .filter(StaticImport.class::isInstance)
        .map(StaticImport.class::cast)
        .filter(value -> "*".equals(value.getMemberName()))
        .forEach(value -> result.add(value.getType().getRawQualifiedName()));
    return result;
  }

  private static Map<String, Set<String>> indexExactStaticImports(Set<ImportStatement> imports) {
    Map<String, Set<String>> result = new LinkedHashMap<>();
    imports.stream()
        .filter(StaticImport.class::isInstance)
        .map(StaticImport.class::cast)
        .filter(value -> !"*".equals(value.getMemberName()))
        .forEach(
            value ->
                result
                    .computeIfAbsent(value.getMemberName(), key -> new LinkedHashSet<>())
                    .add(value.getType().getRawQualifiedName()));
    return result;
  }

  /**
   * Returns the effective imports of the compilation unit.
   *
   * @return effective imports, sorted static-first and alphabetically
   */
  public Set<ImportStatement> imports() {
    return new LinkedHashSet<>(imports);
  }

  /**
   * Returns the colliding simple type names with winner metadata.
   *
   * @return type simple-name collisions
   */
  public CollidingSimpleNames collisions() {
    return collisions;
  }

  /**
   * Resolves how a structured static-method reference must be rendered.
   *
   * <p>The simple member name binds to the intended owner only when exactly one exact static import
   * for that member exists in the compilation unit and it points at the reference owner — exact
   * imports win over any static-import-on-demand per Java precedence. Multiple exact owners make
   * the unqualified member unusable, so the reference falls back to owner qualification or, when
   * the owner simple name itself collides, full qualification.
   *
   * @param owner type declaring the static method
   * @param memberName simple name of the static method
   * @return rendering decision for the reference
   */
  public StaticMethodRendering resolveStaticMethod(TypeName owner, String memberName) {
    return resolveStaticMethod(owner, memberName, List.of());
  }

  /**
   * Resolves how a structured static-method reference must be rendered at a usage site inside the
   * given lexical type path. A method declared in the generated compilation unit hides the
   * static-imported simple name in its own scope and lexically nested scopes, so the reference
   * falls back to owner-qualified or fully qualified rendering there.
   *
   * @param owner type declaring the static method
   * @param memberName simple name of the static method
   * @param usageTypePath lexical type path of the usage site, outermost type first
   * @return rendering decision for the reference
   */
  public StaticMethodRendering resolveStaticMethod(
      TypeName owner, String memberName, List<String> usageTypePath) {
    boolean hidden =
        declaredMethods.stream()
            .anyMatch(method -> method.name().equals(memberName) && method.hidesIn(usageTypePath));
    if (hidden) {
      StaticMethodRendering fallback =
          collisions.useFullQualifiedName(owner)
              ? StaticMethodRendering.FULLY_QUALIFIED
              : StaticMethodRendering.OWNER_QUALIFIED;
      debugFallback(owner, memberName, fallback);
      return fallback;
    }
    String ownerName = owner.getRawQualifiedName();
    Set<String> exactOwners = exactStaticOwnersByMember.getOrDefault(memberName, Set.of());
    if (exactOwners.size() == 1) {
      // A unique exact import binds the simple name even when wildcard imports expose the same
      // member, because exact static imports win over static-import-on-demand in Java precedence.
      if (exactOwners.contains(ownerName)) {
        return StaticMethodRendering.UNQUALIFIED;
      }
    } else if (exactOwners.isEmpty()) {
      Set<String> providers = wildcardProviders(memberName);
      if (providers.size() == 1 && providers.contains(ownerName)) {
        // Exactly one wildcard owner can provide the member, so unqualified usage cannot become
        // ambiguous through imports. Host lookup filters members that are inaccessible or absent;
        // unresolvable owners stay potential providers, matching the conservative behavior
        // without host information.
        return StaticMethodRendering.UNQUALIFIED;
      }
    }
    StaticMethodRendering fallback =
        collisions.useFullQualifiedName(owner)
            ? StaticMethodRendering.FULLY_QUALIFIED
            : StaticMethodRendering.OWNER_QUALIFIED;
    debugFallback(owner, memberName, fallback);
    return fallback;
  }

  private void debugFallback(TypeName owner, String memberName, StaticMethodRendering rendering) {
    if (logger == null) {
      return;
    }
    String key = owner.getRawQualifiedName() + "." + memberName;
    if (loggedDecisions.add(key)) {
      logger.debug(
          "Static method reference %s renders %s: no unambiguous simple-name binding exists",
          key, rendering);
    }
  }

  private Set<String> wildcardProviders(String memberName) {
    Set<String> providers = new LinkedHashSet<>();
    for (String wildcardOwner : wildcardStaticOwners) {
      Optional<Set<String>> methods =
          memberLookup.findImportableStaticMethods(wildcardOwner, usagePackageName);
      if (methods.isEmpty() || methods.get().contains(memberName)) {
        providers.add(wildcardOwner);
      }
    }
    return providers;
  }
}
