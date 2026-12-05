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

package org.javahelpers.simple.builders.processor.generators.field;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameList;
import org.javahelpers.codegen.model.type.TypeNameMap;
import org.javahelpers.codegen.model.type.TypeNameNested;
import org.javahelpers.codegen.model.type.TypeNameSet;
import org.javahelpers.codegen.model.type.TypeNameVariable;
import org.javahelpers.simple.builders.core.util.OrderedSets;
import org.javahelpers.simple.builders.processor.generators.MethodGenerator;
import org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil;
import org.javahelpers.simple.builders.processor.model.core.BuilderFieldDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDto;
import org.javahelpers.simple.builders.processor.processing.BuilderProcessingContext;

/**
 * Generates varargs helper methods for List, Set, and Map fields.
 *
 * <p>This generator creates convenience methods that accept varargs parameters for List, Set, and
 * Map fields, making it easier to set collection values without explicitly creating collection
 * instances. The varargs are converted to the appropriate collection type.
 *
 * <p><b>Important behavior:</b> The varargs are converted using {@code List.of()}, {@code
 * Set.of()}, or {@code Map.ofEntries()} depending on the field type. For concrete collection types
 * (e.g., {@code ArrayList}, {@code HashSet}), the result is wrapped in the appropriate constructor.
 *
 * <p><b>Requirements:</b> Only applies to parameterized {@code List<T>}, {@code Set<T>}, or {@code
 * Map<K, V>} fields. For maps, accepts {@code Map.Entry<K, V>} varargs.
 *
 * <p>This generator is enabled by default and can be deactivated by setting the configuration flag
 * {@code generateVarArgsHelpers} to {@code DISABLED}. See the configuration documentation for
 * details.
 *
 * <h3>Example to demonstrate the generated methods</h3>
 *
 * <pre>{@code
 * // ExampleDto for demonstration
 * import org.javahelpers.simple.builders.annotation.SimpleBuilder;
 * import java.util.List;
 * import java.util.Set;
 * import java.util.Map;
 *
 * @SimpleBuilder
 * public record BookDto(List<String> tags, Set<String> categories, Map<String, Integer> ratings) {}
 *
 * // Usage of generated Builder:
 * var result = BookDtoBuilder.builder()
 *     .tags("java", "builder", "pattern")
 *     .categories("programming", "design")
 *     .ratings(Map.entry("quality", 5), Map.entry("readability", 4))
 *     .build();
 * }</pre>
 */
public class VarArgsHelperGenerator implements MethodGenerator {

  private static final int PRIORITY = 40;

  @Override
  public int getPriority() {
    return PRIORITY;
  }

  @Override
  public boolean appliesTo(
      BuilderFieldDto field, TypeName dtoType, BuilderProcessingContext context) {
    // The element type becomes the varargs parameter type, and a wildcard is not a legal
    // parameter type.
    if (field.getFieldType().hasWildcardArguments()) {
      return false;
    }

    if (!context.getConfiguration().shouldGenerateVarArgsHelpers()) {
      return false;
    }
    return (field.getFieldType() instanceof TypeNameList listType && listType.isParameterized())
        || (field.getFieldType() instanceof TypeNameSet setType && setType.isParameterized())
        || (field.getFieldType() instanceof TypeNameMap mapType && mapType.isParameterized());
  }

  @Override
  public List<BuilderMethodDto> generateMethods(
      BuilderFieldDto field, TypeName builderType, BuilderProcessingContext context) {

    TypeName fieldType = field.getFieldType();
    TypeName parameterType = null;

    if (fieldType instanceof TypeNameList listType) {
      parameterType = TypeNameArray.of(listType.getElementType());
    } else if (fieldType instanceof TypeNameSet setType) {
      parameterType = TypeNameArray.of(setType.getElementType());
    } else if (fieldType instanceof TypeNameMap mapType) {
      parameterType =
          new TypeNameArray(
              new TypeNameGeneric(
                  "java.util.Map", "Entry", mapType.getKeyType(), mapType.getValueType()));
    }

    if (parameterType == null) {
      return Collections.emptyList();
    }

    BuilderMethodDto varArgsMethod =
        createFieldSetterByVarArgs(field, parameterType, builderType, context);
    return Collections.singletonList(varArgsMethod);
  }

  /**
   * Creates a field setter method for collection varargs with automatic transform calculation. The
   * transform is calculated based on the original field type to preserve specific collection
   * implementations (e.g., ArrayList, LinkedList, HashSet, TreeSet, HashMap, TreeMap).
   *
   * @param field the field definition containing name, type, and javadoc
   * @param parameterType the type of the method parameter (varargs array type)
   * @param builderType the builder type for the return type
   * @param context processing context
   * @return the method DTO for the setter
   */
  private BuilderMethodDto createFieldSetterByVarArgs(
      BuilderFieldDto field,
      TypeName parameterType,
      TypeName builderType,
      BuilderProcessingContext context) {
    TypeName fieldType = field.getFieldType();
    String baseExpression = baseExpression(fieldType);
    if (baseExpression == null) {
      return null;
    }
    String transform = MethodGeneratorUtil.wrapConcreteCollectionType(fieldType, baseExpression);

    BuilderMethodDto method =
        MethodGeneratorUtil.createBuilderMethodForFieldWithTransform(
            field, transform, parameterType, builderType, context);
    if (parameterType instanceof TypeNameArray arrayType
        && requiresSafeVarargs(arrayType.getTypeOfArray())) {
      method.addAnnotation(SafeVarargs.class);
    }
    configureCollectionSpecifics(method, field, fieldType, context);
    return method;
  }

  private static boolean requiresSafeVarargs(TypeName type) {
    if (type instanceof TypeNameGeneric || type instanceof TypeNameVariable) {
      return true;
    }
    return type instanceof TypeNameNested nestedType
        && requiresSafeVarargs(nestedType.getEnclosingType());
  }

  private static String baseExpression(TypeName fieldType) {
    if (fieldType instanceof TypeNameList listType) {
      return listType.isConcreteImplementation() ? "java.util.List.of(%s)" : "List.of(%s)";
    }
    if (fieldType instanceof TypeNameSet) {
      return "OrderedSets.of(%s)";
    }
    if (fieldType instanceof TypeNameMap mapType) {
      return mapType.isConcreteImplementation()
          ? "java.util.Map.ofEntries(%s)"
          : "Map.ofEntries(%s)";
    }
    return null;
  }

  private static void configureCollectionSpecifics(
      BuilderMethodDto method,
      BuilderFieldDto field,
      TypeName fieldType,
      BuilderProcessingContext context) {
    if (fieldType instanceof TypeNameList listType) {
      method.getMethodCodeDto().addCodeBlockImport(List.class);
      MethodGeneratorUtil.addExampleChainFragmentVarArgs(
          method,
          listType.getElementType(),
          field.getOriginalFieldName(),
          context::resolveBuilderType);
    } else if (fieldType instanceof TypeNameSet setType) {
      method.getMethodCodeDto().addCodeBlockImport(OrderedSets.class);
      MethodGeneratorUtil.addExampleChainFragmentVarArgs(
          method,
          setType.getElementType(),
          field.getOriginalFieldName(),
          context::resolveBuilderType);
    } else if (fieldType instanceof TypeNameMap mapType) {
      method.getMethodCodeDto().addCodeBlockImport(Map.class);
      // For maps, only add example if key type is String
      if (mapType.getKeyType().getClassName().equals("String")) {
        MethodGeneratorUtil.addExampleChainFragmentTemplate(
            method,
            "#{methodName}(Map.entry(\"key\", #{exampleValue}))",
            mapType.getValueType(),
            field.getOriginalFieldName(),
            context::resolveBuilderType);
      }
    }
  }
}
