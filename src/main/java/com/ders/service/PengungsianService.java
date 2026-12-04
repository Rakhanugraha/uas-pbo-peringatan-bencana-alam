package com.ders.service;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DersException;
import com.ders.model.LokasiPengungsian;
import com.ders.model.Pengguna;
import com.ders.model.Peran;
import com.ders.repository.JdbcDersRepository;

import java.util.List;

/** Operasi CRUD dan pembaruan kapasitas lokasi pengungsian. */
public class PengungsianService {
    private final JdbcDersRepository repository;
    public PengungsianService(JdbcDersRepository repository) { this.repository=repository; }
    public List<LokasiPengungsian> semua() throws DersException { return repository.semuaLokasi(); }
    public void simpan(LokasiPengungsian lokasi,Pengguna actor) throws DersException { cek(actor); repository.simpanLokasi(lokasi); }
    public void hapus(int id,Pengguna actor) throws DersException { cek(actor); repository.hapusLokasi(id); }
    public void updateJumlahPengungsi(int id,int jumlah,Pengguna actor) throws DersException { cek(actor); repository.updatePengungsi(id,jumlah); }
    private void cek(Pengguna p) throws AutentikasiGagalException {
        if(p==null || !p.isAktif() || p.getPeran()!=Peran.PENGELOLA) throw new AutentikasiGagalException("Aksi hanya untuk Pengelola Pengungsian.");
    }
}
