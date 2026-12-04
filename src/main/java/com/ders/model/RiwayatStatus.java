package com.ders.model;

import java.time.LocalDateTime;
import java.util.Objects;

/** Satu catatan perubahan status kejadian. */
public class RiwayatStatus {
    private int idRiwayat;
    private Integer idPengguna;
    private StatusKejadian statusLama;
    private StatusKejadian statusBaru;
    private String catatan;
    private LocalDateTime waktu;
    public RiwayatStatus() { }
    public RiwayatStatus(int id, Integer user, StatusKejadian lama, StatusKejadian baru, String catatan, LocalDateTime waktu) {
        idRiwayat=id; idPengguna=user; statusLama=lama; setStatusBaru(baru); this.catatan=catatan; setWaktu(waktu);
    }
    public int getIdRiwayat() { return idRiwayat; }
    public void setIdRiwayat(int v) { idRiwayat=v; }
    public Integer getIdPengguna() { return idPengguna; }
    public void setIdPengguna(Integer v) { idPengguna=v; }
    public StatusKejadian getStatusLama() { return statusLama; }
    public void setStatusLama(StatusKejadian v) { statusLama=v; }
    public StatusKejadian getStatusBaru() { return statusBaru; }
    public void setStatusBaru(StatusKejadian v) { if(v==null) throw new IllegalArgumentException("Status baru wajib"); statusBaru=v; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String v) { catatan=v; }
    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime v) { if(v==null) throw new IllegalArgumentException("Waktu wajib"); waktu=v; }
    @Override public String toString() { return statusLama+" -> "+statusBaru+" @ "+waktu; }
    @Override public boolean equals(Object other) { return other instanceof RiwayatStatus r && idRiwayat==r.idRiwayat; }
    @Override public int hashCode() { return Objects.hash(idRiwayat); }
}
