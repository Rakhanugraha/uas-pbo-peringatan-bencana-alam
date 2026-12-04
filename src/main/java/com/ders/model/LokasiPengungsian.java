package com.ders.model;

import java.util.Objects;

/** Lokasi pengungsian yang dapat dikaitkan dengan banyak kejadian. */
public class LokasiPengungsian {
    private int idLokasi;
    private String nama;
    private String alamat;
    private Double latitude;
    private Double longitude;
    private int kapasitas;
    private int jumlahPengungsi;
    private String kontak;
    public LokasiPengungsian() { }
    public LokasiPengungsian(int id, String nama, String alamat, Double lat, Double lon, int kapasitas, int jumlah, String kontak) {
        idLokasi=id; setNama(nama); setAlamat(alamat); latitude=lat; longitude=lon; setKapasitas(kapasitas); setJumlahPengungsi(jumlah); this.kontak=kontak;
    }
    public int getIdLokasi() { return idLokasi; }
    public void setIdLokasi(int v) { idLokasi=v; }
    public String getNama() { return nama; }
    public void setNama(String v) { if(v==null || v.isBlank()) throw new IllegalArgumentException("Nama wajib"); nama=v.trim(); }
    public String getAlamat() { return alamat; }
    public void setAlamat(String v) { if(v==null || v.isBlank()) throw new IllegalArgumentException("Alamat wajib"); alamat=v.trim(); }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double v) { if(v!=null && (v < -90 || v > 90)) throw new IllegalArgumentException("Latitude tidak valid"); latitude=v; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double v) { if(v!=null && (v < -180 || v > 180)) throw new IllegalArgumentException("Longitude tidak valid"); longitude=v; }
    public int getKapasitas() { return kapasitas; }
    public void setKapasitas(int v) { if(v<=0 || v<jumlahPengungsi) throw new IllegalArgumentException("Kapasitas tidak valid"); kapasitas=v; }
    public int getJumlahPengungsi() { return jumlahPengungsi; }
    public void setJumlahPengungsi(int v) { if(v<0 || v>kapasitas) throw new IllegalArgumentException("Jumlah pengungsi tidak valid"); jumlahPengungsi=v; }
    public String getKontak() { return kontak; }
    public void setKontak(String v) { kontak=v; }
    public int sisaKapasitas() { return kapasitas-jumlahPengungsi; }
    @Override public String toString() { return nama+" ("+jumlahPengungsi+"/"+kapasitas+")"; }
    @Override public boolean equals(Object o) { return o instanceof LokasiPengungsian l && idLokasi==l.idLokasi; }
    @Override public int hashCode() { return Objects.hash(idLokasi); }
}
