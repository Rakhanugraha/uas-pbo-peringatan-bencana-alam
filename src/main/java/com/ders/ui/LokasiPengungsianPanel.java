package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** CRUD lokasi, pembaruan penghuni, dan tautan lokasi ke kejadian. */
public class LokasiPengungsianPanel extends JPanel {
    private final Pengguna actor;
    private final AppContext app;
    private final JTable table=UiSupport.table(new Object[0][0],new Object[]{"ID","Nama","Alamat","Kapasitas","Terisi","Sisa","Kontak"});
    public LokasiPengungsianPanel(Pengguna actor,AppContext app) {
        this.actor=actor; this.app=app; setLayout(new BorderLayout(8,8)); setBorder(BorderFactory.createEmptyBorder(15,15,15,15));
        JLabel heading=new JLabel("Lokasi Pengungsian"); heading.setFont(new Font("Segoe UI",Font.BOLD,18)); add(heading,BorderLayout.NORTH);
        add(UiSupport.scroll(table),BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT)); JButton add=UiSupport.button("Tambah"),edit=new JButton("Ubah"),crowd=new JButton("Update Pengungsi"),link=new JButton("Tautkan ke Kejadian"),remove=new JButton("Hapus"),reload=new JButton("Muat Ulang");
        actions.add(reload); actions.add(link); actions.add(crowd); actions.add(remove); actions.add(edit); actions.add(add); add(actions,BorderLayout.SOUTH);
        reload.addActionListener(e->refresh()); add.addActionListener(e->edit(null)); edit.addActionListener(e->edit(selected())); remove.addActionListener(e->remove()); crowd.addActionListener(e->updateCrowd()); link.addActionListener(e->link());
        refresh();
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
        }catch(DersException ex){UiSupport.error(this,ex);}
    }
    private void edit(LokasiPengungsian existing) {
        JTextField name=new JTextField(existing==null?"":existing.getNama()),address=new JTextField(existing==null?"":existing.getAlamat());
        JTextField capacity=new JTextField(existing==null?"100":String.valueOf(existing.getKapasitas())),occupancy=new JTextField(existing==null?"0":String.valueOf(existing.getJumlahPengungsi()));
        JTextField contact=new JTextField(existing==null?"":existing.getKontak());
        JTextField lat=new JTextField(existing==null||existing.getLatitude()==null?"":existing.getLatitude().toString()),lon=new JTextField(existing==null||existing.getLongitude()==null?"":existing.getLongitude().toString());
        JPanel form=new JPanel(new GridLayout(0,2,6,6));
        form.add(new JLabel("Nama"));form.add(name);form.add(new JLabel("Alamat"));form.add(address);
        form.add(new JLabel("Kapasitas"));form.add(capacity);form.add(new JLabel("Jumlah pengungsi"));form.add(occupancy);
        form.add(new JLabel("Kontak"));form.add(contact);form.add(new JLabel("Latitude"));form.add(lat);form.add(new JLabel("Longitude"));form.add(lon);
        if(JOptionPane.showConfirmDialog(this,form,existing==null?"Tambah Lokasi":"Ubah Lokasi",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION) {
            try {
                LokasiPengungsian l=new LokasiPengungsian(existing==null?0:existing.getIdLokasi(),name.getText(),address.getText(),
                    lat.getText().isBlank()?null:Double.valueOf(lat.getText()),lon.getText().isBlank()?null:Double.valueOf(lon.getText()),
                    Integer.parseInt(capacity.getText()),Integer.parseInt(occupancy.getText()),contact.getText());
                app.pengungsian().simpan(l,actor); refresh();
            }catch(Exception ex){UiSupport.error(this,ex);}
        }
    }
    private void remove() {
        int id=UiSupport.selectedId(table); if(id<0)return;
        if(JOptionPane.showConfirmDialog(this,"Hapus lokasi yang dipilih?","Konfirmasi",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try{app.pengungsian().hapus(id,actor);refresh();}catch(DersException ex){UiSupport.error(this,ex);}
    }
    private void updateCrowd() {
        int id=UiSupport.selectedId(table); if(id<0)return;
        String value=UiSupport.input(this,"Jumlah pengungsi terbaru","0"); if(value==null)return;
        try{app.pengungsian().updateJumlahPengungsi(id,Integer.parseInt(value),actor);refresh();}catch(Exception ex){UiSupport.error(this,ex);}
    }
    private void link() {
        LokasiPengungsian location=selected(); if(location==null)return;
        try {
            List<Kejadian> incidents=app.kejadian().semua();
            Kejadian choice=(Kejadian)JOptionPane.showInputDialog(this,"Pilih kejadian","Tautkan Lokasi",JOptionPane.PLAIN_MESSAGE,null,incidents.toArray(),incidents.isEmpty()?null:incidents.get(0));
            if(choice!=null){app.kejadian().tautkanLokasi(choice.getIdKejadian(),location.getIdLokasi(),actor);JOptionPane.showMessageDialog(this,"Lokasi berhasil ditautkan.");}
        }catch(Exception ex){UiSupport.error(this,ex);}
    }
}
