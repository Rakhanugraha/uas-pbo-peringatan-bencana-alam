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
    private final JTable statusTable=UiSupport.table(new Object[0][0],new Object[]{"Kelompok","Status","Jumlah"});
    private final JTable priorityTable=UiSupport.table(new Object[0][0],new Object[]{"Kelompok","Prioritas","Jumlah"});
    private final JTable typeTable=UiSupport.table(new Object[0][0],new Object[]{"Kelompok","Jenis Bencana","Jumlah"});
    public RekapPanel(Pengguna pimpinan,AppContext app) {
        this.pimpinan=pimpinan;this.app=app;setLayout(new BorderLayout(12,12));
        setBackground(UiSupport.LIGHT);setBorder(BorderFactory.createEmptyBorder(18,20,18,20));
        LocalDate today=app.waktu().sekarang().toLocalDate();
        from.setText(today.withDayOfMonth(1).toString()); until.setText(today.toString());
        UiSupport.styleInput(from);UiSupport.styleInput(until);
        JPanel controls=UiSupport.card();controls.setLayout(new BorderLayout(8,10));
        controls.add(UiSupport.sectionTitle("FILTER PERIODE LAPORAN"),BorderLayout.NORTH);
        JPanel dateFields=new JPanel(new GridBagLayout());dateFields.setOpaque(false);
        JLabel fromLabel=new JLabel("Dari (yyyy-MM-dd)");fromLabel.setFont(UiSupport.BODY_FONT);
        JLabel untilLabel=new JLabel("Sampai");untilLabel.setFont(UiSupport.BODY_FONT);
        GridBagConstraints dateCell=new GridBagConstraints();
        dateCell.gridy=0;dateCell.anchor=GridBagConstraints.WEST;dateCell.fill=GridBagConstraints.HORIZONTAL;
        dateCell.insets=new Insets(0,0,0,12);
        dateCell.gridx=0;dateCell.weightx=0;dateFields.add(dateField(fromLabel,from),dateCell);
        dateCell.gridx=1;dateFields.add(dateField(untilLabel,until),dateCell);
        JButton generate=UiSupport.button("Tampilkan Rekap");
        dateCell.gridx=2;dateCell.insets=new Insets(18,0,0,0);dateCell.fill=GridBagConstraints.NONE;
        dateCell.anchor=GridBagConstraints.SOUTHWEST;dateFields.add(generate,dateCell);
        controls.add(dateFields,BorderLayout.CENTER);
        JPanel groups=new JPanel(new GridLayout(1,3,12,0));groups.setOpaque(false);
        groups.add(groupCard("BERDASARKAN STATUS",statusTable));
        groups.add(groupCard("BERDASARKAN PRIORITAS",priorityTable));
        groups.add(groupCard("BERDASARKAN JENIS",typeTable));
        add(controls,BorderLayout.NORTH);add(groups,BorderLayout.CENTER);
        statusTable.getColumnModel().getColumn(1).setCellRenderer(new StatusBadgeRenderer());
        priorityTable.getColumnModel().getColumn(1).setCellRenderer(new PrioritasBadgeRenderer());
        generate.addActionListener(e->generate());generate();
        addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent event) { generate(); }
        });
    }

    private JPanel groupCard(String title,JTable table) {
        setResultWidths(table);
        return UiSupport.sectionCard(title,UiSupport.scroll(table));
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
            List<Object[]> statuses=new ArrayList<>();
            for(StatusKejadian status:StatusKejadian.values())
                statuses.add(new Object[]{"Status",status.name(),summary.getPerStatus().getOrDefault(status,0L)});
            List<Object[]> priorities=new ArrayList<>();
            for(Prioritas priority:Prioritas.values())
                priorities.add(new Object[]{"Prioritas",priority.name(),summary.getPerPrioritas().getOrDefault(priority,0L)});
            List<Object[]> types=new ArrayList<>();
            summary.getPerJenis().forEach((name,count)->types.add(new Object[]{"Jenis",name,count}));
            statusTable.setModel(readOnly(statuses.toArray(Object[][]::new),
                new Object[]{"Kelompok","Status","Jumlah"}));
            priorityTable.setModel(readOnly(priorities.toArray(Object[][]::new),
                new Object[]{"Kelompok","Prioritas","Jumlah"}));
            typeTable.setModel(readOnly(types.toArray(Object[][]::new),
                new Object[]{"Kelompok","Jenis Bencana","Jumlah"}));
            statusTable.getColumnModel().getColumn(1).setCellRenderer(new StatusBadgeRenderer());
            priorityTable.getColumnModel().getColumn(1).setCellRenderer(new PrioritasBadgeRenderer());
            setResultWidths(statusTable);
            setResultWidths(priorityTable);
            setResultWidths(typeTable);
        }catch(DersException ex){UiSupport.error(this,ex);}
    }

    private void setResultWidths(JTable table) {
        table.getColumnModel().getColumn(0).setPreferredWidth(90);
        table.getColumnModel().getColumn(0).setMinWidth(80);
        table.getColumnModel().getColumn(1).setPreferredWidth(table==typeTable?190:155);
        table.getColumnModel().getColumn(1).setMinWidth(table==typeTable?150:140);
        table.getColumnModel().getColumn(2).setPreferredWidth(80);
        table.getColumnModel().getColumn(2).setMinWidth(70);
    }

    private JPanel dateField(JLabel label,JTextField input) {
        JPanel field=new JPanel();
        field.setOpaque(false);
        field.setLayout(new BoxLayout(field,BoxLayout.Y_AXIS));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.add(label);
        field.add(Box.createVerticalStrut(4));
        field.add(input);
        return field;
    }

    private DefaultTableModel readOnly(Object[][] rows,Object[] headers) {
        return new DefaultTableModel(rows,headers) {
            @Override public boolean isCellEditable(int row,int column) { return false; }
        };
    }
}
