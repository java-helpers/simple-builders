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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;

/**
 * Collision-aware collector of the imports of one builder's compilation unit (issue #580).
 *
 * <p>In Java imports belong to the compilation unit only, so builder-domain snippet imports are
 * hoisted onto the unit at assembly time. Compilation-unit imports are authoritative in core's
 * resolution - two colliding simple names cannot both be imported. The resolution is simple and
 * deterministic: first wins, and a colliding later import is not added. Nothing is lost by the
 * skip: typed references to the skipped type are still auto-recognized as candidates by core's
 * import collection and render qualified inline, exactly as hand-written Java would disambiguate.
 *
 * <p>One collector instance belongs to one compilation unit. It is self-contained: created empty,
 * filled through {@link #addCollisionAware(ImportStatement)}, and the collected result is read
 * through {@link #getImports()} at the end, when the compilation unit is assembled.
 */
public final class BuilderImportsCollector {

  private final Set<ImportStatement> unitImports = new LinkedHashSet<>();

  /** Exact regular imports by simple type name, mapping to the raw qualified type name. */
  private final Map<String, String> exactRegularTypes = new HashMap<>();

  /** Exact static imports by member name, mapping to the raw qualified owner type name. */
  private final Map<String, String> exactStaticMembers = new HashMap<>();

  /**
   * Candidates dropped because their simple name was already taken by a different type or static
   * member. Every entry is a demanded import that did not land on the compilation unit: since
   * demanded imports only exist for shapes no typed reference can express, nothing adapts the
   * frozen simple name in the snippet text - it binds the winning type or nothing at all.
   */
  private final List<ImportCollision> collisions = new ArrayList<>();

  /**
   * The imports collected so far, in insertion order.
   *
   * @return the collected imports
   */
  public Set<ImportStatement> getImports() {
    return Collections.unmodifiableSet(unitImports);
  }

  /**
   * Adds an import to the unit imports unless its simple name is already taken by a different type
   * or static member.
   *
   * @param candidate the import to hoist
   */
  public void addCollisionAware(ImportStatement candidate) {
    if (candidate == null || unitImports.contains(candidate)) {
      return;
    }
    String winnerQualifiedName = collides(candidate);
    if (winnerQualifiedName != null) {
      collisions.add(new ImportCollision(candidate, winnerQualifiedName));
      return;
    }
    unitImports.add(candidate);
    index(candidate);
  }

  /**
   * Collision lookup is indexed: the simple names of exact type imports and the member names of
   * exact static imports are held in insertion order, so each addition is a constant-time check
   * instead of a scan of all existing imports.
   */
  private String collides(ImportStatement candidate) {
    if (candidate.isWildcard()) {
      return null;
    } else if (candidate instanceof RegularImport candidateRegular) {
      String existingType = exactRegularTypes.get(simpleName(candidateRegular));
      if (existingType != null
          && !existingType.equals(candidateRegular.getType().getRawQualifiedName())) {
        return existingType;
      }
    } else if (candidate instanceof StaticImport candidateStatic) {
      String existingOwner = exactStaticMembers.get(candidateStatic.getMemberName());
      if (existingOwner != null
          && !existingOwner.equals(candidateStatic.getType().getRawQualifiedName())) {
        return existingOwner;
      }
    }
    return null;
  }

  private void index(ImportStatement statement) {
    if (statement instanceof RegularImport regular && !regular.isWildcard()) {
      exactRegularTypes.putIfAbsent(simpleName(regular), regular.getType().getRawQualifiedName());
    } else if (statement instanceof StaticImport staticImport && !staticImport.isWildcard()) {
      exactStaticMembers.putIfAbsent(
          staticImport.getMemberName(), staticImport.getType().getRawQualifiedName());
    }
  }

  private static String simpleName(RegularImport regularImport) {
    return regularImport.getType().getSimpleName();
  }

  /**
   * The demanded imports dropped because their simple name collided with an import already present
   * on the compilation unit.
   *
   * @return the collision events in order of occurrence
   */
  public List<ImportCollision> getCollisions() {
    return Collections.unmodifiableList(collisions);
  }

  /**
   * A demanded import that lost a simple-name collision on the compilation unit: the simple name
   * frozen in the snippet text now binds the winning type - or nothing - so the generated code is
   * broken or silently wrong unless the collision is resolved.
   *
   * @param dropped the demanded import that did not land
   * @param winnerQualifiedName the raw qualified name of the type or static-member owner occupying
   *     the simple name
   */
  public record ImportCollision(ImportStatement dropped, String winnerQualifiedName) {}
}
