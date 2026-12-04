package com.ders.model;

/** Sumber daya perlengkapan dengan jumlah stok. */
public class Peralatan extends SumberDaya {
    private String kategori;
    private int stokTotal;
    private int stokTersedia;
    public Peralatan() { }
    public Peralatan(int id, String nama, String kategori, int stokTotal, int stokTersedia) {
        super(id,nama); setKategori(kategori); setStokTotal(stokTotal); setStokTersedia(stokTersedia);
    }
    public String getKategori() { return kategori; }
    public void setKategori(String value) { kategori=value; }
    public int getStokTotal() { return stokTotal; }
    public void setStokTotal(int value) { if(value<0 || value<stokTersedia) throw new IllegalArgumentException("Stok total tidak valid"); stokTotal=value; }
    public int getStokTersedia() { return stokTersedia; }
    public void setStokTersedia(int value) { if(value<0 || value>stokTotal) throw new IllegalArgumentException("Stok tersedia tidak valid"); stokTersedia=value; }
    public boolean cekStok(int jumlah) { return jumlah>0 && stokTersedia>=jumlah; }
    @Override public boolean isTersedia() { return stokTersedia>0; }
    @Override public void alokasikan(int jumlah) { if(!cekStok(jumlah)) throw new IllegalStateException("Stok tidak cukup"); stokTersedia-=jumlah; }
    @Override public void lepaskan(int jumlah) { if(jumlah<=0 || stokTersedia+jumlah>stokTotal) throw new IllegalStateException("Jumlah pengembalian tidak valid"); stokTersedia+=jumlah; }
    @Override public String toString() { return getNama()+" ("+stokTersedia+"/"+stokTotal+")"; }
}
