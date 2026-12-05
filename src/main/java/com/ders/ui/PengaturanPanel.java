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
        JPanel card=new JPanel(new GridLayout(0,1,10,10));card.setBorder(BorderFactory.createTitledBorder("Strategi Prioritas"));
        card.add(new JLabel("<html>Standar mengikuti BR-03; Bencana Besar memberi bobot korban lebih tinggi.</html>"));card.add(strategy);
        JButton save=UiSupport.button("Simpan Pengaturan");
        save.setForeground(UiSupport.WHITE); save.setBackground(UiSupport.BLUE); save.setOpaque(true); save.setContentAreaFilled(true);
        card.add(save);add(card);
        save.addActionListener(e->{try{app.master().ubahStrategi((String)strategy.getSelectedItem(),admin);JOptionPane.showMessageDialog(this,"Strategi prioritas diperbarui.");}catch(DersException ex){UiSupport.error(this,ex);}});
        try{strategy.setSelectedItem(app.master().strategiAktif(admin));}catch(DersException ex){UiSupport.error(this,ex);}
    }
}
