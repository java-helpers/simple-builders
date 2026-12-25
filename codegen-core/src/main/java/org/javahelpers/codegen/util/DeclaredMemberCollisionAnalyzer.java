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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.EnumDeclarationDto;
import org.javahelpers.codegen.model.declaration.RecordDeclarationDto;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.type.EnumConstantDto;

/**
 * Scans methods declared in the generated compilation unit with their lexical type paths. A
 * declared method hides a static-imported method of the same simple name in its own scope and in
 * lexically nested scopes, so rendering must fall back to owner-qualified or fully qualified
 * references there. Record components participate through their implicit accessor methods, and enum
 * constant class bodies form their own scopes.
 */
final class DeclaredMemberCollisionAnalyzer {

  /** A declared method with the lexical type path of its declaring scope. */
  record DeclaredMethod(String name, List<String> declarationPath) {

    /** Whether the declaration scope encloses the usage scope lexically. */
    boolean hidesIn(List<String> usageTypePath) {
      return declarationPath.size() <= usageTypePath.size()
          && usageTypePath.subList(0, declarationPath.size()).equals(declarationPath);
    }
  }

  private final List<DeclaredMethod> declaredMethods = new ArrayList<>();

  private DeclaredMemberCollisionAnalyzer() {}

  /**
   * Scans the generation target for declared methods hiding static-imported simple names.
   *
   * @param target generation target to scan
   * @return declared methods with their lexical type paths
   */
  static Set<DeclaredMethod> scanDeclaredMethods(GenerationTargetDto target) {
    DeclaredMemberCollisionAnalyzer analyzer = new DeclaredMemberCollisionAnalyzer();
    analyzer.scanDeclaration(target.getDeclaration(), List.of(target.getDeclaration().getName()));
    return new LinkedHashSet<>(analyzer.declaredMethods);
  }

  private void scanDeclaration(TypeDeclarationDto declaration, List<String> typePath) {
    if (declaration instanceof RecordDeclarationDto record) {
      record.getComponents().stream()
          .map(ClassFieldDto::getFieldName)
          .forEach(component -> declaredMethods.add(new DeclaredMethod(component, typePath)));
    }
    declaration
        .getMethods()
        .forEach(
            method -> declaredMethods.add(new DeclaredMethod(method.getMethodName(), typePath)));
    if (declaration instanceof EnumDeclarationDto enumeration) {
      enumeration.getConstants().forEach(constant -> scanEnumConstant(constant, typePath));
    }
    declaration
        .getNestedTypes()
        .forEach(nested -> scanDeclaration(nested, append(typePath, nested.getName())));
  }

  private void scanEnumConstant(EnumConstantDto constant, List<String> typePath) {
    List<String> constantBodyPath = append(typePath, constant.getName());
    constant
        .getMethods()
        .forEach(
            method ->
                declaredMethods.add(new DeclaredMethod(method.getMethodName(), constantBodyPath)));
  }

  private static List<String> append(List<String> path, String name) {
    List<String> result = new ArrayList<>(path);
    result.add(name);
    return List.copyOf(result);
  }
}
