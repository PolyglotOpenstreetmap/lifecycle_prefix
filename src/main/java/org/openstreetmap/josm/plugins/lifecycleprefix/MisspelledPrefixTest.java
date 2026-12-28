// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.lifecycleprefix;

import static org.openstreetmap.josm.tools.I18n.marktr;
import static org.openstreetmap.josm.tools.I18n.tr;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.openstreetmap.josm.command.ChangePropertyCommand;
import org.openstreetmap.josm.data.osm.Node;
import org.openstreetmap.josm.data.osm.OsmPrimitive;
import org.openstreetmap.josm.data.osm.Relation;
import org.openstreetmap.josm.data.osm.Way;
import org.openstreetmap.josm.data.validation.Severity;
import org.openstreetmap.josm.data.validation.Test;
import org.openstreetmap.josm.data.validation.TestError;

/** Finds keys with a misspelled lifecycle prefix, such as demolised:building. */
public class MisspelledPrefixTest extends Test {

    /** The number of this warning. */
    static final int MISSPELLED_PREFIX = 52_500;

    /** Creates the test. */
    public MisspelledPrefixTest() {
        super(tr("Misspelled lifecycle prefixes"), tr("Finds keys such as demolised:building, and corrects them."));
    }

    @Override
    public void visit(Node n) {
        check(n);
    }

    @Override
    public void visit(Way w) {
        check(w);
    }

    @Override
    public void visit(Relation r) {
        check(r);
    }

    private void check(OsmPrimitive o) {
        o.keys().forEach(key -> LifecyclePrefix.correct(key).ifPresent(right -> {
            TestError.Builder error = TestError.builder(this, Severity.WARNING, MISSPELLED_PREFIX)
                .message(tr("Misspelled lifecycle prefix"), marktr("{0} is probably {1}"), key, right)
                .primitives(o);
            // a value that is there already is not for a fix to replace
            if (!o.hasKey(right) || o.get(right).equals(o.get(key))) {
                error.fix(() -> {
                    Map<String, String> tags = new HashMap<>();
                    tags.put(key, "");
                    tags.put(right, o.get(key));
                    return new ChangePropertyCommand(Collections.singleton(o), tags);
                });
            }
            errors.add(error.build());
        }));
    }
}
