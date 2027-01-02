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

package org.javahelpers.codegen.model.core;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.annotation.RetentionPolicy;
import java.util.*;
import java.util.stream.Stream;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.declaration.*;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.javadoc.JavadocCodeBlockDtoBuilder;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.javadoc.JavadocTagDto;
import org.javahelpers.codegen.model.method.*;
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.codegen.model.type.GenericParameterDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

/** Each committed builder constructs complete state, including collection properties. */
class CodegenDtoBuildersTest {

  @Test
  void javadocDescriptionAppendAndCopyBehaveConsistently() {
    JavadocDto javadoc = new JavadocDto();
    assertNull(javadoc.getDescription());
    javadoc.setDescription("A value");
    javadoc.appendDescription("and more").appendDescriptionLine("details");
    assertEquals("A value and more\ndetails", javadoc.getDescription());
    JavadocDto copy = new JavadocDtoBuilder(javadoc).build();
    assertEquals(javadoc, copy);
    copy.setDescription(null);
    assertNull(copy.getDescription());
    assertFalse(copy.hasContent());
    assertEquals("A value and more\ndetails", javadoc.getDescription());
  }

  private static final AnnotationDto ANNOTATION =
      AnnotationDtoBuilder.create()
          .annotationType(Deprecated.class)
          .member("since", "\"1\"")
          .build();
  private static final MethodCodePlaceholder<?> ARGUMENT =
      new MethodCodeStringPlaceholder("value", "message");

  @Test
  void staticFlagNoArgSetsTrue() {
    assertTrue(MethodDtoBuilder.create().methodName("apply").isStatic().build().isStatic());
    assertFalse(MethodDtoBuilder.create().methodName("apply").build().isStatic());
  }

  @Test
  void finalFlagParticipatesInMethodContracts() {
    MethodDto instanceMethod = MethodDtoBuilder.create().methodName("apply").build();
    MethodDto finalMethod = MethodDtoBuilder.create().methodName("apply").isFinal().build();

    assertNotEquals(instanceMethod, finalMethod);
    assertNotEquals(new MethodDtoBuilder(instanceMethod), new MethodDtoBuilder(finalMethod));
    assertEquals(
        "public final void apply()",
        MethodDtoBuilder.create()
            .methodName("apply")
            .modifier(AccessModifier.PUBLIC)
            .isFinal(true)
            .build()
            .toString());
  }

  @Test
  void buildsAnnotation() {
    AnnotationDto dto =
        AnnotationDtoBuilder.create()
            .annotationType(Deprecated.class)
            .member("since", "\"2\"")
            .build();
    assertEquals(TypeName.of(Deprecated.class), dto.getAnnotationType());
    assertEquals("\"2\"", dto.getMembers().get("since").getValue());
  }

  @Test
  void buildsTypedValueExpressions() {
    AnnotationDto dto =
        AnnotationDtoBuilder.create()
            .annotationType(SuppressWarnings.class)
            .addMemberString("text", "a\"b\\c\n")
            .addMemberClass("type", String.class)
            .addMemberEnum("mode", RetentionPolicy.RUNTIME)
            .build();

    assertEquals("a\"b\\c\n", dto.getMembers().get("text").getValue());
    assertEquals("String.class", dto.getMembers().get("type").getValue());
    assertEquals("RetentionPolicy.RUNTIME", dto.getMembers().get("mode").getValue());
    assertEquals(ValueExpression.Kind.STRING, dto.getMembers().get("text").getKind());
    assertEquals(ValueExpression.Kind.CLASS, dto.getMembers().get("type").getKind());
    assertEquals(ValueExpression.Kind.ENUM_CONSTANT, dto.getMembers().get("mode").getKind());
    assertEquals(TypeName.of(String.class), dto.getMembers().get("type").getReferencedType());
    assertEquals(
        TypeName.of(RetentionPolicy.class), dto.getMembers().get("mode").getReferencedType());
  }

  @Test
  void buildsAllMemberValueTypes() {
    AnnotationDto dto =
        AnnotationDtoBuilder.create()
            .annotationType(SuppressWarnings.class)
            .addMemberString("text", "plain")
            .addMemberInt("count", 42)
            .addMemberBoolean("active", true)
            .addMemberClass("type", String.class)
            .addMemberEnum("mode", RetentionPolicy.RUNTIME)
            .member("raw", "{1, 2, 3}")
            .build();

    // every member value type ends up in the expected print-out form
    assertMembers(
        """
        text = plain
        count = 42
        active = true
        type = String.class
        mode = RetentionPolicy.RUNTIME
        raw = {1, 2, 3}""",
        dto);
    assertMembersContain("count = 42", dto);
    assertEquals(ValueExpression.Kind.RAW, dto.getMembers().get("raw").getKind());
    assertEquals(ValueExpression.Kind.NUMBER, dto.getMembers().get("count").getKind());
  }

  /**
   * Asserts that the members of {@code dto} render exactly as the expected {@code key = value}
   * lines, one per line in declaration order.
   */
  private static void assertMembers(String expected, AnnotationDto dto) {
    assertEquals(expected, renderMembers(dto));
  }

  /** Asserts that the rendered members of {@code dto} contain the given line. */
  private static void assertMembersContain(String expectedLine, AnnotationDto dto) {
    org.junit.jupiter.api.Assertions.assertTrue(
        renderMembers(dto).contains(expectedLine),
        () -> "expected member line '" + expectedLine + "' in:\n" + renderMembers(dto));
  }

  private static String renderMembers(AnnotationDto dto) {
    return dto.getMembers().entrySet().stream()
        .map(e -> e.getKey() + " = " + e.getValue().getValue())
        .collect(java.util.stream.Collectors.joining("\n"));
  }

  @Test
  void buildsClassField() {
    ClassFieldDto dto =
        ClassFieldDtoBuilder.create().fieldName("names").fieldType(List.class).build();
    assertEquals("names", dto.getFieldName());
    assertEquals(TypeName.of(List.class), dto.getFieldType());
  }

  @Test
  void buildsParameter() {
    MethodParameterDto dto = parameter();
    assertEquals("value", dto.getParameterName());
    assertEquals(TypeName.of(String.class), dto.getParameterType());
    assertEquals(List.of(ANNOTATION), dto.getAnnotations());
  }

  @Test
  void buildsMethod() {
    MethodParameterDto parameter = parameter();
    GenericParameterDto generic = generic();
    MethodCodeDto code = code();
    MethodDto dto =
        MethodDtoBuilder.create()
            .methodName("render")
            .isStatic(true)
            .parameter(parameter)
            .genericParameter(generic)
            .annotation(ANNOTATION)
            .methodCodeDto(code)
            .build();
    assertEquals("render", dto.getMethodName());
    assertEquals(true, dto.isStatic());
    assertEquals(List.of(parameter), dto.getParameters());
    assertEquals(List.of(generic), dto.getGenericParameters());
    assertEquals(List.of(ANNOTATION), dto.getAnnotations());
    assertCode(dto.getMethodCodeDto());
    assertNotSame(code, dto.getMethodCodeDto());
    code.addCodeArgument(new MethodCodeStringPlaceholder("other", "value"));
    assertEquals(List.of(ARGUMENT), dto.getMethodCodeDto().getCodeArguments());
  }

  @Test
  void buildsConstructor() {
    MethodParameterDto parameter = parameter();
    MethodCodeDto code = code();
    ConstructorDto dto =
        ConstructorDtoBuilder.create()
            .parameter(parameter)
            .annotation(ANNOTATION)
            .methodCodeDto(code)
            .build();
    assertEquals(List.of(parameter), dto.getParameters());
    assertEquals(List.of(ANNOTATION), dto.getAnnotations());
    assertCode(dto.getMethodCodeDto());
  }

  @Test
  void buildsGenericParameter() {
    GenericParameterDto dto = generic();
    assertEquals("T", dto.getName());
    assertEquals(List.of(TypeName.of(Number.class)), dto.getUpperBounds());
  }

  @Test
  void buildsNestedType() {
    MethodDto method = MethodDtoBuilder.create().methodName("apply").build();
    ClassDeclarationDto dto =
        ClassDeclarationDtoBuilder.create()
            .name("Factory")
            .method(method)
            .annotation(ANNOTATION)
            .build();
    assertEquals("Factory", dto.getName());
    assertEquals(List.of(method), dto.getMethods());
    assertEquals(List.of(ANNOTATION), dto.getAnnotations());
  }

  @Test
  void buildsJavadoc() {
    JavadocTagDto tag = new JavadocTagDto("return", "a value");
    JavadocDto dto = JavadocDtoBuilder.create().description("Summary").tag(tag).build();
    assertEquals("Summary", dto.getDescription());
    assertEquals(List.of(tag), dto.getTags());
  }

  @TestFactory
  Stream<DynamicTest> copiesJavadocDescriptionAndTags() {
    return Stream.of("Summary", "Rate 100%", "Placeholder %s", "")
        .map(
            description ->
                DynamicTest.dynamicTest(
                    "copies description: " + description,
                    () -> {
                      JavadocTagDto originalTag = new JavadocTagDto("since", "1.0");
                      JavadocTagDto additionalTag = new JavadocTagDto("return", "a value");
                      JavadocDto original = new JavadocDto(description, List.of(originalTag));
                      var example =
                          JavadocCodeBlockDtoBuilder.create().codeFormat("example();").build();
                      original.setExampleUsageCodeBlock(example);

                      assertAll(
                          () -> {
                            JavadocDto copy = new JavadocDtoBuilder(original).build();
                            assertEquals(description, copy.getDescription());
                            assertEquals(List.of(originalTag), copy.getTags());
                            assertNotSame(example, copy.getExampleUsageCodeBlock());
                            assertEquals(
                                example.getCodeFormat(),
                                copy.getExampleUsageCodeBlock().getCodeFormat());
                          },
                          () -> {
                            JavadocDto modified = original.with(b -> b.tag(additionalTag));
                            assertEquals(description, modified.getDescription());
                            assertEquals(List.of(originalTag, additionalTag), modified.getTags());
                            assertNotSame(example, modified.getExampleUsageCodeBlock());
                            assertEquals(
                                example.getCodeFormat(),
                                modified.getExampleUsageCodeBlock().getCodeFormat());
                          });
                      assertEquals(description, original.getDescription());
                      assertEquals(List.of(originalTag), original.getTags());
                    }));
  }

  @Test
  void copiesJavadocWithoutDescription() {
    JavadocTagDto tag = new JavadocTagDto("since", "1.0");
    JavadocDto original = new JavadocDto();
    original.getTags().add(tag);

    JavadocDtoBuilder copy = assertDoesNotThrow(() -> new JavadocDtoBuilder(original));
    JavadocDto copied = copy.build();
    assertNull(copied.getDescription());
    assertEquals(List.of(tag), copied.getTags());
    assertNull(JavadocDtoBuilder.create().build().getDescription());

    JavadocDto modified = original.with(b -> b.tag("return", "a value"));
    assertNull(modified.getDescription());
    assertEquals(List.of(tag, new JavadocTagDto("return", "a value")), modified.getTags());
    modified = original.with(b -> b.description("Summary"));
    assertEquals("Summary", modified.getDescription());
    assertEquals(List.of(tag), modified.getTags());
    assertNull(original.getDescription());
    assertEquals(List.of(tag), original.getTags());
  }

  @Test
  void javadocDescriptionIsLiteralUnlessExplicitlyFormatted() {
    assertEquals(
        "Rate 100%", JavadocDtoBuilder.create().description("Rate 100%").build().getDescription());
    assertEquals(
        "100%", JavadocDtoBuilder.create().description(() -> "100%").build().getDescription());
    assertEquals(
        "100%",
        JavadocDtoBuilder.create().description(sb -> sb.append("100%")).build().getDescription());
    assertEquals(
        "100% done",
        JavadocDtoBuilder.create().description("%s done", "100%").build().getDescription());
    assertNull(JavadocDtoBuilder.create().description((String) null).build().getDescription());
  }

  @Test
  void setsJavadocDescriptionLiterally() {
    JavadocDto dto = new JavadocDto();
    dto.setDescription("Rate 100% with %s unchanged");
    assertEquals("Rate 100% with %s unchanged", dto.getDescription());
    dto.setDescription(null);
    assertNull(dto.getDescription());
  }

  @Test
  void buildsCodeTemplate() {
    assertCode(
        CodeTemplateDtoBuilder.create()
            .codeFormat("return $value:S;")
            .codeArgument(ARGUMENT)
            .build());
  }

  @Test
  void buildsMethodCode() {
    assertCode(code());
  }

  @Test
  void buildsJavadocCodeBlock() {
    assertCode(
        JavadocCodeBlockDtoBuilder.create()
            .codeFormat("return $value:S;")
            .codeArgument(ARGUMENT)
            .build());
  }

  @Test
  void buildsGenerationTarget() {
    InterfaceName contract = new InterfaceName("java.lang", "Runnable");
    ClassDeclarationDto dto =
        ClassDeclarationDtoBuilder.create()
            .name("Target")
            .field(f -> f.fieldName("value").fieldType(String.class))
            .method(m -> m.methodName("apply"))
            .constructor(c -> {})
            .genericParameter(g -> g.name("T").upperBound(TypeName.of(Number.class)))
            .interfaceType(Runnable.class)
            .nestedClass(n -> n.name("Factory"))
            .annotation(ANNOTATION)
            .build();
    assertEquals("Target", dto.getName());
    assertEquals("value", dto.getFields().get(0).getFieldName());
    assertEquals("apply", dto.getMethods().get(0).getMethodName());
    assertEquals(1, dto.getConstructors().size());
    assertEquals("T", dto.getGenerics().get(0).getName());
    assertEquals(List.of(contract), dto.getInterfaces());
    assertEquals("Factory", dto.getNestedTypes().get(0).getName());
    assertEquals(List.of(ANNOTATION), dto.getAnnotations());
  }

  @Test
  void structuredBodyRejectsNullAndSupportsSelfAssignment() {
    MethodDto dto = MethodDtoBuilder.create().methodName("apply").methodCodeDto(code()).build();
    MethodDtoBuilder builder = new MethodDtoBuilder(dto).methodCodeDto((MethodCodeDto) null);
    assertThrows(NullPointerException.class, builder::build);
    assertCode(dto.getMethodCodeDto());
    MethodDto copy = dto.with(b -> b.methodCodeDto(dto.getMethodCodeDto()));
    assertCode(copy.getMethodCodeDto());
    assertNotSame(dto.getMethodCodeDto(), copy.getMethodCodeDto());
    assertCode(dto.getMethodCodeDto());
    dto.getMethodCodeDto().setCodeFormat("changed");
    dto.getMethodCodeDto().addCodeArgument(new MethodCodeStringPlaceholder("other", "value"));
    assertCode(copy.getMethodCodeDto());
  }

  private static MethodParameterDto parameter() {
    return MethodParameterDtoBuilder.create()
        .parameterName("value")
        .parameterTypeName(String.class)
        .annotations(List.of(ANNOTATION))
        .build();
  }

  private static GenericParameterDto generic() {
    return GenericParameterDtoBuilder.create()
        .name("T")
        .upperBounds(List.of(TypeName.of(Number.class)))
        .build();
  }

  private static MethodCodeDto code() {
    return MethodCodeDtoBuilder.create()
        .codeFormat("return $value:S;")
        .codeArguments(List.of(ARGUMENT))
        .build();
  }

  private static void assertCode(CodeTemplateDto dto) {
    assertEquals("return $value:S;", dto.getCodeFormat());
    assertEquals(List.of(ARGUMENT), dto.getCodeArguments());
  }
}
