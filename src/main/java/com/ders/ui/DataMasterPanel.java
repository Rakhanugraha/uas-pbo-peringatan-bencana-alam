package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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
            this.kind=kind; setLayout(new BorderLayout(8,8));
            JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT)); JButton add=UiSupport.button("Tambah"),edit=new JButton("Ubah"),remove=new JButton("Hapus"),reload=new JButton("Muat Ulang");
            if("pengguna".equals(kind)) remove.setText("Hapus (Nonaktifkan)");
            actions.add(reload); actions.add(remove); actions.add(edit); actions.add(add);
            add(actions,BorderLayout.NORTH); add(UiSupport.scroll(table),BorderLayout.CENTER);
            add.addActionListener(e->edit(null)); edit.addActionListener(e->editSelected()); remove.addActionListener(e->remove()); reload.addActionListener(e->refresh());
            table.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent event) {
                    if(event.getClickCount()==2 && table.rowAtPoint(event.getPoint())>=0) editSelected();
                }
            });
            refresh();
        }
        private Object selected() {
            int id=UiSupport.selectedId(table); if(id<0)return null;
            try {
                return switch(kind) {
                    case "pengguna" -> app.master().semuaPengguna(admin).stream().filter(x->x.getIdPengguna()==id).findFirst().orElse(null);
                    case "petugas" -> app.master().semuaPetugas(admin).stream().filter(x->x.getId()==id).findFirst().orElse(null);
                    case "peralatan" -> app.master().semuaPeralatan(admin).stream().filter(x->x.getId()==id).findFirst().orElse(null);
                    default -> app.master().semuaJenis(admin).stream().filter(x->x.getIdJenis()==id).findFirst().orElse(null);
                };
            }catch(DersException ex){UiSupport.error(this,ex);return null;}
        }
        private void refresh() {
            try {
                Object[][] rows;
                String[] columns;
                switch(kind) {
                    case "pengguna" -> {
                        List<Pengguna> items=app.master().semuaPengguna(admin); columns=new String[]{"ID","Nama","Username","Peran","Aktif"};
                        rows=new Object[items.size()][5]; for(int i=0;i<items.size();i++){Pengguna u=items.get(i);rows[i]=new Object[]{u.getIdPengguna(),u.getNama(),u.getUsername(),u.getPeran(),u.isAktif()?"Aktif":"Nonaktif"};}
                    }
                    case "petugas" -> {
                        List<Petugas> items=app.master().semuaPetugas(admin); columns=new String[]{"ID","Nama","Keahlian","Telepon","Status","ID Pengguna"};
                        rows=new Object[items.size()][6]; for(int i=0;i<items.size();i++){Petugas p=items.get(i);rows[i]=new Object[]{p.getId(),p.getNama(),p.getKeahlian(),p.getNoTelepon(),p.getStatus(),p.getIdPengguna()};}
                    }
                    case "peralatan" -> {
                        List<Peralatan> items=app.master().semuaPeralatan(admin); columns=new String[]{"ID","Nama","Kategori","Stok Total","Tersedia"};
                        rows=new Object[items.size()][5]; for(int i=0;i<items.size();i++){Peralatan p=items.get(i);rows[i]=new Object[]{p.getId(),p.getNama(),p.getKategori(),p.getStokTotal(),p.getStokTersedia()};}
                    }
                    default -> {
                        List<JenisBencana> items=app.master().semuaJenis(admin); columns=new String[]{"ID","Nama Jenis"};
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
        private void editSelected() {
            Object value=selected();
            if(value==null) {
                JOptionPane.showMessageDialog(this,"Pilih baris yang ingin diubah.","Data Master",JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            edit(value);
        }
        private void editUser(Pengguna current) throws DersException {
            JTextField name=new JTextField(current==null?"":current.getNama()),username=new JTextField(current==null?"":current.getUsername());
            JComboBox<Peran> role=new JComboBox<>(Peran.values()); JCheckBox active=new JCheckBox("Akun aktif",current==null||current.isAktif());
            if(current!=null) role.setSelectedItem(current.getPeran());
            JPasswordField password=new JPasswordField(16);
            JPanel form=new JPanel(new GridLayout(0,2,6,6));
            form.add(new JLabel("Nama"));form.add(name);form.add(new JLabel("Username"));form.add(username);
            form.add(new JLabel("Peran"));form.add(role);form.add(new JLabel(current==null?"Password awal":"Password baru (kosongkan jika tidak diubah)"));form.add(password);form.add(new JLabel("Status"));form.add(active);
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
            JComboBox<Pengguna> linkedAccount=new JComboBox<>(); linkedAccount.addItem(null);
            for(Pengguna account:app.master().semuaPengguna(admin)) if(account.getPeran()==Peran.PETUGAS) linkedAccount.addItem(account);
            if(current!=null && current.getIdPengguna()!=null) {
                for(int i=1;i<linkedAccount.getItemCount();i++) {
                    Pengguna account=linkedAccount.getItemAt(i);
                    if(account.getIdPengguna()==current.getIdPengguna()) linkedAccount.setSelectedIndex(i);
                }
            }
            linkedAccount.setRenderer(new DefaultListCellRenderer() {
                @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus) {
                    super.getListCellRendererComponent(list,value,index,selected,focus);
                    setText(value==null?"Tidak ditautkan":value.toString()); return this;
                }
            });
            JPanel form=new JPanel(new GridLayout(0,2,6,6));form.add(new JLabel("Nama"));form.add(name);form.add(new JLabel("Keahlian"));form.add(skill);
            form.add(new JLabel("Telepon"));form.add(phone);form.add(new JLabel("Status"));form.add(status);form.add(new JLabel("Akun PETUGAS (opsional)"));form.add(linkedAccount);
            if(JOptionPane.showConfirmDialog(this,form,"Data Petugas",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
            Pengguna linked=(Pengguna)linkedAccount.getSelectedItem();
            Petugas p=new Petugas(current==null?0:current.getId(),name.getText(),skill.getText(),phone.getText(),(StatusPetugas)status.getSelectedItem(),linked==null?null:linked.getIdPengguna());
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
            int id=UiSupport.selectedId(table);
            if(id<0) { JOptionPane.showMessageDialog(this,"Pilih baris yang ingin dihapus.","Data Master",JOptionPane.INFORMATION_MESSAGE); return; }
            String message="Hapus data master terpilih?";
            if("pengguna".equals(kind)) {
                Pengguna user=(Pengguna)selected();
                if(user==null)return;
                if(!user.isAktif()) {
                    JOptionPane.showMessageDialog(this,"Akun sudah nonaktif. Gunakan Ubah untuk mengaktifkannya kembali.",
                        "Data Master",JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                message="Nonaktifkan akun "+user.getUsername()+"? Akun tidak dihapus permanen.";
            }
            if(JOptionPane.showConfirmDialog(this,message,"Konfirmasi",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
            try {
                if("pengguna".equals(kind)) app.master().nonaktifkanPengguna(id,admin);
                else app.master().hapus(kind,id,admin);
                refresh();
            } catch(DersException ex) { UiSupport.error(this,ex); }
        }
    }
}
