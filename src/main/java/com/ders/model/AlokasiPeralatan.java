package com.ders.model;

import java.time.LocalDateTime;
import java.util.Objects;

/** Pencatatan peminjaman peralatan pada kejadian. */
public class AlokasiPeralatan {
    private int idAlokasi;
    private Peralatan peralatan;
    private int jumlah;
    private LocalDateTime waktuAlokasi;
    private LocalDateTime waktuKembali;
    public AlokasiPeralatan() { }
    public AlokasiPeralatan(int id, Peralatan peralatan, int jumlah, LocalDateTime waktu, LocalDateTime kembali) {
        idAlokasi=id; setPeralatan(peralatan); setJumlah(jumlah); setWaktuAlokasi(waktu); waktuKembali=kembali;
    }
    public int getIdAlokasi() { return idAlokasi; }
    public void setIdAlokasi(int v) { idAlokasi=v; }
    public Peralatan getPeralatan() { return peralatan; }
    public void setPeralatan(Peralatan v) { if(v==null) throw new IllegalArgumentException("Peralatan wajib"); peralatan=v; }
    public int getJumlah() { return jumlah; }
    public void setJumlah(int v) { if(v<=0) throw new IllegalArgumentException("Jumlah harus positif"); jumlah=v; }
    public LocalDateTime getWaktuAlokasi() { return waktuAlokasi; }
    public void setWaktuAlokasi(LocalDateTime v) { if(v==null) throw new IllegalArgumentException("Waktu wajib"); waktuAlokasi=v; }
    public LocalDateTime getWaktuKembali() { return waktuKembali; }
    public void setWaktuKembali(LocalDateTime v) { waktuKembali=v; }
    @Override public String toString() { return jumlah+" x "+peralatan; }
    @Override public boolean equals(Object other) { return other instanceof AlokasiPeralatan a && idAlokasi==a.idAlokasi; }
    @Override public int hashCode() { return Objects.hash(idAlokasi); }
}
