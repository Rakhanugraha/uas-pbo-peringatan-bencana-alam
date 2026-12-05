package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.Kejadian;
import com.ders.model.Pengguna;
import com.ders.model.StatusKejadian;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

/** Daftar laporan baru untuk diverifikasi atau ditolak Operator. */
public class LaporanMasukPanel extends JPanel {
    private final Pengguna operator;
    private final AppContext app;
    private final JTable table=UiSupport.table(new Object[0][0],new Object[]{"ID","Kode","Jenis","Pelapor","Lokasi","Korban","Waktu"});
    private final JTextArea detail=new JTextArea("Pilih laporan untuk melihat detail.");
    private final JSpinner damage=new JSpinner(new SpinnerNumberModel(3,1,5,1));
    private final JCheckBox threat=new JCheckBox("Ada ancaman susulan");
    private final JButton verify=UiSupport.button("Verifikasi");
    private final JButton reject=UiSupport.secondaryButton("Tolak");
    public LaporanMasukPanel(Pengguna operator,AppContext app) {
        this.operator=operator; this.app=app; setLayout(new BorderLayout(8,8)); setBorder(BorderFactory.createEmptyBorder(15,15,15,15));
        JLabel heading=new JLabel("Laporan menunggu verifikasi"); heading.setFont(new Font("Segoe UI",Font.BOLD,18));
        JPanel top=new JPanel(new BorderLayout(8,8)); top.setOpaque(false); top.add(heading,BorderLayout.NORTH);
        detail.setEditable(false); detail.setLineWrap(true); detail.setWrapStyleWord(true); detail.setFont(UiSupport.BODY_FONT);
        detail.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        JPanel detailPanel=new JPanel(new BorderLayout()); detailPanel.setBorder(BorderFactory.createTitledBorder("Detail laporan"));
        JScrollPane detailScroll=new JScrollPane(detail); detailScroll.setBorder(BorderFactory.createLineBorder(UiSupport.BORDER));
        detailPanel.add(detailScroll,BorderLayout.CENTER);
        JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,UiSupport.scroll(table),detailPanel);
        split.setResizeWeight(.64); add(split,BorderLayout.CENTER);
        JPanel inputs=new JPanel(new FlowLayout(FlowLayout.LEFT,8,4));
        inputs.add(new JLabel("Kerusakan (1-5)")); inputs.add(damage); inputs.add(threat);
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,4)); JButton reload=UiSupport.secondaryButton("Muat Ulang");
        buttons.add(reload); buttons.add(reject); buttons.add(verify);
        JPanel footer=new JPanel(new BorderLayout()); footer.add(inputs,BorderLayout.CENTER); footer.add(buttons,BorderLayout.EAST);
        top.add(footer,BorderLayout.CENTER); add(top,BorderLayout.NORTH);
        table.getSelectionModel().addListSelectionListener(event->{if(!event.getValueIsAdjusting())loadDetail();});
        reload.addActionListener(e->refresh()); verify.addActionListener(e->verify()); reject.addActionListener(e->reject()); refresh();
        addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent event) { refresh(); }
        });
    }
    private int selected() { return UiSupport.selectedId(table); }
    private void refresh() {
        try {
            List<Kejadian> pending=app.laporan().laporanMasuk(operator);
            Object[][] data=new Object[pending.size()][7];
            for(int i=0;i<pending.size();i++) { Kejadian k=pending.get(i); data[i]=new Object[]{k.getIdKejadian(),k.getLaporan().getKodeLaporan(),k.getLaporan().getJenisBencana().getNamaJenis(),
                k.getLaporan().getNamaPelapor(),k.getLaporan().getAlamat(),k.getLaporan().getJumlahKorban(),k.getLaporan().getWaktuKejadian()}; }
            table.setModel(new DefaultTableModel(data,new Object[]{"ID","Kode","Jenis","Pelapor","Lokasi","Korban","Waktu"}) {
                @Override public boolean isCellEditable(int r,int c) { return false; }
            });
            table.getColumnModel().getColumn(0).setMinWidth(0); table.getColumnModel().getColumn(0).setMaxWidth(0);
            table.getColumnModel().getColumn(1).setPreferredWidth(110);
            table.getSelectionModel().clearSelection(); resetForm();
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void loadDetail() {
        int id=selected();
        verify.setEnabled(id>=0); reject.setEnabled(id>=0);
        if(id<0) { detail.setText("Pilih laporan untuk melihat detail."); return; }
        try {
            Kejadian event=app.kejadian().cari(id);
            if(event==null) { detail.setText("Laporan tidak ditemukan."); return; }
            var report=event.getLaporan();
            String location=report.getAlamat();
            if(location==null || location.isBlank()) location=report.getLatitude()+", "+report.getLongitude();
            detail.setText("Kode: "+report.getKodeLaporan()+"\n"
                +"Jenis bencana: "+report.getJenisBencana().getNamaJenis()+"\n"
                +"Pelapor: "+report.getNamaPelapor()+"\n"
                +"Lokasi: "+location+"\n"
                +"Waktu kejadian: "+report.getWaktuKejadian()+"\n"
                +"Jumlah korban: "+report.getJumlahKorban()+"\n\n"
                +"Deskripsi:\n"+report.getDeskripsi()+"\n\n"
                +"Foto: "+(report.getFotoUrl()==null || report.getFotoUrl().isBlank()?"Tidak ada":report.getFotoUrl()));
            detail.setCaretPosition(0);
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void verify() {
        int id=selected(); if(id<0) { JOptionPane.showMessageDialog(this,"Pilih laporan terlebih dahulu."); return; }
        String code=String.valueOf(table.getValueAt(table.getSelectedRow(),1));
        if(JOptionPane.showConfirmDialog(this,"Verifikasi laporan "+code+"?","Konfirmasi Verifikasi",
            JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try {
            app.kejadian().verifikasi(id,(Integer)damage.getValue(),threat.isSelected(),operator);
            JOptionPane.showMessageDialog(this,"Laporan "+code+" berhasil diverifikasi.","DERS",JOptionPane.INFORMATION_MESSAGE);
            refresh();
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void reject() {
        int id=selected(); if(id<0) { JOptionPane.showMessageDialog(this,"Pilih laporan terlebih dahulu."); return; }
        String code=String.valueOf(table.getValueAt(table.getSelectedRow(),1));
        String reason=UiSupport.input(this,"Alasan penolakan wajib diisi","");
        if(reason==null) return;
        if(JOptionPane.showConfirmDialog(this,"Tolak laporan "+code+"?","Konfirmasi Penolakan",
            JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try {
            app.kejadian().tolak(id,reason,operator);
            JOptionPane.showMessageDialog(this,"Laporan "+code+" berhasil ditolak.","DERS",JOptionPane.INFORMATION_MESSAGE);
            refresh();
        }
        catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void resetForm() { damage.setValue(3); threat.setSelected(false); detail.setText("Pilih laporan untuk melihat detail."); verify.setEnabled(false); reject.setEnabled(false); }
}
