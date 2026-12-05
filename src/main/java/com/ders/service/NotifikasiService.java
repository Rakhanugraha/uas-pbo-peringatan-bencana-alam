package com.ders.service;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DataTidakValidException;
import com.ders.exception.DersException;
import com.ders.model.Notifikasi;
import com.ders.model.Pengguna;
import com.ders.model.Peran;
import com.ders.repository.JdbcDersRepository;

import java.util.List;

/** Membaca dan menandai notifikasi milik pengguna. */
public class NotifikasiService {
    private final JdbcDersRepository repository;
    public NotifikasiService(JdbcDersRepository repository) { this.repository=repository; }
    public List<Notifikasi> daftar(Pengguna actor) throws DersException {
        cek(actor);
        return repository.notifikasi(actor.getIdPengguna());
    }
    public int jumlahBelumDibaca(Pengguna actor) throws DersException {
        cek(actor);
        return repository.jumlahBelumDibaca(actor.getIdPengguna());
    }
    public void tandaiDibaca(int idNotifikasi,Pengguna actor) throws DersException {
        cek(actor);
        repository.tandaiDibaca(idNotifikasi,actor.getIdPengguna());
    }
    public void tandaiSemuaDibaca(Pengguna actor) throws DersException {
        cek(actor);
        repository.tandaiSemuaDibaca(actor.getIdPengguna());
    }
    public void kirimKePeran(Peran role,String message) throws DersException {
        if(role==null || message==null || message.isBlank()) throw new DataTidakValidException("Peran dan pesan notifikasi wajib diisi.");
        repository.kirimKePeran(role,message);
    }
    public void kirimKe(int idPengguna,String message) throws DersException {
        repository.kirimKe(idPengguna,message);
    }
    private void cek(Pengguna actor) throws AutentikasiGagalException {
        if(actor==null || !actor.isAktif()) throw new AutentikasiGagalException("Sesi pengguna tidak valid.");
    }
}
