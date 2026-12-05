package com.ders.service;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DersException;
import com.ders.model.Pengguna;
import com.ders.model.Peran;
import com.ders.model.Rekap;
import com.ders.repository.JdbcDersRepository;

import java.time.LocalDateTime;

/** Membuat ringkasan insiden pada rentang waktu yang dipilih pimpinan. */
public class RekapService {
    private final JdbcDersRepository repository;
    public RekapService(JdbcDersRepository repository) { this.repository=repository; }
    public Rekap rekap(LocalDateTime dari,LocalDateTime sampai,Pengguna actor) throws DersException {
        if(actor==null || !actor.isAktif() || !actor.getHakAkses().contains("REKAP_LIHAT"))
            throw new AutentikasiGagalException("Rekapitulasi memerlukan hak akses REKAP_LIHAT.");
        if(dari==null || sampai==null || dari.isAfter(sampai)) throw new com.ders.exception.DataTidakValidException("Periode rekap tidak valid.");
        return repository.rekap(dari,sampai);
    }
}
