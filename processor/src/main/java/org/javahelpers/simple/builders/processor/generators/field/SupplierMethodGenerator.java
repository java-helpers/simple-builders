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

import static org.javahelpers.codegen.analysis.JavaLangMapper.map2TypeName;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.SUFFIX_SUPPLIER;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.TRACKED_VALUE_CHANGED_VALUE;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.addExampleChainFragmentWithSupplier;
import static org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil.createBuilderMethod;

import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.method.MethodParameterDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameArray;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameList;
import org.javahelpers.codegen.model.type.TypeNameMap;
import org.javahelpers.codegen.model.type.TypeNamePrimitive;
import org.javahelpers.codegen.model.type.TypeNameSet;
import org.javahelpers.simple.builders.processor.generators.MethodGenerator;
import org.javahelpers.simple.builders.processor.generators.util.BuilderJavadocConstants;
import org.javahelpers.simple.builders.processor.model.core.BuilderFieldDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDto;
import org.javahelpers.simple.builders.processor.processing.BuilderProcessingContext;

/**
 * Generates Supplier-based methods for builder fields.
 *
 * <p>This generator creates methods that accept {@code Supplier<T>} functional interfaces for lazy
 * initialization of field values. Primitive {@code boolean}, {@code int}, {@code long}, and {@code
 * double} fields use the matching primitive supplier interface instead. The supplier is invoked
 * immediately when the setter is called, and the result is stored in the builder.
 *
 * <p><b>Important behavior:</b> The supplier is evaluated eagerly when the method is called, not
 * lazily when {@code build()} is invoked. This is useful for deferred initialization, dynamic value
 * generation, or passing method references.
 *
 * <p><b>Requirements:</b> Applies to all non-collection fields except functional interface types
 * (to avoid ambiguity with the field type itself being a functional interface). Collection fields
 * do not get supplier setters because they already offer richer alternatives (direct setter,
 * varargs, builder-consumer), so a supplier overload adds no value.
 *
 * <p>This generator is enabled by default and can be deactivated by setting the configuration flag
 * {@code generateFieldSupplier} to {@code DISABLED}. See the configuration documentation for
 * details.
 *
 * <h3>Example to demonstrate the generated methods</h3>
 *
 * <pre>{@code
 * // ExampleDto for demonstration
 * import org.javahelpers.simple.builders.annotation.SimpleBuilder;
 * import java.util.function.Supplier;
 *
 * @SimpleBuilder
 * public record ExampleDto(String title, int pages) {}
 *
 * // Usage of generated Builder:
 * var result = ExampleDtoBuilder.builder()
 *     .title(() -> "Generated Title")
 *     .pages(() -> calculatePages())
 *     .build();
 * }</pre>
 */
public class SupplierMethodGenerator implements MethodGenerator {

  private static final int PRIORITY = 60;

  @Override
  public int getPriority() {
    return PRIORITY;
  }

  @Override
  public boolean appliesTo(
      BuilderFieldDto field, TypeName dtoType, BuilderProcessingContext context) {
    TypeName fieldType = field.getFieldType();
    if (fieldType instanceof TypeNameList
        || fieldType instanceof TypeNameSet
        || fieldType instanceof TypeNameMap
        || fieldType instanceof TypeNameArray) {
      return false;
    }
    return context.getConfiguration().shouldGenerateFieldSupplier();
  }

  @Override
  public List<BuilderMethodDto> generateMethods(
      BuilderFieldDto field, TypeName builderType, BuilderProcessingContext context) {

    BuilderMethodDto supplierMethod =
        createFieldSupplier(
            field.getOriginalFieldName(),
            field.getFieldNameInBuilder(),
            field.getJavaDocDescriptionOrFieldName(),
            field.getFieldType(),
            builderType,
            context);

    return Collections.singletonList(supplierMethod);
  }

  private static TypeName supplierType(TypeName fieldType) {
    if (fieldType instanceof TypeNamePrimitive primitive) {
      TypeName specialized =
          switch (primitive.getType()) {
            case BOOLEAN -> TypeName.of(BooleanSupplier.class);
            case INT -> TypeName.of(IntSupplier.class);
            case LONG -> TypeName.of(LongSupplier.class);
            case DOUBLE -> TypeName.of(DoubleSupplier.class);
            default -> null;
          };
      if (specialized != null) {
        return specialized;
      }
    }
    return new TypeNameGeneric(map2TypeName(Supplier.class), fieldType);
  }

  private static String supplierAccessor(TypeName fieldType) {
    if (fieldType instanceof TypeNamePrimitive primitive) {
      return switch (primitive.getType()) {
        case BOOLEAN -> "getAsBoolean";
        case INT -> "getAsInt";
        case LONG -> "getAsLong";
        case DOUBLE -> "getAsDouble";
        default -> "get";
      };
    }
    return "get";
  }

  /**
   * Creates a supplier method that accepts a {@code Supplier<T>} or primitive supplier and invokes
   * it to get the field value.
   *
   * @param fieldName the estimated field name (used for method name)
   * @param fieldNameInBuilder the builder field name (may be renamed)
   * @param fieldJavaDoc the javadoc for the field
   * @param fieldType the type of the field
   * @param builderType the builder type for the return type
   * @param context processing context
   * @return the method DTO for the supplier
   */
  private BuilderMethodDto createFieldSupplier(
      String fieldName,
      String fieldNameInBuilder,
      String fieldJavaDoc,
      TypeName fieldType,
      TypeName builderType,
      BuilderProcessingContext context) {
    TypeName supplierType = supplierType(fieldType);
    String supplierAccessor = supplierAccessor(fieldType);
    String parameterName = fieldName + SUFFIX_SUPPLIER;

    MethodParameterDto parameter =
        MethodParameterDtoBuilder.create()
            .parameterName(parameterName)
            .parameterTypeName(supplierType)
            .build();

    BuilderMethodDto methodDto = createBuilderMethod(fieldName, builderType, context);
    methodDto.addParameter(parameter);

    methodDto.setCode(
        """
        this.$fieldName:N = $TrackedValue.changedValue:T($dtoMethodParam:N.$supplierAccessor:N());
        return this;
        """);
    methodDto.addArgument("fieldName", fieldNameInBuilder);
    methodDto.addArgument("dtoMethodParam", parameterName);
    methodDto.addStaticMethodArgument(TRACKED_VALUE_CHANGED_VALUE);
    methodDto.addArgument("supplierAccessor", supplierAccessor);
    methodDto.setPriority(BuilderMethodDto.PRIORITY_HIGH);

    methodDto.setJavadoc(
        JavadocDtoBuilder.create()
            .description(
                "Sets the value for <code>%s</code> by invoking the provided supplier.", fieldName)
            .param(parameterName, "supplier for %s", fieldJavaDoc)
            .returns(BuilderJavadocConstants.RETURN_BUILDER_INSTANCE)
            .build());

    addExampleChainFragmentWithSupplier(
        methodDto, fieldType, fieldName, context::resolveBuilderType);

    return methodDto;
  }
}
