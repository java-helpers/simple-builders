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

import java.util.Objects;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * Builder for {@link AnnotationElementDto}. Deliberately standalone rather than extending {@link
 * MethodDtoBuilder}: annotation elements are implicitly public abstract, cannot have parameters,
 * generic parameters, a body or modifiers — so the element builder exposes only what is legal.
 *
 * <h4>Example:</h4>
 *
 * <pre>{@code
 * AnnotationElementDtoBuilder.create().methodName("value").returnType(String.class).defaultValue("\"x\"");
 * }</pre>
 */
public class AnnotationElementDtoBuilder {

  private final AnnotationElementDto instance = new AnnotationElementDto();

  /**
   * Creates a new builder instance.
   *
   * @return new builder
   */
  public static AnnotationElementDtoBuilder create() {
    return new AnnotationElementDtoBuilder();
  }

  /** Default constructor. */
  public AnnotationElementDtoBuilder() {}

  /**
   * Copy constructor, pre-filling the builder from an existing instance.
   *
   * @param source the instance to copy values from
   */
  public AnnotationElementDtoBuilder(AnnotationElementDto source) {
    instance.setMethodName(source.getMethodName());
    instance.setReturnType(source.getReturnType());
    instance.setJavadoc(source.getJavadoc());
    instance.setDefaultValue(source.getDefaultValue());
    source.getAnnotations().forEach(instance::addAnnotation);
  }

  /**
   * Sets the element name.
   *
   * @param methodName the element name
   * @return current instance of builder
   */
  public AnnotationElementDtoBuilder methodName(String methodName) {
    instance.setMethodName(Objects.requireNonNull(methodName, "methodName"));
    return this;
  }

  /**
   * Sets the element type.
   *
   * @param returnType the element type
   * @return current instance of builder
   */
  public AnnotationElementDtoBuilder returnType(TypeName returnType) {
    instance.setReturnType(returnType);
    return this;
  }

  /**
   * Sets the element type.
   *
   * @param returnType the element type
   * @return current instance of builder
   */
  public AnnotationElementDtoBuilder returnType(Class<?> returnType) {
    return returnType(TypeName.of(returnType));
  }

  /**
   * Sets the default expression of the element.
   *
   * @param value the default expression
   * @return current instance of builder
   */
  public AnnotationElementDtoBuilder defaultValue(ValueExpression value) {
    instance.setDefaultValue(value);
    return this;
  }

  /**
   * Sets the default expression of the element as raw expression text.
   *
   * @param value the default expression text
   * @return current instance of builder
   */
  public AnnotationElementDtoBuilder defaultValue(String value) {
    return defaultValue(new ValueExpression(value));
  }

  /**
   * Sets the javadoc of the element.
   *
   * @param javadoc the javadoc
   * @return current instance of builder
   */
  public AnnotationElementDtoBuilder javadoc(JavadocDto javadoc) {
    instance.setJavadoc(javadoc);
    return this;
  }

  /**
   * Adds an annotation to the element.
   *
   * @param annotation the annotation
   * @return current instance of builder
   */
  public AnnotationElementDtoBuilder annotation(AnnotationDto annotation) {
    instance.addAnnotation(annotation);
    return this;
  }

  /**
   * Builds the configured element instance.
   *
   * @return the element
   */
  public AnnotationElementDto build() {
    if (instance.getMethodName() == null) {
      throw new IllegalStateException(
          "Required field 'methodName' must be set before calling build()");
    }
    return instance;
  }
}
