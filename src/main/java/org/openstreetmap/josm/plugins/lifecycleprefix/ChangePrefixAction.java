// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.lifecycleprefix;

import static org.openstreetmap.josm.tools.I18n.tr;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import javax.swing.SwingUtilities;

import org.openstreetmap.josm.actions.JosmAction;
import org.openstreetmap.josm.command.Command;
import org.openstreetmap.josm.data.UndoRedoHandler;
import org.openstreetmap.josm.data.osm.DataSet;
import org.openstreetmap.josm.data.osm.OsmPrimitive;
import org.openstreetmap.josm.data.preferences.StringProperty;
import org.openstreetmap.josm.gui.ExtendedDialog;
import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.tools.Shortcut;

/** Asks for a lifecycle prefix and puts it on the keys of the selected objects. */
public class ChangePrefixAction extends JosmAction {
    private static final long serialVersionUID = 1L;
    private static final StringProperty LAST = new StringProperty("lifecycle_prefix.last-prefix", LifecyclePrefix.DISUSED.name());

    private final transient Supplier<Set<String>> chosenKeys;

    /** Creates the action for the menu, with its shortcut. */
    public ChangePrefixAction() {
        super(tr("Change lifecycle prefix…"), "lifecycle_prefix",
            tr("Add, change or remove prefixes such as disused: and demolished: on the tags of the selected objects."),
            Shortcut.registerShortcut("tools:lifecycle_prefix", tr("More tools: {0}", tr("Change lifecycle prefix")),
                KeyEvent.VK_X, Shortcut.ALT_SHIFT), true, "lifecycle_prefix/change", true);
        this.chosenKeys = Set::of;
    }

    /**
     * Creates the action for the menu of the tags panel.
     *
     * @param chosenKeys gives the keys that are selected in the panel
     */
    ChangePrefixAction(Supplier<Set<String>> chosenKeys) {
        super(tr("Change lifecycle prefix…"), "lifecycle_prefix",
            tr("Add, change or remove the prefix of the selected tags, such as disused: or demolished:."),
            null, false, null, true);
        this.chosenKeys = chosenKeys;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        DataSet ds = getLayerManager().getEditDataSet();
        if (ds == null || ds.isLocked()) {
            return;
        }
        List<OsmPrimitive> objects = ds.getSelected().stream().filter(o -> !o.isIncomplete() && o.isTagged())
            .collect(Collectors.toList());
        if (objects.isEmpty()) {
            return;
        }
        PrefixPanel panel = new PrefixPanel(objects, chosenKeys.get(), last());
        ExtendedDialog dialog = new ExtendedDialog(MainApplication.getMainFrame(), tr("Change lifecycle prefix"),
            tr("Change"), tr("Cancel"));
        dialog.setButtonIcons("ok", "cancel");
        dialog.setContent(panel, false);
        dialog.setDefaultButton(1);
        SwingUtilities.invokeLater(panel.prefixes()::requestFocusInWindow);
        if (dialog.showDialog().getValue() == 1) {
            LAST.put(panel.prefix().name().toLowerCase(Locale.ROOT));
            Command command = panel.change().command();
            if (command != null) {
                UndoRedoHandler.getInstance().add(command);
            }
        }
    }

    private static LifecyclePrefix last() {
        try {
            return LifecyclePrefix.valueOf(LAST.get().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return LifecyclePrefix.DISUSED;
        }
    }

    @Override
    protected void updateEnabledState() {
        updateEnabledStateOnCurrentSelection();
    }

    @Override
    protected void updateEnabledState(Collection<? extends OsmPrimitive> selection) {
        updateEnabledStateOnModifiableSelection(selection);
    }
}
