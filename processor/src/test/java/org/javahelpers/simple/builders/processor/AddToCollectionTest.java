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
package org.javahelpers.simple.builders.processor;

import static org.javahelpers.codegen.testing.ProcessorAsserts.contains;
import static org.javahelpers.codegen.testing.ProcessorAsserts.notContains;
import static org.javahelpers.simple.builders.processor.testing.BuilderAsserts.assertGenerationSucceeded;
import static org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils.compile;
import static org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils.loadGeneratedSource;

import com.google.testing.compile.Compilation;
import javax.tools.JavaFileObject;
import org.javahelpers.codegen.testing.ProcessorAsserts;
import org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils;
import org.junit.jupiter.api.Test;

/**
 * Tests for addToFieldName helper methods that add single elements to List and Set fields. This
 * implements feature #86: Supporting addToField for Sets/Lists.
 */
class AddToCollectionTest {

  @Test
  void addToMethod_generatedForListField() {
    JavaFileObject dto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "PersonDto",
            """
                private final String name;
                private final java.util.List<String> nicknames;

                public PersonDto(String name, java.util.List<String> nicknames) {
                  this.name = name;
                  this.nicknames = nicknames;
                }

                public String getName() {
                  return name;
                }

                public java.util.List<String> getNicknames() {
                  return nicknames;
                }
            """);

    Compilation compilation = compile(dto);
    String generatedCode = loadGeneratedSource(compilation, "PersonDtoBuilder");
    assertGenerationSucceeded(compilation, "PersonDtoBuilder", generatedCode);

    // Verify addToNicknames method is generated
    ProcessorAsserts.assertContaining(
        generatedCode, "public PersonDtoBuilder addToNicknames(String element)");

    // Verify javadoc is present
    ProcessorAsserts.assertContaining(
        generatedCode, "Adds a single element to <code>nicknames</code>.");
  }

  @Test
  void addToMethod_generatedForSetField() {
    JavaFileObject dto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "PersonDto",
            """
                private final String name;
                private final java.util.Set<String> tags;

                public PersonDto(String name, java.util.Set<String> tags) {
                  this.name = name;
                  this.tags = tags;
                }

                public String getName() {
                  return name;
                }

                public java.util.Set<String> getTags() {
                  return tags;
                }
            """);

    Compilation compilation = compile(dto);
    String generatedCode = loadGeneratedSource(compilation, "PersonDtoBuilder");
    assertGenerationSucceeded(compilation, "PersonDtoBuilder", generatedCode);

    // Verify addToTags method is generated
    ProcessorAsserts.assertContaining(
        generatedCode, "public PersonDtoBuilder addToTags(String element)");
  }

  @Test
  void addToMethod_worksWithComplexElementTypes() {
    JavaFileObject taskDto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "TaskDto",
            """
                private final String title;

                public TaskDto(String title) {
                  this.title = title;
                }

                public String getTitle() {
                  return title;
                }
            """);

    JavaFileObject projectDto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "ProjectDto",
            """
                private final String name;
                private final java.util.List<TaskDto> tasks;

                public ProjectDto(String name, java.util.List<TaskDto> tasks) {
                  this.name = name;
                  this.tasks = tasks;
                }

                public String getName() {
                  return name;
                }

                public java.util.List<TaskDto> getTasks() {
                  return tasks;
                }
            """);

    Compilation compilation = compile(taskDto, projectDto);
    String generatedCode = loadGeneratedSource(compilation, "ProjectDtoBuilder");
    assertGenerationSucceeded(compilation, "ProjectDtoBuilder", generatedCode);

    // Verify addToTasks methods are generated with correct element type and flat builder consumer
    ProcessorAsserts.assertContaining(
        generatedCode,
        "public ProjectDtoBuilder addToTasks(TaskDto element)",
        "public ProjectDtoBuilder addToTasks(Consumer<TaskDtoBuilder> elementBuilderConsumer)",
        "TaskDtoBuilder elementBuilder = TaskDtoBuilder.create();",
        "elementBuilderConsumer.accept(elementBuilder);",
        "return addToTasks(elementBuilder.build());",
        "Adds a single element to <code>tasks</code>, built by the provided element builder consumer.");
  }

  @Test
  void addToBuilderConsumer_generatedForSetField() {
    JavaFileObject taskDto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "TaskDto",
            """
                private final String title;

                public TaskDto(String title) {
                  this.title = title;
                }

                public String getTitle() {
                  return title;
                }
            """);
    JavaFileObject projectDto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "ProjectDto",
            """
                private final java.util.Set<TaskDto> tasks;

                public ProjectDto(java.util.Set<TaskDto> tasks) {
                  this.tasks = tasks;
                }

                public java.util.Set<TaskDto> getTasks() {
                  return tasks;
                }
            """);

    Compilation compilation = compile(taskDto, projectDto);
    String generatedCode = loadGeneratedSource(compilation, "ProjectDtoBuilder");
    assertGenerationSucceeded(compilation, "ProjectDtoBuilder", generatedCode);

    ProcessorAsserts.assertContaining(
        generatedCode,
        """
          /**
           * Adds a single element to <code>tasks</code>, built by the provided element builder consumer.
           * <p>
           * Generated from parameter in constructor {@link ProjectDto#ProjectDto(Set) ProjectDto(Set<TaskDto> tasks)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToTasks(element -> element);
           * }</pre>
           *
           * @param elementBuilderConsumer consumer configuring the element builder
           * @return current instance of builder
           */
          public ProjectDtoBuilder addToTasks(Consumer<TaskDtoBuilder> elementBuilderConsumer) {
            TaskDtoBuilder elementBuilder = TaskDtoBuilder.create();
            elementBuilderConsumer.accept(elementBuilder);
            return addToTasks(elementBuilder.build());
          }
        """);
  }

  @Test
  void addToBuilderConsumer_usesCustomBuildMethod() {
    JavaFileObject task =
        ProcessorTestUtils.forSource(
            """
                package test;

                public class Task {
                }
            """);
    JavaFileObject taskBuilder =
        ProcessorTestUtils.forSource(
            """
                package test;

                public class TaskBuilder {
                  public static TaskBuilder create() {
                    return new TaskBuilder();
                  }

                  public Task finish() {
                    return new Task();
                  }
                }
            """);
    JavaFileObject projectDto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "ProjectDto",
            """
                private final java.util.List<Task> tasks;

                public ProjectDto(java.util.List<Task> tasks) {
                  this.tasks = tasks;
                }

                public java.util.List<Task> getTasks() {
                  return tasks;
                }
            """);

    Compilation compilation =
        ProcessorTestUtils.createCompiler()
            .withOptions("-Asimplebuilder.usingArrayListBuilderWithElementBuilders=false")
            .compile(task, taskBuilder, projectDto);
    String generatedCode = loadGeneratedSource(compilation, "ProjectDtoBuilder");
    assertGenerationSucceeded(compilation, "ProjectDtoBuilder", generatedCode);

    ProcessorAsserts.assertContaining(
        generatedCode,
        """
          /**
           * Adds a single element to <code>tasks</code>, built by the provided element builder consumer.
           * <p>
           * Generated from parameter in constructor {@link ProjectDto#ProjectDto(List) ProjectDto(List<Task> tasks)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToTasks(element -> element);
           * }</pre>
           *
           * @param elementBuilderConsumer consumer configuring the element builder
           * @return current instance of builder
           */
          public ProjectDtoBuilder addToTasks(Consumer<TaskBuilder> elementBuilderConsumer) {
            TaskBuilder elementBuilder = TaskBuilder.create();
            elementBuilderConsumer.accept(elementBuilder);
            return addToTasks(elementBuilder.finish());
          }
        """);
  }

  @Test
  void addToBuilderConsumer_notGeneratedWithoutElementBuilder() {
    JavaFileObject dto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "PersonDto",
            """
                private final java.util.List<String> nicknames;

                public PersonDto(java.util.List<String> nicknames) {
                  this.nicknames = nicknames;
                }

                public java.util.List<String> getNicknames() {
                  return nicknames;
                }
            """);

    Compilation compilation = compile(dto);
    String generatedCode = loadGeneratedSource(compilation, "PersonDtoBuilder");
    assertGenerationSucceeded(compilation, "PersonDtoBuilder", generatedCode);

    ProcessorAsserts.assertContaining(
        generatedCode, "public PersonDtoBuilder addToNicknames(String element)");
    ProcessorAsserts.assertNotContaining(generatedCode, "addToNicknames(Consumer<");
  }

  @Test
  void addToBuilderConsumer_notGeneratedForFunctionalElementType() {
    JavaFileObject operation =
        ProcessorTestUtils.forSource(
            """
                package test;

                @FunctionalInterface
                public interface TaskOperation {
                  void execute();
                }
            """);
    JavaFileObject operationBuilder =
        ProcessorTestUtils.forSource(
            """
                package test;

                public class TaskOperationBuilder implements org.javahelpers.simple.builders.core.interfaces.IBuilderBase<TaskOperation> {
                  public static TaskOperationBuilder create() {
                    return new TaskOperationBuilder();
                  }

                  @Override
                  public TaskOperation build() {
                    return () -> {};
                  }
                }
            """);
    JavaFileObject dto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "ProjectDto",
            """
                private final java.util.List<TaskOperation> operations;

                public ProjectDto(java.util.List<TaskOperation> operations) {
                  this.operations = operations;
                }

                public java.util.List<TaskOperation> getOperations() {
                  return operations;
                }
            """);

    Compilation compilation = compile(operation, operationBuilder, dto);
    String generatedCode = loadGeneratedSource(compilation, "ProjectDtoBuilder");
    assertGenerationSucceeded(compilation, "ProjectDtoBuilder", generatedCode);

    ProcessorAsserts.assertContaining(
        generatedCode, "public ProjectDtoBuilder addToOperations(TaskOperation element)");
    ProcessorAsserts.assertNotContaining(generatedCode, "addToOperations(Consumer<");
  }

  @Test
  void addToBuilderConsumer_notGeneratedWhenDisabled() {
    Compilation compilation =
        ProcessorTestUtils.createCompiler()
            .withOptions("-Asimplebuilder.generateAddByBuilderToCollectionHelpers=DISABLED")
            .compile(builderBackedTaskDto(), projectDtoWithTasks());
    String generatedCode = loadGeneratedSource(compilation, "ProjectDtoBuilder");
    assertGenerationSucceeded(compilation, "ProjectDtoBuilder", generatedCode);

    ProcessorAsserts.assertContaining(
        generatedCode, "public ProjectDtoBuilder addToTasks(TaskDto element)");
    ProcessorAsserts.assertNotContaining(generatedCode, "addToTasks(Consumer<");
  }

  @Test
  void addToBuilderConsumer_annotationCanDisable() {
    JavaFileObject projectDto =
        ProcessorTestUtils.forSource(
            """
                package test;

                import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
                import org.javahelpers.simple.builders.core.enums.OptionState;

                @SimpleBuilder(
                    options =
                        @SimpleBuilder.Options(
                            generateAddByBuilderToCollectionHelpers = OptionState.DISABLED))
                public class ProjectDto {
                  private final java.util.List<TaskDto> tasks;

                  public ProjectDto(java.util.List<TaskDto> tasks) {
                    this.tasks = tasks;
                  }

                  public java.util.List<TaskDto> getTasks() {
                    return tasks;
                  }
                }
            """);
    Compilation compilation = compile(builderBackedTaskDto(), projectDto);
    String generatedCode = loadGeneratedSource(compilation, "ProjectDtoBuilder");
    assertGenerationSucceeded(compilation, "ProjectDtoBuilder", generatedCode);

    ProcessorAsserts.assertContaining(
        generatedCode, "public ProjectDtoBuilder addToTasks(TaskDto element)");
    ProcessorAsserts.assertNotContaining(generatedCode, "addToTasks(Consumer<");
  }

  @Test
  void addToBuilderConsumer_notGeneratedWithoutAddToHelpers() {
    Compilation compilation =
        ProcessorTestUtils.createCompiler()
            .withOptions("-Asimplebuilder.generateAddToCollectionHelpers=DISABLED")
            .compile(builderBackedTaskDto(), projectDtoWithTasks());
    String generatedCode = loadGeneratedSource(compilation, "ProjectDtoBuilder");
    assertGenerationSucceeded(compilation, "ProjectDtoBuilder", generatedCode);

    ProcessorAsserts.assertNotContaining(generatedCode, "addToTasks(");
  }

  @Test
  void addToBuilderConsumer_notGeneratedWhenGeneratorDeactivated() {
    Compilation compilation =
        ProcessorTestUtils.createCompiler()
            .withOptions(
                "-Asimplebuilder.deactivateGenerationComponents=AddByBuilderToCollectionGenerator")
            .compile(builderBackedTaskDto(), projectDtoWithTasks());
    String generatedCode = loadGeneratedSource(compilation, "ProjectDtoBuilder");
    assertGenerationSucceeded(compilation, "ProjectDtoBuilder", generatedCode);

    ProcessorAsserts.assertContaining(
        generatedCode, "public ProjectDtoBuilder addToTasks(TaskDto element)");
    ProcessorAsserts.assertNotContaining(generatedCode, "addToTasks(Consumer<");
  }

  private static JavaFileObject builderBackedTaskDto() {
    return ProcessorTestUtils.simpleBuilderClass(
        "test",
        "TaskDto",
        """
            private final String title;

            public TaskDto(String title) {
              this.title = title;
            }

            public String getTitle() {
              return title;
            }
        """);
  }

  private static JavaFileObject projectDtoWithTasks() {
    return ProcessorTestUtils.simpleBuilderClass(
        "test",
        "ProjectDto",
        """
            private final java.util.List<TaskDto> tasks;

            public ProjectDto(java.util.List<TaskDto> tasks) {
              this.tasks = tasks;
            }

            public java.util.List<TaskDto> getTasks() {
              return tasks;
            }
        """);
  }

  @Test
  void addToMethod_ignoresSetterPrefix() {
    JavaFileObject dto =
        com.google.testing.compile.JavaFileObjects.forSourceLines(
            "test.PersonDto",
            "package test;",
            "import java.util.List;",
            "@org.javahelpers.simple.builders.core.annotations.SimpleBuilder(",
            "  options = @org.javahelpers.simple.builders.core.annotations.SimpleBuilder.Options(",
            "    setterPrefix = \"with\"",
            "  )",
            ")",
            "public class PersonDto {",
            "  private final String name;",
            "  private final List<String> nicknames;",
            "",
            "  public PersonDto(String name, List<String> nicknames) {",
            "    this.name = name;",
            "    this.nicknames = nicknames;",
            "  }",
            "",
            "  public String getName() {",
            "    return name;",
            "  }",
            "",
            "  public List<String> getNicknames() {",
            "    return nicknames;",
            "  }",
            "}");

    Compilation compilation = compile(dto);
    String generatedCode = loadGeneratedSource(compilation, "PersonDtoBuilder");
    assertGenerationSucceeded(compilation, "PersonDtoBuilder", generatedCode);

    // Verify regular setter respects setterPrefix
    ProcessorAsserts.assertContaining(
        generatedCode, "public PersonDtoBuilder withName(String name)");
    ProcessorAsserts.assertContaining(
        generatedCode, "public PersonDtoBuilder withNicknames(List<String> nicknames)");

    // Verify addTo method does NOT respect setterPrefix - always uses addToFieldName pattern
    ProcessorAsserts.assertContaining(
        generatedCode, "public PersonDtoBuilder addToNicknames(String element)");

    // Verify no setter prefix is inserted into the fixed addTo prefix
    ProcessorAsserts.assertNotContaining(generatedCode, "addToWithNicknames", "addTowithNicknames");
  }

  @Test
  void addToMethod_generatedForArrayField() {
    JavaFileObject dto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "PersonDto",
            """
                private final String name;
                private final String[] nicknames;

                public PersonDto(String name, String[] nicknames) {
                  this.name = name;
                  this.nicknames = nicknames;
                }

                public String getName() {
                  return name;
                }

                public String[] getNicknames() {
                  return nicknames;
                }
            """);

    Compilation compilation = compile(dto);
    String generatedCode = loadGeneratedSource(compilation, "PersonDtoBuilder");
    assertGenerationSucceeded(compilation, "PersonDtoBuilder", generatedCode);

    ProcessorAsserts.assertingResult(
        generatedCode,
        contains(
            """
            public PersonDtoBuilder addToNicknames(String element) {
              String[] newArray;
              if (this.nicknames.isSet()) {
                newArray = Arrays.copyOf(this.nicknames.value(), this.nicknames.value().length + 1);
              } else {
                newArray = new String[1];
              }
              newArray[newArray.length - 1] = element;
              this.nicknames = changedValue(newArray);
              return this;
            }
            """),
        contains("Adds a single element to <code>nicknames</code>."),
        notContains("Supplier<String[]>"));
  }

  @Test
  void addToFormatMethod_generatedForStringListField() {
    JavaFileObject dto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "PersonDto",
            """
                private final String name;
                private final java.util.List<String> nicknames;

                public PersonDto(String name, java.util.List<String> nicknames) {
                  this.name = name;
                  this.nicknames = nicknames;
                }

                public String getName() {
                  return name;
                }

                public java.util.List<String> getNicknames() {
                  return nicknames;
                }
            """);

    Compilation compilation = compile(dto);
    String generatedCode = loadGeneratedSource(compilation, "PersonDtoBuilder");
    assertGenerationSucceeded(compilation, "PersonDtoBuilder", generatedCode);

    ProcessorAsserts.assertingResult(
        generatedCode,
        contains(
            """
            public PersonDtoBuilder addToNicknames(String format, Object... args) {
              return addToNicknames(String.format(format, args));
            }
            """));
  }

  @Test
  void addToFormatMethod_generatedForStringArrayField() {
    JavaFileObject dto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "PersonDto",
            """
                private final String name;
                private final String[] nicknames;

                public PersonDto(String name, String[] nicknames) {
                  this.name = name;
                  this.nicknames = nicknames;
                }

                public String getName() {
                  return name;
                }

                public String[] getNicknames() {
                  return nicknames;
                }
            """);

    Compilation compilation = compile(dto);
    String generatedCode = loadGeneratedSource(compilation, "PersonDtoBuilder");
    assertGenerationSucceeded(compilation, "PersonDtoBuilder", generatedCode);

    ProcessorAsserts.assertingResult(
        generatedCode,
        contains(
            """
            public PersonDtoBuilder addToNicknames(String format, Object... args) {
              return addToNicknames(String.format(format, args));
            }
            """),
        contains(
            "Adds a single element to <code>nicknames</code>, formatted by String.format(format, args)."));
  }

  @Test
  void addToFormatMethod_notGeneratedForNonStringElements() {
    JavaFileObject dto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "PersonDto",
            """
                private final String name;
                private final java.util.List<Integer> luckyNumbers;

                public PersonDto(String name, java.util.List<Integer> luckyNumbers) {
                  this.name = name;
                  this.luckyNumbers = luckyNumbers;
                }

                public String getName() {
                  return name;
                }

                public java.util.List<Integer> getLuckyNumbers() {
                  return luckyNumbers;
                }
            """);

    Compilation compilation = compile(dto);
    String generatedCode = loadGeneratedSource(compilation, "PersonDtoBuilder");
    assertGenerationSucceeded(compilation, "PersonDtoBuilder", generatedCode);

    ProcessorAsserts.assertingResult(
        generatedCode,
        contains("public PersonDtoBuilder addToLuckyNumbers(Integer element)"),
        notContains("addToLuckyNumbers(String format"));
  }

  @Test
  void addToBuilderConsumer_generatedForArrayField() {
    JavaFileObject taskDto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "TaskDto",
            """
                private final String title;

                public TaskDto(String title) {
                  this.title = title;
                }

                public String getTitle() {
                  return title;
                }
            """);
    JavaFileObject dto =
        ProcessorTestUtils.simpleBuilderClass(
            "test",
            "ProjectDto",
            """
                private final String name;
                private final TaskDto[] tasks;

                public ProjectDto(String name, TaskDto[] tasks) {
                  this.name = name;
                  this.tasks = tasks;
                }

                public String getName() {
                  return name;
                }

                public TaskDto[] getTasks() {
                  return tasks;
                }
            """);

    Compilation compilation = compile(taskDto, dto);
    String generatedCode = loadGeneratedSource(compilation, "ProjectDtoBuilder");
    assertGenerationSucceeded(compilation, "ProjectDtoBuilder", generatedCode);

    ProcessorAsserts.assertingResult(
        generatedCode,
        contains(
            """
            public ProjectDtoBuilder addToTasks(TaskDto element) {
              TaskDto[] newArray;
              if (this.tasks.isSet()) {
                newArray = Arrays.copyOf(this.tasks.value(), this.tasks.value().length + 1);
              } else {
                newArray = new TaskDto[1];
              }
              newArray[newArray.length - 1] = element;
              this.tasks = changedValue(newArray);
              return this;
            }
            """),
        contains(
            """
            public ProjectDtoBuilder addToTasks(Consumer<TaskDtoBuilder> elementBuilderConsumer) {
              TaskDtoBuilder elementBuilder = TaskDtoBuilder.create();
              elementBuilderConsumer.accept(elementBuilder);
              return addToTasks(elementBuilder.build());
            }
            """),
        contains(
            "Adds a single element to <code>tasks</code>, built by the provided element builder consumer."));
  }
}
