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
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import javax.lang.model.SourceVersion;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.CodeGenerationException;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.core.ClassFieldDto;
import org.javahelpers.codegen.model.core.GenerationTargetClassDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.codegen.model.type.NestedTypeDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.javahelpers.codegen.util.JavaSignatures;

/**
 * Validates generation-target DTOs before a backend-specific generator is invoked.
 *
 * <p>All violations are collected and reported together, pointing at the offending element. Covers
 * duplicate parameter names, duplicate method signatures, duplicate field names, nested type name
 * collisions, simple-name collisions of explicit imports and Java reserved words or illegal
 * identifiers for all name-bearing properties.
 *
 * <p>Duplicate annotations are rejected only when the supplied resolver knows their type is not
 * repeatable. Callers must provide annotation metadata; unresolved types are not rejected.
 *
 * <p>The public entry point is static, but validation internally works on an instance so that the
 * collected violations, the validation context and the type-variable bounds do not have to be
 * threaded through every method signature.
 */
public final class GenerationTargetValidator {

  private final GenerationTargetClassDto target;
  private final AnnotationTypeResolver annotationTypeResolver;
  private final List<String> violations = new ArrayList<>();
  private String context;
  private Map<String, TypeName> typeVariableUpperBounds;

  private GenerationTargetValidator(
      GenerationTargetClassDto target, AnnotationTypeResolver resolver) {
    this.target = target;
    this.annotationTypeResolver = Objects.requireNonNull(resolver, "resolver cannot be null");
    this.context = target.getTypeName().getFullQualifiedName();
    this.typeVariableUpperBounds = JavaSignatures.typeVariableUpperBounds(target.getGenerics());
  }

  /**
   * Validates a generation target with annotation metadata from the supplied resolver.
   *
   * @param target target class definition
   * @param resolver annotation metadata resolver; unknown types are not rejected
   * @throws CodeGenerationException if the target is invalid
   * @throws NullPointerException if the resolver is null
   */
  public static void validate(GenerationTargetClassDto target, AnnotationTypeResolver resolver)
      throws CodeGenerationException {
    new GenerationTargetValidator(target, resolver).run();
  }

  /**
   * Validates a generation target without annotation metadata. Annotations whose types cannot be
   * resolved are not rejected; duplicate detection applies only where repeatability is unknown in
   * the same way for both occurrences. Use {@link #validate(GenerationTargetClassDto,
   * AnnotationTypeResolver)} when compiler metadata is available.
   *
   * @param target target class definition
   * @throws CodeGenerationException if the target is invalid
   */
  public static void validate(GenerationTargetClassDto target) throws CodeGenerationException {
    validate(target, name -> java.util.Optional.empty());
  }

  private void run() throws CodeGenerationException {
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

  private void validateClassSignature() {
    validateName(target.getTypeName().getClassName(), "class name");
    validateAnnotations(target.getClassAnnotations(), "class");
    validateTypeAnnotations(target.getSuperType(), "supertype");
    for (var interfaceName : target.getInterfaces()) {
      String element = "interface '" + interfaceName.getSimpleName() + "'";
      validateAnnotations(interfaceName.getAnnotations(), element);
      interfaceName.getTypeParameters().forEach(type -> validateTypeAnnotations(type, element));
    }
    validateGenericNames(target.getGenerics());
  }

  private void validateFields(List<ClassFieldDto> fields) {
    Set<String> seen = new HashSet<>();
    for (ClassFieldDto field : fields) {
      String element = "field '" + field.getFieldName() + "'";
      validateTypeAnnotations(field.getFieldType(), element);
      validateName(field.getFieldName(), "field name");
      if (!seen.add(field.getFieldName())) {
        addViolation(
            """
            Duplicate field name '%s' in %s\
            """,
            field.getFieldName(), context);
      }
      if (field.getLiteralInitializer() != null
          && field.getLiteralInitializer().getKind() == ValueExpression.Kind.ANNOTATION) {
        addViolation(
            """
            Field '%s' in %s is initialized with a nested annotation, which is only legal inside \
            annotation members, not in value initializers            """,
            field.getFieldName(), context);
      }
    }
  }

  private void validateConstructors(List<ConstructorDto> constructors) {
    Set<String> signatures = new HashSet<>();
    for (ConstructorDto constructor : constructors) {
      validateAnnotations(constructor.getAnnotations(), "constructor");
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
      String element = "method '" + method.getMethodName() + "'";
      validateAnnotations(method.getAnnotations(), element);
      validateTypeAnnotations(method.getReturnType(), element);
      validateParameters(method.getParameters(), "method '" + method.getMethodName() + "'");
      validateName(method.getMethodName(), "method name");
      validateGenericNames(method.getGenericParameters());
      boolean hasSafeVarargs =
          method.getAnnotations().stream()
              .anyMatch(
                  annotation ->
                      "java.lang.SafeVarargs"
                          .equals(annotation.getAnnotationType().getFullQualifiedName()));
      boolean isPrivate = method.getModifier().filter(AccessModifier.PRIVATE::equals).isPresent();
      if (hasSafeVarargs && !method.isFinal() && !method.isStatic() && !isPrivate) {
        addViolation(
            "Method '%s' is annotated with @SafeVarargs but is neither final, static nor private in %s",
            method.getMethodName(), context);
      }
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
      validateAnnotations(nestedType.getAnnotations(), "nested type '" + nestedName + "'");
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
    if (nestedType.getKind() != NestedTypeDto.NestedTypeKind.INTERFACE) {
      return;
    }
    if (!nestedType.getConstructors().isEmpty()) {
      addViolation(
          """
          Nested interface '%s' in %s declares constructors, but interfaces cannot have constructors\
          """,
          nestedName, context);
    }
    for (ClassFieldDto field : nestedType.getClassFields()) {
      boolean isConstant =
          field.isStatic() && field.isFinal() && field.getLiteralInitializer() != null;
      if (!isConstant) {
        addViolation(
            """
            Nested interface '%s' in %s declares field '%s' which is not a constant: fields on interfaces must be static, final and initialized\
            """,
            nestedName, context, field.getFieldName());
      }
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
      generic
          .getUpperBounds()
          .forEach(type -> validateTypeAnnotations(type, "bound of '" + generic.getName() + "'"));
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
      String element = "parameter '" + parameter.getParameterName() + "' of " + owner;
      validateAnnotations(parameter.getAnnotations(), element);
      validateTypeAnnotations(parameter.getParameterType(), element);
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

  private void validateAnnotations(Iterable<AnnotationDto> annotations, String element) {
    Set<String> seen = new HashSet<>();
    Set<String> reported = new HashSet<>();
    for (AnnotationDto annotation : annotations) {
      String name = annotation.getAnnotationType().getRawQualifiedName();
      if (!seen.add(name)
          && reported.add(name)
          && annotationTypeResolver.isRepeatable(name).equals(Optional.of(false))) {
        addViolation(
            "Duplicate non-repeatable annotation '%s' on %s in %s", name, element, context);
      }
    }
  }

  private void validateTypeAnnotations(TypeName type, String element) {
    validateTypeAnnotations(type, element, Collections.newSetFromMap(new IdentityHashMap<>()));
  }

  private void validateTypeAnnotations(TypeName type, String element, Set<TypeName> visited) {
    if (type == null || !visited.add(type)) {
      return;
    }
    validateAnnotations(type.getAnnotations(), "type-use on " + element);
    if (type instanceof TypeNameGeneric generic) {
      validateTypeAnnotations(generic.getRawType(), element, visited);
      generic.getInnerTypeArguments().forEach(t -> validateTypeAnnotations(t, element, visited));
    } else if (type instanceof TypeNameArray array) {
      validateTypeAnnotations(array.getTypeOfArray(), element, visited);
    } else if (type instanceof TypeNameNested nested) {
      validateTypeAnnotations(nested.getEnclosingType(), element, visited);
    } else if (type instanceof TypeNameWildcard wildcard) {
      wildcard.getBound().ifPresent(t -> validateTypeAnnotations(t, element, visited));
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
