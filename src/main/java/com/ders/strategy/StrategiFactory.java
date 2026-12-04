package com.ders.strategy;

/** Pembuat strategi prioritas berdasarkan pengaturan aktif. */
public final class StrategiFactory {
    private StrategiFactory() { }
    public static StrategiPrioritas buat(String nama) {
        if("BENCANA_BESAR".equalsIgnoreCase(nama)) return new PrioritasBencanaBesar();
        return new PrioritasStandar();
    }
}
