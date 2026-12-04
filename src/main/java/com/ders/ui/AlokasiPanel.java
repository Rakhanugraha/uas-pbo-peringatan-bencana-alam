package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.*;

import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/** Form pemilihan petugas dan stok untuk alokasi atomik. */
public class AlokasiPanel extends JPanel {
    private final Pengguna actor;
    private final AppContext app;
    private final JComboBox<Kejadian> incident=new JComboBox<>();
    private final JPanel staffPanel=new JPanel();
    private final JPanel equipmentPanel=new JPanel();
    private final Map<Integer,JCheckBox> staffChecks=new LinkedHashMap<>();
    private final Map<Integer,JSpinner> equipmentInputs=new LinkedHashMap<>();
    private final JLabel status=new JLabel("Pilih kejadian yang sudah diverifikasi.");
    public AlokasiPanel(Pengguna actor,AppContext app) {
        this.actor=actor; this.app=app; setLayout(new BorderLayout(10,10)); setBorder(BorderFactory.createEmptyBorder(15,15,15,15));
        JPanel top=new JPanel(new FlowLayout(FlowLayout.LEFT)); top.add(new JLabel("Kejadian")); incident.setPreferredSize(new Dimension(560,28)); top.add(incident);
        JButton reload=new JButton("Muat Ulang"); top.add(reload); add(top,BorderLayout.NORTH);
        JPanel resources=new JPanel(new GridLayout(1,2,12,0)); resources.setOpaque(false);
        staffPanel.setLayout(new BoxLayout(staffPanel,BoxLayout.Y_AXIS)); equipmentPanel.setLayout(new BoxLayout(equipmentPanel,BoxLayout.Y_AXIS));
        resources.add(section("Petugas tersedia",new JScrollPane(staffPanel))); resources.add(section("Peralatan dan stok",new JScrollPane(equipmentPanel)));
        add(resources,BorderLayout.CENTER);
        JPanel footer=new JPanel(new BorderLayout()); footer.add(status,BorderLayout.CENTER);
        JButton allocate=UiSupport.button("Simpan Alokasi"); footer.add(allocate,BorderLayout.EAST); add(footer,BorderLayout.SOUTH);
        reload.addActionListener(e->load()); incident.addActionListener(e->loadResources()); allocate.addActionListener(e->allocate());
        load();
    }
    private JPanel section(String title,Component body) {
        JPanel p=new JPanel(new BorderLayout(6,6)); p.setBorder(BorderFactory.createTitledBorder(title)); p.add(body,BorderLayout.CENTER); return p;
    }
    private void load() {
        try {
            incident.removeAllItems();
            for(Kejadian k:app.kejadian().semua()) if(k.getStatus()==StatusKejadian.TERVERIFIKASI || k.getStatus()==StatusKejadian.DALAM_PENANGANAN) incident.addItem(k);
            loadResources();
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void loadResources() {
        try {
            staffPanel.removeAll(); staffChecks.clear();
            for(Petugas p:app.master().semuaPetugas()) if(p.getStatus()==StatusPetugas.TERSEDIA) {
                JCheckBox check=new JCheckBox(p.getNama()+" — "+p.getKeahlian()); check.setOpaque(false); staffChecks.put(p.getId(),check); staffPanel.add(check);
            }
            equipmentPanel.removeAll(); equipmentInputs.clear();
            for(Peralatan e:app.master().semuaPeralatan()) {
                JPanel row=new JPanel(new FlowLayout(FlowLayout.LEFT)); row.setOpaque(false);
                row.add(new JLabel(e.getNama()+" (stok "+e.getStokTersedia()+")"));
                JSpinner quantity=new JSpinner(new SpinnerNumberModel(0,0,e.getStokTersedia(),1)); row.add(quantity);
                equipmentInputs.put(e.getId(),quantity); equipmentPanel.add(row);
            }
            staffPanel.revalidate(); equipmentPanel.revalidate(); staffPanel.repaint(); equipmentPanel.repaint();
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void allocate() {
        Kejadian selected=(Kejadian)incident.getSelectedItem();
        if(selected==null) { JOptionPane.showMessageDialog(this,"Tidak ada kejadian yang dapat dialokasikan."); return; }
        List<Integer> staff=new ArrayList<>(); staffChecks.forEach((id,check)->{if(check.isSelected())staff.add(id);});
        Map<Integer,Integer> equipment=new LinkedHashMap<>();
        equipmentInputs.forEach((id,spinner)->{int amount=(Integer)spinner.getValue();if(amount>0)equipment.put(id,amount);});
        try {
            app.penanganan().alokasikan(selected.getIdKejadian(),staff,equipment,actor);
            status.setText("Alokasi tersimpan secara atomik."); load();
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
}
