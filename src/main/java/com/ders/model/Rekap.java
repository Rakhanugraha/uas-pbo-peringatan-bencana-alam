package com.ders.model;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Kumpulan hitungan periode berdasarkan status, prioritas, dan jenis. */
public class Rekap {
    private final EnumMap<StatusKejadian,Long> perStatus = new EnumMap<>(StatusKejadian.class);
    private final EnumMap<Prioritas,Long> perPrioritas = new EnumMap<>(Prioritas.class);
    private final Map<String,Long> perJenis = new LinkedHashMap<>();
    public EnumMap<StatusKejadian,Long> getPerStatus() { return new EnumMap<>(perStatus); }
    public EnumMap<Prioritas,Long> getPerPrioritas() { return new EnumMap<>(perPrioritas); }
    public Map<String,Long> getPerJenis() { return new LinkedHashMap<>(perJenis); }
    public void setStatus(StatusKejadian k,long v) { perStatus.put(k,v); }
    public void setPrioritas(Prioritas k,long v) { perPrioritas.put(k,v); }
    public void setJenis(String k,long v) { perJenis.put(k,v); }
}
