package com.ders.service;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DersException;
import com.ders.model.*;
import com.ders.repository.JdbcDersRepository;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Pengelolaan alokasi personel dan peralatan. */
public class PenangananService {
    private final JdbcDersRepository repository;
    private final NotifikasiService notifikasi;
    public PenangananService(JdbcDersRepository repository) { this.repository=repository; this.notifikasi=new NotifikasiService(repository); }
    public List<Kejadian> daftarAlokasi(Pengguna actor) throws DersException {
        cekKoordinator(actor);
        return repository.semuaKejadian().stream()
            .filter(k->k.getStatus()==StatusKejadian.TERVERIFIKASI || k.getStatus()==StatusKejadian.DALAM_PENANGANAN)
            .sorted(new KejadianComparator()).collect(Collectors.toCollection(ArrayList::new));
    }
    public List<Petugas> petugasTersedia(Pengguna actor) throws DersException {
        cekKoordinator(actor);
        return repository.semuaPetugas().stream().filter(p->p.getStatus()==StatusPetugas.TERSEDIA).toList();
    }
    public List<Peralatan> daftarPeralatan(Pengguna actor) throws DersException {
        cekKoordinator(actor);
        return repository.semuaPeralatan();
    }
    public void alokasikan(int idKejadian,List<Integer> idPetugas,Map<Integer,Integer> peralatanJumlah,Pengguna koordinator) throws DersException {
        cekKoordinator(koordinator);
        repository.alokasikanKoordinator(idKejadian,idPetugas,peralatanJumlah,koordinator);
        if(idPetugas!=null && !idPetugas.isEmpty()) {
            for(Petugas staff:repository.semuaPetugas()) {
                if(idPetugas.contains(staff.getId()) && staff.getIdPengguna()!=null)
                    notifikasi.kirimKe(staff.getIdPengguna(),"Anda ditugaskan pada kejadian #"+idKejadian+".");
            }
        }
    }
    public void selesaikan(Connection connection,int idKejadian,LocalDateTime now,Pengguna koordinator) throws DersException {
        if(koordinator==null || !koordinator.isAktif() || !koordinator.getHakAkses().contains("STATUS_UBAH"))
            throw new AutentikasiGagalException("Aksi penyelesaian memerlukan hak akses STATUS_UBAH.");
        try { repository.selesaikanSumberDaya(connection,idKejadian,now); }
        catch(SQLException ex) { throw new DersException("Gagal mengembalikan sumber daya: "+ex.getMessage(),ex); }
    }
    private void cekKoordinator(Pengguna actor) throws AutentikasiGagalException {
        if(actor==null || !actor.isAktif() || !actor.getHakAkses().contains("ALOKASI_KELOLA"))
            throw new AutentikasiGagalException("Aksi alokasi memerlukan hak akses ALOKASI_KELOLA.");
    }
}
