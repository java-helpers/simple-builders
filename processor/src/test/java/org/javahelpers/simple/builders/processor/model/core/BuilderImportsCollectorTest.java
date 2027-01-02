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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.type.TypeName;
import org.junit.jupiter.api.Test;

class BuilderImportsCollectorTest {

  @Test
  void collidingTypeImportIsDroppedAndRecorded() {
    BuilderImportsCollector collector = new BuilderImportsCollector();
    collector.addCollisionAware(new RegularImport(new TypeName("com.a", "Date")));
    collector.addCollisionAware(new RegularImport(new TypeName("com.b", "Date")));

    assertEquals(1, collector.getImports().size());
    assertEquals(1, collector.getCollisions().size());
    assertEquals("com.b.Date", qualifiedName(collector.getCollisions().get(0).dropped()));
    assertEquals("com.a.Date", collector.getCollisions().get(0).winnerQualifiedName());
  }

  @Test
  void sameTypeImportIsNoCollision() {
    BuilderImportsCollector collector = new BuilderImportsCollector();
    collector.addCollisionAware(new RegularImport(new TypeName("com.a", "Date")));
    collector.addCollisionAware(new RegularImport(new TypeName("com.a", "Date")));

    assertEquals(1, collector.getImports().size());
    assertTrue(collector.getCollisions().isEmpty());
  }

  @Test
  void collidingStaticImportIsDroppedAndRecorded() {
    BuilderImportsCollector collector = new BuilderImportsCollector();
    collector.addCollisionAware(new StaticImport(new TypeName("com.a", "Util"), "of"));
    collector.addCollisionAware(new StaticImport(new TypeName("com.b", "Helper"), "of"));

    assertEquals(1, collector.getImports().size());
    assertEquals(1, collector.getCollisions().size());
    assertEquals("com.a.Util", collector.getCollisions().get(0).winnerQualifiedName());
  }

  @Test
  void wildcardImportsNeverCollide() {
    BuilderImportsCollector collector = new BuilderImportsCollector();
    collector.addCollisionAware(RegularImport.starImport("com.a"));
    collector.addCollisionAware(RegularImport.starImport("com.b"));

    assertEquals(2, collector.getImports().size());
    assertTrue(collector.getCollisions().isEmpty());
  }

  @Test
  void distinctNamesDoNotCollide() {
    BuilderImportsCollector collector = new BuilderImportsCollector();
    collector.addCollisionAware(new RegularImport(new TypeName("com.a", "Date")));
    collector.addCollisionAware(new RegularImport(new TypeName("com.b", "Time")));

    assertEquals(2, collector.getImports().size());
    assertTrue(collector.getCollisions().isEmpty());
  }

  private static String qualifiedName(
      org.javahelpers.codegen.model.imports.ImportStatement statement) {
    return ((RegularImport) statement).getType().getRawQualifiedName();
  }
}
