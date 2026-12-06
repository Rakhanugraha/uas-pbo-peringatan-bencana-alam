package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.JenisBencana;
import com.ders.model.LaporanKejadian;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Dialog publik untuk membuat laporan kejadian. */
public class FormLaporanDialog extends JDialog {
    private final AppContext app;
    private final JComboBox<JenisBencana> jenis=new JComboBox<>();
    private final JTextField pelapor=new JTextField(22), telepon=new JTextField(22), alamat=new JTextField(22);
    private final JTextField latitude=new JTextField(10), longitude=new JTextField(10), waktu=new JTextField(22);
    private final JTextField foto=new JTextField(17);
    private final JSpinner korban=new JSpinner(new SpinnerNumberModel(0,0,100000,1));
    private final JTextArea deskripsi=new JTextArea(4,22);
    private String kode;
    public FormLaporanDialog(Window owner,AppContext app) {
        super(owner,"Lapor Bencana",ModalityType.APPLICATION_MODAL); this.app=app;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE); setLayout(new BorderLayout(12,12));
        getContentPane().setBackground(UiSupport.LIGHT);
        JPanel root=new JPanel(new BorderLayout(12,12)); root.setBackground(UiSupport.LIGHT);
        root.setBorder(BorderFactory.createEmptyBorder(18,20,16,20));
        JPanel emergencyStrip=new JPanel(new BorderLayout(10,0));
        emergencyStrip.setBackground(UiSupport.DANGER);
        emergencyStrip.setBorder(BorderFactory.createEmptyBorder(12,16,12,16));
        JLabel emergencyTitle=new JLabel("LAPORAN DARURAT");
        emergencyTitle.setFont(UiSupport.SEMIBOLD_FONT);
        emergencyTitle.setForeground(UiSupport.WHITE);
        JLabel emergencyHint=new JLabel("Isi informasi kejadian agar tim respons dapat segera menindaklanjuti.");
        emergencyHint.setFont(UiSupport.BODY_FONT);
        emergencyHint.setForeground(UiSupport.WHITE);
        emergencyStrip.add(emergencyTitle,BorderLayout.WEST);
        emergencyStrip.add(emergencyHint,BorderLayout.CENTER);
        root.add(emergencyStrip,BorderLayout.NORTH);

        foto.setEditable(false);
        JButton choosePhoto=UiSupport.secondaryButton("Pilih Foto");
        JPanel photoPanel=new JPanel(new BorderLayout(6,0)); photoPanel.setOpaque(false);
        photoPanel.add(foto,BorderLayout.CENTER); photoPanel.add(choosePhoto,BorderLayout.EAST);
        JPanel coords=new JPanel(new GridBagLayout()); coords.setOpaque(false);
        GridBagConstraints coordinateCell=new GridBagConstraints();
        coordinateCell.gridy=0;coordinateCell.insets=new Insets(0,0,0,6);coordinateCell.anchor=GridBagConstraints.WEST;
        JLabel latitudeLabel=new JLabel("Lat");latitudeLabel.setFont(UiSupport.BODY_FONT);
        JLabel longitudeLabel=new JLabel("Lon");longitudeLabel.setFont(UiSupport.BODY_FONT);
        coordinateCell.gridx=0;coordinateCell.weightx=0;coords.add(latitudeLabel,coordinateCell);
        coordinateCell.gridx=1;coordinateCell.weightx=1;coordinateCell.fill=GridBagConstraints.HORIZONTAL;
        coords.add(latitude,coordinateCell);
        coordinateCell.gridx=2;coordinateCell.weightx=0;coordinateCell.fill=GridBagConstraints.NONE;
        coords.add(longitudeLabel,coordinateCell);
        coordinateCell.gridx=3;coordinateCell.weightx=1;coordinateCell.fill=GridBagConstraints.HORIZONTAL;
        coordinateCell.insets=new Insets(0,0,0,0);coords.add(longitude,coordinateCell);
        JScrollPane descriptionScroll=new JScrollPane(deskripsi);
        descriptionScroll.setPreferredSize(new Dimension(240,110));
        descriptionScroll.setBorder(BorderFactory.createLineBorder(UiSupport.BORDER));

        UiSupport.styleCombo(jenis);
        UiSupport.styleInput(pelapor); UiSupport.styleInput(telepon); UiSupport.styleInput(alamat);
        UiSupport.styleInput(latitude); UiSupport.styleInput(longitude); UiSupport.styleInput(waktu);
        UiSupport.styleInput(foto); UiSupport.styleSpinner(korban); UiSupport.styleTextArea(deskripsi);
        JPanel groups=new JPanel(new GridLayout(0,2,12,12)); groups.setOpaque(false);
        groups.add(fieldGroup("JENIS & LOKASI",
            new String[]{"Jenis bencana *","Alamat kejadian *","Koordinat (opsional)","Foto (opsional)"},
            new JComponent[]{jenis,alamat,coords,photoPanel}));
        groups.add(fieldGroup("KORBAN & WAKTU",
            new String[]{"Waktu kejadian *","Jumlah korban *","Deskripsi *"},
            new JComponent[]{waktu,korban,descriptionScroll}));
        groups.add(fieldGroup("PELAPOR",
            new String[]{"Nama pelapor *","Telepon *"},
            new JComponent[]{pelapor,telepon}));
        JScrollPane groupsScroll=new JScrollPane(groups);
        groupsScroll.setBorder(BorderFactory.createEmptyBorder());
        groupsScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        groupsScroll.getViewport().setBackground(UiSupport.LIGHT);
        root.add(groupsScroll,BorderLayout.CENTER);
        add(root,BorderLayout.CENTER);

        JButton send=UiSupport.dangerButton("Kirim Laporan"),cancel=UiSupport.secondaryButton("Batal");
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); actions.setOpaque(false);
        actions.add(cancel); actions.add(send); add(actions,BorderLayout.SOUTH);
        cancel.addActionListener(e->dispose()); send.addActionListener(e->kirim());
        choosePhoto.addActionListener(e->pilihFoto());
        waktu.setText(app.waktu().sekarang().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        loadJenis(); setSize(1080,650); setMinimumSize(new Dimension(960,590)); setLocationRelativeTo(owner);
    }

    private JPanel fieldGroup(String title,String[] labels,JComponent[] fields) {
        JPanel content=new JPanel(); content.setOpaque(false); content.setLayout(new BoxLayout(content,BoxLayout.Y_AXIS));
        for(int i=0;i<labels.length;i++) {
            JLabel label=new JLabel(labels[i]);
            label.setFont(UiSupport.BODY_FONT);
            label.setForeground(UiSupport.TEXT);
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            fields[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            fields[i].setMaximumSize(new Dimension(Integer.MAX_VALUE,fields[i].getPreferredSize().height));
            content.add(label); content.add(Box.createVerticalStrut(5)); content.add(fields[i]);
            if(i<labels.length-1) content.add(Box.createVerticalStrut(14));
        }
        return UiSupport.sectionCard(title,content);
    }
    private void loadJenis() {
        try { List<JenisBencana> kinds=app.laporan().jenisBencana(); kinds.forEach(jenis::addItem); }
        catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void kirim() {
        try {
            LocalDateTime occurred=LocalDateTime.parse(waktu.getText().trim(),DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            Double lat=latitude.getText().isBlank()?null:Double.valueOf(latitude.getText().trim());
            Double lon=longitude.getText().isBlank()?null:Double.valueOf(longitude.getText().trim());
            JenisBencana selected=(JenisBencana)jenis.getSelectedItem();
            if(selected==null) throw new IllegalArgumentException("Jenis bencana belum tersedia.");
            LaporanKejadian report=app.laporan().buatLaporan(selected.getIdJenis(),pelapor.getText(),telepon.getText(),alamat.getText(),lat,lon,
                deskripsi.getText(),(Integer)korban.getValue(),occurred,foto.getText().isBlank()?null:foto.getText());
            kode=report.getKodeLaporan();
            JOptionPane.showMessageDialog(this,"Laporan berhasil disimpan.\nKode laporan: "+kode,"DERS",JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch(Exception ex) { UiSupport.error(this,ex); }
    }
    private void pilihFoto() {
        JFileChooser chooser=new JFileChooser(); chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        if(chooser.showOpenDialog(this)==JFileChooser.APPROVE_OPTION) {
            File selected=chooser.getSelectedFile(); foto.setText(selected.getAbsolutePath());
        }
    }
    public String getKode() { return kode; }
}
