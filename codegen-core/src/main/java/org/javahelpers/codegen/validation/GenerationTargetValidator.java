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
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.declaration.AnnotationTypeDeclarationDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDto;
import org.javahelpers.codegen.model.declaration.EnumDeclarationDto;
import org.javahelpers.codegen.model.declaration.InterfaceDeclarationDto;
import org.javahelpers.codegen.model.declaration.RecordDeclarationDto;
import org.javahelpers.codegen.model.declaration.TypeDeclarationDto;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.imports.RegularImport;
import org.javahelpers.codegen.model.imports.StaticImport;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.MethodDto;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.type.EnumConstantDto;
import org.javahelpers.codegen.model.type.GenericParameterDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.javahelpers.codegen.util.JavaSignatures;

/** Validates Java-language and declaration-model rules independently of rendering backends. */
public final class GenerationTargetValidator {

  private final GenerationTargetDto target;

  private final AnnotationTypeResolver annotationTypeResolver;

  private final List<String> violations = new ArrayList<>();

  /**
   * Immutable per-declaration validation state, threaded through the validation calls instead of
   * mutated instance fields: the dotted context name for violation messages, the type-variable
   * upper bounds visible at the declaration and the chain of enclosing declarations for cycle
   * detection.
   */
  private record DeclarationContext(
      TypeDeclarationDto declaration,
      String name,
      Map<String, TypeName> typeVariableUpperBounds,
      Set<TypeDeclarationDto> declarationPath) {}

  private GenerationTargetValidator(GenerationTargetDto target, AnnotationTypeResolver resolver) {
    this.target = Objects.requireNonNull(target, "target cannot be null");
    this.annotationTypeResolver = Objects.requireNonNull(resolver, "resolver cannot be null");
  }

  public static void validate(GenerationTargetDto target, AnnotationTypeResolver resolver)
      throws CodeGenerationException {
    new GenerationTargetValidator(target, resolver).run();
  }

  public static void validate(GenerationTargetDto target) throws CodeGenerationException {
    validate(target, name -> Optional.empty());
  }

  private void run() throws CodeGenerationException {
    validatePackageName();
    TypeDeclarationDto declaration = target.getDeclaration();
    Map<String, TypeName> bounds = new HashMap<>();
    JavaSignatures.addTypeVariableUpperBounds(JavaSignatures.generics(declaration), bounds);
    Set<TypeDeclarationDto> path = Collections.newSetFromMap(new IdentityHashMap<>());
    path.add(declaration);
    validateDeclaration(
        new DeclarationContext(
            declaration, target.getTypeName().getFullQualifiedName(), bounds, path),
        false,
        Set.of());
    validateImportCollisions();
    if (!violations.isEmpty()) {
      throw new CodeGenerationException(
          "Invalid generation target %s:%n - %s"
              .formatted(
                  target.getTypeName().getFullQualifiedName(), String.join("\n - ", violations)));
    }
  }

  private void validatePackageName() {
    if (!target.getPackageName().isEmpty() && !SourceVersion.isName(target.getPackageName())) {
      addViolation("Illegal package name '%s'", target.getPackageName());
    }
  }

  private void validateFields(List<ClassFieldDto> fields, DeclarationContext ctx) {
    Set<String> seen = new HashSet<>();
    for (ClassFieldDto field : fields) {
      String element = "field '" + field.getFieldName() + "'";
      validateTypeAnnotations(field.getFieldType(), element, ctx);
      validateName(field.getFieldName(), "field name", ctx);
      if (!seen.add(field.getFieldName())) {
        addViolation(
            """
            Duplicate field name '%s' in %s\
            """,
            field.getFieldName(), ctx.name());
      }
      if (field.getLiteralInitializer() != null
          && field.getLiteralInitializer().getKind() == ValueExpression.Kind.ANNOTATION) {
        addViolation(
            """
            Field '%s' in %s is initialized with a nested annotation, which is only legal inside \
            annotation members, not in value initializers            """,
            field.getFieldName(), ctx.name());
      }
    }
  }

  private void validateConstructors(
      List<ConstructorDto> constructors, TypeDeclarationDto declaration, DeclarationContext ctx) {
    Set<String> signatures = new HashSet<>();
    for (ConstructorDto constructor : constructors) {
      validateAnnotations(constructor.getAnnotations(), "constructor", ctx);
      validateParameters(constructor.getParameters(), "constructor", ctx);
      String signature =
          JavaSignatures.constructorSignature(
              JavaSignatures.effectiveConstructorParameters(declaration, constructor),
              ctx.typeVariableUpperBounds());
      if (!signatures.add(signature)) {
        addViolation(
            """
            Duplicate constructor signature '%s' in %s\
            """,
            signature, ctx.name());
      }
    }
  }

  private void validateMethods(List<MethodDto> methods, DeclarationContext ctx) {
    Set<String> signatures = new HashSet<>();
    for (MethodDto method : methods) {
      String element = "method '" + method.getMethodName() + "'";
      validateAnnotations(method.getAnnotations(), element, ctx);
      validateTypeAnnotations(method.getReturnType(), element, ctx);
      validateParameters(method.getParameters(), "method '" + method.getMethodName() + "'", ctx);
      validateName(method.getMethodName(), "method name", ctx);
      validateGenericNames(method.getGenericParameters(), ctx);
      if (method.isFinal()
          && (ctx.declaration() instanceof InterfaceDeclarationDto
              || ctx.declaration() instanceof AnnotationTypeDeclarationDto)) {
        addViolation("Method '%s' in %s cannot be final", method.getMethodName(), ctx.name());
      }
      validateSafeVarargsModifiers(method, ctx);
      String signature = JavaSignatures.methodSignature(method, ctx.typeVariableUpperBounds());
      if (!signatures.add(signature)) {
        addViolation(
            """
            Duplicate method signature '%s' in %s\
            """,
            signature, ctx.name());
      }
    }
  }

  private void validateSafeVarargsModifiers(MethodDto method, DeclarationContext ctx) {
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
          method.getMethodName(), ctx.name());
    }
  }

  private void validateGenericNames(List<GenericParameterDto> generics, DeclarationContext ctx) {
    for (GenericParameterDto generic : generics) {
      validateName(generic.getName(), "type variable", ctx);
      generic
          .getUpperBounds()
          .forEach(
              type -> validateTypeAnnotations(type, "bound of '" + generic.getName() + "'", ctx));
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
          target.getTypeName().getFullQualifiedName(), memberName, previous, owner);
    }
  }

  private void validateDeclaration(
      DeclarationContext ctx, boolean nested, Set<String> enclosingNames) {
    TypeDeclarationDto declaration = ctx.declaration();
    validateTypeSignature(declaration, nested, ctx);
    List<ClassFieldDto> fields = JavaSignatures.fields(declaration);
    validateFields(fields, ctx);
    validateConstantFields(declaration, fields, ctx);
    if (declaration instanceof RecordDeclarationDto rec) {
      validateRecordRules(rec, ctx);
    }
    if (declaration instanceof EnumDeclarationDto enumeration) {
      validateEnumRules(enumeration, fields, ctx);
    }
    validateConstructors(JavaSignatures.constructors(declaration), declaration, ctx);
    validateMethods(declaration.getMethods(), ctx);
    if (declaration instanceof AnnotationTypeDeclarationDto) {
      validateAnnotationElements(declaration.getMethods(), declaration.getName(), ctx);
    }
    validateNestedTypes(declaration, enclosingNames, ctx);
  }

  private void validateTypeSignature(
      TypeDeclarationDto declaration, boolean nested, DeclarationContext ctx) {
    validateName(declaration.getName(), "type name", ctx);
    validateAnnotations(declaration.getAnnotations(), "type '" + declaration.getName() + "'", ctx);
    validateGenericNames(JavaSignatures.generics(declaration), ctx);
    JavaSignatures.generics(declaration).stream()
        .flatMap(g -> g.getUpperBounds().stream())
        .forEach(t -> validateTypeAnnotations(t, "type parameter bound", ctx));
    if (!nested
        && (declaration.getVisibility() == AccessModifier.PRIVATE
            || declaration.getVisibility() == AccessModifier.PROTECTED)) {
      addViolation("Top-level type '%s' cannot be private or protected", declaration.getName());
    }
    if (declaration instanceof ClassDeclarationDto clazz) {
      if (!nested && clazz.isStatic()) {
        addViolation("Top-level class '%s' cannot be static", clazz.getName());
      }
      validateTypeAnnotations(clazz.getSuperType(), "supertype", ctx);
    }
    for (var iface : JavaSignatures.interfaces(declaration)) {
      validateAnnotations(iface.getAnnotations(), "interface '" + iface.getSimpleName() + "'", ctx);
      iface.getTypeParameters().forEach(t -> validateTypeAnnotations(t, "interface", ctx));
    }
  }

  private void validateConstantFields(
      TypeDeclarationDto declaration, List<ClassFieldDto> fields, DeclarationContext ctx) {
    if (!(declaration instanceof InterfaceDeclarationDto)
        && !(declaration instanceof AnnotationTypeDeclarationDto)) {
      return;
    }
    fields.stream()
        .filter(
            field -> !field.isStatic() || !field.isFinal() || field.getLiteralInitializer() == null)
        .forEach(
            field ->
                addViolation(
                    "Constant field '%s' in %s must be static, final and initialized",
                    field.getFieldName(), ctx.name()));
  }

  private void validateRecordRules(RecordDeclarationDto recordDeclaration, DeclarationContext ctx) {
    recordDeclaration.getStaticFields().stream()
        .filter(field -> !field.isStatic())
        .forEach(
            field ->
                addViolation(
                    "Record field '%s' in %s must be static", field.getFieldName(), ctx.name()));
    recordDeclaration.getComponents().stream()
        .filter(component -> component.getLiteralInitializer() != null || component.isStatic())
        .forEach(
            component ->
                addViolation(
                    "Record component '%s' in %s cannot be static or initialized",
                    component.getFieldName(), ctx.name()));
  }

  private void validateEnumRules(
      EnumDeclarationDto enumeration, List<ClassFieldDto> fields, DeclarationContext ctx) {
    Set<String> constants = new HashSet<>();
    for (EnumConstantDto constant : enumeration.getConstants()) {
      validateName(constant.getName(), "enum constant name", ctx);
      if (!constants.add(constant.getName())
          || fields.stream().anyMatch(f -> Objects.equals(f.getFieldName(), constant.getName()))) {
        addViolation("Duplicate enum constant '%s' in %s", constant.getName(), ctx.name());
      }
      validateEnumConstantBody(constant, ctx);
    }
    enumeration.getConstructors().stream()
        .filter(
            constructor ->
                constructor.getVisibility() == AccessModifier.PUBLIC
                    || constructor.getVisibility() == AccessModifier.PROTECTED
                    || constructor.getVisibility() == AccessModifier.DEFAULT)
        .forEach(
            constructor ->
                addViolation("Enum constructors cannot be public or protected in %s", ctx.name()));
  }

  private void validateEnumConstantBody(EnumConstantDto constant, DeclarationContext ctx) {
    // Constant-specific class bodies follow anonymous-class rules (JLS 15.9.5): no static members
    // except constants and no abstract methods — every method must define a body.
    validateFields(constant.getFields(), ctx);
    validateMethods(constant.getMethods(), ctx);
    constant.getFields().stream()
        .filter(
            field ->
                field.isStatic() && (!field.isFinal() || field.getLiteralInitializer() == null))
        .forEach(
            field ->
                addViolation(
                    "Field '%s' in body of enum constant '%s' in %s cannot be static unless final and initialized",
                    field.getFieldName(), constant.getName(), ctx.name()));
    constant.getMethods().stream()
        .filter(MethodDto::isStatic)
        .forEach(
            method ->
                addViolation(
                    "Method '%s' in body of enum constant '%s' in %s cannot be static",
                    method.getMethodName(), constant.getName(), ctx.name()));
    constant.getMethods().stream()
        .filter(
            method ->
                method.getMethodCodeDto() == null
                    || StringUtils.isBlank(method.getMethodCodeDto().getCodeFormat()))
        .forEach(
            method ->
                addViolation(
                    "Method '%s' in body of enum constant '%s' in %s must define a body",
                    method.getMethodName(), constant.getName(), ctx.name()));
  }

  private void validateNestedTypes(
      TypeDeclarationDto declaration, Set<String> enclosingNames, DeclarationContext ctx) {
    Set<String> names = new HashSet<>();
    Set<String> ancestors = new HashSet<>(enclosingNames);
    ancestors.add(declaration.getName());
    for (TypeDeclarationDto child : declaration.getNestedTypes()) {
      if (!names.add(child.getName())) {
        addViolation("Duplicate nested type name '%s' in %s", child.getName(), ctx.name());
      }
      if (ancestors.contains(child.getName())) {
        addViolation(
            "Nested type '%s' collides with an enclosing type name in %s",
            child.getName(), ctx.name());
      }
      if (ctx.declarationPath().contains(child)) {
        addViolation("Cyclic nested declaration in %s", ctx.name());
        continue;
      }
      Set<TypeDeclarationDto> childPath = Collections.newSetFromMap(new IdentityHashMap<>());
      childPath.addAll(ctx.declarationPath());
      childPath.add(child);
      Map<String, TypeName> childBounds = new HashMap<>(ctx.typeVariableUpperBounds());
      JavaSignatures.addTypeVariableUpperBounds(JavaSignatures.generics(child), childBounds);
      validateDeclaration(
          new DeclarationContext(child, ctx.name() + "." + child.getName(), childBounds, childPath),
          true,
          ancestors);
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
          target.getTypeName().getFullQualifiedName(), simpleName, previous, fqn);
    }
  }

  private void validateParameters(
      Iterable<MethodParameterDto> parameters, String owner, DeclarationContext ctx) {
    Set<String> seen = new HashSet<>();
    boolean blankReported = false;
    for (MethodParameterDto parameter : parameters) {
      String element = "parameter '" + parameter.getParameterName() + "' of " + owner;
      validateAnnotations(parameter.getAnnotations(), element, ctx);
      validateTypeAnnotations(parameter.getParameterType(), element, ctx);
      if (StringUtils.isBlank(parameter.getParameterName())) {
        if (!blankReported) {
          addViolation(
              """
              Unnamed parameter in %s of %s\
              """,
              owner, ctx.name());
          blankReported = true;
        }
        continue;
      }
      validateName(parameter.getParameterName(), "parameter name", ctx);
      if (!seen.add(parameter.getParameterName())) {
        addViolation(
            """
            Duplicate parameter name '%s' in %s of %s\
            """,
            parameter.getParameterName(), owner, ctx.name());
      }
    }
  }

  private void validateAnnotationElements(
      List<MethodDto> elements, String ownerName, DeclarationContext ctx) {
    elements.forEach(element -> validateAnnotationElement(element, ownerName, ctx));
  }

  private void validateAnnotationElement(
      MethodDto element, String ownerName, DeclarationContext ctx) {
    if (element.hasCode()) {
      addViolation(
          "Annotation element '%s' in %s cannot have a body", element.getMethodName(), ctx.name());
    }
    if (element.isStatic()) {
      addViolation(
          "Annotation element '%s' in %s cannot be static", element.getMethodName(), ctx.name());
    }
    if (!element.getParameters().isEmpty()) {
      addViolation(
          "Annotation type '%s' in %s declares element '%s' with parameters, but"
              + " annotation elements cannot have parameters",
          ownerName, ctx.name(), element.getMethodName());
    }
    if (element.getReturnType() == null || TypeNamePrimitive.VOID.equals(element.getReturnType())) {
      addViolation(
          "Annotation type '%s' in %s declares element '%s' with void or missing return type,"
              + " but annotation elements must return a value",
          ownerName, ctx.name(), element.getMethodName());
    }
    if (!element.getGenericParameters().isEmpty()) {
      addViolation(
          "Annotation type '%s' in %s declares generic element '%s', but"
              + " annotation elements cannot declare type parameters",
          ownerName, ctx.name(), element.getMethodName());
    }
  }

  private void validateAnnotations(
      Iterable<AnnotationDto> annotations, String element, DeclarationContext ctx) {
    Set<String> seen = new HashSet<>();
    Set<String> reported = new HashSet<>();
    for (AnnotationDto annotation : annotations) {
      String name = annotation.getAnnotationType().getRawQualifiedName();
      if (!seen.add(name)
          && reported.add(name)
          && annotationTypeResolver.isRepeatable(name).equals(Optional.of(false))) {
        addViolation(
            "Duplicate non-repeatable annotation '%s' on %s in %s", name, element, ctx.name());
      }
      validateAnnotationMembers(annotation, element, ctx);
    }
  }

  private void validateAnnotationMembers(
      AnnotationDto annotation, String element, DeclarationContext ctx) {
    for (ValueExpression member : annotation.getMembers().values()) {
      validateMemberValue(member, false, element, ctx);
    }
  }

  private void validateMemberValue(
      ValueExpression member, boolean insideArray, String element, DeclarationContext ctx) {
    if (member.getKind() == ValueExpression.Kind.ARRAY) {
      if (insideArray) {
        addViolation("Nested array in annotation member on %s in %s", element, ctx.name());
        return;
      }
      member.getElements().forEach(e -> validateMemberValue(e, true, element, ctx));
    } else if (member.getKind() == ValueExpression.Kind.ANNOTATION) {
      validateAnnotationMembers(member.getAnnotation(), element, ctx);
    }
  }

  private void validateTypeAnnotations(TypeName type, String element, DeclarationContext ctx) {
    validateTypeAnnotations(type, element, Collections.newSetFromMap(new IdentityHashMap<>()), ctx);
  }

  private void validateTypeAnnotations(
      TypeName type, String element, Set<TypeName> visited, DeclarationContext ctx) {
    if (type == null || !visited.add(type)) {
      return;
    }
    validateAnnotations(type.getAnnotations(), "type-use on " + element, ctx);
    if (type instanceof TypeNameGeneric generic) {
      validateTypeAnnotations(generic.getRawType(), element, visited, ctx);
      generic
          .getInnerTypeArguments()
          .forEach(t -> validateTypeAnnotations(t, element, visited, ctx));
    } else if (type instanceof TypeNameArray array) {
      validateTypeAnnotations(array.getTypeOfArray(), element, visited, ctx);
    } else if (type instanceof TypeNameNested nested) {
      validateTypeAnnotations(nested.getEnclosingType(), element, visited, ctx);
    } else if (type instanceof TypeNameWildcard wildcard) {
      wildcard.getBound().ifPresent(t -> validateTypeAnnotations(t, element, visited, ctx));
    }
  }

  private void validateName(String name, String kind, DeclarationContext ctx) {
    if (StringUtils.isBlank(name)) {
      addViolation("Missing %s in %s", kind, ctx.name());
      return;
    }
    if (SourceVersion.isKeyword(name)) {
      addViolation(
          """
          %s '%s' is a Java reserved word in %s\
          """,
          kind, name, ctx.name());
      return;
    }
    if (!SourceVersion.isIdentifier(name) || name.contains(".")) {
      addViolation(
          """
          %s '%s' is not a legal Java identifier in %s\
          """,
          kind, name, ctx.name());
    }
  }

  private void addViolation(String messageTemplate, Object... arguments) {
    violations.add(messageTemplate.strip().formatted(arguments));
  }
}
