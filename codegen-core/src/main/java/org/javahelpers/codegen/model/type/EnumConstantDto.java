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

package org.javahelpers.codegen.model.type;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.javahelpers.codegen.model.expression.ValueExpression;

/**
 * A single enum constant: its name plus optional constructor argument expressions, e.g. {@code
 * FAST(100)} in {@code enum Speed { FAST(100) }}. Arguments are {@link ValueExpression} value
 * expressions — the same model as annotation members, including typed references whose imports are
 * collected during generation.
 */
public class EnumConstantDto {

  private String name;

  private final List<ValueExpression> arguments = new ArrayList<>();

  /**
   * Gets the constructor argument expressions.
   *
   * @return mutable list of argument expressions in source syntax
   */
  public List<ValueExpression> getArguments() {
    return arguments;
  }

  /**
   * Adds a constructor argument expression.
   *
   * @param argument argument in source syntax, e.g. {@code "100"} or {@code "Mode.FAST"}
   */
  public void addArgument(ValueExpression argument) {
    this.arguments.add(Objects.requireNonNull(argument, "argument cannot be null"));
  }

  /**
   * Adds a constructor argument as raw source expression, e.g. {@code "100"}.
   *
   * @param expression argument in source syntax, rendered verbatim
   */
  public void addArgument(String expression) {
    addArgument(new ValueExpression(expression, ValueExpression.Kind.RAW));
  }

  /**
   * Gets the constant name.
   *
   * @return constant name
   */
  public String getName() {
    return name;
  }

  /**
   * Sets the constant name.
   *
   * @param name constant name
   */
  public void setName(String name) {
    this.name = Objects.requireNonNull(name, "name cannot be null");
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof EnumConstantDto other)) {
      return false;
    }
    return Objects.equals(name, other.name) && arguments.equals(other.arguments);
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, arguments);
  }

  @Override
  public String toString() {
    if (name == null) {
      return super.toString();
    }
    return arguments.isEmpty() ? name : name + "(" + arguments.size() + " args)";
  }
}
