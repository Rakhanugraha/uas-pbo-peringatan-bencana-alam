package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.Prioritas;
import com.ders.model.Rekap;
import com.ders.model.StatusKejadian;
import com.ders.model.Pengguna;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Ringkasan kejadian untuk Pimpinan berdasarkan rentang tanggal laporan. */
public class RekapPanel extends JPanel {
    private final Pengguna pimpinan;
    private final AppContext app;
    private final JTextField from=new JTextField(LocalDate.now().withDayOfMonth(1).toString(),10);
    private final JTextField until=new JTextField(LocalDate.now().toString(),10);
    private final JTable table=UiSupport.table(new Object[0][0],new Object[]{"Kelompok","Nama","Jumlah"});
    public RekapPanel(Pengguna pimpinan,AppContext app) {
        this.pimpinan=pimpinan;this.app=app;setLayout(new BorderLayout(8,8));setBorder(BorderFactory.createEmptyBorder(15,15,15,15));
        JPanel controls=new JPanel(new FlowLayout(FlowLayout.LEFT));controls.add(new JLabel("Dari (yyyy-MM-dd)"));controls.add(from);controls.add(new JLabel("Sampai"));controls.add(until);
        JButton generate=UiSupport.button("Buat Rekap");controls.add(generate);add(controls,BorderLayout.NORTH);add(UiSupport.scroll(table),BorderLayout.CENTER);
        generate.addActionListener(e->generate());generate();
    }
    private void generate() {
        try {
            LocalDate start=LocalDate.parse(from.getText().trim(),DateTimeFormatter.ISO_LOCAL_DATE);
            LocalDate end=LocalDate.parse(until.getText().trim(),DateTimeFormatter.ISO_LOCAL_DATE);
            Rekap summary=app.rekap().rekap(start.atStartOfDay(),end.plusDays(1).atStartOfDay().minusSeconds(1),pimpinan);
            List<Object[]> rows=new ArrayList<>();
            for(StatusKejadian status:StatusKejadian.values())rows.add(new Object[]{"Status",status.name(),summary.getPerStatus().getOrDefault(status,0L)});
            for(Prioritas p:Prioritas.values())rows.add(new Object[]{"Prioritas",p.name(),summary.getPerPrioritas().getOrDefault(p,0L)});
            summary.getPerJenis().forEach((name,count)->rows.add(new Object[]{"Jenis",name,count}));
            table.setModel(new DefaultTableModel(rows.toArray(Object[][]::new),new Object[]{"Kelompok","Nama","Jumlah"}){@Override public boolean isCellEditable(int r,int c){return false;}});
        }catch(Exception ex){UiSupport.error(this,ex);}
    }
}
