package com.ders.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Kasus penanganan yang memuat riwayat dan alokasi sumber daya. */
// [PBO: Composition] Riwayat dan alokasi dimiliki sepanjang siklus hidup kejadian.
public class Kejadian {
    private int idKejadian;
    private LaporanKejadian laporan;
    private Integer idOperator;
    private Integer tingkatKerusakan;
    private boolean adaAncamanSusulan;
    private Integer skorPrioritas;
    private Prioritas prioritas;
    private StatusKejadian status = StatusKejadian.DILAPORKAN;
    private String alasanTolak;
    private LocalDateTime waktuVerifikasi;
    private LocalDateTime waktuSelesai;
    private final List<RiwayatStatus> riwayat = new ArrayList<>();
    private final List<AlokasiPetugas> alokasiPetugas = new ArrayList<>();
    private final List<AlokasiPeralatan> alokasiPeralatan = new ArrayList<>();
    // [PBO: Aggregation] Lokasi berdiri sendiri dan hanya direferensikan oleh kejadian.
    private final List<LokasiPengungsian> lokasiPengungsian = new ArrayList<>();
    /** Constructor tanpa argumen untuk mapping JDBC dan pembuatan objek bertahap. */
    public Kejadian() { }
    public Kejadian(int id, LaporanKejadian laporan, StatusKejadian status) {
        idKejadian=id; setLaporan(laporan); setStatus(status);
    }
    public boolean cekTerlambat(LocalDateTime sekarang) {
        return prioritas==Prioritas.KRITIS && status==StatusKejadian.TERVERIFIKASI && waktuVerifikasi!=null
            && Duration.between(waktuVerifikasi,sekarang).compareTo(Duration.ofMinutes(30))>0;
    }
    public int getIdKejadian() { return idKejadian; }
    public void setIdKejadian(int v) { idKejadian=v; }
    public LaporanKejadian getLaporan() { return laporan; }
    public void setLaporan(LaporanKejadian v) { if(v==null) throw new IllegalArgumentException("Laporan wajib"); laporan=v; }
    public Integer getIdOperator() { return idOperator; }
    public void setIdOperator(Integer v) { idOperator=v; }
    public Integer getTingkatKerusakan() { return tingkatKerusakan; }
    public void setTingkatKerusakan(Integer v) { if(v!=null && (v<1 || v>5)) throw new IllegalArgumentException("Kerusakan harus 1-5"); tingkatKerusakan=v; }
    public boolean isAdaAncamanSusulan() { return adaAncamanSusulan; }
    public void setAdaAncamanSusulan(boolean v) { adaAncamanSusulan=v; }
    public Integer getSkorPrioritas() { return skorPrioritas; }
    public void setSkorPrioritas(Integer v) { if(v!=null && v<0) throw new IllegalArgumentException("Skor tidak valid"); skorPrioritas=v; }
    public Prioritas getPrioritas() { return prioritas; }
    public void setPrioritas(Prioritas v) { prioritas=v; }
    public StatusKejadian getStatus() { return status; }
    public void setStatus(StatusKejadian v) { if(v==null) throw new IllegalArgumentException("Status wajib"); status=v; }
    public String getAlasanTolak() { return alasanTolak; }
    public void setAlasanTolak(String v) { alasanTolak=v; }
    public LocalDateTime getWaktuVerifikasi() { return waktuVerifikasi; }
    public void setWaktuVerifikasi(LocalDateTime v) { waktuVerifikasi=v; }
    public LocalDateTime getWaktuSelesai() { return waktuSelesai; }
    public void setWaktuSelesai(LocalDateTime v) { waktuSelesai=v; }
    public LocalDateTime getWaktuLapor() { return laporan==null?null:laporan.getWaktuLapor(); }
    public List<RiwayatStatus> getRiwayat() { return Collections.unmodifiableList(riwayat); }
    public void tambahRiwayat(RiwayatStatus value) { if(value==null) throw new IllegalArgumentException("Riwayat wajib"); riwayat.add(value); }
    public List<AlokasiPetugas> getAlokasiPetugas() { return Collections.unmodifiableList(alokasiPetugas); }
    public void tambahAlokasiPetugas(AlokasiPetugas value) { if(value==null) throw new IllegalArgumentException("Alokasi wajib"); alokasiPetugas.add(value); }
    public List<AlokasiPeralatan> getAlokasiPeralatan() { return Collections.unmodifiableList(alokasiPeralatan); }
    public void tambahAlokasiPeralatan(AlokasiPeralatan value) { if(value==null) throw new IllegalArgumentException("Alokasi wajib"); alokasiPeralatan.add(value); }
    public List<LokasiPengungsian> getLokasiPengungsian() { return Collections.unmodifiableList(lokasiPengungsian); }
    public void tautkanLokasi(LokasiPengungsian value) { if(value==null) throw new IllegalArgumentException("Lokasi wajib"); lokasiPengungsian.add(value); }
    @Override public String toString() { return laporan==null?"Kejadian #"+idKejadian:laporan.getKodeLaporan()+" - "+status+" - "+prioritas; }
    @Override public boolean equals(Object o) { return o instanceof Kejadian k && idKejadian==k.idKejadian; }
    @Override public int hashCode() { return Objects.hash(idKejadian); }
}
