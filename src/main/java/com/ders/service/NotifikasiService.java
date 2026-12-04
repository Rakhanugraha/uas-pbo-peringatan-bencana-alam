package com.ders.service;

import com.ders.exception.DersException;
import com.ders.model.Notifikasi;
import com.ders.repository.JdbcDersRepository;

import java.util.List;

/** Membaca dan menandai notifikasi milik pengguna. */
public class NotifikasiService {
    private final JdbcDersRepository repository;
    public NotifikasiService(JdbcDersRepository repository) { this.repository=repository; }
    public List<Notifikasi> daftar(int idPengguna) throws DersException { return repository.notifikasi(idPengguna); }
    public int jumlahBelumDibaca(int idPengguna) throws DersException { return repository.jumlahBelumDibaca(idPengguna); }
    public void tandaiDibaca(int idNotifikasi,int idPengguna) throws DersException { repository.tandaiDibaca(idNotifikasi,idPengguna); }
}
