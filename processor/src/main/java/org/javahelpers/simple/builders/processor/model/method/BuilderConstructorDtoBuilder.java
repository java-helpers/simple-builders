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

package org.javahelpers.simple.builders.processor.model.method;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.javahelpers.codegen.enums.AccessModifier;
import org.javahelpers.codegen.model.javadoc.JavadocDto;
import org.javahelpers.codegen.model.javadoc.JavadocDtoBuilder;
import org.javahelpers.codegen.model.method.MethodParameterDto;
import org.javahelpers.codegen.model.method.MethodParameterDtoBuilder;

/**
 * Builder for {@link BuilderConstructorDto}: visibility, parameters and javadoc are plain data of
 * the builder domain, while the body stays a builder-domain {@link CodeBlockDto} - enhancers never
 * assemble core method code themselves (issue #580).
 */
public class BuilderConstructorDtoBuilder {

  private AccessModifier visibility;
  private final List<MethodParameterDto> parameters = new ArrayList<>();
  private JavadocDto javadoc;
  private CodeBlockDto codeBlock;

  private BuilderConstructorDtoBuilder() {}

  /**
   * Creates a new builder.
   *
   * @return the new builder instance
   */
  public static BuilderConstructorDtoBuilder create() {
    return new BuilderConstructorDtoBuilder();
  }

  /**
   * Sets the visibility of the constructor.
   *
   * @param visibility the access modifier
   * @return this builder
   */
  public BuilderConstructorDtoBuilder visibility(AccessModifier visibility) {
    this.visibility = visibility;
    return this;
  }

  /**
   * Adds a parameter to the constructor.
   *
   * @param consumer consumer configuring the parameter builder
   * @return this builder
   */
  public BuilderConstructorDtoBuilder parameter(Consumer<MethodParameterDtoBuilder> consumer) {
    MethodParameterDtoBuilder parameterBuilder = MethodParameterDtoBuilder.create();
    consumer.accept(parameterBuilder);
    this.parameters.add(parameterBuilder.build());
    return this;
  }

  /**
   * Sets the javadoc of the constructor.
   *
   * @param consumer consumer configuring the javadoc builder
   * @return this builder
   */
  public BuilderConstructorDtoBuilder javadoc(Consumer<JavadocDtoBuilder> consumer) {
    JavadocDtoBuilder javadocBuilder = JavadocDtoBuilder.create();
    consumer.accept(javadocBuilder);
    this.javadoc = javadocBuilder.build();
    return this;
  }

  /**
   * Sets the body of the constructor, authored in the builder domain.
   *
   * @param codeBlock the body
   * @return this builder
   */
  public BuilderConstructorDtoBuilder codeBlock(CodeBlockDto codeBlock) {
    this.codeBlock = codeBlock;
    return this;
  }

  /**
   * Builds the builder-domain constructor.
   *
   * @return the constructor with its data and builder-domain body
   */
  public BuilderConstructorDto build() {
    return new BuilderConstructorDto(visibility, parameters, javadoc, codeBlock);
  }
}
