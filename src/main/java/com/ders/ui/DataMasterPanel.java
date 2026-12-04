package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Administrasi CRUD pengguna, petugas, peralatan, dan jenis bencana. */
public class DataMasterPanel extends JPanel {
    private final Pengguna admin;
    private final AppContext app;
    public DataMasterPanel(Pengguna admin,AppContext app) {
        this.admin=admin; this.app=app; setLayout(new BorderLayout()); setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        JTabbedPane tabs=new JTabbedPane();
        tabs.addTab("Pengguna",new MasterTable<>("pengguna"));
        tabs.addTab("Petugas",new MasterTable<>("petugas"));
        tabs.addTab("Peralatan",new MasterTable<>("peralatan"));
        tabs.addTab("Jenis Bencana",new MasterTable<>("jenis"));
        add(tabs,BorderLayout.CENTER);
    }
    private final class MasterTable<T> extends JPanel {
        private final String kind;
        private final JTable table=UiSupport.table(new Object[0][0],new Object[]{"ID"});
        MasterTable(String kind) {
            this.kind=kind; setLayout(new BorderLayout(8,8)); add(UiSupport.scroll(table),BorderLayout.CENTER);
            JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT)); JButton add=UiSupport.button("Tambah"),edit=new JButton("Ubah"),remove=new JButton("Hapus"),reload=new JButton("Muat Ulang");
            actions.add(reload); if(!"pengguna".equals(kind)) actions.add(remove); actions.add(edit); actions.add(add); add(actions,BorderLayout.SOUTH);
            add.addActionListener(e->edit(null)); edit.addActionListener(e->edit(selected())); remove.addActionListener(e->remove()); reload.addActionListener(e->refresh());
            refresh();
        }
        private Object selected() {
            int id=UiSupport.selectedId(table); if(id<0)return null;
            try {
                return switch(kind) {
                    case "pengguna" -> app.master().semuaPengguna().stream().filter(x->x.getIdPengguna()==id).findFirst().orElse(null);
                    case "petugas" -> app.master().semuaPetugas().stream().filter(x->x.getId()==id).findFirst().orElse(null);
                    case "peralatan" -> app.master().semuaPeralatan().stream().filter(x->x.getId()==id).findFirst().orElse(null);
                    default -> app.master().semuaJenis().stream().filter(x->x.getIdJenis()==id).findFirst().orElse(null);
                };
            }catch(DersException ex){UiSupport.error(this,ex);return null;}
        }
        private void refresh() {
            try {
                Object[][] rows;
                String[] columns;
                switch(kind) {
                    case "pengguna" -> {
                        List<Pengguna> items=app.master().semuaPengguna(); columns=new String[]{"ID","Nama","Username","Peran","Aktif"};
                        rows=new Object[items.size()][5]; for(int i=0;i<items.size();i++){Pengguna u=items.get(i);rows[i]=new Object[]{u.getIdPengguna(),u.getNama(),u.getUsername(),u.getPeran(),u.isAktif()?"Aktif":"Nonaktif"};}
                    }
                    case "petugas" -> {
                        List<Petugas> items=app.master().semuaPetugas(); columns=new String[]{"ID","Nama","Keahlian","Telepon","Status","ID Pengguna"};
                        rows=new Object[items.size()][6]; for(int i=0;i<items.size();i++){Petugas p=items.get(i);rows[i]=new Object[]{p.getId(),p.getNama(),p.getKeahlian(),p.getNoTelepon(),p.getStatus(),p.getIdPengguna()};}
                    }
                    case "peralatan" -> {
                        List<Peralatan> items=app.master().semuaPeralatan(); columns=new String[]{"ID","Nama","Kategori","Stok Total","Tersedia"};
                        rows=new Object[items.size()][5]; for(int i=0;i<items.size();i++){Peralatan p=items.get(i);rows[i]=new Object[]{p.getId(),p.getNama(),p.getKategori(),p.getStokTotal(),p.getStokTersedia()};}
                    }
                    default -> {
                        List<JenisBencana> items=app.master().semuaJenis(); columns=new String[]{"ID","Nama Jenis"};
                        rows=new Object[items.size()][2]; for(int i=0;i<items.size();i++){JenisBencana j=items.get(i);rows[i]=new Object[]{j.getIdJenis(),j.getNamaJenis()};}
                    }
                }
                table.setModel(new DefaultTableModel(rows,columns){@Override public boolean isCellEditable(int r,int c){return false;}});
                table.getColumnModel().getColumn(0).setMinWidth(0);table.getColumnModel().getColumn(0).setMaxWidth(0);
            }catch(DersException ex){UiSupport.error(this,ex);}
        }
        private void edit(Object value) {
            try {
                switch(kind) {
                    case "pengguna" -> editUser((Pengguna)value);
                    case "petugas" -> editStaff((Petugas)value);
                    case "peralatan" -> editEquipment((Peralatan)value);
                    default -> editKind((JenisBencana)value);
                }
                refresh();
            } catch(Exception ex) { UiSupport.error(this,ex); }
        }
        private void editUser(Pengguna current) throws DersException {
            JTextField name=new JTextField(current==null?"":current.getNama()),username=new JTextField(current==null?"":current.getUsername());
            JComboBox<Peran> role=new JComboBox<>(Peran.values()); JCheckBox active=new JCheckBox("Akun aktif",current==null||current.isAktif());
            if(current!=null) role.setSelectedItem(current.getPeran());
            JPasswordField password=new JPasswordField(16);
            JPanel form=new JPanel(new GridLayout(0,2,6,6));
            form.add(new JLabel("Nama"));form.add(name);form.add(new JLabel("Username"));form.add(username);
            form.add(new JLabel("Peran"));form.add(role);form.add(new JLabel(current==null?"Password awal":"Password baru (opsional)"));form.add(password);form.add(new JLabel("Status"));form.add(active);
            if(JOptionPane.showConfirmDialog(this,form,current==null?"Tambah Pengguna":"Ubah Pengguna",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
            String hash=current==null?"setup":current.getPasswordHash();
            Pengguna user=PenggunaFactory.buat((Peran)role.getSelectedItem(),current==null?0:current.getIdPengguna(),name.getText(),username.getText(),hash,active.isSelected());
            String plain=new String(password.getPassword());
            if(current==null && plain.isBlank()) throw new IllegalArgumentException("Password awal wajib diisi.");
            app.master().simpanPengguna(user,plain,admin);
        }
        private void editStaff(Petugas current) throws DersException {
            JTextField name=new JTextField(current==null?"":current.getNama()),skill=new JTextField(current==null?"":current.getKeahlian()),phone=new JTextField(current==null?"":current.getNoTelepon());
            JComboBox<StatusPetugas> status=new JComboBox<>(StatusPetugas.values()); if(current!=null)status.setSelectedItem(current.getStatus());
            JPanel form=new JPanel(new GridLayout(0,2,6,6));form.add(new JLabel("Nama"));form.add(name);form.add(new JLabel("Keahlian"));form.add(skill);
            form.add(new JLabel("Telepon"));form.add(phone);form.add(new JLabel("Status"));form.add(status);
            if(JOptionPane.showConfirmDialog(this,form,"Data Petugas",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
            Petugas p=new Petugas(current==null?0:current.getId(),name.getText(),skill.getText(),phone.getText(),(StatusPetugas)status.getSelectedItem(),current==null?null:current.getIdPengguna());
            app.master().simpanPetugas(p,admin);
        }
        private void editEquipment(Peralatan current) throws DersException {
            JTextField name=new JTextField(current==null?"":current.getNama()),category=new JTextField(current==null?"":current.getKategori());
            JTextField total=new JTextField(current==null?"0":String.valueOf(current.getStokTotal())),available=new JTextField(current==null?"0":String.valueOf(current.getStokTersedia()));
            JPanel form=new JPanel(new GridLayout(0,2,6,6));form.add(new JLabel("Nama"));form.add(name);form.add(new JLabel("Kategori"));form.add(category);
            form.add(new JLabel("Stok total"));form.add(total);form.add(new JLabel("Stok tersedia"));form.add(available);
            if(JOptionPane.showConfirmDialog(this,form,"Data Peralatan",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
            Peralatan item=new Peralatan(current==null?0:current.getId(),name.getText(),category.getText(),Integer.parseInt(total.getText()),Integer.parseInt(available.getText()));
            app.master().simpanPeralatan(item,admin);
        }
        private void editKind(JenisBencana current) throws DersException {
            String name=UiSupport.input(this,"Nama jenis bencana",current==null?"":current.getNamaJenis()); if(name==null)return;
            app.master().simpanJenis(new JenisBencana(current==null?0:current.getIdJenis(),name),admin);
        }
        private void remove() {
            int id=UiSupport.selectedId(table); if(id<0)return;
            if(JOptionPane.showConfirmDialog(this,"Hapus data master terpilih?","Konfirmasi",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
            try { app.master().hapus(kind,id,admin);refresh(); } catch(DersException ex) { UiSupport.error(this,ex); }
        }
    }
}
