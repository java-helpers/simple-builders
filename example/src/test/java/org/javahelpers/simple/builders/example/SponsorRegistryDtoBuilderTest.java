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

package org.javahelpers.simple.builders.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class SponsorRegistryDtoBuilderTest {

  @Test
  void addToSponsorsAddsEntries() {
    SponsorDto direct = SponsorDtoBuilder.create().name("Direct").build();

    SponsorRegistryDto registry =
        SponsorRegistryDtoBuilder.create()
            .sponsors(Map.of("existing", direct))
            .addToSponsors("consumer", sponsor -> sponsor.name("Consumer"))
            .addToSponsors("direct", direct)
            .build();

    assertEquals(3, registry.getSponsors().size());
    assertEquals("Consumer", registry.getSponsors().get("consumer").getName());
    assertEquals(direct, registry.getSponsors().get("direct"));
    assertEquals(direct, registry.getSponsors().get("existing"));
  }

  @Test
  void addToSponsorsReplacesDuplicateKeys() {
    SponsorRegistryDto registry =
        SponsorRegistryDtoBuilder.create()
            .addToSponsors("key", sponsor -> sponsor.name("First"))
            .addToSponsors("key", sponsor -> sponsor.name("Replacement"))
            .build();

    assertEquals(1, registry.getSponsors().size());
    assertEquals("Replacement", registry.getSponsors().get("key").getName());
  }

  @Test
  void addToSponsorsPassesNullsToBackingMap() {
    SponsorRegistryDto registry =
        SponsorRegistryDtoBuilder.create().addToSponsors(null, (SponsorDto) null).build();

    assertTrue(registry.getSponsors().containsKey(null));
    assertNull(registry.getSponsors().get(null));
  }
}
