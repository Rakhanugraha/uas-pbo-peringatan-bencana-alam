package com.ders.repository;

import com.ders.exception.DersException;

import java.util.List;
import java.util.Optional;

/** Kontrak CRUD generik untuk penyimpanan entitas. */
// [PBO: Abstraction] Layanan bergantung pada kontrak repositori, bukan detail JDBC.
public interface Repository<T, ID> {
    T simpan(T entitas) throws DersException;
    Optional<T> cariById(ID id) throws DersException;
    List<T> semua() throws DersException;
    void ubah(T entitas) throws DersException;
    void hapus(ID id) throws DersException;
}
