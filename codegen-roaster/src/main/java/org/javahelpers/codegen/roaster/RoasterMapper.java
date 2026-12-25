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

package org.javahelpers.codegen.roaster;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.annotation.InterfaceName;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.imports.ImportStatement;
import org.javahelpers.codegen.model.method.CodeTemplateDto;
import org.javahelpers.codegen.model.method.MethodCodePlaceholder;
import org.javahelpers.codegen.model.method.MethodCodeStaticMethodReference;
import org.javahelpers.codegen.model.method.MethodCodeStringPlaceholder;
import org.javahelpers.codegen.model.method.MethodCodeTypePlaceholder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.javahelpers.codegen.roaster.exceptions.RoasterMapperException;
import org.javahelpers.codegen.util.ImportCollector.CollidingSimpleNames;
import org.javahelpers.codegen.util.ImportResolution;
import org.javahelpers.codegen.util.JavaLiterals;

/** Helper functions to create Roaster-compatible source code strings from DTOs. */
public final class RoasterMapper {

  private RoasterMapper() {}

  /**
   * Maps a type model to Java source code, qualifying types whose simple name is ambiguous within
   * the generated class.
   *
   * @param typeName type to map
   * @param collidingSimpleNames simple names used by more than one distinct type in the generated
   *     class; affected types are emitted fully qualified (e.g. {@code java.sql.Date} next to
   *     {@code java.util.Date})
   * @return Java source representation of the type
   */
  public static String mapType(TypeName typeName, CollidingSimpleNames collidingSimpleNames) {
    String mappedType;
    if (typeName instanceof TypeNameWildcard wildcard) {
      mappedType =
          switch (wildcard.getBoundKind()) {
            case UNBOUNDED -> "?";
            case EXTENDS ->
                "? extends " + mapType(wildcard.getBound().orElseThrow(), collidingSimpleNames);
            case SUPER ->
                "? super " + mapType(wildcard.getBound().orElseThrow(), collidingSimpleNames);
          };
    } else if (typeName instanceof TypeNamePrimitive primitive) {
      mappedType = primitive.getFullQualifiedName();
    } else if (typeName instanceof TypeNameArray arrayType) {
      mappedType = mapType(arrayType.getTypeOfArray(), collidingSimpleNames) + "[]";
    } else if (typeName instanceof TypeNameGeneric genericType) {
      mappedType = mapGenericType(genericType, collidingSimpleNames);
    } else if (typeName instanceof TypeNameNested nested) {
      // Keep owner qualification without the package name so owner generics remain intact;
      // only a collision of the innermost simple name requires the full qualified name.
      if (collidingSimpleNames.useFullQualifiedName(nested)) {
        mappedType = nested.getFullQualifiedName();
      } else if (hasGenericOwner(nested.getEnclosingType())) {
        // generic owner arguments cannot come from imports, so owner qualification is kept
        // even when the nested declaration wins its simple-name collision
        mappedType =
            qualifiedOwner(nested.getEnclosingType(), collidingSimpleNames)
                + "."
                + nested.getSimpleName();
      } else {
        mappedType = nested.getSimpleName();
      }
    } else {
      mappedType =
          collidingSimpleNames.contains(typeName.getClassName())
              ? typeName.getFullQualifiedName()
              : typeName.getClassName();
    }

    return prependTypeUseAnnotations(mappedType, typeName.getAnnotations(), collidingSimpleNames);
  }

  /**
   * Maps a type to a boxed Java source representation, qualifying ambiguous simple names.
   *
   * @param typeName type to map
   * @param collidingSimpleNames simple names used by more than one distinct type in the generated
   *     class
   * @return boxed Java source representation of the type
   */
  public static String mapBoxedType(TypeName typeName, CollidingSimpleNames collidingSimpleNames) {
    if (typeName instanceof TypeNamePrimitive primitive) {
      String boxedType =
          switch (primitive.getType()) {
            case BOOLEAN -> Boolean.class.getSimpleName();
            case BYTE -> Byte.class.getSimpleName();
            case CHAR -> Character.class.getSimpleName();
            case DOUBLE -> Double.class.getSimpleName();
            case FLOAT -> Float.class.getSimpleName();
            case INT -> Integer.class.getSimpleName();
            case LONG -> Long.class.getSimpleName();
            case SHORT -> Short.class.getSimpleName();
            case VOID -> Void.class.getSimpleName();
          };
      return prependTypeUseAnnotations(boxedType, typeName.getAnnotations(), collidingSimpleNames);
    }
    return mapType(typeName, collidingSimpleNames);
  }

  private static String mapGenericType(
      TypeNameGeneric genericType, CollidingSimpleNames collidingSimpleNames) {
    // Nested generic types keep owner qualification so generic owner arguments remain visible;
    // only a collision of the innermost simple name requires the full qualified name.
    String baseName;
    if (genericType.isNestedType()) {
      baseName = mapType(genericType.getRawType(), collidingSimpleNames);
    } else if (collidingSimpleNames.contains(genericType.getClassName())) {
      baseName = genericType.getRawType().getFullQualifiedName();
    } else {
      baseName = genericType.getClassName();
    }
    if (genericType.getInnerTypeArguments().isEmpty()) {
      return baseName;
    }
    String innerTypes =
        genericType.getInnerTypeArguments().stream()
            .map(inner -> mapBoxedType(inner, collidingSimpleNames))
            .reduce((a, b) -> a + ", " + b)
            .orElse("");
    return baseName + "<" + innerTypes + ">";
  }

  private static boolean hasGenericOwner(TypeName type) {
    // only a parameterized owner forces owner qualification; raw or non-generic owners
    // carry no arguments that imports could not express
    if (type instanceof TypeNameGeneric generic && !generic.getInnerTypeArguments().isEmpty()) {
      return true;
    }
    return type instanceof TypeNameNested nested && hasGenericOwner(nested.getEnclosingType());
  }

  private static String qualifiedOwner(TypeName type, CollidingSimpleNames collidingSimpleNames) {
    if (type instanceof TypeNameNested) {
      return mapType(type, collidingSimpleNames);
    }
    if (type instanceof TypeNameGeneric generic) {
      String arguments =
          generic.getInnerTypeArguments().stream()
              .map(argument -> qualifiedArgument(argument, collidingSimpleNames))
              .collect(Collectors.joining(", "));
      return qualifiedOwner(generic.getRawType(), collidingSimpleNames)
          + (arguments.isEmpty() ? "" : "<" + arguments + ">");
    }
    if (type.getAnnotations().isEmpty() || type.getPackageName().isEmpty()) {
      return prependTypeUseAnnotations(
          type.getFullQualifiedName(), type.getAnnotations(), collidingSimpleNames);
    }
    return type.getPackageName()
        + "."
        + prependTypeUseAnnotations(
            type.getClassName(), type.getAnnotations(), collidingSimpleNames);
  }

  private static String qualifiedArgument(
      TypeName type, CollidingSimpleNames collidingSimpleNames) {
    if (type instanceof TypeNameWildcard wildcard) {
      return switch (wildcard.getBoundKind()) {
        case UNBOUNDED -> "?";
        case EXTENDS ->
            "? extends "
                + qualifiedArgument(wildcard.getBound().orElseThrow(), collidingSimpleNames);
        case SUPER ->
            "? super " + qualifiedArgument(wildcard.getBound().orElseThrow(), collidingSimpleNames);
      };
    }
    return qualifiedOwner(type, collidingSimpleNames);
  }

  /**
   * Maps an annotation to source code, qualifying ambiguous simple names.
   *
   * @param annotationDto annotation DTO
   * @param collidingSimpleNames simple names used by more than one distinct type in the generated
   *     class
   * @return Java source representation of the annotation
   */
  public static String mapAnnotation(
      AnnotationDto annotationDto, CollidingSimpleNames collidingSimpleNames) {
    try {
      String annotationType = mapType(annotationDto.getAnnotationType(), collidingSimpleNames);
      int memberCount = annotationDto.getMembers().size();
      if (memberCount == 0) {
        return "@%s".formatted(annotationType);
      } else if (memberCount == 1 && annotationDto.getMembers().containsKey("value")) {
        String value =
            mapValueExpression(annotationDto.getMembers().get("value"), collidingSimpleNames);
        return "@%s(%s)".formatted(annotationType, value);
      }
      String members =
          annotationDto.getMembers().entrySet().stream()
              .map(member -> mapAnnotationMember(member, collidingSimpleNames))
              .collect(Collectors.joining(", "));
      return "@%s(%s)".formatted(annotationType, members);
    } catch (Exception e) {
      throw new RoasterMapperException(
          e,
          "Failed to map annotation %s: %s",
          annotationDto.getAnnotationType().getClassName(),
          e.getMessage());
    }
  }

  /**
   * Maps one annotation member value, qualifying a typed member reference when its simple name
   * collides.
   *
   * <h4>Examples:</h4>
   *
   * <ul>
   *   <li>A plain string member {@code text = "\"abc\""} is rendered unchanged, it references no
   *       type.
   *   <li>A class member {@code type = String.class} is rendered unchanged as long as no other type
   *       named {@code String} is used in the generated class.
   *   <li>If {@code java.util.String} were also imported (hypothetically), the member would be
   *       rendered fully qualified as {@code java.lang.String.class} to stay unambiguous.
   *   <li>An enum member {@code mode = RetentionPolicy.RUNTIME} follows the same rule: the enum
   *       type prefix is qualified on collision, the constant name stays as is.
   * </ul>
   *
   * @param member member entry
   * @param collidingSimpleNames colliding simple type names
   * @return Java source representation of the member value
   */
  public static String mapAnnotationMemberValue(
      Map.Entry<String, ValueExpression> member, CollidingSimpleNames collidingSimpleNames) {
    return mapValueExpression(member.getValue(), collidingSimpleNames);
  }

  /**
   * Maps a value expression to its source representation, qualifying the referenced type on
   * simple-name collisions — used for annotation members, field initializers and enum constant
   * constructor arguments alike.
   *
   * @param expression value expression
   * @param collidingSimpleNames colliding simple type names
   * @return Java source representation of the value
   */
  public static String mapValueExpression(
      ValueExpression expression, CollidingSimpleNames collidingSimpleNames) {
    return mapValueExpression(expression, collidingSimpleNames, List.of());
  }

  /**
   * Maps a value expression to its Java source representation, qualifying colliding type names and
   * resolving static method invocations against the effective imports of the compilation unit.
   *
   * @param expression value expression
   * @param collidingSimpleNames colliding simple type names
   * @param unitImports effective imports of the compilation unit
   * @return Java source representation of the value
   */
  public static String mapValueExpression(
      ValueExpression expression,
      CollidingSimpleNames collidingSimpleNames,
      Collection<? extends ImportStatement> unitImports) {
    return mapValueExpression(
        expression, new ImportResolution(new LinkedHashSet<>(unitImports), collidingSimpleNames));
  }

  /**
   * Maps a value expression to its Java source representation, resolving static method invocations
   * through the explicit import rendering resolution of the compilation unit.
   *
   * @param expression value expression
   * @param resolution import binding and rendering resolution
   * @return Java source representation of the value
   */
  public static String mapValueExpression(ValueExpression expression, ImportResolution resolution) {
    return mapValueExpression(expression, resolution, List.of());
  }

  /**
   * Maps a value expression like {@link #mapValueExpression(ValueExpression, ImportResolution)},
   * resolving static methods at a usage site inside the given lexical type path.
   *
   * @param expression value expression
   * @param resolution import binding and rendering resolution
   * @param usageTypePath lexical type path of the usage site, outermost type first
   * @return Java source representation of the value
   */
  public static String mapValueExpression(
      ValueExpression expression, ImportResolution resolution, List<String> usageTypePath) {
    CollidingSimpleNames collidingSimpleNames = resolution.collisions();
    if (expression.getKind() == ValueExpression.Kind.STATIC_METHOD) {
      return mapStaticMethodInvocation(expression, resolution, usageTypePath);
    } else if (expression.getKind() == ValueExpression.Kind.ANNOTATION) {
      // nested annotations render recursively, including their typed members
      return mapAnnotation(expression.getAnnotation(), collidingSimpleNames);
    }
    String value =
        expression.getKind() == ValueExpression.Kind.STRING
            ? JavaLiterals.quote(expression.getValue())
            : expression.getValue();
    TypeName memberType = expression.getReferencedType();
    if (memberType != null && collidingSimpleNames.useFullQualifiedName(memberType)) {
      String simplePrefix = memberType.getClassName() + ".";
      if (value.startsWith(simplePrefix)) {
        value = memberType.getFullQualifiedName() + "." + value.substring(simplePrefix.length());
      }
    }
    return value;
  }

  /**
   * Renders a static method invocation according to the explicit rendering resolution: bare method
   * name, collision-aware {@code Owner.method()} or fully qualified {@code alpha.Owner.method()}.
   */
  private static String mapStaticMethodInvocation(
      ValueExpression expression, ImportResolution resolution, List<String> usageTypePath) {
    TypeName owner = expression.getReferencedType();
    String methodName = expression.getValue();
    return switch (resolution.resolveStaticMethod(owner, methodName, usageTypePath)) {
      case UNQUALIFIED -> methodName + "()";
      case OWNER_QUALIFIED -> mapType(owner, resolution.collisions()) + "." + methodName + "()";
      case FULLY_QUALIFIED -> fullyQualifiedOwner(owner) + "." + methodName + "()";
    };
  }

  /** Returns the raw fully qualified owner type name usable as a static-access qualifier. */
  static String fullyQualifiedOwner(TypeName owner) {
    if (owner instanceof TypeNameGeneric genericType) {
      return fullyQualifiedOwner(genericType.getRawType());
    }
    return owner.getFullQualifiedName();
  }

  /**
   * Maps one annotation member to its {@code key = value} source representation.
   *
   * @param member member entry
   * @param collidingSimpleNames colliding simple type names
   * @return Java source representation of the member assignment
   */
  public static String mapAnnotationMember(
      Map.Entry<String, ValueExpression> member, CollidingSimpleNames collidingSimpleNames) {
    String value = mapAnnotationMemberValue(member, collidingSimpleNames);
    return member.getKey() + " = " + value;
  }

  /**
   * Maps an interface name to Java source code, qualifying ambiguous simple names.
   *
   * @param interfaceName interface model
   * @param collidingSimpleNames simple names used by more than one distinct type in the generated
   *     class
   * @return source representation of the interface type
   */
  public static String mapInterfaceToTypeName(
      InterfaceName interfaceName, CollidingSimpleNames collidingSimpleNames) {
    try {
      String qualifiedName =
          collidingSimpleNames.contains(interfaceName.getSimpleName())
              ? interfaceName.getPackageName() + "." + interfaceName.getSimpleName()
              : interfaceName.getSimpleName();
      if (interfaceName.hasTypeParameters()) {
        String typeParameters =
            interfaceName.getTypeParameters().stream()
                .map(t -> mapType(t, collidingSimpleNames))
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
        qualifiedName = qualifiedName + "<" + typeParameters + ">";
      }
      return prependTypeUseAnnotations(
          qualifiedName, interfaceName.getAnnotations(), collidingSimpleNames);
    } catch (Exception e) {
      throw new RoasterMapperException(
          e, "Failed to map interface %s: %s", interfaceName.toString(), e.getMessage());
    }
  }

  /**
   * Resolves a code template without compilation-unit imports.
   *
   * @param codeDto code template DTO
   * @param collidingSimpleNames simple names used by more than one distinct type
   * @return resolved Java source code
   */
  public static String resolveCodeTemplate(
      CodeTemplateDto codeDto, CollidingSimpleNames collidingSimpleNames) {
    return resolveCodeTemplate(codeDto, collidingSimpleNames, List.of());
  }

  /**
   * Resolves the JavaPoet-style named template used in CodeTemplateDto to plain Java source code,
   * qualifying ambiguous simple names.
   *
   * @param codeDto code template DTO
   * @param collidingSimpleNames simple names used by more than one distinct type in the generated
   *     class
   * @param unitImports imports of the compilation unit
   * @return resolved Java source code
   */
  public static String resolveCodeTemplate(
      CodeTemplateDto codeDto,
      CollidingSimpleNames collidingSimpleNames,
      Collection<? extends ImportStatement> unitImports) {
    return resolveCodeTemplate(
        codeDto, new ImportResolution(new LinkedHashSet<>(unitImports), collidingSimpleNames));
  }

  /**
   * Resolves the JavaPoet-style named template used in CodeTemplateDto to plain Java source code,
   * deciding static-method references through the explicit import rendering resolution.
   *
   * @param codeDto code template DTO
   * @param resolution import binding and rendering resolution
   * @return resolved Java source code
   */
  public static String resolveCodeTemplate(CodeTemplateDto codeDto, ImportResolution resolution) {
    return resolveCodeTemplate(codeDto, resolution, List.of());
  }

  /**
   * Resolves the code template like {@link #resolveCodeTemplate(CodeTemplateDto,
   * ImportResolution)}, deciding static-method references at a usage site inside the given lexical
   * type path.
   *
   * @param codeDto code template DTO
   * @param resolution import binding and rendering resolution
   * @param usageTypePath lexical type path of the usage site, outermost type first
   * @return resolved Java source code
   */
  public static String resolveCodeTemplate(
      CodeTemplateDto codeDto, ImportResolution resolution, List<String> usageTypePath) {
    CollidingSimpleNames collidingSimpleNames = resolution.collisions();
    String code = codeDto.getCodeFormat();
    for (MethodCodePlaceholder<?> placeHolderValue : codeDto.getCodeArguments()) {
      String label = placeHolderValue.getLabel();
      if (placeHolderValue instanceof MethodCodeStringPlaceholder stringPlaceholder) {
        code = code.replace("$" + label + ":N", stringPlaceholder.getValue());
        code = code.replace("$" + label + ":L", stringPlaceholder.getValue());
        code = code.replace("$" + label + ":S", quote(stringPlaceholder.getValue()));
      } else if (placeHolderValue instanceof MethodCodeStaticMethodReference methodReference) {
        TypeName owner = methodReference.getValue();
        String methodName = methodReference.getMethodName();
        String reference =
            switch (resolution.resolveStaticMethod(owner, methodName, usageTypePath)) {
              case UNQUALIFIED -> methodName;
              case OWNER_QUALIFIED -> mapType(owner, collidingSimpleNames) + "." + methodName;
              case FULLY_QUALIFIED -> fullyQualifiedOwner(owner) + "." + methodName;
            };
        code = code.replace("$" + label + ":T", reference);
      } else if (placeHolderValue instanceof MethodCodeTypePlaceholder typePlaceholder) {
        code =
            code.replace(
                "$" + label + ":T", mapType(typePlaceholder.getValue(), collidingSimpleNames));
        code =
            code.replace(
                "$" + label + ":B", mapBoxedType(typePlaceholder.getValue(), collidingSimpleNames));
      } else {
        throw new RoasterMapperException(
            "Unsupported placeholder type: %s", placeHolderValue.getClass().getName());
      }
    }
    return code;
  }

  /**
   * Converts plain text to a Java string literal.
   *
   * @param value text value
   * @return quoted and escaped Java string literal
   */
  public static String quote(String value) {
    String escaped =
        value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t");
    return "\"" + escaped + "\"";
  }

  /**
   * Extracts package name from fully qualified name.
   *
   * @param fqn fully qualified name
   * @return package name or empty string if no package
   */
  public static String packageNameOf(String fqn) {
    int idx = fqn.lastIndexOf('.');
    return idx < 0 ? "" : fqn.substring(0, idx);
  }

  private static String prependTypeUseAnnotations(
      String baseType, List<AnnotationDto> annotations, CollidingSimpleNames collidingSimpleNames) {
    if (CollectionUtils.isEmpty(annotations)) {
      return baseType;
    }
    String prefix =
        annotations.stream()
            .map(a -> mapAnnotation(a, collidingSimpleNames))
            .reduce((a, b) -> a + " " + b)
            .orElse("");
    return prefix + " " + baseType;
  }
}
