package com.ders.strategy;

import com.ders.model.Prioritas;

/** Kontrak untuk penilaian tingkat prioritas kejadian. */
// [PBO: Abstraction] Strategi menyembunyikan detail rumus prioritas.
public interface StrategiPrioritas {
    Prioritas hitung(int korban, int kerusakan, boolean ancaman);
    int hitungSkor(int korban, int kerusakan, boolean ancaman);
    String getNama();
}
