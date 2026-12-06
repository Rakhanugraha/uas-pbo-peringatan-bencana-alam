package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.Pengguna;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Layar autentikasi dan akses laporan publik. */
public class LoginFrame extends JFrame {
    private final AppContext app;
    private final JTextField username = new JTextField(22);
    private final JPasswordField password = new JPasswordField(22);

    public LoginFrame(AppContext app) {
        super("DERS | Disaster Emergency Response System");
        this.app = app;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 590));
        setSize(980, 620);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiSupport.LIGHT);
        root.add(createWelcomePanel(), BorderLayout.WEST);
        root.add(createLoginPanel(), BorderLayout.CENTER);
        setContentPane(root);
    }

    private JComponent createWelcomePanel() {
        JPanel welcome = new WelcomePanel();
        welcome.setPreferredSize(new Dimension(390, 590));
        welcome.setLayout(new BoxLayout(welcome, BoxLayout.Y_AXIS));
        welcome.setBorder(new EmptyBorder(42, 42, 42, 38));

        JLabel brand = new JLabel("DERS");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 22));
        brand.setForeground(UiSupport.WHITE);
        brand.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiSupport.TABLE_HEADER),
            new EmptyBorder(8, 14, 8, 14)
        ));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel eyebrow = new JLabel("DISASTER RESPONSE");
        eyebrow.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 12));
        eyebrow.setForeground(UiSupport.INFO_BG);
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel headline = new JLabel("<html>Kesiapsiagaan<br>dimulai dari respons<br>yang cepat.</html>");
        headline.setFont(new Font("Segoe UI", Font.BOLD, 31));
        headline.setForeground(UiSupport.WHITE);
        headline.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = new JLabel("<html>Hubungkan laporan, tim lapangan,<br>dan sumber daya dalam satu pusat<br>koordinasi yang tanggap.</html>");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        description.setForeground(UiSupport.TABLE_HEADER);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        welcome.add(brand);
        welcome.add(Box.createVerticalGlue());
        welcome.add(eyebrow);
        welcome.add(Box.createVerticalStrut(14));
        welcome.add(headline);
        welcome.add(Box.createVerticalStrut(18));
        welcome.add(description);
        welcome.add(Box.createVerticalStrut(24));
        welcome.add(feature("Laporan kejadian terpusat"));
        welcome.add(Box.createVerticalStrut(10));
        welcome.add(feature("Koordinasi tim dan sumber daya"));
        welcome.add(Box.createVerticalStrut(10));
        welcome.add(feature("Pemantauan respons secara langsung"));
        welcome.add(Box.createVerticalStrut(28));
        welcome.add(UiSupport.badge("SISTEM SIAP DIGUNAKAN", UiSupport.SUCCESS, UiSupport.SUCCESS_BG));
        welcome.add(Box.createVerticalGlue());
        return welcome;
    }

    private JLabel feature(String text) {
        JLabel label = new JLabel(text, new TealDotIcon(), SwingConstants.LEFT);
        label.setFont(UiSupport.BODY_FONT);
        label.setForeground(UiSupport.WHITE);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static final class TealDotIcon implements Icon {
        @Override public int getIconWidth() { return 12; }
        @Override public int getIconHeight() { return 12; }
        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiSupport.TEAL);
            g2.fillOval(x + 2, y + 2, 8, 8);
            g2.dispose();
        }
    }

    private static final class UserFieldIcon implements Icon {
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiSupport.MUTED);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawOval(x + 5, y + 1, 6, 6);
            g2.drawArc(x + 2, y + 7, 12, 9, 0, 180);
            g2.dispose();
        }
    }

    private static final class PasswordFieldIcon implements Icon {
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiSupport.MUTED);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawArc(x + 4, y + 1, 8, 9, 0, 180);
            g2.drawRoundRect(x + 2, y + 7, 12, 8, 3, 3);
            g2.dispose();
        }
    }

    private JComponent createLoginPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(UiSupport.LIGHT);
        outer.setBorder(new EmptyBorder(32, 34, 32, 34));

        JPanel form = UiSupport.card();
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        form.add(content, BorderLayout.CENTER);
        form.setPreferredSize(new Dimension(420, 490));

        JLabel title = UiSupport.title("Selamat datang");
        title.setFont(new Font("Segoe UI", Font.BOLD, 27));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = UiSupport.subtitle("Masuk untuk membuka ruang kerja DERS.");
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel usernameLabel = fieldLabel("USERNAME");
        UiSupport.styleInput(username, new UserFieldIcon());
        username.setAlignmentX(Component.LEFT_ALIGNMENT);
        username.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JLabel passwordLabel = fieldLabel("PASSWORD");
        UiSupport.styleInput(password, new PasswordFieldIcon());
        password.setAlignmentX(Component.LEFT_ALIGNMENT);
        password.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JButton login = UiSupport.button("Masuk ke dashboard");
        login.setAlignmentX(Component.LEFT_ALIGNMENT);
        login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JButton publicReport = UiSupport.dangerButton("Buat laporan darurat");
        publicReport.setAlignmentX(Component.LEFT_ALIGNMENT);
        publicReport.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JPanel demoCard = new JPanel();
        demoCard.setLayout(new BoxLayout(demoCard, BoxLayout.Y_AXIS));
        demoCard.setBackground(UiSupport.TABLE_HEADER);
        demoCard.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        demoCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel demoAccounts = new JLabel("Akun demo: admin, rina, budi, agus, siti, direktur");
        JLabel demoPassword = new JLabel("Password awal: password123");
        demoAccounts.setFont(UiSupport.BODY_FONT);
        demoPassword.setFont(UiSupport.BODY_FONT);
        demoAccounts.setForeground(UiSupport.MUTED);
        demoPassword.setForeground(UiSupport.MUTED);
        demoAccounts.setAlignmentX(Component.LEFT_ALIGNMENT);
        demoPassword.setAlignmentX(Component.LEFT_ALIGNMENT);
        demoCard.add(demoAccounts);
        demoCard.add(Box.createVerticalStrut(4));
        demoCard.add(demoPassword);

        for (JComponent component : new JComponent[]{
            title, subtitle, usernameLabel, username, passwordLabel, password, login, publicReport, demoCard
        }) {
            alignFullWidth(component);
        }

        content.add(title);
        content.add(Box.createVerticalStrut(8));
        content.add(subtitle);
        content.add(Box.createVerticalStrut(24));
        content.add(usernameLabel);
        content.add(Box.createVerticalStrut(8));
        content.add(username);
        content.add(Box.createVerticalStrut(16));
        content.add(passwordLabel);
        content.add(Box.createVerticalStrut(8));
        content.add(password);
        content.add(Box.createVerticalStrut(24));
        content.add(login);
        content.add(Box.createVerticalStrut(8));
        content.add(publicReport);
        content.add(Box.createVerticalStrut(16));
        content.add(demoCard);

        outer.add(form);
        login.addActionListener(e -> login());
        password.addActionListener(e -> login());
        publicReport.addActionListener(e -> new FormLaporanDialog(this, app).setVisible(true));
        getRootPane().setDefaultButton(login);
        return outer;
    }

    private void alignFullWidth(JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        Dimension preferred = component.getPreferredSize();
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, preferred.height));
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 11));
        label.setForeground(UiSupport.MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void login() {
        try {
            Pengguna user = app.auth().login(username.getText(), new String(password.getPassword()));
            new MainFrame(user, app, this::showLogin).setVisible(true);
            setVisible(false);
            password.setText("");
        } catch (DersException ex) {
            UiSupport.error(this, ex);
        }
    }

    private void showLogin() {
        setVisible(true);
        username.requestFocusInWindow();
    }

    private static final class WelcomePanel extends JPanel {
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setPaint(new GradientPaint(0, 0, UiSupport.NAVY, getWidth(), getHeight(), UiSupport.BLUE));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }
    }
}
