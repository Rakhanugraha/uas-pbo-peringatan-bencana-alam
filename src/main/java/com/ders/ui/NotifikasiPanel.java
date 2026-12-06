package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.Notifikasi;
import com.ders.model.Pengguna;
import com.ders.model.Peran;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

/** Daftar notifikasi pengguna termasuk penanda belum dibaca. */
public class NotifikasiPanel extends JPanel {
    private final Pengguna user;
    private final AppContext app;
    private final Runnable changed;
    private final JTable table=UiSupport.table(new Object[0][0],new Object[]{"ID","Status","Waktu","Pesan"});
    private final JButton read=UiSupport.secondaryButton("Tandai Dibaca");
    private final boolean operatorView;
    private final boolean coordinatorView;
    private final boolean petugasView;
    private final boolean pengelolaView;
    private final boolean pimpinanView;
    private final JPanel content=new JPanel(new CardLayout());
    private final JLabel emptyState=new JLabel("",SwingConstants.CENTER);
    public NotifikasiPanel(Pengguna user,AppContext app,Runnable changed) {
        this.user=user;this.app=app;this.changed=changed;this.operatorView=user.getPeran()==Peran.OPERATOR;
        this.coordinatorView=user.getPeran()==Peran.KOORDINATOR;
        this.petugasView=user.getPeran()==Peran.PETUGAS;
        this.pengelolaView=user.getPeran()==Peran.PENGELOLA;
        this.pimpinanView=user.getPeran()==Peran.PIMPINAN;
        setLayout(new BorderLayout(12,12));setBackground(UiSupport.LIGHT);
        setBorder(BorderFactory.createEmptyBorder(18,20,18,20));
        content.setOpaque(false);
        JPanel header=new JPanel(new BorderLayout(4,4));header.setOpaque(false);
        header.add(UiSupport.title("Notifikasi Anda"),BorderLayout.NORTH);
        header.add(UiSupport.subtitle("Pembaruan terkait laporan dan penugasan Anda."),BorderLayout.SOUTH);
        add(header,BorderLayout.NORTH);
        emptyState.setFont(UiSupport.BODY_FONT); emptyState.setForeground(UiSupport.MUTED);
        emptyState.setBorder(BorderFactory.createEmptyBorder(24,16,24,16));
        content.add(UiSupport.sectionCard("DAFTAR NOTIFIKASI",UiSupport.scroll(table)),"list");
        content.add(UiSupport.sectionCard("NOTIFIKASI",emptyState),"empty"); add(content,BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));actions.setOpaque(false);
        JButton readAll=UiSupport.secondaryButton("Tandai Semua"),reload=UiSupport.secondaryButton("Muat Ulang");
        read.setText("Tandai sudah dibaca"); read.setVisible(false);
        if(operatorView) { read.setText("Tandai telah Dibaca"); readAll.setText("Tandai semua sudah dibaca"); read.setVisible(false); }
        if(coordinatorView) { read.setText("Tandai sudah dibaca"); readAll.setText("Tandai semua sudah dibaca"); read.setVisible(false); }
        if(petugasView) { read.setText("Tandai sudah dibaca"); readAll.setText("Tandai semua sudah dibaca"); read.setVisible(false); }
        if(pengelolaView) { read.setText("Tandai sudah dibaca"); readAll.setText("Tandai semua sudah dibaca"); read.setVisible(false); }
        if(pimpinanView) { read.setText("Tandai sudah dibaca"); readAll.setText("Tandai semua sudah dibaca"); read.setVisible(false); }
        actions.add(reload);actions.add(readAll);actions.add(read);add(actions,BorderLayout.SOUTH);
        reload.addActionListener(e->refresh());read.addActionListener(e->markRead());readAll.addActionListener(e->markAllRead());refresh();
        table.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())updateReadAction();});
        addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent event) { refresh(); changed.run(); }
        });
    }
    private void refresh() {
        try {
            List<Notifikasi> items=app.notifikasi().daftar(user);
            if(operatorView) items=items.stream().filter(n->!n.isSudahDibaca()).toList();
            Object[][] rows=new Object[items.size()][4];
            for(int i=0;i<items.size();i++){
                Notifikasi n=items.get(i);
                String status=n.isSudahDibaca()?operatorView?"Telah Dibaca":"Dibaca":"Belum dibaca";
                rows[i]=new Object[]{n.getIdNotifikasi(),status,n.getWaktu(),n.getPesan()};
            }
            table.setModel(new DefaultTableModel(rows,new Object[]{"ID","Status","Waktu","Pesan"}){@Override public boolean isCellEditable(int r,int c){return false;}});
            table.getColumnModel().getColumn(0).setMinWidth(0);table.getColumnModel().getColumn(0).setMaxWidth(0);
            table.getColumnModel().getColumn(1).setPreferredWidth(145);
            table.getColumnModel().getColumn(2).setPreferredWidth(175);
            table.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
                @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean selected,boolean focus,int row,int col){
                    super.getTableCellRendererComponent(t,v,selected,focus,row,col);
                    Object status=t.getValueAt(row,1);
                    boolean unread="BELUM DIBACA".equalsIgnoreCase(String.valueOf(status));
                    setFont(getFont().deriveFont(unread?Font.BOLD:Font.PLAIN));
                    setForeground(selected?t.getSelectionForeground()
                        :col==1 && unread?UiSupport.INFO:unread?UiSupport.TEXT:UiSupport.MUTED);
                    Object hovered=t.getClientProperty("ders.hoverRow");
                    boolean hover=hovered instanceof Integer hoverRow&&hoverRow==row;
                    setBackground(selected?t.getSelectionBackground()
                        :hover?UiSupport.TABLE_HOVER:row%2==0?UiSupport.WHITE:UiSupport.TABLE_ALT);
                    if(col==1 && unread) setText("●  "+v);
                    setHorizontalAlignment(UiSupport.isCompactColumn(t.getColumnName(col),v)
                        ?SwingConstants.CENTER:SwingConstants.LEFT);
                    setBorder(BorderFactory.createEmptyBorder(0,12,0,12));
                    return this;
                }
            });
            if(operatorView && items.isEmpty()) {
                emptyState.setText("Belum ada notifikasi baru. Notifikasi muncul setelah laporan publik dikirim.");
                ((CardLayout)content.getLayout()).show(content,"empty");
            } else if(petugasView && items.isEmpty()) {
                emptyState.setText("Belum ada notifikasi penugasan untuk akun ini.");
                ((CardLayout)content.getLayout()).show(content,"empty");
            } else if(pengelolaView && items.isEmpty()) {
                emptyState.setText("Belum ada notifikasi.");
                ((CardLayout)content.getLayout()).show(content,"empty");
            } else if(pimpinanView && items.isEmpty()) {
                emptyState.setText("Belum ada notifikasi.");
                ((CardLayout)content.getLayout()).show(content,"empty");
            } else if(items.isEmpty()) {
                emptyState.setText("Belum ada notifikasi.");
                ((CardLayout)content.getLayout()).show(content,"empty");
            } else ((CardLayout)content.getLayout()).show(content,"list");
            updateReadAction();
        }catch(DersException ex){UiSupport.error(this,ex);}
    }
    private void updateReadAction() {
        int row=table.getSelectedRow();
        read.setVisible(row>=0);
        read.setEnabled(row>=0 && "Belum dibaca".equalsIgnoreCase(String.valueOf(table.getValueAt(row,1))));
    }
    private void markRead() {
        int id=UiSupport.selectedId(table);if(id<0)return;
        try{
            app.notifikasi().tandaiDibaca(id,user);
            if(operatorView) {
                int row=table.getSelectedRow();
                table.setValueAt("Telah Dibaca",row,1);
                read.setEnabled(false); read.setVisible(false);
                Timer hideRead= new Timer(700,event->refresh());
                hideRead.setRepeats(false); hideRead.start();
            } else refresh();
            changed.run();
        }catch(DersException ex){UiSupport.error(this,ex);}
    }
    private void markAllRead() {
        try{app.notifikasi().tandaiSemuaDibaca(user);refresh();changed.run();}
        catch(DersException ex){UiSupport.error(this,ex);}
    }
}
