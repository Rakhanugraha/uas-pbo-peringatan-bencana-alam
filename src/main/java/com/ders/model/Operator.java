package com.ders.model;

import java.util.List;
import java.util.Set;

/** Pengguna operator penerima dan verifikator laporan. */
public class Operator extends Pengguna {
    public Operator() { }
    public Operator(int id, String nama, String username, String hash, boolean aktif) { super(id,nama,username,hash,aktif); }
    @Override public Peran getPeran() { return Peran.OPERATOR; }
    @Override public Set<String> getHakAkses() { return Set.of("LAPORAN_LIHAT","LAPORAN_VERIFIKASI","DASHBOARD_LIHAT"); }
    @Override public List<String> getDaftarMenu() { return List.of("Dashboard","Laporan Masuk","Notifikasi"); }
}
