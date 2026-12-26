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

import static org.javahelpers.codegen.analysis.TypeNameAnalyser.isString;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.TRACKED_VALUE_CHANGED_VALUE;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.addExampleChainFragment;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.addExampleChainFragmentTemplate;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.getMethodAccessModifier;

import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.method.MethodParameterDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameList;
import org.javahelpers.codegen.model.type.TypeNameSet;
import org.javahelpers.simple.builders.processor.generators.MethodGenerator;
import org.javahelpers.simple.builders.processor.generators.util.BuilderJavadocConstants;
import org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil;
import org.javahelpers.simple.builders.processor.model.core.BuilderFieldDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDtoBuilder;
import org.javahelpers.simple.builders.processor.processing.BuilderProcessingContext;

/**
 * Generates addToFieldName helper methods for List and Set fields.
 *
 * <p>This generator creates methods that add single elements to collection fields, supporting both
 * List and Set types. The generated methods follow the pattern "addTo{#FieldName}" and always use
 * this naming convention regardless of setter prefix configuration.
 *
 * <p><b>Important behavior:</b> The generated methods preserve immutability by creating a new
 * collection instance. If the field already has a value, the method creates a copy of the existing
 * collection, adds the new element, and assigns the new collection. If the field is not yet set, a
 * new collection is created with the single element.
 *
 * <p><b>Requirements:</b> Only applies to parameterized collection types ({@code List<T>} or {@code
 * Set<T>}). Raw types like {@code List} or {@code Set} are not supported.
 *
 * <p>This generator is enabled by default and can be deactivated by setting the configuration flag
 * {@code generateAddToCollectionHelpers} to {@code DISABLED}. See the configuration documentation
 * for details.
 *
 * <h3>Example to demonstrate the generated methods</h3>
 *
 * <pre>{@code
 * // ExampleDto for demonstration
 * import org.javahelpers.simple.builders.annotation.SimpleBuilder;
 * import java.util.List;
 * import java.util.Set;
 *
 * @SimpleBuilder
 * public record ExampleDto(List<String> tags, Set<String> categories) {}
 *
 * // Usage of generated Builder:
 * var result = ExampleDtoBuilder.builder()
 *     .tag("tag1")
 *     .tag("tag2")
 *     .addToCategories("cat1")
 *     .build();
 * }</pre>
 */
public class AddToCollectionGenerator implements MethodGenerator {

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

    if (!context.getConfiguration().shouldGenerateAddToCollectionHelpers()) {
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

    List<BuilderMethodDto> methods = new ArrayList<>();
    TypeName fieldType = field.getFieldType();
    TypeName elementType = null;

    if (fieldType instanceof TypeNameList listType && listType.isParameterized()) {
      elementType = listType.getElementType();
      BuilderMethodDto addMethod =
          createAddToCollectionMethod(
              field.getOriginalFieldName(),
              field.getFieldNameInBuilder(),
              listType,
              elementType,
              builderType,
              context);
      methods.add(addMethod);
    } else if (fieldType instanceof TypeNameSet setType && setType.isParameterized()) {
      elementType = setType.getElementType();
      BuilderMethodDto addMethod =
          createAddToCollectionMethod(
              field.getOriginalFieldName(),
              field.getFieldNameInBuilder(),
              setType,
              elementType,
              builderType,
              context);
      methods.add(addMethod);
    } else if (fieldType instanceof TypeNameArray arrayType) {
      elementType = arrayType.getTypeOfArray();
      methods.add(createAddToArrayMethod(field, arrayType, builderType, context));
    }

    if (elementType != null && isString(elementType)) {
      methods.add(createAddToFormatMethod(field.getOriginalFieldName(), builderType, context));
    }

    return methods;
  }

  /**
   * Creates the format-based add helper for String element collections, sets and arrays: {@code
   * addToX(String format, Object... args)} delegating to the plain element add with {@code
   * String.format(format, args)}.
   *
   * @param originalFieldName the original field name
   * @param builderType the builder type for the return type
   * @param context processing context
   * @return the method DTO for the format-based add helper
   */
  private BuilderMethodDto createAddToFormatMethod(
      String originalFieldName, TypeName builderType, BuilderProcessingContext context) {
    String methodName = "addTo" + StringUtils.capitalize(originalFieldName);
    MethodParameterDto formatParam =
        MethodParameterDtoBuilder.create()
            .parameterName("format")
            .parameterTypeName(String.class)
            .build();
    MethodParameterDto argsParam =
        MethodParameterDtoBuilder.create()
            .parameterName("args")
            .parameterTypeName(TypeNameArray.of(Object.class))
            .build();

    BuilderMethodDto methodDto =
        BuilderMethodDtoBuilder.create()
            .methodName(methodName)
            .returnType(builderType)
            .modifier(getMethodAccessModifier(context))
            .build();
    methodDto.addParameter(formatParam);
    methodDto.addParameter(argsParam);
    methodDto.setCode(
        """
        return $methodName:N(String.format(format, args));
        """);
    methodDto.addArgument("methodName", methodName);
    methodDto.setPriority(BuilderMethodDto.PRIORITY_MEDIUM);
    methodDto.setJavadoc(
        JavadocDtoBuilder.create()
            .description(
                "Adds a single element to <code>%s</code>, formatted by String.format(format, args).\nSee {@link String#format(String, Object...)} for details.",
                originalFieldName)
            .param(formatParam.getParameterName(), "A format string")
            .param(
                argsParam.getParameterName(),
                "Arguments referenced by the format specifiers in the format string.")
            .returns(BuilderJavadocConstants.RETURN_BUILDER_INSTANCE)
            .build());

    addExampleChainFragmentTemplate(methodDto, "#{methodName}(\"Hello %s\", \"World\")");

    return methodDto;
  }

  private BuilderMethodDto createAddToArrayMethod(
      BuilderFieldDto field,
      TypeNameArray arrayType,
      TypeName builderType,
      BuilderProcessingContext context) {
    String originalFieldName = field.getOriginalFieldName();
    TypeName elementType = arrayType.getTypeOfArray();
    String methodName = "addTo" + StringUtils.capitalize(originalFieldName);
    BuilderMethodDto methodDto =
        BuilderMethodDtoBuilder.create()
            .methodName(methodName)
            .returnType(builderType)
            .parameter(el -> el.parameterName("element").parameterTypeName(elementType))
            .modifier(getMethodAccessModifier(context))
            .build();
    MethodGeneratorUtil.applySafeVarargsIfNeeded(methodDto, elementType);

    methodDto.setCode(
        """
        $elementType:T[] newArray;
        if (this.$fieldName:N.isSet()) {
          newArray = Arrays.copyOf(this.$fieldName:N.value(), this.$fieldName:N.value().length + 1);
        } else {
          newArray = new $elementType:T[1];
        }
        newArray[newArray.length - 1] = element;
        this.$fieldName:N = $TrackedValue.changedValue:T(newArray);
        return this;
        """);
    methodDto.addArgument("elementType", elementType);
    methodDto.addArgument("fieldName", field.getFieldNameInBuilder());
    methodDto.addStaticMethodArgument(TRACKED_VALUE_CHANGED_VALUE);
    methodDto.getMethodCodeDto().addCodeBlockImport(java.util.Arrays.class);
    methodDto.setPriority(BuilderMethodDto.PRIORITY_MEDIUM);

    methodDto.setJavadoc(
        JavadocDtoBuilder.create()
            .description("Adds a single element to <code>%s</code>.", originalFieldName)
            .param("element", "the element to add")
            .returns(BuilderJavadocConstants.RETURN_BUILDER_INSTANCE)
            .build());

    addExampleChainFragment(methodDto, elementType, originalFieldName, context::resolveBuilderType);

    return methodDto;
  }

  private BuilderMethodDto createAddToCollectionMethod(
      String originalFieldName,
      String fieldNameInBuilder,
      TypeName fieldType,
      TypeName elementType,
      TypeName builderType,
      BuilderProcessingContext context) {
    String methodName = "addTo" + StringUtils.capitalize(originalFieldName);
    BuilderMethodDto methodDto =
        BuilderMethodDtoBuilder.create()
            .methodName(methodName)
            .returnType(builderType)
            .parameter(el -> el.parameterName("element").parameterTypeName(elementType))
            .modifier(getMethodAccessModifier(context))
            .build();
    MethodGeneratorUtil.applySafeVarargsIfNeeded(methodDto, elementType);

    String collectionImpl;
    TypeName collectionVarType;
    if (fieldType instanceof TypeNameList listType) {
      collectionImpl = listType.isConcreteImplementation() ? listType.getClassName() : "ArrayList";
      collectionVarType = fieldType;
    } else if (fieldType instanceof TypeNameSet setType) {
      collectionImpl =
          setType.isConcreteImplementation() ? setType.getClassName() : "LinkedHashSet";
      collectionVarType = fieldType;
    } else {
      throw new IllegalArgumentException("Unsupported field type: " + fieldType);
    }

    methodDto.setCode(
        """
        $collectionVarType:T newCollection;
        if (this.$fieldName:N.isSet()) {
          newCollection = new $collectionImpl:T<>(this.$fieldName:N.value());
        } else {
          newCollection = new $collectionImpl:T<>();
        }
        newCollection.add(element);
        this.$fieldName:N = $TrackedValue.changedValue:T(newCollection);
        return this;
        """);
    TypeName collectionImplType = new TypeName("java.util", collectionImpl);

    methodDto.addArgument("collectionVarType", collectionVarType);
    methodDto.addArgument("collectionImpl", collectionImplType);
    methodDto.addArgument("fieldName", fieldNameInBuilder);
    methodDto.addArgument("elementType", elementType);
    methodDto.addStaticMethodArgument(TRACKED_VALUE_CHANGED_VALUE);
    methodDto.getMethodCodeDto().addCodeBlockImport(collectionImplType);
    methodDto.setPriority(BuilderMethodDto.PRIORITY_MEDIUM);

    methodDto.setJavadoc(
        JavadocDtoBuilder.create()
            .description("Adds a single element to <code>%s</code>.", originalFieldName)
            .param("element", "the element to add")
            .returns(BuilderJavadocConstants.RETURN_BUILDER_INSTANCE)
            .build());

    // Store the fluent-chain fragment so the class-level enhancer can synthesise both the
    // method-level example block and the class-level kitchen-sink chain from one source of truth.
    addExampleChainFragment(methodDto, elementType, originalFieldName, context::resolveBuilderType);

    return methodDto;
  }
}
