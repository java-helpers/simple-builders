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

import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * Represents a static import statement.
 *
 * <p>Example: {@code import static com.example.MyClass.staticMethod;}
 */
public class StaticImport implements ImportStatement {

  private final TypeName type;
  private final String memberName;

  /**
   * Creates a static import from a class.
   *
   * @param clazz the class containing the static member
   * @param memberName the name of the static member (method or field)
   */
  public StaticImport(Class<?> clazz, String memberName) {
    this(TypeName.of(clazz), memberName);
  }

  /**
   * Creates a star import importing all static members ({@code import static alpha.Factory.*}).
   *
   * @param type the type whose static members are imported
   * @return the star import
   */
  public static StaticImport starImport(TypeName type) {
    return new StaticImport(type);
  }

  /**
   * Creates a static import of one member.
   *
   * @param type the type containing the static member
   * @param memberName the name of the static member (method or field), not null and not the
   *     wildcard {@code *} — use {@link #starImport(TypeName)} for a star import
   */
  public StaticImport(TypeName type, String memberName) {
    if (type == null) {
      throw new IllegalArgumentException("type cannot be null");
    }
    if (memberName == null || memberName.isBlank()) {
      throw new IllegalArgumentException("memberName cannot be null or blank");
    }
    if ("*".equals(memberName)) {
      throw new IllegalArgumentException(
          "memberName cannot be the wildcard '*': use StaticImport.starImport(type) for a star"
              + " import");
    }
    this.type = type;
    this.memberName = memberName;
  }

  // internal memberless construction for the star-import factory — the public constructor keeps
  // the member mandatory so a star import can only be created through StaticImport.starImport
  private StaticImport(TypeName type) {
    if (type == null) {
      throw new IllegalArgumentException("type cannot be null");
    }
    this.type = type;
    this.memberName = null;
  }

  /**
   * Returns the type containing the static member.
   *
   * @return the type
   */
  public TypeName getType() {
    return type;
  }

  /**
   * Returns the name of the static member.
   *
   * @return the member name, or {@code *} for a star import
   */
  public String getMemberName() {
    return isWildcard() ? "*" : memberName;
  }

  /**
   * Whether this is a star import ({@code import static alpha.Factory.*}).
   *
   * @return true when no single member is imported
   */
  public boolean isWildcard() {
    return memberName == null;
  }

  /**
   * Whether this imports exactly one static member (not a star import).
   *
   * @return true when a single member is imported
   */
  public boolean isExact() {
    return !isWildcard();
  }

  @Override
  public String getFullyQualifiedName() {
    return type.getFullQualifiedName() + "." + getMemberName();
  }

  @Override
  public String getPackageName() {
    return type.getPackageName();
  }

  @Override
  public boolean isStatic() {
    return true;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (o == null || getClass() != o.getClass()) return false;
    StaticImport that = (StaticImport) o;
    return new EqualsBuilder()
        .append(type, that.type)
        .append(memberName, that.memberName)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37).append(type).append(memberName).toHashCode();
  }

  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("fqn", getFullyQualifiedName())
        .toString();
  }
}
