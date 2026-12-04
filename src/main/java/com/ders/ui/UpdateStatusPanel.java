package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Daftar tugas dan riwayat perubahan status untuk petugas/koordinator. */
public class UpdateStatusPanel extends JPanel {
    private final Pengguna actor;
    private final AppContext app;
    private final JTable incidents=UiSupport.table(new Object[0][0],new Object[]{"ID","Kode","Jenis","Prioritas","Status","Lokasi"});
    private final JTable history=UiSupport.table(new Object[0][0],new Object[]{"Waktu","Status lama","Status baru","Catatan","ID pengguna"});
    private final JComboBox<StatusKejadian> next=new JComboBox<>();
    private final JTextField note=new JTextField(32);
    public UpdateStatusPanel(Pengguna actor,AppContext app) {
        this.actor=actor; this.app=app; setLayout(new BorderLayout(8,8)); setBorder(BorderFactory.createEmptyBorder(15,15,15,15));
        JSplitPane split=new JSplitPane(JSplitPane.VERTICAL_SPLIT,UiSupport.scroll(incidents),UiSupport.scroll(history)); split.setResizeWeight(.55); add(split,BorderLayout.CENTER);
        JPanel footer=new JPanel(new FlowLayout(FlowLayout.LEFT)); footer.add(new JLabel("Status berikutnya")); footer.add(next); footer.add(new JLabel("Catatan")); footer.add(note);
        JButton update=UiSupport.button("Simpan Status"),reload=new JButton("Muat Ulang"); footer.add(update); footer.add(reload); add(footer,BorderLayout.SOUTH);
        incidents.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()) loadHistory();});
        update.addActionListener(e->updateStatus()); reload.addActionListener(e->refresh()); refresh();
    }
    private void refresh() {
        try {
            List<Kejadian> items=actor.getPeran()==Peran.PETUGAS?app.kejadian().tugasSaya(actor.getIdPengguna()):app.kejadian().semua();
            items=items.stream().filter(k->k.getStatus()==StatusKejadian.TERVERIFIKASI||k.getStatus()==StatusKejadian.DALAM_PENANGANAN).toList();
            Object[][] data=new Object[items.size()][6];
            for(int i=0;i<items.size();i++){Kejadian k=items.get(i);data[i]=new Object[]{k.getIdKejadian(),k.getLaporan().getKodeLaporan(),k.getLaporan().getJenisBencana().getNamaJenis(),
                k.getPrioritas(),k.getStatus(),k.getLaporan().getAlamat()};}
            incidents.setModel(new DefaultTableModel(data,new Object[]{"ID","Kode","Jenis","Prioritas","Status","Lokasi"}){@Override public boolean isCellEditable(int r,int c){return false;}});
            incidents.getColumnModel().getColumn(0).setMinWidth(0); incidents.getColumnModel().getColumn(0).setMaxWidth(0);
            loadHistory();
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void loadHistory() {
        history.setModel(new DefaultTableModel(new Object[0][5],new Object[]{"Waktu","Status lama","Status baru","Catatan","ID pengguna"}));
        int id=UiSupport.selectedId(incidents); if(id<0) return;
        try {
            Kejadian event=app.kejadian().cari(id); if(event==null) return;
            Object[][] rows=new Object[event.getRiwayat().size()][5];
            for(int i=0;i<rows.length;i++){RiwayatStatus r=event.getRiwayat().get(i);rows[i]=new Object[]{r.getWaktu(),r.getStatusLama(),r.getStatusBaru(),r.getCatatan(),r.getIdPengguna()};}
            history.setModel(new DefaultTableModel(rows,new Object[]{"Waktu","Status lama","Status baru","Catatan","ID pengguna"}){@Override public boolean isCellEditable(int r,int c){return false;}});
            next.removeAllItems();
            if(event.getStatus()==StatusKejadian.TERVERIFIKASI) next.addItem(StatusKejadian.DALAM_PENANGANAN);
            if(event.getStatus()==StatusKejadian.DALAM_PENANGANAN) next.addItem(StatusKejadian.SELESAI);
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void updateStatus() {
        int id=UiSupport.selectedId(incidents); if(id<0 || next.getSelectedItem()==null) { JOptionPane.showMessageDialog(this,"Pilih kejadian dan status berikutnya."); return; }
        try { app.kejadian().ubahStatus(id,(StatusKejadian)next.getSelectedItem(),actor,note.getText()); note.setText(""); refresh(); }
        catch(DersException ex) { UiSupport.error(this,ex); }
    }
}
