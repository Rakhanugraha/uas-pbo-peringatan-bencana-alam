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
        setDefaultCloseOperation(DISPOSE_ON_CLOSE); setLayout(new BorderLayout(8,8));
        JPanel form=new JPanel(new GridBagLayout()); form.setBorder(BorderFactory.createEmptyBorder(15,18,8,18));
        GridBagConstraints c=new GridBagConstraints(); c.insets=new Insets(4,5,4,5); c.anchor=GridBagConstraints.WEST; c.fill=GridBagConstraints.HORIZONTAL;
        int row=0;
        addRow(form,c,row++,"Jenis bencana",jenis); addRow(form,c,row++,"Nama pelapor",pelapor);
        addRow(form,c,row++,"Telepon",telepon); addRow(form,c,row++,"Alamat",alamat);
        JPanel coords=new JPanel(new FlowLayout(FlowLayout.LEFT,4,0)); coords.add(new JLabel("Lat")); coords.add(latitude); coords.add(new JLabel("Lon")); coords.add(longitude);
        addRow(form,c,row++,"Koordinat (opsional)",coords); addRow(form,c,row++,"Waktu kejadian (yyyy-MM-dd HH:mm)",waktu);
        JPanel photoPanel=new JPanel(new FlowLayout(FlowLayout.LEFT,4,0)); foto.setEditable(false);
        JButton choosePhoto=new JButton("Pilih Foto"); photoPanel.add(foto); photoPanel.add(choosePhoto);
        addRow(form,c,row++,"Foto (opsional)",photoPanel);
        addRow(form,c,row++,"Jumlah korban",korban); addRow(form,c,row++,"Deskripsi",new JScrollPane(deskripsi));
        add(form,BorderLayout.CENTER);
        JButton send=UiSupport.button("Kirim Laporan"),cancel=new JButton("Batal");
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT)); actions.add(cancel); actions.add(send); add(actions,BorderLayout.SOUTH);
        cancel.addActionListener(e->dispose()); send.addActionListener(e->kirim());
        choosePhoto.addActionListener(e->pilihFoto());
        waktu.setText(app.waktu().sekarang().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        loadJenis(); pack(); setLocationRelativeTo(owner);
    }
    private void addRow(JPanel p,GridBagConstraints c,int row,String label,Component field) {
        c.gridx=0;c.gridy=row;c.weightx=0;p.add(new JLabel(label),c);
        c.gridx=1;c.weightx=1;p.add(field,c);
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
