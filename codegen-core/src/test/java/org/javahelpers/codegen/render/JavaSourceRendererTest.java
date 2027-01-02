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

package org.javahelpers.codegen.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.RetentionPolicy;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.javahelpers.codegen.logging.SinkProcessingLogger;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.ClassFieldDtoBuilder;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDtoBuilder;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.method.CodeTemplateDto;
import org.javahelpers.codegen.model.method.CodeTemplateDtoBuilder;
import org.javahelpers.codegen.model.method.MethodCodePlaceholder;
import org.javahelpers.codegen.model.method.MethodCodeStaticMethodReference;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.javahelpers.codegen.util.ImportCollector;
import org.javahelpers.codegen.util.ImportResolution;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit tests for {@link JavaSourceRenderer}'s type/annotation/code-template rendering. */
class JavaSourceRendererTest {

  private static final ImportResolution NO_COLLISIONS = resolution(List.of());

  @Test
  void mapType_preservesAnnotationsOnOwnerArguments() {
    TypeName argument = TypeName.of(String.class);
    argument.addAnnotation(
        AnnotationDtoBuilder.create()
            .annotationType(new TypeName("org.jspecify.annotations", "Nullable"))
            .build());
    TypeName owner = new TypeNameGeneric(new TypeName("other", "Outer"), argument);
    TypeNameNested inner = new TypeNameNested(owner, "Inner");
    assertEquals(
        """
        other.Outer<java.lang.@Nullable String>.Inner""",
        JavaSourceRenderer.mapType(inner, importsFor(inner)));
  }

  @Test
  void rendersWildcardBoundsRecursively() {
    assertEquals("?", JavaSourceRenderer.mapType(new TypeNameWildcard(), NO_COLLISIONS));
    assertEquals(
        "? extends Number",
        JavaSourceRenderer.mapType(
            TypeNameWildcard.extendsBound(TypeName.of(Number.class)), NO_COLLISIONS));
    TypeName superBound =
        TypeNameWildcard.superBound(new TypeNameGeneric(List.class, String.class));
    assertEquals(
        "? super List<String>", JavaSourceRenderer.mapType(superBound, importsFor(superBound)));
    TypeNameGeneric listOfWildcard =
        new TypeNameGeneric(TypeName.of(List.class), List.of(new TypeNameWildcard()));
    assertEquals("List<?>", JavaSourceRenderer.mapType(listOfWildcard, importsFor(listOfWildcard)));
  }

  @Test
  void mapType_rendersPlainClassName() {
    assertEquals("String", JavaSourceRenderer.mapType(TypeName.of(String.class), NO_COLLISIONS));
  }

  @Test
  void mapType_rendersVariableName() {
    assertEquals("T", JavaSourceRenderer.mapType(new TypeNameVariable("T"), NO_COLLISIONS));
  }

  @Test
  void mapType_rendersPrimitive() {
    assertEquals("int", JavaSourceRenderer.mapType(TypeNamePrimitive.INT, NO_COLLISIONS));
  }

  @Test
  void mapType_rendersArrayOfInnerType() {
    assertEquals(
        "String[]",
        JavaSourceRenderer.mapType(new TypeNameArray(TypeName.of(String.class)), NO_COLLISIONS));
  }

  @Test
  void mapType_rendersGenericWithInnerArguments() {
    TypeNameGeneric generic = new TypeNameGeneric(List.class, String.class);
    assertEquals("List<String>", JavaSourceRenderer.mapType(generic, importsFor(generic)));
  }

  @Test
  void mapType_qualifiesCollidingGenericRawTypeOnly() {
    TypeNameGeneric generic = new TypeNameGeneric(List.class, String.class);
    assertEquals("java.util.List<String>", JavaSourceRenderer.mapType(generic, collisions("List")));
    assertEquals(
        "java.util.List<java.lang.String>",
        JavaSourceRenderer.mapType(generic, collisions("List", "String")));
  }

  @Test
  void mapType_rendersRawGenericWithoutArguments() {
    TypeNameGeneric generic = new TypeNameGeneric(List.class);
    assertEquals("List", JavaSourceRenderer.mapType(generic, importsFor(generic)));
  }

  @Test
  void mapType_rendersNestedTypeSimpleUnlessColliding() {
    TypeNameNested nested = new TypeNameNested(new TypeName("com.example", "Outer"), "Inner");
    assertEquals("Inner", JavaSourceRenderer.mapType(nested, importsFor(nested)));
    assertEquals(
        "com.example.Outer.Inner", JavaSourceRenderer.mapType(nested, collisions("Inner")));
  }

  @Test
  void mapType_rendersNestedGenericSimpleUnlessColliding() {
    TypeNameGeneric generic =
        new TypeNameGeneric(
            new TypeNameNested(new TypeName("com.example", "Outer"), "Pair"),
            TypeName.of(String.class));
    assertEquals("Pair<String>", JavaSourceRenderer.mapType(generic, importsFor(generic)));
    assertEquals(
        "com.example.Outer.Pair<String>", JavaSourceRenderer.mapType(generic, collisions("Pair")));
  }

  @Test
  void mapType_rendersParameterizedOwnerAndMemberArguments() {
    TypeName inner = TypeName.parse("test.Outer<String>.Inner<Integer>");
    assertEquals(
        "test.Outer<java.lang.String>.Inner<Integer>",
        JavaSourceRenderer.mapType(inner, NO_COLLISIONS));
  }

  @Test
  void mapType_prependsTypeUseAnnotations() {
    TypeName annotated = TypeName.of(String.class);
    AnnotationDto nonNull =
        AnnotationDtoBuilder.create().annotationType("test.anno", "NonNull").build();
    annotated.addAnnotation(nonNull);
    assertEquals("@NonNull String", JavaSourceRenderer.mapType(annotated, importsFor(annotated)));
  }

  @Test
  void mapType_namesValueWhenTypeUseAnnotationHasOtherMembers() {
    TypeName annotated = TypeName.of(String.class);
    annotated.addAnnotation(
        AnnotationDtoBuilder.create()
            .annotationType("test.anno", "Meta")
            .addMemberString("value", "x")
            .addMemberInt("order", 3)
            .build());

    assertEquals(
        """
        @Meta(value = "x", order = 3) String""",
        JavaSourceRenderer.mapType(annotated, importsFor(annotated)));
  }

  @Test
  void mapBoxedType_boxesAllPrimitives() {
    assertEquals(
        "Boolean", JavaSourceRenderer.mapBoxedType(TypeNamePrimitive.BOOLEAN, NO_COLLISIONS));
    assertEquals("Byte", JavaSourceRenderer.mapBoxedType(TypeNamePrimitive.BYTE, NO_COLLISIONS));
    assertEquals(
        "Character", JavaSourceRenderer.mapBoxedType(TypeNamePrimitive.CHAR, NO_COLLISIONS));
    assertEquals(
        "Double", JavaSourceRenderer.mapBoxedType(TypeNamePrimitive.DOUBLE, NO_COLLISIONS));
    assertEquals("Float", JavaSourceRenderer.mapBoxedType(TypeNamePrimitive.FLOAT, NO_COLLISIONS));
    assertEquals("Integer", JavaSourceRenderer.mapBoxedType(TypeNamePrimitive.INT, NO_COLLISIONS));
    assertEquals("Long", JavaSourceRenderer.mapBoxedType(TypeNamePrimitive.LONG, NO_COLLISIONS));
    assertEquals("Short", JavaSourceRenderer.mapBoxedType(TypeNamePrimitive.SHORT, NO_COLLISIONS));
    assertEquals("Void", JavaSourceRenderer.mapBoxedType(TypeNamePrimitive.VOID, NO_COLLISIONS));
  }

  @Test
  void mapBoxedType_passesThroughNonPrimitives() {
    assertEquals(
        "String", JavaSourceRenderer.mapBoxedType(TypeName.of(String.class), NO_COLLISIONS));
  }

  @Test
  void mapAnnotation_rendersMarkerWithoutMembers() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create().annotationType("test.anno", "Marker").build();
    assertEquals(
        "@Marker", JavaSourceRenderer.mapAnnotation(annotation, importsForAnnotations(annotation)));
  }

  @Test
  void mapAnnotation_namesValueWhenOtherMembersExist() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create()
            .annotationType("test.anno", "Meta")
            .member("value", "\"x\"")
            .member("order", "3")
            .build();
    assertEquals(
        """
        @Meta(value = "x", order = 3)""",
        JavaSourceRenderer.mapAnnotation(annotation, importsForAnnotations(annotation)));
  }

  @Test
  void mapAnnotation_qualifiesTypedMemberOnCollision() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create()
            .annotationType("test.anno", "Meta")
            .addMemberEnum("mode", RetentionPolicy.RUNTIME)
            .build();

    assertEquals(
        """
        @Meta(mode = RetentionPolicy.RUNTIME)""",
        JavaSourceRenderer.mapAnnotation(annotation, importsForAnnotations(annotation)));
    assertEquals(
        """
        @Meta(mode = java.lang.annotation.RetentionPolicy.RUNTIME)""",
        JavaSourceRenderer.mapAnnotation(
            annotation, importsForAnnotations(List.of("RetentionPolicy"), annotation)));
  }

  @Test
  void mapAnnotation_rendersAllMemberValueTypes() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create()
            .annotationType("test.anno", "Meta")
            .addMemberString("text", "a\"b\\c\n")
            .addMemberInt("count", 42)
            .addMemberBoolean("active", true)
            .addMemberClass("type", String.class)
            .addMemberEnum("mode", RetentionPolicy.RUNTIME)
            .member("raw", "{1, 2, 3}")
            .build();

    String expected =
        """
        @Meta(text = "a\\"b\\\\c\\n", count = 42, active = true, \
        type = String.class, mode = RetentionPolicy.RUNTIME, raw = {1, 2, 3})""";
    assertEquals(
        expected, JavaSourceRenderer.mapAnnotation(annotation, importsForAnnotations(annotation)));
  }

  @Test
  void mapAnnotation_rendersArrayMembersOfAllValueTypes() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create()
            .annotationType("test.anno", "Meta")
            .addMemberArray("names", ValueExpression.string("a"), ValueExpression.string("b"))
            .member(
                "types",
                ValueExpression.array(
                    new ValueExpression("String.class", TypeName.of(String.class)),
                    new ValueExpression("Integer.class", TypeName.of(Integer.class))))
            .member(
                "modes",
                ValueExpression.array(
                    new ValueExpression(
                        "RetentionPolicy.RUNTIME",
                        TypeName.of(java.lang.annotation.RetentionPolicy.class),
                        ValueExpression.Kind.ENUM_CONSTANT)))
            .build();

    assertEquals(
        """
        @Meta(names = {"a", "b"}, types = {String.class, Integer.class}, modes = {RetentionPolicy.RUNTIME})""",
        JavaSourceRenderer.mapAnnotation(annotation, importsForAnnotations(annotation)));
  }

  @Test
  void mapAnnotation_rendersSingleElementAndEmptyArraysWithBraces() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create()
            .annotationType("test.anno", "Meta")
            .addMemberArray("single", ValueExpression.string("x"))
            .member("empty", ValueExpression.array())
            .build();

    assertEquals(
        """
        @Meta(single = {"x"}, empty = {})""",
        JavaSourceRenderer.mapAnnotation(annotation, importsForAnnotations(annotation)));
  }

  @Test
  void mapAnnotation_qualifiesArrayElementTypesOnCollision() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create()
            .annotationType("test.anno", "Holders")
            .addMemberArrayAnnotations(
                "value", a -> a.annotationType("test.anno", "Holder").addMemberString("value", "x"))
            .build();

    assertEquals(
        """
        @Holders({@test.anno.Holder("x")})""",
        JavaSourceRenderer.mapAnnotation(
            annotation, importsForAnnotations(List.of("Holder"), annotation)));
  }

  @Test
  void mapAnnotation_wrapsFailuresInMapperException() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create()
            .annotationType(
                new TypeName("test.anno", "Broken") {
                  @Override
                  public List<AnnotationDto> getAnnotations() {
                    throw new IllegalStateException("boom");
                  }
                })
            .build();
    ImportResolution noCollisions = NO_COLLISIONS;
    assertThrows(
        RendererException.class, () -> JavaSourceRenderer.mapAnnotation(annotation, noCollisions));
  }

  @Test
  void mapInterfaceToTypeName_rendersSimpleAndParameterized() {
    InterfaceName plain = new InterfaceName("java.util.function", "Supplier");
    assertEquals(
        "Supplier", JavaSourceRenderer.mapInterfaceToTypeName(plain, importsForInterface(plain)));

    InterfaceName generic = new InterfaceName("java.util.function", "Supplier");
    generic.addTypeParameter(TypeName.of(String.class));
    assertEquals(
        "Supplier<String>",
        JavaSourceRenderer.mapInterfaceToTypeName(generic, importsForInterface(generic)));
  }

  @Test
  void mapInterfaceToTypeName_prependsTypeUseAnnotations() {
    InterfaceName iface = new InterfaceName("java.io", "Serializable");
    AnnotationDto marker = AnnotationDtoBuilder.create().annotationType("test.anno", "Tag").build();
    iface.addAnnotation(marker);
    assertEquals(
        "@Tag Serializable",
        JavaSourceRenderer.mapInterfaceToTypeName(
            iface, importsForInterface(iface, annotatedCarrier(marker))));
  }

  @Test
  void mapInterfaceToTypeName_wrapsFailuresInMapperException() {
    InterfaceName iface =
        new InterfaceName("java.io", "Serializable") {
          @Override
          public List<TypeName> getTypeParameters() {
            throw new IllegalStateException("boom");
          }
        };
    iface.addTypeParameter(TypeName.of(String.class));
    // hasTypeParameters() calls getTypeParameters() -> throws
    ImportResolution noCollisions = NO_COLLISIONS;
    assertThrows(
        RendererException.class,
        () -> JavaSourceRenderer.mapInterfaceToTypeName(iface, noCollisions));
  }

  @Test
  void resolveCodeTemplate_replacesStringAndTypePlaceholders() {
    CodeTemplateDto code =
        CodeTemplateDtoBuilder.create()
            .codeFormat("return $name:S, $type:T, $boxed:B, $raw:N;")
            .codeArgument("name", "val")
            .codeArgument("type", TypeNamePrimitive.INT)
            .codeArgument("boxed", TypeNamePrimitive.INT)
            .codeArgument("raw", "literal")
            .build();

    assertEquals(
        "return \"val\", int, Integer, literal;",
        JavaSourceRenderer.resolveCodeTemplate(code, NO_COLLISIONS));
  }

  @Test
  void resolveCodeTemplate_shortensImportedStaticMethod() {
    TypeName owner = new TypeName("example", "Factory");
    CodeTemplateDto code =
        CodeTemplateDtoBuilder.create()
            .codeFormat("return $create:T();")
            .codeArgument(new MethodCodeStaticMethodReference("create", "example.Factory.create"))
            .build();

    assertEquals(
        "return create();",
        JavaSourceRenderer.resolveCodeTemplate(code, resolutionWithStaticImport(owner, "create")));
  }

  @Test
  void resolveCodeTemplate_keepsNonImportedMethodQualified() {
    TypeName owner = new TypeName("example", "Factory");
    CodeTemplateDto code =
        CodeTemplateDtoBuilder.create()
            .codeFormat("return $other:T();")
            .codeArgument(new MethodCodeStaticMethodReference("other", owner, "other"))
            .build();

    assertEquals(
        "return example.Factory.other();",
        JavaSourceRenderer.resolveCodeTemplate(code, resolutionWithStaticImport(owner, "create")));
  }

  @Test
  void resolveCodeTemplate_doesNotShortenDifferentOwner() {
    CodeTemplateDto code =
        CodeTemplateDtoBuilder.create()
            .codeFormat("return $create:T();")
            .codeArgument(
                new MethodCodeStaticMethodReference(
                    "create", new TypeName("example", "Factory"), "create"))
            .build();

    assertEquals(
        "return example.Factory.create();",
        JavaSourceRenderer.resolveCodeTemplate(
            code, resolutionWithStaticImport(new TypeName("other", "Factory"), "create")));
  }

  @Test
  void resolveCodeTemplate_shortensWildcardImportedMethods() {
    TypeName owner = new TypeName("example", "Factory");
    CodeTemplateDto code =
        CodeTemplateDtoBuilder.create()
            .codeFormat("$create:T(); $reset:T();")
            .codeArgument(new MethodCodeStaticMethodReference("create", owner, "create"))
            .codeArgument(new MethodCodeStaticMethodReference("reset", owner, "reset"))
            .build();

    assertEquals(
        "create(); reset();",
        JavaSourceRenderer.resolveCodeTemplate(code, resolutionWithStarImport(owner)));
  }

  @Test
  void resolveCodeTemplate_shortensQualifiedStaticMethodConstructorWithImport() {
    CodeTemplateDto code = new CodeTemplateDto();
    code.setCodeFormat("return $create:T();");
    code.addCodeArgument(new MethodCodeStaticMethodReference("create", "example.Factory.create"));

    assertEquals(
        "return create();",
        JavaSourceRenderer.resolveCodeTemplate(
            code, resolutionWithStaticImport(new TypeName("example", "Factory"), "create")));
  }

  @Test
  void resolveCodeTemplate_qualifiesQualifiedStaticMethodConstructorWithoutImport() {
    CodeTemplateDto code = new CodeTemplateDto();
    code.setCodeFormat("return $create:T();");
    code.addCodeArgument(new MethodCodeStaticMethodReference("create", "example.Factory.create"));

    assertEquals(
        "return example.Factory.create();",
        JavaSourceRenderer.resolveCodeTemplate(code, NO_COLLISIONS));
  }

  @Test
  void resolveCodeTemplate_rejectsIncompleteQualifiedStaticMethodNames() {
    for (String qualifiedMethod :
        List.of(
            "",
            " ",
            "create",
            ".create",
            ".Factory.create",
            "example.Factory.",
            "example.Factory. ",
            "example..Factory.create")) {
      assertThrows(
          IllegalArgumentException.class,
          () -> new MethodCodeStaticMethodReference("create", qualifiedMethod));
    }
  }

  @Test
  void resolveCodeTemplate_resolvesExplicitDottedStaticMethodLabel() {
    MethodCodeStaticMethodReference reference =
        new MethodCodeStaticMethodReference("Factory.create", "example.Factory.create");
    assertEquals("Factory.create", reference.getLabel());
    assertEquals(new TypeName("example", "Factory"), reference.getValue());
    assertEquals("create", reference.getMethodName());
    CodeTemplateDto code = new CodeTemplateDto();
    code.setCodeFormat("return $Factory.create:T();");
    code.addCodeArgument(reference);

    assertEquals(
        "return example.Factory.create();",
        JavaSourceRenderer.resolveCodeTemplate(code, NO_COLLISIONS));
    assertEquals(
        "return create();",
        JavaSourceRenderer.resolveCodeTemplate(
            code, resolutionWithStaticImport(reference.getValue(), "create")));
  }

  @Test
  void resolveCodeTemplate_combinesExplicitStaticReferencesAndOrdinaryArguments() {
    CodeTemplateDto code =
        CodeTemplateDtoBuilder.create()
            .codeFormat(
                "$List:T values = $factory.empty:T(); return $factory.copy:T(values, $name:S);")
            .codeArgument("List", TypeName.of(List.class))
            .codeArgumentStaticMethod("factory.empty", "java.util.Collections.emptyList")
            .codeArgumentStaticMethod("factory.copy", "example.Factory.copy")
            .codeArgument("name", "result")
            .build();
    assertEquals(
        "List values = emptyList(); return Factory.copy(values, \"result\");",
        JavaSourceRenderer.resolveCodeTemplate(
            code,
            resolution(
                List.of(),
                List.of(
                    new RegularImport(TypeName.of(List.class)),
                    new RegularImport(new TypeName("example", "Factory")),
                    StaticImport.starImport(new TypeName("java.util", "Collections"))))));
    assertEquals(
        "List values = Collections.emptyList(); return example.Factory.copy(values, \"result\");",
        JavaSourceRenderer.resolveCodeTemplate(
            code,
            importing(
                List.of("Factory"), "java.util.List", "java.util.Collections", "example.Factory")));
  }

  @Test
  void staticMethodRegistrationRejectsInvalidReferencesWithoutMutatingTemplate() {
    CodeTemplateDto code = new CodeTemplateDto();
    assertThrows(
        IllegalArgumentException.class,
        () -> code.addStaticMethodArgument("factory.create", "create"));
    assertEquals(List.of(), code.getCodeArguments());
    CodeTemplateDtoBuilder builder = CodeTemplateDtoBuilder.create();
    assertThrows(
        IllegalArgumentException.class,
        () -> builder.codeArgumentStaticMethod("factory.create", ""));
  }

  @Test
  void resolveCodeTemplate_withoutImportsPreservesCollisionQualification() {
    CodeTemplateDto code =
        CodeTemplateDtoBuilder.create()
            .codeFormat("return $create:T();")
            .codeArgument(
                new MethodCodeStaticMethodReference(
                    "create", new TypeName("example", "Factory"), "create"))
            .build();

    assertEquals(
        "return example.Factory.create();",
        JavaSourceRenderer.resolveCodeTemplate(code, collisions("Factory")));
  }

  @Test
  void resolveCodeTemplate_doesNotShortenPlainTypePlaceholder() {
    TypeName owner = new TypeName("example", "Factory");
    CodeTemplateDto code =
        CodeTemplateDtoBuilder.create()
            .codeFormat("return $factory:T.create();")
            .codeArgument("factory", owner)
            .build();

    assertEquals(
        "return example.Factory.create();",
        JavaSourceRenderer.resolveCodeTemplate(code, resolutionWithStaticImport(owner, "create")));
  }

  @Test
  void resolveCodeTemplate_emptyTemplateRemainsEmpty() {
    CodeTemplateDto code = CodeTemplateDtoBuilder.create().codeFormat("").build();
    assertEquals("", JavaSourceRenderer.resolveCodeTemplate(code, NO_COLLISIONS));
  }

  @Test
  void resolveCodeTemplate_rejectsUnknownPlaceholderKinds() {
    CodeTemplateDto code =
        CodeTemplateDtoBuilder.create()
            .codeFormat("return $x:X;")
            .codeArgument(new MethodCodePlaceholder<String>("x", "v") {})
            .build();
    ImportResolution noCollisions = NO_COLLISIONS;
    assertThrows(
        RendererException.class, () -> JavaSourceRenderer.resolveCodeTemplate(code, noCollisions));
  }

  @Test
  void quote_escapesSpecialCharacters() {
    assertEquals("\"a\\\"b\\\\c\\n\\t\"", JavaSourceRenderer.quote("a\"b\\c\n\t"));
  }

  @Test
  void packageNameOf_stripsClassName() {
    assertEquals("java.util", JavaSourceRenderer.packageNameOf("java.util.List"));
    assertEquals("", JavaSourceRenderer.packageNameOf("List"));
  }

  @Test
  void mapAnnotation_rendersNestedAnnotationMember() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create()
            .annotationType("test.anno", "OuterMeta")
            .addMemberAnnotation(
                "inner",
                a -> a.annotationType("test.anno", "InnerMeta").addMemberString("value", "x"))
            .build();

    assertEquals(
        """
        @OuterMeta(inner = @InnerMeta("x"))""",
        JavaSourceRenderer.mapAnnotation(annotation, importsForAnnotations(annotation)));
  }

  @Test
  void mapAnnotation_namesNestedValueWhenOtherMembersExist() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create()
            .annotationType("test.anno", "OuterMeta")
            .addMemberAnnotation(
                "inner",
                a ->
                    a.annotationType("test.anno", "InnerMeta")
                        .addMemberString("value", "x")
                        .addMemberInt("order", 3))
            .build();

    assertEquals(
        """
        @OuterMeta(inner = @InnerMeta(value = "x", order = 3))""",
        JavaSourceRenderer.mapAnnotation(annotation, importsForAnnotations(annotation)));
  }

  @Test
  void mapAnnotation_rendersNestedAnnotationMemberWithTypedMembers() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create()
            .annotationType("test.anno", "OuterMeta")
            .addMemberAnnotation(
                "inner",
                a ->
                    a.annotationType("test.anno", "InnerMeta")
                        .addMemberEnum("mode", RetentionPolicy.RUNTIME))
            .build();

    assertEquals(
        """
        @OuterMeta(inner = @InnerMeta(mode = RetentionPolicy.RUNTIME))""",
        JavaSourceRenderer.mapAnnotation(annotation, importsForAnnotations(annotation)));
  }

  @Test
  void mapAnnotation_qualifiesCollidingNestedAnnotationType() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create()
            .annotationType("test.anno", "OuterMeta")
            .addMemberAnnotation("inner", a -> a.annotationType("test.anno", "InnerMeta"))
            .build();

    assertEquals(
        """
        @OuterMeta(inner = @test.anno.InnerMeta)""",
        JavaSourceRenderer.mapAnnotation(
            annotation, importsForAnnotations(List.of("InnerMeta"), annotation)));
  }

  @Test
  void nestedTypedValuesUseImportedOrQualifiedReferences() {
    var nested = new TypeNameNested(new TypeName("lib", "Outer"), "Value");
    var literal = new ValueExpression("Value.class", nested, ValueExpression.Kind.CLASS);
    assertEquals("Value.class", JavaSourceRenderer.mapValueExpression(literal, importsFor(nested)));
    assertEquals(
        "lib.Outer.Value.class",
        JavaSourceRenderer.mapValueExpression(literal, collisions("Value")));
    var constant = new ValueExpression("Value.ON", nested, ValueExpression.Kind.ENUM_CONSTANT);
    assertEquals(
        "lib.Outer.Value.ON", JavaSourceRenderer.mapValueExpression(constant, collisions("Value")));
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void qualifiedOwnerPreservesAnnotatedArrayArguments(boolean arrayAnnotation) {
    TypeName value = new TypeName("lib", "Value");
    var array = new TypeNameArray(value);
    (arrayAnnotation ? array : value)
        .addAnnotation(AnnotationDtoBuilder.create().annotationType("lib", "Mark").build());
    var owner = new TypeNameGeneric(new TypeName("lib", "Outer"), array);
    assertEquals(
        arrayAnnotation
            ? "lib.Outer<lib.Value @Mark []>.Inner"
            : "lib.Outer<lib.@Mark Value[]>.Inner",
        JavaSourceRenderer.mapType(new TypeNameNested(owner, "Inner"), importing("lib.Mark")));
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void staticReferencesEraseParameterizedEnclosingOwners(boolean collision) {
    TypeName owner =
        new TypeNameNested(
            new TypeNameGeneric(new TypeName("lib", "Outer"), TypeName.of(String.class)),
            "Factory");
    var code = new CodeTemplateDto();
    code.setCodeFormat("return $factory:T();");
    code.addStaticMethodArgument(new MethodCodeStaticMethodReference("factory", owner, "of"));
    ImportResolution resolution = collision ? collisions("Factory") : importing("lib.Outer");
    assertEquals(
        collision ? "return lib.Outer.Factory.of();" : "return Factory.of();",
        JavaSourceRenderer.resolveCodeTemplate(code, resolution));
  }

  @Test
  void arrayClassLiteralUsesStructuralType() {
    var array = new TypeNameArray(new TypeName("lib", "Value"));
    var literal =
        AnnotationDtoBuilder.create()
            .annotationType("lib", "Meta")
            .addMemberClass("value", array)
            .build()
            .getMembers()
            .get("value");
    assertEquals(
        "Value[].class", JavaSourceRenderer.mapValueExpression(literal, importsFor(array)));
    assertEquals(
        "lib.Value[].class", JavaSourceRenderer.mapValueExpression(literal, collisions("Value")));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("inspectionShapes")
  void inspectionHelpersTraverseTypeStructure(UnaryOperator<TypeName> shape) {
    TypeName nested =
        new TypeNameNested(
            new TypeNameGeneric(new TypeName("lib", "Outer"), TypeName.of(String.class)), "Inner");
    assertTrue(JavaSourceRenderer.hasParameterizedOwner(shape.apply(nested)));

    var winner = new TypeName("collision.first", "Value");
    var loser = new TypeName("collision.second", "Value");
    ImportResolution resolution = importing(List.of("Value"), "java.util.List", "lib.Outer");
    assertTrue(JavaSourceRenderer.requiresQualifiedType(shape.apply(loser), resolution));
    assertFalse(JavaSourceRenderer.requiresQualifiedType(shape.apply(winner), resolution));
    assertFalse(JavaSourceRenderer.hasParameterizedOwner(shape.apply(loser)));
  }

  @Test
  void inspectionHelpersHandleEmptyAndUnparameterizedTypes() {
    var empty = new TypeNameGeneric(new TypeName("lib", "Outer"), List.of());
    for (TypeName type :
        List.of(
            new TypeName("lib", "Value"),
            new TypeNameNested(new TypeName("lib", "Outer"), "Inner"),
            new TypeNameGeneric(List.class, String.class),
            empty,
            new TypeNameNested(empty, "Inner"),
            new TypeNameWildcard(),
            TypeNamePrimitive.INT)) {
      assertFalse(JavaSourceRenderer.hasParameterizedOwner(type));
      assertFalse(
          JavaSourceRenderer.requiresQualifiedType(
              type, importing("lib.Value", "lib.Outer", "java.util.List")));
    }
    assertFalse(JavaSourceRenderer.hasParameterizedOwner(null));
    assertFalse(JavaSourceRenderer.requiresQualifiedType(null, NO_COLLISIONS));
  }

  @Test
  void interfaceResolutionUsesRawIdentityWithoutCreatingTypeNames() {
    var winner = new InterfaceName("collision.first", "Contract");
    var loser = new InterfaceName("collision.second", "Contract");
    loser.addTypeParameter(TypeName.of(String.class));
    loser.addAnnotation(AnnotationDtoBuilder.create().annotationType("test", "Marker").build());
    var resolution = collisions("Contract");
    assertFalse(resolution.isFullyQualified(winner));
    assertTrue(resolution.isFullyQualified(loser));
    assertEquals("collision.second.Contract", loser.getRawQualifiedName());
    assertEquals(
        "@Marker collision.second.Contract<String>",
        JavaSourceRenderer.mapInterfaceToTypeName(loser, resolution));
    assertEquals("Contract", JavaSourceRenderer.mapInterfaceToTypeName(winner, resolution));
    var local = new InterfaceName("", "Local");
    assertEquals("Local", local.getRawQualifiedName());
    assertEquals("Local", JavaSourceRenderer.mapInterfaceToTypeName(local, NO_COLLISIONS));
  }

  @Test
  void mapValueExpression_templateUsesExactAndWildcardStaticImports() {
    TypeName owner = new TypeName("alpha", "Factory");
    CodeTemplateDto template = new CodeTemplateDto();
    template.setCodeFormat("$factory.of:T()");
    template.addStaticMethodArgument(
        new MethodCodeStaticMethodReference("factory.of", owner, "of"));
    ValueExpression expression = ValueExpression.template(template);

    assertEquals(
        "of()",
        JavaSourceRenderer.mapValueExpression(expression, resolutionWithStaticImport(owner, "of")));
    assertEquals(
        "of()", JavaSourceRenderer.mapValueExpression(expression, resolutionWithStarImport(owner)));
    assertEquals(
        "Factory.of()",
        JavaSourceRenderer.mapValueExpression(expression, importing("alpha.Factory")));
    assertEquals(
        "alpha.Factory.of()", JavaSourceRenderer.mapValueExpression(expression, NO_COLLISIONS));
    assertEquals(
        "alpha.Factory.of()",
        JavaSourceRenderer.mapValueExpression(expression, collisions("Factory")));
  }

  @Test
  void legacyStaticAccessUsesRawNestedOwnerWithoutStaticImportBinding() {
    TypeName owner =
        new TypeNameNested(
            new TypeNameGeneric(new TypeName("lib", "Outer"), TypeName.of(String.class)),
            "Factory");
    var expression = new ValueExpression("Factory.of()", owner, ValueExpression.Kind.RAW);
    assertEquals(
        "Factory.of()", JavaSourceRenderer.mapValueExpression(expression, importing("lib.Outer")));
    assertEquals(
        "lib.Outer.Factory.of()",
        JavaSourceRenderer.mapValueExpression(expression, resolutionWithStarImport(owner)));
    assertEquals(
        "lib.Outer.Factory.of()",
        JavaSourceRenderer.mapValueExpression(expression, collisions("Factory")));
    assertEquals(
        "unrelated()",
        JavaSourceRenderer.mapValueExpression(
            new ValueExpression("unrelated()", owner, ValueExpression.Kind.RAW),
            collisions("Factory")));
    assertEquals(
        "",
        JavaSourceRenderer.mapValueExpression(
            new ValueExpression("", owner, ValueExpression.Kind.RAW), collisions("Factory")));
  }

  private static Stream<Named<UnaryOperator<TypeName>>> inspectionShapes() {
    return Stream.of(
        Named.of("direct", type -> type),
        Named.of("array", TypeNameArray::new),
        Named.of(
            "multidimensional array",
            (UnaryOperator<TypeName>) type -> new TypeNameArray(new TypeNameArray(type))),
        Named.of("upper wildcard bound", (UnaryOperator<TypeName>) TypeNameWildcard::extendsBound),
        Named.of("lower wildcard bound", (UnaryOperator<TypeName>) TypeNameWildcard::superBound),
        Named.of(
            "generic argument",
            (UnaryOperator<TypeName>) type -> new TypeNameGeneric(TypeName.of(List.class), type)),
        Named.of(
            "generic raw type",
            (UnaryOperator<TypeName>) type -> new TypeNameGeneric(type, TypeName.of(String.class))),
        Named.of(
            "enclosing chain",
            (UnaryOperator<TypeName>)
                type -> new TypeNameNested(new TypeNameNested(type, "Middle"), "Deep")),
        Named.of(
            "empty generic wrapper",
            (UnaryOperator<TypeName>) type -> new TypeNameGeneric(type, List.of())),
        Named.of(
            "empty generic enclosing wrapper",
            (UnaryOperator<TypeName>)
                type -> new TypeNameNested(new TypeNameGeneric(type, List.of()), "Deep")));
  }

  private static ImportResolution collisions(String... simpleNames) {
    return resolution(List.of(simpleNames));
  }

  private static ImportResolution resolutionWithStaticImport(TypeName owner, String memberName) {
    return resolution(List.of(), List.of(new StaticImport(owner, memberName)));
  }

  private static ImportResolution resolutionWithStarImport(TypeName owner) {
    return resolution(List.of(), List.of(StaticImport.starImport(owner)));
  }

  private static ImportResolution resolution(List<String> collisions) {
    return resolution(collisions, List.of());
  }

  // Shape-test fixtures mirror production: every type a test renders is exact-imported, since the
  // collector would import it in real generation. Without that, correct Java semantics demand
  // qualification and the shape expectations would test an impossible state.
  /**
   * Hand-built exact-import fixture for intentional-state tests: scenarios deliberately testing
   * non-default resolution states (star imports, static imports, partial import coverage). Shape
   * tests use {@link #usingTypes} instead, which derives the production resolution from usage.
   */
  private static ImportResolution importing(String... qualifiedNames) {
    return importing(List.of(), qualifiedNames);
  }

  private static ImportResolution importing(List<String> collisions, String... qualifiedNames) {
    return resolution(
        collisions,
        Arrays.stream(qualifiedNames)
            .map(qualifiedName -> new RegularImport(TypeName.parse(qualifiedName)))
            .toList());
  }

  /**
   * Resolution production would produce for a compilation unit using the given types: the collector
   * sees them as field types and auto-imports everything importable, so tests mirror real
   * generation instead of hand-naming the imports a type would receive.
   */
  private static ImportResolution importsFor(TypeName... types) {
    return importsFor(List.of(), types);
  }

  private static ImportResolution importsFor(List<String> collisions, TypeName... types) {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create().packageName("test").name("Target").buildTarget();
    ClassDeclarationDto declaration = (ClassDeclarationDto) target.getDeclaration();
    int index = 0;
    for (TypeName type : types) {
      declaration.addField(
          ClassFieldDtoBuilder.create().fieldName("field" + index++).fieldType(type).build());
    }
    for (String simpleName : collisions) {
      target.addImport(new TypeName("collision.first", simpleName));
      target.addImport(new TypeName("collision.second", simpleName));
    }
    return new ImportCollector(target.getTypeName(), SinkProcessingLogger.noop())
        .collectImports(target)
        .generateImportResolution();
  }

  private static ImportResolution importsForInterface(
      InterfaceName iface, TypeName... additionalTypes) {
    TypeName[] types = new TypeName[additionalTypes.length + 1];
    types[0] = new TypeName(iface.getPackageName(), iface.getSimpleName());
    System.arraycopy(additionalTypes, 0, types, 1, additionalTypes.length);
    return importsFor(types);
  }

  private static ImportResolution importsForAnnotations(AnnotationDto... annotations) {
    return importsForAnnotations(List.of(), annotations);
  }

  private static ImportResolution importsForAnnotations(
      List<String> collisions, AnnotationDto... annotations) {
    return importsFor(
        collisions,
        Arrays.stream(annotations)
            .map(JavaSourceRendererTest::annotatedCarrier)
            .toArray(TypeName[]::new));
  }

  private static TypeName annotatedCarrier(AnnotationDto annotation) {
    TypeName carrier = TypeName.of(String.class);
    carrier.addAnnotation(annotation);
    return carrier;
  }

  private static ImportResolution resolution(
      List<String> collisions, Collection<? extends ImportStatement> imports) {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create().packageName("test").name("Target").buildTarget();
    imports.forEach(target::addImport);
    for (String simpleName : collisions) {
      target.addImport(new TypeName("collision.first", simpleName));
      target.addImport(new TypeName("collision.second", simpleName));
    }
    return new ImportCollector(target.getTypeName(), SinkProcessingLogger.noop())
        .collectImports(target)
        .generateImportResolution();
  }
}
