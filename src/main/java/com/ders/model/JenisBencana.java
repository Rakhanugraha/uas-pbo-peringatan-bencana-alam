package com.ders.model;

import java.util.Objects;

/** Master kategori bencana. */
public class JenisBencana {
    private int idJenis;
    private String namaJenis;
    public JenisBencana() { }
    public JenisBencana(int id, String nama) { setIdJenis(id); setNamaJenis(nama); }
    public int getIdJenis() { return idJenis; }
    public void setIdJenis(int value) { if(value<0) throw new IllegalArgumentException("ID tidak valid"); idJenis=value; }
    public String getNamaJenis() { return namaJenis; }
    public void setNamaJenis(String value) { if(value==null || value.isBlank()) throw new IllegalArgumentException("Nama jenis wajib diisi"); namaJenis=value.trim(); }
    @Override public String toString() { return namaJenis; }
    @Override public boolean equals(Object other) { return other instanceof JenisBencana j && idJenis==j.idJenis; }
    @Override public int hashCode() { return Objects.hash(idJenis); }
}
