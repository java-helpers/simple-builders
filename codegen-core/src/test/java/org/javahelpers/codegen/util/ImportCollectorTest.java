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
import org.javahelpers.codegen.model.core.GenerationTargetDtoBuilder;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.javadoc.JavadocCodeBlockDtoBuilder;
import org.javahelpers.codegen.model.method.CodeTemplateDto;
import org.javahelpers.codegen.model.method.CodeTemplateDtoBuilder;
import org.javahelpers.codegen.model.method.MethodCodeDtoBuilder;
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
        new org.javahelpers.codegen.model.imports.RegularImport(first).getFullyQualifiedName());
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
        GenerationTargetDtoBuilder.create()
            .packageName("test")
            .classDeclaration(c -> c.name("Target"))
            .importType(new TypeNameWildcard())
            .importType(INSTANT_EXTENDS_WILDCARD)
            .build();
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
            GenerationTargetDtoBuilder.create()
                .classDeclaration(c -> c.name("Target"))
                .importType(type)
                .build()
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
    var targetBuilder = GenerationTargetDtoBuilder.create();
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

  @Test
  void skipsJavaLangAndSamePackageTypes() {
    GenerationTargetDto classDef =
        GenerationTargetDtoBuilder.create()
            .packageName("com.example")
            .classDeclaration(
                c ->
                    c.name("Dto")
                        .fields(
                            f -> f.fieldName("samePackage").fieldType("com.example", "Sibling"),
                            f -> f.fieldName("langType").fieldType("java.lang", "String"),
                            f -> f.fieldName("needed").fieldType("java.util", "Optional")))
            .build();

    assertEquals(List.of("java.util.Optional"), fqns(classDef));
  }

  @Test
  void importsTypedValueExpressionTypes() {
    GenerationTargetDto classDef =
        GenerationTargetDtoBuilder.create()
            .packageName("com.example")
            .classDeclaration(
                c ->
                    c.name("Dto")
                        .annotation(
                            a ->
                                a.annotationType("com.example", "Anno")
                                    .addMemberClass("type", File.class)))
            .build();

    assertEquals(List.of("java.io.File"), fqns(classDef));
  }

  @Test
  void importsNestedTypesForSimpleNameUse() {
    TypeNameNested nested = new TypeNameNested(new TypeName("com.example", "Outer"), "Inner");
    GenerationTargetDto classDef =
        GenerationTargetDtoBuilder.create()
            .packageName("com.example")
            .classDeclaration(
                c -> c.name("Dto").field(f -> f.fieldName("nested").fieldType(nested)))
            .build();

    assertEquals(List.of("com.example.Outer.Inner"), fqns(classDef));
  }

  @Test
  void detectsNestedSimpleNameCollisions() {
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"));
    collector.addTypeImports(new TypeNameNested(new TypeName("com.one", "Outer"), "Inner"));
    collector.addTypeImports(new TypeNameNested(new TypeName("com.two", "Other"), "Inner"));

    assertEquals(Set.of("Inner"), collector.getCollidingSimpleNames());
  }

  @Test
  void importsSortedAlphabetically() {
    GenerationTargetDto classDef =
        GenerationTargetDtoBuilder.create()
            .packageName("com.example")
            .classDeclaration(
                c ->
                    c.name("Dto")
                        .fields(
                            f -> f.fieldName("z").fieldType("java.util", "TreeSet"),
                            f -> f.fieldName("a").fieldType("java.util", "ArrayDeque"),
                            f -> f.fieldName("m").fieldType("java.time", "Instant")))
            .build();

    assertEquals(
        List.of("java.time.Instant", "java.util.ArrayDeque", "java.util.TreeSet"), fqns(classDef));
  }

  @Test
  void toleratesNullImportStatements() {
    GenerationTargetDto classDef =
        GenerationTargetDtoBuilder.create()
            .packageName("com.example")
            .classDeclaration(
                c ->
                    c.name("Dto")
                        .field(f -> f.fieldName("needed").fieldType("java.util", "Optional")))
            .importStatement((ImportStatement) null)
            .build();

    assertEquals(List.of("java.util.Optional"), fqns(classDef));
  }

  @Test
  void genericTypeImportsRawTypeAndArguments() {
    GenerationTargetDto classDef =
        GenerationTargetDtoBuilder.create()
            .packageName("com.example")
            .classDeclaration(
                c ->
                    c.name("Dto")
                        .field(
                            f ->
                                f.fieldName("mapping").fieldType("com.example", "StringIntegerMap"))
                        .method(
                            m ->
                                m.methodName("values")
                                    .returnType("java.util", "Collection")
                                    .parameter(new TypeName("com.other", "KeyDto"), "key")))
            .build();

    assertTrue(fqns(classDef).contains("java.util.Collection"));
    assertTrue(fqns(classDef).contains("com.other.KeyDto"));
  }

  private static GenerationTargetDto classDef(String pkg, String name) {
    return GenerationTargetDtoBuilder.create()
        .packageName(pkg)
        .classDeclaration(c -> c.name(name))
        .build();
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
                                                .returnType(
                                                    new org.javahelpers.codegen.model.type.TypeName(
                                                        "elements", "Element")))))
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
    return GenerationTargetDtoBuilder.create()
        .packageName("example")
        .declaration(declaration)
        .build();
  }
}
