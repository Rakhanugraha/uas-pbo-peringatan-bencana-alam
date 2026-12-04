package com.ders.service;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DersException;
import com.ders.model.*;
import com.ders.repository.JdbcDersRepository;

import java.util.List;

/** Operasi master data yang dibatasi khusus untuk Administrator. */
public class MasterDataService {
    private final JdbcDersRepository repository;
    public MasterDataService(JdbcDersRepository repository) { this.repository=repository; }
    public List<Pengguna> semuaPengguna() throws DersException { return repository.semuaPengguna(); }
    public List<Petugas> semuaPetugas() throws DersException { return repository.semuaPetugas(); }
    public List<Peralatan> semuaPeralatan() throws DersException { return repository.semuaPeralatan(); }
    public List<JenisBencana> semuaJenis() throws DersException { return repository.semuaJenis(); }
    public void simpanPengguna(Pengguna user,String password,Pengguna actor) throws DersException { cek(actor); repository.simpanPengguna(user,password,actor); }
    public void simpanPetugas(Petugas p,Pengguna actor) throws DersException { cek(actor); repository.simpanPetugas(p,actor); }
    public void simpanPeralatan(Peralatan p,Pengguna actor) throws DersException { cek(actor); repository.simpanPeralatan(p,actor); }
    public void simpanJenis(JenisBencana j,Pengguna actor) throws DersException { cek(actor); repository.simpanJenis(j,actor); }
    public void hapus(String tabel,int id,Pengguna actor) throws DersException { cek(actor); repository.hapusMaster(tabel,id,actor); }
    public String strategiAktif() throws DersException { return repository.strategiAktif(); }
    public void ubahStrategi(String value,Pengguna actor) throws DersException { cek(actor); repository.ubahStrategi(value,actor); }
    private void cek(Pengguna actor) throws AutentikasiGagalException {
        if(actor==null || !actor.isAktif() || actor.getPeran()!=Peran.ADMIN) throw new AutentikasiGagalException("Aksi hanya dapat dilakukan Administrator.");
    }
}
