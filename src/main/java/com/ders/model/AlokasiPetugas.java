package com.ders.model;

import java.time.LocalDateTime;
import java.util.Objects;

/** Penugasan petugas pada sebuah kejadian. */
public class AlokasiPetugas {
    private int idAlokasi;
    private Petugas petugas;
    private LocalDateTime waktuTugas;
    private LocalDateTime waktuSelesai;
    public AlokasiPetugas() { }
    public AlokasiPetugas(int id, Petugas petugas, LocalDateTime mulai, LocalDateTime selesai) {
        idAlokasi=id; setPetugas(petugas); setWaktuTugas(mulai); waktuSelesai=selesai;
    }
    public int getIdAlokasi() { return idAlokasi; }
    public void setIdAlokasi(int v) { idAlokasi=v; }
    public Petugas getPetugas() { return petugas; }
    public void setPetugas(Petugas v) { if(v==null) throw new IllegalArgumentException("Petugas wajib"); petugas=v; }
    public LocalDateTime getWaktuTugas() { return waktuTugas; }
    public void setWaktuTugas(LocalDateTime v) { if(v==null) throw new IllegalArgumentException("Waktu wajib"); waktuTugas=v; }
    public LocalDateTime getWaktuSelesai() { return waktuSelesai; }
    public void setWaktuSelesai(LocalDateTime v) { waktuSelesai=v; }
    @Override public String toString() { return petugas+" @ "+waktuTugas; }
    @Override public boolean equals(Object other) { return other instanceof AlokasiPetugas a && idAlokasi==a.idAlokasi; }
    @Override public int hashCode() { return Objects.hash(idAlokasi); }
}
