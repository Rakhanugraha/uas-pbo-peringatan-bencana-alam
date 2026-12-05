package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

/** Daftar tugas dan riwayat perubahan status untuk petugas/koordinator. */
public class UpdateStatusPanel extends JPanel {
    private final Pengguna actor;
    private final AppContext app;
    private final JTable incidents=UiSupport.table(new Object[0][0],new Object[]{"ID","Kode","Jenis","Prioritas","Status","Lokasi"});
    private final JTable history=UiSupport.table(new Object[0][0],new Object[]{"Waktu","Status lama","Status baru","Catatan","ID pengguna"});
    private final JComboBox<StatusKejadian> next=new JComboBox<>();
    private final JTextField note=new JTextField(32);
    private final JTextArea coordinatorNote=new JTextArea(3,28);
    private final JLabel linkedLocations=new JLabel("Lokasi tertaut: belum ada");
    private final boolean coordinatorView;
    private final boolean petugasView;
    private final boolean petugasReadOnly;
    private final JLabel taskMessage=new JLabel(" ");
    private final JTextArea taskDetail=new JTextArea("Pilih tugas untuk melihat detail.");
    private final JTextArea petugasNote=new JTextArea(3,30);
    private final JLabel currentStatus=new JLabel("Status saat ini: pilih tugas");
    public UpdateStatusPanel(Pengguna actor,AppContext app) {
        this(actor,app,false);
    }
    public UpdateStatusPanel(Pengguna actor,AppContext app,boolean petugasReadOnly) {
        this.actor=actor; this.app=app; this.coordinatorView=actor.getPeran()==Peran.KOORDINATOR;
        this.petugasView=actor.getPeran()==Peran.PETUGAS;
        this.petugasReadOnly=this.petugasView && petugasReadOnly;
        setLayout(new BorderLayout(8,8)); setBorder(BorderFactory.createEmptyBorder(15,15,15,15));
        Component taskList=UiSupport.scroll(incidents);
        if(petugasView) {
            taskMessage.setForeground(UiSupport.MUTED);
            taskDetail.setEditable(false); taskDetail.setLineWrap(true); taskDetail.setWrapStyleWord(true);
            taskDetail.setFont(UiSupport.BODY_FONT);
            JPanel taskDetails=new JPanel(new BorderLayout(6,6));
            taskDetails.setBorder(BorderFactory.createTitledBorder("Detail tugas"));
            taskDetails.add(new JScrollPane(taskDetail),BorderLayout.CENTER);
            JSplitPane taskSplit=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,UiSupport.scroll(incidents),taskDetails);
            taskSplit.setResizeWeight(.62);
            JPanel taskPanel=new JPanel(new BorderLayout(6,6)); taskPanel.add(taskMessage,BorderLayout.NORTH); taskPanel.add(taskSplit,BorderLayout.CENTER);
            taskList=taskPanel;
        }
        JSplitPane split=new JSplitPane(JSplitPane.VERTICAL_SPLIT,taskList,UiSupport.scroll(history)); split.setResizeWeight(.55); add(split,BorderLayout.CENTER);
        JPanel footer;
        JButton update=UiSupport.button("Simpan Status"),reload=new JButton("Muat Ulang");
        UiSupport.styleInput(coordinatorNote); coordinatorNote.setLineWrap(true); coordinatorNote.setWrapStyleWord(true);
        if(coordinatorView) {
            footer=new JPanel(new BorderLayout(8,8));
            JPanel controls=new JPanel(new FlowLayout(FlowLayout.LEFT));
            controls.add(new JLabel("Status baru")); controls.add(next); controls.add(new JLabel("Catatan progres"));
            controls.add(new JScrollPane(coordinatorNote)); controls.add(update); controls.add(reload);
            JPanel locationBar=new JPanel(new BorderLayout(8,4));
            JPanel locationActions=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));
            JButton link=UiSupport.secondaryButton("Tautkan Lokasi Pengungsian");
            JButton unlink=UiSupport.secondaryButton("Lepas Tautan");
            locationActions.add(link); locationActions.add(unlink);
            locationBar.add(linkedLocations,BorderLayout.CENTER); locationBar.add(locationActions,BorderLayout.EAST);
            footer.add(controls,BorderLayout.CENTER); footer.add(locationBar,BorderLayout.SOUTH);
            link.addActionListener(e->editLocationLinks(false)); unlink.addActionListener(e->editLocationLinks(true));
        } else if(petugasView && this.petugasReadOnly) {
            footer=new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton reloadTasks=UiSupport.secondaryButton("Muat Ulang");
            footer.add(new JLabel("Mode baca-saja: pembaruan status tersedia di tab Update Status."));
            footer.add(reloadTasks); reloadTasks.addActionListener(e->refresh());
        } else if(petugasView) {
            footer=new JPanel(new BorderLayout(8,6));
            currentStatus.setFont(UiSupport.SEMIBOLD_FONT);
            JPanel fields=new JPanel(new BorderLayout(8,5));
            JPanel statusField=new JPanel(new FlowLayout(FlowLayout.LEFT,6,0));
            statusField.add(currentStatus); statusField.add(new JLabel("Status baru")); statusField.add(next);
            petugasNote.setLineWrap(true); petugasNote.setWrapStyleWord(true); UiSupport.styleInput(petugasNote);
            JScrollPane noteScroll=new JScrollPane(petugasNote); noteScroll.setPreferredSize(new Dimension(360,72));
            JPanel noteField=new JPanel(new BorderLayout(4,3));
            noteField.add(new JLabel("Catatan lapangan"),BorderLayout.NORTH); noteField.add(noteScroll,BorderLayout.CENTER);
            fields.add(statusField,BorderLayout.NORTH); fields.add(noteField,BorderLayout.CENTER);
            JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));
            JButton reloadTasks=UiSupport.secondaryButton("Muat Ulang");
            actions.add(reloadTasks); actions.add(update);
            footer.add(fields,BorderLayout.CENTER); footer.add(actions,BorderLayout.EAST);
            reloadTasks.addActionListener(e->refresh());
        } else {
            footer=new JPanel(new FlowLayout(FlowLayout.LEFT)); footer.add(new JLabel("Status berikutnya")); footer.add(next);
            footer.add(new JLabel("Catatan")); footer.add(note); footer.add(update); footer.add(reload);
        }
        add(footer,BorderLayout.SOUTH);
        incidents.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()) loadHistory();});
        update.addActionListener(e->updateStatus()); reload.addActionListener(e->refresh()); refresh();
        if(coordinatorView || petugasView) addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent event) { refresh(); }
        });
    }
    private void refresh() {
        try {
            List<Kejadian> items=actor.getPeran()==Peran.PETUGAS?app.kejadian().tugasSaya(actor):app.kejadian().semua();
            items=items.stream().filter(k->k.getStatus()==StatusKejadian.TERVERIFIKASI||k.getStatus()==StatusKejadian.DALAM_PENANGANAN).toList();
            if(petugasView) {
                boolean linked=app.kejadian().petugasTertaut(actor);
                taskMessage.setText(!linked?"Akun Petugas belum tertaut. Minta Admin menautkan akun Anda ke data petugas."
                    :items.isEmpty()?"Belum ada penugasan.":"Penugasan aktif: "+items.size());
            }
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
        int id=UiSupport.selectedId(incidents);
        next.removeAllItems();
        if(id<0) {
            linkedLocations.setText("Lokasi tertaut: belum ada");
            if(petugasView) taskDetail.setText("Pilih tugas untuk melihat detail.");
            if(petugasView) currentStatus.setText("Status saat ini: pilih tugas");
            return;
        }
        try {
            Kejadian event=app.kejadian().cari(id); if(event==null) return;
            if(petugasView) {
                currentStatus.setText("Status saat ini: "+event.getStatus());
                var report=event.getLaporan();
                String location=report.getAlamat();
                if(location==null || location.isBlank()) location=report.getLatitude()+", "+report.getLongitude();
                taskDetail.setText("Kode laporan: "+report.getKodeLaporan()+"\n"
                    +"Jenis bencana: "+report.getJenisBencana().getNamaJenis()+"\n"
                    +"Lokasi: "+location+"\n"
                    +"Prioritas: "+event.getPrioritas()+"\n"
                    +"Status: "+event.getStatus()+"\n\n"
                    +"Deskripsi:\n"+report.getDeskripsi());
                taskDetail.setCaretPosition(0);
            }
            Object[][] rows=new Object[event.getRiwayat().size()][5];
            for(int i=0;i<rows.length;i++){RiwayatStatus r=event.getRiwayat().get(i);rows[i]=new Object[]{r.getWaktu(),r.getStatusLama(),r.getStatusBaru(),r.getCatatan(),r.getIdPengguna()};}
            history.setModel(new DefaultTableModel(rows,new Object[]{"Waktu","Status lama","Status baru","Catatan","ID pengguna"}){@Override public boolean isCellEditable(int r,int c){return false;}});
            boolean activeStaff=event.getAlokasiPetugas().stream().anyMatch(allocation->allocation.getWaktuSelesai()==null);
            if(coordinatorView && event.getStatus()==StatusKejadian.TERVERIFIKASI && activeStaff)
                next.addItem(StatusKejadian.DALAM_PENANGANAN);
            if((coordinatorView || petugasView) && event.getStatus()==StatusKejadian.DALAM_PENANGANAN)
                next.addItem(StatusKejadian.SELESAI);
            linkedLocations.setText("Lokasi tertaut: "+(event.getLokasiPengungsian().isEmpty()?"belum ada":
                event.getLokasiPengungsian().stream().map(LokasiPengungsian::getNama).collect(java.util.stream.Collectors.joining(", "))));
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void updateStatus() {
        int id=UiSupport.selectedId(incidents); if(id<0 || next.getSelectedItem()==null) { JOptionPane.showMessageDialog(this,"Pilih kejadian dan status berikutnya."); return; }
        String progress=coordinatorView?coordinatorNote.getText():petugasView?petugasNote.getText():note.getText();
        if((coordinatorView || petugasView) && progress.isBlank()) {
            JOptionPane.showMessageDialog(this,petugasView?"Catatan lapangan wajib diisi.":"Catatan progres wajib diisi.",
                "Status Kejadian",JOptionPane.INFORMATION_MESSAGE); return;
        }
        if((coordinatorView || petugasView) && JOptionPane.showConfirmDialog(this,"Simpan perubahan status kejadian?","Konfirmasi Status",
            JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try {
            app.kejadian().ubahStatus(id,(StatusKejadian)next.getSelectedItem(),actor,progress);
            if(coordinatorView) {
                coordinatorNote.setText("");
                JOptionPane.showMessageDialog(this,"Status kejadian berhasil diperbarui.","DERS",JOptionPane.INFORMATION_MESSAGE);
            } else if(petugasView) {
                petugasNote.setText("");
                JOptionPane.showMessageDialog(this,"Status tugas berhasil diperbarui.","DERS",JOptionPane.INFORMATION_MESSAGE);
            } else note.setText("");
            refresh();
        }
        catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void editLocationLinks(boolean remove) {
        int id=UiSupport.selectedId(incidents);
        if(id<0) { JOptionPane.showMessageDialog(this,"Pilih kejadian terlebih dahulu."); return; }
        try {
            Kejadian event=app.kejadian().cari(id);
            if(event==null) return;
            List<LokasiPengungsian> locations=remove?event.getLokasiPengungsian():app.pengungsian().semua();
            if(locations.isEmpty()) {
                JOptionPane.showMessageDialog(this,remove?"Belum ada lokasi tertaut.":"Belum ada lokasi pengungsian.");
                return;
            }
            JList<LokasiPengungsian> list=new JList<>(locations.toArray(LokasiPengungsian[]::new));
            list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
            if(!remove) {
                java.util.Set<Integer> linked=event.getLokasiPengungsian().stream()
                    .map(LokasiPengungsian::getIdLokasi).collect(java.util.stream.Collectors.toSet());
                for(int index=0;index<locations.size();index++)
                    if(linked.contains(locations.get(index).getIdLokasi())) list.addSelectionInterval(index,index);
            }
            int choice=JOptionPane.showConfirmDialog(this,new JScrollPane(list),
                remove?"Pilih tautan lokasi yang dilepas":"Pilih lokasi pengungsian",
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE);
            if(choice!=JOptionPane.OK_OPTION || list.isSelectionEmpty()) return;
            List<Integer> ids=list.getSelectedValuesList().stream().map(LokasiPengungsian::getIdLokasi).toList();
            String prompt=remove?"Lepas tautan lokasi terpilih?":"Tautkan lokasi terpilih ke kejadian?";
            if(JOptionPane.showConfirmDialog(this,prompt,"Konfirmasi Lokasi",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
            if(remove) app.kejadian().lepasLokasi(id,ids,actor); else app.kejadian().tautkanLokasi(id,ids,actor);
            refresh();
            JOptionPane.showMessageDialog(this,remove?"Tautan lokasi berhasil dilepas.":"Lokasi berhasil ditautkan.","DERS",JOptionPane.INFORMATION_MESSAGE);
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
}
