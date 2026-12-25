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

package org.javahelpers.codegen.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.ClassFieldDtoBuilder;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.imports.TypeImportOnDemand;
import org.javahelpers.codegen.model.javadoc.JavadocCodeBlockDtoBuilder;
import org.javahelpers.codegen.model.method.CodeTemplateDto;
import org.javahelpers.codegen.model.method.CodeTemplateDtoBuilder;
import org.javahelpers.codegen.model.method.MethodCodeDtoBuilder;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.type.EnumConstantDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.junit.jupiter.api.Test;

/** Unit tests for {@link ImportCollector}: skip rules, generic args and sort order. */
class ImportCollectorTest {
  /** Shared bounded wildcard used by the traversal tests; unbounded wildcards yield no import. */
  private static final TypeNameWildcard INSTANT_EXTENDS_WILDCARD =
      TypeNameWildcard.extendsBound(Instant.class);

  @Test
  void nestedImportsEraseOwnersAndCollectTheirArguments() {
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"));
    collector.addTypeImports(TypeName.parse("other.Outer<Instant>.Inner<File>.Deep"));
    assertEquals(
        """
        java.io.File
        java.time.Instant
        other.Outer.Inner.Deep""",
        fqnsText(collector.getSortedImports()));
  }

  @Test
  void nestedWildcardImportsAreRawAndDoNotCreateFalseCollisions() {
    TypeName first =
        new TypeNameNested(
            new TypeNameGeneric(
                new TypeName("other", "Outer"),
                TypeNameWildcard.extendsBound(TypeName.of(Instant.class))),
            "Inner");
    TypeName second =
        new TypeNameNested(
            new TypeNameGeneric(
                new TypeName("other", "Outer"),
                TypeNameWildcard.superBound(TypeName.of(File.class))),
            "Inner");
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"));
    collector.addTypeImports(first).addTypeImports(second);
    assertEquals(
        """
        java.io.File
        java.time.Instant
        other.Outer.Inner""",
        fqnsText(collector.getSortedImports()));
    assertEquals(java.util.Set.of(), collector.getCollidingSimpleNames());
    GenerationTargetDto target = classDef("test", "Target");
    target.addImport(first);
    target.addImport(second);
    collector.collectImports(target);
    assertEquals(java.util.Set.of(), collector.getCollidingSimpleNames());
    assertEquals(
        """
        other.Outer.Inner""",
        new RegularImport(first).getFullyQualifiedName());
  }

  @Test
  void convenienceImportMethodsTraverseWildcardBounds() {
    GenerationTargetDto target = classDef("test", "Target");
    ClassFieldDto field = new ClassFieldDto();
    CodeTemplateDto code = new CodeTemplateDto();
    target.addImport(new TypeNameWildcard());
    target.addImport(INSTANT_EXTENDS_WILDCARD);
    field.addImport(new TypeNameWildcard());
    field.addImport(INSTANT_EXTENDS_WILDCARD);
    code.addCodeBlockImport(new TypeNameWildcard());
    code.addCodeBlockImport(INSTANT_EXTENDS_WILDCARD);
    String expected =
        """
        java.time.Instant""";
    assertEquals(expected, fqnsText(target.getImports()));
    assertEquals(expected, fqnsText(field.getFieldTypeImports()));
    assertEquals(expected, fqnsText(code.getCodeBlockImports()));
  }

  @Test
  void builderImportShortcutsTraverseWildcardBounds() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .importType(new TypeNameWildcard())
            .importType(INSTANT_EXTENDS_WILDCARD)
            .buildTarget();
    ClassFieldDto field =
        ClassFieldDtoBuilder.create()
            .fieldName("value")
            .fieldType(String.class)
            .fieldTypeImport(new TypeNameWildcard())
            .fieldTypeImport(INSTANT_EXTENDS_WILDCARD)
            .build();
    CodeTemplateDto code =
        CodeTemplateDtoBuilder.create()
            .codeBlockImport(new TypeNameWildcard())
            .codeBlockImport(INSTANT_EXTENDS_WILDCARD)
            .build();
    var methodCode =
        MethodCodeDtoBuilder.create()
            .codeBlockImport(new TypeNameWildcard())
            .codeBlockImport(INSTANT_EXTENDS_WILDCARD)
            .build();
    var javadocCode =
        JavadocCodeBlockDtoBuilder.create()
            .codeBlockImport(new TypeNameWildcard())
            .codeBlockImport(INSTANT_EXTENDS_WILDCARD)
            .build();
    String expected =
        """
        java.time.Instant""";
    assertEquals(expected, fqnsText(target.getImports()));
    assertEquals(expected, fqnsText(field.getFieldTypeImports()));
    assertEquals(expected, fqnsText(code.getCodeBlockImports()));
    assertEquals(expected, fqnsText(methodCode.getCodeBlockImports()));
    assertEquals(expected, fqnsText(javadocCode.getCodeBlockImports()));
  }

  @Test
  void importShortcutsTraverseGenericArrayAndLowerBound() {
    // File[][] as lower bound of a wildcard type argument of List, wrapped in an array:
    // List<? super File[][]>[]
    TypeNameArray fileArray = new TypeNameArray(TypeName.of(File.class));
    TypeNameWildcard superFileArray = TypeNameWildcard.superBound(fileArray);
    TypeNameGeneric listOfWildcard =
        new TypeNameGeneric(TypeName.of(List.class), List.of(superFileArray));
    TypeName type = new TypeNameArray(listOfWildcard);
    String expected = "java.util.List\njava.io.File";
    GenerationTargetDto target = classDef("test", "Target");
    ClassFieldDto field =
        ClassFieldDtoBuilder.create().fieldName("value").fieldType(String.class).build();
    CodeTemplateDto code = CodeTemplateDtoBuilder.create().build();
    target.addImport(type);
    field.addImport(type);
    code.addCodeBlockImport(type);
    assertEquals(expected, fqnsText(target.getImports()));
    assertEquals(expected, fqnsText(field.getFieldTypeImports()));
    assertEquals(expected, fqnsText(code.getCodeBlockImports()));
    assertEquals(
        expected,
        fqnsText(
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .importType(type)
                .buildTarget()
                .getImports()));
    assertEquals(
        expected,
        fqnsText(
            ClassFieldDtoBuilder.create()
                .fieldName("value")
                .fieldType(String.class)
                .fieldTypeImport(type)
                .build()
                .getFieldTypeImports()));
    assertEquals(
        expected,
        fqnsText(
            CodeTemplateDtoBuilder.create().codeBlockImport(type).build().getCodeBlockImports()));
    assertEquals(
        expected,
        fqnsText(
            MethodCodeDtoBuilder.create().codeBlockImport(type).build().getCodeBlockImports()));
    assertEquals(
        expected,
        fqnsText(
            JavadocCodeBlockDtoBuilder.create()
                .codeBlockImport(type)
                .build()
                .getCodeBlockImports()));
  }

  @Test
  void importShortcutsRejectNullTypes() {
    GenerationTargetDto target = classDef("test", "Target");
    ClassFieldDto field =
        ClassFieldDtoBuilder.create().fieldName("value").fieldType(String.class).build();
    CodeTemplateDto code = CodeTemplateDtoBuilder.create().build();
    var targetBuilder = ClassDeclarationDtoBuilder.create();
    var fieldBuilder = ClassFieldDtoBuilder.create();
    var codeBuilder = CodeTemplateDtoBuilder.create();
    var methodCodeBuilder = MethodCodeDtoBuilder.create();
    var javadocCodeBuilder = JavadocCodeBlockDtoBuilder.create();
    assertThrows(IllegalArgumentException.class, () -> target.addImport((TypeName) null));
    assertThrows(IllegalArgumentException.class, () -> field.addImport((TypeName) null));
    assertThrows(IllegalArgumentException.class, () -> code.addCodeBlockImport((TypeName) null));
    assertThrows(IllegalArgumentException.class, () -> targetBuilder.importType((TypeName) null));
    assertThrows(
        IllegalArgumentException.class, () -> fieldBuilder.fieldTypeImport((TypeName) null));
    assertThrows(
        IllegalArgumentException.class, () -> codeBuilder.codeBlockImport((TypeName) null));
    assertThrows(
        IllegalArgumentException.class, () -> methodCodeBuilder.codeBlockImport((TypeName) null));
    assertThrows(
        IllegalArgumentException.class, () -> javadocCodeBuilder.codeBlockImport((TypeName) null));
  }

  @Test
  void collectsWildcardBoundImportsInsteadOfWildcardTokens() {
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"));
    collector.addTypeImports(new TypeNameWildcard());
    collector.addTypeImports(TypeNameWildcard.extendsBound(TypeName.of(Instant.class)));
    collector.addTypeImports(
        TypeNameWildcard.superBound(new TypeNameGeneric(List.class, File.class)));
    assertEquals(
        """
        java.io.File
        java.time.Instant
        java.util.List""",
        fqnsText(collector.getSortedImports()));
  }

  private static String fqnsText(Set<ImportStatement> imports) {
    return imports.stream()
        .map(ImportStatement::getFullyQualifiedName)
        .collect(Collectors.joining("\n"));
  }

  private static List<String> fqns(GenerationTargetDto classDef) {
    return ImportCollector.collectAndSortImports(classDef).stream()
        .map(ImportStatement::getFullyQualifiedName)
        .toList();
  }

  /** Import descriptions prefixed with {@code "static "} for static imports. */
  private static List<String> importDescriptions(GenerationTargetDto classDef) {
    return ImportCollector.collectAndSortImports(classDef).stream()
        .map(i -> (i.isStatic() ? "static " : "") + i.getFullyQualifiedName())
        .toList();
  }

  @Test
  void skipsJavaLangAndSamePackageTypes() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .fields(
                f -> f.fieldName("samePackage").fieldType("com.example", "Sibling"),
                f -> f.fieldName("langType").fieldType("java.lang", "String"),
                f -> f.fieldName("needed").fieldType("java.util", "Optional"))
            .buildTarget();

    assertEquals(List.of("java.util.Optional"), fqns(classDef));
  }

  @Test
  void importsTypedValueExpressionTypes() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .annotation(
                a -> a.annotationType("com.example", "Anno").addMemberClass("type", File.class))
            .buildTarget();

    assertEquals(List.of("java.io.File"), fqns(classDef));
  }

  /** An annotation member that is itself an annotation contributes the nested annotation type. */
  @Test
  void importsAnnotationsUsedAsAnnotationMembers() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .annotation(
                a ->
                    a.annotationType("com.example", "Outer")
                        .addMemberAnnotation(
                            "value", nested -> nested.annotationType("com.other", "Nested")))
            .buildTarget();

    assertEquals(List.of("com.other.Nested"), fqns(classDef));
  }

  @Test
  void importsNestedTypesForSimpleNameUse() {
    TypeNameNested nested = new TypeNameNested(new TypeName("com.example", "Outer"), "Inner");
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("nested").fieldType(nested))
            .buildTarget();

    assertEquals(List.of("com.example.Outer.Inner"), fqns(classDef));
  }

  @Test
  void selectsLexicographicallyFirstCollisionWinner() {
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"));
    TypeNameNested nested = new TypeNameNested(new TypeName("other", "Outer"), "Inner");
    collector.addTypeImports(nested);
    collector.addTypeImports(new TypeName("other2", "Inner"));

    ImportCollector.CollidingSimpleNames collisions = collector.getCollidingSimpleNames();

    assertTrue(collisions.canUseSimpleName(nested));
  }

  @Test
  void skippedImportsCannotWinCollisions() {
    for (String packageName : List.of("java.lang", "test")) {
      ImportCollector collector = new ImportCollector(new TypeName("test", "Target"));
      TypeName skipped = new TypeName(packageName, "String");
      TypeName imported = new TypeName("z", "String");
      collector.addTypeImports(skipped);
      collector.addTypeImports(imported);

      ImportCollector.CollidingSimpleNames collisions = collector.getCollidingSimpleNames();

      assertTrue(collisions.useFullQualifiedName(skipped));
      assertTrue(collisions.canUseSimpleName(imported));
      assertEquals(Set.of("String"), collisions);
    }
  }

  @Test
  void collisionsWithoutImportsHaveNoWinner() {
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"));
    TypeName samePackage = new TypeName("test", "String");
    TypeName javaLang = TypeName.of(String.class);
    collector.addTypeImports(samePackage);
    collector.addTypeImports(javaLang);

    ImportCollector.CollidingSimpleNames collisions = collector.getCollidingSimpleNames();

    assertTrue(collisions.useFullQualifiedName(samePackage));
    assertTrue(collisions.useFullQualifiedName(javaLang));
    assertEquals(Set.of("String"), collisions);
    assertTrue(collector.getSortedImports().isEmpty());
  }

  @Test
  void detectsNestedSimpleNameCollisions() {
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"));
    collector.addTypeImports(new TypeNameNested(new TypeName("com.one", "Outer"), "Inner"));
    collector.addTypeImports(new TypeNameNested(new TypeName("com.two", "Other"), "Inner"));

    assertEquals(Set.of("Inner"), collector.getCollidingSimpleNames());
  }

  @Test
  void dropsStaticImportCollidingWithDeclaredMethodAndImportsOwner() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(m -> m.methodName("changedValue"))
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$factory.changedValue:T(null);")
                                    .codeArgumentStaticMethod(
                                        "factory.changedValue", "example.Factory.changedValue")))
            .buildTarget();

    // the colliding static import is dropped, the owner type is imported for the qualified fallback
    assertEquals(
        List.of("example.Factory"),
        importDescriptions(classDef),
        "static import must be dropped, owner type must be imported");
  }

  @Test
  void dropsStaticImportsWithSameMemberFromDifferentOwners() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$first.of:T(); $second.of:T();")
                                    .codeArgumentStaticMethod("first.of", "alpha.FirstFactory.of")
                                    .codeArgumentStaticMethod(
                                        "second.of", "beta.SecondFactory.of")))
            .buildTarget();

    // neither member is statically imported because both owners declare the same member name;
    // instead both owner types are imported for the qualified fallback
    assertEquals(
        List.of("alpha.FirstFactory", "beta.SecondFactory"),
        importDescriptions(classDef),
        "no static import for either colliding member, both owner types imported");
  }

  /** Wildcard imports stay effective; the explicit resolution never binds colliding members. */
  @Test
  void keepsWildcardImportButResolvesCollidingMembersQualified() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$first.of:T(); $second.of:T();")
                                    .codeArgumentStaticMethod("first.of", "alpha.FirstFactory.of")
                                    .codeArgumentStaticMethod("second.of", "beta.SecondFactory.of")
                                    .codeBlockImport(
                                        new StaticImport(
                                            TypeName.parse("alpha.FirstFactory"), "*"))))
            .buildTarget();

    // the wildcard import remains effective for raw code blocks; rendering no longer infers
    // unqualified usage from it because the explicit resolution decides per reference
    assertEquals(
        List.of("static alpha.FirstFactory.*", "alpha.FirstFactory", "beta.SecondFactory"),
        importDescriptions(classDef),
        "wildcard import stays effective once rendering resolves references explicitly");

    ImportResolution resolution =
        new ImportCollector(new TypeName("test", "Target"))
            .collectImports(classDef)
            .getImportResolution();
    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("alpha.FirstFactory"), "of"),
        "single wildcard owner is the only possible provider once ambiguous exacts are dropped");
    assertEquals(
        ImportResolution.StaticMethodRendering.OWNER_QUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("beta.SecondFactory"), "of"),
        "colliding member renders owner-qualified for the second owner as well");
  }

  /** Host member lookup decides which wildcard owner can provide the member. */
  @Test
  void resolvesWildcardBindingThroughHostMemberLookup() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$first.of:T(); $second.of:T();")
                                    .codeArgumentStaticMethod("first.of", "alpha.FirstFactory.of")
                                    .codeArgumentStaticMethod("second.of", "beta.SecondFactory.of")
                                    .codeBlockImport(
                                        new StaticImport(TypeName.parse("alpha.FirstFactory"), "*"))
                                    .codeBlockImport(
                                        new StaticImport(
                                            TypeName.parse("beta.SecondFactory"), "*"))))
            .buildTarget();

    ImportResolution resolution =
        new ImportCollector(
                new TypeName("com.example", "Dto"),
                null,
                (owner, usagePackage) ->
                    java.util.Optional.of(
                        "alpha.FirstFactory".equals(owner) ? Set.of("of") : Set.of()))
            .collectImports(classDef)
            .getImportResolution();

    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("alpha.FirstFactory"), "of"),
        "only alpha exposes the member accessibly, so its reference binds unqualified");
    assertEquals(
        ImportResolution.StaticMethodRendering.OWNER_QUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("beta.SecondFactory"), "of"),
        "beta does not expose the member and must render owner-qualified");
  }

  /** Two wildcard owners exposing the same member make the simple name ambiguous. */
  @Test
  void resolvesAmbiguousWildcardProvidersQualified() {
    ImportResolution resolution =
        new ImportResolution(
            Set.of(
                new StaticImport(TypeName.parse("alpha.FirstFactory"), "*"),
                new StaticImport(TypeName.parse("beta.SecondFactory"), "*")),
            new ImportCollector(new TypeName("com.example", "Dto")).getCollidingSimpleNames(),
            (owner, usagePackage) -> java.util.Optional.of(Set.of("of")),
            "com.example");

    assertEquals(
        ImportResolution.StaticMethodRendering.OWNER_QUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("alpha.FirstFactory"), "of"),
        "both wildcard owners expose the member, so unqualified usage would be ambiguous");
  }

  /** An exact type import covered by a unique type-import-on-demand package is redundant. */
  @Test
  void elidesExactTypeImportCoveredByTypeImportOnDemand() {
    GenerationTargetDto classDef = targetWithTypeImportOnDemand(new TypeImportOnDemand("alpha"));

    ImportCollector collector = new ImportCollector(new TypeName("com.example", "Dto"));
    List<String> descriptions = describeImports(collector.collectImports(classDef));

    assertEquals(
        List.of("alpha.*"),
        descriptions,
        "exact import is redundant when the unique on-demand package covers the type");
  }

  /** The exact import stays when several on-demand packages may provide the same simple name. */
  @Test
  void keepsExactTypeImportWithAmbiguousOnDemandProviders() {
    GenerationTargetDto classDef =
        targetWithTypeImportOnDemand(
            new TypeImportOnDemand("alpha"), new TypeImportOnDemand("beta"));

    ImportCollector collector = new ImportCollector(new TypeName("com.example", "Dto"));
    List<String> descriptions = describeImports(collector.collectImports(classDef));

    assertEquals(
        List.of("alpha.*", "alpha.Foo", "beta.*"),
        descriptions,
        "exact import keeps precedence when another on-demand package may expose the simple name");
  }

  /** The exact import stays when the host proves the package does not expose the type. */
  @Test
  void keepsExactTypeImportNotExposedByPackage() {
    GenerationTargetDto classDef = targetWithTypeImportOnDemand(new TypeImportOnDemand("alpha"));

    ImportCollector collector =
        new ImportCollector(
            new TypeName("com.example", "Dto"),
            null,
            org.javahelpers.codegen.ImportMemberLookup.unavailable(),
            (packageName, usagePackage) -> java.util.Optional.of(Set.of("Other")));
    List<String> descriptions = describeImports(collector.collectImports(classDef));

    assertEquals(
        List.of("alpha.*", "alpha.Foo"),
        descriptions,
        "host lookup proving absence keeps the exact import effective");
  }

  private static GenerationTargetDto targetWithTypeImportOnDemand(
      TypeImportOnDemand... onDemandImports) {
    return ClassDeclarationDtoBuilder.create()
        .packageName("com.example")
        .name("Dto")
        .method(
            m ->
                m.methodName("use")
                    .methodCodeDto(
                        c -> {
                          c.codeFormat("Object v = $type:T.class;")
                              .codeArgument("type", TypeName.parse("alpha.Foo"));
                          for (TypeImportOnDemand onDemand : onDemandImports) {
                            c.codeBlockImport(onDemand);
                          }
                        }))
        .buildTarget();
  }

  private static List<String> describeImports(ImportCollector collector) {
    return collector.getSortedImports().stream()
        .map(value -> (value.isStatic() ? "static " : "") + value.getFullyQualifiedName())
        .toList();
  }

  /** A unique exact static import binds the simple name and renders the member unqualified. */
  @Test
  void resolvesUniqueExactStaticImportUnqualified() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$first.of:T();")
                                    .codeArgumentStaticMethod("first.of", "alpha.FirstFactory.of")))
            .buildTarget();

    ImportResolution resolution =
        new ImportCollector(new TypeName("test", "Target"))
            .collectImports(classDef)
            .getImportResolution();
    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("alpha.FirstFactory"), "of"),
        "unique exact static import binds the simple member name");
  }

  @Test
  void keepsStaticImportWithoutMemberCollision() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .buildTarget();

    // the member is statically imported and the owner type has no import of its own
    assertEquals(
        List.of("static alpha.Factory.of"),
        importDescriptions(classDef),
        "only the static member import, no owner type import");
  }

  @Test
  void keepsStaticMethodExpressionImportWithoutOwnerImport() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(
                f ->
                    f.fieldName("value")
                        .fieldType(String.class)
                        .literalInitializer(
                            ValueExpression.staticMethod(TypeName.parse("alpha.Factory"), "of")))
            .buildTarget();

    assertEquals(
        List.of("static alpha.Factory.of"),
        importDescriptions(classDef),
        "a static method expression imports only its member while that import is effective");
  }

  @Test
  void staticMethodExpressionImportsOwnerWhenMemberCollides() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(m -> m.methodName("of"))
            .field(
                f ->
                    f.fieldName("value")
                        .fieldType(String.class)
                        .literalInitializer(
                            ValueExpression.staticMethod(TypeName.parse("alpha.Factory"), "of")))
            .buildTarget();

    assertEquals(
        List.of("alpha.Factory"),
        importDescriptions(classDef),
        "a colliding static method expression falls back to its imported owner type");
  }

  /** A method declared in an unrelated nested type is outside the usage scope. */
  @Test
  void keepsStaticImportWhenNestedMethodIsOutsideUsageScope() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .nestedClass(n -> n.name("Nested").method(m -> m.methodName("of")))
            .field(
                f ->
                    f.fieldName("value")
                        .fieldType(String.class)
                        .literalInitializer(
                            ValueExpression.staticMethod(TypeName.parse("alpha.Factory"), "of")))
            .buildTarget();

    assertEquals(List.of("static alpha.Factory.of"), importDescriptions(classDef));
  }

  /** A method declared in the same nested type hides the static method import there. */
  @Test
  void keepsStaticImportHiddenInSameNestedTypeButResolvesQualified() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .nestedClass(
                n ->
                    n.name("Nested")
                        .method(m -> m.methodName("of"))
                        .field(
                            f ->
                                f.fieldName("value")
                                    .fieldType(String.class)
                                    .literalInitializer(
                                        ValueExpression.staticMethod(
                                            TypeName.parse("alpha.Factory"), "of"))))
            .buildTarget();

    // the import stays effective for outer scopes; only resolution inside the hidden scope
    // falls back to owner-qualified rendering
    assertEquals(List.of("static alpha.Factory.of", "alpha.Factory"), importDescriptions(classDef));
    ImportResolution resolution =
        new ImportCollector(new TypeName("com.example", "Dto"))
            .collectImports(classDef)
            .getImportResolution();
    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(
            TypeName.parse("alpha.Factory"), "of", java.util.List.of("Dto")),
        "outer scope still binds the unqualified member");
    assertEquals(
        ImportResolution.StaticMethodRendering.OWNER_QUALIFIED,
        resolution.resolveStaticMethod(
            TypeName.parse("alpha.Factory"), "of", java.util.List.of("Dto", "Nested")),
        "declared method hides the import inside the nested type");
  }

  /** A method declared by an enclosing type hides the static import in nested types. */
  @Test
  void dropsStaticImportHiddenByEnclosingTypeMethod() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(m -> m.methodName("of"))
            .nestedClass(
                n ->
                    n.name("Nested")
                        .field(
                            f ->
                                f.fieldName("value")
                                    .fieldType(String.class)
                                    .literalInitializer(
                                        ValueExpression.staticMethod(
                                            TypeName.parse("alpha.Factory"), "of"))))
            .buildTarget();

    assertEquals(List.of("alpha.Factory"), importDescriptions(classDef));
  }

  /** Record components hide same-named static method usages inside the record through accessors. */
  @Test
  void keepsStaticImportHiddenByRecordComponentAccessorButResolvesQualified() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .nestedRecord(
                r ->
                    r.name("Nested")
                        .component(c -> c.fieldName("of").fieldType(String.class))
                        .staticField(
                            f ->
                                f.fieldName("value")
                                    .fieldType(String.class)
                                    .isStatic()
                                    .literalInitializer(
                                        ValueExpression.staticMethod(
                                            TypeName.parse("alpha.Factory"), "of"))))
            .buildTarget();

    // the import stays effective for outer scopes; only resolution inside the hidden scope
    // falls back to owner-qualified rendering
    assertEquals(List.of("static alpha.Factory.of", "alpha.Factory"), importDescriptions(classDef));
    ImportResolution resolution =
        new ImportCollector(new TypeName("com.example", "Dto"))
            .collectImports(classDef)
            .getImportResolution();
    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(
            TypeName.parse("alpha.Factory"), "of", java.util.List.of("Dto")),
        "outer scope still binds the unqualified member");
    assertEquals(
        ImportResolution.StaticMethodRendering.OWNER_QUALIFIED,
        resolution.resolveStaticMethod(
            TypeName.parse("alpha.Factory"), "of", java.util.List.of("Dto", "Nested")),
        "record component accessor hides the import inside the record");
  }

  /** Enum constant class-body methods hide same-named static usages inside that body. */
  @Test
  void keepsStaticImportHiddenInEnumConstantBodyButResolvesQualified() {
    EnumConstantDto constant = new EnumConstantDto();
    constant.setName("VALUE");
    MethodDto method = new MethodDto();
    method.setMethodName("of");
    constant.addMethod(method);
    constant.addField(
        ClassFieldDtoBuilder.create()
            .fieldName("value")
            .fieldType(String.class)
            .literalInitializer(ValueExpression.staticMethod(TypeName.parse("alpha.Factory"), "of"))
            .build());
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .nestedEnum(e -> e.name("Mode").constant(constant))
            .buildTarget();

    // the import stays effective for outer scopes; only resolution inside the hidden scope
    // falls back to owner-qualified rendering
    assertEquals(List.of("static alpha.Factory.of", "alpha.Factory"), importDescriptions(classDef));
    ImportResolution resolution =
        new ImportCollector(new TypeName("com.example", "Dto"))
            .collectImports(classDef)
            .getImportResolution();
    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(
            TypeName.parse("alpha.Factory"), "of", java.util.List.of("Dto")),
        "outer scope still binds the unqualified member");
    assertEquals(
        ImportResolution.StaticMethodRendering.OWNER_QUALIFIED,
        resolution.resolveStaticMethod(
            TypeName.parse("alpha.Factory"), "of", java.util.List.of("Dto", "Mode", "VALUE")),
        "constant body method hides the import inside the constant class body");
  }

  /** A record component accessor does not hide usages outside the record declaration. */
  @Test
  void keepsStaticImportWhenRecordAccessorIsOutsideUsageScope() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .nestedRecord(
                r -> r.name("Nested").component(c -> c.fieldName("of").fieldType(String.class)))
            .field(
                f ->
                    f.fieldName("value")
                        .fieldType(String.class)
                        .literalInitializer(
                            ValueExpression.staticMethod(TypeName.parse("alpha.Factory"), "of")))
            .buildTarget();

    assertEquals(List.of("static alpha.Factory.of"), importDescriptions(classDef));
  }

  @Test
  void importsSortedAlphabetically() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .fields(
                f -> f.fieldName("z").fieldType("java.util", "TreeSet"),
                f -> f.fieldName("a").fieldType("java.util", "ArrayDeque"),
                f -> f.fieldName("m").fieldType("java.time", "Instant"))
            .buildTarget();

    assertEquals(
        List.of("java.time.Instant", "java.util.ArrayDeque", "java.util.TreeSet"), fqns(classDef));
  }

  @Test
  void toleratesNullImportStatements() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("needed").fieldType("java.util", "Optional"))
            .importStatement((ImportStatement) null)
            .buildTarget();

    assertEquals(List.of("java.util.Optional"), fqns(classDef));
  }

  @Test
  void genericTypeImportsRawTypeAndArguments() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("mapping").fieldType("com.example", "StringIntegerMap"))
            .method(
                m ->
                    m.methodName("values")
                        .returnType("java.util", "Collection")
                        .parameter(new TypeName("com.other", "KeyDto"), "key"))
            .buildTarget();

    assertTrue(fqns(classDef).contains("java.util.Collection"));
    assertTrue(fqns(classDef).contains("com.other.KeyDto"));
  }

  private static GenerationTargetDto classDef(String pkg, String name) {
    return ClassDeclarationDtoBuilder.create().packageName(pkg).name(name).buildTarget();
  }

  @Test
  void importsTraverseAllKindsAndMultipleNestingLevels() {
    ValueExpression argument =
        new ValueExpression("Instant.EPOCH", TypeName.parse("java.time.Instant"));
    EnumConstantDto constant = new EnumConstantDto();
    constant.setName("VALUE");
    constant.addArgument(argument);
    ClassDeclarationDto declaration =
        ClassDeclarationDtoBuilder.create()
            .name("Host")
            .nestedInterface(
                i ->
                    i.name("Contract")
                        .genericParameter(
                            g -> g.name("T").upperBound(TypeName.parse("bounds.Bound")))
                        .constantField(
                            f ->
                                f.fieldName("VALUE")
                                    .fieldType("fields", "ConstantType")
                                    .isStatic()
                                    .isFinal()
                                    .literalInitializer("null")))
            .nestedEnum(
                e ->
                    e.name("Mode")
                        .constant(constant)
                        .field(f -> f.fieldName("data").fieldType("fields", "EnumField"))
                        .constructor(
                            c -> c.parameter(new TypeName("parameters", "Argument"), "arg")))
            .nestedRecord(
                r ->
                    r.name("Value")
                        .component(c -> c.fieldName("value").fieldType("components", "Component"))
                        .staticField(
                            f ->
                                f.fieldName("shared").fieldType("fields", "RecordField").isStatic())
                        .nestedAnnotationType(
                            a ->
                                a.name("Marker")
                                    .element(
                                        m ->
                                            m.methodName("value")
                                                .returnType(new TypeName("elements", "Element")))))
            .build();
    List<String> names =
        ImportCollector.collectAndSortImports(target(declaration)).stream()
            .map(i -> i.getFullyQualifiedName())
            .toList();
    assertTrue(
        names.containsAll(
            List.of(
                "bounds.Bound",
                "fields.ConstantType",
                "java.time.Instant",
                "fields.EnumField",
                "parameters.Argument",
                "components.Component",
                "fields.RecordField",
                "elements.Element")),
        names::toString);
    assertTrue(
        ImportCollector.collectAndSortImports(
                target(ClassDeclarationDtoBuilder.create().name("Empty").build()))
            .isEmpty());
  }

  private static GenerationTargetDto target(TypeDeclarationDto declaration) {
    GenerationTargetDto target = new GenerationTargetDto();
    target.setPackageName("example");
    target.setDeclaration(declaration);
    return target;
  }
}
