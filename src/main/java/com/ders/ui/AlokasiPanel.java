package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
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
        this.actor=actor; this.app=app; setLayout(new BorderLayout(12,12)); setBackground(UiSupport.LIGHT);
        setBorder(BorderFactory.createEmptyBorder(18,20,18,20));
        incident.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, false);
                setText(value == null ? "Pilih kejadian" : value.toString());
                return this;
            }
        });
        UiSupport.styleCombo(incident);
        JPanel top=UiSupport.card(); top.setLayout(new BorderLayout(10,8));
        top.add(UiSupport.sectionTitle("PILIH KEJADIAN"),BorderLayout.NORTH);
        JPanel selector=new JPanel(new BorderLayout(8,0)); selector.setOpaque(false);
        JLabel incidentLabel=new JLabel("Kejadian terverifikasi");incidentLabel.setFont(UiSupport.SEMIBOLD_FONT);
        incidentLabel.setForeground(UiSupport.TEXT);selector.add(incidentLabel,BorderLayout.WEST);
        selector.add(incident,BorderLayout.CENTER);
        JButton reload=UiSupport.secondaryButton("Muat Ulang"),allocate=UiSupport.button("Alokasikan");
        JPanel selectorActions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); selectorActions.setOpaque(false);
        selectorActions.add(reload); selectorActions.add(allocate); selector.add(selectorActions,BorderLayout.EAST);
        top.add(selector,BorderLayout.CENTER); add(top,BorderLayout.NORTH);
        JPanel resources=new JPanel(new GridLayout(1,2,12,0)); resources.setOpaque(false);
        staffPanel.setLayout(new BoxLayout(staffPanel,BoxLayout.Y_AXIS)); equipmentPanel.setLayout(new BoxLayout(equipmentPanel,BoxLayout.Y_AXIS));
        staffPanel.setBackground(UiSupport.WHITE); equipmentPanel.setBackground(UiSupport.WHITE);
        JScrollPane staffScroll=new JScrollPane(staffPanel); staffScroll.setBorder(BorderFactory.createEmptyBorder());
        staffScroll.getViewport().setBackground(UiSupport.WHITE);
        JScrollPane equipmentScroll=new JScrollPane(equipmentPanel); equipmentScroll.setBorder(BorderFactory.createEmptyBorder());
        equipmentScroll.getViewport().setBackground(UiSupport.WHITE);
        resources.add(section("PETUGAS TERSEDIA",staffScroll)); resources.add(section("PERALATAN & STOK",equipmentScroll));
        add(resources,BorderLayout.CENTER);
        JPanel footer=UiSupport.card(); footer.setLayout(new BorderLayout(10,0));
        status.setForeground(UiSupport.MUTED);
        status.setFont(UiSupport.BODY_FONT);
        footer.add(status,BorderLayout.CENTER);
        JButton link=UiSupport.secondaryButton("Tautkan Lokasi"); footer.add(link,BorderLayout.EAST); add(footer,BorderLayout.SOUTH);
        reload.addActionListener(e->load()); incident.addActionListener(e->loadResources()); allocate.addActionListener(e->allocate());
        link.addActionListener(e->linkLocation());
        addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent event) { load(); }
        });
        load();
    }
    private JPanel section(String title,Component body) {
        if(body instanceof JComponent component) component.setBorder(BorderFactory.createEmptyBorder());
        return UiSupport.sectionCard(title,body);
    }
    private void load() {
        try {
            incident.removeAllItems();
            for(Kejadian k:app.penanganan().daftarAlokasi(actor)) incident.addItem(k);
            loadResources();
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void loadResources() {
        try {
            staffPanel.removeAll(); staffChecks.clear();
            for(Petugas p:app.penanganan().petugasTersedia(actor)) {
                JCheckBox check=new JCheckBox(p.getNama()+" — "+p.getKeahlian());
                check.setOpaque(false);check.setForeground(UiSupport.TEXT);check.setFont(UiSupport.BODY_FONT);
                staffChecks.put(p.getId(),check); staffPanel.add(check);
            }
            equipmentPanel.removeAll(); equipmentInputs.clear();
            for(Peralatan e:app.penanganan().daftarPeralatan(actor)) {
                JPanel row=new JPanel(new BorderLayout(8,0)); row.setOpaque(false);
                JLabel equipmentName=new JLabel(e.getNama());
                equipmentName.setFont(UiSupport.BODY_FONT);
                equipmentName.setForeground(UiSupport.TEXT);
                row.add(equipmentName,BorderLayout.CENTER);
                JLabel stock=UiSupport.badge("Stok " + e.getStokTersedia(),UiSupport.INFO,UiSupport.INFO_BG);
                row.add(stock,BorderLayout.WEST);
                JSpinner quantity=new JSpinner(new SpinnerNumberModel(0,0,e.getStokTersedia(),1));
                UiSupport.styleSpinner(quantity);quantity.setPreferredSize(new Dimension(90,40));
                row.add(quantity,BorderLayout.EAST);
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
        if(staff.isEmpty() && equipment.isEmpty()) {
            JOptionPane.showMessageDialog(this,"Pilih minimal satu petugas atau peralatan.","Alokasi",JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if(JOptionPane.showConfirmDialog(this,"Simpan alokasi untuk "+selected.getLaporan().getKodeLaporan()+"?",
            "Konfirmasi Alokasi",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try {
            app.penanganan().alokasikan(selected.getIdKejadian(),staff,equipment,actor);
            status.setText("Alokasi tersimpan secara atomik.");
            JOptionPane.showMessageDialog(this,"Alokasi berhasil disimpan.","DERS",JOptionPane.INFORMATION_MESSAGE);
            load();
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
    private void linkLocation() {
        Kejadian selected=(Kejadian)incident.getSelectedItem();
        if(selected==null) { JOptionPane.showMessageDialog(this,"Pilih kejadian terlebih dahulu."); return; }
        try {
            List<LokasiPengungsian> locations=app.pengungsian().semua();
            if(locations.isEmpty()) { JOptionPane.showMessageDialog(this,"Belum ada lokasi pengungsian."); return; }
            LokasiPengungsian location=(LokasiPengungsian)JOptionPane.showInputDialog(this,"Pilih lokasi pengungsian",
                "Tautkan Lokasi",JOptionPane.PLAIN_MESSAGE,null,locations.toArray(),locations.get(0));
            if(location!=null) {
                app.kejadian().tautkanLokasi(selected.getIdKejadian(),location.getIdLokasi(),actor);
                status.setText("Lokasi berhasil ditautkan ke "+selected.getLaporan().getKodeLaporan()+".");
            }
        } catch(DersException ex) { UiSupport.error(this,ex); }
    }
}
