package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.AktivitasPengguna;
import com.ders.model.Pengguna;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

/** Halaman profil akun, keamanan, dan aktivitas pengguna. */
public class ProfilPanel extends JPanel {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private final Pengguna user;
    private final AppContext app;
    private final Runnable onUpdated;
    private final JTextField name = new JTextField();
    private final JTextField username = new JTextField();
    private final JTextField jobTitle = new JTextField();
    private final JTextField email = new JTextField();
    private final JTextField phone = new JTextField();
    private final JTextField unit = new JTextField();
    private final JLabel nameError = errorLabel();
    private final JLabel usernameError = errorLabel();
    private final JLabel jobError = errorLabel();
    private final JLabel emailError = errorLabel();
    private final JLabel phoneError = errorLabel();
    private final JLabel profileError = errorLabel();
    private final JLabel toast = new JLabel();
    private JLabel identityName;
    private JLabel identityPosition;
    private UserAvatar profileAvatar;
    private JPanel activityRows;
    private JLabel activityError;
    private final JButton saveProfile = UiSupport.button("Simpan Perubahan");
    private final JButton cancelProfile = UiSupport.secondaryButton("Batal");
    private final JPasswordField oldPassword = new JPasswordField();
    private final JPasswordField newPassword = new JPasswordField();
    private final JPasswordField confirmPassword = new JPasswordField();
    private final JLabel oldPasswordError = errorLabel();
    private final JLabel newPasswordError = errorLabel();
    private final JLabel confirmPasswordError = errorLabel();
    private final JLabel passwordError = errorLabel();
    private final JLabel passwordStrength = UiSupport.badge("Kekuatan: -",UiSupport.MUTED,UiSupport.TABLE_HEADER);
    private final JButton changePassword = UiSupport.button("Ganti Password");
    private boolean showingPasswords;

    public ProfilPanel(Pengguna user,AppContext app,Runnable onUpdated) {
        this.user=user;
        this.app=app;
        this.onUpdated=onUpdated;
        setLayout(new BorderLayout());
        setBackground(UiSupport.LIGHT);

        JPanel content=new JPanel();
        content.setLayout(new BoxLayout(content,BoxLayout.Y_AXIS));
        content.setBackground(UiSupport.LIGHT);
        content.setBorder(new EmptyBorder(20,22,22,22));
        toast.setBorder(new EmptyBorder(10,14,10,14));
        toast.setFont(UiSupport.SEMIBOLD_FONT);
        toast.setForeground(UiSupport.SUCCESS);
        toast.setBackground(UiSupport.SUCCESS_BG);
        toast.setOpaque(true);
        toast.setVisible(false);
        content.add(toast);
        content.add(Box.createVerticalStrut(14));
        content.add(createIdentityCard());
        content.add(Box.createVerticalStrut(16));
        content.add(createAccountCard());
        content.add(Box.createVerticalStrut(16));
        content.add(createSecurityCard());
        content.add(Box.createVerticalStrut(16));
        content.add(createActivityCard());

        JScrollPane scroll=new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiSupport.LIGHT);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll,BorderLayout.CENTER);

        populateProfile();
        installProfileListeners();
        installPasswordListeners();
        updateProfileState();
        updatePasswordState();
    }

    private JComponent createIdentityCard() {
        JPanel card=UiSupport.card();
        card.setLayout(new BorderLayout(18,0));
        card.setBorder(BorderFactory.createCompoundBorder(card.getBorder(),new EmptyBorder(18,20,18,20)));
        profileAvatar=new UserAvatar(user,72);
        card.add(profileAvatar,BorderLayout.WEST);
        JPanel details=new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details,BoxLayout.Y_AXIS));
        JLabel heading=UiSupport.sectionTitle("PROFIL PENGGUNA");
        identityName=new JLabel(user.getNama());
        identityName.setFont(new Font("Segoe UI",Font.BOLD,22));
        identityName.setForeground(UiSupport.TEXT);
        identityPosition=new JLabel(jobTitleText());
        identityPosition.setFont(UiSupport.BODY_FONT);
        identityPosition.setForeground(UiSupport.MUTED);
        details.add(heading);
        details.add(Box.createVerticalStrut(6));
        details.add(identityName);
        details.add(Box.createVerticalStrut(7));
        details.add(UiSupport.badge(user.getPeran().name().replace('_',' '),UiSupport.INFO,UiSupport.INFO_BG));
        details.add(Box.createVerticalStrut(6));
        details.add(identityPosition);
        card.add(details,BorderLayout.CENTER);
        return card;
    }

    private JComponent createAccountCard() {
        JPanel fields=new JPanel(new GridLayout(0,2,14,12));
        fields.setOpaque(false);
        for(JTextField field:List.of(name,username,jobTitle,email,phone,unit)) UiSupport.styleInput(field);
        boolean admin=user.getPeran()==com.ders.model.Peran.ADMIN;
        name.setEditable(true);
        username.setEditable(true);
        jobTitle.setEditable(admin);
        if(!admin) UiSupport.styleInput(jobTitle,new LockIcon());
        fields.add(field("Nama lengkap",name,nameError));
        fields.add(field("Username",username,usernameError));
        fields.add(field("Jabatan",jobTitle,jobError));
        JPanel roleCell=new JPanel();
        roleCell.setOpaque(false);
        roleCell.setLayout(new BoxLayout(roleCell,BoxLayout.Y_AXIS));
        roleCell.add(fieldLabel("Peran"));
        JLabel role=UiSupport.badge(user.getPeran().name().replace('_',' '),UiSupport.INFO,UiSupport.INFO_BG);
        role.setAlignmentX(Component.LEFT_ALIGNMENT);
        roleCell.add(Box.createVerticalStrut(6));
        roleCell.add(role);
        roleCell.add(Box.createVerticalStrut(20));
        fields.add(roleCell);
        fields.add(field("Email (opsional)",email,emailError));
        fields.add(field("Nomor telepon (opsional)",phone,phoneError));
        fields.add(field("Unit / instansi (opsional)",unit,errorLabel()));

        JPanel systemInfo=new JPanel(new GridLayout(1,3,12,0));
        systemInfo.setOpaque(false);
        systemInfo.add(systemInfoItem("Akun dibuat",formatDate(user.getDibuatPada())));
        systemInfo.add(systemInfoItem("Login terakhir",formatDate(user.getLoginTerakhir())));
        systemInfo.add(systemInfoItem("Status akun",user.isAktif()?"Aktif":"Tidak Aktif"));

        JPanel body=new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body,BoxLayout.Y_AXIS));
        body.add(fields);
        if(!admin) {
            JLabel hint=new JLabel("Hanya Admin yang dapat mengubah jabatan.");
            hint.setFont(UiSupport.BODY_FONT);
            hint.setForeground(UiSupport.MUTED);
            hint.setBorder(new EmptyBorder(8,2,0,0));
            body.add(hint);
        }
        body.add(Box.createVerticalStrut(16));
        body.add(UiSupport.sectionTitle("INFORMASI SISTEM"));
        body.add(Box.createVerticalStrut(8));
        body.add(systemInfo);
        body.add(Box.createVerticalStrut(12));
        body.add(profileError);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));
        actions.setOpaque(false);
        actions.add(cancelProfile);
        actions.add(saveProfile);
        body.add(actions);
        saveProfile.addActionListener(event->saveProfile());
        cancelProfile.addActionListener(event->{populateProfile();updateProfileState();});
        return UiSupport.sectionCard("INFORMASI AKUN",body);
    }

    private JComponent createSecurityCard() {
        for(JPasswordField field:List.of(oldPassword,newPassword,confirmPassword)) UiSupport.styleInput(field);
        JPanel fields=new JPanel(new GridLayout(0,2,14,12));
        fields.setOpaque(false);
        fields.add(field("Password lama",oldPassword,oldPasswordError));
        fields.add(field("Password baru",newPassword,newPasswordError));
        fields.add(field("Konfirmasi password baru",confirmPassword,confirmPasswordError));
        JPanel strengthCell=new JPanel();
        strengthCell.setOpaque(false);
        strengthCell.setLayout(new BoxLayout(strengthCell,BoxLayout.Y_AXIS));
        strengthCell.add(fieldLabel("Indikator kekuatan"));
        strengthCell.add(Box.createVerticalStrut(8));
        passwordStrength.setAlignmentX(Component.LEFT_ALIGNMENT);
        strengthCell.add(passwordStrength);
        strengthCell.add(Box.createVerticalStrut(14));
        fields.add(strengthCell);

        JButton visibility=UiSupport.secondaryButton("Tampilkan password");
        visibility.addActionListener(event->togglePasswordVisibility(visibility));
        JPanel topActions=new JPanel(new FlowLayout(FlowLayout.RIGHT,0,0));
        topActions.setOpaque(false);
        topActions.add(visibility);

        JPanel body=new JPanel(new BorderLayout(0,10));
        body.setOpaque(false);
        body.add(topActions,BorderLayout.NORTH);
        JPanel content=new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content,BoxLayout.Y_AXIS));
        content.add(fields);
        content.add(Box.createVerticalStrut(8));
        content.add(passwordError);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,0,0));
        actions.setOpaque(false);
        actions.add(changePassword);
        content.add(actions);
        body.add(content,BorderLayout.CENTER);
        changePassword.addActionListener(event->changePassword());
        return UiSupport.sectionCard("KEAMANAN",body);
    }

    private JComponent createActivityCard() {
        JPanel body=new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body,BoxLayout.Y_AXIS));
        activityRows=new JPanel();
        activityRows.setOpaque(false);
        activityRows.setLayout(new BoxLayout(activityRows,BoxLayout.Y_AXIS));
        activityError=errorLabel();
        body.add(activityError);
        body.add(activityRows);
        refreshActivities();
        return UiSupport.sectionCard("AKTIVITAS TERAKHIR",body);
    }

    private JPanel field(String title,JComponent input,JLabel error) {
        JPanel wrapper=new JPanel();
        wrapper.setOpaque(false);
        wrapper.setLayout(new BoxLayout(wrapper,BoxLayout.Y_AXIS));
        wrapper.add(fieldLabel(title));
        wrapper.add(Box.createVerticalStrut(6));
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.add(input);
        wrapper.add(Box.createVerticalStrut(2));
        wrapper.add(error);
        return wrapper;
    }

    private JLabel fieldLabel(String text) {
        JLabel label=new JLabel(text);
        label.setFont(UiSupport.BODY_FONT);
        label.setForeground(UiSupport.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JLabel errorLabel() {
        JLabel label=new JLabel(" ");
        label.setFont(new Font("Segoe UI",Font.PLAIN,11));
        label.setForeground(UiSupport.DANGER);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JPanel systemInfoItem(String label,String value) {
        JPanel panel=new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));
        JLabel caption=fieldLabel(label);
        caption.setForeground(UiSupport.MUTED);
        JLabel result=new JLabel(value);
        result.setFont(UiSupport.SEMIBOLD_FONT);
        result.setForeground(UiSupport.TEXT);
        panel.add(caption);
        panel.add(Box.createVerticalStrut(5));
        panel.add(result);
        return panel;
    }

    private void populateProfile() {
        name.setText(user.getNama());
        username.setText(user.getUsername());
        jobTitle.setText(user.getJabatan());
        email.setText(user.getEmail());
        phone.setText(user.getNoTelepon());
        unit.setText(user.getUnitInstansi());
        clearProfileErrors();
    }

    private void installProfileListeners() {
        DocumentListener listener=new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { updateProfileState(); }
            @Override public void removeUpdate(DocumentEvent event) { updateProfileState(); }
            @Override public void changedUpdate(DocumentEvent event) { updateProfileState(); }
        };
        for(JTextField field:List.of(name,username,jobTitle,email,phone,unit))
            field.getDocument().addDocumentListener(listener);
    }

    private void updateProfileState() {
        boolean dirty=profileChanged();
        setError(nameError,dirty && name.getText().isBlank()?"Nama lengkap wajib diisi.":"");
        String enteredUsername=username.getText().trim();
        setError(usernameError,dirty && !validUsername(enteredUsername)
            ?"Username minimal 4 karakter dan tidak boleh mengandung spasi.":"");
        setError(emailError,dirty && !email.getText().isBlank() && !validEmail(email.getText().trim())
            ?"Format email tidak valid.":"");
        setError(phoneError,dirty && !validPhone(phone.getText().trim())
            ?"Format nomor telepon tidak valid.":"");
        boolean valid=!name.getText().isBlank() && validUsername(enteredUsername)
            && (email.getText().isBlank() || validEmail(email.getText().trim()))
            && validPhone(phone.getText().trim());
        saveProfile.setEnabled(dirty && valid);
        cancelProfile.setEnabled(dirty);
    }

    private boolean profileChanged() {
        return !name.getText().equals(user.getNama())
            || !username.getText().equals(user.getUsername())
            || !jobTitle.getText().equals(user.getJabatan())
            || !email.getText().equals(user.getEmail())
            || !phone.getText().equals(user.getNoTelepon())
            || !unit.getText().equals(user.getUnitInstansi());
    }

    private boolean validUsername(String value) {
        return value.length()>=4 && value.chars().noneMatch(Character::isWhitespace);
    }

    private boolean validEmail(String value) {
        return value.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }

    private boolean validPhone(String value) {
        if(value.isEmpty()) return true;
        long digits=value.chars().filter(Character::isDigit).count();
        return value.matches("^\\+?[0-9][0-9\\s().-]*$") && digits>=8 && digits<=15;
    }

    private void saveProfile() {
        try {
            app.profil().simpanProfil(user,name.getText(),username.getText(),jobTitle.getText(),
                email.getText(),phone.getText(),unit.getText());
            showToast("Profil berhasil disimpan.");
            clearProfileErrors();
            identityName.setText(user.getNama());
            identityPosition.setText(jobTitleText());
            profileAvatar.setUser(user);
            onUpdated.run();
            refreshActivities();
            updateProfileState();
        } catch(DersException ex) {
            String message=ex.getMessage()==null?"Profil tidak dapat disimpan.":ex.getMessage();
            if(message.toLowerCase().contains("username")) setError(usernameError,message);
            else if(message.toLowerCase().contains("email")) setError(emailError,message);
            else if(message.toLowerCase().contains("telepon")) setError(phoneError,message);
            else if(message.toLowerCase().contains("jabatan")) setError(jobError,message);
            else setError(profileError,message);
        }
    }

    private void clearProfileErrors() {
        for(JLabel error:List.of(nameError,usernameError,jobError,emailError,phoneError,profileError))
            setError(error,"");
    }

    private void installPasswordListeners() {
        DocumentListener listener=new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { updatePasswordState(); }
            @Override public void removeUpdate(DocumentEvent event) { updatePasswordState(); }
            @Override public void changedUpdate(DocumentEvent event) { updatePasswordState(); }
        };
        for(JPasswordField field:List.of(oldPassword,newPassword,confirmPassword))
            field.getDocument().addDocumentListener(listener);
    }

    private void updatePasswordState() {
        char[] oldValue=oldPassword.getPassword();
        char[] newValue=newPassword.getPassword();
        char[] confirmation=confirmPassword.getPassword();
        boolean hasChanges=oldValue.length>0 || newValue.length>0 || confirmation.length>0;
        boolean newValid=newValue.length>=8;
        boolean confirmed=Arrays.equals(newValue,confirmation);
        setError(newPasswordError,hasChanges && !newValid?"Password baru minimal 8 karakter.":"");
        setError(confirmPasswordError,hasChanges && !confirmed?"Konfirmasi password belum sama.":"");
        setError(oldPasswordError,"");
        setError(passwordError,"");
        updateStrength(newValue);
        changePassword.setEnabled(oldValue.length>0 && newValid && confirmed
            && !Arrays.equals(oldValue,newValue));
        Arrays.fill(oldValue,'\0');
        Arrays.fill(newValue,'\0');
        Arrays.fill(confirmation,'\0');
    }

    private void updateStrength(char[] value) {
        int score=0;
        if(value.length>=8) score++;
        if(value.length>=12) score++;
        if(hasCategory(value,Character::isLowerCase)) score++;
        if(hasCategory(value,Character::isUpperCase)) score++;
        if(hasCategory(value,Character::isDigit)) score++;
        if(hasSymbol(value)) score++;
        if(value.length==0) {
            passwordStrength.setText("Kekuatan: -");
            passwordStrength.setForeground(UiSupport.MUTED);
            passwordStrength.setBackground(UiSupport.TABLE_HEADER);
        } else if(score<=2) {
            passwordStrength.setText("Kekuatan: Lemah");
            passwordStrength.setForeground(UiSupport.DANGER);
            passwordStrength.setBackground(UiSupport.DANGER_BG);
        } else if(score<=4) {
            passwordStrength.setText("Kekuatan: Sedang");
            passwordStrength.setForeground(UiSupport.WARNING_TEXT);
            passwordStrength.setBackground(UiSupport.WARNING_BG);
        } else {
            passwordStrength.setText("Kekuatan: Kuat");
            passwordStrength.setForeground(UiSupport.SUCCESS);
            passwordStrength.setBackground(UiSupport.SUCCESS_BG);
        }
    }

    private boolean hasCategory(char[] value,java.util.function.IntPredicate predicate) {
        for(char character:value) if(predicate.test(character)) return true;
        return false;
    }

    private boolean hasSymbol(char[] value) {
        for(char character:value) if(!Character.isLetterOrDigit(character)) return true;
        return false;
    }

    private void togglePasswordVisibility(JButton button) {
        showingPasswords=!showingPasswords;
        char echo=showingPasswords?0:'\u2022';
        oldPassword.setEchoChar(echo);
        newPassword.setEchoChar(echo);
        confirmPassword.setEchoChar(echo);
        button.setText(showingPasswords?"Sembunyikan password":"Tampilkan password");
    }

    private void changePassword() {
        char[] oldValue=oldPassword.getPassword();
        char[] newValue=newPassword.getPassword();
        char[] confirmation=confirmPassword.getPassword();
        try {
            app.profil().gantiPassword(user,new String(oldValue),new String(newValue),new String(confirmation));
            oldPassword.setText("");
            newPassword.setText("");
            confirmPassword.setText("");
            setError(passwordError,"");
            setError(oldPasswordError,"");
            showToast("Password berhasil diperbarui.");
            refreshActivities();
            updatePasswordState();
        } catch(DersException ex) {
            String message=ex.getMessage()==null?"Password tidak dapat diperbarui.":ex.getMessage();
            if(message.toLowerCase().contains("password lama")) setError(oldPasswordError,message);
            else if(message.toLowerCase().contains("konfirmasi")) setError(confirmPasswordError,message);
            else if(message.toLowerCase().contains("berbeda") || message.toLowerCase().contains("minimal"))
                setError(newPasswordError,message);
            else setError(passwordError,message);
        } finally {
            Arrays.fill(oldValue,'\0');
            Arrays.fill(newValue,'\0');
            Arrays.fill(confirmation,'\0');
        }
    }

    private void setError(JLabel label,String message) {
        label.setText(message.isEmpty()?" ":message);
        label.setVisible(!message.isEmpty());
    }

    private void showToast(String message) {
        toast.setText(message);
        toast.setVisible(true);
        Timer timer=new Timer(4200,event->toast.setVisible(false));
        timer.setRepeats(false);
        timer.start();
    }

    private String jobTitleText() {
        return user.getJabatan().isBlank()?"Jabatan belum diatur":user.getJabatan();
    }

    private String formatDate(java.time.LocalDateTime value) {
        return value==null?"Belum tersedia":value.format(DATE_FORMAT);
    }

    private void refreshActivities() {
        activityRows.removeAll();
        try {
            List<AktivitasPengguna> activities=app.profil().aktivitasTerakhir(user);
            if(activities.isEmpty()) {
                activityRows.add(UiSupport.subtitle("Belum ada aktivitas tercatat."));
            } else {
                for(int index=0;index<activities.size();index++) {
                    AktivitasPengguna activity=activities.get(index);
                    activityRows.add(activityRow(activity));
                    if(index<activities.size()-1) activityRows.add(Box.createVerticalStrut(8));
                }
            }
            setError(activityError,"");
        } catch(DersException ex) {
            setError(activityError,ex.getMessage()==null?"Aktivitas tidak dapat dimuat.":ex.getMessage());
        }
        activityRows.revalidate();
        activityRows.repaint();
    }

    private JComponent activityRow(AktivitasPengguna activity) {
        JPanel row=new JPanel(new BorderLayout(14,0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,UiSupport.BORDER),
            new EmptyBorder(8,2,8,2)));
        JPanel description=new JPanel();
        description.setOpaque(false);
        description.setLayout(new BoxLayout(description,BoxLayout.Y_AXIS));
        JLabel action=new JLabel(activityTitle(activity.aksi()));
        action.setFont(UiSupport.SEMIBOLD_FONT);
        action.setForeground(UiSupport.TEXT);
        JLabel details=UiSupport.subtitle(activity.detail());
        description.add(action);
        description.add(Box.createVerticalStrut(3));
        description.add(details);
        JLabel time=UiSupport.subtitle(formatDate(activity.waktu()));
        row.add(description,BorderLayout.CENTER);
        row.add(time,BorderLayout.EAST);
        return row;
    }

    private String activityTitle(String action) {
        return switch(action) {
            case "LOGIN" -> "Login berhasil";
            case "PROFILE_UPDATED" -> "Profil diperbarui";
            case "PASSWORD_CHANGED" -> "Password diperbarui";
            case "PASSWORD_RESET_BY_ADMIN" -> "Password direset oleh Admin";
            case "USER_CREATED" -> "Akun dibuat";
            case "USER_UPDATED" -> "Data pengguna diperbarui";
            default -> action.replace('_',' ');
        };
    }

    private static final class LockIcon implements Icon {
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
        @Override public void paintIcon(Component component,Graphics graphics,int x,int y) {
            Graphics2D g=(Graphics2D)graphics.create();
            g.setColor(UiSupport.MUTED);
            g.setStroke(new BasicStroke(1.6f));
            g.drawRoundRect(x+3,y+6,8,7,2,2);
            g.drawArc(x+4,y+1,6,9,0,180);
            g.dispose();
        }
    }
}
