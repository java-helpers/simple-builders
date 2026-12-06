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

package org.javahelpers.codegen.validation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.lang.model.SourceVersion;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.CodeGenerationException;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.GenerationTargetClassDto;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.codegen.model.type.NestedTypeDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.util.JavaSignatures;

/**
 * Validates generation-target DTOs before a backend-specific generator is invoked.
 *
 * <p>All violations are collected and reported together, pointing at the offending element. Covers
 * duplicate parameter names, duplicate method signatures, duplicate field names, nested type name
 * collisions, simple-name collisions of explicit imports and Java reserved words or illegal
 * identifiers for all name-bearing properties.
 *
 * <p>The public entry point is static, but validation internally works on an instance so that the
 * collected violations, the validation context and the type-variable bounds do not have to be
 * threaded through every method signature.
 */
public final class GenerationTargetValidator {

  private final GenerationTargetClassDto target;
  private final List<String> violations = new ArrayList<>();
  private String context;
  private Map<String, TypeName> typeVariableUpperBounds;

  private GenerationTargetValidator(GenerationTargetClassDto target) {
    this.target = target;
    this.context = target.getTypeName().getFullQualifiedName();
    this.typeVariableUpperBounds = JavaSignatures.typeVariableUpperBounds(target.getGenerics());
  }

  /**
   * Validates a generation target.
   *
   * @param target target class definition
   * @throws CodeGenerationException if the target is invalid, listing all violations found
   */
  public static void validate(GenerationTargetClassDto target) throws CodeGenerationException {
    new GenerationTargetValidator(target).run();
  }

  private void run() throws CodeGenerationException {
    validateKindRestrictions();
    validateClassSignature();
    validateFields(target.getClassFields());
    validateConstructors(target.getConstructors());
    validateMethods(target.getMethods());
    validateNestedTypes();
    validateImportCollisions();

    if (!violations.isEmpty()) {
      throw new CodeGenerationException(
          "Invalid generation target %s:%n - %s"
              .formatted(
                  target.getTypeName().getFullQualifiedName(), String.join("\n - ", violations)));
    }
  }

  private void validateKindRestrictions() {
    switch (target.getKind()) {
      case INTERFACE -> {
        rejectIfNotEmpty(
            target.getEnumConstants(),
            "Interface '%s' declares enum constants, but only enums can declare enum constants");
        rejectIfNotEmpty(
            target.getConstructors(),
            "Interface '%s' declares constructors, but interfaces cannot have constructors");
        rejectIfNotEmpty(
            target.getClassFields(),
            "Interface '%s' declares fields, but fields on interfaces are implicit constants"
                + " and cannot be generated as declared");
        rejectIfNotNull(
            target.getSuperType(),
            "Interface '%s' declares a super type, but interfaces can only extend interfaces"
                + " via the interfaces list");
      }
      case ENUM -> {
        rejectIfNotEmpty(
            target.getGenerics(),
            "Enum '%s' declares generic parameters, but enums cannot be generic");
        rejectIfNotNull(
            target.getSuperType(),
            "Enum '%s' declares a super type, but enums implicitly extend java.lang.Enum");
      }
      case RECORD -> {
        rejectIfNotEmpty(
            target.getEnumConstants(),
            "Record '%s' declares enum constants, but only enums can declare enum constants");
        validateRecordComponents(target.getClassFields(), target.getTypeName().getClassName());
        rejectIfNotNull(
            target.getSuperType(),
            "Record '%s' declares a super type, but records implicitly extend java.lang.Record");
      }
      case ANNOTATION_TYPE -> {
        rejectIfNotEmpty(
            target.getEnumConstants(),
            "Annotation type '%s' declares enum constants, but only enums can declare enum constants");
        validateAnnotationElements(
            target.getMethods(), target.getTypeName().getClassName(), "the target class");
        rejectIfNotEmpty(
            target.getConstructors(),
            "Annotation type '%s' declares constructors, but annotation types cannot have constructors");
        rejectIfNotEmpty(
            target.getClassFields(),
            "Annotation type '%s' declares fields, but fields are not supported on annotation types");
        rejectIfNotEmpty(
            target.getGenerics(),
            "Annotation type '%s' declares generic parameters, but annotation types cannot be generic");
        rejectIfNotNull(
            target.getSuperType(),
            "Annotation type '%s' declares a super type, but annotation types cannot extend types");
        rejectIfNotEmpty(
            target.getInterfaces(),
            "Annotation type '%s' declares interfaces, but annotation types cannot implement interfaces");
      }
      case CLASS -> {
        rejectIfNotEmpty(
            target.getEnumConstants(),
            "Class '%s' declares enum constants, but only enums can declare enum constants");
      }
    }
    validateMisplacedKindMembers();
  }

  private void rejectIfNotEmpty(java.util.Collection<?> members, String messagePattern) {
    if (!members.isEmpty()) {
      addViolation(messagePattern, target.getTypeName().getClassName());
    }
  }

  private void rejectIfNotNull(Object member, String messagePattern) {
    if (member != null) {
      addViolation(messagePattern, target.getTypeName().getClassName());
    }
  }

  /**
   * Validates the elements of an annotation type: annotation elements must be non-generic,
   * parameterless methods returning a non-void value — invalid shapes are illegal Java for every
   * generation backend.
   */
  private void validateAnnotationElements(
      List<MethodDto> elements, String ownerName, String elementContext) {
    for (MethodDto element : elements) {
      if (!element.getParameters().isEmpty()) {
        addViolation(
            "Annotation type '%s' in %s declares element '%s' with parameters, but"
                + " annotation elements cannot have parameters",
            ownerName, elementContext, element.getMethodName());
      }
      if (element.getReturnType() == null
          || TypeNamePrimitive.VOID.equals(element.getReturnType())) {
        addViolation(
            "Annotation type '%s' in %s declares element '%s' with void or missing return type,"
                + " but annotation elements must return a value",
            ownerName, elementContext, element.getMethodName());
      }
      if (!element.getGenericParameters().isEmpty()) {
        addViolation(
            "Annotation type '%s' in %s declares generic element '%s', but"
                + " annotation elements cannot declare type parameters",
            ownerName, elementContext, element.getMethodName());
      }
    }
  }

  private void validateMisplacedKindMembers() {
    if (!target.getEnumConstants().isEmpty()) {
      addViolation(
          "%s '%s' declares enum constants, but generation of top-level enums is not supported yet"
              + " — enum constants are only rendered for nested enums",
          target.getKind(), target.getTypeName().getClassName());
    }
  }

  /**
   * Validates the fields of a record: they become the record components in the header, so they must
   * not declare a literal initializer — component values are assigned through the canonical
   * constructor.
   */
  private void validateRecordComponents(List<ClassFieldDto> fields, String ownerName) {
    for (ClassFieldDto field : fields) {
      if (field.getLiteralInitializer() != null) {
        addViolation(
            "Record component field '%s' of '%s' declares a literal initializer, but record"
                + " component values are assigned through the canonical constructor",
            field.getFieldName(), ownerName);
      }
    }
  }

  private void validateClassSignature() {
    validateName(target.getTypeName().getClassName(), "class name");
    validateGenericNames(target.getGenerics());
  }

  private void validateFields(List<ClassFieldDto> fields) {
    Set<String> seen = new HashSet<>();
    for (ClassFieldDto field : fields) {
      validateName(field.getFieldName(), "field name");
      if (!seen.add(field.getFieldName())) {
        addViolation(
            """
            Duplicate field name '%s' in %s\
            """,
            field.getFieldName(), context);
      }
    }
  }

  private void validateConstructors(List<ConstructorDto> constructors) {
    Set<String> signatures = new HashSet<>();
    for (ConstructorDto constructor : constructors) {
      validateParameters(constructor.getParameters(), "constructor");
      String signature =
          JavaSignatures.constructorSignature(constructor.getParameters(), typeVariableUpperBounds);
      if (!signatures.add(signature)) {
        addViolation(
            """
            Duplicate constructor signature '%s' in %s\
            """,
            signature, context);
      }
    }
  }

  private void validateMethods(List<MethodDto> methods) {
    Set<String> signatures = new HashSet<>();
    for (MethodDto method : methods) {
      validateParameters(method.getParameters(), "method '" + method.getMethodName() + "'");
      validateName(method.getMethodName(), "method name");
      validateGenericNames(method.getGenericParameters());
      String signature = JavaSignatures.methodSignature(method, typeVariableUpperBounds);
      if (!signatures.add(signature)) {
        addViolation(
            """
            Duplicate method signature '%s' in %s\
            """,
            signature, context);
      }
    }
  }

  private void validateNestedTypes() {
    Set<String> names = new HashSet<>();
    for (NestedTypeDto nestedType : target.getNestedTypes()) {
      String nestedName = nestedType.getTypeName();
      validateName(nestedName, "nested type name");
      validateGenericNames(nestedType.getGenericParameters());
      if (!names.add(nestedName)) {
        addViolation(
            """
            Duplicate nested type name '%s' in %s\
            """,
            nestedName, context);
      }
      if (nestedName.equals(target.getTypeName().getClassName())) {
        addViolation(
            """
            Nested type '%s' collides with the target class name in %s\
            """,
            nestedName, context);
      }
      validateNestedTypeRestrictions(nestedType, nestedName);
      validateNestedTypeMembers(nestedType, nestedName);
    }
  }

  private void validateNestedTypeRestrictions(NestedTypeDto nestedType, String nestedName) {
    if (nestedType.getKind() != NestedTypeDto.NestedTypeKind.ENUM
        && !nestedType.getEnumConstants().isEmpty()) {
      addViolation(
          "Nested %s '%s' declares enum constants, but only enums can declare enum constants",
          nestedType.getKind().name().toLowerCase(java.util.Locale.ROOT), nestedName);
    }
    switch (nestedType.getKind()) {
      case INTERFACE -> {
        rejectNestedIfNotEmpty(
            nestedType.getConstructors(),
            "Nested interface '%s' in %s declares constructors, but interfaces cannot have constructors",
            nestedName);
        rejectNestedIfNotEmpty(
            nestedType.getClassFields(),
            "Nested interface '%s' in %s declares fields, but fields on interfaces are implicit"
                + " constants and cannot be generated as declared",
            nestedName);
      }
      case ENUM ->
          rejectNestedIfNotEmpty(
              nestedType.getGenericParameters(),
              "Nested enum '%s' in %s declares generic parameters, but enums cannot be generic",
              nestedName);
      case RECORD -> validateRecordComponents(nestedType.getClassFields(), nestedName);
      case ANNOTATION_TYPE -> {
        rejectIfNotEmpty(
            target.getEnumConstants(),
            "Annotation type '%s' declares enum constants, but only enums can declare enum constants");
        validateAnnotationElements(nestedType.getMethods(), nestedName, context);
        rejectNestedIfNotEmpty(
            nestedType.getConstructors(),
            "Nested annotation type '%s' in %s declares constructors, but annotation types cannot"
                + " have constructors",
            nestedName);
        rejectNestedIfNotEmpty(
            nestedType.getClassFields(),
            "Nested annotation type '%s' in %s declares fields, but fields are not supported on"
                + " annotation types",
            nestedName);
        rejectNestedIfNotEmpty(
            nestedType.getGenericParameters(),
            "Nested annotation type '%s' in %s declares generic parameters, but annotation types"
                + " cannot be generic",
            nestedName);
      }
      case CLASS -> {
        rejectIfNotEmpty(
            target.getEnumConstants(),
            "Class '%s' declares enum constants, but only enums can declare enum constants");
      }
    }
    validateMisplacedNestedKindMembers(nestedType, nestedName);
  }

  private void rejectNestedIfNotEmpty(
      java.util.Collection<?> members, String messagePattern, String nestedName) {
    if (!members.isEmpty()) {
      addViolation(messagePattern, nestedName, context);
    }
  }

  private void validateMisplacedNestedKindMembers(NestedTypeDto nestedType, String nestedName) {
    if (nestedType.getKind() != NestedTypeDto.NestedTypeKind.ENUM
        && !nestedType.getEnumConstants().isEmpty()) {
      addViolation(
          "Nested %s '%s' in %s declares enum constants, but enum constants are only valid for enums",
          nestedType.getKind(), nestedName, context);
    }
  }

  private void validateNestedTypeMembers(NestedTypeDto nestedType, String nestedName) {
    String outerContext = context;
    Map<String, TypeName> outerTypeVariableUpperBounds = typeVariableUpperBounds;
    context = outerContext + "." + nestedName;
    typeVariableUpperBounds = new HashMap<>(outerTypeVariableUpperBounds);
    JavaSignatures.addTypeVariableUpperBounds(
        nestedType.getGenericParameters(), typeVariableUpperBounds);
    try {
      validateFields(nestedType.getClassFields());
      validateConstructors(nestedType.getConstructors());
      validateMethods(nestedType.getMethods());
    } finally {
      context = outerContext;
      typeVariableUpperBounds = outerTypeVariableUpperBounds;
    }
  }

  private void validateGenericNames(List<GenericParameterDto> generics) {
    for (GenericParameterDto generic : generics) {
      validateName(generic.getName(), "type variable");
    }
  }

  private void validateImportCollisions() {
    Map<String, String> simpleNameToFqn = new HashMap<>();
    Set<String> reportedSimpleNames = new HashSet<>();
    Map<String, String> memberNameToOwner = new HashMap<>();
    Set<String> reportedMembers = new HashSet<>();
    for (ImportStatement importStatement : target.getImports()) {
      if (importStatement instanceof RegularImport regularImport) {
        registerSimpleName(regularImport.getType(), simpleNameToFqn, reportedSimpleNames);
      } else if (importStatement instanceof StaticImport staticImport) {
        registerStaticImport(staticImport, memberNameToOwner, reportedMembers);
      }
    }
  }

  private void registerStaticImport(
      StaticImport staticImport, Map<String, String> memberNameToOwner, Set<String> reported) {
    String memberName = staticImport.getMemberName();
    String owner = staticImport.getType().getRawQualifiedName();
    if (StringUtils.isBlank(memberName) || StringUtils.isBlank(owner)) {
      return;
    }
    String previous = memberNameToOwner.putIfAbsent(memberName, owner);
    if (previous != null && !previous.equals(owner) && reported.add(memberName)) {
      addViolation(
          """
          Static import collision in %s: member '%s' is imported from both '%s' and '%s'\
          """,
          context, memberName, previous, owner);
    }
  }

  private void registerSimpleName(
      TypeName type, Map<String, String> simpleNameToFqn, Set<String> reported) {
    String packageName = type.getPackageName();
    String simpleName = type.getSimpleName();
    if (StringUtils.isBlank(packageName) || StringUtils.isBlank(simpleName)) {
      return;
    }
    String fqn = type.getRawQualifiedName();
    String previous = simpleNameToFqn.putIfAbsent(simpleName, fqn);
    if (previous != null && !previous.equals(fqn) && reported.add(simpleName)) {
      addViolation(
          """
          Simple name collision in %s: '%s' is referenced from both '%s' and '%s'\
          """,
          context, simpleName, previous, fqn);
    }
  }

  private void validateParameters(Iterable<MethodParameterDto> parameters, String owner) {
    Set<String> seen = new HashSet<>();
    boolean blankReported = false;
    for (MethodParameterDto parameter : parameters) {
      if (StringUtils.isBlank(parameter.getParameterName())) {
        if (!blankReported) {
          addViolation(
              """
              Unnamed parameter in %s of %s\
              """,
              owner, context);
          blankReported = true;
        }
        continue;
      }
      validateName(parameter.getParameterName(), "parameter name");
      if (!seen.add(parameter.getParameterName())) {
        addViolation(
            """
            Duplicate parameter name '%s' in %s of %s\
            """,
            parameter.getParameterName(), owner, context);
      }
    }
  }

  private void validateName(String name, String kind) {
    if (StringUtils.isBlank(name)) {
      return;
    }
    if (SourceVersion.isKeyword(name)) {
      addViolation(
          """
          %s '%s' is a Java reserved word in %s\
          """,
          kind, name, context);
      return;
    }
    if (!SourceVersion.isName(name)) {
      addViolation(
          """
          %s '%s' is not a legal Java identifier in %s\
          """,
          kind, name, context);
    }
  }

  private void addViolation(String messageTemplate, Object... arguments) {
    violations.add(messageTemplate.strip().formatted(arguments));
  }
}
