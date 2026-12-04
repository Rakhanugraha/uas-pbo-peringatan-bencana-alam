package com.ders.strategy;

import com.ders.model.Prioritas;

/** Strategi alternatif dengan bobot korban yang lebih tinggi. */
public class PrioritasBencanaBesar extends PrioritasStandar {
    @Override public int hitungSkor(int korban, int kerusakan, boolean ancaman) {
        validasi(korban,kerusakan);
        return korban*5 + kerusakan*2 + (ancaman?5:0);
    }
    @Override public Prioritas hitung(int korban, int kerusakan, boolean ancaman) { return dariSkor(hitungSkor(korban,kerusakan,ancaman)); }
    @Override public String getNama() { return "BENCANA_BESAR"; }
}
