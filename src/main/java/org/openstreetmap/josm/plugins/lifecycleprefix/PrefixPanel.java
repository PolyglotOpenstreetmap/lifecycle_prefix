// License: GPL. For details, see LICENSE file.
package org.openstreetmap.josm.plugins.lifecycleprefix;

import static org.openstreetmap.josm.tools.I18n.tr;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.util.Collection;
import java.util.Set;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;

import org.openstreetmap.josm.data.osm.OsmPrimitive;
import org.openstreetmap.josm.tools.GBC;

/** Lets the user choose a prefix, and shows in a table what it does to the tags. */
class PrefixPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final transient Collection<? extends OsmPrimitive> objects;
    private final transient Set<String> chosen;
    private final JComboBox<LifecyclePrefix> prefixes = new JComboBox<>(LifecyclePrefix.values());
    private final Model model = new Model();
    private transient PrefixChange change;

    PrefixPanel(Collection<? extends OsmPrimitive> objects, Set<String> chosen, LifecyclePrefix first) {
        super(new GridBagLayout());
        this.objects = objects;
        this.chosen = chosen;
        prefixes.setMaximumRowCount(LifecyclePrefix.values().length);
        prefixes.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                LifecyclePrefix p = (LifecyclePrefix) value;
                String text = p == LifecyclePrefix.NONE ? p.meaning() : p.text() + "  " + p.meaning();
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        // typing the start of a prefix chooses it
        prefixes.setKeySelectionManager((typed, items) -> {
            int size = items.getSize();
            int now = prefixes.getSelectedIndex();
            for (int i = 1; i <= size; i++) {
                int index = (now + i) % size;
                if (((LifecyclePrefix) items.getElementAt(index)).name().charAt(0) == Character.toUpperCase(typed)) {
                    return index;
                }
            }
            return -1;
        });
        prefixes.setSelectedItem(first);
        prefixes.addActionListener(e -> update());
        JLabel label = new JLabel(tr("New prefix:"));
        label.setLabelFor(prefixes);
        add(label, GBC.std().insets(0, 0, 8, 0));
        add(prefixes, GBC.eol().fill(GBC.HORIZONTAL));
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(false);
        table.setFillsViewportHeight(true);
        table.setRowSelectionAllowed(false);
        table.getTableHeader().setReorderingAllowed(false);
        table.setRowHeight(Math.max(table.getRowHeight(), getFontMetrics(table.getFont()).getHeight() + 4));
        int[] widths = {30, 170, 150, 190, 200};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(0).setMaxWidth(40);
        JScrollPane pane = new JScrollPane(table);
        pane.setPreferredSize(new Dimension(740, 240));
        add(pane, GBC.eol().fill().insets(0, 8, 0, 0));
        update();
    }

    private void update() {
        change = new PrefixChange(objects, prefix(), chosen);
        model.fireTableDataChanged();
    }

    LifecyclePrefix prefix() {
        return (LifecyclePrefix) prefixes.getSelectedItem();
    }

    PrefixChange change() {
        return change;
    }

    JComboBox<LifecyclePrefix> prefixes() {
        return prefixes;
    }

    private final class Model extends AbstractTableModel {
        private static final long serialVersionUID = 1L;

        @Override
        public int getRowCount() {
            return change == null ? 0 : change.rows().size();
        }

        @Override
        public int getColumnCount() {
            return 5;
        }

        @Override
        public String getColumnName(int column) {
            switch (column) {
            case 0: return "";
            case 1: return tr("Key now");
            case 2: return tr("Value");
            case 3: return tr("New key");
            default: return tr("Remark");
            }
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column == 0 ? Boolean.class : String.class;
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 0;
        }

        @Override
        public Object getValueAt(int rowIndex, int column) {
            PrefixChange.Row row = change.rows().get(rowIndex);
            switch (column) {
            case 0: return row.isTicked();
            case 1: return row.shownKey();
            case 2: return String.join(", ", row.values());
            case 3: return row.isTicked() ? change.shownNewKey(row) : "";
            default:
                Set<String> lost = change.overwritten(row);
                return lost.isEmpty() ? "" : tr("{0} is already there: {1}", row.newKey(), String.join(", ", lost));
            }
        }

        @Override
        public void setValueAt(Object value, int row, int column) {
            change.setTicked(change.rows().get(row), Boolean.TRUE.equals(value));
            fireTableRowsUpdated(0, getRowCount() - 1);
        }
    }
}
