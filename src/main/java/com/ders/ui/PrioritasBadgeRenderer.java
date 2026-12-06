package com.ders.ui;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Render warna prioritas agar tingkat urgensi mudah dipindai. */
public class PrioritasBadgeRenderer extends DefaultTableCellRenderer {
    private final JPanel cell = new JPanel(new GridBagLayout());
    private final JLabel badge = UiSupport.badge("", UiSupport.MUTED, UiSupport.LIGHT);

    public PrioritasBadgeRenderer() {
        setHorizontalAlignment(SwingConstants.CENTER);
        setOpaque(true);
        cell.setOpaque(true);
        cell.setBorder(new EmptyBorder(0, 8, 0, 8));
        cell.add(badge);
    }

    @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focus,int row,int column) {
        super.getTableCellRendererComponent(table,value,selected,focus,row,column);
        String text=value==null?"Belum dinilai":value.toString();
        Color foreground=switch(text) {
            case "KRITIS" -> UiSupport.DANGER;
            case "TINGGI" -> UiSupport.WARNING_TEXT;
            case "SEDANG" -> UiSupport.INFO;
            case "RENDAH" -> UiSupport.SUCCESS;
            default -> UiSupport.MUTED;
        };
        Color background=switch(text) {
            case "KRITIS" -> UiSupport.DANGER_BG;
            case "TINGGI" -> UiSupport.WARNING_BG;
            case "SEDANG" -> UiSupport.INFO_BG;
            case "RENDAH" -> UiSupport.SUCCESS_BG;
            default -> UiSupport.LIGHT;
        };
        badge.setText(text);
        badge.setForeground(foreground);
        badge.setBackground(background);
        Object hovered=table.getClientProperty("ders.hoverRow");
        boolean hover=hovered instanceof Integer hoverRow&&hoverRow==row;
        cell.setBackground(selected?table.getSelectionBackground()
            :hover?UiSupport.TABLE_HOVER:row%2==0?UiSupport.WHITE:UiSupport.TABLE_ALT);
        return cell;
    }
}
