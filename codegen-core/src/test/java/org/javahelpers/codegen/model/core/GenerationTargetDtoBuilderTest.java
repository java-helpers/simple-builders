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

import java.util.List;
import java.util.Set;
import org.javahelpers.codegen.enums.FormattingMode;
import org.javahelpers.codegen.model.declaration.AnnotationTypeDeclarationDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDto;
import org.javahelpers.codegen.model.declaration.EnumDeclarationDto;
import org.javahelpers.codegen.model.declaration.InterfaceDeclarationDto;
import org.javahelpers.codegen.model.declaration.RecordDeclarationDto;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.type.TypeName;
import org.junit.jupiter.api.Test;

class GenerationTargetDtoBuilderTest {
  @Test
  void buildsCompilationUnitAndCopiesEveryProperty() {
    GenerationTargetDto source =
        GenerationTargetDtoBuilder.create()
            .packageName("example")
            .classDeclaration(
                c -> c.name("Target").field(f -> f.fieldName("value").fieldType(String.class)))
            .importType(List.class)
            .importStatic(TypeName.of(Integer.class), "MAX_VALUE")
            .formattingMode(FormattingMode.NONE)
            .build();
    assertEquals(new TypeName("example", "Target"), source.getTypeName());
    for (GenerationTargetDto copy :
        List.of(
            new GenerationTargetDtoBuilder(source).build(),
            source.with().build(),
            source.with(b -> {}))) {
      assertEquals(source.getTypeName(), copy.getTypeName());
      assertEquals(source.getImports(), copy.getImports());
      assertNotSame(source.getImports(), copy.getImports());
      assertSame(source.getDeclaration(), copy.getDeclaration());
      assertEquals(FormattingMode.NONE, copy.getFormattingMode());
    }
    GenerationTargetDto changed = source.with(b -> b.packageName("other").importType(Set.class));
    assertEquals(new TypeName("other", "Target"), changed.getTypeName());
    assertEquals(2, source.getImports().size());
    assertEquals(3, changed.getImports().size());
    assertTrue(changed.getImports().contains(new RegularImport(Set.class)));
  }

  @Test
  void topLevelConsumersProduceTheirOwnFinalDeclarationDtos() {
    assertInstanceOf(
        ClassDeclarationDto.class,
        GenerationTargetDtoBuilder.create()
            .classDeclaration(c -> c.name("C"))
            .build()
            .getDeclaration());
    assertInstanceOf(
        InterfaceDeclarationDto.class,
        GenerationTargetDtoBuilder.create()
            .interfaceDeclaration(c -> c.name("I"))
            .build()
            .getDeclaration());
    assertInstanceOf(
        EnumDeclarationDto.class,
        GenerationTargetDtoBuilder.create()
            .enumDeclaration(c -> c.name("E"))
            .build()
            .getDeclaration());
    assertInstanceOf(
        RecordDeclarationDto.class,
        GenerationTargetDtoBuilder.create()
            .recordDeclaration(c -> c.name("R"))
            .build()
            .getDeclaration());
    assertInstanceOf(
        AnnotationTypeDeclarationDto.class,
        GenerationTargetDtoBuilder.create()
            .annotationTypeDeclaration(c -> c.name("A"))
            .build()
            .getDeclaration());
  }

  @Test
  void requiresADeclarationButAllowsUnnamedPackageAndEmptyImports() {
    GenerationTargetDtoBuilder emptyBuilder = GenerationTargetDtoBuilder.create();
    assertThrows(IllegalStateException.class, () -> emptyBuilder.build());
    GenerationTargetDtoBuilder nullTargetBuilder = GenerationTargetDtoBuilder.create();
    assertThrows(NullPointerException.class, () -> nullTargetBuilder.declaration(null));
    GenerationTargetDto target =
        GenerationTargetDtoBuilder.create().classDeclaration(c -> c.name("Target")).build();
    assertEquals("", target.getPackageName());
    assertEquals("Target", target.getTypeName().getFullQualifiedName());
    assertTrue(target.getImports().isEmpty());
    assertNull(target.getFormattingMode());
  }
}
