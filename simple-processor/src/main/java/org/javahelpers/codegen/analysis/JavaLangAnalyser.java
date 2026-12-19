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

package org.javahelpers.codegen.analysis;

import static javax.lang.model.element.Modifier.PRIVATE;
import static javax.lang.model.element.Modifier.STATIC;
import static javax.lang.model.type.TypeKind.VOID;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.RecordComponentElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.processing.AnnotationProcessingContext;

/** Helperclass for extrating specific information from existing classes. */
public final class JavaLangAnalyser {

  /** Upper bound for {@link #findTopLevelType} walks — guards against cyclic element models. */
  private static final int MAX_ENCLOSING_DEPTH = 100;

  private static final String PARAM_TAG = "@param ";
  private static final String DEPRECATED_TAG = "@deprecated";

  private JavaLangAnalyser() {}

  /**
   * Helper function to filter methods from {@code java.lang.Object}. The comparison is
   * signature-based, so overrides like {@code StringBuilder#toString} count as Object methods too.
   *
   * @param mth ExecutableElement to be validated
   * @param context the processing context, used to resolve {@link java.lang.Object}'s methods
   * @return {@code true}, if it is no method with the signature of a java.lang.Object method
   */
  public static boolean isNoMethodOfObjectClass(
      ExecutableElement mth, AnnotationProcessingContext context) {
    TypeElement objectElement = context.getTypeElement(Object.class.getCanonicalName());
    if (objectElement == null) {
      return true;
    }
    return ElementFilter.methodsIn(objectElement.getEnclosedElements()).stream()
        .noneMatch(
            objectMethod ->
                objectMethod.getSimpleName().equals(mth.getSimpleName())
                    && objectMethod.getParameters().size() == mth.getParameters().size());
  }

  /**
   * Finds all setter-pattern methods of a class (including inherited), excluding methods from
   * {@code java.lang.Object}. A setter is a single-parameter method whose name starts with {@code
   * set} followed by an uppercase letter.
   *
   * @param typeElement the type element to get methods from
   * @param context the processing context
   * @return filtered and sorted list of setter methods
   */
  public static List<ExecutableElement> findSetterMethods(
      TypeElement typeElement, AnnotationProcessingContext context) {
    return ElementFilter.methodsIn(context.getAllMembers(typeElement)).stream()
        .filter(mth -> isNoMethodOfObjectClass(mth, context))
        .filter(JavaLangAnalyser::isSetterForField)
        .sorted(
            (m1, m2) -> {
              // Sort by method name first, then by parameter type for consistent ordering
              int nameCompare =
                  m1.getSimpleName().toString().compareTo(m2.getSimpleName().toString());
              if (nameCompare != 0) {
                return nameCompare;
              }
              // If same method name (overloaded), sort by parameter type
              if (m1.getParameters().size() == 1 && m2.getParameters().size() == 1) {
                String param1 =
                    StringUtils.deleteWhitespace(m1.getParameters().get(0).asType().toString());
                String param2 =
                    StringUtils.deleteWhitespace(m2.getParameters().get(0).asType().toString());
                return param1.compareTo(param2);
              }
              return 0;
            })
        .toList();
  }

  /**
   * Helper function to filter methods with specific annotations.
   *
   * @param <A> the annotation type
   * @param annotationClass is the class of an annotation to be searched on executable
   * @param mth ExecutableElement to be validated
   * @return {@code true}, if it the specified annotation is not set on this method
   */
  public static <A extends Annotation> boolean hasNotAnnotation(
      Class<A> annotationClass, ExecutableElement mth) {
    return mth.getAnnotation(annotationClass) == null;
  }

  /**
   * Helper function to filter methods which throw exceptions.
   *
   * @param mth ExecutableElement to be validated
   * @return {@code true}, if there is no throws clause
   */
  public static boolean hasNoThrowablesDeclared(ExecutableElement mth) {
    return mth.getThrownTypes().isEmpty();
  }

  /**
   * Helper function to filter all methods with a return value.
   *
   * @param mth ExecutableElement to be validated
   * @return {@code true}, if there is no return value
   */
  public static boolean hasNoReturnValue(ExecutableElement mth) {
    return mth.getReturnType().getKind() == VOID;
  }

  /**
   * Helper to check if the method is private.
   *
   * @param mth ExecutableElement to be validated
   * @return {@code true}, if method is not private
   */
  public static boolean isNotPrivate(ExecutableElement mth) {
    return !mth.getModifiers().contains(PRIVATE);
  }

  /**
   * Helper to check if the method is static.
   *
   * @param mth ExecutableElement to be validated
   * @return {@code true}, if method is not static
   */
  public static boolean isNotStatic(ExecutableElement mth) {
    return !mth.getModifiers().contains(STATIC);
  }

  /**
   * Checks whether the given {@link ExecutableElement} declares generic type parameters.
   *
   * @param executableElement the executable element to inspect
   * @return {@code true} if the executable declares one or more type parameters; {@code false}
   *     otherwise
   */
  public static boolean hasGenericTypes(ExecutableElement executableElement) {
    if (executableElement == null) {
      return false;
    }
    return CollectionUtils.isNotEmpty(executableElement.getTypeParameters());
  }

  /**
   * Helper to check if the method is a setter for a field.
   *
   * @param mth ExecutableElement to be validated
   * @return {@code true}, if the signature matches setters
   */
  public static boolean isSetterForField(ExecutableElement mth) {
    String name = mth.getSimpleName().toString();
    return name.startsWith("set")
        && StringUtils.length(name) > 3
        && StringUtils.isAllUpperCase(StringUtils.substring(name, 3, 4))
        && mth.getParameters().size() == 1;
  }

  /**
   * Checks whether the type has an empty (no-arg) constructor accessible from the package generated
   * code is written to.
   *
   * @param typeElement the type element to check
   * @param context processing context
   * @return {@code true}, if the element has an accessible empty constructor
   */
  public static boolean hasEmptyConstructor(TypeElement typeElement, TypeMappingContext context) {
    return ElementFilter.constructorsIn(context.getAllMembers(typeElement)).stream()
        .filter(context::isAccessibleFromGeneratedPackage)
        .anyMatch(JavaLangAnalyser::hasNoParameters);
  }

  /**
   * Helper to search for a specific annotation on an element of a method.
   *
   * @param methodElement Element to be checked
   * @param annotationClass Annotation to be checked
   * @return {@code java.util.Optional<javax.lang.model.element.AnnotationMirror>}, if the element
   *     is annotated by annotationClass
   */
  public static Optional<AnnotationMirror> findAnnotation(
      Element methodElement, Class<? extends Annotation> annotationClass) {
    if (methodElement == null) {
      return Optional.empty();
    }

    for (AnnotationMirror annotationMirror : methodElement.getAnnotationMirrors()) {
      if (annotationMirror
          .getAnnotationType()
          .toString()
          .equals(annotationClass.getCanonicalName())) {
        return Optional.of(annotationMirror);
      }
    }

    return Optional.empty();
  }

  /**
   * Finds all instances of a repeatable annotation on an element: direct mirrors plus the entries
   * wrapped in its container annotation, in declaration order.
   *
   * @param element Element to be checked
   * @param annotationClass the repeatable annotation to be checked
   * @param containerClass the container annotation wrapping repeats of {@code annotationClass}
   * @param context the processing context providing element utilities
   * @return the list of {@code javax.lang.model.element.AnnotationMirror} instances of
   *     annotationClass found on the element
   */
  public static List<AnnotationMirror> findAnnotationInstances(
      Element element,
      Class<? extends Annotation> annotationClass,
      Class<? extends Annotation> containerClass,
      AnnotationProcessingContext context) {
    if (element == null) {
      return List.of();
    }
    List<AnnotationMirror> instances = new ArrayList<>();
    for (AnnotationMirror annotationMirror : element.getAnnotationMirrors()) {
      String annotationName = annotationMirror.getAnnotationType().toString();
      if (annotationName.equals(annotationClass.getCanonicalName())) {
        instances.add(annotationMirror);
      } else if (annotationName.equals(containerClass.getCanonicalName())) {
        instances.addAll(unwrapContainerInstances(annotationMirror, context));
      }
    }
    return instances;
  }

  /**
   * Unwraps the annotation instances repeated inside a container annotation's {@code value}
   * attribute.
   *
   * @param containerMirror the container annotation to unwrap
   * @param context the processing context providing element utilities
   * @return the annotation mirrors wrapped by the container
   */
  private static List<AnnotationMirror> unwrapContainerInstances(
      AnnotationMirror containerMirror, AnnotationProcessingContext context) {
    Optional<AnnotationValue> containerValue =
        findAnnotationAttribute(containerMirror, "value", context);
    if (containerValue.isEmpty() || !(containerValue.get().getValue() instanceof List<?> entries)) {
      return List.of();
    }
    return entries.stream()
        .filter(AnnotationValue.class::isInstance)
        .map(AnnotationValue.class::cast)
        .map(AnnotationValue::getValue)
        .filter(AnnotationMirror.class::isInstance)
        .map(AnnotationMirror.class::cast)
        .toList();
  }

  /**
   * Reads the value of one attribute of an annotation mirror, including default values.
   *
   * @param annotationMirror the annotation to read
   * @param attributeName the simple name of the attribute (e.g. {@code "value"})
   * @param context the processing context providing element utilities
   * @return the attribute's value, or empty if the annotation has no such attribute
   */
  public static Optional<AnnotationValue> findAnnotationAttribute(
      AnnotationMirror annotationMirror,
      String attributeName,
      AnnotationProcessingContext context) {
    for (Map.Entry<ExecutableElement, AnnotationValue> entry :
        context.getElementValuesWithDefaults(annotationMirror).entrySet()) {
      if (entry.getKey().getSimpleName().contentEquals(attributeName)) {
        return Optional.of(entry.getValue());
      }
    }
    return Optional.empty();
  }

  /**
   * Reads an array-typed attribute of an annotation mirror as the raw item list.
   *
   * <p>For an array-valued attribute javac always delivers a list, even for a single entry.
   *
   * @param annotationMirror the annotation to read
   * @param attributeName the simple name of the attribute (e.g. {@code "value"})
   * @param context the processing context providing element utilities
   * @return the attribute's raw items, or an empty list when absent or not array-valued
   */
  public static List<Object> findAnnotationAttributeArray(
      AnnotationMirror annotationMirror,
      String attributeName,
      AnnotationProcessingContext context) {
    Object value =
        findAnnotationAttribute(annotationMirror, attributeName, context)
            .map(AnnotationValue::getValue)
            .orElse(null);
    return value instanceof List<?> list ? new ArrayList<>(list) : List.of();
  }

  /**
   * Resolves one class-valued item of an annotation attribute to its type element.
   *
   * @param item a raw attribute item, typically an {@link AnnotationValue} wrapping a {@link
   *     TypeMirror}
   * @param context the processing context providing type utilities
   * @return the resolved type element, or empty when the item does not hold a type
   */
  public static Optional<TypeElement> resolveTypeElement(
      Object item, AnnotationProcessingContext context) {
    Object typeValue = item instanceof AnnotationValue value ? value.getValue() : null;
    Element resolved =
        typeValue instanceof TypeMirror typeMirror ? context.asElement(typeMirror) : null;
    return resolved instanceof TypeElement targetType ? Optional.of(targetType) : Optional.empty();
  }

  /**
   * Single-parameter variant of {@link #findMethodsStatic(TypeElement, List, TypeName,
   * AnnotationProcessingContext)}.
   */
  public static List<ExecutableElement> findMethodsStatic(
      TypeElement type,
      TypeName expectedParameterType,
      TypeName expectedReturnType,
      AnnotationProcessingContext context) {
    return findMethodsStatic(type, List.of(expectedParameterType), expectedReturnType, context);
  }

  /**
   * Finds accessible static methods on the given type taking the expected parameter types and
   * returning the expected return type.
   *
   * @param type the type element to inspect
   * @param expectedParameterTypes the required parameter types
   * @param expectedReturnType the required return type, or {@code null} for void-returning methods
   * @param context the processing context, used to access all members
   * @return the matching methods, in declaration order
   */
  public static List<ExecutableElement> findMethodsStatic(
      TypeElement type,
      List<TypeName> expectedParameterTypes,
      TypeName expectedReturnType,
      AnnotationProcessingContext context) {
    return findMethods(type, expectedParameterTypes, expectedReturnType, context).stream()
        .filter(Predicate.not(JavaLangAnalyser::isNotStatic))
        .toList();
  }

  /**
   * Finds accessible static methods on the given type taking the expected parameter types,
   * regardless of their return type.
   *
   * @param type the type element to inspect
   * @param expectedParameterTypes the required parameter types
   * @param context the processing context, used to access all members
   * @return the matching methods, in declaration order
   */
  public static List<ExecutableElement> findMethodsStatic(
      TypeElement type,
      List<TypeName> expectedParameterTypes,
      AnnotationProcessingContext context) {
    return findMethods(type, expectedParameterTypes, mirror -> true, context).stream()
        .filter(Predicate.not(JavaLangAnalyser::isNotStatic))
        .toList();
  }

  /**
   * Finds accessible methods on the given type taking the expected parameter types and returning
   * the expected return type, whether they are static or instance methods.
   *
   * @param type the type element to inspect
   * @param expectedParameterTypes the required parameter types
   * @param expectedReturnType the required return type, or {@code null} for void-returning methods
   * @param context the processing context, used to access all members
   * @return the matching methods, in declaration order
   */
  public static List<ExecutableElement> findMethods(
      TypeElement type,
      List<TypeName> expectedParameterTypes,
      TypeName expectedReturnType,
      AnnotationProcessingContext context) {
    Predicate<TypeMirror> returnTypeMatcher =
        expectedReturnType == null
            ? mirror -> mirror.getKind() == VOID
            : mirror -> hasType(mirror, expectedReturnType);
    return findMethods(type, expectedParameterTypes, returnTypeMatcher, context);
  }

  private static List<ExecutableElement> findMethods(
      TypeElement type,
      List<TypeName> expectedParameterTypes,
      Predicate<TypeMirror> returnTypeMatcher,
      AnnotationProcessingContext context) {
    if (type == null) {
      return List.of();
    }
    return ElementFilter.methodsIn(context.getAllMembers(type)).stream()
        .filter(context::isAccessibleFromGeneratedPackage)
        .filter(method -> returnTypeMatcher.test(method.getReturnType()))
        .filter(method -> hasParameters(method, expectedParameterTypes))
        .toList();
  }

  private static boolean hasNoParameters(ExecutableElement method) {
    return method.getParameters().isEmpty();
  }

  /**
   * Finds a parameterless method with the given name directly declared on the type that carries all
   * {@code requiredModifiers}.
   *
   * @param type the type element to inspect
   * @param name the simple method name
   * @param requiredModifiers modifiers the method must declare (e.g. {@code PUBLIC}, {@code
   *     STATIC})
   * @return the matching method, or empty if none is declared
   */
  public static Optional<ExecutableElement> findMethodWithoutParameters(
      TypeElement type, String name, Modifier... requiredModifiers) {
    for (Element member : type.getEnclosedElements()) {
      if (member.getKind() == ElementKind.METHOD
          && member instanceof ExecutableElement method
          && method.getSimpleName().contentEquals(name)
          && method.getParameters().isEmpty()
          && method.getModifiers().containsAll(List.of(requiredModifiers))) {
        return Optional.of(method);
      }
    }
    return Optional.empty();
  }

  private static boolean hasParameters(
      ExecutableElement method, List<TypeName> expectedParameterTypes) {
    List<? extends VariableElement> parameters = method.getParameters();
    if (parameters.size() != expectedParameterTypes.size()) {
      return false;
    }
    for (int i = 0; i < parameters.size(); i++) {
      if (!hasType(parameters.get(i).asType(), expectedParameterTypes.get(i))) {
        return false;
      }
    }
    return true;
  }

  private static boolean hasType(TypeMirror typeMirror, TypeName expectedType) {
    return typeMirror.toString().equals(expectedType.getFullQualifiedName());
  }

  /**
   * A readable property of a type: the name used to match field functions ({@code name} or {@code
   * setName}), how the property is read from a value, and the type it carries.
   *
   * @param name the property name
   * @param accessor how the property is read (e.g. {@code name()}, {@code getName()} or {@code
   *     name})
   * @param typeMirror the property's type
   */
  public record ReadableProperty(String name, String accessor, TypeMirror typeMirror) {}

  /**
   * Collects the readable properties of a type in declaration order: record components, accessible
   * parameterless non-static methods returning a value (getters {@code getX()}/{@code isX()} or
   * record-style accessors {@code x()}) and accessible non-static fields. Method-derived property
   * names strip the {@code get}/{@code is} prefix; the first source found wins when several spell
   * out the same property.
   *
   * @param typeElement the type to inspect
   * @param context the processing context, used to access all members
   * @return the readable properties in declaration order
   */
  public static List<ReadableProperty> findReadableProperties(
      TypeElement typeElement, AnnotationProcessingContext context) {
    if (typeElement == null) {
      return List.of();
    }
    Map<String, ReadableProperty> properties = new LinkedHashMap<>();
    for (RecordComponentElement component :
        Optional.ofNullable(typeElement.getRecordComponents()).orElse(List.of())) {
      String name = component.getSimpleName().toString();
      properties.put(name, new ReadableProperty(name, name + "()", component.asType()));
    }
    for (ExecutableElement method : ElementFilter.methodsIn(context.getAllMembers(typeElement))) {
      if (isNotStatic(method)
          && hasNoParameters(method)
          && method.getReturnType().getKind() != VOID
          && isNoMethodOfObjectClass(method, context)
          && context.isAccessibleFromGeneratedPackage(method)) {
        String name = propertyNameOf(method);
        properties.putIfAbsent(
            name,
            new ReadableProperty(name, method.getSimpleName() + "()", method.getReturnType()));
      }
    }
    for (VariableElement field : ElementFilter.fieldsIn(context.getAllMembers(typeElement))) {
      if (!field.getModifiers().contains(STATIC)
          && context.isAccessibleFromGeneratedPackage(field)) {
        String name = field.getSimpleName().toString();
        properties.putIfAbsent(name, new ReadableProperty(name, name, field.asType()));
      }
    }
    return List.copyOf(properties.values());
  }

  /**
   * Finds accessible non-static single-parameter methods of a type, excluding methods from {@link
   * Object}. These are the candidate mutator methods a naming convention may use to populate a
   * generated type property by property.
   *
   * @param type the type to inspect
   * @param context the processing context, used to access all members
   * @return the mutator methods in declaration order
   */
  public static List<ExecutableElement> findSingleParameterMethods(
      TypeElement type, AnnotationProcessingContext context) {
    return ElementFilter.methodsIn(context.getAllMembers(type)).stream()
        .filter(JavaLangAnalyser::isNotStatic)
        .filter(method -> isNoMethodOfObjectClass(method, context))
        .filter(context::isAccessibleFromGeneratedPackage)
        .filter(m -> m.getParameters().size() == 1)
        .toList();
  }

  /**
   * Derives the property name of an accessor method: {@code getX()}/{@code isX()} map to {@code x},
   * any other name is used unchanged.
   *
   * @param method the accessor method to derive the property name from
   * @return the property name
   */
  private static String propertyNameOf(ExecutableElement method) {
    String name = method.getSimpleName().toString();
    if (name.startsWith("get") && name.length() > 3 && Character.isUpperCase(name.charAt(3))) {
      return StringUtils.uncapitalize(name.substring(3));
    }
    if (name.startsWith("is") && name.length() > 2 && Character.isUpperCase(name.charAt(2))) {
      return StringUtils.uncapitalize(name.substring(2));
    }
    return name;
  }

  /**
   * Checks whether the given type has a constructor accepting the expected type. Useful for
   * determining if a generated type can be instantiated from an existing value.
   *
   * @param type the candidate type element to check
   * @param expectedType the type the constructor must accept
   * @param context the processing context, used to access all members
   * @return {@code true} if the type declares or inherits a matching constructor
   */
  public static boolean hasConstructorAccepting(
      TypeElement type, TypeName expectedType, AnnotationProcessingContext context) {
    if (type == null) {
      return false;
    }
    return ElementFilter.constructorsIn(context.getAllMembers(type)).stream()
        .filter(context::isAccessibleFromGeneratedPackage)
        .anyMatch(constructor -> hasParameters(constructor, List.of(expectedType)));
  }

  /**
   * Determines whether a given type element is a functional interface.
   *
   * <p>Prefers the explicit @FunctionalInterface annotation. Otherwise, returns true only if the
   * element is an interface and declares exactly one abstract instance method (ignoring static and
   * default methods). Inherited abstract methods are ignored for simplicity.
   *
   * @param typeElement the type element to check
   * @return {@code true} if the type is a functional interface, {@code false} otherwise
   */
  public static boolean isFunctionalInterface(TypeElement typeElement) {
    if (typeElement == null) {
      return false;
    }

    // Prefer explicit annotation
    if (JavaLangAnalyser.findAnnotation(typeElement, FunctionalInterface.class).isPresent()) {
      return true;
    }
    // Only interfaces can be functional interfaces
    if (typeElement.getKind() != ElementKind.INTERFACE) {
      return false;
    }
    // Heuristic: exactly one abstract method declared (ignores inherited ones for simplicity)
    long abstractDeclared =
        ElementFilter.methodsIn(typeElement.getEnclosedElements()).stream()
            .filter(m -> !m.getModifiers().contains(javax.lang.model.element.Modifier.STATIC))
            .filter(m -> !m.getModifiers().contains(javax.lang.model.element.Modifier.DEFAULT))
            .count();
    return abstractDeclared == 1;
  }

  /**
   * Extracts the Javadoc text following the @param tag for the given parameter name. Continuation
   * lines are supported until the next Javadoc tag (starting with '@') or an empty line.
   *
   * @param javaDoc the full raw Javadoc as returned by Elements.getDocComment(...)
   * @param parameter the parameter to look for
   * @return the extracted text or null if not found or empty
   */
  public static String extractParamJavaDoc(String javaDoc, VariableElement parameter) {
    if (javaDoc == null || parameter == null) {
      return null;
    }
    String parameterName = parameter.getSimpleName().toString();
    String[] lines = javaDoc.split("\r?\n");

    // Find the @param line for our parameter
    int indexOfParamTag = findParamTagLine(lines, parameterName);
    if (indexOfParamTag < 0) {
      return null;
    }

    // Extract text from the @param line and continuation lines
    return extractParamText(lines, indexOfParamTag);
  }

  /**
   * Extracts the text following the {@code @deprecated} Javadoc tag. Continuation lines are
   * supported until the next Javadoc tag (starting with '@') or an empty line.
   *
   * <p>This is used to propagate the migration hint from a deprecated source member to generated
   * code members.
   *
   * @param javaDoc the full raw Javadoc as returned by {@code Elements.getDocComment(...)} , or
   *     {@code null}
   * @return the extracted text or {@code null} if no {@code @deprecated} tag is present or the text
   *     is empty
   */
  public static String extractDeprecatedJavaDoc(String javaDoc) {
    if (javaDoc == null) {
      return null;
    }
    String[] lines = javaDoc.split("\r?\n");

    int indexOfDeprecatedTag = findTagLine(lines, DEPRECATED_TAG);
    if (indexOfDeprecatedTag < 0) {
      return null;
    }

    return extractTagText(lines, indexOfDeprecatedTag, DEPRECATED_TAG, false);
  }

  /**
   * Finds the line index containing @param tag for the given parameter name.
   *
   * @param lines the javadoc lines
   * @param parameterName the parameter to search for
   * @return the line index, or -1 if not found
   */
  private static int findParamTagLine(String[] lines, String parameterName) {
    for (int i = 0; i < lines.length; i++) {
      String cleanedLine = cleanJavadocLine(lines[i]);
      if (cleanedLine.startsWith(PARAM_TAG)) {
        String rest = cleanedLine.substring(PARAM_TAG.length()).trim();
        int spaceIndex = rest.indexOf(' ');
        String name = spaceIndex >= 0 ? rest.substring(0, spaceIndex) : rest;
        if (Strings.CI.equals(parameterName, name)) {
          return i;
        }
      }
    }
    return -1;
  }

  /**
   * Finds the line index containing the given Javadoc tag (without a name argument, e.g. {@code
   * @deprecated}).
   *
   * @param lines the javadoc lines
   * @param tag the tag including the leading '@' (e.g. {@code "@deprecated"})
   * @return the line index, or -1 if not found
   */
  private static int findTagLine(String[] lines, String tag) {
    for (int i = 0; i < lines.length; i++) {
      String cleanedLine = cleanJavadocLine(lines[i]);
      if (cleanedLine.startsWith(tag)) {
        return i;
      }
    }
    return -1;
  }

  /**
   * Removes leading asterisk and whitespace from a Javadoc line.
   *
   * @param rawLine the raw line from Javadoc
   * @return the cleaned line
   */
  private static String cleanJavadocLine(String rawLine) {
    String line = rawLine.trim();
    if (line.startsWith("*")) {
      return line.substring(1).trim();
    }
    return line;
  }

  /**
   * Extracts the documentation text following a Javadoc tag. Continuation lines are appended until
   * the next tag (starting with '@') or an empty line.
   *
   * <p>When {@code skipName} is {@code true}, the first word after the tag is treated as a name
   * argument (e.g. the parameter name in {@code @param name the description}) and skipped. When
   * {@code false}, the full text after the tag is returned (e.g. for {@code @deprecated use {@link
   * #x()} instead}).
   *
   * @param lines the javadoc lines
   * @param startIndex the index of the tag line
   * @param tag the tag including the leading '@' (e.g. {@code "@param"}, {@code "@deprecated"})
   * @param skipName whether to skip the first word after the tag (name argument)
   * @return the extracted text or {@code null} if empty
   */
  private static String extractTagText(
      String[] lines, int startIndex, String tag, boolean skipName) {
    String firstLine = cleanJavadocLine(lines[startIndex]);
    String rest = firstLine.substring(tag.length()).trim();
    String initialText = skipName ? StringUtils.substringAfter(rest, " ").trim() : rest;

    StringBuilder sb = new StringBuilder();
    if (!initialText.isEmpty()) {
      sb.append(initialText);
    }

    // Append continuation lines until next tag or empty line
    for (int i = startIndex + 1; i < lines.length; i++) {
      String cleanedLine = cleanJavadocLine(lines[i]);
      if (cleanedLine.isEmpty() || cleanedLine.startsWith("@")) {
        break;
      }
      if (!sb.isEmpty()) {
        sb.append(' ');
      }
      sb.append(cleanedLine);
    }

    String result = sb.toString().trim();
    return result.isEmpty() ? null : result;
  }

  /**
   * Extracts the parameter documentation text starting from the @param line. Delegates to {@link
   * #extractTagText(String[], int, String, boolean)} with {@code skipName=true} to skip the
   * parameter name.
   *
   * @param lines the javadoc lines
   * @param startIndex the index of the @param line
   * @return the extracted documentation text or null if empty
   */
  private static String extractParamText(String[] lines, int startIndex) {
    return extractTagText(lines, startIndex, PARAM_TAG, true);
  }

  /**
   * Finds the getter method for a given field on the specified DTO type.
   *
   * <p>Prefers boolean-style "isX" over "getX" when both are present. The getter must have no
   * parameters and its return type must match the provided field type mirror.
   *
   * @param dtoType the enclosing DTO type element
   * @param fieldName the field name (uncapitalized)
   * @param fieldTypeMirror the expected return type of the getter
   * @param context processing context
   * @return Optional containing the getter ExecutableElement if found
   */
  public static Optional<ExecutableElement> findGetterForField(
      TypeElement dtoType,
      String fieldName,
      TypeMirror fieldTypeMirror,
      AnnotationProcessingContext context) {
    return findGettersForField(dtoType, fieldName, fieldTypeMirror, context).stream().findFirst();
  }

  /**
   * Finds accessible, parameterless getters whose names and return types match a property.
   *
   * @param dtoType the enclosing type
   * @param fieldName the property name
   * @param fieldTypeMirror the expected return type
   * @param context processing context
   * @return matching getters in deterministic preference order: boolean-style {@code isX}, standard
   *     {@code getX}, then accessor-style (record) {@code x}
   */
  public static List<ExecutableElement> findGettersForField(
      TypeElement dtoType,
      String fieldName,
      TypeMirror fieldTypeMirror,
      AnnotationProcessingContext context) {
    if (dtoType == null || fieldName == null || fieldTypeMirror == null) {
      return List.of();
    }
    List<ExecutableElement> methods = ElementFilter.methodsIn(context.getAllMembers(dtoType));

    // Check for accessor methods:
    // Record-style (fieldName), boolean-style (isXxx), or standard (getXxx)
    return methods.stream()
        .filter(
            candidate -> {
              String name = candidate.getSimpleName().toString();
              return Strings.CI.equalsAny(name, fieldName, "is" + fieldName, "get" + fieldName)
                  && candidate.getParameters().isEmpty()
                  && context.isSameType(candidate.getReturnType(), fieldTypeMirror)
                  && context.isAccessibleFromGeneratedPackage(candidate);
            })
        .sorted(
            Comparator.comparingInt((ExecutableElement m) -> getterPreference(m, fieldName))
                .thenComparing(m -> m.getSimpleName().toString()))
        .toList();
  }

  /**
   * Ranks a getter candidate for deterministic ordering: {@code isX} before {@code getX} before
   * accessor-style {@code x}.
   */
  private static int getterPreference(ExecutableElement method, String fieldName) {
    String name = method.getSimpleName().toString();
    if (Strings.CI.equals(name, "is" + fieldName)) {
      return 0;
    }
    if (Strings.CI.equals(name, "get" + fieldName)) {
      return 1;
    }
    return 2;
  }

  /**
   * Finds a field element by name in the given class element.
   *
   * @param classElement the class to search in
   * @param fieldName the simple field name to look for
   * @return an {@link Optional} containing the field element, or empty if not found
   */
  public static Optional<VariableElement> findFieldElement(
      TypeElement classElement, String fieldName) {
    if (classElement == null || fieldName == null) {
      return Optional.empty();
    }
    return ElementFilter.fieldsIn(classElement.getEnclosedElements()).stream()
        .filter(e -> e.getSimpleName().contentEquals(fieldName))
        .findFirst();
  }

  /**
   * Finds a record component by name in the given type element.
   *
   * @param typeElement the type element to search in
   * @param componentName the simple component name to look for
   * @return an {@link Optional} containing the record component element, or empty if not found or
   *     the type is not a record
   */
  public static Optional<javax.lang.model.element.RecordComponentElement> findRecordComponent(
      TypeElement typeElement, String componentName) {
    if (typeElement == null || componentName == null) {
      return Optional.empty();
    }
    return typeElement.getRecordComponents().stream()
        .filter(rc -> rc.getSimpleName().contentEquals(componentName))
        .map(rc -> (javax.lang.model.element.RecordComponentElement) rc)
        .findFirst();
  }

  /**
   * Finds the setter method for a given field name on the specified DTO type.
   *
   * <p>The setter must follow JavaBean conventions ({@code setXxx} with exactly one parameter) and
   * have a {@code void} return type.
   *
   * @param dtoType the enclosing DTO type element
   * @param fieldName the field name (uncapitalized)
   * @param context processing context
   * @return Optional containing the setter ExecutableElement if found
   */
  public static Optional<ExecutableElement> findSetterForField(
      TypeElement dtoType, String fieldName, AnnotationProcessingContext context) {
    if (dtoType == null || fieldName == null) {
      return Optional.empty();
    }
    String setterName = "set" + StringUtils.capitalize(fieldName);
    List<ExecutableElement> methods = ElementFilter.methodsIn(context.getAllMembers(dtoType));
    for (ExecutableElement candidate : methods) {
      if (candidate.getSimpleName().contentEquals(setterName)
          && candidate.getParameters().size() == 1
          && candidate.getReturnType().getKind() == VOID
          && context.isAccessibleFromGeneratedPackage(candidate)) {
        return Optional.of(candidate);
      }
    }
    return Optional.empty();
  }

  /**
   * Finds all constructors of a type that are accessible from the generated package (e.g. private
   * constructors are excluded). No selection heuristic is applied — choosing which constructor to
   * use is the caller's concern.
   *
   * @param annotatedType the type element to search for constructors
   * @param context the processing context providing access to elements and types utilities
   * @return list of accessible constructors, possibly empty
   */
  public static List<ExecutableElement> findAccessibleConstructors(
      TypeElement annotatedType, AnnotationProcessingContext context) {
    return ElementFilter.constructorsIn(context.getAllMembers(annotatedType)).stream()
        .filter(context::isAccessibleFromGeneratedPackage)
        .toList();
  }

  /**
   * Finds all constructors annotated with the given marker annotation, regardless of their
   * accessibility. Callers that generate code invoking a constructor must check accessibility
   * separately — e.g. via {@code context.isAccessibleFromGeneratedPackage(ctor)} — and report the
   * explicit selection when it is not usable.
   *
   * @param annotatedType the type element to search for constructors
   * @param constructorAnnotation the marker annotation to look for
   * @param context the processing context providing access to elements and types utilities
   * @return list of annotated constructors, possibly empty
   */
  public static List<ExecutableElement> findConstructorsAnnotatedWith(
      TypeElement annotatedType,
      Class<? extends Annotation> constructorAnnotation,
      AnnotationProcessingContext context) {
    return ElementFilter.constructorsIn(context.getAllMembers(annotatedType)).stream()
        .filter(ctor -> ctor.getAnnotation(constructorAnnotation) != null)
        .toList();
  }

  /**
   * Resolves the outermost type enclosing the given element — the top-level class declared in its
   * own source file. For nested classes the enclosing chain is walked up to the file-level
   * container; an element not enclosed by a type is returned itself.
   *
   * <p>The walk is bounded by {@value #MAX_ENCLOSING_DEPTH} steps so a malformed, cyclic element
   * model cannot loop forever.
   *
   * @param element the element to resolve
   * @return the outermost enclosing type
   * @throws IllegalStateException when the enclosing chain exceeds {@value #MAX_ENCLOSING_DEPTH}
   *     elements — a sign of a cyclic element model
   */
  public static Element findTopLevelType(Element element) {
    Element topLevel = element;
    for (int depth = 0; depth < MAX_ENCLOSING_DEPTH; depth++) {
      if (topLevel.getEnclosingElement() instanceof TypeElement parent) {
        topLevel = parent;
      } else {
        return topLevel;
      }
    }
    throw new IllegalStateException(
        "Enclosing-element chain of '%s' exceeds %d levels — possible cycle in the element model"
            .formatted(element.getSimpleName(), MAX_ENCLOSING_DEPTH));
  }

  /**
   * Derives the property name from a setter or getter accessor name by stripping the prefix and
   * uncapitalizing.
   *
   * @param accessor the accessor method element
   * @return the property name
   */
  public static String propertyNameFromAccessor(ExecutableElement accessor) {
    String name = accessor.getSimpleName().toString();
    if ((name.startsWith("set") || name.startsWith("get"))
        && name.length() > 3
        && Character.isUpperCase(name.charAt(3))) {
      name =
          org.apache.commons.lang3.Strings.CS.removeStart(
              name, name.startsWith("set") ? "set" : "get");
    }
    return org.apache.commons.lang3.StringUtils.uncapitalize(name);
  }
}
