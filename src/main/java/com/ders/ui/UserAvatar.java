package com.ders.ui;

import com.ders.model.Pengguna;
import com.ders.model.Peran;

import javax.swing.*;
import javax.accessibility.AccessibleContext;
import javax.accessibility.AccessibleRole;
import java.awt.*;
import java.util.Locale;

/** Avatar inisial dengan warna yang konsisten menurut peran. */
final class UserAvatar extends JComponent {
    private final int size;
    private Pengguna user;

    UserAvatar(Pengguna user,int size) {
        this.size=size;
        this.user=user;
        setPreferredSize(new Dimension(size,size));
        setMinimumSize(new Dimension(size,size));
        setToolTipText(user.getNama());
        getAccessibleContext().setAccessibleName("Avatar " + user.getNama());
    }

    void setUser(Pengguna user) {
        this.user=user;
        setToolTipText(user.getNama());
        getAccessibleContext().setAccessibleName("Avatar " + user.getNama());
        repaint();
    }

    @Override public AccessibleContext getAccessibleContext() {
        if(accessibleContext==null) accessibleContext=new AccessibleAvatar();
        return accessibleContext;
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g=(Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(roleColor(user.getPeran()));
        g.fillOval(0,0,size-1,size-1);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI Semibold",Font.BOLD,Math.max(13,size/3)));
        FontMetrics metrics=g.getFontMetrics();
        String initials=initials(user.getNama());
        int x=(size-metrics.stringWidth(initials))/2;
        int y=(size-metrics.getHeight())/2+metrics.getAscent();
        g.drawString(initials,x,y);
        g.dispose();
    }

    private Color roleColor(Peran role) {
        return switch(role) {
            case ADMIN, PIMPINAN -> UiSupport.NAVY;
            case OPERATOR -> UiSupport.BLUE;
            case KOORDINATOR -> UiSupport.TEAL;
            case PENGELOLA -> UiSupport.SUCCESS;
            case PETUGAS -> UiSupport.WARNING_TEXT;
        };
    }

    private String initials(String name) {
        String[] parts=name.trim().split("\\s+");
        if(parts.length>1) return (parts[0].substring(0,1)+parts[parts.length-1].substring(0,1)).toUpperCase(Locale.ROOT);
        String value=parts[0];
        return value.substring(0,Math.min(2,value.length())).toUpperCase(Locale.ROOT);
    }

    protected class AccessibleAvatar extends AccessibleJComponent {
        @Override public AccessibleRole getAccessibleRole() { return AccessibleRole.LABEL; }
    }
}
