package com.ders.service;

import com.ders.exception.DersException;
import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DataTidakValidException;
import com.ders.model.*;
import com.ders.repository.JdbcDersRepository;
import com.ders.util.WaktuProvider;

import java.util.Comparator;
import java.util.Objects;
import java.util.List;
import java.util.PriorityQueue;
import java.util.stream.Collectors;

/** Orkestrasi status, antrean prioritas, dan pemantauan kejadian. */
public class KejadianService {
    private final JdbcDersRepository repository;
    private final WaktuProvider waktu;
    private final NotifikasiService notifikasi;
    private final PenangananService penanganan;
    public KejadianService(JdbcDersRepository repository,WaktuProvider waktu) {
        this.repository=repository; this.waktu=waktu; this.notifikasi=new NotifikasiService(repository);
        this.penanganan=new PenangananService(repository);
    }
    public List<Kejadian> semua() throws DersException { return repository.semuaKejadian(); }
    public Kejadian cari(int id) throws DersException { return repository.kejadian(id); }
    public List<Kejadian> tugasSaya(Pengguna actor) throws DersException {
        if(actor==null || !actor.isAktif() || actor.getPeran()!=Peran.PETUGAS
            || !actor.getHakAkses().contains("STATUS_UBAH_TUGAS_SENDIRI"))
            throw new AutentikasiGagalException("Daftar tugas memerlukan hak akses STATUS_UBAH_TUGAS_SENDIRI.");
        return repository.tugasPetugas(actor.getIdPengguna());
    }
    public boolean petugasTertaut(Pengguna actor) throws DersException {
        if(actor==null || !actor.isAktif() || actor.getPeran()!=Peran.PETUGAS
            || !actor.getHakAkses().contains("STATUS_UBAH_TUGAS_SENDIRI"))
            throw new AutentikasiGagalException("Pemeriksaan tugas hanya untuk Petugas Lapangan aktif.");
        return repository.petugasTertaut(actor.getIdPengguna());
    }
    public void verifikasi(int id,int kerusakan,boolean ancaman,Pengguna operator) throws DersException {
        cekHakAkses(operator,"LAPORAN_VERIFIKASI","Verifikasi laporan hanya untuk Operator.");
        repository.verifikasi(id,kerusakan,ancaman,operator);
        Kejadian verified=repository.kejadian(id);
        if(verified!=null) notifikasi.kirimKePeran(Peran.KOORDINATOR,
            "Kejadian "+verified.getLaporan().getKodeLaporan()+" terverifikasi ("+verified.getPrioritas()+").");
    }
    public void tolak(int id,String alasan,Pengguna operator) throws DersException {
        cekHakAkses(operator,"LAPORAN_VERIFIKASI","Penolakan laporan hanya untuk Operator.");
        repository.tolak(id,alasan,operator);
    }
    public void ubahStatus(int id,StatusKejadian status,Pengguna actor,String catatan) throws DersException {
        if(actor==null || !actor.isAktif()) throw new AutentikasiGagalException("Sesi pengguna tidak valid.");
        if(actor.getPeran()==Peran.KOORDINATOR && !actor.getHakAkses().contains("STATUS_UBAH"))
            throw new AutentikasiGagalException("Aksi memerlukan hak akses STATUS_UBAH.");
        if(actor.getPeran()==Peran.PETUGAS && !actor.getHakAkses().contains("STATUS_UBAH_TUGAS_SENDIRI"))
            throw new AutentikasiGagalException("Aksi memerlukan hak akses STATUS_UBAH_TUGAS_SENDIRI.");
        if(actor.getPeran()!=Peran.KOORDINATOR && actor.getPeran()!=Peran.PETUGAS)
            throw new AutentikasiGagalException("Hanya Koordinator atau Petugas aktif yang dapat mengubah status.");
        if(status==null) throw new DataTidakValidException("Status baru wajib dipilih.");
        if((actor.getPeran()==Peran.KOORDINATOR || actor.getPeran()==Peran.PETUGAS) && (catatan==null || catatan.isBlank()))
            throw new DataTidakValidException(actor.getPeran()==Peran.PETUGAS?"Catatan lapangan wajib diisi.":"Catatan progres wajib diisi.");
        if(actor.getPeran()==Peran.PETUGAS) {
            repository.ubahStatusPetugas(id,status,actor,catatan);
            if(status==StatusKejadian.SELESAI) {
                Kejadian completed=repository.kejadian(id);
                if(completed!=null) {
                    String message="Kejadian "+completed.getLaporan().getKodeLaporan()+" telah selesai.";
                    notifikasi.kirimKePeran(Peran.KOORDINATOR,message);
                    notifikasi.kirimKePeran(Peran.PIMPINAN,message);
                }
            }
            return;
        }
        if(actor.getPeran()==Peran.KOORDINATOR) {
            repository.ubahStatusDenganSelesaikan(id,status,actor,catatan,
                (connection,incidentId,now)->penanganan.selesaikan(connection,incidentId,now,actor));
        } else repository.ubahStatus(id,status,actor,catatan);
    }
    public PriorityQueue<Kejadian> antreanPrioritas() throws DersException {
        // [PBO: Collection] PriorityQueue menggunakan Comparator domain untuk antrean kerja.
        PriorityQueue<Kejadian> queue=new PriorityQueue<>(new KejadianComparator()); queue.addAll(repository.semuaKejadian()); return queue;
    }
    public List<Kejadian> daftarTerlambat() throws DersException {
        return repository.semuaKejadian().stream().filter(k->k.cekTerlambat(waktu.sekarang())).collect(Collectors.toList());
    }
    public List<Kejadian> filter(StatusKejadian status,Prioritas priority,Integer kind,String query) throws DersException {
        String q=query==null?"":query.trim().toLowerCase();
        return repository.semuaKejadian().stream()
            .filter(k->status==null || k.getStatus()==status)
            .filter(k->priority==null || k.getPrioritas()==priority)
            .filter(k->kind==null || k.getLaporan().getJenisBencana().getIdJenis()==kind)
            .filter(k->q.isEmpty() || k.toString().toLowerCase().contains(q) || Objects.toString(k.getLaporan().getAlamat(),"").toLowerCase().contains(q)
                || k.getLaporan().getDeskripsi().toLowerCase().contains(q))
            .sorted(new KejadianComparator()).collect(Collectors.toList());
    }
    public void tautkanLokasi(int idKejadian,int idLokasi,Pengguna actor) throws DersException {
        if(actor==null || !actor.isAktif() || (actor.getPeran()!=Peran.KOORDINATOR && actor.getPeran()!=Peran.PENGELOLA))
            throw new AutentikasiGagalException("Aksi hanya untuk Koordinator atau Pengelola Pengungsian.");
        repository.tautkanLokasi(idKejadian,idLokasi,actor);
    }
    public void tautkanLokasi(int idKejadian,List<Integer> idLokasi,Pengguna actor) throws DersException {
        cekKoordinatorLokasi(actor);
        repository.tautkanLokasi(idKejadian,idLokasi);
    }
    public void lepasLokasi(int idKejadian,List<Integer> idLokasi,Pengguna actor) throws DersException {
        cekKoordinatorLokasi(actor);
        repository.lepasLokasi(idKejadian,idLokasi);
    }
    private void cekKoordinatorLokasi(Pengguna actor) throws AutentikasiGagalException {
        if(actor==null || !actor.isAktif() || !actor.getHakAkses().contains("LOKASI_TAUTKAN"))
            throw new AutentikasiGagalException("Aksi memerlukan hak akses LOKASI_TAUTKAN.");
    }
    private void cekPeran(Pengguna actor,Peran role,String message) throws AutentikasiGagalException {
        if(actor==null || !actor.isAktif() || actor.getPeran()!=role) throw new AutentikasiGagalException(message);
    }
    private void cekHakAkses(Pengguna actor,String permission,String message) throws AutentikasiGagalException {
        if(actor==null || !actor.isAktif() || !actor.getHakAkses().contains(permission))
            throw new AutentikasiGagalException(message);
    }
}
