// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.lifecycleprefix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.openstreetmap.josm.command.Command;
import org.openstreetmap.josm.data.coor.LatLon;
import org.openstreetmap.josm.data.osm.DataSet;
import org.openstreetmap.josm.data.osm.Node;
import org.openstreetmap.josm.data.osm.OsmPrimitive;
import org.openstreetmap.josm.data.osm.Relation;

/** Tests which keys change, and the command that does it. */
class PrefixChangeTest {

    private final DataSet ds = new DataSet();

    private Node node(Map<String, String> tags) {
        Node n = new Node(new LatLon(50, 4));
        n.setKeys(tags);
        ds.addPrimitive(n);
        return n;
    }

    private static Set<String> ticked(PrefixChange change) {
        return change.rows().stream().filter(PrefixChange.Row::isTicked).map(PrefixChange.Row::key).collect(Collectors.toSet());
    }

    private static PrefixChange change(LifecyclePrefix prefix, OsmPrimitive... objects) {
        return new PrefixChange(List.of(objects), prefix, Set.of());
    }

    private static PrefixChange.Row row(PrefixChange change, String key) {
        return change.rows().stream().filter(r -> r.key().equals(key)).findFirst().orElseThrow();
    }

    @Test
    void addsChangesAndRemovesAPrefix() {
        Node n = node(Map.of("building", "yes", "name", "Old mill", "addr:street", "Mill Street"));
        Command add = change(LifecyclePrefix.PLANNED, n).command();
        add.executeCommand();
        assertEquals(Map.of("planned:building", "yes", "name", "Old mill", "addr:street", "Mill Street"), n.getKeys());
        change(LifecyclePrefix.CONSTRUCTION, n).command().executeCommand();
        assertEquals("yes", n.get("construction:building"));
        assertFalse(n.hasKey("planned:building"));
        change(LifecyclePrefix.NONE, n).command().executeCommand();
        assertEquals(Map.of("building", "yes", "name", "Old mill", "addr:street", "Mill Street"), n.getKeys());
        assertNull(change(LifecyclePrefix.NONE, n).command());
    }

    @Test
    void undoRestoresTheTags() {
        Map<String, String> before = Map.of("shop", "bakery", "disused:amenity", "cafe");
        Node n = node(before);
        Command command = change(LifecyclePrefix.RAZED, n).command();
        command.executeCommand();
        assertEquals(Map.of("razed:shop", "bakery", "razed:amenity", "cafe"), n.getKeys());
        command.undoCommand();
        assertEquals(before, n.getKeys());
    }

    @Test
    void aClosedShopKeepsItsBuildingButADemolishedOneDoesNot() {
        Node n = node(Map.of("building", "retail", "shop", "bakery", "name", "Bread"));
        assertEquals(Set.of("shop"), ticked(change(LifecyclePrefix.DISUSED, n)));
        assertEquals(Set.of("shop", "building"), ticked(change(LifecyclePrefix.DEMOLISHED, n)));
        assertEquals(Set.of("building"), ticked(change(LifecyclePrefix.DISUSED, node(Map.of("building", "barn")))));
    }

    @Test
    void thePrefixThatIsThereTellsWhichPartItIsAbout() {
        Node n = node(Map.of("building", "retail", "disused:shop", "bakery"));
        assertEquals(Set.of("disused:shop"), ticked(change(LifecyclePrefix.ABANDONED, n)));
        assertEquals(Set.of("disused:shop", "building"), ticked(change(LifecyclePrefix.DEMOLISHED, n)));
        assertEquals(Set.of("disused:shop"), ticked(change(LifecyclePrefix.NONE, n)));
    }

    @Test
    void doesNotOverwriteWithoutBeingAsked() {
        Node n = node(Map.of("shop", "books", "disused:shop", "bakery"));
        PrefixChange change = change(LifecyclePrefix.NONE, n);
        PrefixChange.Row row = row(change, "disused:shop");
        assertFalse(row.isTicked());
        assertEquals(Set.of("books"), change.overwritten(row));
        assertNull(change.command());
        change.setTicked(row, true);
        change.command().executeCommand();
        assertEquals(Map.of("shop", "bakery"), n.getKeys());
    }

    @Test
    void oneObjectGetsOneValueForAKey() {
        Node n = node(Map.of("disused:shop", "bakery", "shop", "books"));
        PrefixChange change = change(LifecyclePrefix.DEMOLISHED, n);
        assertEquals(1, ticked(change).size());
        change.setTicked(row(change, "shop"), true);
        assertEquals(Set.of("shop"), ticked(change));
        change.setTicked(row(change, "disused:shop"), true);
        assertEquals(Set.of("disused:shop"), ticked(change));
        // two objects do not get in each other's way
        assertEquals(Set.of("disused:shop", "shop"), ticked(change(LifecyclePrefix.DEMOLISHED,
            node(Map.of("disused:shop", "bakery")), node(Map.of("shop", "books")))));
    }

    @Test
    void changesTheChosenKeysOfAllObjects() {
        Node a = node(Map.of("building", "yes", "name", "A"));
        Node b = node(Map.of("building", "barn", "name", "B"));
        PrefixChange change = new PrefixChange(List.of(a, b), LifecyclePrefix.REMOVED, Set.of("name"));
        assertEquals(Set.of("name"), ticked(change));
        assertEquals("name", change.rows().get(0).key());
        change.setTicked(row(change, "building"), true);
        change.command().executeCommand();
        assertEquals(Map.of("removed:building", "yes", "removed:name", "A"), a.getKeys());
        assertEquals(Map.of("removed:building", "barn", "removed:name", "B"), b.getKeys());
    }

    @Test
    void theTypeOfARelationStays() {
        Relation r = new Relation();
        r.setKeys(Map.of("type", "multipolygon", "building", "yes"));
        ds.addPrimitive(r);
        PrefixChange change = change(LifecyclePrefix.DEMOLISHED, r);
        assertTrue(change.rows().stream().noneMatch(row -> "type".equals(row.key())));
        change.command().executeCommand();
        assertEquals(Map.of("type", "multipolygon", "demolished:building", "yes"), r.getKeys());
    }
}
