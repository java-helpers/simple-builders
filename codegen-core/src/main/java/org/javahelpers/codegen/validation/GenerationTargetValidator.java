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

  private final Set<TypeDeclarationDto> declarationPath =
      Collections.newSetFromMap(new IdentityHashMap<>());

  private String context;

  private TypeDeclarationDto currentDeclaration;

  private Map<String, TypeName> typeVariableUpperBounds = Map.of();

  private GenerationTargetValidator(GenerationTargetDto target, AnnotationTypeResolver resolver) {
    this.target = Objects.requireNonNull(target, "target cannot be null");
    this.annotationTypeResolver = Objects.requireNonNull(resolver, "resolver cannot be null");
    this.context = target.getTypeName().getFullQualifiedName();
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
    validateDeclaration(target.getDeclaration(), false, Set.of(), Map.of());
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
      // a constructor without parameters on a record is the compact constructor: records cannot
      // declare a no-arg constructor, so this state is unambiguous and needs no separate flag
      boolean compact =
          currentDeclaration instanceof RecordDeclarationDto
              && constructor.getParameters().isEmpty();
      validateParameters(constructor.getParameters(), "constructor");
      String signature =
          JavaSignatures.constructorSignature(
              compact && currentDeclaration instanceof RecordDeclarationDto rec
                  ? rec.getComponents().stream()
                      .map(
                          field -> {
                            MethodParameterDto parameter = new MethodParameterDto();
                            parameter.setParameterName(field.getFieldName());
                            parameter.setParameterTypeName(field.getFieldType());
                            return parameter;
                          })
                      .toList()
                  : constructor.getParameters(),
              typeVariableUpperBounds);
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

  private void validateDeclaration(
      TypeDeclarationDto declaration,
      boolean nested,
      Set<String> enclosingNames,
      Map<String, TypeName> outerBounds) {
    if (!declarationPath.add(declaration)) {
      addViolation("Cyclic nested declaration in %s", context);
      return;
    }
    TypeDeclarationDto previousDeclaration = currentDeclaration;
    Map<String, TypeName> previousBounds = typeVariableUpperBounds;
    String previousContext = context;
    currentDeclaration = declaration;
    typeVariableUpperBounds = new HashMap<>(outerBounds);
    JavaSignatures.addTypeVariableUpperBounds(
        JavaSignatures.generics(declaration), typeVariableUpperBounds);
    validateTypeSignature(declaration, nested);
    List<ClassFieldDto> fields = JavaSignatures.fields(declaration);
    validateFields(fields);
    validateConstantFields(declaration, fields);
    if (declaration instanceof RecordDeclarationDto rec) {
      validateRecordRules(rec);
    }
    if (declaration instanceof EnumDeclarationDto enumeration) {
      validateEnumRules(enumeration, fields);
    }
    validateConstructors(JavaSignatures.constructors(declaration));
    validateMethods(declaration.getMethods());
    if (declaration instanceof AnnotationTypeDeclarationDto) {
      validateAnnotationElements(declaration.getMethods(), declaration.getName(), context);
    }
    validateNestedTypes(declaration, enclosingNames, previousContext);
    currentDeclaration = previousDeclaration;
    typeVariableUpperBounds = previousBounds;
    context = previousContext;
    declarationPath.remove(declaration);
  }

  private void validateTypeSignature(TypeDeclarationDto declaration, boolean nested) {
    validateName(declaration.getName(), "type name");
    validateAnnotations(declaration.getAnnotations(), "type '" + declaration.getName() + "'");
    validateGenericNames(JavaSignatures.generics(declaration));
    JavaSignatures.generics(declaration).stream()
        .flatMap(g -> g.getUpperBounds().stream())
        .forEach(t -> validateTypeAnnotations(t, "type parameter bound"));
    if (!nested
        && (declaration.getVisibility() == AccessModifier.PRIVATE
            || declaration.getVisibility() == AccessModifier.PROTECTED)) {
      addViolation("Top-level type '%s' cannot be private or protected", declaration.getName());
    }
    if (declaration instanceof ClassDeclarationDto clazz) {
      if (!nested && clazz.isStatic()) {
        addViolation("Top-level class '%s' cannot be static", clazz.getName());
      }
      validateTypeAnnotations(clazz.getSuperType(), "supertype");
    }
    for (var iface : JavaSignatures.interfaces(declaration)) {
      validateAnnotations(iface.getAnnotations(), "interface '" + iface.getSimpleName() + "'");
      iface.getTypeParameters().forEach(t -> validateTypeAnnotations(t, "interface"));
    }
  }

  private void validateConstantFields(TypeDeclarationDto declaration, List<ClassFieldDto> fields) {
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
                    field.getFieldName(), context));
  }

  private void validateRecordRules(RecordDeclarationDto recordDeclaration) {
    recordDeclaration.getStaticFields().stream()
        .filter(field -> !field.isStatic())
        .forEach(
            field ->
                addViolation(
                    "Record field '%s' in %s must be static", field.getFieldName(), context));
    recordDeclaration.getComponents().stream()
        .filter(component -> component.getLiteralInitializer() != null || component.isStatic())
        .forEach(
            component ->
                addViolation(
                    "Record component '%s' in %s cannot be static or initialized",
                    component.getFieldName(), context));
  }

  private void validateEnumRules(EnumDeclarationDto enumeration, List<ClassFieldDto> fields) {
    Set<String> constants = new HashSet<>();
    for (EnumConstantDto constant : enumeration.getConstants()) {
      validateName(constant.getName(), "enum constant name");
      if (!constants.add(constant.getName())
          || fields.stream().anyMatch(f -> Objects.equals(f.getFieldName(), constant.getName()))) {
        addViolation("Duplicate enum constant '%s' in %s", constant.getName(), context);
      }
    }
    enumeration.getConstructors().stream()
        .filter(
            constructor ->
                constructor.getVisibility() == AccessModifier.PUBLIC
                    || constructor.getVisibility() == AccessModifier.PROTECTED
                    || constructor.getVisibility() == AccessModifier.DEFAULT)
        .forEach(
            constructor ->
                addViolation("Enum constructors cannot be public or protected in %s", context));
  }

  private void validateNestedTypes(
      TypeDeclarationDto declaration, Set<String> enclosingNames, String outerContext) {
    Set<String> names = new HashSet<>();
    Set<String> ancestors = new HashSet<>(enclosingNames);
    ancestors.add(declaration.getName());
    for (TypeDeclarationDto child : declaration.getNestedTypes()) {
      if (!names.add(child.getName())) {
        addViolation("Duplicate nested type name '%s' in %s", child.getName(), context);
      }
      if (ancestors.contains(child.getName())) {
        addViolation(
            "Nested type '%s' collides with an enclosing type name in %s",
            child.getName(), context);
      }
      context = outerContext + "." + child.getName();
      validateDeclaration(child, true, ancestors, typeVariableUpperBounds);
      context = outerContext;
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

  private void validateAnnotationElements(
      List<MethodDto> elements, String ownerName, String elementContext) {
    for (MethodDto element : elements) {
      if (element.hasCode()) {
        addViolation(
            "Annotation element '%s' in %s cannot have a body", element.getMethodName(), context);
      }
      if (element.isStatic()) {
        addViolation(
            "Annotation element '%s' in %s cannot be static", element.getMethodName(), context);
      }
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
      addViolation("Missing %s in %s", kind, context);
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
    if (!SourceVersion.isIdentifier(name) || name.contains(".")) {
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
