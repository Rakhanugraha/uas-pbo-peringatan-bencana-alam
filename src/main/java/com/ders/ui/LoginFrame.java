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
            BorderFactory.createLineBorder(new Color(255, 255, 255, 70)),
            new EmptyBorder(8, 14, 8, 14)
        ));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel eyebrow = new JLabel("DISASTER RESPONSE");
        eyebrow.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 12));
        eyebrow.setForeground(new Color(180, 226, 237));
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel headline = new JLabel("<html>Kesiapsiagaan<br>dimulai dari respons<br>yang cepat.</html>");
        headline.setFont(new Font("Segoe UI", Font.BOLD, 31));
        headline.setForeground(UiSupport.WHITE);
        headline.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = new JLabel("<html>Hubungkan laporan, tim lapangan,<br>dan sumber daya dalam satu pusat<br>koordinasi yang tanggap.</html>");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        description.setForeground(new Color(220, 232, 244));
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel status = new JLabel("●  SISTEM SIAP DIGUNAKAN");
        status.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 11));
        status.setForeground(new Color(202, 255, 236));
        status.setBorder(new EmptyBorder(18, 0, 0, 0));
        status.setAlignmentX(Component.LEFT_ALIGNMENT);

        welcome.add(brand);
        welcome.add(Box.createVerticalGlue());
        welcome.add(eyebrow);
        welcome.add(Box.createVerticalStrut(14));
        welcome.add(headline);
        welcome.add(Box.createVerticalStrut(18));
        welcome.add(description);
        welcome.add(Box.createVerticalStrut(34));
        welcome.add(status);
        welcome.add(Box.createVerticalGlue());
        return welcome;
    }

    private JComponent createLoginPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(UiSupport.LIGHT);
        outer.setBorder(new EmptyBorder(32, 34, 32, 34));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(UiSupport.WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiSupport.BORDER),
            new EmptyBorder(38, 40, 34, 40)
        ));
        form.setPreferredSize(new Dimension(420, 470));

        JLabel title = UiSupport.title("Selamat datang");
        title.setFont(new Font("Segoe UI", Font.BOLD, 27));
        JLabel subtitle = UiSupport.subtitle("Masuk untuk membuka ruang kerja DERS.");
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel usernameLabel = fieldLabel("USERNAME");
        UiSupport.styleInput(username);
        username.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        JLabel passwordLabel = fieldLabel("PASSWORD");
        UiSupport.styleInput(password);
        password.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        JButton login = UiSupport.button("Masuk ke dashboard");
        login.setAlignmentX(Component.LEFT_ALIGNMENT);
        login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        login.setPreferredSize(new Dimension(320, 46));
        JButton publicReport = UiSupport.secondaryButton("Buat laporan darurat");
        publicReport.setAlignmentX(Component.LEFT_ALIGNMENT);
        publicReport.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        publicReport.setPreferredSize(new Dimension(320, 44));

        JLabel demo = new JLabel("<html><div style='text-align:center'>Akun demo: admin, rina, budi, agus, siti, direktur<br>Password awal: password123</div></html>");
        demo.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        demo.setForeground(UiSupport.MUTED);
        demo.setAlignmentX(Component.CENTER_ALIGNMENT);

        form.add(title);
        form.add(Box.createVerticalStrut(8));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(28));
        form.add(usernameLabel);
        form.add(Box.createVerticalStrut(7));
        form.add(username);
        form.add(Box.createVerticalStrut(18));
        form.add(passwordLabel);
        form.add(Box.createVerticalStrut(7));
        form.add(password);
        form.add(Box.createVerticalStrut(24));
        form.add(login);
        form.add(Box.createVerticalStrut(11));
        form.add(publicReport);
        form.add(Box.createVerticalGlue());
        form.add(demo);

        outer.add(form);
        login.addActionListener(e -> login());
        password.addActionListener(e -> login());
        publicReport.addActionListener(e -> new FormLaporanDialog(this, app).setVisible(true));
        getRootPane().setDefaultButton(login);
        return outer;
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
            g.setPaint(new GradientPaint(0, 0, new Color(14, 42, 70), getWidth(), getHeight(), new Color(27, 105, 139)));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(new Color(255, 255, 255, 18));
            g.fillOval(getWidth() - 150, 55, 240, 240);
            g.fillOval(getWidth() - 110, getHeight() - 190, 210, 210);
            g.dispose();
        }
    }
}
