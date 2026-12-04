package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.Kejadian;
import com.ders.model.Pengguna;
import com.ders.model.StatusKejadian;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Daftar laporan baru untuk diverifikasi atau ditolak Operator. */
public class LaporanMasukPanel extends JPanel {
    private final Pengguna operator;
    private final AppContext app;
    private final JTable table=UiSupport.table(new Object[0][0],new Object[]{"ID","Kode","Jenis","Pelapor","Lokasi","Korban","Waktu"});
    public LaporanMasukPanel(Pengguna operator,AppContext app) {
        this.operator=operator; this.app=app; setLayout(new BorderLayout(8,8)); setBorder(BorderFactory.createEmptyBorder(15,15,15,15));
        JLabel heading=new JLabel("Laporan menunggu verifikasi"); heading.setFont(new Font("Segoe UI",Font.BOLD,18)); add(heading,BorderLayout.NORTH);
        table.getColumnModel().getColumn(0).setMinWidth(0); table.getColumnModel().getColumn(0).setMaxWidth(0); add(UiSupport.scroll(table),BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT)); JButton verify=UiSupport.button("Verifikasi"),reject=new JButton("Tolak"),refresh=new JButton("Muat Ulang");
        actions.add(refresh); actions.add(reject); actions.add(verify); add(actions,BorderLayout.SOUTH);
        refresh.addActionListener(e->refresh()); verify.addActionListener(e->verify()); reject.addActionListener(e->reject()); refresh();
    }
    private int selected() { return UiSupport.selectedId(table); }
    private void refresh() {
        try {
            List<Kejadian> pending=app.kejadian().semua().stream().filter(k->k.getStatus()==StatusKejadian.DILAPORKAN).toList();
            Object[][] data=new Object[pending.size()][7];
            for(int i=0;i<pending.size();i++) { Kejadian k=pending.get(i); data[i]=new Object[]{k.getIdKejadian(),k.getLaporan().getKodeLaporan(),k.getLaporan().getJenisBencana().getNamaJenis(),
                k.getLaporan().getNamaPelapor(),k.getLaporan().getAlamat(),k.getLaporan().getJumlahKorban(),k.getLaporan().getWaktuKejadian()}; }
            table.setModel(new DefaultTableModel(data,new Object[]{"ID","Kode","Jenis","Pelapor","Lokasi","Korban","Waktu"}) {
                @Override public boolean isCellEditable(int r,int c) { return false; }
            });
            table.getColumnModel().getColumn(0).setMinWidth(0); table.getColumnModel().getColumn(0).setMaxWidth(0);
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void verify() {
        int id=selected(); if(id<0) { JOptionPane.showMessageDialog(this,"Pilih laporan terlebih dahulu."); return; }
        JPanel form=new JPanel(new GridLayout(0,2,8,8));
        JSpinner damage=new JSpinner(new SpinnerNumberModel(3,1,5,1)); JCheckBox threat=new JCheckBox("Ada ancaman susulan");
        form.add(new JLabel("Tingkat kerusakan (1-5)")); form.add(damage); form.add(new JLabel("Ancaman susulan")); form.add(threat);
        if(JOptionPane.showConfirmDialog(this,form,"Verifikasi dan hitung prioritas",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION) {
            try { app.kejadian().verifikasi(id,(Integer)damage.getValue(),threat.isSelected(),operator); refresh(); }
            catch(DersException ex) { UiSupport.error(this,ex); }
        }
    }
    private void reject() {
        int id=selected(); if(id<0) { JOptionPane.showMessageDialog(this,"Pilih laporan terlebih dahulu."); return; }
        String reason=UiSupport.input(this,"Alasan penolakan","Laporan duplikat");
        if(reason==null) return;
        try { app.kejadian().tolak(id,reason,operator); refresh(); }
        catch(DersException ex) { UiSupport.error(this,ex); }
    }
}
