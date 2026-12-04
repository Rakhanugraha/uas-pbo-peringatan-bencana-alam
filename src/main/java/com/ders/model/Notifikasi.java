package com.ders.model;

import java.time.LocalDateTime;
import java.util.Objects;

/** Pesan yang tersimpan untuk satu pengguna. */
public class Notifikasi {
    private int idNotifikasi;
    private String pesan;
    private boolean sudahDibaca;
    private LocalDateTime waktu;
    public Notifikasi() { }
    public Notifikasi(int id, String pesan, boolean dibaca, LocalDateTime waktu) {
        idNotifikasi=id; setPesan(pesan); sudahDibaca=dibaca; setWaktu(waktu);
    }
    public int getIdNotifikasi() { return idNotifikasi; }
    public void setIdNotifikasi(int v) { idNotifikasi=v; }
    public String getPesan() { return pesan; }
    public void setPesan(String v) { if(v==null || v.isBlank()) throw new IllegalArgumentException("Pesan wajib"); pesan=v.trim(); }
    public boolean isSudahDibaca() { return sudahDibaca; }
    public void setSudahDibaca(boolean v) { sudahDibaca=v; }
    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime v) { if(v==null) throw new IllegalArgumentException("Waktu wajib"); waktu=v; }
    @Override public String toString() { return (sudahDibaca?"":"● ") + waktu + " - " + pesan; }
    @Override public boolean equals(Object other) { return other instanceof Notifikasi n && idNotifikasi==n.idNotifikasi; }
    @Override public int hashCode() { return Objects.hash(idNotifikasi); }
}
