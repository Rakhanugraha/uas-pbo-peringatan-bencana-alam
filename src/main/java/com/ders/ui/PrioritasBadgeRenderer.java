package com.ders.ui;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

/** Render warna prioritas agar tingkat urgensi mudah dipindai. */
public class PrioritasBadgeRenderer extends DefaultTableCellRenderer {
    public PrioritasBadgeRenderer() { setHorizontalAlignment(SwingConstants.CENTER); setOpaque(true); }
    @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focus,int row,int column) {
        super.getTableCellRendererComponent(table,value,selected,focus,row,column);
        String text=value==null?"—":value.toString(); setText(text); setFont(getFont().deriveFont(Font.BOLD));
        Color background=switch(text) {
            case "KRITIS" -> new Color(211,67,67);
            case "TINGGI" -> new Color(237,139,47);
            case "SEDANG" -> new Color(243,204,76);
            case "RENDAH" -> new Color(104,178,117);
            default -> new Color(220,224,230);
        };
        setBackground(selected?table.getSelectionBackground():background);
        setForeground(selected?table.getSelectionForeground():(text.equals("SEDANG")||text.equals("—")?Color.DARK_GRAY:Color.WHITE));
        return this;
    }
}
