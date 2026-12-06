package com.ders.service;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DataTidakValidException;
import com.ders.exception.DersException;
import com.ders.model.*;
import com.ders.repository.JdbcDersRepository;

import java.util.List;

/** Operasi master data yang dibatasi khusus untuk Administrator. */
public class MasterDataService {
    private final JdbcDersRepository repository;
    public MasterDataService(JdbcDersRepository repository) { this.repository=repository; }
    public List<Pengguna> semuaPengguna(Pengguna actor) throws DersException { cek(actor,"MASTER_KELOLA"); return repository.semuaPengguna(); }
    public List<Petugas> semuaPetugas(Pengguna actor) throws DersException { cek(actor,"MASTER_KELOLA"); return repository.semuaPetugas(); }
    public List<Peralatan> semuaPeralatan(Pengguna actor) throws DersException { cek(actor,"MASTER_KELOLA"); return repository.semuaPeralatan(); }
    public List<JenisBencana> semuaJenis(Pengguna actor) throws DersException { cek(actor,"MASTER_KELOLA"); return repository.semuaJenis(); }
    public void simpanPengguna(Pengguna user,String password,Pengguna actor) throws DersException {
        cek(actor,"MASTER_KELOLA");
        if(user==null) throw new DataTidakValidException("Pengguna wajib diisi.");
        if(user.getIdPengguna()==actor.getIdPengguna() && !user.isAktif())
            throw new DataTidakValidException("Admin yang sedang login tidak dapat menonaktifkan akunnya sendiri.");
        if(user.getUsername()==null || user.getUsername().trim().length()<4
            || user.getUsername().trim().chars().anyMatch(Character::isWhitespace))
            throw new DataTidakValidException("Username minimal 4 karakter dan tidak boleh mengandung spasi.");
        if(repository.usernameDipakai(user.getUsername().trim(),user.getIdPengguna()))
            throw new DataTidakValidException("Username sudah digunakan.");
        if(user.getIdPengguna()>0) {
            Pengguna existing=repository.pengguna(user.getIdPengguna());
            if(existing==null) throw new DataTidakValidException("Pengguna tidak ditemukan.");
            if(existing.getPeran()==Peran.ADMIN && existing.isAktif()
                && (user.getPeran()!=Peran.ADMIN || !user.isAktif())
                && repository.jumlahAdminAktifSelain(existing.getIdPengguna())==0)
                throw new DataTidakValidException("Administrator aktif terakhir tidak dapat dinonaktifkan atau diturunkan perannya.");
        }
        if(user.getIdPengguna()==0 && (password==null || password.isBlank()))
            throw new DataTidakValidException("Password awal wajib diisi.");
        repository.simpanPengguna(user,password,actor);
    }
    public void simpanPetugas(Petugas p,Pengguna actor) throws DersException {
        cek(actor,"MASTER_KELOLA");
        if(p==null || p.getNama()==null || p.getNama().isBlank() || p.getStatus()==null)
            throw new DataTidakValidException("Nama dan status petugas wajib diisi.");
        if(p.getIdPengguna()!=null) {
            Pengguna linked=repository.pengguna(p.getIdPengguna());
            if(linked==null || linked.getPeran()!=Peran.PETUGAS)
                throw new DataTidakValidException("Akun tertaut harus pengguna berperan PETUGAS.");
        }
        repository.simpanPetugas(p,actor);
    }
    public void simpanPeralatan(Peralatan p,Pengguna actor) throws DersException {
        cek(actor,"MASTER_KELOLA");
        if(p==null || p.getNama()==null || p.getNama().isBlank()) throw new DataTidakValidException("Nama peralatan wajib diisi.");
        if(p.getStokTotal()<0 || p.getStokTersedia()<0 || p.getStokTersedia()>p.getStokTotal())
            throw new DataTidakValidException("Stok harus nonnegatif dan stok tersedia tidak boleh melebihi stok total.");
        repository.simpanPeralatan(p,actor);
    }
    public void simpanJenis(JenisBencana j,Pengguna actor) throws DersException {
        cek(actor,"MASTER_KELOLA");
        if(j==null || j.getNamaJenis()==null || j.getNamaJenis().isBlank()) throw new DataTidakValidException("Nama jenis bencana wajib diisi.");
        repository.simpanJenis(j,actor);
    }
    public void nonaktifkanPengguna(int id,Pengguna actor) throws DersException {
        cek(actor,"MASTER_KELOLA");
        Pengguna user=repository.pengguna(id);
        if(user==null) throw new DataTidakValidException("Pengguna tidak ditemukan.");
        Pengguna inactive=PenggunaFactory.buat(user.getPeran(),user.getIdPengguna(),user.getNama(),
            user.getUsername(),user.getPasswordHash(),false);
        inactive.setJabatan(user.getJabatan());
        simpanPengguna(inactive,null,actor);
    }
    public void hapus(String tabel,int id,Pengguna actor) throws DersException { cek(actor,"MASTER_KELOLA"); repository.hapusMaster(tabel,id,actor); }
    public String strategiAktif() throws DersException { return repository.strategiAktif(); }
    public String strategiAktif(Pengguna actor) throws DersException { cek(actor,"PENGATURAN_UBAH"); return repository.strategiAktif(); }
    public void ubahStrategi(String value,Pengguna actor) throws DersException { cek(actor,"PENGATURAN_UBAH"); repository.ubahStrategi(value,actor); }
    private void cek(Pengguna actor,String permission) throws DersException {
        if(actor==null || !actor.isAktif() || !actor.getHakAkses().contains(permission))
            throw new AutentikasiGagalException("Aksi memerlukan hak akses "+permission+".");
        Pengguna current=repository.pengguna(actor.getIdPengguna());
        if(current==null || !current.isAktif() || current.getPeran()!=actor.getPeran()
            || !current.getHakAkses().contains(permission))
            throw new AutentikasiGagalException("Sesi tidak aktif atau hak akses telah berubah.");
    }
}
