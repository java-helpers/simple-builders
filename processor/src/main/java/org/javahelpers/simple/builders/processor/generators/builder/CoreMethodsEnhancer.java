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
package org.javahelpers.simple.builders.processor.generators.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.util.ElementFilter;
import org.javahelpers.codegen.analysis.JavaLangMapper;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.core.ClassFieldDtoBuilder;
import org.javahelpers.codegen.model.expression.ValueExpression;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.model.type.TypeNameGeneric;
import org.javahelpers.codegen.model.type.TypeNameWildcard;
import org.javahelpers.codegen.util.JavaLiterals;
import org.javahelpers.simple.builders.core.util.TrackedValue;
import org.javahelpers.simple.builders.processor.generators.BuilderEnhancer;
import org.javahelpers.simple.builders.processor.generators.util.MethodGeneratorUtil;
import org.javahelpers.simple.builders.processor.model.core.BuilderDefinitionDto;
import org.javahelpers.simple.builders.processor.model.core.BuilderFieldDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDto;
import org.javahelpers.simple.builders.processor.model.method.BuilderMethodDtoBuilder;
import org.javahelpers.simple.builders.processor.processing.BuilderProcessingContext;

/**
 * Enhancer that adds core builder methods (build, create, toString).
 *
 * <p>This enhancer generates the essential methods that every builder needs: {@code build()} to
 * construct the final DTO instance, {@code create()} as a static factory method, and {@code
 * toString()} for debugging and logging.
 *
 * <p><b>Important behavior:</b> The {@code build()} method performs null-safety validation for
 * non-null fields, constructs the DTO instance, and assigns all set field values. The {@code
 * create()} method provides a convenient static entry point. The {@code toString()} method shows
 * which fields are set and their values.
 *
 * <p><b>Requirements:</b> Always applies to all builders. These methods are fundamental to builder
 * functionality and cannot be disabled.
 *
 * <p>This enhancer cannot be deactivated as it provides the core builder functionality.
 *
 * <h3>Example to demonstrate the generated methods</h3>
 *
 * <pre>{@code
 * // ExampleDto for demonstration
 * import org.javahelpers.simple.builders.annotation.SimpleBuilder;
 *
 * @SimpleBuilder
 * public record BookDto(String title, String author, int pages) {}
 *
 * // Usage of generated Builder:
 * var result = BookDtoBuilder.create()  // Static factory method
 *     .title("My Book")
 *     .author("John Doe")
 *     .pages(250)
 *     .build();  // Constructs the final BookDto
 *
 * // toString() for debugging (only shows set fields with unwrapped values):
 * System.out.println(BookDtoBuilder.create().title("Test"));
 * // Output: BookDtoBuilder[title=Test]
 * }</pre>
 */
public class CoreMethodsEnhancer implements BuilderEnhancer {

  private static final int PRIORITY = 100;

  // Ordering constants for method generation order
  private static final int ORDERING_CREATE = 200; // After constructor, before field methods
  private static final int ORDERING_BUILD =
      1200; // After builder methods and conditional, before toString
  private static final int ORDERING_TO_STRING = 2000; // Last, after conditional methods

  private static final String TOSTRING_STYLE_FIELD = "TO_STRING_STYLE";

  private static final String ASSERT_HELPER_FIELD_PARAM = "field";
  private static final String ASSERT_HELPER_NAME_PARAM = "fieldName";

  @Override
  public int getPriority() {
    return PRIORITY;
  }

  @Override
  public boolean appliesTo(
      BuilderDefinitionDto builderDto, TypeName dtoType, BuilderProcessingContext context) {
    return true; // Core methods are always needed
  }

  @Override
  public void enhanceBuilder(BuilderDefinitionDto builderDto, BuilderProcessingContext context) {
    // Add build() method
    BuilderMethodDto buildMethod = createBuildMethod(builderDto);
    builderDto.addMethod(buildMethod);

    // Add static create() method
    BuilderMethodDto createMethod = createStaticCreateMethod(builderDto);
    builderDto.addMethod(createMethod);

    // Add toString() method
    BuilderMethodDto toStringMethod = createToStringMethod(builderDto, context);
    builderDto.addMethod(toStringMethod);

    // Add private static required-field assertion helpers, only the variants actually used
    boolean hasRequiredConstructorField =
        builderDto.getConstructorFieldsForBuilder().stream().anyMatch(BuilderFieldDto::isRequired);
    boolean hasRequiredField =
        hasRequiredConstructorField
            || builderDto.getSetterFieldsForBuilder().stream()
                .anyMatch(BuilderFieldDto::isRequired);
    if (hasRequiredConstructorField) {
      builderDto.addMethod(createAssertRequiredFieldIsSetHelper());
    }
    if (hasRequiredField) {
      builderDto.addMethod(createAssertNonNullIfSetHelper());
    }
  }

  /** Creates the private static helper asserting that a required field has been set. */
  private static BuilderMethodDto createAssertRequiredFieldIsSetHelper() {
    return BuilderMethodDtoBuilder.create()
        .methodName("assertRequiredFieldIsSet")
        .modifier(AccessModifier.PRIVATE)
        .isStatic()
        .ordering(ORDERING_BUILD + 1)
        .priority(BuilderMethodDto.PRIORITY_HIGHEST)
        .parameter(el -> el.parameterName(ASSERT_HELPER_NAME_PARAM).parameterTypeName(String.class))
        .parameter(
            el ->
                el.parameterName(ASSERT_HELPER_FIELD_PARAM)
                    .parameterTypeName(createTrackedValueWildcard()))
        .methodCodeDto(
            mc ->
                mc.codeFormat(
                    """
                    if (!field.isSet()) {
                      throw new IllegalStateException("Required field '" + fieldName + "' must be set before calling build()");
                    }"""))
        .javadoc(
            j ->
                j.description("Ensures that the required field has been set on this builder.")
                    .param(
                        ASSERT_HELPER_NAME_PARAM,
                        "name of the field, used in the exception message")
                    .param(ASSERT_HELPER_FIELD_PARAM, "the tracked value of the field")
                    .throwsTag("IllegalStateException", "if the field has not been set"))
        .build();
  }

  /** Creates the private static helper asserting that a set non-null field is not null. */
  private static BuilderMethodDto createAssertNonNullIfSetHelper() {
    return BuilderMethodDtoBuilder.create()
        .methodName("assertNonNullIfSet")
        .modifier(AccessModifier.PRIVATE)
        .isStatic()
        .ordering(ORDERING_BUILD + 2)
        .priority(BuilderMethodDto.PRIORITY_HIGHEST)
        .parameter(el -> el.parameterName(ASSERT_HELPER_NAME_PARAM).parameterTypeName(String.class))
        .parameter(
            el ->
                el.parameterName(ASSERT_HELPER_FIELD_PARAM)
                    .parameterTypeName(createTrackedValueWildcard()))
        .methodCodeDto(
            mc ->
                mc.codeFormat(
                    """
                    if (field.isSet() && field.value() == null) {
                      throw new IllegalStateException("Field '" + fieldName + "' is marked as non-null but null value was provided");
                    }"""))
        .javadoc(
            j ->
                j.description(
                        "Ensures that a non-null field, if set, does not hold a {@code null} value.")
                    .param(
                        ASSERT_HELPER_NAME_PARAM,
                        "name of the field, used in the exception message")
                    .param(ASSERT_HELPER_FIELD_PARAM, "the tracked value of the field")
                    .throwsTag("IllegalStateException", "if the field is set to {@code null}"))
        .build();
  }

  /** Creates the type {@code TrackedValue<?>}. */
  private static TypeNameGeneric createTrackedValueWildcard() {
    return new TypeNameGeneric(
        JavaLangMapper.map2TypeName(TrackedValue.class), new TypeNameWildcard());
  }

  /** Creates the build() method. */
  protected BuilderMethodDto createBuildMethod(BuilderDefinitionDto builderDto) {
    TypeName returnType =
        MethodGeneratorUtil.createGenericTypeName(
            builderDto.getBuildingTargetTypeName(), builderDto.getGenerics());
    BuilderMethodDtoBuilder methodBuilder =
        BuilderMethodDtoBuilder.create()
            .methodName("build")
            .returnType(returnType)
            .ordering(ORDERING_BUILD)
            .priority(BuilderMethodDto.PRIORITY_HIGHEST)
            .modifier(AccessModifier.PUBLIC)
            // Add @Override annotation only if implementing IBuilderBase interface
            .conditional(
                () -> builderDto.getConfiguration().shouldImplementBuilderBase(),
                b -> b.annotation(Override.class));

    // Create method implementation with validation and setter application
    StringBuilder code = new StringBuilder();

    // Add validation for required constructor fields (non-nullable AND no default)
    for (var field : builderDto.getConstructorFieldsForBuilder()) {
      if (field.isRequired()) {
        code.append(
            "assertRequiredFieldIsSet(\"%1$s\", this.%1$s);%nassertNonNullIfSet(\"%1$s\", this.%1$s);%n"
                .formatted(field.getFieldNameInBuilder()));
      }
    }

    // Add validation for required setter fields (non-nullable AND no default)
    // Note: Primitives are stored as boxed types in TrackedValue<Integer>, etc.
    // They can be null via Supplier methods: builder.pages(() -> null)
    // So we need null checks for ALL required fields, including primitives
    for (var field : builderDto.getSetterFieldsForBuilder()) {
      if (field.isRequired()) {
        code.append(
            "assertNonNullIfSet(\"%1$s\", this.%1$s);%n".formatted(field.getFieldNameInBuilder()));
      }
    }

    // Create DTO instance
    String ctorArgs = createConstructorArgsString(builderDto);
    if (builderDto.getGenerics().isEmpty()) {
      code.append("$buildResultType:T result = new $dtoBaseType:T(")
          .append(ctorArgs)
          .append(");\n");
    } else {
      code.append("$buildResultType:T result = new $dtoBaseType:T<>(")
          .append(ctorArgs)
          .append(");\n");
    }

    // Apply setter-based fields, using default value if declared and field is unset
    for (var field : builderDto.getSetterFieldsForBuilder()) {
      code.append("this.")
          .append(field.getFieldNameInBuilder())
          .append(".ifSet(result::")
          .append(field.getSetterName().orElseThrow(() -> BuilderFieldDto.missingSetterName(field)))
          .append(")");
      field
          .getDefaultValue()
          .ifPresent(
              defaultValue ->
                  code.append(".orElse(").append(defaultExpression(defaultValue)).append(")"));
      code.append(";\n");
    }

    code.append("return result;");

    // Add example to build() method
    return methodBuilder
        .methodCodeDto(
            mc ->
                mc.codeFormat(code.toString())
                    .codeArgument("dtoBaseType", builderDto.getBuildingTargetTypeName())
                    .codeArgument("buildResultType", returnType)
                    .codeBlockImport(IllegalStateException.class))
        .javadoc(
            j ->
                j.description("Builds the configured DTO instance.")
                    .exampleUsageCodeBlock(
                        e ->
                            e.codeFormat(
                                "%s result = builder.build();"
                                    .formatted(
                                        builderDto.getBuildingTargetTypeName().getSimpleName()))))
        .build();
  }

  /** Creates the static create() method. */
  protected BuilderMethodDto createStaticCreateMethod(BuilderDefinitionDto builderDto) {
    TypeName returnType =
        MethodGeneratorUtil.createGenericTypeName(
            builderDto.getBuilderTypeName(), builderDto.getGenerics());
    BuilderMethodDto method =
        BuilderMethodDtoBuilder.create()
            .methodName("create")
            .returnType(returnType)
            .ordering(ORDERING_CREATE)
            .priority(BuilderMethodDto.PRIORITY_HIGHEST)
            .modifier(AccessModifier.PUBLIC)
            .isStatic(true)
            .build();

    // Use appropriate code template based on whether we have generics
    if (builderDto.getGenerics().isEmpty()) {
      method.setCode("return new $builderType:T();");
    } else {
      method.setCode("return new $builderType:T<>();");
    }

    // Add generic type parameters to method if builder has generics
    // (because this is a static function, the generic names from class are not available)
    builderDto.getGenerics().forEach(method::addGenericParameter);
    method.addArgument("builderType", builderDto.getBuilderTypeName());

    String targetFullName = builderDto.getBuildingTargetTypeName().getFullQualifiedName();

    // Add example to create() method
    method.setJavadoc(
        JavadocDtoBuilder.create()
            .description("Creating a new builder for {@code %s}.", targetFullName)
            .returns("builder for {@code %s}".formatted(targetFullName))
            .exampleUsageCodeBlock(
                e ->
                    e.codeFormat(
                        "%1$s builder = %1$s.create();"
                            .formatted(builderDto.getBuilderTypeName().getSimpleName())))
            .build());

    return method;
  }

  /** Creates the toString() method. */
  protected BuilderMethodDto createToStringMethod(
      BuilderDefinitionDto builderDto, BuilderProcessingContext context) {
    TypeName toStringBuilderType =
        new TypeName("org.apache.commons.lang3.builder", "ToStringBuilder");
    TypeName toStringStyleType =
        new TypeName("org.javahelpers.simple.builders.core.util", "BuilderToStringStyle");
    String configuredStyle = builderDto.getConfiguration().getToStringStyle();
    String styleReference = "$toStringStyle:T.INSTANCE";
    TypeElement styleElement = validateToStringStyle(configuredStyle, context);
    if (styleElement != null) {
      String qualifiedStyleName = styleElement.getQualifiedName().toString();
      toStringStyleType =
          new TypeName(
              qualifiedStyleName.substring(0, qualifiedStyleName.lastIndexOf('.')),
              qualifiedStyleName.substring(qualifiedStyleName.lastIndexOf('.') + 1));
      if (!hasAccessibleInstanceField(styleElement)) {
        addToStringStyleInstanceField(builderDto, toStringStyleType);
        styleReference = TOSTRING_STYLE_FIELD;
      }
    }
    final TypeName toStringStyleTypeFinal = toStringStyleType;
    final String styleReferenceFinal = styleReference;
    String javadocDescription =
        "Returns a string representation of this builder, including only fields that have been set.";
    return BuilderMethodDtoBuilder.create()
        .methodName("toString")
        .returnType(String.class)
        .ordering(ORDERING_TO_STRING)
        .priority(BuilderMethodDto.PRIORITY_HIGHEST)
        .modifier(AccessModifier.PUBLIC)
        .annotation(Override.class)
        .methodCodeDto(
            code ->
                code.codeFormat(
                        "return new $toStringBuilder:T(this, "
                            + styleReferenceFinal
                            + ")"
                            + createToStringAppendCalls(builderDto)
                            + "\n        .toString();")
                    .codeArgument("toStringBuilder", toStringBuilderType)
                    .codeArgument("toStringStyle", toStringStyleTypeFinal))
        .javadoc(
            j -> j.description(javadocDescription).returns("string representation of the builder"))
        .build();
  }

  /**
   * Validates the configured {@code toStringStyle} class: it must exist, extend {@code
   * org.apache.commons.lang3.builder.ToStringStyle} and provide either a {@code public static
   * INSTANCE} field of its own type or a public no-argument constructor.
   */
  private static TypeElement validateToStringStyle(
      String configuredStyle, BuilderProcessingContext context) {
    TypeElement styleElement = context.getTypeElement(configuredStyle);
    if (styleElement == null) {
      context.error(
          context.getCurrentTask().element(),
          "toStringStyle class '%s' does not exist",
          configuredStyle);
      return null;
    }
    TypeElement apacheStyleElement =
        context.getTypeElement("org.apache.commons.lang3.builder.ToStringStyle");
    if (apacheStyleElement == null
        || !isSubtypeOf(styleElement.asType(), apacheStyleElement.asType(), context)) {
      context.error(
          context.getCurrentTask().element(),
          "toStringStyle class '%s' does not extend org.apache.commons.lang3.builder.ToStringStyle",
          configuredStyle);
      return null;
    }
    if (!hasAccessibleInstanceField(styleElement) && !hasPublicNoArgConstructor(styleElement)) {
      context.error(
          context.getCurrentTask().element(),
          "toStringStyle class '%s' provides neither a public static INSTANCE field of its own type nor a public no-argument constructor",
          configuredStyle);
      return null;
    }
    return styleElement;
  }

  private static boolean isSubtypeOf(
      javax.lang.model.type.TypeMirror type,
      javax.lang.model.type.TypeMirror supertype,
      BuilderProcessingContext context) {
    if (context.isSameType(context.erasure(type), context.erasure(supertype))) {
      return true;
    }
    for (javax.lang.model.type.TypeMirror directSupertype : context.directSupertypes(type)) {
      if (isSubtypeOf(directSupertype, supertype, context)) {
        return true;
      }
    }
    return false;
  }

  private static boolean hasAccessibleInstanceField(TypeElement styleElement) {
    for (VariableElement field : ElementFilter.fieldsIn(styleElement.getEnclosedElements())) {
      if (field.getSimpleName().contentEquals("INSTANCE")
          && field.getModifiers().containsAll(Set.of(Modifier.PUBLIC, Modifier.STATIC))
          && field.asType().toString().equals(styleElement.asType().toString())) {
        return true;
      }
    }
    return false;
  }

  private static boolean hasPublicNoArgConstructor(TypeElement styleElement) {
    for (ExecutableElement constructor :
        ElementFilter.constructorsIn(styleElement.getEnclosedElements())) {
      if (constructor.getParameters().isEmpty()
          && constructor.getModifiers().contains(Modifier.PUBLIC)) {
        return true;
      }
    }
    return false;
  }

  private static void addToStringStyleInstanceField(
      BuilderDefinitionDto builderDto, TypeName styleType) {
    builderDto.addClassField(
        ClassFieldDtoBuilder.create()
            .fieldName(TOSTRING_STYLE_FIELD)
            .fieldType(styleType)
            .visibility(AccessModifier.PRIVATE)
            .isStatic()
            .isFinal()
            .literalInitializer("new " + styleType.getSimpleName() + "()")
            .javadoc(j -> j.description("The shared toString style instance."))
            .build());
  }

  /** Creates the constructor arguments string for the build() method. */
  private String createConstructorArgsString(BuilderDefinitionDto builderDto) {
    return builderDto.getConstructorFieldsForBuilder().stream()
        .map(
            field -> {
              String fieldRef = "this." + field.getFieldNameInBuilder();
              return field
                  .getDefaultValue()
                  .map(defaultExpr -> fieldRef + ".valueOr(" + defaultExpression(defaultExpr) + ")")
                  .orElseGet(() -> fieldRef + ".value()");
            })
        .reduce((a, b) -> a + ", " + b)
        .orElse("");
  }

  private static String defaultExpression(ValueExpression expression) {
    if (expression.getKind() == ValueExpression.Kind.ENUM_CONSTANT) {
      String constant = expression.getValue().substring(expression.getValue().lastIndexOf('.') + 1);
      return expression.getReferencedType().getSimpleName() + "." + constant;
    } else if (expression.getKind() == ValueExpression.Kind.STRING) {
      return JavaLiterals.quote(expression.getValue());
    } else {
      return expression.getValue();
    }
  }

  /** Creates the append calls for toString() method. */
  private String createToStringAppendCalls(BuilderDefinitionDto builderDto) {
    StringBuilder sb = new StringBuilder();

    // Combine all fields and process them
    List<BuilderFieldDto> allFields = new ArrayList<>();
    allFields.addAll(builderDto.getConstructorFieldsForBuilder());
    allFields.addAll(builderDto.getSetterFieldsForBuilder());

    for (int i = 0; i < allFields.size(); i++) {
      BuilderFieldDto field = allFields.get(i);
      sb.append("\n        .append(\"")
          .append(field.getFieldNameInBuilder())
          .append("\", this.")
          .append(field.getFieldNameInBuilder())
          .append(")");
    }

    return sb.toString();
  }
}
