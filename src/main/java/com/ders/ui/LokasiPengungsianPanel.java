package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.exception.DataTidakValidException;
import com.ders.model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

/** CRUD lokasi, pembaruan penghuni, dan tautan lokasi ke kejadian. */
public class LokasiPengungsianPanel extends JPanel {
    private final Pengguna actor;
    private final AppContext app;
    private final JTable table=UiSupport.table(new Object[0][0],new Object[]{"ID","Nama","Alamat","Kapasitas","Terisi","Sisa","Kontak"});
    private final JButton editButton=UiSupport.secondaryButton("Ubah");
    private final JButton removeButton=UiSupport.dangerButton("Hapus");
    private final JButton crowdButton=UiSupport.secondaryButton("Update Jumlah Pengungsi");
    private final JButton linkButton=UiSupport.secondaryButton("Tautkan ke Kejadian");
    private final JButton unlinkButton=UiSupport.secondaryButton("Lepas Tautan");
    public LokasiPengungsianPanel(Pengguna actor,AppContext app) {
        this.actor=actor; this.app=app; setLayout(new BorderLayout(12,12)); setBackground(UiSupport.LIGHT);
        setBorder(BorderFactory.createEmptyBorder(18,20,18,20));
        JLabel heading=UiSupport.title("Lokasi Pengungsian");
        JPanel header=new JPanel(new BorderLayout(6,8)); header.setOpaque(false); header.add(heading,BorderLayout.NORTH);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0)); JButton add=UiSupport.button("Tambah"),reload=UiSupport.secondaryButton("Muat Ulang");
        actions.setOpaque(false);
        actions.add(reload); actions.add(unlinkButton); actions.add(linkButton); actions.add(crowdButton);
        actions.add(removeButton); actions.add(editButton); actions.add(add); header.add(actions,BorderLayout.CENTER); add(header,BorderLayout.NORTH);
        add(UiSupport.sectionCard("DAFTAR LOKASI",UiSupport.scroll(table)),BorderLayout.CENTER);
        reload.addActionListener(e->refresh()); add.addActionListener(e->edit(null));
        editButton.addActionListener(e->editSelected()); removeButton.addActionListener(e->remove());
        crowdButton.addActionListener(e->updateCrowd()); linkButton.addActionListener(e->editLinks(false)); unlinkButton.addActionListener(e->editLinks(true));
        table.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())updateActions();});
        refresh();
        addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent event) { refresh(); }
        });
    }
    private void updateActions() {
        boolean selected=table.getSelectedRow()>=0;
        editButton.setEnabled(selected); removeButton.setEnabled(selected); crowdButton.setEnabled(selected);
        linkButton.setEnabled(selected); unlinkButton.setEnabled(selected);
    }
    private LokasiPengungsian selected() {
        int id=UiSupport.selectedId(table); if(id<0)return null;
        try{return app.pengungsian().semua().stream().filter(l->l.getIdLokasi()==id).findFirst().orElse(null);}catch(DersException ex){UiSupport.error(this,ex);return null;}
    }
    private void refresh() {
        try {
            List<LokasiPengungsian> items=app.pengungsian().semua(); Object[][] rows=new Object[items.size()][7];
            for(int i=0;i<items.size();i++){LokasiPengungsian l=items.get(i);rows[i]=new Object[]{l.getIdLokasi(),l.getNama(),l.getAlamat(),l.getKapasitas(),l.getJumlahPengungsi(),l.sisaKapasitas(),l.getKontak()};}
            table.setModel(new DefaultTableModel(rows,new Object[]{"ID","Nama","Alamat","Kapasitas","Terisi","Sisa","Kontak"}){@Override public boolean isCellEditable(int r,int c){return false;}});
            table.getColumnModel().getColumn(0).setMinWidth(0);table.getColumnModel().getColumn(0).setMaxWidth(0);
            table.getColumnModel().getColumn(4).setCellRenderer(new OccupancyBadgeRenderer());
            table.getColumnModel().getColumn(1).setPreferredWidth(190);
            table.getColumnModel().getColumn(2).setPreferredWidth(300);
            table.getColumnModel().getColumn(3).setPreferredWidth(110);
            table.getColumnModel().getColumn(4).setPreferredWidth(120);
            table.getColumnModel().getColumn(5).setPreferredWidth(100);
            table.getColumnModel().getColumn(6).setPreferredWidth(150);
            table.getSelectionModel().clearSelection(); updateActions();
        }catch(DersException ex){UiSupport.error(this,ex);}
    }
    private void edit(LokasiPengungsian existing) {
        JTextField name=new JTextField(existing==null?"":existing.getNama()),address=new JTextField(existing==null?"":existing.getAlamat());
        JTextField capacity=new JTextField(existing==null?"100":String.valueOf(existing.getKapasitas())),occupancy=new JTextField(existing==null?"0":String.valueOf(existing.getJumlahPengungsi()));
        JTextField contact=new JTextField(existing==null?"":existing.getKontak());
        JTextField lat=new JTextField(existing==null||existing.getLatitude()==null?"":existing.getLatitude().toString()),lon=new JTextField(existing==null||existing.getLongitude()==null?"":existing.getLongitude().toString());
        for(JTextField field:List.of(name,address,capacity,occupancy,contact,lat,lon)) UiSupport.styleInput(field);
        JPanel form=new JPanel(new GridLayout(0,2,6,6));
        form.setOpaque(false);
        form.add(new JLabel("Nama"));form.add(name);form.add(new JLabel("Alamat"));form.add(address);
        form.add(new JLabel("Kapasitas"));form.add(capacity);form.add(new JLabel("Jumlah pengungsi"));form.add(occupancy);
        form.add(new JLabel("Kontak"));form.add(contact);form.add(new JLabel("Latitude"));form.add(lat);form.add(new JLabel("Longitude"));form.add(lon);
        styleFormLabels(form);
        JPanel dialog=UiSupport.sectionCard("INFORMASI LOKASI",form);
        if(JOptionPane.showConfirmDialog(this,dialog,existing==null?"Tambah Lokasi":"Ubah Lokasi",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION) {
            try {
                if(name.getText().isBlank()) throw new DataTidakValidException("Nama lokasi wajib diisi.");
                if(address.getText().isBlank()) throw new DataTidakValidException("Alamat lokasi wajib diisi.");
                int capacityValue=parseInteger(capacity.getText(),"Kapasitas");
                int occupancyValue=parseInteger(occupancy.getText(),"Jumlah pengungsi");
                if(capacityValue<=0) throw new DataTidakValidException("Kapasitas harus lebih dari nol.");
                if(existing!=null && capacityValue<existing.getJumlahPengungsi())
                    throw new DataTidakValidException("Kapasitas baru tidak boleh lebih kecil dari jumlah pengungsi saat ini.");
                Double latitude=parseOptionalDouble(lat.getText(),"Latitude");
                Double longitude=parseOptionalDouble(lon.getText(),"Longitude");
                LokasiPengungsian l=new LokasiPengungsian(existing==null?0:existing.getIdLokasi(),name.getText(),address.getText(),
                    latitude,longitude,capacityValue,occupancyValue,contact.getText());
                app.pengungsian().simpan(l,actor); refresh();
                JOptionPane.showMessageDialog(this,"Data lokasi berhasil disimpan.","DERS",JOptionPane.INFORMATION_MESSAGE);
            }catch(Exception ex){UiSupport.error(this,ex);}
        }
    }
    private int parseInteger(String value,String label) throws DataTidakValidException {
        try { return Integer.parseInt(value.trim()); }
        catch(NumberFormatException ex) { throw new DataTidakValidException(label+" harus berupa angka bulat."); }
    }
    private Double parseOptionalDouble(String value,String label) throws DataTidakValidException {
        if(value==null || value.isBlank()) return null;
        try { return Double.valueOf(value.trim()); }
        catch(NumberFormatException ex) { throw new DataTidakValidException(label+" harus berupa angka."); }
    }
    private void editSelected() {
        LokasiPengungsian location=selected();
        if(location==null) { JOptionPane.showMessageDialog(this,"Pilih lokasi yang ingin diubah."); return; }
        edit(location);
    }
    private void remove() {
        int id=UiSupport.selectedId(table); if(id<0){JOptionPane.showMessageDialog(this,"Pilih lokasi yang ingin dihapus.");return;}
        if(JOptionPane.showConfirmDialog(this,"Hapus lokasi yang dipilih?","Konfirmasi",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try{app.pengungsian().hapus(id,actor);refresh();JOptionPane.showMessageDialog(this,"Lokasi berhasil dihapus.","DERS",JOptionPane.INFORMATION_MESSAGE);}catch(DersException ex){UiSupport.error(this,ex);}
    }
    private void updateCrowd() {
        LokasiPengungsian location=selected(); if(location==null){JOptionPane.showMessageDialog(this,"Pilih lokasi terlebih dahulu.");return;}
        JPanel form=new JPanel(new GridLayout(0,2,6,6));
        form.setOpaque(false);
        form.add(new JLabel("Kapasitas")); form.add(new JLabel(String.valueOf(location.getKapasitas())));
        form.add(new JLabel("Jumlah saat ini")); form.add(new JLabel(String.valueOf(location.getJumlahPengungsi())));
        form.add(new JLabel("Sisa kapasitas")); form.add(new JLabel(String.valueOf(location.sisaKapasitas())));
        JSpinner amount=new JSpinner(new SpinnerNumberModel(location.getJumlahPengungsi(),0,Integer.MAX_VALUE,1));
        UiSupport.styleSpinner(amount);
        form.add(new JLabel("Jumlah baru")); form.add(amount);
        styleFormLabels(form);
        if(JOptionPane.showConfirmDialog(this,UiSupport.sectionCard("KAPASITAS PENGUNGSI",form),
            "Update Jumlah Pengungsi",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        try{app.pengungsian().updateJumlahPengungsi(location.getIdLokasi(),(Integer)amount.getValue(),actor);refresh();
            JOptionPane.showMessageDialog(this,"Jumlah pengungsi berhasil diperbarui.","DERS",JOptionPane.INFORMATION_MESSAGE);
        }catch(DersException ex){UiSupport.error(this,ex);}
    }

    private void styleFormLabels(JPanel form) {
        for(Component component:form.getComponents()) {
            if(component instanceof JLabel label) {
                label.setFont(UiSupport.BODY_FONT);
                label.setForeground(UiSupport.TEXT);
            }
        }
    }

    private void editLinks(boolean remove) {
        LokasiPengungsian location=selected(); if(location==null)return;
        try {
            List<Kejadian> incidents=app.kejadian().semua().stream()
                .filter(event->event.getStatus()==StatusKejadian.TERVERIFIKASI||event.getStatus()==StatusKejadian.DALAM_PENANGANAN).toList();
            if(incidents.isEmpty()) { JOptionPane.showMessageDialog(this,"Tidak ada kejadian terverifikasi atau dalam penanganan."); return; }
            Kejadian event=(Kejadian)JOptionPane.showInputDialog(this,"Pilih kejadian","Tautkan Lokasi",
                JOptionPane.PLAIN_MESSAGE,null,incidents.toArray(),incidents.get(0));
            if(event==null)return;
            List<LokasiPengungsian> linked=event.getLokasiPengungsian().stream()
                .filter(item->item.getIdLokasi()==location.getIdLokasi()).toList();
            String relation=linked.isEmpty()?"Lokasi ini belum tertaut ke kejadian.":"Lokasi ini sudah tertaut ke kejadian.";
            if(remove && linked.isEmpty()) { JOptionPane.showMessageDialog(this,relation); return; }
            if(!remove && !linked.isEmpty()) { JOptionPane.showMessageDialog(this,relation); return; }
            String question=remove?"Lepas tautan lokasi dari kejadian?":"Tautkan lokasi ke kejadian?";
            if(JOptionPane.showConfirmDialog(this,question,"Konfirmasi Tautan",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
            if(remove) app.kejadian().lepasLokasi(event.getIdKejadian(),List.of(location.getIdLokasi()),actor);
            else app.kejadian().tautkanLokasi(event.getIdKejadian(),List.of(location.getIdLokasi()),actor);
            refresh();
            JOptionPane.showMessageDialog(this,remove?"Tautan berhasil dilepas.":"Lokasi berhasil ditautkan.","DERS",JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception ex){UiSupport.error(this,ex);}
    }
}
