package com.ders.util;

import com.ders.exception.DataTidakValidException;

/** Validasi nilai yang digunakan lintas layanan. */
public final class Validator {
    private Validator() { }
    public static String wajib(String value, String nama) throws DataTidakValidException {
        if (value == null || value.isBlank()) throw new DataTidakValidException(nama + " wajib diisi.");
        return value.trim();
    }
    public static void nonNegatif(int value, String nama) throws DataTidakValidException {
        if (value < 0) throw new DataTidakValidException(nama + " tidak boleh negatif.");
    }
}
