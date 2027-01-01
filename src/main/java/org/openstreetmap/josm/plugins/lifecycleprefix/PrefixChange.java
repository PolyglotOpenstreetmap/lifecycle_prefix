// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.lifecycleprefix;

import static org.openstreetmap.josm.tools.I18n.tr;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.openstreetmap.josm.command.ChangePropertyCommand;
import org.openstreetmap.josm.command.Command;
import org.openstreetmap.josm.command.SequenceCommand;
import org.openstreetmap.josm.data.osm.OsmPrimitive;

/** What changes in the tags of some objects when they get another lifecycle prefix. */
public final class PrefixChange {

    /** These describe the place more than its use: a closed shop still has its building. */
    private static final Set<String> KEPT_IN_DISUSE = Set.of("building", "building:part", "historic", "landuse", "natural",
        "place", "boundary");

    /** One key that can change. */
    public static final class Row {
        private final String key;
        private final String newKey;
        private final Set<String> values;
        private final boolean isPair;
        private boolean ticked;

        Row(String key, String newKey, Set<String> values, boolean isPair) {
            this.key = key;
            this.newKey = newKey;
            this.values = values;
            this.isPair = isPair;
        }

        /**
         * Returns how the key is tagged now.
         *
         * @return the key, or the two tags that say the same
         */
        public String shownKey() {
            return isPair ? ConstructionTags.key(key).map(ConstructionTags::describe).orElse(key) : key;
        }

        /**
         * Returns the key as it is now.
         *
         * @return the key
         */
        public String key() {
            return key;
        }

        /**
         * Returns the key with the other prefix.
         *
         * @return the new key
         */
        public String newKey() {
            return newKey;
        }

        /**
         * Returns the values the objects have for the key.
         *
         * @return the values in alphabetical order
         */
        public Set<String> values() {
            return values;
        }

        /**
         * Returns whether the key is to change.
         *
         * @return true if it is
         */
        public boolean isTicked() {
            return ticked;
        }
    }

    /** The objects with their tags, all with a prefix where they have one. */
    private final Map<OsmPrimitive, Map<String, String>> objects = new LinkedHashMap<>();
    private final LifecyclePrefix prefix;
    private final List<Row> rows = new ArrayList<>();

    /**
     * Finds the keys that can change, and ticks those that probably should.
     *
     * @param objects the objects
     * @param prefix the prefix they are to get
     * @param chosen the keys the user has chosen; if there are none, the keys that tell what the objects are get ticks
     */
    public PrefixChange(Collection<? extends OsmPrimitive> objects, LifecyclePrefix prefix, Set<String> chosen) {
        objects.forEach(o -> this.objects.put(o, ConstructionTags.withPrefix(o.getKeys())));
        this.prefix = prefix;
        Set<String> wantedKeys = new HashSet<>(chosen);
        Set<String> pairs = new HashSet<>();
        for (OsmPrimitive o : objects) {
            ConstructionTags.pair(o.getKeys()).ifPresent(key -> {
                String prefixed = LifecyclePrefix.CONSTRUCTION.text() + key;
                pairs.add(prefixed);
                if (chosen.contains(key) || chosen.contains("construction")) {
                    wantedKeys.add(prefixed);
                }
            });
        }
        Set<String> keys = new TreeSet<>();
        this.objects.values().forEach(tags -> keys.addAll(tags.keySet()));
        for (String key : keys) {
            String newKey = prefix.text() + LifecyclePrefix.strip(key);
            boolean isTypeOfRelation = "type".equals(key);
            boolean isOtherWay = ConstructionTags.key(newKey).isPresent() && objects.stream().anyMatch(o -> o.hasKey(key));
            if ((!newKey.equals(key) || isOtherWay) && !isTypeOfRelation) {
                rows.add(new Row(key, newKey, having(key).stream().map(tags -> tags.get(key))
                    .collect(Collectors.toCollection(TreeSet::new)), pairs.contains(key)));
            }
        }
        rows.sort(Comparator.comparingInt((Row r) -> wantedKeys.contains(r.key) ? 0 : isAboutTheFeature(r.key) ? 1 : 2));
        for (Row row : rows) {
            boolean wanted = chosen.isEmpty() ? having(row.key).stream().allMatch(o -> isWanted(o, row.key))
                : wantedKeys.contains(row.key);
            // what would be lost is for the user to decide
            row.ticked = wanted && overwritten(row).isEmpty()
                && rows.stream().noneMatch(other -> other.ticked && clash(row, other));
        }
    }

    private static boolean isAboutTheFeature(String key) {
        return LifecyclePrefix.of(key) != LifecyclePrefix.NONE || LifecyclePrefix.isMainKey(key);
    }

    private boolean isWanted(Map<String, String> tags, String key) {
        if (LifecyclePrefix.of(key) != LifecyclePrefix.NONE) {
            return true;
        }
        if (!LifecyclePrefix.isMainKey(key) || "no".equals(tags.get(key))) {
            return false;
        }
        if (prefix.isGone()) {
            return true;
        }
        if (tags.keySet().stream().anyMatch(k -> LifecyclePrefix.of(k) != LifecyclePrefix.NONE)) {
            // the prefix that is there tells which part of the object this is about
            return false;
        }
        boolean outOfUse = prefix == LifecyclePrefix.DISUSED || prefix == LifecyclePrefix.ABANDONED || prefix == LifecyclePrefix.WAS;
        return !outOfUse || !KEPT_IN_DISUSE.contains(key)
            || tags.keySet().stream().noneMatch(k -> LifecyclePrefix.isMainKey(k) && !KEPT_IN_DISUSE.contains(k) && !"no".equals(tags.get(k)));
    }

    private List<Map<String, String>> having(String key) {
        return objects.values().stream().filter(tags -> tags.containsKey(key)).collect(Collectors.toList());
    }

    /** Returns whether an object would get two values for one key. */
    private boolean clash(Row a, Row b) {
        return a != b && a.newKey.equals(b.newKey)
            && having(a.key).stream().anyMatch(o -> o.containsKey(b.key) && !o.get(a.key).equals(o.get(b.key)));
    }

    /**
     * Returns the keys that can change.
     *
     * @return the rows; first those that tell what the objects are
     */
    public List<Row> rows() {
        return rows;
    }

    /**
     * Sets whether a key is to change. An object can have one value for a key, so this can take away another tick.
     *
     * @param row one of the rows
     * @param ticked whether it is to change
     */
    public void setTicked(Row row, boolean ticked) {
        row.ticked = ticked;
        if (ticked) {
            rows.stream().filter(other -> clash(row, other)).forEach(other -> other.ticked = false);
        }
    }

    /**
     * Returns the values that are lost if a key changes, because the new key is there already.
     *
     * @param row one of the rows
     * @return the values; empty if nothing is lost
     */
    public Set<String> overwritten(Row row) {
        if (row.key.equals(row.newKey) || rows.stream().anyMatch(other -> other.ticked && other.key.equals(row.newKey))) {
            return Set.of();
        }
        return having(row.key).stream().filter(o -> o.containsKey(row.newKey) && !o.get(row.newKey).equals(o.get(row.key)))
            .map(o -> o.get(row.newKey)).collect(Collectors.toCollection(TreeSet::new));
    }

    /** Returns the tags an object gets; old are its tags with prefixes. */
    private Map<String, String> tagsAfter(OsmPrimitive o, Map<String, String> old) {
        List<Row> own = rows.stream().filter(r -> r.ticked && old.containsKey(r.key)).collect(Collectors.toList());
        Map<String, String> tags = new TreeMap<>(o.getKeys());
        own.forEach(r -> ConstructionTags.remove(tags, r.key));
        own.forEach(r -> ConstructionTags.put(tags, r.newKey, old.get(r.key)));
        return tags;
    }

    /**
     * Returns how a key with a tick is going to be tagged.
     *
     * @param row one of the rows
     * @return the new key, or the two tags that say the same
     */
    public String shownNewKey(Row row) {
        return ConstructionTags.key(row.newKey).filter(key -> objects.entrySet().stream()
            .noneMatch(e -> e.getValue().containsKey(row.key) && tagsAfter(e.getKey(), e.getValue()).containsKey(row.newKey)))
            .map(ConstructionTags::describe).orElse(row.newKey);
    }

    /**
     * Returns the command that changes the keys with a tick.
     *
     * @return the command, or null if nothing changes
     */
    public Command command() {
        Map<Map<String, String>, List<OsmPrimitive>> changes = new LinkedHashMap<>();
        objects.forEach((o, old) -> {
            Map<String, String> now = o.getKeys();
            Map<String, String> wanted = tagsAfter(o, old);
            Map<String, String> tags = new LinkedHashMap<>();
            now.keySet().stream().filter(key -> !wanted.containsKey(key)).forEach(key -> tags.put(key, ""));
            wanted.forEach((key, value) -> {
                if (!value.equals(now.get(key))) {
                    tags.put(key, value);
                }
            });
            if (!tags.isEmpty()) {
                changes.computeIfAbsent(tags, t -> new ArrayList<>()).add(o);
            }
        });
        if (changes.isEmpty()) {
            return null;
        }
        List<Command> commands = new ArrayList<>();
        changes.forEach((tags, some) -> commands.add(new ChangePropertyCommand(some, tags)));
        return new SequenceCommand(prefix == LifecyclePrefix.NONE ? tr("Remove lifecycle prefix")
            : tr("Change lifecycle prefix to {0}", prefix.text()), commands);
    }
}
