package com.ders.model;

import java.util.Comparator;

/** Urutkan prioritas tertinggi dahulu lalu waktu laporan paling awal. */
public class KejadianComparator implements Comparator<Kejadian> {
    @Override public int compare(Kejadian a, Kejadian b) {
        int pa = a.getPrioritas()==null ? -1 : a.getPrioritas().ordinal();
        int pb = b.getPrioritas()==null ? -1 : b.getPrioritas().ordinal();
        int urgency = Integer.compare(pb,pa);
        if(urgency!=0) return urgency;
        if(a.getWaktuLapor()==null) return b.getWaktuLapor()==null?Integer.compare(a.getIdKejadian(),b.getIdKejadian()):1;
        if(b.getWaktuLapor()==null) return -1;
        int time = a.getWaktuLapor().compareTo(b.getWaktuLapor());
        return time==0 ? Integer.compare(a.getIdKejadian(),b.getIdKejadian()) : time;
    }
}
