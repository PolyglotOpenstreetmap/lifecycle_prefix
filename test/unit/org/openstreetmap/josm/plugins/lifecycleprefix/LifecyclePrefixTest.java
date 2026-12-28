// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.lifecycleprefix;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests what is a prefix, and what is a misspelled one. */
class LifecyclePrefixTest {

    @Test
    void findsAndStripsPrefixes() {
        assertEquals(LifecyclePrefix.DISUSED, LifecyclePrefix.of("disused:shop"));
        assertEquals(LifecyclePrefix.NONE, LifecyclePrefix.of("addr:street"));
        assertEquals(LifecyclePrefix.NONE, LifecyclePrefix.of("disused"));
        assertEquals(LifecyclePrefix.NONE, LifecyclePrefix.of("construction:date"));
        assertEquals("building:part", LifecyclePrefix.strip("abandoned:disused:building:part"));
        assertEquals("addr:street", LifecyclePrefix.strip("addr:street"));
    }

    @ParameterizedTest
    @CsvSource({"demolised:building, demolished:building", "abandonned:railway, abandoned:railway",
        "dissused:shop, disused:shop", "Disused:shop, disused:shop", "demolsihed:building:part, demolished:building:part",
        "planed:highway, planned:highway", "Was:shop, was:shop", "raized:building, razed:building"})
    void correctsMisspelledPrefixes(String key, String right) {
        assertEquals(right, LifecyclePrefix.correct(key).orElse(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"disused:shop", "building:levels", "addr:place", "old:shop", "gas:shop", "name:etymology",
        "demolised", "demolised:colour", "historic:building", "closed:amenity", "unused:building", "shop", "disused:date"})
    void leavesOtherKeysAlone(String key) {
        assertEquals(null, LifecyclePrefix.correct(key).orElse(null));
    }
}
