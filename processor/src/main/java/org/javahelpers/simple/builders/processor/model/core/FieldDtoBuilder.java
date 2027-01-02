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

import java.util.function.Consumer;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.method.CodeTemplateDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;

/**
 * Builder for {@link FieldDto}: fluent assembly of builder-domain class fields, including helper
 * methods building the initializer through the core template builder so typed references are
 * registered the same way as everywhere else (issue #580).
 */
public class FieldDtoBuilder {

  private final FieldDto instance = new FieldDto();

  private FieldDtoBuilder() {}

  /**
   * Creates a new builder.
   *
   * @return the new builder instance
   */
  public static FieldDtoBuilder create() {
    return new FieldDtoBuilder();
  }

  /**
   * Sets the field name.
   *
   * @param fieldName the field name
   * @return this builder
   */
  public FieldDtoBuilder fieldName(String fieldName) {
    instance.setFieldName(fieldName);
    return this;
  }

  /**
   * Sets the field type.
   *
   * @param fieldType the field type
   * @return this builder
   */
  public FieldDtoBuilder fieldType(TypeName fieldType) {
    instance.setFieldType(fieldType);
    return this;
  }

  /**
   * Sets the visibility.
   *
   * @param visibility the access modifier
   * @return this builder
   */
  public FieldDtoBuilder visibility(AccessModifier visibility) {
    instance.setVisibility(visibility);
    return this;
  }

  /**
   * Sets the javadoc.
   *
   * @param javaDoc the javadoc
   * @return this builder
   */
  public FieldDtoBuilder javaDoc(JavadocDto javaDoc) {
    instance.setJavaDoc(javaDoc);
    return this;
  }

  /**
   * Adds an annotation.
   *
   * @param annotation the annotation
   * @return this builder
   */
  public FieldDtoBuilder annotation(AnnotationDto annotation) {
    instance.getAnnotations().add(annotation);
    return this;
  }

  /**
   * Sets the initializer expression.
   *
   * @param initializer the initializer expression
   * @return this builder
   */
  public FieldDtoBuilder initializer(ValueExpression initializer) {
    instance.setInitializer(initializer);
    return this;
  }

  /**
   * Sets a template initializer, built through the core template builder: typed references and
   * static method arguments registered on it are auto-recognized by core's import collection, so no
   * import handling is needed.
   *
   * @param templateBuilderConsumer consumer building the initializer template
   * @return this builder
   */
  public FieldDtoBuilder templateInitializer(
      Consumer<CodeTemplateDtoBuilder> templateBuilderConsumer) {
    CodeTemplateDtoBuilder builder = CodeTemplateDtoBuilder.create();
    templateBuilderConsumer.accept(builder);
    instance.setInitializer(ValueExpression.template(builder.build()));
    return this;
  }

  /**
   * Builds the field.
   *
   * @return the field
   */
  public FieldDto build() {
    return instance;
  }
}
