package com.ders.ui;

import com.ders.exception.DersException;
import com.ders.model.Notifikasi;
import com.ders.model.Pengguna;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.List;

/** Daftar notifikasi pengguna termasuk penanda belum dibaca. */
public class NotifikasiPanel extends JPanel {
    private final Pengguna user;
    private final AppContext app;
    private final Runnable changed;
    private final JTable table=UiSupport.table(new Object[0][0],new Object[]{"ID","Status","Waktu","Pesan"});
    public NotifikasiPanel(Pengguna user,AppContext app,Runnable changed) {
        this.user=user;this.app=app;this.changed=changed;setLayout(new BorderLayout(8,8));setBorder(BorderFactory.createEmptyBorder(15,15,15,15));
        add(new JLabel("Notifikasi Anda"),BorderLayout.NORTH);add(UiSupport.scroll(table),BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));JButton read=UiSupport.button("Tandai Dibaca"),reload=new JButton("Muat Ulang");actions.add(reload);actions.add(read);add(actions,BorderLayout.SOUTH);
        reload.addActionListener(e->refresh());read.addActionListener(e->markRead());refresh();
    }
    private void refresh() {
        try {
            List<Notifikasi> items=app.notifikasi().daftar(user.getIdPengguna());Object[][] rows=new Object[items.size()][4];
            for(int i=0;i<items.size();i++){Notifikasi n=items.get(i);rows[i]=new Object[]{n.getIdNotifikasi(),n.isSudahDibaca()?"Dibaca":"BELUM DIBACA",n.getWaktu(),n.getPesan()};}
            table.setModel(new DefaultTableModel(rows,new Object[]{"ID","Status","Waktu","Pesan"}){@Override public boolean isCellEditable(int r,int c){return false;}});
            table.getColumnModel().getColumn(0).setMinWidth(0);table.getColumnModel().getColumn(0).setMaxWidth(0);
            table.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
                @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean selected,boolean focus,int row,int col){
                    super.getTableCellRendererComponent(t,v,selected,focus,row,col);
                    boolean unread="BELUM DIBACA".equals(t.getValueAt(row,1));setFont(getFont().deriveFont(unread?Font.BOLD:Font.PLAIN));return this;
                }
            });
        }catch(DersException ex){UiSupport.error(this,ex);}
    }
    private void markRead() {
        int id=UiSupport.selectedId(table);if(id<0)return;
        try{app.notifikasi().tandaiDibaca(id,user.getIdPengguna());refresh();changed.run();}catch(DersException ex){UiSupport.error(this,ex);}
    }
}
