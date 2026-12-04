package com.ders.exception;

/** Data masukan tidak memenuhi aturan validasi. */
public class DataTidakValidException extends DersException {
    public DataTidakValidException(String message) { super(message); }
}
