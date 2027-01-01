// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.lifecycleprefix;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The other way to tag what is being built: railway=construction and construction=tram, for construction:railway=tram.
 * For these keys the validator of JOSM asks for it.
 */
final class ConstructionTags {

    private static final String CONSTRUCTION = "construction";
    private static final List<String> KEYS = List.of("building", "highway", "landuse", "railway");
    /** These do not tell what it is going to be. */
    private static final Set<String> NO_KIND = Set.of("yes", "minor", "no");

    /** Only has static methods. */
    private ConstructionTags() {
    }

    /**
     * Returns the key that is tagged with two tags if it is being built.
     *
     * @param prefixed a key with its prefix, such as construction:railway
     * @return the key without prefix; empty if the prefix is the way to tag it
     */
    static Optional<String> key(String prefixed) {
        return KEYS.stream().filter(key -> prefixed.equals(prefixed(key))).findFirst();
    }

    private static String prefixed(String key) {
        return LifecyclePrefix.CONSTRUCTION.text() + key;
    }

    /**
     * Returns how the two tags are shown.
     *
     * @param key a key without prefix
     * @return text such as railway=construction + construction
     */
    static String describe(String key) {
        return key + "=construction + construction";
    }

    /**
     * Returns the key of an object that has the two tags.
     *
     * @param tags the tags of the object
     * @return the key without prefix; empty if it does not have them, or if they contradict other tags
     */
    static Optional<String> pair(Map<String, String> tags) {
        String kind = tags.get(CONSTRUCTION);
        List<String> built = KEYS.stream().filter(key -> CONSTRUCTION.equals(tags.get(key))).collect(Collectors.toList());
        return kind == null || NO_KIND.contains(kind) || built.size() != 1 ? Optional.empty()
            : Optional.of(built.get(0)).filter(key -> kind.equals(tags.getOrDefault(prefixed(key), kind)));
    }

    /**
     * Returns the tags with a prefix instead of the two tags.
     *
     * @param tags the tags of an object
     * @return the same tags, or a copy with construction:railway instead of the two
     */
    static Map<String, String> withPrefix(Map<String, String> tags) {
        return pair(tags).map(key -> {
            Map<String, String> result = new TreeMap<>(tags);
            result.remove(key);
            result.put(prefixed(key), result.remove(CONSTRUCTION));
            return result;
        }).orElse(tags);
    }

    /**
     * Takes away a key with its prefix, and the two tags if they say the same.
     *
     * @param tags the tags of an object; changed in place
     * @param prefixed the key
     */
    static void remove(Map<String, String> tags, String prefixed) {
        pair(tags).filter(key -> prefixed.equals(prefixed(key))).ifPresent(key -> {
            tags.remove(key);
            tags.remove(CONSTRUCTION);
        });
        tags.remove(prefixed);
    }

    /**
     * Adds a key with its prefix, as two tags if that is the way to tag it and nothing is in the way.
     *
     * @param tags the tags of an object; changed in place
     * @param prefixed the key
     * @param value the value
     */
    static void put(Map<String, String> tags, String prefixed, String value) {
        Optional<String> key = key(prefixed)
            .filter(k -> !tags.containsKey(k) || CONSTRUCTION.equals(tags.get(k)))
            .filter(k -> !NO_KIND.contains(value))
            // construction=railway only repeats the key, so nothing is lost
            .filter(k -> List.of(value, k).contains(tags.getOrDefault(CONSTRUCTION, value)));
        if (key.isPresent()) {
            tags.put(key.get(), CONSTRUCTION);
            tags.put(CONSTRUCTION, value);
            tags.remove(prefixed);
        } else {
            tags.put(prefixed, value);
        }
    }
}
