package com.ders.model;

import java.util.List;
import java.util.Set;

/** Pengguna petugas lapangan. */
public class PetugasLapangan extends Pengguna {
    public PetugasLapangan() { }
    public PetugasLapangan(int id, String nama, String username, String hash, boolean aktif) { super(id,nama,username,hash,aktif); }
    @Override public Peran getPeran() { return Peran.PETUGAS; }
    @Override public Set<String> getHakAkses() { return Set.of("STATUS_UBAH_TUGAS_SENDIRI"); }
    @Override public List<String> getDaftarMenu() { return List.of("Tugas Saya","Update Status","Notifikasi"); }
}
