package com.ders.model;

import java.util.Objects;

/** Abstraksi untuk sumber daya yang dapat dialokasikan. */
// [PBO: Abstraction] Subclass mendefinisikan ketersediaan dan perubahan alokasi.
public abstract class SumberDaya {
    private int id;
    private String nama;
    protected SumberDaya() { }
    protected SumberDaya(int id, String nama) { setId(id); setNama(nama); }
    public int getId() { return id; }
    public void setId(int id) { if (id < 0) throw new IllegalArgumentException("ID tidak valid"); this.id = id; }
    public String getNama() { return nama; }
    public void setNama(String nama) { if (nama == null || nama.isBlank()) throw new IllegalArgumentException("Nama wajib diisi"); this.nama = nama.trim(); }
    public abstract boolean isTersedia();
    public abstract void alokasikan(int jumlah);
    public abstract void lepaskan(int jumlah);
    @Override public boolean equals(Object other) { return other!=null && getClass()==other.getClass() && id==((SumberDaya)other).id; }
    @Override public int hashCode() { return Objects.hash(getClass(),id); }
    @Override public String toString() { return nama+" (#"+id+")"; }
}
