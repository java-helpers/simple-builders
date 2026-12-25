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

package org.javahelpers.codegen.model.imports;

import java.util.Objects;

/**
 * Represents a regular type-import-on-demand.
 *
 * <p>Example: {@code import com.example.*;} — makes all accessible types of the package available
 * by simple name. Exact type imports win over type-import-on-demand in Java precedence.
 */
public final class TypeImportOnDemand implements ImportStatement {

  private final String packageName;

  /**
   * Creates a type-import-on-demand for a package.
   *
   * @param packageName the imported package, without the trailing {@code .*}
   */
  public TypeImportOnDemand(String packageName) {
    if (packageName == null || packageName.isBlank() || packageName.endsWith(".*")) {
      throw new IllegalArgumentException(
          "packageName must be a non-empty package without wildcard suffix: " + packageName);
    }
    this.packageName = packageName;
  }

  @Override
  public String getFullyQualifiedName() {
    return packageName + ".*";
  }

  @Override
  public String getPackageName() {
    return packageName;
  }

  @Override
  public boolean isStatic() {
    return false;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof TypeImportOnDemand that && packageName.equals(that.packageName);
  }

  @Override
  public int hashCode() {
    return Objects.hash(packageName);
  }

  @Override
  public String toString() {
    return "TypeImportOnDemand[" + getFullyQualifiedName() + "]";
  }
}
