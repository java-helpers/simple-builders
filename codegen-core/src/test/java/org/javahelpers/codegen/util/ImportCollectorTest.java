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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.javahelpers.codegen.GenerationSettings;
import org.javahelpers.codegen.logging.ProcessingLogger;
import org.javahelpers.codegen.logging.SinkProcessingLogger;
import org.javahelpers.codegen.model.annotation.AnnotationDtoBuilder;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.InterfaceDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.javadoc.JavadocCodeBlockDtoBuilder;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.type.EnumConstantDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.junit.jupiter.api.Test;

/** Unit tests for {@link ImportCollector}: skip rules, generic args and sort order. */
class ImportCollectorTest {

  private static final ProcessingLogger NOOP_LOGGER = SinkProcessingLogger.noop();

  /** Shared bounded wildcard used by the traversal tests; unbounded wildcards yield no import. */
  private static final TypeNameWildcard INSTANT_EXTENDS_WILDCARD =
      TypeNameWildcard.extendsBound(Instant.class);

  @Test
  void nestedImportsEraseOwnersAndCollectTheirArguments() {
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
    collectTypes(collector, TypeName.parse("other.Outer<Instant>.Inner<File>.Deep"));
    assertEquals(
        """
        java.io.File
        java.time.Instant
        other.Outer.Inner.Deep""",
        fqnsText(collector.generateImportResolution().getImports()));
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
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
    collectTypes(collector, first, second);
    assertEquals(
        """
        java.io.File
        java.time.Instant
        other.Outer.Inner""",
        fqnsText(collector.generateImportResolution().getImports()));
    assertEquals(Set.of(), collector.generateImportResolution().getCollidingSimpleNames());
    GenerationTargetDto target = classDef("test", "Target");
    target.addImport(first);
    target.addImport(second);
    collector.collectImports(target);
    assertEquals(Set.of(), collector.generateImportResolution().getCollidingSimpleNames());
    assertEquals(
        """
        other.Outer.Inner""",
        new RegularImport(first).getFullyQualifiedName());
  }

  @Test
  void convenienceImportMethodsTraverseWildcardBounds() {
    GenerationTargetDto target = classDef("test", "Target");
    target.addImport(new TypeNameWildcard());
    target.addImport(INSTANT_EXTENDS_WILDCARD);
    assertEquals("java.time.Instant", fqnsText(target.getImports()));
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
    assertEquals("java.time.Instant", fqnsText(target.getImports()));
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
    target.addImport(type);
    assertEquals(expected, fqnsText(target.getImports()));
    assertEquals(
        expected,
        fqnsText(
            ClassDeclarationDtoBuilder.create()
                .name("Target")
                .importType(type)
                .buildTarget()
                .getImports()));
  }

  @Test
  void importShortcutsRejectNullTypes() {
    GenerationTargetDto target = classDef("test", "Target");
    var targetBuilder = ClassDeclarationDtoBuilder.create();
    assertThrows(IllegalArgumentException.class, () -> target.addImport((TypeName) null));
    assertThrows(IllegalArgumentException.class, () -> targetBuilder.importType((TypeName) null));
  }

  @Test
  void collectsWildcardBoundImportsInsteadOfWildcardTokens() {
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
    collectTypes(collector, new TypeNameWildcard());
    collectTypes(collector, TypeNameWildcard.extendsBound(TypeName.of(Instant.class)));
    collectTypes(
        collector, TypeNameWildcard.superBound(new TypeNameGeneric(List.class, File.class)));
    assertEquals(
        """
        java.io.File
        java.time.Instant
        java.util.List""",
        fqnsText(collector.generateImportResolution().getImports()));
  }

  private static String fqnsText(Set<ImportStatement> imports) {
    return imports.stream()
        .map(ImportStatement::getFullyQualifiedName)
        .collect(Collectors.joining("\n"));
  }

  private static List<String> fqns(GenerationTargetDto classDef) {
    return sortedImportsOf(classDef).stream().map(ImportStatement::getFullyQualifiedName).toList();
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
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
    TypeNameNested nested = new TypeNameNested(new TypeName("other", "Outer"), "Inner");
    collectTypes(collector, nested, new TypeName("other2", "Inner"));

    ImportResolution resolution = collector.generateImportResolution();
    assertFalse(resolution.isFullyQualified(nested));
    assertTrue(resolution.isFullyQualified(new TypeName("other2", "Inner")));
  }

  @Test
  void implicitImportsWinOverAutoCollectedExactImports() {
    for (String packageName : List.of("java.lang", "test")) {
      ImportCollector collector = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
      TypeName skipped = new TypeName(packageName, "String");
      TypeName imported = new TypeName("z", "String");
      collectTypes(collector, skipped, imported);

      ImportResolution resolution = collector.generateImportResolution();
      assertFalse(resolution.isFullyQualified(skipped));
      assertTrue(resolution.isFullyQualified(imported));
      assertEquals(Set.of("String"), resolution.getCollidingSimpleNames());
      assertTrue(resolution.getImports().isEmpty());
    }
  }

  @Test
  void samePackageTypeWinsOverJavaLangWithoutImports() {
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
    TypeName samePackage = new TypeName("test", "String");
    TypeName javaLang = TypeName.of(String.class);
    collectTypes(collector, samePackage, javaLang);

    ImportResolution resolution = collector.generateImportResolution();
    assertFalse(resolution.isFullyQualified(samePackage));
    assertTrue(resolution.isFullyQualified(javaLang));
    assertEquals(Set.of("String"), resolution.getCollidingSimpleNames());
    assertTrue(collector.generateImportResolution().getImports().isEmpty());
  }

  @Test
  void detectsNestedSimpleNameCollisions() {
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
    collectTypes(
        collector,
        new TypeNameNested(new TypeName("com.one", "Outer"), "Inner"),
        new TypeNameNested(new TypeName("com.two", "Other"), "Inner"));

    ImportResolution resolution = collector.generateImportResolution();
    assertFalse(
        resolution.isFullyQualified(new TypeNameNested(new TypeName("com.one", "Outer"), "Inner")));
    assertTrue(
        resolution.isFullyQualified(new TypeNameNested(new TypeName("com.two", "Other"), "Inner")));
    assertEquals(Set.of("Inner"), resolution.getCollidingSimpleNames());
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
        sortedImportsOf(target(declaration)).stream().map(i -> i.getFullyQualifiedName()).toList();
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
        sortedImportsOf(target(ClassDeclarationDtoBuilder.create().name("Empty").build()))
            .isEmpty());
  }

  private static GenerationTargetDto target(TypeDeclarationDto declaration) {
    GenerationTargetDto target = new GenerationTargetDto();
    target.setPackageName("example");
    target.setDeclaration(declaration);
    return target;
  }

  @Test
  void arrayComponentAnnotationsAreCollectedInsideNestedOwners() {
    var value = new TypeName("lib", "Value");
    value.addAnnotation(AnnotationDtoBuilder.create().annotationType("lib", "Mark").build());
    var type =
        new TypeNameNested(
            new TypeNameGeneric(new TypeName("lib", "Outer"), new TypeNameArray(value)), "Inner");
    var collector = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
    collectTypes(collector, type);
    assertEquals(
        "lib.Mark\nlib.Outer.Inner\nlib.Value",
        fqnsText(collector.generateImportResolution().getImports()));
  }

  @Test
  void javadocExampleReferencesParticipateInImports() {
    var doc = new JavadocDto("See the example");
    doc.setExampleUsageCodeBlock(
        JavadocCodeBlockDtoBuilder.create()
            .codeFormat("$other:T example = null;")
            .codeArgument("other", new TypeName("other", "Example"))
            .build());
    var declaration = ClassDeclarationDtoBuilder.create().name("Target").javadoc(doc).build();
    var target = new GenerationTargetDto();
    target.setPackageName("test");
    target.setDeclaration(declaration);
    var collector = new ImportCollector(target.getTypeName(), NOOP_LOGGER);
    collector.collectImports(target);
    assertEquals("other.Example", fqnsText(collector.generateImportResolution().getImports()));
  }

  @Test
  void logsChosenStaticAndTypeFallbacksOnce() {
    List<String> messages = new ArrayList<>();
    ProcessingLogger logger =
        new SinkProcessingLogger((severity, message) -> messages.add(message), true, null);
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .fields(
                f -> f.fieldName("alpha").fieldType("alpha", "Factory"),
                f -> f.fieldName("beta").fieldType("beta", "Factory"))
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$first:T(); $second:T(); $third:T();")
                                    .codeArgumentStaticMethod("first", "alpha.Factory.of")
                                    .codeArgumentStaticMethod("second", "beta.Factory.of")
                                    .codeArgumentStaticMethod("third", "gamma.OtherFactory.of")))
            .buildTarget();
    ImportCollector collector =
        new ImportCollector(target.getTypeName(), logger).collectImports(target);

    ImportResolution resolution = collector.generateImportResolution();

    assertEquals(
        List.of(
            "[DEBUG] Dropping import static beta.Factory.of: another exact owner wins member 'of' in sorted order; rendering fully qualified as beta.Factory.of()",
            "[DEBUG] Dropping import static gamma.OtherFactory.of: another exact owner wins member 'of' in sorted order; rendering owner-qualified as OtherFactory.of()",
            "[DEBUG] Dropping import beta.Factory: another type wins simple name 'Factory' in sorted order; rendering fully qualified as beta.Factory"),
        messages);
    assertSame(resolution, collector.generateImportResolution());
    assertEquals(3, messages.size(), "memoized resolution must not repeat diagnostics");
    assertTrue(
        resolution.getImports().contains(new RegularImport(TypeName.parse("gamma.OtherFactory"))));
    assertFalse(
        resolution.getImports().contains(new RegularImport(TypeName.parse("beta.Factory"))));
  }

  @Test
  void suppressesAutoCollectedExactTypeImportsCoveredByStarImports() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .field(f -> f.fieldName("list").fieldType(TypeName.parse("java.util.ArrayList")))
            .field(f -> f.fieldName("service").fieldType(TypeName.parse("com.other.Service")))
            .buildTarget();
    target.addImport(RegularImport.starImport("java.util"));
    target.addImport(new RegularImport(java.util.Date.class));
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    assertEquals(
        List.of("com.other.Service", "java.util.*", "java.util.Date"),
        resolution.getImports().stream().map(ImportStatement::getFullyQualifiedName).toList());
    assertFalse(
        resolution.isFullyQualified(TypeName.parse("java.util.ArrayList")),
        "the star-covered type renders with its simple name without an exact import");
  }

  @Test
  void starCoveredTypeOccupiesItsSimpleNameAgainstCollidingType() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .field(f -> f.fieldName("first").fieldType(TypeName.parse("alpha.Value")))
            .field(f -> f.fieldName("second").fieldType(TypeName.parse("beta.Value")))
            .buildTarget();
    target.addImport(RegularImport.starImport("alpha"));
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    // the star-covered alpha.Value occupies the simple name: beta.Value can neither be
    // exact-imported nor render simple — an exact beta.Value import would steal the binding of
    // the simple name from the star import
    assertEquals(
        List.of("alpha.*"),
        resolution.getImports().stream().map(ImportStatement::getFullyQualifiedName).toList());
    assertFalse(
        resolution.isFullyQualified(TypeName.parse("alpha.Value")),
        "the occupant renders simple through the star import");
    assertTrue(
        resolution.isFullyQualified(TypeName.parse("beta.Value")),
        "the competing type renders fully qualified");
  }

  @Test
  void userExactTypeImportWinsOverAutoCollectedCompetitor() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .field(f -> f.fieldName("first").fieldType(TypeName.parse("alpha.Value")))
            .field(f -> f.fieldName("second").fieldType(TypeName.parse("beta.Value")))
            .buildTarget();
    target.addImport(new RegularImport(TypeName.parse("beta.Value")));
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    // beta.Value would lose by sort order, but the user imported it deliberately: exact beats
    // auto-collected, so the binding stays with beta.Value and alpha.Value renders qualified
    assertEquals(
        List.of("beta.Value"),
        resolution.getImports().stream().map(ImportStatement::getFullyQualifiedName).toList());
    assertTrue(resolution.isFullyQualified(TypeName.parse("alpha.Value")));
    assertFalse(resolution.isFullyQualified(TypeName.parse("beta.Value")));
  }

  @Test
  void userExactTypeImportWinsOverStarCoveredOccupant() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .field(f -> f.fieldName("first").fieldType(TypeName.parse("alpha.Value")))
            .field(f -> f.fieldName("second").fieldType(TypeName.parse("beta.Value")))
            .buildTarget();
    target.addImport(RegularImport.starImport("alpha"));
    target.addImport(new RegularImport(TypeName.parse("beta.Value")));
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    // exact beats wildcard per Java precedence: the deliberate beta.Value import wins the simple
    // name even against the star-covered occupant
    assertFalse(resolution.isFullyQualified(TypeName.parse("beta.Value")));
  }

  @Test
  void userExactStaticImportWinsOverAutoDetectedCompetitor() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("Object value = $first.of:T();")
                                    .codeArgumentStaticMethod("first.of", "alpha.Factory.of")))
            .buildTarget();
    target.addImport(new StaticImport(TypeName.parse("beta.Factory"), "of"));
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    // beta.Factory.of would lose by sort order, but the user imported it deliberately: the
    // auto-detected alpha.Factory.of drops and renders owner-qualified, which needs the fallback
    // owner import of alpha.Factory
    assertEquals(
        List.of("static beta.Factory.of", "alpha.Factory"),
        resolution.getImports().stream()
            .map(value -> (value.isStatic() ? "static " : "") + value.getFullyQualifiedName())
            .toList());
  }

  @Test
  void starImportFactoryCreatesWildcardForPackage() {
    RegularImport star = RegularImport.starImport("java.util");

    assertTrue(star.isWildcard());
    assertEquals("java.util", star.getPackageName());
    assertEquals("java.util.*", star.getFullyQualifiedName());
  }

  @Test
  void starImportFactoryRejectsBlankPackage() {
    // a star import of the unnamed package cannot exist in Java
    assertThrows(IllegalArgumentException.class, () -> RegularImport.starImport(null));
    assertThrows(IllegalArgumentException.class, () -> RegularImport.starImport(" "));
  }

  @Test
  void conflictingUserExactTypeImportsSurviveUntouched() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .field(f -> f.fieldName("first").fieldType(TypeName.parse("alpha.Value")))
            .field(f -> f.fieldName("second").fieldType(TypeName.parse("beta.Value")))
            .buildTarget();
    target.addImport(new RegularImport(TypeName.parse("alpha.Value")));
    target.addImport(new RegularImport(TypeName.parse("beta.Value")));
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    // conflicting user imports are facts of the compilation unit, never collision casualties:
    // both survive and the compiler shows the user the conflict they created
    assertEquals(
        List.of("alpha.Value", "beta.Value"),
        resolution.getImports().stream().map(ImportStatement::getFullyQualifiedName).toList());
  }

  @Test
  void starCoveredTypeWithoutCollisionNeedsNoExactImport() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .field(f -> f.fieldName("settings").fieldType(TypeName.parse("gamma.Settings")))
            .buildTarget();
    target.addImport(RegularImport.starImport("gamma"));
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    assertEquals(
        List.of("gamma.*"),
        resolution.getImports().stream().map(ImportStatement::getFullyQualifiedName).toList());
    assertFalse(resolution.isFullyQualified(TypeName.parse("gamma.Settings")));
  }

  @Test
  void preservesFullQualificationOfStarCoveredLoserAgainstUserExactImport() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create().packageName("test").name("Target").buildTarget();
    target.addImport(RegularImport.starImport("java.util"));
    target.addImport(new RegularImport(java.sql.Date.class));
    target.addImport(new RegularImport(java.util.Date.class));
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    assertTrue(
        resolution.isFullyQualified(TypeName.of(java.util.Date.class)),
        "the star import must not hide the collision loser");
    assertTrue(
        resolution.isFullyQualified(TypeName.of(java.sql.Date.class)) == false,
        "the winner renders simple anyway");
  }

  @Test
  void keepsFullQualificationWhenNoStarImportCoversThePackage() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .field(f -> f.fieldName("when").fieldType(TypeName.of(java.util.Date.class)))
            .field(f -> f.fieldName("stamp").fieldType(TypeName.of(java.sql.Date.class)))
            .method(m -> m.methodName("use").methodCodeDto(c -> c.codeFormat("return;")))
            .importStatement(RegularImport.starImport("java.sql"))
            .buildTarget();
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    assertFalse(
        resolution.isFullyQualified(TypeName.of(java.sql.Date.class)),
        "the star-covered java.sql.Date binds the simple name through the wildcard");
    assertTrue(
        resolution.isFullyQualified(TypeName.of(java.util.Date.class)),
        "the star-covered occupant drops the competing auto-detected exact import of"
            + " java.util.Date, and no star import covers java.util, so it must be fully"
            + " qualified");
  }

  @Test
  void nestedAndTopLevelTypesCollideOnTheirLeafName() {
    ImportCollector collector = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
    TypeName nested = new TypeNameNested(new TypeName("alpha", "Outer"), "Inner");
    TypeName plain = new TypeName("beta", "Inner");
    collectTypes(collector, nested, plain);

    ImportResolution resolution = collector.generateImportResolution();
    assertFalse(resolution.isFullyQualified(nested));
    assertTrue(resolution.isFullyQualified(plain));
    assertEquals(
        List.of("alpha.Outer.Inner"),
        resolution.getImports().stream().map(ImportStatement::getFullyQualifiedName).toList());
  }

  @Test
  void emptyResolutionNeedsNoQualificationOrDiagnostics() {
    List<String> messages = new ArrayList<>();
    ProcessingLogger logger =
        new SinkProcessingLogger((severity, message) -> messages.add(message), true, null);
    ImportResolution resolution =
        new ImportCollector(TypeName.parse("test.Target"), logger).generateImportResolution();

    assertTrue(resolution.getImports().isEmpty());
    assertTrue(resolution.getCollidingSimpleNames().isEmpty());
    Set<String> collidingSimpleNames = resolution.getCollidingSimpleNames();
    assertThrows(UnsupportedOperationException.class, () -> collidingSimpleNames.add("String"));
    assertFalse(resolution.isFullyQualified(TypeName.of(String.class)));
    assertTrue(messages.isEmpty());
  }

  @Test
  void firstExactStaticImportSurvivesMemberCollision() {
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

    // like a colliding type import, the deterministic first exact static import survives and keeps
    // binding the simple member name; only the loser is dropped and its owner type is imported for
    // the qualified fallback
    assertEquals(
        List.of("static alpha.FirstFactory.of", "beta.SecondFactory"),
        importDescriptions(classDef),
        "the first exact static import in sorted order survives, the losing owner type is imported"
            + " for its qualified fallback");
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
                                    .codeArgumentStaticMethod(
                                        "second.of", "beta.SecondFactory.of")))
            .importStatement(StaticImport.starImport(TypeName.parse("alpha.FirstFactory")))
            .buildTarget();

    // the wildcard import remains effective for raw code blocks; rendering no longer infers
    // unqualified usage from it because the explicit resolution decides per reference
    assertEquals(
        List.of(
            "static alpha.FirstFactory.*", "static alpha.FirstFactory.of", "beta.SecondFactory"),
        importDescriptions(classDef),
        "wildcard import stays effective once rendering resolves references explicitly");

    ImportResolution resolution =
        new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER)
            .collectImports(classDef)
            .generateImportResolution();
    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("alpha.FirstFactory"), "of"),
        "single wildcard owner is the only possible provider once ambiguous exacts are dropped");
    assertEquals(
        ImportResolution.StaticMethodRendering.OWNER_QUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("beta.SecondFactory"), "of"),
        "colliding member renders owner-qualified for the second owner as well");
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
        new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER)
            .collectImports(classDef)
            .generateImportResolution();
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

  /** Import descriptions prefixed with {@code "static "} for static imports. */
  @Test
  void importsTraverseTopLevelAndNestedInterfaceDeclarations() {
    InterfaceName parent = new InterfaceName("contracts", "Parent");
    parent.getTypeParameters().add(TypeName.of(File.class));
    parent
        .getAnnotations()
        .add(
            AnnotationDtoBuilder.create()
                .annotationType("annotations", "Marker")
                .addMemberClass("value", Instant.class)
                .build());
    TypeDeclarationDto contract =
        InterfaceDeclarationDtoBuilder.create()
            .name("Contract")
            .extendedInterface(parent)
            .genericParameter(g -> g.name("T").upperBound(new TypeName("bounds", "Bound")))
            .constantField(f -> f.fieldName("VALUE").fieldType("fields", "ConstantType"))
            .method(
                m ->
                    m.methodName("read")
                        .returnType(new TypeName("results", "Result"))
                        .parameter(new TypeName("parameters", "Argument"), "argument"))
            .build();
    ClassDeclarationDto host = ClassDeclarationDtoBuilder.create().name("Host").build();
    host.getNestedTypes().add(contract);

    for (TypeDeclarationDto declaration : List.of(contract, host)) {
      assertEquals(
          List.of(
              "annotations.Marker",
              "bounds.Bound",
              "contracts.Parent",
              "fields.ConstantType",
              "java.io.File",
              "java.time.Instant",
              "parameters.Argument",
              "results.Result"),
          sortedImportsOf(target(declaration)).stream()
              .map(ImportStatement::getFullyQualifiedName)
              .toList());
    }
  }

  /** A member only provided through a single star static import binds the simple name. */
  @Test
  void resolvesSingleWildcardOwnerUnqualified() {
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
            .importStatement(StaticImport.starImport(TypeName.parse("alpha.FirstFactory")))
            .buildTarget();
    ImportResolution resolution =
        new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER)
            .collectImports(classDef)
            .generateImportResolution();
    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("alpha.FirstFactory"), "of"),
        "a single star static import owner is the only possible provider of the member");
  }

  /** Without a star import of the owner, the reference renders owner-qualified. */
  @Test
  void resolvesUnmatchedOwnerQualified() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(m -> m.methodName("use").methodCodeDto(c -> c.codeFormat("noop();")))
            .importStatement(StaticImport.starImport(TypeName.parse("beta.SecondFactory")))
            .buildTarget();

    ImportResolution resolution =
        new ImportCollector(new TypeName("com.example", "Dto"), NOOP_LOGGER)
            .collectImports(classDef)
            .generateImportResolution();

    assertEquals(
        ImportResolution.StaticMethodRendering.FULLY_QUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("alpha.FirstFactory"), "of"),
        "no exact or star import of alpha.FirstFactory exists and nothing imports the owner type,"
            + " so only full qualification renders correct java");

    classDef.addImport(new TypeName("alpha", "FirstFactory"));
    ImportResolution withOwnerImport =
        new ImportCollector(new TypeName("com.example", "Dto"), NOOP_LOGGER)
            .collectImports(classDef)
            .generateImportResolution();
    assertEquals(
        ImportResolution.StaticMethodRendering.OWNER_QUALIFIED,
        withOwnerImport.resolveStaticMethod(TypeName.parse("alpha.FirstFactory"), "of"),
        "with the owner type imported — as the collector's fallback owner imports arrange in"
            + " real generation — the reference renders owner-qualified");
  }

  /** Multiple star static imports make the simple member name ambiguous. */
  @Test
  void resolvesWildcardOwnerMatchUnqualified() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(m -> m.methodName("use").methodCodeDto(c -> c.codeFormat("use();")))
            .importStatement(StaticImport.starImport(TypeName.parse("alpha.FirstFactory")))
            .importStatement(StaticImport.starImport(TypeName.parse("beta.SecondFactory")))
            .buildTarget();
    ImportResolution resolution =
        new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER)
            .collectImports(classDef)
            .generateImportResolution();
    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("alpha.FirstFactory"), "of"),
        "the star import of the exact owner makes the unqualified reference legal; whether"
            + " another wildcard owner also provides the member is not decidable without host"
            + " knowledge, so an exact-import winner or an explicit user import has to resolve"
            + " such pathological ambiguity");
    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("beta.SecondFactory"), "of"),
        "the owner match is symmetric for every wildcard owner");
  }

  /**
   * When the losing exact static import is dropped, its owner type would be imported for the
   * qualified fallback — unless that owner type itself collides; then no import is added and the
   * reference renders fully qualified.
   */
  @Test
  void dropsFallbackOwnerImportWhenOwnerTypeCollides() {
    List<String> messages = new ArrayList<>();
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("factory").fieldType(TypeName.parse("alpha.Factory")))
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$first.of:T(); $second.of:T();")
                                    .codeArgumentStaticMethod("first.of", "alpha.Factory.of")
                                    .codeArgumentStaticMethod("second.of", "beta.Factory.of")))
            .buildTarget();
    // alpha.Factory.of wins the member in sorted order; beta.Factory would be imported for the
    // qualified fallback, but the simple name Factory already collides through the alpha.Factory
    // field type, so no owner import is added at all
    assertEquals(
        List.of("static alpha.Factory.of", "alpha.Factory"),
        importDescriptions(classDef),
        "no fallback owner import when the owner type itself collides");
    ImportResolution resolution =
        new ImportCollector(
                new TypeName("test", "Target"),
                new SinkProcessingLogger((severity, message) -> messages.add(message), true, null))
            .collectImports(classDef)
            .generateImportResolution();
    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("alpha.Factory"), "of"),
        "winner keeps binding the simple member name");
    assertEquals(
        ImportResolution.StaticMethodRendering.FULLY_QUALIFIED,
        resolution.resolveStaticMethod(TypeName.parse("beta.Factory"), "of"),
        "loser renders fully qualified because even its owner simple name collides");
    assertEquals(
        List.of(
            "[DEBUG] Dropping import static beta.Factory.of: another exact owner wins member 'of' in sorted order; rendering fully qualified as beta.Factory.of()"),
        messages,
        "an owner import that was never added must not be logged as dropped");
  }

  @Test
  void rendersStaticMethodReferencesFromResolvedBindings() {
    TypeName owner =
        new TypeNameNested(
            new TypeNameGeneric(new TypeName("lib", "Outer"), TypeName.of(String.class)),
            "Factory");
    var collector = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
    ImportResolution empty = collector.generateImportResolution();
    // without anything making the owner type referenceable, correct java demands full
    // qualification: a static member import does not import its owner type
    assertEquals("lib.Outer.Factory.of", empty.renderStaticMethodReference(owner, "of"));
    var target = classDef("test", "Target");
    target.addImport(new StaticImport(owner, "of"));
    ImportResolution exact =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();
    assertEquals("of", exact.renderStaticMethodReference(owner, "of"));
    assertEquals("lib.Outer.Factory.other", exact.renderStaticMethodReference(owner, "other"));

    var wildcardTarget = classDef("test", "Target");
    wildcardTarget.addImport(StaticImport.starImport(owner));
    ImportResolution wildcard =
        new ImportCollector(wildcardTarget.getTypeName(), NOOP_LOGGER)
            .collectImports(wildcardTarget)
            .generateImportResolution();
    assertEquals("of", wildcard.renderStaticMethodReference(owner, "of"));

    var colliding = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
    collectTypes(colliding, new TypeName("alpha", "Factory"), owner);
    assertEquals(
        "lib.Outer.Factory.of",
        colliding.generateImportResolution().renderStaticMethodReference(owner, "of"));
  }

  @Test
  void regularStarDetectionUsesTheStructuralLeafName() {
    assertTrue(RegularImport.starImport("java.util").isWildcard());
    assertTrue(
        new RegularImport(new TypeNameNested(new TypeName("lib", "Outer"), "*")).isWildcard());
    assertFalse(new RegularImport(new TypeName("java.util", "List")).isWildcard());
    assertFalse(
        new RegularImport(new TypeNameGeneric(TypeName.of(List.class), new TypeNameWildcard()))
            .isWildcard());
  }

  @Test
  void wildcardDetectionIsSharedByRegularAndStaticImports() {
    TypeName owner = new TypeNameNested(new TypeName("lib", "Outer"), "Factory");
    for (ImportStatement statement :
        List.of(
            RegularImport.starImport("java.util"),
            new RegularImport(new TypeNameNested(owner, "*")),
            StaticImport.starImport(owner))) {
      assertTrue(statement.isWildcard(), statement::getFullyQualifiedName);
    }
    for (ImportStatement statement :
        List.of(new RegularImport(owner), new StaticImport(owner, "of"))) {
      assertFalse(statement.isWildcard(), statement::getFullyQualifiedName);
    }
    assertFalse(StaticImport.starImport(owner).isExact());
    assertTrue(new StaticImport(owner, "of").isExact());
  }

  @Test
  void declaredExactTypeImportBeatsJavaLang() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .field(f -> f.fieldName("local").fieldType(String.class))
            .field(f -> f.fieldName("external").fieldType(new TypeName("z", "String")))
            .buildTarget();
    target.addImport(new RegularImport(new TypeName("z", "String")));
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    assertTrue(resolution.isFullyQualified(TypeName.of(String.class)));
    assertFalse(resolution.isFullyQualified(new TypeName("z", "String")));
    assertEquals(Set.of("String"), resolution.getCollidingSimpleNames());
    assertEquals(
        List.of("z.String"),
        resolution.getImports().stream().map(ImportStatement::getFullyQualifiedName).toList());
  }

  @Test
  void javaLangAndStarCoveredUsageHaveNoWinner() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .field(f -> f.fieldName("local").fieldType(String.class))
            .field(f -> f.fieldName("external").fieldType(new TypeName("alpha", "String")))
            .field(f -> f.fieldName("other").fieldType(new TypeName("z", "String")))
            .buildTarget();
    target.addImport(RegularImport.starImport("alpha"));
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    assertEquals(Set.of("String"), resolution.getCollidingSimpleNames());
    assertTrue(resolution.isFullyQualified(TypeName.of(String.class)));
    assertTrue(resolution.isFullyQualified(new TypeName("alpha", "String")));
    assertTrue(resolution.isFullyQualified(new TypeName("z", "String")));
    assertEquals(
        List.of("alpha.*"),
        resolution.getImports().stream().map(ImportStatement::getFullyQualifiedName).toList());
  }

  @Test
  void samePackageTypeWinsOverJavaLangAndStarCoveredUsage() {
    GenerationTargetDto target =
        ClassDeclarationDtoBuilder.create()
            .packageName("test")
            .name("Target")
            .field(f -> f.fieldName("local").fieldType(new TypeName("test", "String")))
            .field(f -> f.fieldName("implicit").fieldType(String.class))
            .field(f -> f.fieldName("external").fieldType(new TypeName("alpha", "String")))
            .buildTarget();
    target.addImport(RegularImport.starImport("alpha"));
    ImportResolution resolution =
        new ImportCollector(target.getTypeName(), NOOP_LOGGER)
            .collectImports(target)
            .generateImportResolution();

    assertFalse(resolution.isFullyQualified(new TypeName("test", "String")));
    assertTrue(resolution.isFullyQualified(TypeName.of(String.class)));
    assertTrue(resolution.isFullyQualified(new TypeName("alpha", "String")));
    assertEquals(
        List.of("alpha.*"),
        resolution.getImports().stream().map(ImportStatement::getFullyQualifiedName).toList());
  }

  @Test
  void nestedTypesInImplicitPackagesStillNeedExactImports() {
    for (String packageName : List.of("test", "java.lang")) {
      TypeName nested = new TypeNameNested(new TypeName(packageName, "Outer"), "String");
      TypeName other = new TypeName("a", "String");
      ImportCollector collector = new ImportCollector(new TypeName("test", "Target"), NOOP_LOGGER);
      collectTypes(collector, nested, other);
      ImportResolution resolution = collector.generateImportResolution();

      assertTrue(resolution.isFullyQualified(nested));
      assertFalse(resolution.isFullyQualified(other));
      assertEquals(
          List.of("a.String"),
          resolution.getImports().stream().map(ImportStatement::getFullyQualifiedName).toList());
    }
  }

  @Test
  void rootDeclaredMethodHidesStaticImportInEveryScope() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .method(m -> m.methodName("of").methodCodeDto(c -> c.codeFormat("")))
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .buildTarget();

    // the declared method 'of' at the root scope hides the static-imported member everywhere in
    // the compilation unit, so the ineffective exact import is dropped and the owner type is
    // imported for the qualified rendering instead
    assertEquals(
        List.of("alpha.Factory"),
        importDescriptions(classDef),
        "root-hidden exact static import is dropped, owner type imported for qualified rendering");

    ImportResolution resolution =
        new ImportCollector(new TypeName("com.example", "Dto"), NOOP_LOGGER)
            .collectImports(classDef)
            .generateImportResolution();
    assertEquals(
        ImportResolution.StaticMethodRendering.OWNER_QUALIFIED,
        resolution.resolveStaticMethod(
            TypeName.parse("alpha.Factory"), "of", new TypePath(List.of("Dto", "Nested"))),
        "hidden member renders owner-qualified even in nested scopes");
  }

  @Test
  void nestedDeclaredMethodHidesStaticImportOnlyInNestedScope() {
    ClassDeclarationDto nested =
        ClassDeclarationDtoBuilder.create()
            .name("Nested")
            .method(m -> m.methodName("of").methodCodeDto(c -> c.codeFormat("")))
            .method(
                m ->
                    m.methodName("inner")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .build();
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .nestedType(nested)
            .method(
                m ->
                    m.methodName("outer")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .buildTarget();

    ImportResolution resolution =
        new ImportCollector(new TypeName("com.example", "Dto"), NOOP_LOGGER)
            .collectImports(classDef)
            .generateImportResolution();

    // the exact static import stays effective: hiding is limited to the nested scope
    assertTrue(
        resolution.getImports().stream()
            .anyMatch(i -> i.isStatic() && i.getFullyQualifiedName().equals("alpha.Factory.of")),
        "static import survives because outer scopes still bind it");
    assertEquals(
        ImportResolution.StaticMethodRendering.UNQUALIFIED,
        resolution.resolveStaticMethod(
            TypeName.parse("alpha.Factory"), "of", new TypePath(List.of("Dto"))),
        "usage in the outer scope keeps binding the unqualified member");
    assertEquals(
        ImportResolution.StaticMethodRendering.OWNER_QUALIFIED,
        resolution.resolveStaticMethod(
            TypeName.parse("alpha.Factory"), "of", new TypePath(List.of("Dto", "Nested"))),
        "usage inside the hidden nested scope renders owner-qualified");
  }

  @Test
  void hiddenUsageForcesFallbackOwnerImportAlthoughStaticImportSurvives() {
    ClassDeclarationDto nested =
        ClassDeclarationDtoBuilder.create()
            .name("Nested")
            .method(m -> m.methodName("of").methodCodeDto(c -> c.codeFormat("")))
            .method(
                m ->
                    m.methodName("inner")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .build();
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .nestedType(nested)
            .buildTarget();

    // the usage inside the hidden scope renders owner-qualified, so the owner type must be
    // importable even though the static import itself survives for outer scopes
    assertEquals(
        List.of("static alpha.Factory.of", "alpha.Factory"),
        importDescriptions(classDef),
        "owner type import appears for the usage inside the hidden scope");
  }

  @Test
  void recordComponentAccessorHidesStaticImport() {
    GenerationTargetDto classDef =
        org.javahelpers.codegen.model.declaration.RecordDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .component(c -> c.fieldName("of").fieldType(String.class))
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .buildTarget();

    // the implicit accessor of the record component hides the static-imported member at the root
    // scope, so the ineffective exact import is dropped
    assertEquals(
        List.of("alpha.Factory"),
        importDescriptions(classDef),
        "implicit record component accessor hides the static import at root scope");
  }

  @Test
  void rootDeclaredMethodHidesStaticImportInDefaultPackage() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .name("Dto")
            .method(m -> m.methodName("of").methodCodeDto(c -> c.codeFormat("")))
            .method(
                m ->
                    m.methodName("use")
                        .methodCodeDto(
                            c ->
                                c.codeFormat("$factory.of:T();")
                                    .codeArgumentStaticMethod("factory.of", "alpha.Factory.of")))
            .buildTarget();

    // hiding and shadowing apply in the default package exactly as in a named one: the
    // ineffective exact static import is dropped and the owner type imported for qualified
    // rendering
    assertEquals(
        List.of("alpha.Factory"),
        importDescriptions(classDef),
        "default-package compilation units hide static imports at root scope as well");
  }

  private static ImportCollector collectTypes(ImportCollector collector, TypeName... types) {
    var builder = ClassDeclarationDtoBuilder.create().packageName("test").name("Target");
    for (int i = 0; i < types.length; i++) {
      int index = i;
      TypeName type = types[i];
      builder.field(field -> field.fieldName("value" + index).fieldType(type));
    }
    return collector.collectImports(builder.buildTarget());
  }

  private static Set<ImportStatement> sortedImportsOf(GenerationTargetDto classDef) {
    return new ImportCollector(classDef.getTypeName(), NOOP_LOGGER)
        .collectImports(classDef)
        .generateImportResolution()
        .getImports();
  }

  private static List<String> importDescriptions(GenerationTargetDto classDef) {
    return sortedImportsOf(classDef).stream()
        .map(i -> (i.isStatic() ? "static " : "") + i.getFullyQualifiedName())
        .toList();
  }

  @Test
  void autoImportsDisabledSuppressesAutoDetectedImports() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("widget").fieldType(TypeName.parse("alpha.Widget")))
            .buildTarget();

    ImportResolution resolution =
        new ImportCollector(
                new TypeName("com.example", "Dto"), NOOP_LOGGER, new GenerationSettings(false))
            .collectImports(classDef)
            .generateImportResolution();

    assertTrue(
        resolution.getImports().isEmpty(),
        "no import is emitted when automatic import creation is disabled");
    assertTrue(
        resolution.isFullyQualified(TypeName.parse("alpha.Widget")),
        "unimported type renders fully qualified");
  }

  @Test
  void autoImportsDisabledKeepsUserImportedTypesSimple() {
    GenerationTargetDto classDef =
        ClassDeclarationDtoBuilder.create()
            .packageName("com.example")
            .name("Dto")
            .field(f -> f.fieldName("widget").fieldType(TypeName.parse("alpha.Widget")))
            .field(f -> f.fieldName("gadget").fieldType(TypeName.parse("beta.Gadget")))
            .buildTarget();
    classDef.addImport(new RegularImport(TypeName.parse("alpha.Widget")));
    classDef.addImport(RegularImport.starImport("beta"));

    ImportResolution resolution =
        new ImportCollector(
                new TypeName("com.example", "Dto"), NOOP_LOGGER, new GenerationSettings(false))
            .collectImports(classDef)
            .generateImportResolution();

    assertFalse(
        resolution.isFullyQualified(TypeName.parse("alpha.Widget")),
        "user exact import keeps the simple name");
    assertFalse(
        resolution.isFullyQualified(TypeName.parse("beta.Gadget")),
        "user wildcard import keeps the simple name");
    assertTrue(
        resolution.isFullyQualified(TypeName.parse("gamma.Tool")),
        "unimported type renders fully qualified");
    assertFalse(
        resolution.isFullyQualified(TypeName.parse("java.lang.Object")),
        "java.lang stays simple without any import");
    assertFalse(
        resolution.isFullyQualified(TypeName.parse("com.example.Other")),
        "same-package types stay simple without any import");
  }
}
