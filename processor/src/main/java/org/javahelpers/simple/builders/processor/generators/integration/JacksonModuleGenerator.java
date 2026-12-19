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

package org.javahelpers.simple.builders.processor.generators.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.Element;
import org.apache.commons.collections4.SetValuedMap;
import org.apache.commons.collections4.multimap.HashSetValuedHashMap;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.enums.FormattingMode;
import org.javahelpers.codegen.logging.ProcessingLogger;
import org.javahelpers.codegen.model.core.GenerationTargetDto;
import org.javahelpers.codegen.model.core.GenerationTargetDtoBuilder;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDto;
import org.javahelpers.codegen.model.declaration.ClassDeclarationDtoBuilder;
import org.javahelpers.codegen.model.declaration.InterfaceDeclarationDto;
import org.javahelpers.codegen.model.declaration.InterfaceDeclarationDtoBuilder;
import org.javahelpers.codegen.model.integration.JacksonModuleEntryDto;
import org.javahelpers.codegen.model.method.ConstructorDto;
import org.javahelpers.codegen.model.method.ConstructorDtoBuilder;
import org.javahelpers.codegen.model.method.MethodCodeDto;
import org.javahelpers.codegen.model.type.TypeName;
import org.javahelpers.simple.builders.processor.model.core.BuilderConfiguration;
import org.javahelpers.simple.builders.processor.model.core.BuilderDefinitionDto;

/**
 * Generates Jackson SimpleModules to register all generated builders.
 *
 * <p>The generated modules include MixIn interfaces to map DTOs to their Builders using
 * {@code @JsonDeserialize(builder = ...)}. One module is generated per target package.
 */
public class JacksonModuleGenerator {

  /** Simple name of the generated Jackson module class. */
  public static final String MODULE_CLASS_NAME = "SimpleBuildersJacksonModule";

  private static final TypeName SIMPLE_MODULE_TYPE =
      new TypeName("com.fasterxml.jackson.databind.module", "SimpleModule");
  private static final TypeName JSON_DESERIALIZE_TYPE =
      new TypeName("com.fasterxml.jackson.databind.annotation", "JsonDeserialize");

  private final ProcessingEnvironment processingEnv;
  private final ProcessingLogger logger;
  private final BuilderConfiguration globalConfiguration;
  private final SetValuedMap<String, JacksonModuleEntryDto> entriesByPackage =
      new HashSetValuedHashMap<>();
  private final boolean jacksonAvailable;

  public JacksonModuleGenerator(
      ProcessingEnvironment processingEnv,
      ProcessingLogger logger,
      BuilderConfiguration globalConfiguration) {
    this.processingEnv = processingEnv;
    this.logger = logger;
    this.globalConfiguration = globalConfiguration;
    this.jacksonAvailable =
        this.processingEnv
                .getElementUtils()
                .getTypeElement("com.fasterxml.jackson.databind.module.SimpleModule")
            != null;
  }

  public void addEntry(BuilderDefinitionDto builderDef, Element sourceElement) {
    BuilderConfiguration config = builderDef.getConfiguration();

    if (!validateForModuleGeneration(config, sourceElement)) {
      return;
    }

    String targetPackage = getTargetPackage(config, builderDef);

    entriesByPackage.put(
        targetPackage,
        new JacksonModuleEntryDto(
            builderDef.getBuildingTargetTypeName(), builderDef.getBuilderTypeName()));
    logger.debug(
        "Registered %s for Jackson module in package '%s'",
        builderDef.getBuilderTypeName().getClassName(), targetPackage);
  }

  private String getTargetPackage(BuilderConfiguration config, BuilderDefinitionDto builderDef) {
    String targetPackage = config.getJacksonModulePackage();
    if (targetPackage == null) {
      targetPackage = builderDef.getBuilderTypeName().getPackageName();
    }
    return targetPackage;
  }

  private boolean validateForModuleGeneration(BuilderConfiguration config, Element sourceElement) {
    if (!config.shouldGenerateJacksonModule()) {
      return false;
    }

    if (!jacksonAvailable) {
      logger.warning(
          sourceElement,
          "generateJacksonModule is enabled for %s, but Jackson dependencies (com.fasterxml.jackson.databind.module.SimpleModule) are not found on the classpath. Module generation skipped.",
          sourceElement.getSimpleName());
      return false;
    }

    if (!config.shouldUseJacksonDeserializerAnnotation()) {
      logger.warning(
          sourceElement,
          "generateJacksonModule is enabled but usingJacksonDeserializerAnnotation is disabled. "
              + "This is a misconfiguration. Jackson Module will NOT be generated for %s.",
          sourceElement.getSimpleName());
      return false;
    }
    return true;
  }

  /**
   * Returns the fully-built target class definitions for the Jackson Modules to be generated.
   *
   * <p>Collected entries are assembled into generic {@link GenerationTargetDto} instances ready to
   * be rendered by the shared {@code RoasterCodeGenerator.generateClass} pipeline.
   *
   * <p>Logs status and clears state after retrieval.
   *
   * @return list of target class definitions, one per package
   */
  public List<GenerationTargetDto> getModuleDefinitions() {
    FormattingMode formattingMode = globalConfiguration.formattingModeEnum();
    List<GenerationTargetDto> definitions = new ArrayList<>();
    if (!entriesByPackage.isEmpty()) {
      logger.info(
          "Processing OVER. JacksonModuleEnabled: true, Packages: %d",
          entriesByPackage.keySet().size());

      for (String packageName : entriesByPackage.keySet()) {
        Set<JacksonModuleEntryDto> moduleEntries = entriesByPackage.get(packageName);
        definitions.add(buildTargetClass(packageName, moduleEntries, formattingMode));
      }
    }
    clear();
    return definitions;
  }

  /**
   * Builds a generic {@link GenerationTargetDto} for the Jackson module of the given package.
   *
   * @param packageName target package of the generated module class
   * @param entries DTO/builder type pairs to register as mixins
   * @param formattingMode the formatting mode to use for the generated module class
   * @return a fully populated class definition ready for code generation
   */
  private GenerationTargetDto buildTargetClass(
      String packageName, Set<JacksonModuleEntryDto> entries, FormattingMode formattingMode) {
    ClassDeclarationDto declaration =
        ClassDeclarationDtoBuilder.create()
            .name(MODULE_CLASS_NAME)
            .visibility(AccessModifier.PUBLIC)
            .superType(SIMPLE_MODULE_TYPE)
            .build();
    GenerationTargetDto classDef =
        GenerationTargetDtoBuilder.create()
            .packageName(packageName)
            .declaration(declaration)
            .formattingMode(formattingMode)
            .build();

    // Each entry becomes a private nested mixin interface annotated with @JsonDeserialize.
    for (JacksonModuleEntryDto entry : entries) {
      declaration.addNestedType(createMixinInterface(entry));
      // The builder type appears as a literal in the @JsonDeserialize(builder = ...) member
      // and therefore must be imported explicitly.
      classDef.addImport(entry.generatedType());
    }

    declaration.addConstructor(createConstructor(entries));

    return classDef;
  }

  private static InterfaceDeclarationDto createMixinInterface(JacksonModuleEntryDto entry) {
    return InterfaceDeclarationDtoBuilder.create()
        .name(entry.dtoType().getClassName() + "Mixin")
        .visibility(AccessModifier.PRIVATE)
        .annotation(
            a ->
                a.annotationType(JSON_DESERIALIZE_TYPE)
                    .addMemberClass("builder", entry.generatedType()))
        .build();
  }

  private static ConstructorDto createConstructor(Set<JacksonModuleEntryDto> entries) {
    ConstructorDto constructor =
        ConstructorDtoBuilder.create().visibility(AccessModifier.PUBLIC).build();

    MethodCodeDto code = new MethodCodeDto();
    int index = 0;
    for (JacksonModuleEntryDto entry : entries) {
      String dtoLabel = "dto" + index;
      String mixinLabel = "mixin" + index;
      code.addArgument(dtoLabel, entry.dtoType());
      code.addArgument(mixinLabel, entry.dtoType().getClassName() + "Mixin");
      code.append("setMixInAnnotation($%s:T.class, $%s:L.class);", dtoLabel, mixinLabel);
      index++;
    }

    constructor.setMethodCodeDto(code);
    return constructor;
  }

  private void clear() {
    entriesByPackage.clear();
  }
}
