// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.lifecycleprefix;

import java.util.Set;
import java.util.TreeSet;

import org.openstreetmap.josm.data.validation.OsmValidator;
import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.gui.MainMenu;
import org.openstreetmap.josm.gui.MapFrame;
import org.openstreetmap.josm.gui.dialogs.properties.PropertiesDialog;
import org.openstreetmap.josm.plugins.Plugin;
import org.openstreetmap.josm.plugins.PluginInformation;

/** Changes the lifecycle prefixes of keys. */
public class LifecyclePrefixPlugin extends Plugin {

    /**
     * Starts the plugin.
     *
     * @param info what JOSM knows of the plugin
     */
    public LifecyclePrefixPlugin(PluginInformation info) {
        super(info);
        MainMenu.add(MainApplication.getMenu().moreToolsMenu, new ChangePrefixAction());
        OsmValidator.addTest(MisspelledPrefixTest.class);
        addToTagsPanel(MainApplication.getMap());
    }

    @Override
    public void mapFrameInitialized(MapFrame oldFrame, MapFrame newFrame) {
        addToTagsPanel(newFrame);
    }

    private static void addToTagsPanel(MapFrame map) {
        // each map frame has a tags panel of its own
        if (map != null && map.propertiesDialog != null) {
            PropertiesDialog panel = map.propertiesDialog;
            panel.getPropertyPopupMenuHandler().addAction(new ChangePrefixAction(() -> selectedKeys(panel)));
        }
    }

    private static Set<String> selectedKeys(PropertiesDialog panel) {
        Set<String> keys = new TreeSet<>();
        panel.visitSelectedProperties((primitive, key, value) -> keys.add(key));
        return keys;
    }
}
