// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.lifecycleprefix;

import static org.openstreetmap.josm.tools.I18n.marktr;
import static org.openstreetmap.josm.tools.I18n.tr;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.openstreetmap.josm.tools.Utils;

/** The prefixes that tell in which stage of its life a feature is. */
public enum LifecyclePrefix {
    /** No prefix: the feature is there and in use. */
    NONE(marktr("no prefix: it is there and in use")),
    /** Somebody has the idea to build it. */
    PROPOSED(marktr("somebody wants it, but it may never be built")),
    /** It is going to be built. */
    PLANNED(marktr("it is going to be built")),
    /** It is being built. */
    CONSTRUCTION(marktr("it is being built")),
    /** Not in use, but it can be used again. */
    DISUSED(marktr("not in use, but it can easily be used again")),
    /** Not in use, and falling into disrepair. */
    ABANDONED(marktr("not in use for long, and falling apart")),
    /** Only ruins are left. */
    RUINS(marktr("only ruins are left")),
    /** Taken down. */
    DEMOLISHED(marktr("taken down")),
    /** Taken down, and nothing can be seen of it. */
    RAZED(marktr("taken down, nothing is left to see")),
    /** Taken away. */
    REMOVED(marktr("taken away")),
    /** Destroyed, for example by a fire or a flood. */
    DESTROYED(marktr("destroyed, for example by a fire or a flood")),
    /** It was that before. */
    WAS(marktr("it was this before"));

    /** What can follow a prefix without being a tag of the feature. */
    private static final Set<String> NO_KEYS = Set.of("date", "start_date", "end_date", "year", "note");

    /** The keys that tell what a feature is. */
    private static final Set<String> MAIN_KEYS = Set.of("advertising", "aerialway", "aeroway", "amenity", "attraction",
        "barrier", "boundary", "bridge:support", "building", "building:part", "club", "craft", "emergency", "entrance",
        "golf", "healthcare", "highway", "historic", "information", "junction", "landuse", "leisure", "man_made",
        "military", "natural", "office", "piste:type", "place", "playground", "power", "public_transport", "railway",
        "route", "shop", "telecom", "tourism", "traffic_calming", "traffic_sign", "waterway");

    private final String meaning;

    LifecyclePrefix(String meaning) {
        this.meaning = meaning;
    }

    /**
     * Returns the prefix as it is in a key.
     *
     * @return the prefix with its colon; empty for {@link #NONE}
     */
    public String text() {
        return this == NONE ? "" : name().toLowerCase(Locale.ROOT) + ':';
    }

    /**
     * Returns what the prefix means.
     *
     * @return the translated meaning
     */
    public String meaning() {
        return tr(meaning);
    }

    /**
     * Returns whether nothing is left of a feature with this prefix.
     *
     * @return true if all it was is gone
     */
    public boolean isGone() {
        return this == DEMOLISHED || this == RAZED || this == REMOVED || this == DESTROYED;
    }

    /**
     * Returns the prefix a key starts with.
     *
     * @param key a key
     * @return the prefix, or {@link #NONE}
     */
    public static LifecyclePrefix of(String key) {
        int colon = key.indexOf(':');
        if (colon < 0 || colon == key.length() - 1 || NO_KEYS.contains(key.substring(colon + 1))) {
            return NONE;
        }
        String start = key.substring(0, colon + 1);
        return Arrays.stream(values()).filter(p -> p != NONE && p.text().equals(start)).findFirst().orElse(NONE);
    }

    /**
     * Returns a key without its lifecycle prefix, also if it has more than one.
     *
     * @param key a key
     * @return the rest of the key
     */
    public static String strip(String key) {
        String rest = key;
        for (LifecyclePrefix p = of(rest); p != NONE; p = of(rest)) {
            rest = rest.substring(p.text().length());
        }
        return rest;
    }

    /**
     * Returns whether a key tells what a feature is, such as building or shop.
     *
     * @param key a key without prefix
     * @return true for such a key
     */
    public static boolean isMainKey(String key) {
        return MAIN_KEYS.contains(key);
    }

    /**
     * Returns the key somebody meant, if its prefix is misspelled.
     *
     * @param key a key
     * @return the key with the right prefix; empty if there is nothing wrong
     */
    public static Optional<String> correct(String key) {
        int colon = key.indexOf(':');
        if (colon < 0 || of(key) != NONE || !isMainKey(strip(key.substring(colon + 1)))) {
            return Optional.empty();
        }
        String start = key.substring(0, colon).trim().toLowerCase(Locale.ROOT);
        String best = null;
        // in a short word, two other letters make another word
        int least = start.length() < 7 ? 2 : 3;
        for (LifecyclePrefix p : values()) {
            String word = p.name().toLowerCase(Locale.ROOT);
            int distance = Utils.getLevenshteinDistance(start, word);
            if (distance < least && (distance == 0 || p != NONE && p != WAS)) {
                least = distance;
                best = word;
            }
        }
        return Optional.ofNullable(best).map(word -> word + key.substring(colon));
    }
}
