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

import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.addExampleChainFragmentTemplate;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.getMethodAccessModifier;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.analysis.JavaLangAnalyser;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameList;
import org.javahelpers.codegen.model.type.TypeNameSet;
import org.javahelpers.simple.builders.processor.generators.MethodGenerator;
import org.javahelpers.simple.builders.processor.generators.util.BuilderJavadocConstants;
import org.javahelpers.simple.builders.processor.model.core.BuilderFieldDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDtoBuilder;
import org.javahelpers.simple.builders.processor.model.type.ResolvedBuilder;
import org.javahelpers.simple.builders.processor.processing.BuilderProcessingContext;

/**
 * Generates addToFieldName overloads accepting consumers of element builders for List and Set
 * fields.
 *
 * <p>The generated overload creates an empty element builder, passes it to the consumer, builds the
 * element, and delegates to the direct {@code addToFieldName(element)} helper. It is therefore only
 * generated when both {@code generateAddToCollectionHelpers} and {@code
 * generateAddByBuilderToCollectionHelpers} are enabled.
 *
 * <p>The overload is omitted when the element type has no usable builder or is itself a functional
 * interface, where a lambda would otherwise be ambiguous with the direct element overload.
 *
 * <h3>Example to demonstrate the generated method</h3>
 *
 * <pre>{@code
 * var result = ProjectDtoBuilder.builder()
 *     .addToTasks(task -> task.title("Write documentation"))
 *     .build();
 * }</pre>
 */
public class AddByBuilderToCollectionGenerator implements MethodGenerator {

  private static final int PRIORITY = 30;

  @Override
  public int getPriority() {
    return PRIORITY;
  }

  @Override
  public boolean appliesTo(
      BuilderFieldDto field, TypeName dtoType, BuilderProcessingContext context) {
    // The element type becomes the method's parameter type, and a wildcard is not a legal
    // parameter type; adding to a ? extends / ? producer would not compile anyway.
    if (field.getFieldType().hasWildcardArguments()) {
      return false;
    }

    if (!context.getConfiguration().shouldGenerateAddToCollectionHelpers()
        || !context.getConfiguration().shouldGenerateAddByBuilderToCollectionHelpers()) {
      return false;
    }

    TypeName fieldType = field.getFieldType();

    return (fieldType instanceof TypeNameList listType && listType.isParameterized())
        || (fieldType instanceof TypeNameSet setType && setType.isParameterized())
        || fieldType instanceof TypeNameArray;
  }

  @Override
  public List<BuilderMethodDto> generateMethods(
      BuilderFieldDto field, TypeName builderType, BuilderProcessingContext context) {
    TypeName elementType = null;
    TypeName fieldType = field.getFieldType();
    if (fieldType instanceof TypeNameList listType && listType.isParameterized()) {
      elementType = listType.getElementType();
    } else if (fieldType instanceof TypeNameSet setType && setType.isParameterized()) {
      elementType = setType.getElementType();
    } else if (fieldType instanceof TypeNameArray arrayType) {
      elementType = arrayType.getTypeOfArray();
    }
    if (elementType == null) {
      return List.of();
    }

    String methodName = "addTo" + StringUtils.capitalize(field.getOriginalFieldName());
    return createAddToCollectionBuilderConsumerMethod(
            methodName, field.getOriginalFieldName(), elementType, builderType, context)
        .map(List::of)
        .orElseGet(List::of);
  }

  private Optional<BuilderMethodDto> createAddToCollectionBuilderConsumerMethod(
      String methodName,
      String originalFieldName,
      TypeName elementType,
      TypeName builderType,
      BuilderProcessingContext context) {
    if (JavaLangAnalyser.isFunctionalInterface(context.getTypeElement(elementType))) {
      return Optional.empty();
    }

    Optional<ResolvedBuilder> elementBuilder = context.resolveBuilderType(elementType);
    if (elementBuilder.isEmpty()) {
      return Optional.empty();
    }

    ResolvedBuilder resolvedBuilder = elementBuilder.get();
    TypeName elementBuilderType = resolvedBuilder.typeName();
    TypeName consumerType = new TypeNameGeneric(TypeName.of(Consumer.class), elementBuilderType);
    String parameterName = "elementBuilderConsumer";

    BuilderMethodDto methodDto =
        BuilderMethodDtoBuilder.create()
            .methodName(methodName)
            .returnType(builderType)
            .parameter(el -> el.parameterName(parameterName).parameterTypeName(consumerType))
            .modifier(getMethodAccessModifier(context))
            .build();

    String emptyBuilder =
        resolvedBuilder.funcForEmptyBuilder().instantiationCode("$elementBuilderType:T", "");
    methodDto.setCode(
        """
        $elementBuilderType:T elementBuilder = %s;
        elementBuilderConsumer.accept(elementBuilder);
        return $methodName:N(elementBuilder.$buildMethod:N());
        """
            .formatted(emptyBuilder));
    methodDto.addArgument("elementBuilderType", elementBuilderType);
    methodDto.addArgument("methodName", methodName);
    methodDto.addArgument("buildMethod", resolvedBuilder.buildMethodName());
    methodDto.setPriority(BuilderMethodDto.PRIORITY_MEDIUM);

    methodDto.setJavadoc(
        JavadocDtoBuilder.create()
            .description(
                "Adds a single element to <code>%s</code>, built by the provided element builder consumer.",
                originalFieldName)
            .param(parameterName, "consumer configuring the element builder")
            .returns(BuilderJavadocConstants.RETURN_BUILDER_INSTANCE)
            .build());

    addExampleChainFragmentTemplate(methodDto, "#{methodName}(element -> element)");
    return Optional.of(methodDto);
  }
}
