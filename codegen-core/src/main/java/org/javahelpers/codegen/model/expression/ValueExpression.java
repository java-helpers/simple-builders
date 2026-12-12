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

package org.javahelpers.codegen.model.expression;

import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * A Java value expression in source syntax — used for annotation members, field initializers and
 * enum constant constructor arguments. How {@link #getValue()} has to be interpreted is defined by
 * {@link #getKind()}: for {@link Kind#STRING} the value is the already escaped and quoted Java
 * string literal; for {@link Kind#CLASS} and {@link Kind#ENUM_CONSTANT} it is the simple-name
 * source expression ({@code String.class}, {@code RetentionPolicy.RUNTIME}) that gets qualified
 * with the package of {@link #getReferencedType()} when the simple name collides in the generated
 * compilation unit; for {@link Kind#RAW} the value is passed through verbatim.
 *
 * <p>So the referenced type serves two purposes: import collection and collision qualification of
 * the value at render time.
 */
public class ValueExpression {

  /** Kind of a value expression, defining how its value has to be interpreted. */
  public enum Kind {
    /** Raw Java source expression, passed through verbatim (e.g. {@code 42}, {@code \{1, 2\}}). */
    RAW,
    /** Java string literal, already escaped and quoted (e.g. {@code "\"abc\""}). */
    STRING,
    /** Class literal of the referenced type (e.g. {@code String.class}). */
    CLASS,
    /** Enum constant of the referenced enum type (e.g. {@code RetentionPolicy.RUNTIME}). */
    ENUM_CONSTANT,
    /** Numeric literal (e.g. {@code 42}), passed through verbatim. */
    NUMBER,
    /** Boolean literal ({@code true} or {@code false}), passed through verbatim. */
    BOOLEAN
  }

  /** The member value as Java source expression (e.g. {@code "\"abc\""}, {@code String.class}). */
  private final String value;

  /** Type referenced by this member for import handling, or {@code null} if none. */
  private final TypeName referencedType;

  /** Kind of this member, defining how the value has to be interpreted. */
  private final Kind kind;

  /**
   * Creates a member without a referenced type.
   *
   * @param value member value as Java source expression
   */
  public ValueExpression(String value) {
    this(value, null, Kind.RAW);
  }

  /**
   * Creates a member without a referenced type.
   *
   * @param value member value as Java source expression
   * @param kind kind defining how the value has to be interpreted
   */
  public ValueExpression(String value, Kind kind) {
    this(value, null, kind);
  }

  /**
   * Creates a member.
   *
   * @param value member value as Java source expression
   * @param referencedType type referenced by this member for import handling, or {@code null}
   */
  public ValueExpression(String value, TypeName referencedType) {
    this(value, referencedType, referencedType == null ? Kind.RAW : Kind.CLASS);
  }

  /**
   * Creates a member.
   *
   * @param value member value as Java source expression
   * @param referencedType type referenced by this member for import handling, or {@code null}
   * @param kind kind defining how the value has to be interpreted
   */
  public ValueExpression(String value, TypeName referencedType, Kind kind) {
    this.value = java.util.Objects.requireNonNull(value, "value cannot be null");
    this.referencedType = referencedType;
    this.kind = java.util.Objects.requireNonNull(kind, "kind cannot be null");
  }

  /**
   * Quotes and escapes a string value as a Java string literal of kind {@link Kind#STRING}.
   *
   * <p>The stored value includes source-code quotes, preserving the current pre-quoted semantics.
   * See <a href="https://github.com/java-helpers/simple-builders/issues/507">issue #507</a> for the
   * planned {@code Kind.STRING} redesign.
   *
   * @param value string value without source-code quoting (not null)
   * @return escaped and quoted string expression
   */
  public static ValueExpression string(String value) {
    java.util.Objects.requireNonNull(value, "value cannot be null");
    return new ValueExpression(quote(value), Kind.STRING);
  }

  private static String quote(String value) {
    StringBuilder result = new StringBuilder("\"");
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      switch (c) {
        // backslash itself must be escaped, otherwise it would start a new escape sequence
        case '\\' -> result.append("\\\\");
        // double quote would terminate the string literal
        case '\"' -> result.append("\\\"");
        // backspace
        case '\b' -> result.append("\\b");
        // form feed
        case '\f' -> result.append("\\f");
        // newline would terminate the string literal in a single-line source
        case '\n' -> result.append("\\n");
        // carriage return
        case '\r' -> result.append("\\r");
        // tab is escaped for predictable formatting of the generated source
        case '\t' -> result.append("\\t");
        default -> {
          if (c < 0x20) {
            // remaining control characters have no shorthand escape: use unicode escape
            result.append("\\u%04x".formatted((int) c));
          } else {
            result.append(c);
          }
        }
      }
    }
    return result.append('\"').toString();
  }

  public String getValue() {
    return value;
  }

  public TypeName getReferencedType() {
    return referencedType;
  }

  /**
   * Gets the kind of this member.
   *
   * @return kind defining how the value has to be interpreted
   */
  public Kind getKind() {
    return kind;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    ValueExpression that = (ValueExpression) o;
    return new EqualsBuilder()
        .append(value, that.value)
        .append(referencedType, that.referencedType)
        .append(kind, that.kind)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37)
        .append(value)
        .append(referencedType)
        .append(kind)
        .toHashCode();
  }
}
