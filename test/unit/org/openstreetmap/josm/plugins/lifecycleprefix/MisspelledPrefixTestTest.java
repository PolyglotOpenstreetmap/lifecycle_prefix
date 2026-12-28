// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.lifecycleprefix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.openstreetmap.josm.data.coor.LatLon;
import org.openstreetmap.josm.data.osm.DataSet;
import org.openstreetmap.josm.data.osm.Node;
import org.openstreetmap.josm.data.validation.TestError;

/** Tests the validator check. */
class MisspelledPrefixTestTest {

    private static List<TestError> check(Node n, Map<String, String> tags) {
        n.setKeys(tags);
        new DataSet().addPrimitive(n);
        MisspelledPrefixTest test = new MisspelledPrefixTest();
        test.visit(n);
        return test.getErrors();
    }

    @Test
    void correctsTheKey() {
        Node n = new Node(new LatLon(50, 4));
        List<TestError> errors = check(n, Map.of("demolised:building", "yes", "name", "A"));
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).isFixable());
        errors.get(0).getFix().executeCommand();
        assertEquals(Map.of("demolished:building", "yes", "name", "A"), n.getKeys());
    }

    @Test
    void doesNotReplaceAnotherValue() {
        List<TestError> errors = check(new Node(new LatLon(50, 4)), Map.of("dissused:shop", "books", "disused:shop", "bakery"));
        assertEquals(1, errors.size());
        assertFalse(errors.get(0).isFixable());
    }

    @Test
    void acceptsGoodPrefixes() {
        assertTrue(check(new Node(new LatLon(50, 4)), Map.of("disused:shop", "bakery", "building", "yes")).isEmpty());
    }
}
