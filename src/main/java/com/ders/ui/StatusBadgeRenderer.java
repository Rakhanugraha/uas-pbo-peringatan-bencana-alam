package com.ders.ui;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class StatusBadgeRenderer extends JPanel implements TableCellRenderer {
    private final JLabel badge = UiSupport.badge("", UiSupport.MUTED, UiSupport.LIGHT);

    StatusBadgeRenderer() {
        super(new GridBagLayout());
        setOpaque(true);
        setBorder(new EmptyBorder(0, 8, 0, 8));
        add(badge);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                   boolean focused, int row, int column) {
        String text = value == null ? "—" : value.toString().replace('_', ' ');
        String key = text.toUpperCase();
        Color foreground;
        Color background;
        switch (key) {
            case "BARU", "TERVERIFIKASI", "BELUM DIBACA" -> {
                foreground = UiSupport.INFO;
                background = UiSupport.INFO_BG;
            }
            case "DALAM PENANGANAN", "DITANGANI", "WASPADA" -> {
                foreground = UiSupport.WARNING_TEXT;
                background = UiSupport.WARNING_BG;
            }
            case "SELESAI", "AKTIF", "TERSEDIA" -> {
                foreground = UiSupport.SUCCESS;
                background = UiSupport.SUCCESS_BG;
            }
            case "DITOLAK" -> {
                foreground = UiSupport.DANGER;
                background = UiSupport.DANGER_BG;
            }
            default -> {
                foreground = UiSupport.MUTED;
                background = UiSupport.LIGHT;
            }
        }
        badge.setText(text);
        badge.setForeground(foreground);
        badge.setBackground(background);
        Object hovered = table.getClientProperty("ders.hoverRow");
        boolean hover = hovered instanceof Integer hoverRow && hoverRow == row;
        setBackground(selected ? table.getSelectionBackground()
            : hover ? UiSupport.TABLE_HOVER : row % 2 == 0 ? UiSupport.WHITE : UiSupport.TABLE_ALT);
        return this;
    }
}
