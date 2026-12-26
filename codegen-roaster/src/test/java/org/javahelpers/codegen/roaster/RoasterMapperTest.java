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

package org.javahelpers.codegen.roaster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.annotation.RetentionPolicy;
import java.util.List;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.expression.ValueExpression;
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
import org.javahelpers.codegen.roaster.exceptions.RoasterMapperException;
import org.javahelpers.codegen.util.ImportCollector.CollidingSimpleNames;
import org.junit.jupiter.api.Test;

/** Unit tests for {@link RoasterMapper}'s type/annotation/code-template rendering. */
class RoasterMapperTest {

  private static CollidingSimpleNames collisions(String... simpleNames) {
    CollidingSimpleNames collisions = new CollidingSimpleNames();
    for (String simpleName : simpleNames) {
      collisions.add(simpleName);
    }
    return collisions;
  }

  @Test
  void mapType_preservesAnnotationsOnOwnerArguments() {
    TypeName argument = TypeName.of(String.class);
    argument.addAnnotation(
        AnnotationDtoBuilder.create()
            .annotationType(new TypeName("org.jspecify.annotations", "Nullable"))
            .build());
    TypeName owner = new TypeNameGeneric(new TypeName("other", "Outer"), argument);
    assertEquals(
        """
        other.Outer<java.lang.@Nullable String>.Inner""",
        RoasterMapper.mapType(new TypeNameNested(owner, "Inner"), collisions()));
  }

  @Test
  void rendersWildcardBoundsRecursively() {
    assertEquals("?", RoasterMapper.mapType(new TypeNameWildcard(), collisions()));
    assertEquals(
        "? extends Number",
        RoasterMapper.mapType(
            TypeNameWildcard.extendsBound(TypeName.of(Number.class)), collisions()));
    assertEquals(
        "? super List<String>",
        RoasterMapper.mapType(
            TypeNameWildcard.superBound(new TypeNameGeneric(List.class, String.class)),
            collisions()));
    assertEquals(
        "List<?>",
        RoasterMapper.mapType(
            new TypeNameGeneric(TypeName.of(List.class), List.of(new TypeNameWildcard())),
            collisions()));
  }

  @Test
  void mapType_rendersPlainClassName() {
    assertEquals("String", RoasterMapper.mapType(TypeName.of(String.class), collisions()));
  }

  @Test
  void mapType_rendersVariableName() {
    assertEquals("T", RoasterMapper.mapType(new TypeNameVariable("T"), collisions()));
  }

  @Test
  void mapType_rendersPrimitive() {
    assertEquals("int", RoasterMapper.mapType(TypeNamePrimitive.INT, collisions()));
  }

  @Test
  void mapType_rendersArrayOfInnerType() {
    assertEquals(
        "String[]",
        RoasterMapper.mapType(new TypeNameArray(TypeName.of(String.class)), collisions()));
  }

  @Test
  void mapType_rendersGenericWithInnerArguments() {
    TypeNameGeneric generic = new TypeNameGeneric(List.class, String.class);
    assertEquals("List<String>", RoasterMapper.mapType(generic, collisions()));
  }

  @Test
  void mapType_qualifiesCollidingGenericRawTypeOnly() {
    TypeNameGeneric generic = new TypeNameGeneric(List.class, String.class);
    assertEquals("java.util.List<String>", RoasterMapper.mapType(generic, collisions("List")));
    assertEquals(
        "java.util.List<java.lang.String>",
        RoasterMapper.mapType(generic, collisions("List", "String")));
  }

  @Test
  void mapType_rendersRawGenericWithoutArguments() {
    TypeNameGeneric generic = new TypeNameGeneric(List.class);
    assertEquals("List", RoasterMapper.mapType(generic, collisions()));
  }

  @Test
  void mapType_rendersNestedTypeSimpleUnlessColliding() {
    TypeNameNested nested = new TypeNameNested(new TypeName("com.example", "Outer"), "Inner");
    assertEquals("Inner", RoasterMapper.mapType(nested, collisions()));
    assertEquals("com.example.Outer.Inner", RoasterMapper.mapType(nested, collisions("Inner")));
  }

  @Test
  void mapType_rendersNestedGenericSimpleUnlessColliding() {
    TypeNameGeneric generic =
        new TypeNameGeneric(
            new TypeNameNested(new TypeName("com.example", "Outer"), "Pair"),
            TypeName.of(String.class));
    assertEquals("Pair<String>", RoasterMapper.mapType(generic, collisions()));
    assertEquals(
        "com.example.Outer.Pair<String>", RoasterMapper.mapType(generic, collisions("Pair")));
  }

  @Test
  void mapType_rendersParameterizedOwnerAndMemberArguments() {
    TypeName inner = TypeName.parse("test.Outer<String>.Inner<Integer>");
    assertEquals(
        "test.Outer<java.lang.String>.Inner<Integer>", RoasterMapper.mapType(inner, collisions()));
  }

  @Test
  void mapType_prependsTypeUseAnnotations() {
    TypeName annotated = TypeName.of(String.class);
    AnnotationDto nonNull =
        AnnotationDtoBuilder.create().annotationType("test.anno", "NonNull").build();
    annotated.addAnnotation(nonNull);
    assertEquals("@NonNull String", RoasterMapper.mapType(annotated, collisions()));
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
        RoasterMapper.mapType(annotated, collisions()));
  }

  @Test
  void mapBoxedType_boxesAllPrimitives() {
    assertEquals("Boolean", RoasterMapper.mapBoxedType(TypeNamePrimitive.BOOLEAN, collisions()));
    assertEquals("Byte", RoasterMapper.mapBoxedType(TypeNamePrimitive.BYTE, collisions()));
    assertEquals("Character", RoasterMapper.mapBoxedType(TypeNamePrimitive.CHAR, collisions()));
    assertEquals("Double", RoasterMapper.mapBoxedType(TypeNamePrimitive.DOUBLE, collisions()));
    assertEquals("Float", RoasterMapper.mapBoxedType(TypeNamePrimitive.FLOAT, collisions()));
    assertEquals("Integer", RoasterMapper.mapBoxedType(TypeNamePrimitive.INT, collisions()));
    assertEquals("Long", RoasterMapper.mapBoxedType(TypeNamePrimitive.LONG, collisions()));
    assertEquals("Short", RoasterMapper.mapBoxedType(TypeNamePrimitive.SHORT, collisions()));
    assertEquals("Void", RoasterMapper.mapBoxedType(TypeNamePrimitive.VOID, collisions()));
  }

  @Test
  void mapBoxedType_passesThroughNonPrimitives() {
    assertEquals("String", RoasterMapper.mapBoxedType(TypeName.of(String.class), collisions()));
  }

  @Test
  void mapAnnotation_rendersMarkerWithoutMembers() {
    AnnotationDto annotation =
        AnnotationDtoBuilder.create().annotationType("test.anno", "Marker").build();
    assertEquals("@Marker", RoasterMapper.mapAnnotation(annotation, collisions()));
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
        RoasterMapper.mapAnnotation(annotation, collisions()));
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
        RoasterMapper.mapAnnotation(annotation, new CollidingSimpleNames()));
    assertEquals(
        """
        @Meta(mode = java.lang.annotation.RetentionPolicy.RUNTIME)""",
        RoasterMapper.mapAnnotation(annotation, collisions("RetentionPolicy")));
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
    assertEquals(expected, RoasterMapper.mapAnnotation(annotation, new CollidingSimpleNames()));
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
        RoasterMapper.mapAnnotation(annotation, collisions()));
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
        RoasterMapper.mapAnnotation(annotation, collisions()));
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
        RoasterMapper.mapAnnotation(annotation, collisions("Holder")));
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
    CollidingSimpleNames noCollisions = collisions();
    assertThrows(
        RoasterMapperException.class, () -> RoasterMapper.mapAnnotation(annotation, noCollisions));
  }

  @Test
  void mapInterfaceToTypeName_rendersSimpleAndParameterized() {
    InterfaceName plain = new InterfaceName("java.util.function", "Supplier");
    assertEquals("Supplier", RoasterMapper.mapInterfaceToTypeName(plain, collisions()));

    InterfaceName generic = new InterfaceName("java.util.function", "Supplier");
    generic.addTypeParameter(TypeName.of(String.class));
    assertEquals("Supplier<String>", RoasterMapper.mapInterfaceToTypeName(generic, collisions()));
  }

  @Test
  void mapInterfaceToTypeName_prependsTypeUseAnnotations() {
    InterfaceName iface = new InterfaceName("java.io", "Serializable");
    AnnotationDto marker = AnnotationDtoBuilder.create().annotationType("test.anno", "Tag").build();
    iface.addAnnotation(marker);
    assertEquals("@Tag Serializable", RoasterMapper.mapInterfaceToTypeName(iface, collisions()));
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
    CollidingSimpleNames noCollisions = collisions();
    assertThrows(
        RoasterMapperException.class,
        () -> RoasterMapper.mapInterfaceToTypeName(iface, noCollisions));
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
        RoasterMapper.resolveCodeTemplate(code, collisions()));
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
        RoasterMapper.resolveCodeTemplate(
            code, collisions(), List.of(new StaticImport(owner, "create"))));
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
        "return Factory.other();",
        RoasterMapper.resolveCodeTemplate(
            code, collisions(), List.of(new StaticImport(owner, "create"))));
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
        "return Factory.create();",
        RoasterMapper.resolveCodeTemplate(
            code,
            collisions(),
            List.of(new StaticImport(new TypeName("other", "Factory"), "create"))));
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
        RoasterMapper.resolveCodeTemplate(
            code, collisions(), List.of(new StaticImport(owner, "*"))));
  }

  @Test
  void resolveCodeTemplate_shortensQualifiedStaticMethodConstructorWithImport() {
    CodeTemplateDto code = new CodeTemplateDto();
    code.setCodeFormat("return $create:T();");
    code.addCodeArgument(new MethodCodeStaticMethodReference("create", "example.Factory.create"));

    assertEquals(
        "return create();",
        RoasterMapper.resolveCodeTemplate(
            code,
            collisions(),
            List.of(new StaticImport(new TypeName("example", "Factory"), "create"))));
  }

  @Test
  void resolveCodeTemplate_qualifiesQualifiedStaticMethodConstructorWithoutImport() {
    CodeTemplateDto code = new CodeTemplateDto();
    code.setCodeFormat("return $create:T();");
    code.addCodeArgument(new MethodCodeStaticMethodReference("create", "example.Factory.create"));

    assertEquals("return Factory.create();", RoasterMapper.resolveCodeTemplate(code, collisions()));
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

    assertEquals("return Factory.create();", RoasterMapper.resolveCodeTemplate(code, collisions()));
    assertEquals(
        "return create();",
        RoasterMapper.resolveCodeTemplate(
            code, collisions(), List.of(new StaticImport(reference.getValue(), "create"))));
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
        List.of(
            new RegularImport(TypeName.of(List.class)),
            new StaticImport(new TypeName("java.util", "Collections"), "emptyList"),
            new StaticImport(new TypeName("example", "Factory"), "copy")),
        List.copyOf(code.getCodeBlockImports()));
    assertEquals(
        "List values = emptyList(); return Factory.copy(values, \"result\");",
        RoasterMapper.resolveCodeTemplate(
            code,
            collisions(),
            List.of(
                new RegularImport(TypeName.of(List.class)),
                new StaticImport(new TypeName("java.util", "Collections"), "*"))));
    assertEquals(
        "List values = Collections.emptyList(); return example.Factory.copy(values, \"result\");",
        RoasterMapper.resolveCodeTemplate(code, collisions("Factory")));
  }

  @Test
  void staticMethodRegistrationRejectsInvalidReferencesWithoutMutatingTemplate() {
    CodeTemplateDto code = new CodeTemplateDto();
    assertThrows(
        IllegalArgumentException.class,
        () -> code.addStaticMethodArgument("factory.create", "create"));
    assertEquals(List.of(), code.getCodeArguments());
    assertEquals(0, code.getCodeBlockImports().size());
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
        RoasterMapper.resolveCodeTemplate(code, collisions("Factory")));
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
        "return Factory.create();",
        RoasterMapper.resolveCodeTemplate(
            code, collisions(), List.of(new StaticImport(owner, "create"))));
  }

  @Test
  void resolveCodeTemplate_emptyTemplateRemainsEmpty() {
    CodeTemplateDto code = CodeTemplateDtoBuilder.create().codeFormat("").build();
    assertEquals("", RoasterMapper.resolveCodeTemplate(code, collisions()));
  }

  @Test
  void resolveCodeTemplate_rejectsUnknownPlaceholderKinds() {
    CodeTemplateDto code =
        CodeTemplateDtoBuilder.create()
            .codeFormat("return $x:X;")
            .codeArgument(new MethodCodePlaceholder<String>("x", "v") {})
            .build();
    CollidingSimpleNames noCollisions = collisions();
    assertThrows(
        RoasterMapperException.class, () -> RoasterMapper.resolveCodeTemplate(code, noCollisions));
  }

  @Test
  void quote_escapesSpecialCharacters() {
    assertEquals("\"a\\\"b\\\\c\\n\\t\"", RoasterMapper.quote("a\"b\\c\n\t"));
  }

  @Test
  void packageNameOf_stripsClassName() {
    assertEquals("java.util", RoasterMapper.packageNameOf("java.util.List"));
    assertEquals("", RoasterMapper.packageNameOf("List"));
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
        RoasterMapper.mapAnnotation(annotation, collisions()));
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
        RoasterMapper.mapAnnotation(annotation, collisions()));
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
        RoasterMapper.mapAnnotation(annotation, collisions()));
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
        RoasterMapper.mapAnnotation(annotation, collisions("InnerMeta")));
  }
}
