package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.Pengguna;

import javax.swing.*;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Jendela utama yang membangun tab berdasarkan akses polimorfik pengguna. */
public class MainFrame extends JFrame {
    private final Pengguna user;
    private final AppContext app;
    private final Runnable onLogout;
    private final JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);
    private final JLabel notificationCount = new JLabel();
    private final Timer badgeRefreshTimer;

    public MainFrame(Pengguna user, AppContext app, Runnable onLogout) {
        super("DERS | " + user.getNama());
        this.user = user;
        this.app = app;
        this.onLogout = onLogout;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 700));
        setSize(1320, 820);
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiSupport.LIGHT);
        setLayout(new BorderLayout());

        add(createHeader(), BorderLayout.NORTH);
        configureTabs();
        add(tabs, BorderLayout.CENTER);

        for (String menu : user.getDaftarMenu()) addTab(menu);
        tabs.addChangeListener(e -> {
            refreshBadge();
            refreshTabColors();
        });
        badgeRefreshTimer=new Timer(3000,event->refreshBadge());
        badgeRefreshTimer.start();
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent event) { badgeRefreshTimer.stop(); }
        });
        refreshTabColors();
    }

    private JComponent createHeader() {
        JPanel header = new JPanel(new BorderLayout(24, 0));
        header.setBackground(UiSupport.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(15, 24, 15, 24));

        JLabel mark = new JLabel("D");
        mark.setHorizontalAlignment(SwingConstants.CENTER);
        mark.setFont(new Font("Segoe UI", Font.BOLD, 20));
        mark.setForeground(UiSupport.WHITE);
        mark.setOpaque(true);
        mark.setBackground(UiSupport.BLUE);
        mark.setPreferredSize(new Dimension(42, 42));

        JPanel identity = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        identity.setOpaque(false);
        identity.add(mark);
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel brand = new JLabel("DERS");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 18));
        brand.setForeground(UiSupport.WHITE);
        JLabel caption = new JLabel("Disaster Emergency Response System");
        caption.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        caption.setForeground(new Color(190, 207, 225));
        brandText.add(brand);
        brandText.add(caption);
        identity.add(brandText);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 3));
        actions.setOpaque(false);
        notificationCount.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 12));
        notificationCount.setForeground(new Color(213, 250, 243));
        notificationCount.setOpaque(true);
        notificationCount.setBackground(new Color(35, 75, 96));
        notificationCount.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        refreshBadge();

        JPanel userDetails = new JPanel();
        userDetails.setOpaque(false);
        userDetails.setLayout(new BoxLayout(userDetails, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(user.getNama());
        name.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 12));
        name.setForeground(UiSupport.WHITE);
        JLabel role = new JLabel(user.getPeran().name().replace('_', ' '));
        role.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        role.setForeground(new Color(190, 207, 225));
        userDetails.add(name);
        userDetails.add(role);

        JButton logout = UiSupport.secondaryButton("Keluar");
        logout.setPreferredSize(new Dimension(84, 36));
        logout.addActionListener(e -> {
            app.auth().logout();
            dispose();
            onLogout.run();
        });
        actions.add(notificationCount);
        actions.add(userDetails);
        actions.add(logout);
        header.add(identity, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private void configureTabs() {
        tabs.setFont(UiSupport.SEMIBOLD_FONT);
        tabs.setBackground(UiSupport.LIGHT);
        tabs.setForeground(UiSupport.MUTED);
        tabs.setBorder(BorderFactory.createEmptyBorder(8, 18, 0, 18));
        tabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override
            protected Insets getTabInsets(int tabPlacement, int tabIndex) {
                return new Insets(10, 15, 10, 15);
            }

            @Override
            protected Insets getContentBorderInsets(int tabPlacement) {
                return new Insets(1, 0, 0, 0);
            }

            @Override
            protected void paintTabBackground(Graphics graphics, int tabPlacement, int tabIndex,
                                              int x, int y, int width, int height, boolean selected) {
                graphics.setColor(selected ? UiSupport.BLUE : UiSupport.LIGHT);
                graphics.fillRoundRect(x + 2, y + 3, width - 4, height - 4, 12, 12);
            }

            @Override
            protected void paintTabBorder(Graphics graphics, int tabPlacement, int tabIndex,
                                          int x, int y, int width, int height, boolean selected) {
            }

            @Override
            protected void paintContentBorder(Graphics graphics, int tabPlacement, int selectedIndex) {
                graphics.setColor(UiSupport.BORDER);
                graphics.drawLine(0, calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight),
                    tabPane.getWidth(), calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight));
            }
        });
    }

    private void addTab(String menu) {
        Component panel = switch (menu) {
            case "Dashboard" -> new DashboardPanel(user, app);
            case "Laporan Masuk" -> new LaporanMasukPanel(user, app);
            case "Alokasi Sumber Daya" -> new AlokasiPanel(user, app);
            case "Update Status" -> new UpdateStatusPanel(user, app, false);
            case "Tugas Saya" -> new UpdateStatusPanel(user, app, true);
            case "Lokasi Pengungsian" -> new LokasiPengungsianPanel(user, app);
            case "Data Master" -> new DataMasterPanel(user, app);
            case "Pengaturan" -> new PengaturanPanel(user, app);
            case "Rekapitulasi" -> new RekapPanel(user, app);
            case "Notifikasi" -> new NotifikasiPanel(user, app, this::refreshBadge);
            default -> new JPanel();
        };
        tabs.addTab(menu, panel);
    }

    private void refreshBadge() {
        try {
            notificationCount.setText("●  " + app.notifikasi().jumlahBelumDibaca(user) + " notifikasi");
        } catch (DersException ex) {
            notificationCount.setText("Notifikasi tidak tersedia");
            UiSupport.error(this, ex);
        }
    }

    private void refreshTabColors() {
        int selected = tabs.getSelectedIndex();
        for (int i = 0; i < tabs.getTabCount(); i++) {
            tabs.setForegroundAt(i, i == selected ? UiSupport.WHITE : UiSupport.MUTED);
        }
        tabs.repaint();
    }
}
