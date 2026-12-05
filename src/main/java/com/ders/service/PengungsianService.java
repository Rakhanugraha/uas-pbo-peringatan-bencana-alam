package com.ders.service;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DataTidakValidException;
import com.ders.exception.DersException;
import com.ders.exception.KapasitasPenuhException;
import com.ders.model.LokasiPengungsian;
import com.ders.model.Pengguna;
import com.ders.repository.JdbcDersRepository;

import java.util.List;

/** Operasi CRUD dan pembaruan kapasitas lokasi pengungsian. */
public class PengungsianService {
    private final JdbcDersRepository repository;
    public PengungsianService(JdbcDersRepository repository) { this.repository=repository; }
    public List<LokasiPengungsian> semua() throws DersException { return repository.semuaLokasi(); }
    public void simpan(LokasiPengungsian lokasi,Pengguna actor) throws DersException {
        cek(actor,"LOKASI_KELOLA");
        if(lokasi==null) throw new DataTidakValidException("Data lokasi wajib diisi.");
        if(lokasi.getNama()==null || lokasi.getNama().isBlank()) throw new DataTidakValidException("Nama lokasi wajib diisi.");
        if(lokasi.getAlamat()==null || lokasi.getAlamat().isBlank()) throw new DataTidakValidException("Alamat lokasi wajib diisi.");
        if(lokasi.getKapasitas()<=0) throw new DataTidakValidException("Kapasitas harus lebih dari nol.");
        if(lokasi.getIdLokasi()>0) {
            LokasiPengungsian current=repository.semuaLokasi().stream()
                .filter(existing->existing.getIdLokasi()==lokasi.getIdLokasi()).findFirst().orElse(null);
            if(current!=null && lokasi.getKapasitas()<current.getJumlahPengungsi())
                throw new DataTidakValidException("Kapasitas baru tidak boleh lebih kecil dari jumlah pengungsi saat ini.");
        }
        if(lokasi.getJumlahPengungsi()<0) throw new DataTidakValidException("Jumlah pengungsi tidak boleh negatif.");
        if(lokasi.getJumlahPengungsi()>lokasi.getKapasitas()) throw new KapasitasPenuhException("Jumlah pengungsi melebihi kapasitas lokasi.");
        if(lokasi.getLatitude()!=null && (lokasi.getLatitude() < -90 || lokasi.getLatitude() > 90))
            throw new DataTidakValidException("Latitude harus berada di antara -90 dan 90.");
        if(lokasi.getLongitude()!=null && (lokasi.getLongitude() < -180 || lokasi.getLongitude() > 180))
            throw new DataTidakValidException("Longitude harus berada di antara -180 dan 180.");
        if((lokasi.getLatitude()==null)!=(lokasi.getLongitude()==null))
            throw new DataTidakValidException("Latitude dan longitude harus diisi berpasangan.");
        repository.simpanLokasi(lokasi);
    }
    public void hapus(int id,Pengguna actor) throws DersException { cek(actor,"LOKASI_KELOLA"); repository.hapusLokasi(id); }
    public void updateJumlahPengungsi(int id,int jumlah,Pengguna actor) throws DersException {
        cek(actor,"PENGUNGSI_UBAH");
        if(jumlah<0) throw new DataTidakValidException("Jumlah pengungsi tidak boleh negatif.");
        repository.updatePengungsi(id,jumlah);
    }
    private void cek(Pengguna p,String permission) throws AutentikasiGagalException {
        if(p==null || !p.isAktif() || !p.getHakAkses().contains(permission))
            throw new AutentikasiGagalException("Aksi memerlukan hak akses "+permission+".");
    }
}
