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

package org.javahelpers.simple.builders.processor.model.method;

import org.javahelpers.codegen.model.type.TypeName;

/**
 * A placeholder argument of a {@link CodeBlockDto} in the builder domain - deliberately independent
 * of the core method model so the builder domain carries plain data only and the mapping into core
 * DTOs happens in the mapper (issue #580).
 */
public sealed interface CodeBlockArgument {

  /**
   * The placeholder label in the code format.
   *
   * @return label without markup
   */
  String label();

  /**
   * String-valued placeholder, rendered as the plain replacement text.
   *
   * @param label placeholder label
   * @param value replacement text
   */
  record StringArgument(String label, String value) implements CodeBlockArgument {}

  /**
   * Type-valued placeholder, rendered as the type reference. Type imports of typed placeholders are
   * auto-recognized by core's import collection - no explicit import is needed.
   *
   * @param label placeholder label
   * @param value type rendered at the placeholder
   */
  record TypeArgument(String label, TypeName value) implements CodeBlockArgument {}

  /**
   * Static-method placeholder, rendered as a possibly static-imported method reference.
   *
   * @param label placeholder label
   * @param owner type declaring the static method
   * @param methodName name of the static method
   */
  record StaticMethodArgument(String label, TypeName owner, String methodName)
      implements CodeBlockArgument {

    /**
     * Parses a qualified method reference (for example {@code com.example.Util.of}) into owner type
     * and method name.
     *
     * @param label placeholder label
     * @param qualifiedMethod fully qualified static method reference
     * @return the static method argument
     */
    public static StaticMethodArgument ofQualified(String label, String qualifiedMethod) {
      int lastDot = qualifiedMethod.lastIndexOf('.');
      if (lastDot < 0) {
        throw new IllegalArgumentException(
            "qualifiedMethod must be a fully qualified method reference: " + qualifiedMethod);
      }
      return new StaticMethodArgument(
          label,
          org.javahelpers.codegen.util.TypeNameParser.parse(qualifiedMethod.substring(0, lastDot)),
          qualifiedMethod.substring(lastDot + 1));
    }
  }
}
