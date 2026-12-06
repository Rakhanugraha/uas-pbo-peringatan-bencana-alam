package com.ders.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

final class OccupancyBadgeRenderer extends JPanel implements TableCellRenderer {
    private final JLabel badge = UiSupport.badge("", UiSupport.MUTED, UiSupport.LIGHT);

    OccupancyBadgeRenderer() {
        super(new GridBagLayout());
        setOpaque(true);
        setBorder(new EmptyBorder(0, 8, 0, 8));
        add(badge);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                   boolean focused, int row, int column) {
        int occupied = value instanceof Number number ? number.intValue() : 0;
        Object capacityValue = table.getValueAt(row, 3);
        int capacity = capacityValue instanceof Number number ? number.intValue() : 0;
        double ratio = capacity <= 0 ? 0 : (double) occupied / capacity;
        Color foreground = ratio > 0.9 ? UiSupport.DANGER
            : ratio >= 0.7 ? UiSupport.WARNING_TEXT : UiSupport.SUCCESS;
        Color background = ratio > 0.9 ? UiSupport.DANGER_BG
            : ratio >= 0.7 ? UiSupport.WARNING_BG : UiSupport.SUCCESS_BG;

        badge.setText(value == null ? "—" : occupied + "/" + capacity);
        badge.setForeground(foreground);
        badge.setBackground(background);
        Object hovered = table.getClientProperty("ders.hoverRow");
        boolean hover = hovered instanceof Integer hoverRow && hoverRow == row;
        setBackground(selected ? table.getSelectionBackground()
            : hover ? UiSupport.TABLE_HOVER : row % 2 == 0 ? UiSupport.WHITE : UiSupport.TABLE_ALT);
        return this;
    }
}
