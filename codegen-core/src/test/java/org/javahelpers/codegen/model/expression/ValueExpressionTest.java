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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.junit.jupiter.api.Test;

/** Tests for {@link ValueExpression} construction invariants and equality. */
class ValueExpressionTest {

  @Test
  void textConstructorRejectsAnnotationKindWithoutPayload() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new ValueExpression("@Marker", ValueExpression.Kind.ANNOTATION));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ValueExpression("@Marker", null, ValueExpression.Kind.ANNOTATION));
  }

  @Test
  void annotationConstructorCarriesPayload() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create().annotationType("test", "Marker").build();
    ValueExpression expression = new ValueExpression(annotation);
    assertEquals(annotation, expression.getAnnotation());
    assertEquals("Marker", expression.getValue());
    assertEquals(ValueExpression.Kind.ANNOTATION, expression.getKind());
  }

  @Test
  void annotationConstructorRejectsNullBeforeDereferencing() {
    NullPointerException exception =
        assertThrows(NullPointerException.class, () -> new ValueExpression((AnnotationDto) null));
    assertEquals("annotation cannot be null", exception.getMessage());
  }

  @Test
  void differentNestedMemberValuesAreDistinguishable() {
    AnnotationDto first =
        AnnotationDtoBuilder.create()
            .annotationType("test", "Marker")
            .addMemberString("value", "a")
            .build();
    AnnotationDto second =
        AnnotationDtoBuilder.create()
            .annotationType("test", "Marker")
            .addMemberString("value", "b")
            .build();
    assertNotEquals(new ValueExpression(first), new ValueExpression(second));
  }

  @Test
  void equalNestedAnnotationsAreEqual() {
    AnnotationDto first =
        AnnotationDtoBuilder.create()
            .annotationType("test", "Marker")
            .addMemberString("value", "a")
            .build();
    AnnotationDto second =
        AnnotationDtoBuilder.create()
            .annotationType("test", "Marker")
            .addMemberString("value", "a")
            .build();
    assertEquals(new ValueExpression(first), new ValueExpression(second));
    assertEquals(new ValueExpression(first).hashCode(), new ValueExpression(second).hashCode());
  }
}
