package com.ders.model;

import com.ders.exception.DataTidakValidException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Akun pengguna abstrak dengan akses dan menu sesuai peran. */
public abstract class Pengguna implements Notifiable {
    private int idPengguna;
    private String nama;
    private String username;
    private String passwordHash;
    private boolean aktif = true;
    // [PBO: Association] Pengguna memiliki relasi pesan notifikasi.
    private final List<Notifikasi> notifikasi = new ArrayList<>();

    protected Pengguna() { }
    protected Pengguna(int id, String nama, String username, String passwordHash, boolean aktif) {
        this.idPengguna = id;
        try {
            setNama(nama); setUsername(username); setPasswordHash(passwordHash);
        } catch (DataTidakValidException ex) { throw new IllegalArgumentException(ex.getMessage(), ex); }
        this.aktif = aktif;
    }

    public abstract Peran getPeran();
    public abstract Set<String> getHakAkses();
    public abstract List<String> getDaftarMenu();
    public int getIdPengguna() { return idPengguna; }
    public void setIdPengguna(int id) { if (id < 0) throw new IllegalArgumentException("ID tidak valid"); idPengguna = id; }
    public String getNama() { return nama; }
    public final void setNama(String nama) throws DataTidakValidException {
        if (nama == null || nama.isBlank()) throw new DataTidakValidException("Nama pengguna wajib diisi.");
        this.nama = nama.trim();
    }
    public String getUsername() { return username; }
    public final void setUsername(String username) throws DataTidakValidException {
        if (username == null || username.isBlank()) throw new DataTidakValidException("Username wajib diisi.");
        this.username = username.trim();
    }
    public String getPasswordHash() { return passwordHash; }
    public final void setPasswordHash(String hash) throws DataTidakValidException {
        if (hash == null || hash.isBlank()) throw new DataTidakValidException("Hash password wajib diisi.");
        passwordHash = hash;
    }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
    public List<Notifikasi> getNotifikasi() { return Collections.unmodifiableList(notifikasi); }
    @Override public void kirimNotifikasi(String pesan) {
        notifikasi.add(new Notifikasi(0, pesan, false, java.time.LocalDateTime.now()));
    }
    @Override public String toString() { return nama + " (" + username + ")"; }
    @Override public boolean equals(Object other) {
        return other!=null && getClass()==other.getClass() && idPengguna==((Pengguna)other).idPengguna;
    }
    @Override public int hashCode() { return Objects.hash(getClass(),idPengguna); }
}
