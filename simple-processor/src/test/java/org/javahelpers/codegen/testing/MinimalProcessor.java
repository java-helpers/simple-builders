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

package org.javahelpers.codegen.testing;

import java.util.List;
import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.javahelpers.codegen.analysis.JavaLangAnalyser;
import org.javahelpers.codegen.analysis.JavaLangMapper;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.enums.FormattingMode;
import org.javahelpers.codegen.logging.ProcessingLogger;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.core.GenerationTargetDtoBuilder;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDtoBuilder;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.codegen.processing.AbstractCodegenProcessor;
import org.javahelpers.codegen.processing.AnnotationProcessingContext;
import org.javahelpers.codegen.processing.CodegenConfiguration;
import org.javahelpers.codegen.processing.CodegenProcessorConfiguration;
import org.javahelpers.codegen.processing.CodegenTask;
import org.javahelpers.codegen.processing.CompilerArgumentsReader;
import org.javahelpers.codegen.processing.ElementCollector;
import org.javahelpers.codegen.processing.ElementGroups;

/**
 * A processor that generates a builder delegating to the target type's setters. Public so javac's
 * {@code -processor} mechanism can instantiate it.
 */
public class MinimalProcessor
    extends AbstractCodegenProcessor<
        AnnotationProcessingContext, CodegenConfiguration, MinimalTargetDefinition> {

  public MinimalProcessor() {
    this(
        CodegenProcessorConfiguration.builder()
            .elementCollector(ElementCollector.builder().selector(GenerateBuilder.class).build())
            .loggerPrefix("minimal")
            .build());
  }

  public MinimalProcessor(CodegenProcessorConfiguration configuration) {
    super(configuration);
  }

  @Override
  protected AnnotationProcessingContext createContext(
      ProcessingEnvironment processingEnv,
      CompilerArgumentsReader reader,
      ProcessingLogger logger) {
    return new AnnotationProcessingContext(logger, processingEnv);
  }

  @Override
  protected List<CodegenTask<CodegenConfiguration>> planTasks(
      ElementGroups collected, AnnotationProcessingContext ctx) {
    return collected.all().stream()
        .map(
            element ->
                CodegenTask.builder(CodegenConfiguration.class)
                    .element(element)
                    .outputPackage(ctx.getPackageName(element))
                    .build())
        .toList();
  }

  @Override
  protected List<MinimalTargetDefinition> analyse(
      CodegenTask<CodegenConfiguration> task, AnnotationProcessingContext ctx) {
    if (!(task.element() instanceof TypeElement target)) {
      return List.of();
    }
    return List.of(
        new MinimalTargetDefinition(
            JavaLangMapper.mapToTypeName(target, ctx),
            builderName(target, ctx),
            JavaLangAnalyser.findSetterMethods(target, ctx)));
  }

  @Override
  protected GenerationTargetDto mapToTargetSpecification(
      MinimalTargetDefinition definition,
      CodegenConfiguration configuration,
      AnnotationProcessingContext ctx) {
    ClassDeclarationDtoBuilder builder =
        ClassDeclarationDtoBuilder.create()
            .name(definition.builderTypeName().getClassName())
            .visibility(AccessModifier.PUBLIC)
            .field(
                f ->
                    f.fieldName("target")
                        .fieldType(definition.sourceTypeName())
                        .visibility(AccessModifier.PRIVATE)
                        .literalInitializer(
                            "new " + definition.sourceTypeName().getClassName() + "()"));
    for (ExecutableElement setter : definition.setters()) {
      String setterName = setter.getSimpleName().toString();
      String methodName = StringUtils.uncapitalize(Strings.CI.removeStart(setterName, "set"));
      String paramName = setter.getParameters().get(0).getSimpleName().toString();
      builder.method(
          m ->
              m.methodName(methodName)
                  .returnType(definition.builderTypeName())
                  .modifier(AccessModifier.PUBLIC)
                  .methodCodeDto(
                      code ->
                          code.codeFormat(
                                  """
                          target.$setterName:N($paramName:N);
                          return this;""")
                              .codeArgument("setterName", setterName)
                              .codeArgument("paramName", paramName))
                  .parameter(
                      JavaLangMapper.map2MethodParameter(setter.getParameters().get(0), ctx)));
    }
    return GenerationTargetDtoBuilder.create()
        .packageName(definition.builderTypeName().getPackageName())
        .formattingMode(FormattingMode.NONE)
        .declaration(
            builder
                .method(
                    m ->
                        m.methodName("build")
                            .returnType(definition.sourceTypeName())
                            .modifier(AccessModifier.PUBLIC)
                            .code("return target;"))
                .build())
        .build();
  }

  private static TypeName builderName(TypeElement target, AnnotationProcessingContext ctx) {
    return new TypeName(ctx.getPackageName(target), target.getSimpleName() + "Builder");
  }
}
