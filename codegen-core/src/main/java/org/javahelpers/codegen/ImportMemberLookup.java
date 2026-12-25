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

package org.javahelpers.codegen;

import java.util.Optional;
import java.util.Set;

/**
 * Host-backed lookup of members that static-import-on-demand can expose, used by import binding
 * resolution. Implementations are bound to the host running the generation — e.g. an annotation
 * processing environment resolving type elements. An empty {@link Optional} means the host cannot
 * resolve the type at all; resolution then treats the wildcard conservatively as a potential
 * provider, matching the behavior without host information.
 */
@FunctionalInterface
public interface ImportMemberLookup {

  /**
   * Returns the simple names of static methods that {@code import static owner.*} makes available
   * in a generated type of the usage package, including inherited members. Inaccessible members —
   * private members and package-private members of another package — are excluded because they do
   * not participate in binding from the usage perspective.
   *
   * @param qualifiedTypeName qualified name of the static-import owner type
   * @param usagePackageName package of the generated type using the import
   * @return importable static method names, or empty when the type cannot be resolved
   */
  Optional<Set<String>> findImportableStaticMethods(
      String qualifiedTypeName, String usagePackageName);

  /**
   * Lookup without host information: every owner type is unresolvable, so wildcard imports stay
   * potential providers.
   *
   * @return lookup that never resolves members
   */
  static ImportMemberLookup unavailable() {
    return (qualifiedTypeName, usagePackageName) -> Optional.empty();
  }
}
