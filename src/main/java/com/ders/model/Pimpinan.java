package com.ders.model;

import java.util.List;
import java.util.Set;

/** Pengguna pimpinan yang memantau dashboard dan rekapitulasi. */
public class Pimpinan extends Pengguna {
    public Pimpinan() { }
    public Pimpinan(int id, String nama, String username, String hash, boolean aktif) { super(id,nama,username,hash,aktif); }
    @Override public Peran getPeran() { return Peran.PIMPINAN; }
    @Override public Set<String> getHakAkses() { return Set.of("DASHBOARD_LIHAT","REKAP_LIHAT"); }
    @Override public List<String> getDaftarMenu() { return List.of("Dashboard","Rekapitulasi","Notifikasi"); }
}
