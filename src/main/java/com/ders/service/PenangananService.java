package com.ders.service;

import com.ders.exception.DersException;
import com.ders.model.Pengguna;
import com.ders.repository.JdbcDersRepository;

import java.util.List;
import java.util.Map;

/** Pengelolaan alokasi personel dan peralatan. */
public class PenangananService {
    private final JdbcDersRepository repository;
    public PenangananService(JdbcDersRepository repository) { this.repository=repository; }
    public void alokasikan(int idKejadian,List<Integer> idPetugas,Map<Integer,Integer> peralatanJumlah,Pengguna koordinator) throws DersException {
        repository.alokasikan(idKejadian,idPetugas,peralatanJumlah,koordinator);
    }
}
