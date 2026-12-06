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
    private final JPanel incidentContent=new JPanel(new CardLayout());
    private final JPanel historyContent=new JPanel(new CardLayout());
    private final JLabel incidentEmpty=new JLabel("",SwingConstants.CENTER);
    private final JLabel historyEmpty=new JLabel("",SwingConstants.CENTER);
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
        setLayout(new BorderLayout(12,12)); setBackground(UiSupport.LIGHT);
        setBorder(BorderFactory.createEmptyBorder(18,20,18,20));
        next.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, false);
                setText(value == null ? "Pilih status" : value.toString().replace('_', ' '));
                setHorizontalAlignment(SwingConstants.LEFT);
                return this;
            }
        });
        UiSupport.styleCombo(next);
        next.setPreferredSize(new Dimension(190,40));
        UiSupport.styleInput(note);
        UiSupport.styleTextArea(coordinatorNote);
        UiSupport.styleTextArea(petugasNote);
        incidentContent.setOpaque(false);historyContent.setOpaque(false);
        incidentEmpty.setFont(UiSupport.BODY_FONT);incidentEmpty.setForeground(UiSupport.MUTED);
        historyEmpty.setFont(UiSupport.BODY_FONT);historyEmpty.setForeground(UiSupport.MUTED);
        incidentEmpty.setBorder(BorderFactory.createEmptyBorder(24,16,24,16));
        historyEmpty.setBorder(BorderFactory.createEmptyBorder(24,16,24,16));
        taskMessage.setOpaque(true);taskMessage.setBackground(UiSupport.INFO_BG);
        taskMessage.setBorder(BorderFactory.createEmptyBorder(7,10,7,10));
        incidentContent.add(UiSupport.scroll(incidents),"table");
        incidentContent.add(incidentEmpty,"empty");
        historyContent.add(UiSupport.scroll(history),"table");
        historyContent.add(historyEmpty,"empty");
        taskDetail.setEditable(false); taskDetail.setLineWrap(true); taskDetail.setWrapStyleWord(true);
        taskDetail.setFont(UiSupport.BODY_FONT); taskDetail.setBackground(UiSupport.WHITE);
        taskDetail.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
        Component taskList=UiSupport.sectionCard("Daftar kejadian",incidentContent);
        if(petugasView) {
            taskMessage.setFont(UiSupport.BODY_FONT);
            taskMessage.setForeground(UiSupport.MUTED);
            JScrollPane detailScroll=new JScrollPane(taskDetail); detailScroll.setBorder(BorderFactory.createEmptyBorder());
            JPanel taskDetails=UiSupport.sectionCard("Detail tugas",detailScroll);
            JSplitPane taskSplit=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                UiSupport.sectionCard("Daftar tugas",incidentContent),taskDetails);
                UiSupport.styleSplitPane(taskSplit);
            taskSplit.setResizeWeight(.62);
            JPanel taskPanel=new JPanel(new BorderLayout(8,8)); taskPanel.setOpaque(false);
            taskPanel.add(taskMessage,BorderLayout.NORTH); taskPanel.add(taskSplit,BorderLayout.CENTER);
            taskList=taskPanel;
        }
        JPanel historyCard=UiSupport.sectionCard("Riwayat perubahan",historyContent);
        JSplitPane split=new JSplitPane(JSplitPane.VERTICAL_SPLIT,taskList,historyCard);
        UiSupport.styleSplitPane(split);
        split.setResizeWeight(.58); split.setBorder(BorderFactory.createEmptyBorder()); add(split,BorderLayout.CENTER);
        JPanel footer;
        JButton update=UiSupport.button("Simpan Status"),reload=UiSupport.secondaryButton("Muat Ulang");
        coordinatorNote.setLineWrap(true); coordinatorNote.setWrapStyleWord(true);
        if(coordinatorView) {
            footer=UiSupport.card();footer.setLayout(new BorderLayout(8,8));
            JPanel controls=new JPanel(new GridBagLayout());
            controls.setOpaque(false);
            JScrollPane coordinatorNoteScroll=new JScrollPane(coordinatorNote);
            coordinatorNoteScroll.setPreferredSize(new Dimension(250,68));
            GridBagConstraints controlCell=new GridBagConstraints();
            controlCell.gridy=0;controlCell.anchor=GridBagConstraints.NORTHWEST;
            controlCell.fill=GridBagConstraints.HORIZONTAL;controlCell.insets=new Insets(0,0,0,12);
            controlCell.gridx=0;controlCell.weightx=0;controls.add(fieldColumn("Status baru",next),controlCell);
            controlCell.gridx=1;controlCell.weightx=1;
            controls.add(fieldColumn("Catatan progres",coordinatorNoteScroll),controlCell);
            JPanel updateActions=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));
            updateActions.setOpaque(false);updateActions.add(update);updateActions.add(reload);
            controlCell.gridx=2;controlCell.weightx=0;controlCell.fill=GridBagConstraints.NONE;
            controlCell.anchor=GridBagConstraints.SOUTHWEST;controlCell.insets=new Insets(18,0,0,0);
            controls.add(updateActions,controlCell);
            JPanel locationBar=new JPanel(new BorderLayout(8,4));
            locationBar.setOpaque(false);
            JPanel locationActions=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));
            locationActions.setOpaque(false);
            JButton link=UiSupport.secondaryButton("Tautkan Lokasi Pengungsian");
            JButton unlink=UiSupport.secondaryButton("Lepas Tautan");
            locationActions.add(link); locationActions.add(unlink);
            locationBar.add(linkedLocations,BorderLayout.CENTER); locationBar.add(locationActions,BorderLayout.EAST);
            footer.add(controls,BorderLayout.CENTER); footer.add(locationBar,BorderLayout.SOUTH);
            link.addActionListener(e->editLocationLinks(false)); unlink.addActionListener(e->editLocationLinks(true));
        } else if(petugasView && this.petugasReadOnly) {
            footer=UiSupport.card();footer.setLayout(new BorderLayout(12,0));
            JButton reloadTasks=UiSupport.secondaryButton("Muat Ulang");
            footer.add(formLabel("Mode baca-saja: pembaruan status tersedia di tab Update Status."),BorderLayout.CENTER);
            footer.add(reloadTasks,BorderLayout.EAST); reloadTasks.addActionListener(e->refresh());
        } else if(petugasView) {
            footer=UiSupport.card();footer.setLayout(new BorderLayout(8,6));
            currentStatus.setFont(UiSupport.SEMIBOLD_FONT);
            JPanel fields=new JPanel(new BorderLayout(8,5));
            fields.setOpaque(false);
            JPanel statusField=new JPanel(new BorderLayout(6,4));
            statusField.setOpaque(false);
            statusField.add(currentStatus,BorderLayout.NORTH);
            statusField.add(fieldColumn("Status baru",next),BorderLayout.CENTER);
            petugasNote.setLineWrap(true); petugasNote.setWrapStyleWord(true);
            JScrollPane noteScroll=new JScrollPane(petugasNote); noteScroll.setPreferredSize(new Dimension(360,72));
            JPanel noteField=new JPanel(new BorderLayout(4,3));
            noteField.setOpaque(false);
            noteField.add(formLabel("Catatan lapangan"),BorderLayout.NORTH); noteField.add(noteScroll,BorderLayout.CENTER);
            fields.add(statusField,BorderLayout.NORTH); fields.add(noteField,BorderLayout.CENTER);
            JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));
            actions.setOpaque(false);
            JButton reloadTasks=UiSupport.secondaryButton("Muat Ulang");
            actions.add(reloadTasks); actions.add(update);
            footer.add(fields,BorderLayout.CENTER); footer.add(actions,BorderLayout.EAST);
            reloadTasks.addActionListener(e->refresh());
        } else {
            footer=UiSupport.card();footer.setLayout(new FlowLayout(FlowLayout.LEFT));
            footer.add(formLabel("Status berikutnya")); footer.add(next);
            footer.add(formLabel("Catatan")); footer.add(note); footer.add(update); footer.add(reload);
        }
        add(footer,BorderLayout.SOUTH);
        incidents.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()) loadHistory();});
        update.addActionListener(e->updateStatus()); reload.addActionListener(e->refresh()); refresh();
        if(coordinatorView || petugasView) addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent event) { refresh(); }
        });
    }

    private JLabel formLabel(String text) {
        JLabel label=new JLabel(text);
        label.setFont(UiSupport.BODY_FONT);
        label.setForeground(UiSupport.TEXT);
        return label;
    }

    private JPanel fieldColumn(String text,JComponent input) {
        JPanel field=new JPanel();
        field.setOpaque(false);
        field.setLayout(new BoxLayout(field,BoxLayout.Y_AXIS));
        JLabel label=formLabel(text);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.add(label);
        field.add(Box.createVerticalStrut(4));
        field.add(input);
        return field;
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
            incidents.getColumnModel().getColumn(3).setCellRenderer(new PrioritasBadgeRenderer());
            incidents.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());
            incidents.getColumnModel().getColumn(1).setPreferredWidth(115);
            incidents.getColumnModel().getColumn(3).setPreferredWidth(135);
            incidents.getColumnModel().getColumn(4).setPreferredWidth(165);
            incidents.getColumnModel().getColumn(5).setPreferredWidth(260);
            incidentEmpty.setText(items.isEmpty()?"Belum ada kejadian atau tugas yang perlu ditangani.":"");
            ((CardLayout)incidentContent.getLayout()).show(incidentContent,items.isEmpty()?"empty":"table");
            loadHistory();
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void loadHistory() {
        history.setModel(new DefaultTableModel(new Object[0][5],new Object[]{"Waktu","Status lama","Status baru","Catatan","ID pengguna"}));
        history.getColumnModel().getColumn(1).setCellRenderer(new StatusBadgeRenderer());
        history.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());
        int id=UiSupport.selectedId(incidents);
        next.removeAllItems();
        if(id<0) {
            historyEmpty.setText("Pilih kejadian untuk melihat riwayat perubahan.");
            ((CardLayout)historyContent.getLayout()).show(historyContent,"empty");
            linkedLocations.setText("Lokasi tertaut: belum ada");
            if(petugasView) taskDetail.setText("Pilih tugas untuk melihat detail.");
            if(petugasView) currentStatus.setText("Status saat ini: pilih tugas");
            return;
        }
        try {
            Kejadian event=app.kejadian().cari(id);
            if(event==null) {
                historyEmpty.setText("Riwayat perubahan tidak tersedia.");
                ((CardLayout)historyContent.getLayout()).show(historyContent,"empty");
                return;
            }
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
            history.getColumnModel().getColumn(1).setCellRenderer(new StatusBadgeRenderer());
            history.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());
            history.getColumnModel().getColumn(1).setPreferredWidth(135);
            history.getColumnModel().getColumn(2).setPreferredWidth(135);
            historyEmpty.setText(rows.length==0?"Belum ada riwayat perubahan untuk kejadian ini.":"");
            ((CardLayout)historyContent.getLayout()).show(historyContent,rows.length==0?"empty":"table");
            boolean activeStaff=event.getAlokasiPetugas().stream().anyMatch(allocation->allocation.getWaktuSelesai()==null);
            if(coordinatorView && event.getStatus()==StatusKejadian.TERVERIFIKASI && activeStaff)
                next.addItem(StatusKejadian.DALAM_PENANGANAN);
            if((coordinatorView || petugasView) && event.getStatus()==StatusKejadian.DALAM_PENANGANAN)
                next.addItem(StatusKejadian.SELESAI);
            linkedLocations.setText("Lokasi tertaut: "+(event.getLokasiPengungsian().isEmpty()?"belum ada":
                event.getLokasiPengungsian().stream().map(LokasiPengungsian::getNama).collect(java.util.stream.Collectors.joining(", "))));
                linkedLocations.setFont(UiSupport.BODY_FONT);
            linkedLocations.setToolTipText(linkedLocations.getText());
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
