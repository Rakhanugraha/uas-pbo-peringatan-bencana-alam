package com.ders.model;

import com.ders.exception.DataTidakValidException;
import com.ders.util.Validator;

import java.time.LocalDateTime;
import java.util.Objects;

/** Informasi awal yang dikirim oleh pelapor. */
// [PBO: Encapsulation] Properti private hanya berubah melalui setter tervalidasi.
public class LaporanKejadian {
    private int idLaporan;
    private String kodeLaporan;
    // [PBO: Association] Laporan merujuk ke master JenisBencana.
    private JenisBencana jenisBencana;
    private String namaPelapor;
    private String noTelepon;
    private String alamat;
    private Double latitude;
    private Double longitude;
    private String deskripsi;
    private int jumlahKorban;
    private String fotoUrl;
    private LocalDateTime waktuKejadian;
    private LocalDateTime waktuLapor;
    public LaporanKejadian() { }
    public LaporanKejadian(JenisBencana jenis, String nama, String telepon, String alamat, Double lat, Double lon,
                           String deskripsi, int korban, LocalDateTime kejadian, LocalDateTime lapor) {
        jenisBencana=jenis; namaPelapor=nama; noTelepon=telepon; this.alamat=alamat; latitude=lat; longitude=lon;
        this.deskripsi=deskripsi; jumlahKorban=korban; waktuKejadian=kejadian; waktuLapor=lapor;
    }
    public void validasiInput() throws DataTidakValidException {
        if(jenisBencana==null) throw new DataTidakValidException("Jenis bencana wajib dipilih.");
        Validator.wajib(namaPelapor,"Nama pelapor"); Validator.wajib(deskripsi,"Deskripsi");
        if((alamat==null || alamat.isBlank()) && (latitude==null || longitude==null))
            throw new DataTidakValidException("Alamat atau koordinat wajib diisi.");
        if((latitude==null)!=(longitude==null) || (latitude!=null && (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180)))
            throw new DataTidakValidException("Koordinat tidak valid.");
        Validator.nonNegatif(jumlahKorban,"Jumlah korban");
        if(waktuKejadian==null || waktuLapor==null) throw new DataTidakValidException("Waktu kejadian dan waktu laporan wajib diisi.");
        if(waktuKejadian.isAfter(waktuLapor)) throw new DataTidakValidException("Waktu kejadian tidak boleh di masa depan.");
    }
    public int getIdLaporan() { return idLaporan; }
    public void setIdLaporan(int v) { idLaporan=v; }
    public String getKodeLaporan() { return kodeLaporan; }
    public void setKodeLaporan(String v) { kodeLaporan=v; }
    public JenisBencana getJenisBencana() { return jenisBencana; }
    public void setJenisBencana(JenisBencana v) { if(v==null) throw new IllegalArgumentException("Jenis wajib diisi"); jenisBencana=v; }
    public String getNamaPelapor() { return namaPelapor; }
    public void setNamaPelapor(String v) { namaPelapor=v; }
    public String getNoTelepon() { return noTelepon; }
    public void setNoTelepon(String v) { noTelepon=v; }
    public String getAlamat() { return alamat; }
    public void setAlamat(String v) { alamat=v; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double v) { if(v!=null && (v < -90 || v > 90)) throw new IllegalArgumentException("Latitude tidak valid"); latitude=v; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double v) { if(v!=null && (v < -180 || v > 180)) throw new IllegalArgumentException("Longitude tidak valid"); longitude=v; }
    public String getDeskripsi() { return deskripsi; }
    public void setDeskripsi(String v) { deskripsi=v; }
    public int getJumlahKorban() { return jumlahKorban; }
    public void setJumlahKorban(int v) { if(v<0) throw new IllegalArgumentException("Korban tidak boleh negatif"); jumlahKorban=v; }
    public String getFotoUrl() { return fotoUrl; }
    public void setFotoUrl(String v) { fotoUrl=v; }
    public LocalDateTime getWaktuKejadian() { return waktuKejadian; }
    public void setWaktuKejadian(LocalDateTime v) { if(v==null) throw new IllegalArgumentException("Waktu wajib diisi"); waktuKejadian=v; }
    public LocalDateTime getWaktuLapor() { return waktuLapor; }
    public void setWaktuLapor(LocalDateTime v) { if(v==null) throw new IllegalArgumentException("Waktu wajib diisi"); waktuLapor=v; }
    @Override public String toString() { return kodeLaporan+" - "+(jenisBencana==null?"":jenisBencana.getNamaJenis()); }
    @Override public boolean equals(Object o) { return o instanceof LaporanKejadian that && idLaporan==that.idLaporan; }
    @Override public int hashCode() { return Objects.hash(idLaporan); }
}
