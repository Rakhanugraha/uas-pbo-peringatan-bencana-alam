package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.Prioritas;
import com.ders.model.Rekap;
import com.ders.model.StatusKejadian;
import com.ders.model.Pengguna;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

/** Ringkasan kejadian untuk Pimpinan berdasarkan rentang tanggal laporan. */
public class RekapPanel extends JPanel {
    private final Pengguna pimpinan;
    private final AppContext app;
    private final JTextField from=new JTextField(10);
    private final JTextField until=new JTextField(10);
    private final JTable table=UiSupport.table(new Object[0][0],new Object[]{"Kelompok","Nama","Jumlah"});
    public RekapPanel(Pengguna pimpinan,AppContext app) {
        this.pimpinan=pimpinan;this.app=app;setLayout(new BorderLayout(8,8));setBorder(BorderFactory.createEmptyBorder(15,15,15,15));
        LocalDate today=app.waktu().sekarang().toLocalDate();
        from.setText(today.withDayOfMonth(1).toString()); until.setText(today.toString());
        JPanel controls=new JPanel(new FlowLayout(FlowLayout.LEFT));controls.add(new JLabel("Dari (yyyy-MM-dd)"));controls.add(from);controls.add(new JLabel("Sampai"));controls.add(until);
        JButton generate=UiSupport.button("Tampilkan Rekap");
        generate.setForeground(UiSupport.WHITE); generate.setBackground(UiSupport.BLUE);
        generate.setOpaque(true); generate.setContentAreaFilled(true);
        controls.add(generate);add(controls,BorderLayout.NORTH);add(UiSupport.scroll(table),BorderLayout.CENTER);
        generate.addActionListener(e->generate());generate();
        addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent event) { generate(); }
        });
    }
    private void generate() {
        LocalDate start;
        LocalDate end;
        try {
            DateTimeFormatter dateFormat=DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
            start=LocalDate.parse(from.getText().trim(),dateFormat);
            end=LocalDate.parse(until.getText().trim(),dateFormat);
        } catch(DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this,"Format tanggal harus yyyy-MM-dd.","Tanggal tidak valid",JOptionPane.ERROR_MESSAGE);
            return;
        }
        if(start.isAfter(end)) {
            JOptionPane.showMessageDialog(this,"Tanggal Dari tidak boleh setelah tanggal Sampai.","Periode tidak valid",JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            Rekap summary=app.rekap().rekap(start.atStartOfDay(),end.plusDays(1).atStartOfDay().minusSeconds(1),pimpinan);
            List<Object[]> rows=new ArrayList<>();
            for(StatusKejadian status:StatusKejadian.values())rows.add(new Object[]{"Status",status.name(),summary.getPerStatus().getOrDefault(status,0L)});
            for(Prioritas p:Prioritas.values())rows.add(new Object[]{"Prioritas",p.name(),summary.getPerPrioritas().getOrDefault(p,0L)});
            summary.getPerJenis().forEach((name,count)->rows.add(new Object[]{"Jenis",name,count}));
            table.setModel(new DefaultTableModel(rows.toArray(Object[][]::new),new Object[]{"Kelompok","Nama","Jumlah"}){@Override public boolean isCellEditable(int r,int c){return false;}});
        }catch(DersException ex){UiSupport.error(this,ex);}
    }
}
