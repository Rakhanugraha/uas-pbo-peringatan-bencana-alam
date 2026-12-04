package com.ders.exception;

/** Jumlah pengungsi melampaui kapasitas lokasi. */
public class KapasitasPenuhException extends DersException {
    public KapasitasPenuhException(String message) { super(message); }
}
