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

package org.javahelpers.codegen.model.method;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * Base DTO for holding code template information with placeholders.
 *
 * <p>This class provides the common infrastructure for code templates that use placeholders (e.g.,
 * {@code $label:N}, {@code $label:L}, {@code $label:S}, {@code $label:T}) which are resolved during
 * code generation.
 */
public class CodeTemplateDto {

  /** Format of code. Holding placeholder for dynamic values. */
  private String codeFormat;

  /** List of placeholders in CodeFormat. Containing dynamic values too. */
  private final List<MethodCodePlaceholder<?>> codeArguments = new ArrayList<>();

  /**
   * Appends additional code to the existing code format with string formatting support.
   *
   * <p>This method concatenates the provided formatted code string to the current code format,
   * separated by a newline for proper formatting. This is useful for building up method bodies
   * incrementally, especially when constructing complex code with multiple sections.
   *
   * <p>Supports the same formatting syntax as {@link String#format(String, Object...)}, allowing
   * for dynamic value insertion using placeholders like %s, %d, etc.
   *
   * @param formatted the code fragment with format placeholders to append to the existing code
   *     format
   * @param args the arguments to be formatted into the string
   */
  public void append(String formatted, Object... args) {
    String formattedCode = args.length > 0 ? String.format(formatted, args) : formatted;
    if (StringUtils.isEmpty(codeFormat)) {
      codeFormat = formattedCode;
    } else {
      codeFormat += "\n" + formattedCode;
    }
  }

  /**
   * Getter for arguments in Codeformat.
   *
   * @return argument values
   */
  @SuppressWarnings("java:S1452")
  public List<MethodCodePlaceholder<?>> getCodeArguments() {
    return Collections.unmodifiableList(codeArguments);
  }

  /**
   * Adding an argument for Codeformat. Helperfunction to set text value.
   *
   * @param name name in codeformat
   * @param value value to fill in codeformat
   */
  public void addArgument(String name, String value) {
    codeArguments.add(new MethodCodeStringPlaceholder(name, value));
  }

  /**
   * Adding an argument for Codeformat. Helperfunction to set TypeName value.
   *
   * @param name name in codeformat
   * @param value value to fill in codeformat
   */
  public void addArgument(String name, TypeName value) {
    codeArguments.add(new MethodCodeTypePlaceholder(name, value));
  }

  /**
   * Adds a static method reference rendered through a {@code :T} placeholder and its static import.
   *
   * @param name name of placeholder
   * @param owner type declaring the static method
   * @param methodName name of the static method
   */
  public void addArgument(String name, TypeName owner, String methodName) {
    addStaticMethodReference(new MethodCodeStaticMethodReference(name, owner, methodName));
  }

  /**
   * Adds a static method reference and its static import.
   *
   * @param name name of placeholder
   * @param qualifiedMethod qualified owner type followed by the method name
   * @throws IllegalArgumentException if the owner or method name is missing
   */
  public void addStaticMethodArgument(String name, String qualifiedMethod) {
    addStaticMethodReference(new MethodCodeStaticMethodReference(name, qualifiedMethod));
  }

  /**
   * Adds a static method reference argument together with its static import.
   *
   * @param reference static method reference carrying placeholder name, owner type and method name
   */
  public void addStaticMethodArgument(MethodCodeStaticMethodReference reference) {
    addStaticMethodReference(reference);
  }

  private void addStaticMethodReference(MethodCodeStaticMethodReference reference) {
    codeArguments.add(reference);
  }

  public void addCodeArgument(MethodCodePlaceholder<?> placeholder) {
    codeArguments.add(placeholder);
  }

  /**
   * Getter for the code format with placeholders.
   *
   * <p>Example: {@code "return $person:N.getName();"}
   *
   * @return the code format, e.g. {@code "return $person:N.getName();"}
   */
  public String getCodeFormat() {
    return codeFormat;
  }

  /**
   * Sets the code format with placeholders in the form {@code $name:X}, where {@code X} is the
   * placeholder kind (for example {@code S} for a string literal, {@code T} for a type-aware
   * insertion, {@code N} for a raw name).
   *
   * <p>Example: {@code setCodeFormat("return $person:N.getName();")}
   *
   * @param codeFormat the code format, e.g. {@code "return $person:N.getName();"}
   */
  public void setCodeFormat(String codeFormat) {
    this.codeFormat = codeFormat;
  }

  /**
   * Checks if this code DTO has code content.
   *
   * @return true if code format is not null and not blank
   */
  public boolean hasCode() {
    return !StringUtils.isBlank(codeFormat);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    CodeTemplateDto that = (CodeTemplateDto) o;
    return new EqualsBuilder()
        .append(codeFormat, that.codeFormat)
        .append(codeArguments, that.codeArguments)
        .isEquals();
  }

  @Override
  public int hashCode() {
    return new HashCodeBuilder(17, 37).append(codeFormat).append(codeArguments).toHashCode();
  }

  @Override
  public String toString() {
    return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
        .append("codeFormat", codeFormat)
        .append("codeArguments", codeArguments)
        .toString();
  }
}
