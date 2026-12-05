package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.*;
import java.util.List;

/** Pemantauan kejadian dengan filter, status ringkas, simulasi dan waktu demo. */
public class DashboardPanel extends JPanel {
    private final Pengguna user;
    private final AppContext app;
    private final JPanel cards = new JPanel(new GridLayout(1, 5, 12, 0));
    private final JComboBox<String> status = new JComboBox<>();
    private final JComboBox<String> priority = new JComboBox<>();
    private final JComboBox<String> type = new JComboBox<>();
    private final JTextField search = new JTextField(16);
    private final JTable table = UiSupport.table(new Object[0][0],
        new Object[]{"ID", "Kode", "Jenis", "Lokasi", "Prioritas", "Status", "Terlambat", "Korban"});
    private final JLabel message = new JLabel(" ");

    public DashboardPanel(Pengguna user, AppContext app) {
        this.user = user;
        this.app = app;
        setLayout(new BorderLayout(14, 16));
        setBackground(UiSupport.LIGHT);
        setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(createHeading());
        top.add(Box.createVerticalStrut(18));
        cards.setOpaque(false);
        top.add(cards);
        add(top, BorderLayout.NORTH);

        JPanel workspace = new JPanel(new BorderLayout(12, 12));
        workspace.setOpaque(false);
        workspace.add(createFilters(), BorderLayout.NORTH);
        table.getColumnModel().getColumn(4).setCellRenderer(new PrioritasBadgeRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(lateRenderer());
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        workspace.add(UiSupport.scroll(table), BorderLayout.CENTER);
        workspace.add(createFooter(), BorderLayout.SOUTH);
        add(workspace, BorderLayout.CENTER);

        status.addActionListener(e -> refresh());
        priority.addActionListener(e -> refresh());
        type.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());
        loadTypes();
        refresh();
        if(user.getPeran()==Peran.OPERATOR || user.getPeran()==Peran.KOORDINATOR || user.getPeran()==Peran.PIMPINAN) {
            addComponentListener(new ComponentAdapter() {
                @Override public void componentShown(ComponentEvent event) { refresh(); }
            });
        }
    }

    private JComponent createHeading() {
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        JLabel title = UiSupport.title("Ringkasan operasional");
        JLabel subtitle = UiSupport.subtitle("Pantau laporan dan prioritas penanganan secara langsung.");
        subtitle.setBorder(BorderFactory.createEmptyBorder(4, 1, 0, 0));
        copy.add(title);
        copy.add(subtitle);

        JLabel live = new JLabel("●  PEMANTAUAN AKTIF");
        live.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 11));
        live.setForeground(new Color(13, 125, 111));
        live.setBackground(new Color(220, 248, 241));
        live.setOpaque(true);
        live.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        heading.add(copy, BorderLayout.WEST);
        heading.add(live, BorderLayout.EAST);
        return heading;
    }

    private JComponent createFilters() {
        JPanel filterCard = UiSupport.card();
        filterCard.setLayout(new BorderLayout(8, 10));
        JLabel heading = new JLabel("Cari dan filter kejadian");
        heading.setFont(UiSupport.SEMIBOLD_FONT);
        heading.setForeground(UiSupport.TEXT);

        status.addItem("Semua status");
        for (StatusKejadian value : StatusKejadian.values()) status.addItem(value.name());
        priority.addItem("Semua prioritas");
        for (Prioritas value : Prioritas.values()) priority.addItem(value.name());
        type.addItem("Semua jenis");
        UiSupport.styleInput(status);
        UiSupport.styleInput(priority);
        UiSupport.styleInput(type);
        UiSupport.styleInput(search);
        search.setToolTipText("Cari kode atau lokasi");

        JPanel controls = new JPanel(new GridBagLayout());
        controls.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.insets = new Insets(0, 0, 0, 10);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 0;
        addFilter(controls, c, "STATUS", status);
        addFilter(controls, c, "PRIORITAS", priority);
        addFilter(controls, c, "JENIS BENCANA", type);
        c.weightx = 1;
        addFilter(controls, c, "PENCARIAN", search);
        c.gridx++;
        c.weightx = 0;
        c.insets = new Insets(18, 0, 0, 0);
        JButton apply = UiSupport.button("Terapkan");
        apply.setForeground(UiSupport.WHITE);
        apply.setBackground(UiSupport.BLUE);
        apply.setOpaque(true);
        apply.setContentAreaFilled(true);
        apply.addActionListener(e -> refresh());
        controls.add(apply, c);
        filterCard.add(heading, BorderLayout.NORTH);
        filterCard.add(controls, BorderLayout.CENTER);
        return filterCard;
    }

    private void addFilter(JPanel panel, GridBagConstraints c, String label, JComponent input) {
        JPanel field = new JPanel();
        field.setOpaque(false);
        field.setLayout(new BoxLayout(field, BoxLayout.Y_AXIS));
        JLabel caption = new JLabel(label);
        caption.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 10));
        caption.setForeground(UiSupport.MUTED);
        caption.setBorder(BorderFactory.createEmptyBorder(0, 1, 5, 0));
        field.add(caption);
        field.add(input);
        c.gridx++;
        panel.add(field, c);
    }

    private JComponent createFooter() {
        JPanel footer = new JPanel(new BorderLayout(12, 8));
        footer.setOpaque(false);
        message.setForeground(UiSupport.MUTED);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        JButton refresh = UiSupport.secondaryButton("Muat ulang");
        JButton simulate = UiSupport.button("Buat simulasi");
        JButton advance = UiSupport.secondaryButton("Majukan waktu +31 menit");
        boolean canSimulate = user.getPeran() == Peran.OPERATOR || user.getPeran() == Peran.KOORDINATOR;
        simulate.setEnabled(canSimulate);
        advance.setEnabled(canSimulate);
        actions.add(refresh);
        actions.add(simulate);
        actions.add(advance);
        footer.add(message, BorderLayout.CENTER);
        footer.add(actions, BorderLayout.EAST);

        refresh.addActionListener(e -> refresh());
        simulate.addActionListener(e -> simulate());
        advance.addActionListener(e -> {
            app.waktu().majukanMenit(31);
            message.setText("Waktu demo dimajukan 31 menit.");
            refresh();
        });
        return footer;
    }

    private void loadTypes() {
        try {
            for (JenisBencana kind : app.laporan().jenisBencana()) {
                type.addItem(kind.getIdJenis() + " | " + kind.getNamaJenis());
            }
        } catch (DersException ex) {
            UiSupport.error(this, ex);
        }
    }

    private void refresh() {
        try {
            List<Kejadian> all = app.kejadian().semua();
            EnumMap<StatusKejadian, Long> totals = new EnumMap<>(StatusKejadian.class);
            for (StatusKejadian value : StatusKejadian.values()) {
                totals.put(value, all.stream().filter(event -> event.getStatus() == value).count());
            }
            updateCards(totals);

            String selectedStatus = (String) status.getSelectedItem();
            String selectedPriority = (String) priority.getSelectedItem();
            String selectedType = (String) type.getSelectedItem();
            StatusKejadian statusFilter = "Semua status".equals(selectedStatus) ? null : StatusKejadian.valueOf(selectedStatus);
            Prioritas priorityFilter = "Semua prioritas".equals(selectedPriority) ? null : Prioritas.valueOf(selectedPriority);
            Integer kindId = null;
            if (selectedType != null && !selectedType.startsWith("Semua")) {
                kindId = Integer.parseInt(selectedType.substring(0, selectedType.indexOf(" | ")));
            }

            List<Kejadian> rows = app.kejadian().filter(statusFilter, priorityFilter, kindId, search.getText());
            Object[][] data = new Object[rows.size()][8];
            Map<Integer, String> kindNames = new HashMap<>();
            for (JenisBencana item : app.laporan().jenisBencana()) {
                kindNames.put(item.getIdJenis(), item.getNamaJenis());
            }
            for (int i = 0; i < rows.size(); i++) {
                Kejadian event = rows.get(i);
                data[i] = new Object[]{
                    event.getIdKejadian(),
                    event.getLaporan().getKodeLaporan(),
                    kindNames.getOrDefault(event.getLaporan().getJenisBencana().getIdJenis(),
                        event.getLaporan().getJenisBencana().getNamaJenis()),
                    event.getLaporan().getAlamat(),
                    event.getPrioritas() == null ? null : event.getPrioritas().name(),
                    event.getStatus().name(),
                    event.cekTerlambat(app.waktu().sekarang()) ? "TERLAMBAT" : "",
                    event.getLaporan().getJumlahKorban()
                };
            }

            table.setModel(new javax.swing.table.DefaultTableModel(data,
                new Object[]{"ID", "Kode", "Jenis", "Lokasi", "Prioritas", "Status", "Terlambat", "Korban"}) {
                @Override public boolean isCellEditable(int row, int column) { return false; }
            });
            UiSupport.styleTable(table);
            table.getColumnModel().getColumn(4).setCellRenderer(new PrioritasBadgeRenderer());
            table.getColumnModel().getColumn(6).setCellRenderer(lateRenderer());
            table.getColumnModel().getColumn(0).setMinWidth(0);
            table.getColumnModel().getColumn(0).setMaxWidth(0);
            table.getColumnModel().getColumn(1).setPreferredWidth(115);
            table.getColumnModel().getColumn(2).setPreferredWidth(150);
            table.getColumnModel().getColumn(3).setPreferredWidth(280);
            table.getColumnModel().getColumn(0).setPreferredWidth(0);
        } catch (Exception ex) {
            UiSupport.error(this, ex);
        }
    }

    private void updateCards(EnumMap<StatusKejadian, Long> totals) {
        cards.removeAll();
        Color[] accents = {
            new Color(37, 99, 235),
            new Color(13, 148, 136),
            new Color(217, 119, 6),
            new Color(220, 65, 78),
            new Color(124, 92, 207)
        };
        int index = 0;
        for (StatusKejadian value : StatusKejadian.values()) {
            JPanel card = new JPanel(new BorderLayout(4, 8));
            card.setBackground(UiSupport.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accents[index++ % accents.length]),
                BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiSupport.BORDER),
                    BorderFactory.createEmptyBorder(12, 14, 12, 12)
                )
            ));

            JLabel label = new JLabel(value.name().replace('_', ' '));
            label.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 11));
            label.setForeground(UiSupport.MUTED);
            JLabel count = new JLabel(String.valueOf(totals.get(value)));
            count.setFont(new Font("Segoe UI", Font.BOLD, 26));
            count.setForeground(UiSupport.TEXT);
            card.add(label, BorderLayout.NORTH);
            card.add(count, BorderLayout.CENTER);
            cards.add(card);
        }
        cards.revalidate();
        cards.repaint();
    }

    private DefaultTableCellRenderer lateRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable current, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(current, value, selected, focus, row, column);
                setForeground("TERLAMBAT".equals(value) ? new Color(190, 43, 55)
                    : selected ? current.getSelectionForeground() : UiSupport.MUTED);
                setFont(getFont().deriveFont("TERLAMBAT".equals(value) ? Font.BOLD : Font.PLAIN));
                return this;
            }
        };
    }

    private void simulate() {
        try {
            app.simulasi().buatContoh(5, user);
            message.setText("5 kejadian simulasi berhasil dibuat.");
            refresh();
        } catch (Exception ex) {
            UiSupport.error(this, ex);
        }
    }
}
