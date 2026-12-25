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
 * Host-backed lookup of types that type-import-on-demand can expose. An empty {@link Optional}
 * means the host cannot resolve the package; resolution then treats the on-demand import
 * conservatively as a potential provider, matching the behavior without host information.
 */
@FunctionalInterface
public interface ImportTypeLookup {

  /**
   * Returns the simple names of types that {@code import package.*} makes available in a generated
   * type of the usage package. Package-private types are excluded when the usage package differs.
   *
   * @param packageName the imported package
   * @param usagePackageName package of the generated type using the import
   * @return importable type simple names, or empty when the package cannot be resolved
   */
  Optional<Set<String>> findImportablePackageTypes(String packageName, String usagePackageName);

  /**
   * Lookup without host information: every package is unresolvable, so on-demand imports stay
   * potential providers.
   *
   * @return lookup that never resolves package types
   */
  static ImportTypeLookup unavailable() {
    return (packageName, usagePackageName) -> Optional.empty();
  }
}
