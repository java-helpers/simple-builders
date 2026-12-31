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
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.model.annotation.AnnotationDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameList;
import org.javahelpers.codegen.model.type.TypeNameMap;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameSet;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.javahelpers.codegen.model.type.TypeNameWildcard;

/**
 * Parses a {@link TypeName} from its Java source representation, e.g. {@code
 * TypeNameParser.parse("java.util.List<other.Outer<String>.Inner<Integer>>")}. Covers the full type
 * model: parameterized types with nesting, owner-generic inner classes, arrays, wildcards, type
 * variables, primitives and type-use annotations.
 *
 * <h4>Conventions and limitations:</h4>
 *
 * <ul>
 *   <li>Package segments are lowercase-leading, class segments uppercase-leading (standard Java
 *       naming convention) — this is how nested classes are distinguished from packages.
 *   <li>A single uppercase letter without package (e.g. {@code T}) is parsed as a type variable.
 *   <li>Bare names of usual types (e.g. {@code String}, {@code List}, {@code Optional}) are
 *       resolved against {@code java.lang} and {@code java.util} — other single-segment names
 *       become classes without package.
 *   <li>Type-use annotations are supported without member values only ({@code @Nullable String}).
 *   <li>Types assignable to {@code java.util.List}, {@code java.util.Set} or {@code java.util.Map}
 *       — interfaces and implementations like {@code LinkedList} — are recognized via reflection
 *       and produce the collection-specific subclasses ({@code TypeNameList}, {@code TypeNameSet},
 *       {@code TypeNameMap}); types not loadable at parse time stay plain {@link TypeNameGeneric}.
 * </ul>
 */
public final class TypeNameParser {

  /** Usual types resolvable without package: bare name to fully qualified name. */
  private static final Map<String, String> WELL_KNOWN_TYPES = buildWellKnownTypes();

  private TypeNameParser() {}

  private String source;
  private int pos;

  /**
   * Parses the given Java source type representation into the type model.
   *
   * @param sourceRepresentation type in Java source syntax
   * @return parsed type model
   * @throws IllegalArgumentException if the source cannot be parsed as a Java type
   */
  /**
   * Depth cap for nested type arguments and wildcard bounds, guarding against hostile deep input
   * (issue #590).
   */
  private static final int MAX_PARSE_DEPTH = 100;

  private int depth;

  public static TypeName parse(String sourceRepresentation) {
    TypeNameParser parser = new TypeNameParser();
    parser.source = sourceRepresentation;
    TypeName result = parser.parseType();
    parser.skipWhitespace();
    if (parser.pos != parser.source.length()) {
      throw parser.error("unexpected trailing characters");
    }
    return result;
  }

  // ---- type structure ----

  private TypeName parseType() {
    if (++depth > MAX_PARSE_DEPTH) {
      throw error("type nesting exceeds the depth cap of " + MAX_PARSE_DEPTH);
    }
    skipWhitespace();
    List<AnnotationDto> annotations = parseAnnotations();
    try {
      TypeName result = peek('?') ? parseWildcard() : parseNamedType();
      result = parseArraySuffixes(result);
      annotations.forEach(result.getAnnotations()::add);
      return result;
    } finally {
      depth--;
    }
  }

  private TypeName parseWildcard() {
    expect('?');
    skipWhitespace();
    if (matchKeyword("extends")) {
      return TypeNameWildcard.extendsBound(parseType());
    }
    if (matchKeyword("super")) {
      return TypeNameWildcard.superBound(parseType());
    }
    return new TypeNameWildcard();
  }

  private TypeName parseArraySuffixes(TypeName base) {
    skipWhitespace();
    while (peek('[')) {
      pos++;
      skipWhitespace();
      expect(']');
      base = new TypeNameArray(base);
      skipWhitespace();
    }
    return base;
  }

  // ---- named types: a chain of segments with optional type arguments ----

  /** One segment of a dotted type name, with optional type arguments. */
  private record Segment(String name, List<TypeName> typeArguments) {}

  private TypeName parseNamedType() {
    return toTypeName(parseSegmentChain());
  }

  private List<Segment> parseSegmentChain() {
    List<Segment> segments = new ArrayList<>();
    while (true) {
      segments.add(new Segment(parseIdentifier(), parseOptionalTypeArguments()));
      skipWhitespace();
      if (!peek('.')) {
        return segments;
      }
      pos++;
    }
  }

  private List<TypeName> parseOptionalTypeArguments() {
    skipWhitespace();
    if (!peek('<')) {
      return List.of();
    }
    pos++;
    List<TypeName> args = new ArrayList<>();
    skipWhitespace();
    if (peek('>')) {
      pos++;
      throw error("diamond operator <> is not a concrete type");
    }
    while (true) {
      args.add(parseType());
      skipWhitespace();
      if (!peek(',')) {
        expect('>');
        return args;
      }
      pos++;
    }
  }

  /** Builds the type model from a parsed segment chain. Used for types and annotations alike. */
  private TypeName toTypeName(List<Segment> segments) {
    if (segments.size() == 1 && segments.get(0).typeArguments().isEmpty()) {
      TypeName simple = resolveSimpleName(segments.get(0).name());
      if (simple != null) {
        return simple;
      }
    }
    int firstClass = firstClassSegmentIndex(segments);
    String packageName = joinNames(segments.subList(0, firstClass));
    TypeName current = null;
    for (int i = firstClass; i < segments.size(); i++) {
      Segment segment = segments.get(i);
      TypeName raw =
          current == null
              ? new TypeName(packageName, segment.name())
              : new TypeNameNested(current, segment.name());
      current = wrapGenerics(raw, segment.typeArguments());
    }
    return current;
  }

  /** Resolves primitives, type variables and well-known bare types; null if none matches. */
  private TypeName resolveSimpleName(String name) {
    TypeNamePrimitive primitive = primitiveFor(name);
    if (primitive != null) {
      return primitive;
    }
    if (name.length() == 1 && StringUtils.isAllUpperCase(name)) {
      return new TypeNameVariable(name);
    }
    String wellKnown = WELL_KNOWN_TYPES.get(name);
    if (wellKnown != null) {
      int lastDot = wellKnown.lastIndexOf('.');
      return new TypeName(wellKnown.substring(0, lastDot), wellKnown.substring(lastDot + 1));
    }
    return null;
  }

  private int firstClassSegmentIndex(List<Segment> segments) {
    for (int i = 0; i < segments.size(); i++) {
      if (Character.isUpperCase(segments.get(i).name().charAt(0))) {
        return i;
      }
    }
    throw error("no class name found (segments must be uppercase-leading)");
  }

  private static String joinNames(List<Segment> segments) {
    StringBuilder result = new StringBuilder();
    for (Segment segment : segments) {
      if (!result.isEmpty()) {
        result.append('.');
      }
      result.append(segment.name());
    }
    return result.toString();
  }

  private TypeName wrapGenerics(TypeName raw, List<TypeName> args) {
    if (CollectionUtils.isEmpty(args)) {
      return raw;
    }
    TypeName collectionType = asCollectionType(raw, args);
    return collectionType != null ? collectionType : new TypeNameGeneric(raw, args);
  }

  /**
   * Recognizes types assignable to {@link java.util.List}, {@link java.util.Set} or {@link
   * java.util.Map} — the interfaces themselves as well as implementations like {@code LinkedList} —
   * and produces the collection-specific model subclasses. Recognition uses reflection against the
   * runtime classpath; types that cannot be loaded or are no collections stay plain {@link
   * TypeNameGeneric}.
   */
  private static TypeName asCollectionType(TypeName raw, List<TypeName> args) {
    Class<?> clazz = tryLoad(raw.getFullQualifiedName());
    if (clazz == null) {
      return null;
    }
    if (Map.class.isAssignableFrom(clazz) && args.size() == 2) {
      return new TypeNameMap(raw, args, args.get(0), args.get(1));
    } else if (List.class.isAssignableFrom(clazz) && args.size() == 1) {
      return new TypeNameList(raw, args, args.get(0));
    } else if (Set.class.isAssignableFrom(clazz) && args.size() == 1) {
      return new TypeNameSet(raw, args, args.get(0));
    }
    return null;
  }

  private static Class<?> tryLoad(String fullQualifiedName) {
    try {
      return Class.forName(fullQualifiedName, false, TypeNameParser.class.getClassLoader());
    } catch (ClassNotFoundException | NoClassDefFoundError | ExceptionInInitializerError e) {
      return null;
    }
  }

  // ---- annotations ----

  private List<AnnotationDto> parseAnnotations() {
    List<AnnotationDto> annotations = new ArrayList<>();
    while (true) {
      skipWhitespace();
      if (!peek('@')) {
        return annotations;
      }
      pos++;
      AnnotationDto annotation = new AnnotationDto();
      annotation.setAnnotationType(toTypeName(parseSegmentChain()));
      annotations.add(annotation);
    }
  }

  // ---- lexical helpers ----

  private String parseIdentifier() {
    skipWhitespace();
    int start = pos;
    if (pos >= source.length() || !Character.isJavaIdentifierStart(source.charAt(pos))) {
      throw error("identifier expected");
    }
    pos++;
    while (pos < source.length() && Character.isJavaIdentifierPart(source.charAt(pos))) {
      pos++;
    }
    return source.substring(start, pos);
  }

  private boolean matchKeyword(String keyword) {
    if (!source.startsWith(keyword, pos)) {
      return false;
    }
    int end = pos + keyword.length();
    if (end < source.length() && Character.isJavaIdentifierPart(source.charAt(end))) {
      return false;
    }
    pos = end;
    skipWhitespace();
    return true;
  }

  private void skipWhitespace() {
    while (pos < source.length() && Character.isWhitespace(source.charAt(pos))) {
      pos++;
    }
  }

  private boolean peek(char c) {
    return pos < source.length() && source.charAt(pos) == c;
  }

  private void expect(char c) {
    if (!peek(c)) {
      throw error("'" + c + "' expected");
    }
    pos++;
  }

  private IllegalArgumentException error(String message) {
    return new IllegalArgumentException(
        "Cannot parse type '%s': %s at position %d".formatted(source, message, pos));
  }

  private static TypeNamePrimitive primitiveFor(String name) {
    return switch (name) {
      case "void" -> TypeNamePrimitive.VOID;
      case "boolean" -> TypeNamePrimitive.BOOLEAN;
      case "byte" -> TypeNamePrimitive.BYTE;
      case "short" -> TypeNamePrimitive.SHORT;
      case "int" -> TypeNamePrimitive.INT;
      case "long" -> TypeNamePrimitive.LONG;
      case "char" -> TypeNamePrimitive.CHAR;
      case "float" -> TypeNamePrimitive.FLOAT;
      case "double" -> TypeNamePrimitive.DOUBLE;
      default -> null;
    };
  }

  private static Map<String, String> buildWellKnownTypes() {
    Map<String, String> types = new java.util.HashMap<>();
    for (String name :
        new String[] {
          "String",
          "Object",
          "Integer",
          "Long",
          "Boolean",
          "Double",
          "Float",
          "Short",
          "Byte",
          "Character",
          "Number",
          "Void",
          "Class",
          "Enum",
          "Iterable",
          "Exception",
          "RuntimeException"
        }) {
      types.put(name, "java.lang." + name);
    }
    for (String name :
        new String[] {
          "List",
          "Set",
          "Map",
          "Optional",
          "Collection",
          "Queue",
          "Deque",
          "ArrayList",
          "LinkedList",
          "HashSet",
          "LinkedHashSet",
          "TreeSet",
          "HashMap",
          "LinkedHashMap",
          "TreeMap",
          "OptionalInt",
          "OptionalLong",
          "OptionalDouble"
        }) {
      types.put(name, "java.util." + name);
    }
    types.put("File", "java.io.File");
    types.put("Path", "java.nio.file.Path");
    types.put("BigDecimal", "java.math.BigDecimal");
    types.put("BigInteger", "java.math.BigInteger");
    types.put("UUID", "java.util.UUID");
    for (String name :
        new String[] {
          "Instant",
          "LocalDate",
          "LocalDateTime",
          "LocalTime",
          "ZonedDateTime",
          "OffsetDateTime",
          "Duration",
          "Period"
        }) {
      types.put(name, "java.time." + name);
    }
    return Map.copyOf(types);
  }
}
