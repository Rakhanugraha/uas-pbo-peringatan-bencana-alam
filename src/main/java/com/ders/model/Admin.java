package com.ders.model;

import java.util.List;
import java.util.Set;

/** Pengguna administrator. */
// [PBO: Inheritance] Peran khusus mewarisi validasi dan identitas Pengguna.
public class Admin extends Pengguna {
    public Admin() { }
    public Admin(int id, String nama, String username, String hash, boolean aktif) { super(id,nama,username,hash,aktif); }
    @Override public Peran getPeran() { return Peran.ADMIN; }
    @Override public Set<String> getHakAkses() { return Set.of("MASTER_KELOLA","PENGATURAN_UBAH"); }
    @Override public List<String> getDaftarMenu() { return List.of("Data Master","Pengaturan","Notifikasi"); }
}
