package com.ders.model;

import java.util.List;
import java.util.Set;

/** Pengguna koordinator lapangan. */
public class KoordinatorLapangan extends Pengguna {
    public KoordinatorLapangan() { }
    public KoordinatorLapangan(int id, String nama, String username, String hash, boolean aktif) { super(id,nama,username,hash,aktif); }
    @Override public Peran getPeran() { return Peran.KOORDINATOR; }
    @Override public Set<String> getHakAkses() { return Set.of("DASHBOARD_LIHAT","ALOKASI_KELOLA","STATUS_UBAH","LOKASI_TAUTKAN"); }
    @Override public List<String> getDaftarMenu() { return List.of("Dashboard","Alokasi Sumber Daya","Update Status","Notifikasi"); }
}
