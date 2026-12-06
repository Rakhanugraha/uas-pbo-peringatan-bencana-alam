package com.ders.ui;

import com.ders.exception.DersException;

import javax.swing.*;
import java.awt.*;

/** Pengaturan strategi perhitungan prioritas yang aktif. */
public class PengaturanPanel extends JPanel {
    private final AppContext app;
    private final com.ders.model.Pengguna admin;
    private final JComboBox<String> strategy=new JComboBox<>(new String[]{"STANDAR","BENCANA_BESAR"});
    public PengaturanPanel(com.ders.model.Pengguna admin,AppContext app) {
        this.admin=admin;this.app=app;setLayout(new GridBagLayout());setBackground(UiSupport.LIGHT);
        setBorder(BorderFactory.createEmptyBorder(20,20,20,20));
        JPanel card=UiSupport.card();card.setLayout(new BoxLayout(card,BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(520,430));
        JLabel title=UiSupport.title("Strategi Prioritas");
        JLabel description=UiSupport.subtitle("Pilih pendekatan yang digunakan untuk menghitung prioritas kejadian.");
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        UiSupport.styleCombo(strategy);
        card.add(title);card.add(Box.createVerticalStrut(8));card.add(description);
        card.add(Box.createVerticalStrut(20));
        card.add(strategyInfo("STANDAR","Mengikuti BR-03 dengan penilaian seimbang berdasarkan tingkat dampak."));
        card.add(Box.createVerticalStrut(10));
        card.add(strategyInfo("BENCANA BESAR","Memberi bobot lebih tinggi pada jumlah korban untuk respons bencana skala besar."));
        card.add(Box.createVerticalStrut(16));
        JLabel selection=UiSupport.sectionTitle("STRATEGI AKTIF");
        selection.setAlignmentX(Component.LEFT_ALIGNMENT);card.add(selection);
        card.add(Box.createVerticalStrut(6));card.add(strategy);
        JButton save=UiSupport.button("Simpan Pengaturan");
        save.setAlignmentX(Component.LEFT_ALIGNMENT);
        save.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));
        card.add(Box.createVerticalStrut(16));
        card.add(save);
        GridBagConstraints constraints=new GridBagConstraints();
        constraints.gridx=0;constraints.gridy=0;constraints.weightx=1;constraints.weighty=1;
        constraints.anchor=GridBagConstraints.CENTER;add(card,constraints);
        save.addActionListener(e->{try{app.master().ubahStrategi((String)strategy.getSelectedItem(),admin);JOptionPane.showMessageDialog(this,"Strategi prioritas diperbarui.");}catch(DersException ex){UiSupport.error(this,ex);}});
        try{strategy.setSelectedItem(app.master().strategiAktif(admin));}catch(DersException ex){UiSupport.error(this,ex);}
    }

    private JPanel strategyInfo(String name,String description) {
        JPanel info=UiSupport.card();info.setLayout(new BorderLayout(8,4));
        JLabel heading=UiSupport.sectionTitle(name);
        JLabel detail=UiSupport.subtitle(description);
        info.add(heading,BorderLayout.NORTH);info.add(detail,BorderLayout.CENTER);
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        return info;
    }
}
