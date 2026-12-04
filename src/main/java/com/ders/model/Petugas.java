package com.ders.model;

/** Sumber daya personel lapangan. */
public class Petugas extends SumberDaya {
    private String keahlian;
    private String noTelepon;
    private StatusPetugas status = StatusPetugas.TERSEDIA;
    private Integer idPengguna;
    public Petugas() { }
    public Petugas(int id, String nama, String keahlian, String noTelepon, StatusPetugas status, Integer idPengguna) {
        super(id,nama); this.keahlian=keahlian; this.noTelepon=noTelepon; setStatus(status); this.idPengguna=idPengguna;
    }
    public String getKeahlian() { return keahlian; }
    public void setKeahlian(String value) { keahlian=value; }
    public String getNoTelepon() { return noTelepon; }
    public void setNoTelepon(String value) { noTelepon=value; }
    public StatusPetugas getStatus() { return status; }
    public void setStatus(StatusPetugas value) { if (value==null) throw new IllegalArgumentException("Status wajib diisi"); status=value; }
    public Integer getIdPengguna() { return idPengguna; }
    public void setIdPengguna(Integer value) { idPengguna=value; }
    @Override public boolean isTersedia() { return status == StatusPetugas.TERSEDIA; }
    @Override public void alokasikan(int jumlah) {
        if (jumlah != 1 || !isTersedia()) throw new IllegalStateException("Petugas tidak tersedia");
        status=StatusPetugas.BERTUGAS;
    }
    @Override public void lepaskan(int jumlah) {
        if (jumlah != 1 || status != StatusPetugas.BERTUGAS) throw new IllegalStateException("Alokasi petugas tidak valid");
        status=StatusPetugas.TERSEDIA;
    }
    @Override public String toString() { return getNama()+" - "+status; }
}
