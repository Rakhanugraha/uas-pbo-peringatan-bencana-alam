package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.Pengguna;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Jendela utama yang membangun tab berdasarkan akses polimorfik pengguna. */
public class MainFrame extends JFrame {
    private Pengguna user;
    private final AppContext app;
    private final Runnable onLogout;
    private final JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);
    private final JLabel notificationCount = UiSupport.badge("", UiSupport.INFO, UiSupport.INFO_BG);
    private final Timer badgeRefreshTimer;
    private JLabel headerName;
    private JLabel headerRole;
    private UserAvatar headerAvatar;
    private JPanel profilePanel;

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

        rebuildTabs();
        tabs.addChangeListener(e -> refreshBadge());
        badgeRefreshTimer=new Timer(3000,event->refreshBadge());
        badgeRefreshTimer.start();
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent event) { badgeRefreshTimer.stop(); }
        });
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
        caption.setForeground(UiSupport.TABLE_HEADER);
        brandText.add(brand);
        brandText.add(caption);
        identity.add(brandText);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 3));
        actions.setOpaque(false);
        refreshBadge();

        JPanel userDetails = new JPanel();
        userDetails.setOpaque(false);
        userDetails.setLayout(new BoxLayout(userDetails, BoxLayout.Y_AXIS));
        headerName = new JLabel(user.getNama());
        headerName.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 12));
        headerName.setForeground(UiSupport.WHITE);
        headerRole = UiSupport.badge(user.getPeran().name().replace('_', ' '),
            UiSupport.INFO, UiSupport.INFO_BG);
        userDetails.add(headerName);
        userDetails.add(headerRole);
        headerAvatar=new UserAvatar(user,42);
        JButton accountMenu=new JButton();
        accountMenu.setLayout(new FlowLayout(FlowLayout.LEFT,10,0));
        accountMenu.setOpaque(false);
        accountMenu.setContentAreaFilled(false);
        accountMenu.setBorder(new EmptyBorder(0,4,0,4));
        accountMenu.setFocusPainted(false);
        accountMenu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        accountMenu.add(headerAvatar);
        accountMenu.add(userDetails);
        JPopupMenu popup=createAccountMenu();
        accountMenu.addActionListener(event->showAccountMenu(popup,accountMenu));
        MouseAdapter openMenu=new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) { showAccountMenu(popup,accountMenu); }
        };
        headerAvatar.addMouseListener(openMenu);
        userDetails.addMouseListener(openMenu);
        headerName.addMouseListener(openMenu);
        headerRole.addMouseListener(openMenu);
        actions.add(notificationCount);
        actions.add(accountMenu);
        header.add(identity, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPopupMenu createAccountMenu() {
        JPopupMenu popup=new JPopupMenu();
        JMenuItem profile=new JMenuItem("Profil Saya");
        profile.addActionListener(event->tabs.setSelectedComponent(profilePanel));
        JMenuItem logout=new JMenuItem("Keluar");
        logout.addActionListener(event->logout());
        popup.add(profile);
        popup.addSeparator();
        popup.add(logout);
        return popup;
    }

    private void showAccountMenu(JPopupMenu popup,Component source) {
        popup.show(source,0,source.getHeight());
    }

    private void logout() {
        app.auth().logout();
        dispose();
        onLogout.run();
    }

    private void refreshHeader() {
        headerName.setText(user.getNama());
        headerRole.setText(user.getPeran().name().replace('_',' '));
        headerAvatar.setUser(user);
        setTitle("DERS | " + user.getNama());
    }

    private void updateSessionUser(Pengguna updated) {
        if(updated==null || updated.getIdPengguna()!=user.getIdPengguna()) return;
        user=updated;
        refreshHeader();
        rebuildTabs();
        refreshBadge();
    }

    private void rebuildTabs() {
        tabs.removeAll();
        for(String menu:user.getDaftarMenu()) addTab(menu);
        profilePanel=new ProfilPanel(user,app,this::refreshHeader);
        tabs.addTab("Profil Saya",profilePanel);
    }

    private void configureTabs() {
        UiSupport.styleTabs(tabs);
    }

    private void addTab(String menu) {
        Component panel = switch (menu) {
            case "Dashboard" -> new DashboardPanel(user, app);
            case "Laporan Masuk" -> new LaporanMasukPanel(user, app);
            case "Alokasi Sumber Daya" -> new AlokasiPanel(user, app);
            case "Update Status" -> new UpdateStatusPanel(user, app, false);
            case "Tugas Saya" -> new UpdateStatusPanel(user, app, true);
            case "Lokasi Pengungsian" -> new LokasiPengungsianPanel(user, app);
            case "Data Master" -> new DataMasterPanel(user, app,this::updateSessionUser);
            case "Pengaturan" -> new PengaturanPanel(user, app);
            case "Rekapitulasi" -> new RekapPanel(user, app);
            case "Notifikasi" -> new NotifikasiPanel(user, app, this::refreshBadge);
            default -> new JPanel();
        };
        tabs.addTab(menu, panel);
    }

    private void refreshBadge() {
        try {
            int unread = app.notifikasi().jumlahBelumDibaca(user);
            notificationCount.setText("Notifikasi " + unread);
            notificationCount.setForeground(unread > 0 ? UiSupport.WARNING_TEXT : UiSupport.INFO);
            notificationCount.setBackground(unread > 0 ? UiSupport.WARNING_BG : UiSupport.INFO_BG);
        } catch (DersException ex) {
            notificationCount.setText("Notifikasi tidak tersedia");
            UiSupport.error(this, ex);
        }
    }

}
