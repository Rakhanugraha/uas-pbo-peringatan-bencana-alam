package com.ders.ui;

import com.ders.exception.DersException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.function.Supplier;

/** Komponen bantu untuk gaya dan penanganan exception Swing yang konsisten. */
final class UiSupport {
    static final Color NAVY = new Color(16, 42, 67);
    static final Color BLUE = new Color(37, 99, 235);
    static final Color TEAL = new Color(20, 184, 166);
    static final Color LIGHT = new Color(243, 247, 251);
    static final Color TEXT = new Color(31, 48, 69);
    static final Color MUTED = new Color(105, 123, 145);
    static final Color BORDER = new Color(222, 231, 240);
    static final Color WHITE = Color.WHITE;
    static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font SEMIBOLD_FONT = new Font("Segoe UI Semibold", Font.PLAIN, 13);

    private UiSupport() { }

    static JPanel panel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(20, 22, 20, 22));
        panel.setBackground(LIGHT);
        return panel;
    }

    static JPanel card() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            new EmptyBorder(16, 18, 16, 18)
        ));
        return panel;
    }

    static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 24));
        label.setForeground(TEXT);
        return label;
    }

    static JLabel subtitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(BODY_FONT);
        label.setForeground(MUTED);
        return label;
    }

    static JButton button(String text) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        button.setBackground(BLUE);
        button.setForeground(WHITE);
        button.setFont(SEMIBOLD_FONT);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        return button;
    }

    static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        button.setBackground(WHITE);
        button.setForeground(NAVY);
        button.setFont(SEMIBOLD_FONT);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(9, 15, 9, 15)
        ));
        return button;
    }

    static void styleInput(JComponent component) {
        component.setFont(BODY_FONT);
        component.setForeground(TEXT);
        component.setBackground(WHITE);
        component.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        Dimension size = component.getPreferredSize();
        component.setPreferredSize(new Dimension(size.width, 40));
    }

    static void styleTable(JTable table) {
        table.setFont(BODY_FONT);
        table.setForeground(TEXT);
        table.setBackground(WHITE);
        table.setSelectionBackground(new Color(225, 238, 255));
        table.setSelectionForeground(TEXT);
        table.setGridColor(new Color(235, 240, 246));
        table.setRowHeight(38);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setAutoCreateRowSorter(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(SEMIBOLD_FONT);
        header.setForeground(MUTED);
        header.setBackground(new Color(248, 250, 253));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
        header.setReorderingAllowed(false);
    }

    static void error(Component parent, Exception ex) {
        String message = ex instanceof DersException ? ex.getMessage() : "Terjadi kesalahan: " + ex.getMessage();
        JOptionPane.showMessageDialog(parent, message, "DERS - Informasi", JOptionPane.ERROR_MESSAGE);
    }

    static void error(Component parent, Supplier<?> action) {
        try {
            action.get();
        } catch (Exception ex) {
            error(parent, ex);
        }
    }

    static JTable table(Object[][] rows, Object[] headers) {
        JTable table = new JTable(rows, headers);
        styleTable(table);
        return table;
    }

    static JScrollPane scroll(JTable table) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createLineBorder(BORDER));
        pane.getViewport().setBackground(WHITE);
        return pane;
    }

    static int selectedId(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) return -1;
        Object value = table.getValueAt(row, 0);
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    static String input(Component parent, String label, String initial) {
        Object result = JOptionPane.showInputDialog(parent, label, "DERS", JOptionPane.PLAIN_MESSAGE, null, null, initial);
        return result == null ? null : result.toString().trim();
    }
}
