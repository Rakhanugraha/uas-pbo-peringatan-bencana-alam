package com.ders.strategy;

import com.ders.model.Prioritas;

/** Implementasi rumus BR-03. */
public class PrioritasStandar implements StrategiPrioritas {
    @Override public int hitungSkor(int korban, int kerusakan, boolean ancaman) {
        validasi(korban,kerusakan);
        return korban*3 + kerusakan*2 + (ancaman?5:0);
    }
    @Override public Prioritas hitung(int korban, int kerusakan, boolean ancaman) { return dariSkor(hitungSkor(korban,kerusakan,ancaman)); }
    @Override public String getNama() { return "STANDAR"; }
    protected Prioritas dariSkor(int score) {
        if(score>=30) return Prioritas.KRITIS;
        if(score>=20) return Prioritas.TINGGI;
        if(score>=10) return Prioritas.SEDANG;
        return Prioritas.RENDAH;
    }
    protected void validasi(int korban,int kerusakan) {
        if(korban<0 || kerusakan<1 || kerusakan>5) throw new IllegalArgumentException("Korban harus >= 0 dan kerusakan harus 1-5.");
    }
}
