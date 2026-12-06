package com.ders.ui;

import com.ders.exception.DersException;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.Locale;
import java.util.function.Supplier;

/** Komponen bantu untuk gaya dan penanganan exception Swing yang konsisten. */
final class UiSupport {
    static final Color NAVY = new Color(16, 42, 67);
    static final Color BLUE = new Color(37, 99, 235);
    static final Color DANGER = new Color(220, 38, 38);
    static final Color DANGER_BG = new Color(254, 226, 226);
    static final Color WARNING = new Color(245, 158, 11);
    static final Color WARNING_BG = new Color(254, 243, 199);
    static final Color SUCCESS = new Color(22, 163, 74);
    static final Color SUCCESS_BG = new Color(220, 252, 231);
    static final Color INFO = BLUE;
    static final Color INFO_BG = new Color(219, 234, 254);
    static final Color WARNING_TEXT = new Color(146, 64, 14);
    static final Color TEAL = new Color(20, 184, 166);
    static final Color LIGHT = new Color(243, 247, 251);
    static final Color TEXT = new Color(31, 48, 69);
    static final Color MUTED = new Color(105, 123, 145);
    static final Color BORDER = new Color(222, 231, 240);
    static final Color TABLE_HEADER = new Color(238, 243, 249);
    static final Color TABLE_ALT = new Color(248, 250, 253);
    static final Color TABLE_HOVER = new Color(239, 246, 255);
    static final Color TABLE_SELECTED = new Color(225, 238, 255);
    static final Color TABLE_GRID = new Color(235, 240, 246);
    static final Color DISABLED_BG = new Color(229, 231, 235);
    static final Color DISABLED_TEXT = new Color(75, 85, 99);
    static final Color WHITE = Color.WHITE;
    static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font SEMIBOLD_FONT = new Font("Segoe UI Semibold", Font.PLAIN, 13);

    private enum TableColumnType {
        TEXT(SwingConstants.LEFT),
        BADGE(SwingConstants.CENTER),
        NUMBER(SwingConstants.CENTER),
        CENTERED(SwingConstants.CENTER);

        private final int alignment;

        TableColumnType(int alignment) {
            this.alignment = alignment;
        }
    }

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
        panel.setOpaque(false);
        panel.setBorder(new CardShadowBorder(false));
        return panel;
    }

    static void setCardActive(JPanel card, boolean active) {
        card.setBorder(new CardShadowBorder(active));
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
        return createButton(text, BLUE, new Color(29, 78, 216), new Color(30, 64, 175), WHITE, false);
    }

    static JButton secondaryButton(String text) {
        return createButton(text, WHITE, TABLE_ALT, new Color(225, 231, 239), NAVY, true);
    }

    static JButton successButton(String text) {
        return createButton(text, SUCCESS, new Color(21, 128, 61), new Color(20, 83, 45), WHITE, false);
    }

    static JButton dangerButton(String text) {
        return createButton(text, DANGER, new Color(185, 28, 28), new Color(153, 27, 27), WHITE, false);
    }

    private static JButton createButton(String text, Color normal, Color hover, Color pressed,
                                        Color foreground, boolean outlined) {
        ModernButton button = new ModernButton(text, normal, hover, pressed, foreground, outlined);
        button.setFocusPainted(false);
        button.setFont(SEMIBOLD_FONT);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setRolloverEnabled(true);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setBorderPainted(false);
        button.setBorder(new EmptyBorder(0, 18, 0, 18));
        button.setMinimumSize(new Dimension(84, 40));
        return button;
    }

    static JLabel badge(String text, Color fg, Color bg) {
        JLabel label = new JLabel(text) {
            @Override
            public Dimension getPreferredSize() {
                Dimension preferred = super.getPreferredSize();
                preferred.height = 26;
                return preferred;
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(graphics);
            }
        };
        label.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 11));
        label.setForeground(fg);
        label.setBackground(bg);
        label.setOpaque(false);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setVerticalAlignment(SwingConstants.CENTER);
        label.setBorder(new EmptyBorder(5, 12, 5, 12));
        return label;
    }

    static JPanel sectionCard(String title, Component contents) {
        JPanel card = card();
        JPanel body = new JPanel(new BorderLayout(8, 10));
        body.setOpaque(false);
        body.add(sectionTitle(title), BorderLayout.NORTH);
        body.add(contents, BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    static void styleTabs(JTabbedPane tabs) {
        tabs.setFont(SEMIBOLD_FONT);
        tabs.setBackground(LIGHT);
        tabs.setForeground(MUTED);
        tabs.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        tabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        final int[] hovered = {-1};
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override
            protected Insets getTabInsets(int tabPlacement, int tabIndex) {
                return new Insets(9, 20, 9, 20);
            }

            @Override
            protected Insets getContentBorderInsets(int tabPlacement) {
                return new Insets(1, 0, 0, 0);
            }

            @Override
            protected void paintTabBackground(Graphics graphics, int tabPlacement, int tabIndex,
                                              int x, int y, int width, int height, boolean selected) {
                graphics.setColor(selected ? BLUE : tabIndex == hovered[0] ? INFO_BG : LIGHT);
                graphics.fillRoundRect(x + 2, y + 3, width - 4, height - 4, 12, 12);
            }

            @Override
            protected void paintTabBorder(Graphics graphics, int tabPlacement, int tabIndex,
                                          int x, int y, int width, int height, boolean selected) {
            }

            @Override
            protected void paintContentBorder(Graphics graphics, int tabPlacement, int selectedIndex) {
                graphics.setColor(BORDER);
                graphics.drawLine(0, calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight),
                    tabPane.getWidth(), calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight));
            }
        });
        tabs.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                int next = tabs.indexAtLocation(event.getX(), event.getY());
                if (next != hovered[0]) {
                    hovered[0] = next;
                    refreshTabColors(tabs, hovered[0]);
                }
            }
        });
        tabs.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent event) {
                hovered[0] = -1;
                refreshTabColors(tabs, hovered[0]);
            }
        });
        tabs.addChangeListener(event -> refreshTabColors(tabs, hovered[0]));
        refreshTabColors(tabs, hovered[0]);
    }

    static void styleSplitPane(JSplitPane split) {
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setBackground(LIGHT);
        split.setDividerSize(8);
        split.setUI(new BasicSplitPaneUI() {
            @Override
            public BasicSplitPaneDivider createDefaultDivider() {
                BasicSplitPaneDivider divider = super.createDefaultDivider();
                divider.setBackground(LIGHT);
                divider.setBorder(BorderFactory.createEmptyBorder());
                return divider;
            }
        });
    }

    private static void refreshTabColors(JTabbedPane tabs, int hoveredIndex) {
        int selected = tabs.getSelectedIndex();
        for (int i = 0; i < tabs.getTabCount(); i++) {
            tabs.setForegroundAt(i, i == selected ? WHITE : i == hoveredIndex ? BLUE : MUTED);
        }
        tabs.repaint();
    }

    static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text.toUpperCase(Locale.ROOT));
        label.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 12));
        label.setForeground(MUTED);
        return label;
    }

    static void styleInput(JComponent component) {
        component.setFont(BODY_FONT);
        component.setForeground(TEXT);
        component.setBackground(WHITE);
        component.setOpaque(false);
        component.setBorder(new RoundedInputBorder());
        Dimension size = component.getPreferredSize();
        component.setPreferredSize(new Dimension(size.width, 40));
    }

    static void styleInput(JTextField field, Icon icon) {
        field.putClientProperty("ders.leadingIcon", icon);
        styleInput(field);
    }

    static void styleCombo(JComboBox<?> combo) {
        styleInput(combo);
        removeComboFocusBorder(combo);
        removeChildButtonBorders(combo);
    }

    private static void removeChildButtonBorders(JComponent component) {
        for (Component child : component.getComponents()) {
            if (child instanceof AbstractButton button) {
                button.setBorder(new EmptyBorder(0, 4, 0, 4));
                button.setOpaque(false);
                button.setContentAreaFilled(false);
                button.setFocusPainted(false);
            }
        }
    }

    private static <T> void removeComboFocusBorder(JComboBox<T> combo) {
        ListCellRenderer<? super T> renderer = combo.getRenderer();
        combo.setRenderer((list, value, index, selected, focused) -> {
            Component cell = renderer.getListCellRendererComponent(list, value, index, selected, false);
            if (cell instanceof JComponent component) {
                component.setBorder(new EmptyBorder(5, 10, 5, 10));
                component.setFont(BODY_FONT);
                if (!selected) {
                    component.setForeground(TEXT);
                    component.setBackground(WHITE);
                }
                if (component instanceof JLabel label) label.setOpaque(true);
            }
            return cell;
        });
    }

    static void styleSpinner(JSpinner spinner) {
        styleInput(spinner);
        removeChildButtonBorders(spinner);
        Dimension size = spinner.getPreferredSize();
        spinner.setPreferredSize(new Dimension(Math.max(90, size.width), 40));
        if (spinner.getEditor() instanceof JSpinner.DefaultEditor editor) {
            JTextField field = editor.getTextField();
            field.setFont(BODY_FONT);
            field.setForeground(TEXT);
            field.setBackground(WHITE);
            field.setOpaque(false);
            field.setBorder(new EmptyBorder(0, 8, 0, 8));
        }
    }

    static void styleTextArea(JTextArea textArea) {
        styleInput(textArea);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
    }

    static JTextField placeholderField(int columns, String placeholder) {
        return new JTextField(columns) {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                if (getText().isEmpty() && !hasFocus()) {
                    Graphics2D g2 = (Graphics2D) graphics.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setFont(getFont());
                    g2.setColor(MUTED);
                    Insets insets = getInsets();
                    FontMetrics metrics = g2.getFontMetrics();
                    int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
                    g2.drawString(placeholder, insets.left + 2, y);
                    g2.dispose();
                }
            }
        };
    }

    static void styleTable(JTable table) {
        table.setFont(BODY_FONT);
        table.setForeground(TEXT);
        table.setBackground(WHITE);
        table.setSelectionBackground(TABLE_SELECTED);
        table.setSelectionForeground(TEXT);
        table.setGridColor(TABLE_GRID);
        table.setRowHeight(42);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setAutoCreateRowSorter(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(SEMIBOLD_FONT);
        header.setForeground(NAVY);
        header.setBackground(TABLE_HEADER);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
        header.setReorderingAllowed(false);
        if (!Boolean.TRUE.equals(table.getClientProperty("ders.styledTable"))) {
            TableCellRenderer headerRenderer = header.getDefaultRenderer();
            header.setDefaultRenderer((source, value, selected, focused, row, column) -> {
                Component cell = headerRenderer.getTableCellRendererComponent(
                    source, value, selected, focused, row, column
                );
                cell.setFont(SEMIBOLD_FONT);
                cell.setForeground(NAVY);
                cell.setBackground(TABLE_HEADER);
                int modelColumn = source.convertColumnIndexToModel(column);
                boolean numeric = Number.class.isAssignableFrom(
                    source.getModel().getColumnClass(modelColumn)
                );
                if (cell instanceof JLabel label) {
                    label.setHorizontalAlignment(columnType(source.getColumnName(column), numeric ? 0 : null).alignment);
                }
                if (cell instanceof JComponent component) {
                    component.setBorder(new EmptyBorder(0, 12, 0, 12));
                }
                return cell;
            });
            DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                               boolean focused, int row, int column) {
                    JLabel label = (JLabel) super.getTableCellRendererComponent(
                        source, value, selected, focused, row, column
                    );
                    Object hovered = source.getClientProperty("ders.hoverRow");
                    boolean hover = hovered instanceof Integer hoverRow && hoverRow == row;
                    if (!selected) {
                        label.setBackground(hover ? TABLE_HOVER : row % 2 == 0 ? WHITE : TABLE_ALT);
                        label.setForeground(TEXT);
                    }
                    label.setHorizontalAlignment(columnType(source.getColumnName(column), value).alignment);
                    label.setBorder(new EmptyBorder(0, 12, 0, 12));
                    return label;
                }
            };
            table.setDefaultRenderer(Object.class, cellRenderer);
            table.setDefaultRenderer(Number.class, cellRenderer);
            table.putClientProperty("ders.hoverRow", -1);
            table.addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent event) {
                    int row = table.rowAtPoint(event.getPoint());
                    Object previous = table.getClientProperty("ders.hoverRow");
                    if (!(previous instanceof Integer oldRow) || oldRow != row) {
                        table.putClientProperty("ders.hoverRow", row);
                        table.repaint();
                    }
                }
            });
            table.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseExited(MouseEvent event) {
                    table.putClientProperty("ders.hoverRow", -1);
                    table.repaint();
                }
            });
            table.putClientProperty("ders.styledTable", Boolean.TRUE);
        }
    }

    static boolean isCompactColumn(String columnName, Object value) {
        return columnType(columnName, value) != TableColumnType.TEXT;
    }

    private static TableColumnType columnType(String columnName, Object value) {
        if (value instanceof Number) return TableColumnType.NUMBER;
        String name = columnName.toUpperCase(Locale.ROOT);
        if (name.contains("STATUS") || name.contains("PRIORITAS") || name.contains("TERISI")
            || name.contains("AKTIF")) {
            return TableColumnType.BADGE;
        }
        if (name.contains("JUMLAH") || name.contains("KORBAN") || name.contains("KAPASITAS")
            || name.contains("SISA") || name.contains("STOK") || name.equals("ID")
            || name.startsWith("ID ")) {
            return TableColumnType.NUMBER;
        }
        if (name.contains("KODE") || name.contains("TERLAMBAT")) return TableColumnType.CENTERED;
        return TableColumnType.TEXT;
    }

    private static final class ModernButton extends JButton {
        private final Color normal;
        private final Color hover;
        private final Color pressed;
        private final Color enabledForeground;
        private final boolean outlined;

        private ModernButton(String text, Color normal, Color hover, Color pressed,
                             Color foreground, boolean outlined) {
            super(text);
            this.normal = normal;
            this.hover = hover;
            this.pressed = pressed;
            this.enabledForeground = foreground;
            this.outlined = outlined;
            setBackground(normal);
            setForeground(foreground);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension preferred = super.getPreferredSize();
            preferred.width = Math.max(84, preferred.width);
            preferred.height = 40;
            return preferred;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ButtonModel model = getModel();
            Color fill = !isEnabled() ? DISABLED_BG
                : model.isPressed() && model.isArmed() ? pressed
                : model.isRollover() ? hover : normal;
            int width = getWidth();
            int height = getHeight();
            g2.setColor(new Color(16, 42, 67, 18));
            g2.fillRoundRect(0, 1, width, Math.max(0, height - 1), 20, 20);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, width, Math.max(0, height - 2), 20, 20);
            if (outlined) {
                g2.setColor(BORDER);
                g2.drawRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 2), 20, 20);
            }
            g2.dispose();
            setForeground(isEnabled() ? enabledForeground : DISABLED_TEXT);
            super.paintComponent(graphics);
        }
    }

    private static final class CardShadowBorder implements Border {
        private final boolean active;

        private CardShadowBorder(boolean active) {
            this.active = active;
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(24, 24, 28, 24);
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (int layer = 4; layer > 0; layer--) {
                g2.setColor(new Color(16, 42, 67, layer * 4));
                g2.fillRoundRect(x + 4, y + 4 + layer / 2,
                    Math.max(0, width - 8), Math.max(0, height - 8 - layer / 2), 28, 28);
            }
            g2.setColor(WHITE);
            g2.fillRoundRect(x + 4, y + 4, Math.max(0, width - 8),
                Math.max(0, height - 8), 28, 28);
            if (active) {
                g2.setColor(BLUE);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(x + 4, y + 4, Math.max(0, width - 9),
                    Math.max(0, height - 9), 28, 28);
            }
            g2.dispose();
        }
    }

    private static final class RoundedInputBorder implements Border {
        @Override
        public Insets getBorderInsets(Component component) {
            boolean hasIcon = component instanceof JComponent c
                && c.getClientProperty("ders.leadingIcon") instanceof Icon;
            return new Insets(6, hasIcon ? 38 : 12, 6, 12);
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(component.hasFocus() ? BLUE : BORDER);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(x + 1, y + 1, Math.max(0, width - 3),
                Math.max(0, height - 3), 12, 12);

            if (component instanceof JComponent c
                && c.getClientProperty("ders.leadingIcon") instanceof Icon icon) {
                icon.paintIcon(component, g2, x + 12, y + (height - icon.getIconHeight()) / 2);
            }
            g2.dispose();
        }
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
        pane.setBorder(BorderFactory.createEmptyBorder());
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
        JTextField field = new JTextField(initial, 24);
        styleInput(field);
        int result = JOptionPane.showConfirmDialog(parent, field, label,
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return result == JOptionPane.OK_OPTION ? field.getText().trim() : null;
    }
}
