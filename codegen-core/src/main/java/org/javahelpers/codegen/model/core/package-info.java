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

/**
 * Package org.javahelpers.codegen.model.core
 *
 * <p>Core model classes for code generation.
 *
 * <p>This package contains the fundamental data transfer objects (DTOs) that represent the main
 * building blocks of the generation process:
 *
 * <ul>
 *   <li>{@link GenerationTargetDto} - Compilation unit containing one type declaration and imports
 *   <li>{@link GenerationTargetDtoBuilder} - Fluent builder for generation targets with per-kind
 *       declaration configuration
 *   <li>{@link ClassFieldDto} - Field definition with metadata for generation
 *   <li>{@link DeprecationInfoDto} - Deprecation metadata propagated onto generated types
 *   <li>{@link PackageScopes} - Package scoping rules for generated types
 * </ul>
 *
 * <p>The type declarations themselves (class, interface, enum, record and annotation type, as a
 * sealed hierarchy shared for top-level and nested types) live in {@link
 * org.javahelpers.codegen.model.declaration}.
 *
 * <p>These classes form the core data model that flows through the codegen pipeline from analysis
 * to code generation.
 */
package org.javahelpers.codegen.model.core;
