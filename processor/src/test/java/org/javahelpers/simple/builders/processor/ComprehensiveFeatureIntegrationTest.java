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

import static com.google.testing.compile.CompilationSubject.assertThat;
import static org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils.compile;
import static org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils.loadGeneratedSource;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.testing.compile.Compilation;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.tools.JavaFileObject;
import org.javahelpers.codegen.testing.ProcessorAsserts;
import org.javahelpers.simple.builders.processor.testing.ProcessorTestUtils;
import org.junit.jupiter.api.Test;

/**
 * Comprehensive integration test that verifies ALL builder features are generated correctly.
 *
 * <p>This test uses a DTO with every possible feature combination and verifies that the generated
 * builder contains all expected methods. This test MUST FAIL when new features are added but not
 * included in the verification.
 *
 * <p>Features tested:
 *
 * <ul>
 *   <li>Basic field setters
 *   <li>Field suppliers ({@code Supplier<T>})
 *   <li>Field consumers ({@code Consumer<T>})
 *   <li>Builder consumers ({@code Consumer<Builder<T>>})
 *   <li>VarArgs helpers for collections
 *   <li>String format helpers
 *   <li>Add to collection helpers (addToFieldName)
 *   <li>Unboxed optional helpers
 *   <li>ArrayList/HashSet/HashMap builders
 *   <li>Nested DTO builders
 *   <li>Update helpers ({@code UnaryOperator<T>})
 *   <li>Conditional helpers
 *   <li>With interface
 * </ul>
 */
class ComprehensiveFeatureIntegrationTest {

  @Test
  void allFeatures_generatedCorrectly() {
    Compilation compilation = compile(addressDto(), personDto());
    assertThat(compilation).succeeded();

    String generatedCode = loadGeneratedSource(compilation, "PersonDtoBuilder");

    // This test uses full code comparison to ensure ALL features are generated.
    // When a new feature is added, this expected code MUST be updated or the test will fail.
    // This will catch when new features like addToFieldName are added but not included here.
    String expectedCodePart1 =
        """
        package test;

        import static org.javahelpers.simple.builders.core.util.TrackedValue.changedValue;
        import static org.javahelpers.simple.builders.core.util.TrackedValue.initialValue;
        import static org.javahelpers.simple.builders.core.util.TrackedValue.unsetValue;
        import java.util.ArrayList;
        import java.util.LinkedHashMap;
        import java.util.LinkedHashSet;
        import java.util.LinkedList;
        import java.util.List;
        import java.util.Map;
        import java.util.Map.Entry;
        import java.util.Optional;
        import java.util.Set;
        import java.util.function.BooleanSupplier;
        import java.util.function.Consumer;
        import java.util.function.IntSupplier;
        import java.util.function.IntUnaryOperator;
        import java.util.function.Supplier;
        import java.util.function.UnaryOperator;
        import javax.annotation.processing.Generated;
        import org.apache.commons.lang3.builder.ToStringBuilder;
        import org.javahelpers.simple.builders.core.annotations.BuilderImplementation;
        import org.javahelpers.simple.builders.core.builders.ArrayListBuilder;
        import org.javahelpers.simple.builders.core.builders.ArrayListBuilderWithElementBuilders;
        import org.javahelpers.simple.builders.core.builders.HashMapBuilder;
        import org.javahelpers.simple.builders.core.builders.HashSetBuilder;
        import org.javahelpers.simple.builders.core.interfaces.IBuilderBase;
        import org.javahelpers.simple.builders.core.util.BuilderToStringStyle;
        import org.javahelpers.simple.builders.core.util.OrderedSets;
        import org.javahelpers.simple.builders.core.util.TrackedValue;

        /**
         * Builder for {@code test.PersonDto}.
         * <p>
         * This builder provides a fluent API for creating instances of test.PersonDto with method chaining and validation. Use
         * the static {@code create()} method to obtain a new builder instance, configure the desired properties using the
         * setter methods, and then call {@code build()} to create the final DTO.
         *
         * <h4>Example:</h4>
         *
         * <pre>{@code
         * PersonDto result = PersonDtoBuilder.create()
         *     .name("example name")
         *     .name("Hello %s", "World")
         *     .name(() -> "example name")
         *     .name(sb -> sb.append("text"))
         *     .nameUpdate(String::trim)
         *     .age(42)
         *     .age(() -> 42)
         *     .ageUpdate(Math::abs)
         *     .email(Optional.of("example email"))
         *     .email("Hello %s", "World")
         *     .email("example email")
         *     .email(() -> Optional.of("example email"))
         *     .email(sb -> sb.append("text"))
         *     .nicknames(List.of("example nicknames"))
         *     .nicknames(t -> t.add("example nicknames"))
         *     .nicknames("example nicknames", "example nicknames")
         *     .nicknamesUpdate(list -> list.stream().sorted().toList())
         *     .addToNicknames("example nicknames")
 *     .addToNicknames("Hello %s", "World")
         *     .tags(Set.of("example tags"))
         *     .tags(t -> t.add("example tags"))
         *     .tags("example tags", "example tags")
         *     .tagsUpdate(TreeSet::new)
         *     .addToTags("example tags")
 *     .addToTags("Hello %s", "World")
         *     .metadata(Map.of("example metadata", AddressDtoBuilder.create().build()))
         *     .metadata(Map.entry("key", AddressDtoBuilder.create().build()))
         *     .metadataUpdate(Map::copyOf)
         *     .addToMetadata("key", AddressDtoBuilder.create().build())
         *     .addToMetadata("key", value -> value)
         *     .address(AddressDtoBuilder.create().build())
         *     .address(() -> AddressDtoBuilder.create().build())
         *     .address(addressDtoBuilder -> addressDtoBuilder)
         *     .previousAddresses(List.of(AddressDtoBuilder.create().build()))
         *     .previousAddresses(t -> t.add(addressDtoBuilder -> addressDtoBuilder))
         *     .previousAddresses(AddressDtoBuilder.create().build(), AddressDtoBuilder.create().build())
         *     .previousAddressesUpdate(list -> list.stream().sorted().toList())
         *     .addToPreviousAddresses(AddressDtoBuilder.create().build())
         *     .addToPreviousAddresses(element -> element)
         *     .phoneNumbers(List.of("example phoneNumbers"))
         *     .phoneNumbers(t -> t.add("example phoneNumbers"))
         *     .phoneNumbers("example phoneNumbers", "example phoneNumbers")
         *     .phoneNumbersUpdate(list -> new LinkedList<>(list.stream().sorted().toList()))
         *     .addToPhoneNumbers("example phoneNumbers")
 *     .addToPhoneNumbers("Hello %s", "World")
         *     .build();
         * }</pre>
         */
        @Generated("Generated by org.javahelpers.simple.builders.processor.BuilderProcessor")
        @BuilderImplementation(forClass = PersonDto.class)
        public final class PersonDtoBuilder implements IBuilderBase<PersonDto> {

          /**
           * Tracked value for <code>name</code>: name.
           */
          private TrackedValue<String> name = unsetValue();
          /**
           * Tracked value for <code>age</code>: age.
           */
          private TrackedValue<Integer> age = unsetValue();
          /**
           * Tracked value for <code>email</code>: email.
           */
          private TrackedValue<Optional<String>> email = unsetValue();
          /**
           * Tracked value for <code>nicknames</code>: nicknames.
           */
          private TrackedValue<List<String>> nicknames = unsetValue();
          /**
           * Tracked value for <code>tags</code>: tags.
           */
          private TrackedValue<Set<String>> tags = unsetValue();
          /**
           * Tracked value for <code>metadata</code>: metadata.
           */
          private TrackedValue<Map<String, AddressDto>> metadata = unsetValue();
          /**
           * Tracked value for <code>address</code>: address.
           */
          private TrackedValue<AddressDto> address = unsetValue();
          /**
           * Tracked value for <code>previousAddresses</code>: previousAddresses.
           */
          private TrackedValue<List<AddressDto>> previousAddresses = unsetValue();
          /**
           * Tracked value for <code>phoneNumbers</code>: phoneNumbers.
           */
          private TrackedValue<LinkedList<String>> phoneNumbers = unsetValue();

          /**
           * Empty constructor of builder for {@code test.PersonDto}.
           */
          public PersonDtoBuilder() {
          }

          /**
           * Initialisation of builder for {@code test.PersonDto} by a instance.
           *
           * @param instance object instance for initialisiation
           */
          public PersonDtoBuilder(PersonDto instance) {
            this.name = initialValue(instance.getName());
            this.age = initialValue(instance.getAge());
            this.email = initialValue(instance.getEmail());
            this.nicknames = initialValue(instance.getNicknames());
            this.tags = initialValue(instance.getTags());
            this.metadata = initialValue(instance.getMetadata());
            this.address = initialValue(instance.getAddress());
            this.previousAddresses = initialValue(instance.getPreviousAddresses());
            this.phoneNumbers = initialValue(instance.getPhoneNumbers());
          }

          /**
           * Creating a new builder for {@code test.PersonDto}.
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * PersonDtoBuilder builder = PersonDtoBuilder.create();
           * }</pre>
           *
           * @return builder for {@code test.PersonDto}
           */
          public static PersonDtoBuilder create() {
            return new PersonDtoBuilder();
          }

          /**
           * Sets the value for <code>address</code> using a builder consumer that produces the value.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.address(addressDtoBuilder -> addressDtoBuilder);
           * }</pre>
           *
           * @param addressBuilderConsumer consumer providing an instance of a builder for address
           * @return current instance of builder
           */
          public PersonDtoBuilder address(Consumer<AddressDtoBuilder> addressBuilderConsumer) {
            AddressDtoBuilder builder = this.address.isSet()
                ? new AddressDtoBuilder(this.address.value())
                : AddressDtoBuilder.create();
            addressBuilderConsumer.accept(builder);
            this.address = changedValue(builder.build());
            return this;
          }

          /**
           * Sets the value for <code>address</code> by invoking the provided supplier.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.address(() -> AddressDtoBuilder.create().build());
           * }</pre>
           *
           * @param addressSupplier supplier for address
           * @return current instance of builder
           */
          public PersonDtoBuilder address(Supplier<AddressDto> addressSupplier) {
            this.address = changedValue(addressSupplier.get());
            return this;
          }

          /**
           * Sets the value for <code>address</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.address(AddressDtoBuilder.create().build());
           * }</pre>
           *
           * @param address address
           * @return current instance of builder
           */
          public PersonDtoBuilder address(AddressDto address) {
            this.address = changedValue(address);
            return this;
          }

          /**
           * Updates the current value of <code>address</code> in place by applying the given operator, instead of reading it
           * out, changing it and setting it again. Useful for adjustments relative to the current value, e.g. trimming,
           * upper-casing, clamping or incrementing, and in combination with the <code>With</code> copy-and-modify flow. The
           * value must have been set before (directly or via an existing instance). For changing multiple values of a nested
           * DTO, prefer the builder-consumer helper {@link #address(Consumer)}.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * @param addressUpdater operator applied to the current value; its result becomes the new value
           * @return current instance of builder
           * @throws IllegalStateException if <code>address</code> has not been set yet
           */
          public PersonDtoBuilder addressUpdate(UnaryOperator<AddressDto> addressUpdater) {
            if (!this.address.isSet()) {
              throw new IllegalStateException("Cannot update 'address' before it is set");
            }
            this.address = changedValue(addressUpdater.apply(this.address.value()));
            return this;
          }

          /**
           * Sets the value for <code>age</code> by invoking the provided supplier.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.age(() -> 42);
           * }</pre>
           *
           * @param ageSupplier supplier for age
           * @return current instance of builder
           */
          public PersonDtoBuilder age(IntSupplier ageSupplier) {
            this.age = changedValue(ageSupplier.getAsInt());
            return this;
          }

          /**
           * Sets the value for <code>age</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.age(42);
           * }</pre>
           *
           * @param age age
           * @return current instance of builder
           */
          public PersonDtoBuilder age(int age) {
            this.age = changedValue(age);
            return this;
          }

          /**
           * Updates the current value of <code>age</code> in place by applying the given operator, instead of reading it out,
           * changing it and setting it again. Useful for adjustments relative to the current value, e.g. trimming,
           * upper-casing, clamping or incrementing, and in combination with the <code>With</code> copy-and-modify flow. The
           * value must have been set before (directly or via an existing instance).
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.age(42).ageUpdate(Math::abs);
           * }</pre>
           *
           * @param ageUpdater operator applied to the current value; its result becomes the new value
           * @return current instance of builder
           * @throws IllegalStateException if <code>age</code> has not been set yet
           */
          public PersonDtoBuilder ageUpdate(IntUnaryOperator ageUpdater) {
            if (!this.age.isSet()) {
              throw new IllegalStateException("Cannot update 'age' before it is set");
            }
            this.age = changedValue(ageUpdater.applyAsInt(this.age.value()));
            return this;
          }

          /**
           * Sets the value for <code>email</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.email("example email");
           * }</pre>
           *
           * @param email email
           * @return current instance of builder
           */
          public PersonDtoBuilder email(String email) {
            this.email = changedValue(Optional.ofNullable(email));
            return this;
          }

          /**
           * Sets the value for <code>email</code> by executing the provided consumer.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.email(sb -> sb.append("text"));
           * }</pre>
           *
           * @param emailStringBuilderConsumer consumer providing an instance of email
           * @return current instance of builder
           */
          public PersonDtoBuilder email(Consumer<StringBuilder> emailStringBuilderConsumer) {
            StringBuilder builder = new StringBuilder();
            emailStringBuilderConsumer.accept(builder);
            this.email = changedValue(Optional.of(builder.toString()));
            return this;
          }

          /**
           * Sets the value for <code>email</code> by invoking the provided supplier.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.email(() -> Optional.of("example email"));
           * }</pre>
           *
           * @param emailSupplier supplier for email
           * @return current instance of builder
           */
          public PersonDtoBuilder email(Supplier<Optional<String>> emailSupplier) {
            this.email = changedValue(emailSupplier.get());
            return this;
          }

          /**
           * Sets the String value for <code>email</code> by using String.format(format, args). See
           * {@link String#format(String, Object...)} for details.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.email("Hello %s", "World");
           * }</pre>
           *
           * @param format A format string
           * @param args Arguments referenced by the format specifiers in the format string.
           * @return current instance of builder
           */
          public PersonDtoBuilder email(String format, Object... args) {
            this.email = changedValue(Optional.of(String.format(format, args)));
            return this;
          }

          /**
           * Sets the value for <code>email</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.email(Optional.of("example email"));
           * }</pre>
           *
           * @param email email
           * @return current instance of builder
           */
          public PersonDtoBuilder email(Optional<String> email) {
            this.email = changedValue(email);
            return this;
          }

          /**
           * Updates the current value of <code>email</code> in place by applying the given operator, instead of reading it out,
           * changing it and setting it again. Useful for adjustments relative to the current value, e.g. trimming,
           * upper-casing, clamping or incrementing, and in combination with the <code>With</code> copy-and-modify flow. The
           * value must have been set before (directly or via an existing instance).
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * @param emailUpdater operator applied to the current value; its result becomes the new value
           * @return current instance of builder
           * @throws IllegalStateException if <code>email</code> has not been set yet
           */
          public PersonDtoBuilder emailUpdate(UnaryOperator<Optional<String>> emailUpdater) {
            if (!this.email.isSet()) {
              throw new IllegalStateException("Cannot update 'email' before it is set");
            }
            this.email = changedValue(emailUpdater.apply(this.email.value()));
            return this;
          }

          /**
           * Adds a single entry to <code>metadata</code>, replacing an existing value for the same key.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToMetadata("key", AddressDtoBuilder.create().build());
           * }</pre>
           *
           * @param key the key with which the value is associated
           * @param value the value to add
           * @return current instance of builder
           */
          public PersonDtoBuilder addToMetadata(String key, AddressDto value) {
            Map<String, AddressDto> newMap = new LinkedHashMap<>();
            if (this.metadata.isSet()) {
              newMap.putAll(this.metadata.value());
            }
            newMap.put(key, value);
            this.metadata = changedValue(newMap);
            return this;
          }

          /**
           * Adds a single entry to <code>metadata</code>, built by the provided value builder consumer.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToMetadata("key", value -> value);
           * }</pre>
           *
           * @param key the key with which the built value is associated
           * @param valueBuilderConsumer consumer configuring the value builder
           * @return current instance of builder
           */
          public PersonDtoBuilder addToMetadata(String key, Consumer<AddressDtoBuilder> valueBuilderConsumer) {
            AddressDtoBuilder valueBuilder = AddressDtoBuilder.create();
            valueBuilderConsumer.accept(valueBuilder);
            return addToMetadata(key, valueBuilder.build());
          }

          /**
           * Sets the value for <code>metadata</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.metadata(Map.entry("key", AddressDtoBuilder.create().build()));
           * }</pre>
           *
           * @param metadata metadata
           * @return current instance of builder
           */
          @SafeVarargs
          public final PersonDtoBuilder metadata(Entry<String, AddressDto>... metadata) {
            this.metadata = changedValue(Map.ofEntries(metadata));
            return this;
          }

          /**
           * Sets the value for <code>metadata</code> using a builder consumer that produces the value.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * @param metadataBuilderConsumer consumer providing an instance of a builder for metadata
           * @return current instance of builder
           */
          public PersonDtoBuilder metadata(Consumer<HashMapBuilder<String, AddressDto>> metadataBuilderConsumer) {
            HashMapBuilder<String, AddressDto> builder = this.metadata.isSet()
                ? new HashMapBuilder<String, AddressDto>(this.metadata.value())
                : new HashMapBuilder<String, AddressDto>();
            metadataBuilderConsumer.accept(builder);
            this.metadata = changedValue(builder.build());
            return this;
          }

          /**
           * Sets the value for <code>metadata</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.metadata(Map.of("example metadata", AddressDtoBuilder.create().build()));
           * }</pre>
           *
           * @param metadata metadata
           * @return current instance of builder
           */
          public PersonDtoBuilder metadata(Map<String, AddressDto> metadata) {
            this.metadata = changedValue(metadata);
            return this;
          }

          /**
           * Updates the current value of <code>metadata</code> in place by applying the given operator, instead of reading it
           * out, changing it and setting it again. Useful for adjustments relative to the current value, e.g. trimming,
           * upper-casing, clamping or incrementing, and in combination with the <code>With</code> copy-and-modify flow. The
           * value must have been set before (directly or via an existing instance).
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.metadata(Map.of("example metadata", AddressDtoBuilder.create().build())).metadataUpdate(Map::copyOf);
           * }</pre>
           *
           * @param metadataUpdater operator applied to the current value; its result becomes the new value
           * @return current instance of builder
           * @throws IllegalStateException if <code>metadata</code> has not been set yet
           */
          public PersonDtoBuilder metadataUpdate(UnaryOperator<Map<String, AddressDto>> metadataUpdater) {
            if (!this.metadata.isSet()) {
              throw new IllegalStateException("Cannot update 'metadata' before it is set");
            }
            this.metadata = changedValue(metadataUpdater.apply(this.metadata.value()));
            return this;
          }

          /**
           * Sets the value for <code>name</code> by executing the provided consumer.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.name(sb -> sb.append("text"));
           * }</pre>
           *
           * @param nameStringBuilderConsumer consumer providing an instance of name
           * @return current instance of builder
           */
          public PersonDtoBuilder name(Consumer<StringBuilder> nameStringBuilderConsumer) {
            StringBuilder builder = new StringBuilder();
            nameStringBuilderConsumer.accept(builder);
            this.name = changedValue(builder.toString());
            return this;
          }

          /**
           * Sets the value for <code>name</code> by invoking the provided supplier.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.name(() -> "example name");
           * }</pre>
           *
           * @param nameSupplier supplier for name
           * @return current instance of builder
           */
          public PersonDtoBuilder name(Supplier<String> nameSupplier) {
            this.name = changedValue(nameSupplier.get());
            return this;
          }

          /**
           * Sets the String value for <code>name</code> by using String.format(format, args). See
           * {@link String#format(String, Object...)} for details.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.name("Hello %s", "World");
           * }</pre>
           *
           * @param format A format string
           * @param args Arguments referenced by the format specifiers in the format string.
           * @return current instance of builder
           */
          public PersonDtoBuilder name(String format, Object... args) {
            this.name = changedValue(String.format(format, args));
            return this;
          }

          /**
           * Sets the value for <code>name</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.name("example name");
           * }</pre>
           *
           * @param name name
           * @return current instance of builder
           */
          public PersonDtoBuilder name(String name) {
            this.name = changedValue(name);
            return this;
          }

          /**
           * Updates the current value of <code>name</code> in place by applying the given operator, instead of reading it out,
           * changing it and setting it again. Useful for adjustments relative to the current value, e.g. trimming,
           * upper-casing, clamping or incrementing, and in combination with the <code>With</code> copy-and-modify flow. The
           * value must have been set before (directly or via an existing instance).
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.name("example name").nameUpdate(String::trim);
           * }</pre>
           *
           * @param nameUpdater operator applied to the current value; its result becomes the new value
           * @return current instance of builder
           * @throws IllegalStateException if <code>name</code> has not been set yet
           */
          public PersonDtoBuilder nameUpdate(UnaryOperator<String> nameUpdater) {
            if (!this.name.isSet()) {
              throw new IllegalStateException("Cannot update 'name' before it is set");
            }
            this.name = changedValue(nameUpdater.apply(this.name.value()));
            return this;
          }

        """;
    String expectedCodePart2 =
        """
          /**
           * Adds a single element to <code>nicknames</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToNicknames("example nicknames");
           * }</pre>
           *
           * @param element the element to add
           * @return current instance of builder
           */
          public PersonDtoBuilder addToNicknames(String element) {
            List<String> newCollection;
            if (this.nicknames.isSet()) {
              newCollection = new ArrayList<>(this.nicknames.value());
            } else {
              newCollection = new ArrayList<>();
            }
            newCollection.add(element);
            this.nicknames = changedValue(newCollection);
            return this;
          }

          /**
           * Adds a single element to <code>nicknames</code>, formatted by String.format(format, args). See
           * {@link String#format(String, Object...)} for details.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToNicknames("Hello %s", "World");
           * }</pre>
           *
           * @param format A format string
           * @param args Arguments referenced by the format specifiers in the format string.
           * @return current instance of builder
           */
          public PersonDtoBuilder addToNicknames(String format, Object... args) {
            return addToNicknames(String.format(format, args));
          }

          /**
           * Sets the value for <code>nicknames</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.nicknames("example nicknames", "example nicknames");
           * }</pre>
           *
           * @param nicknames nicknames
           * @return current instance of builder
           */
          public PersonDtoBuilder nicknames(String... nicknames) {
            this.nicknames = changedValue(List.of(nicknames));
            return this;
          }

          /**
           * Sets the value for <code>nicknames</code> using a builder consumer that produces the value.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.nicknames(t -> t.add("example nicknames"));
           * }</pre>
           *
           * @param nicknamesBuilderConsumer consumer providing an instance of a builder for nicknames
           * @return current instance of builder
           */
          public PersonDtoBuilder nicknames(Consumer<ArrayListBuilder<String>> nicknamesBuilderConsumer) {
            ArrayListBuilder<String> builder = this.nicknames.isSet()
                ? new ArrayListBuilder<String>(this.nicknames.value())
                : new ArrayListBuilder<String>();
            nicknamesBuilderConsumer.accept(builder);
            this.nicknames = changedValue(builder.build());
            return this;
          }

          /**
           * Sets the value for <code>nicknames</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.nicknames(List.of("example nicknames"));
           * }</pre>
           *
           * @param nicknames nicknames
           * @return current instance of builder
           */
          public PersonDtoBuilder nicknames(List<String> nicknames) {
            this.nicknames = changedValue(nicknames);
            return this;
          }

          /**
           * Updates the current value of <code>nicknames</code> in place by applying the given operator, instead of reading it
           * out, changing it and setting it again. Useful for adjustments relative to the current value, e.g. trimming,
           * upper-casing, clamping or incrementing, and in combination with the <code>With</code> copy-and-modify flow. The
           * value must have been set before (directly or via an existing instance).
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.nicknames(List.of("example nicknames")).nicknamesUpdate(list -> list.stream().sorted().toList());
           * }</pre>
           *
           * @param nicknamesUpdater operator applied to the current value; its result becomes the new value
           * @return current instance of builder
           * @throws IllegalStateException if <code>nicknames</code> has not been set yet
           */
          public PersonDtoBuilder nicknamesUpdate(UnaryOperator<List<String>> nicknamesUpdater) {
            if (!this.nicknames.isSet()) {
              throw new IllegalStateException("Cannot update 'nicknames' before it is set");
            }
            this.nicknames = changedValue(nicknamesUpdater.apply(this.nicknames.value()));
            return this;
          }

          /**
           * Adds a single element to <code>phoneNumbers</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToPhoneNumbers("example phoneNumbers");
           * }</pre>
           *
           * @param element the element to add
           * @return current instance of builder
           */
          public PersonDtoBuilder addToPhoneNumbers(String element) {
            LinkedList<String> newCollection;
            if (this.phoneNumbers.isSet()) {
              newCollection = new LinkedList<>(this.phoneNumbers.value());
            } else {
              newCollection = new LinkedList<>();
            }
            newCollection.add(element);
            this.phoneNumbers = changedValue(newCollection);
            return this;
          }

          /**
           * Adds a single element to <code>phoneNumbers</code>, formatted by String.format(format, args). See
           * {@link String#format(String, Object...)} for details.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToPhoneNumbers("Hello %s", "World");
           * }</pre>
           *
           * @param format A format string
           * @param args Arguments referenced by the format specifiers in the format string.
           * @return current instance of builder
           */
          public PersonDtoBuilder addToPhoneNumbers(String format, Object... args) {
            return addToPhoneNumbers(String.format(format, args));
          }

          /**
           * Sets the value for <code>phoneNumbers</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.phoneNumbers("example phoneNumbers", "example phoneNumbers");
           * }</pre>
           *
           * @param phoneNumbers phoneNumbers
           * @return current instance of builder
           */
          public PersonDtoBuilder phoneNumbers(String... phoneNumbers) {
            this.phoneNumbers = changedValue(new LinkedList<>(java.util.List.of(phoneNumbers)));
            return this;
          }

          /**
           * Sets the value for <code>phoneNumbers</code> using a builder consumer that produces the value.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.phoneNumbers(t -> t.add("example phoneNumbers"));
           * }</pre>
           *
           * @param phoneNumbersBuilderConsumer consumer providing an instance of a builder for phoneNumbers
           * @return current instance of builder
           */
          public PersonDtoBuilder phoneNumbers(Consumer<ArrayListBuilder<String>> phoneNumbersBuilderConsumer) {
            ArrayListBuilder<String> builder = this.phoneNumbers.isSet()
                ? new ArrayListBuilder<String>(this.phoneNumbers.value())
                : new ArrayListBuilder<String>();
            phoneNumbersBuilderConsumer.accept(builder);
            this.phoneNumbers = changedValue(new LinkedList<>(builder.build()));
            return this;
          }

          /**
           * Sets the value for <code>phoneNumbers</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.phoneNumbers(List.of("example phoneNumbers"));
           * }</pre>
           *
           * @param phoneNumbers phoneNumbers
           * @return current instance of builder
           */
          public PersonDtoBuilder phoneNumbers(LinkedList<String> phoneNumbers) {
            this.phoneNumbers = changedValue(phoneNumbers);
            return this;
          }

          /**
           * Updates the current value of <code>phoneNumbers</code> in place by applying the given operator, instead of reading
           * it out, changing it and setting it again. Useful for adjustments relative to the current value, e.g. trimming,
           * upper-casing, clamping or incrementing, and in combination with the <code>With</code> copy-and-modify flow. The
           * value must have been set before (directly or via an existing instance).
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.phoneNumbers(List.of("example phoneNumbers"))
           *     .phoneNumbersUpdate(list -> new LinkedList<>(list.stream().sorted().toList()));
           * }</pre>
           *
           * @param phoneNumbersUpdater operator applied to the current value; its result becomes the new value
           * @return current instance of builder
           * @throws IllegalStateException if <code>phoneNumbers</code> has not been set yet
           */
          public PersonDtoBuilder phoneNumbersUpdate(UnaryOperator<LinkedList<String>> phoneNumbersUpdater) {
            if (!this.phoneNumbers.isSet()) {
              throw new IllegalStateException("Cannot update 'phoneNumbers' before it is set");
            }
            this.phoneNumbers = changedValue(phoneNumbersUpdater.apply(this.phoneNumbers.value()));
            return this;
          }

          /**
           * Adds a single element to <code>previousAddresses</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToPreviousAddresses(AddressDtoBuilder.create().build());
           * }</pre>
           *
           * @param element the element to add
           * @return current instance of builder
           */
          public PersonDtoBuilder addToPreviousAddresses(AddressDto element) {
            List<AddressDto> newCollection;
            if (this.previousAddresses.isSet()) {
              newCollection = new ArrayList<>(this.previousAddresses.value());
            } else {
              newCollection = new ArrayList<>();
            }
            newCollection.add(element);
            this.previousAddresses = changedValue(newCollection);
            return this;
          }

          /**
           * Adds a single element to <code>previousAddresses</code>, built by the provided element builder consumer.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToPreviousAddresses(element -> element);
           * }</pre>
           *
           * @param elementBuilderConsumer consumer configuring the element builder
           * @return current instance of builder
           */
          public PersonDtoBuilder addToPreviousAddresses(Consumer<AddressDtoBuilder> elementBuilderConsumer) {
            AddressDtoBuilder elementBuilder = AddressDtoBuilder.create();
            elementBuilderConsumer.accept(elementBuilder);
            return addToPreviousAddresses(elementBuilder.build());
          }

          /**
           * Sets the value for <code>previousAddresses</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.previousAddresses(AddressDtoBuilder.create().build(), AddressDtoBuilder.create().build());
           * }</pre>
           *
           * @param previousAddresses previousAddresses
           * @return current instance of builder
           */
          public PersonDtoBuilder previousAddresses(AddressDto... previousAddresses) {
            this.previousAddresses = changedValue(List.of(previousAddresses));
            return this;
          }

          /**
           * Sets the value for <code>previousAddresses</code> using a builder consumer that produces the value.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.previousAddresses(t -> t.add(addressDtoBuilder -> addressDtoBuilder));
           * }</pre>
           *
           * @param previousAddressesBuilderConsumer consumer providing an instance of a builder for previousAddresses
           * @return current instance of builder
           */
          public PersonDtoBuilder previousAddresses(
              Consumer<ArrayListBuilderWithElementBuilders<AddressDto, AddressDtoBuilder>> previousAddressesBuilderConsumer) {
            ArrayListBuilderWithElementBuilders<AddressDto, AddressDtoBuilder> builder = this.previousAddresses.isSet()
                ? new ArrayListBuilderWithElementBuilders<AddressDto, AddressDtoBuilder>(this.previousAddresses.value(),
                    AddressDtoBuilder::create)
                : new ArrayListBuilderWithElementBuilders<AddressDto, AddressDtoBuilder>(AddressDtoBuilder::create);
            previousAddressesBuilderConsumer.accept(builder);
            this.previousAddresses = changedValue(builder.build());
            return this;
          }

          /**
           * Sets the value for <code>previousAddresses</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.previousAddresses(List.of(AddressDtoBuilder.create().build()));
           * }</pre>
           *
           * @param previousAddresses previousAddresses
           * @return current instance of builder
           */
          public PersonDtoBuilder previousAddresses(List<AddressDto> previousAddresses) {
            this.previousAddresses = changedValue(previousAddresses);
            return this;
          }

          /**
           * Updates the current value of <code>previousAddresses</code> in place by applying the given operator, instead of
           * reading it out, changing it and setting it again. Useful for adjustments relative to the current value, e.g.
           * trimming, upper-casing, clamping or incrementing, and in combination with the <code>With</code> copy-and-modify
           * flow. The value must have been set before (directly or via an existing instance). For changing multiple elements of
           * a nested DTO, prefer the builder-consumer helper {@link #previousAddresses(Consumer)}.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.previousAddresses(List.of(AddressDtoBuilder.create().build()))
           *     .previousAddressesUpdate(list -> list.stream().sorted().toList());
           * }</pre>
           *
           * @param previousAddressesUpdater operator applied to the current value; its result becomes the new value
           * @return current instance of builder
           * @throws IllegalStateException if <code>previousAddresses</code> has not been set yet
           */
          public PersonDtoBuilder previousAddressesUpdate(UnaryOperator<List<AddressDto>> previousAddressesUpdater) {
            if (!this.previousAddresses.isSet()) {
              throw new IllegalStateException("Cannot update 'previousAddresses' before it is set");
            }
            this.previousAddresses = changedValue(previousAddressesUpdater.apply(this.previousAddresses.value()));
            return this;
          }

          /**
           * Adds a single element to <code>tags</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToTags("example tags");
           * }</pre>
           *
           * @param element the element to add
           * @return current instance of builder
           */
          public PersonDtoBuilder addToTags(String element) {
            Set<String> newCollection;
            if (this.tags.isSet()) {
              newCollection = new LinkedHashSet<>(this.tags.value());
            } else {
              newCollection = new LinkedHashSet<>();
            }
            newCollection.add(element);
            this.tags = changedValue(newCollection);
            return this;
          }

          /**
           * Adds a single element to <code>tags</code>, formatted by String.format(format, args). See
           * {@link String#format(String, Object...)} for details.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.addToTags("Hello %s", "World");
           * }</pre>
           *
           * @param format A format string
           * @param args Arguments referenced by the format specifiers in the format string.
           * @return current instance of builder
           */
          public PersonDtoBuilder addToTags(String format, Object... args) {
            return addToTags(String.format(format, args));
          }

          /**
           * Sets the value for <code>tags</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.tags("example tags", "example tags");
           * }</pre>
           *
           * @param tags tags
           * @return current instance of builder
           */
          public PersonDtoBuilder tags(String... tags) {
            this.tags = changedValue(OrderedSets.of(tags));
            return this;
          }

          /**
           * Sets the value for <code>tags</code> using a builder consumer that produces the value.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.tags(t -> t.add("example tags"));
           * }</pre>
           *
           * @param tagsBuilderConsumer consumer providing an instance of a builder for tags
           * @return current instance of builder
           */
          public PersonDtoBuilder tags(Consumer<HashSetBuilder<String>> tagsBuilderConsumer) {
            HashSetBuilder<String> builder = this.tags.isSet()
                ? new HashSetBuilder<String>(this.tags.value())
                : new HashSetBuilder<String>();
            tagsBuilderConsumer.accept(builder);
            this.tags = changedValue(builder.build());
            return this;
          }

          /**
           * Sets the value for <code>tags</code>.
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.tags(Set.of("example tags"));
           * }</pre>
           *
           * @param tags tags
           * @return current instance of builder
           */
          public PersonDtoBuilder tags(Set<String> tags) {
            this.tags = changedValue(tags);
            return this;
          }

          /**
           * Updates the current value of <code>tags</code> in place by applying the given operator, instead of reading it out,
           * changing it and setting it again. Useful for adjustments relative to the current value, e.g. trimming,
           * upper-casing, clamping or incrementing, and in combination with the <code>With</code> copy-and-modify flow. The
           * value must have been set before (directly or via an existing instance).
           * <p>
           * Generated from parameter in constructor
           * {@link PersonDto#PersonDto(String, int, Optional, List, Set, Map, AddressDto, List, LinkedList) PersonDto(String
           * name, int age, Optional<String> email, List<String> nicknames, Set<String> tags, Map<String, AddressDto> metadata,
           * AddressDto address, List<AddressDto> previousAddresses, LinkedList<String> phoneNumbers)}
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * builder.tags(Set.of("example tags")).tagsUpdate(TreeSet::new);
           * }</pre>
           *
           * @param tagsUpdater operator applied to the current value; its result becomes the new value
           * @return current instance of builder
           * @throws IllegalStateException if <code>tags</code> has not been set yet
           */
          public PersonDtoBuilder tagsUpdate(UnaryOperator<Set<String>> tagsUpdater) {
            if (!this.tags.isSet()) {
              throw new IllegalStateException("Cannot update 'tags' before it is set");
            }
            this.tags = changedValue(tagsUpdater.apply(this.tags.value()));
            return this;
          }

          /**
           * Conditionally applies builder modifications if the condition is true.
           *
           * @param condition the condition to evaluate
           * @param yesCondition the consumer to apply if condition is true
           * @return this builder instance
           */
          public PersonDtoBuilder conditional(BooleanSupplier condition, Consumer<PersonDtoBuilder> yesCondition) {
            return conditional(condition, yesCondition, null);
          }

          /**
           * Conditionally applies builder modifications based on a condition evaluation.
           *
           * @param condition the condition to evaluate
           * @param trueCase the consumer to apply if condition is true
           * @param falseCase the consumer to apply if condition is false (can be null)
           * @return this builder instance
           */
          public PersonDtoBuilder conditional(BooleanSupplier condition, Consumer<PersonDtoBuilder> trueCase,
              Consumer<PersonDtoBuilder> falseCase) {
            if (condition.getAsBoolean()) {
              trueCase.accept(this);
            } else if (falseCase != null) {
              falseCase.accept(this);
            }
            return this;
          }

          /**
           * Builds the configured DTO instance.
           *
           * <h4>Example:</h4>
           *
           * <pre>{@code
           * PersonDto result = builder.build();
           * }</pre>
           */
          @Override
          public PersonDto build() {
            assertRequiredFieldIsSet("age", this.age);
            assertNonNullIfSet("age", this.age);
            PersonDto result = new PersonDto(this.name.value(),
                this.age.value(),
                this.email.valueOr(Optional.empty()),
                this.nicknames.value(),
                this.tags.value(),
                this.metadata.value(),
                this.address.value(),
                this.previousAddresses.value(),
                this.phoneNumbers.value());
            return result;
          }

          /**
           * Ensures that the required field has been set on this builder.
           *
           * @param fieldName name of the field, used in the exception message
           * @param field the tracked value of the field
           * @throws IllegalStateException if the field has not been set
           */
          private static void assertRequiredFieldIsSet(String fieldName, TrackedValue<?> field) {
            if (!field.isSet()) {
              throw new IllegalStateException("Required field '" + fieldName + "' must be set before calling build()");
            }
          }

          /**
           * Ensures that a non-null field, if set, does not hold a {@code null} value.
           *
           * @param fieldName name of the field, used in the exception message
           * @param field the tracked value of the field
           * @throws IllegalStateException if the field is set to {@code null}
           */
          private static void assertNonNullIfSet(String fieldName, TrackedValue<?> field) {
            if (field.isSet() && field.value() == null) {
              throw new IllegalStateException("Field '" + fieldName + "' is marked as non-null but null value was provided");
            }
          }

          /**
           * Returns a string representation of this builder, including only fields that have been set.
           *
           * @return string representation of the builder
           */
          @Override
          public String toString() {
            return new ToStringBuilder(this, BuilderToStringStyle.INSTANCE).append("name", this.name)
                .append("age", this.age)
                .append("email", this.email)
                .append("nicknames", this.nicknames)
                .append("tags", this.tags)
                .append("metadata", this.metadata)
                .append("address", this.address)
                .append("previousAddresses", this.previousAddresses)
                .append("phoneNumbers", this.phoneNumbers)
                .toString();
          }

          /**
           * Interface that can be implemented by the DTO to provide fluent modification methods.
           */
          public interface With {
            /**
             * Initializes a builder from an instance of this class, using methods of this builder to change values and returns
             * the new built object.
             *
             * @param b the consumer to apply modifications
             * @return the modified instance
             */
            default PersonDto with(Consumer<PersonDtoBuilder> b) {
              PersonDtoBuilder builder;
              try {
                builder = new PersonDtoBuilder(PersonDto.class.cast(this));
              } catch (ClassCastException ex) {
                throw new IllegalArgumentException(
                    "The interface 'PersonDtoBuilder.With' should only be implemented by classes, which could be casted to 'PersonDto'",
                    ex);
              }
              b.accept(builder);
              return builder.build();
            }

            /**
             * Creates a builder initialized from this instance.
             *
             * @return a builder initialized with this instance's values
             */
            default PersonDtoBuilder with() {
              try {
                return new PersonDtoBuilder(PersonDto.class.cast(this));
              } catch (ClassCastException ex) {
                throw new IllegalArgumentException(
                    "The interface 'PersonDtoBuilder.With' should only be implemented by classes, which could be casted to 'PersonDto'",
                    ex);
              }
            }
          }
        }        """;
    String expectedCode = expectedCodePart1 + expectedCodePart2;

    ProcessorAsserts.assertNormalizedEquals(
        expectedCode,
        generatedCode,
        "Generated code does not match expected. This comprehensive test ensures all features "
            + "are correctly generated. If this fails after adding a new feature, the expectedCode "
            + "template MUST be updated to include the new feature!");
  }

  /**
   * Verifies that the direct setter is the last overload of its property name for every field.
   * Consumers that resolve overloaded builder methods last-wins (e.g. MapStruct's builder
   * detection) rely on this order to bind the plain setter.
   */
  @Test
  void directSetters_emittedAfterHelperOverloads() {
    Compilation compilation = compile(addressDto(), personDto());
    assertThat(compilation).succeeded();

    String generatedCode = loadGeneratedSource(compilation, "PersonDtoBuilder");

    assertDirectSetterEmittedLast(generatedCode, "name", "String ");
    assertDirectSetterEmittedLast(generatedCode, "age", "int ");
    assertDirectSetterEmittedLast(generatedCode, "email", "Optional<String> ");
    assertDirectSetterEmittedLast(generatedCode, "nicknames", "List<String> ");
    assertDirectSetterEmittedLast(generatedCode, "tags", "Set<String> ");
    assertDirectSetterEmittedLast(generatedCode, "metadata", "Map<String, AddressDto> ");
    assertDirectSetterEmittedLast(generatedCode, "address", "AddressDto ");
    assertDirectSetterEmittedLast(generatedCode, "previousAddresses", "List<AddressDto> ");
    assertDirectSetterEmittedLast(generatedCode, "phoneNumbers", "LinkedList<String> ");
  }

  private static void assertDirectSetterEmittedLast(
      String generatedCode, String property, String expectedParameterPrefix) {
    Pattern overloadPattern =
        Pattern.compile("public PersonDtoBuilder " + property + "\\(([^)]*)\\)");
    Matcher matcher = overloadPattern.matcher(generatedCode);
    int overloadCount = 0;
    String lastParameters = "";
    while (matcher.find()) {
      overloadCount++;
      lastParameters = matcher.group(1);
    }
    assertTrue(
        overloadCount > 1,
        "expected multiple '" + property + "' overloads, found " + overloadCount);
    assertTrue(
        lastParameters.startsWith(expectedParameterPrefix),
        "expected last '"
            + property
            + "' overload to be the direct setter ("
            + expectedParameterPrefix
            + "...), but was ("
            + lastParameters
            + ")");
  }

  private static JavaFileObject addressDto() {
    return ProcessorTestUtils.forSource(
        """
        package test;
        @org.javahelpers.simple.builders.core.annotations.SimpleBuilder
        public class AddressDto {
          private final String street;
          private final String city;
          public AddressDto(String street, String city) {
            this.street = street;
            this.city = city;
          }
          public String getStreet() { return street; }
          public String getCity() { return city; }
        }
        """);
  }

  private static JavaFileObject personDto() {
    return ProcessorTestUtils.forSource(
        """
        package test;
        import java.util.LinkedList;
        import java.util.List;
        import java.util.Set;
        import java.util.Map;
        import java.util.Optional;
        import org.javahelpers.simple.builders.core.annotations.SimpleBuilder;
        import org.javahelpers.simple.builders.core.annotations.Default;

        @SimpleBuilder
        public class PersonDto {
          private final String name;
          private final int age;
          private final Optional<String> email;
          private final List<String> nicknames;
          private final Set<String> tags;
          private final Map<String, AddressDto> metadata;
          private final AddressDto address;
          private final List<AddressDto> previousAddresses;
          private final LinkedList<String> phoneNumbers;

          public PersonDto(String name, int age,
                           @Default("Optional.empty()") Optional<String> email,
                           List<String> nicknames, Set<String> tags,
                           Map<String, AddressDto> metadata, AddressDto address,
                           List<AddressDto> previousAddresses,
                           LinkedList<String> phoneNumbers) {
            this.name = name;
            this.age = age;
            this.email = email;
            this.nicknames = nicknames;
            this.tags = tags;
            this.metadata = metadata;
            this.address = address;
            this.previousAddresses = previousAddresses;
            this.phoneNumbers = phoneNumbers;
          }

          public String getName() { return name; }
          public int getAge() { return age; }
          public Optional<String> getEmail() { return email; }
          public List<String> getNicknames() { return nicknames; }
          public Set<String> getTags() { return tags; }
          public Map<String, AddressDto> getMetadata() { return metadata; }
          public AddressDto getAddress() { return address; }
          public List<AddressDto> getPreviousAddresses() { return previousAddresses; }
          public LinkedList<String> getPhoneNumbers() { return phoneNumbers; }
        }
        """);
  }
}
