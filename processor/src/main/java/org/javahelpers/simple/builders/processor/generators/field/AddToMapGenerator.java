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

import static org.javahelpers.simple.builders.processor.generators.util.MapGeneratorUtil.KEY_PARAMETER_NAME;
import static org.javahelpers.simple.builders.processor.generators.util.MapGeneratorUtil.canInstantiateMap;
import static org.javahelpers.simple.builders.processor.generators.util.MapGeneratorUtil.getMapKeyExample;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.TRACKED_VALUE_CHANGED_VALUE;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.builderBackedExampleResolver;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.getMethodAccessModifier;

import java.util.List;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameMap;
import org.javahelpers.codegen.util.JavadocExampleValues;
import org.javahelpers.simple.builders.processor.generators.MethodGenerator;
import org.javahelpers.simple.builders.processor.generators.util.BuilderJavadocConstants;
import org.javahelpers.simple.builders.processor.model.core.BuilderFieldDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDtoBuilder;
import org.javahelpers.simple.builders.processor.processing.BuilderProcessingContext;

/**
 * Generates addToFieldName helper methods for Map fields.
 *
 * <p>The generated methods preserve immutability by creating a new map instance. Existing entries
 * are copied with {@code putAll}, the new entry is added with {@code put} semantics, and the new
 * map is assigned to the field. A duplicate key therefore replaces the previous value.
 *
 * <p>For interface-typed maps, {@code LinkedHashMap} is used internally. Concrete map types use the
 * declared implementation when it is a concrete, directly instantiable type with an accessible
 * no-argument constructor. Raw types, wildcard type arguments, and non-instantiable map types are
 * not supported.
 *
 * <p>Builder-consumer overloads for builder-backed map values are generated separately by {@link
 * AddByBuilderToMapGenerator}.
 *
 * <p>This generator is enabled by default and can be deactivated by setting the configuration flag
 * {@code generateAddToMapHelpers} to {@code DISABLED}. See the configuration documentation for
 * details.
 *
 * <h3>Example to demonstrate the generated methods</h3>
 *
 * <pre>{@code
 * import java.util.Map;
 *
 * @SimpleBuilder
 * public record ExampleDto(Map<String, String> metadata) {}
 *
 * // Usage of generated Builder:
 * var result = ExampleDtoBuilder.builder()
 *     .addToMetadata("key", "value")
 *     .build();
 * }</pre>
 */
public class AddToMapGenerator implements MethodGenerator {

  private static final int PRIORITY = 30;
  private static final String VALUE_PARAMETER_NAME = "value";

  @Override
  public int getPriority() {
    return PRIORITY;
  }

  @Override
  public boolean appliesTo(
      BuilderFieldDto field, TypeName dtoType, BuilderProcessingContext context) {
    // Key and value types become method parameter types, and wildcards are not legal parameter
    // types; adding to a ? extends / ? producer would not compile anyway.
    if (field.getFieldType().hasWildcardArguments()) {
      return false;
    }

    if (!context.getConfiguration().shouldGenerateAddToMapHelpers()) {
      return false;
    }

    TypeName fieldType = field.getFieldType();
    return fieldType instanceof TypeNameMap mapType
        && mapType.isParameterized()
        && canInstantiateMap(mapType, context);
  }

  @Override
  public List<BuilderMethodDto> generateMethods(
      BuilderFieldDto field, TypeName builderType, BuilderProcessingContext context) {
    if (!(field.getFieldType() instanceof TypeNameMap mapType && mapType.isParameterized())) {
      return List.of();
    }

    return List.of(
        createAddToMapMethod(
            field.getOriginalFieldName(),
            field.getFieldNameInBuilder(),
            mapType,
            builderType,
            context));
  }

  private BuilderMethodDto createAddToMapMethod(
      String originalFieldName,
      String fieldNameInBuilder,
      TypeNameMap mapType,
      TypeName builderType,
      BuilderProcessingContext context) {
    String methodName = "addTo" + StringUtils.capitalize(originalFieldName);
    BuilderMethodDto methodDto =
        BuilderMethodDtoBuilder.create()
            .methodName(methodName)
            .returnType(builderType)
            .parameter(
                el -> el.parameterName(KEY_PARAMETER_NAME).parameterTypeName(mapType.getKeyType()))
            .parameter(
                el ->
                    el.parameterName(VALUE_PARAMETER_NAME)
                        .parameterTypeName(mapType.getValueType()))
            .modifier(getMethodAccessModifier(context))
            .build();

    TypeName mapImplType =
        mapType.isConcreteImplementation()
            ? mapType.getRawType()
            : TypeName.of(java.util.LinkedHashMap.class);

    methodDto.setCode(
        """
        $mapVarType:T newMap = new $mapImpl:T<>();
        if (this.$fieldName:N.isSet()) {
          newMap.putAll(this.$fieldName:N.value());
        }
        newMap.put(key, value);
        this.$fieldName:N = $TrackedValue.changedValue:T(newMap);
        return this;
        """);

    methodDto.addArgument("mapVarType", mapType);
    methodDto.addArgument("mapImpl", mapImplType);
    methodDto.addArgument("fieldName", fieldNameInBuilder);
    methodDto.addStaticMethodArgument(TRACKED_VALUE_CHANGED_VALUE);
    methodDto.getCodeBlock().addImport(mapImplType);
    methodDto.setPriority(BuilderMethodDto.PRIORITY_MEDIUM);

    methodDto.setJavadoc(
        JavadocDtoBuilder.create()
            .description(
                "Adds a single entry to <code>%s</code>, replacing an existing value for the same key.",
                originalFieldName)
            .param(KEY_PARAMETER_NAME, "the key with which the value is associated")
            .param(VALUE_PARAMETER_NAME, "the value to add")
            .returns(BuilderJavadocConstants.RETURN_BUILDER_INSTANCE)
            .build());

    addMapExampleChainFragment(methodDto, mapType, originalFieldName, context);

    return methodDto;
  }

  private void addMapExampleChainFragment(
      BuilderMethodDto methodDto,
      TypeNameMap mapType,
      String originalFieldName,
      BuilderProcessingContext context) {
    Optional<String> keyExample = getMapKeyExample(mapType, originalFieldName, context);
    Optional<String> valueExample =
        JavadocExampleValues.getExampleValue(
            mapType.getValueType(),
            originalFieldName,
            builderBackedExampleResolver(context::resolveBuilderType));
    if (keyExample.isPresent() && valueExample.isPresent()) {
      methodDto.setExampleChainFragment(
          "%s(%s, %s)".formatted(methodDto.getMethodName(), keyExample.get(), valueExample.get()));
    }
  }
}
