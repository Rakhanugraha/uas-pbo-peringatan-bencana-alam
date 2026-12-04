package com.ders.service;

import com.ders.exception.DersException;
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
    public KejadianService(JdbcDersRepository repository,WaktuProvider waktu) { this.repository=repository; this.waktu=waktu; }
    public List<Kejadian> semua() throws DersException { return repository.semuaKejadian(); }
    public Kejadian cari(int id) throws DersException { return repository.kejadian(id); }
    public List<Kejadian> tugasSaya(int idPengguna) throws DersException { return repository.tugasPetugas(idPengguna); }
    public void verifikasi(int id,int kerusakan,boolean ancaman,Pengguna operator) throws DersException { repository.verifikasi(id,kerusakan,ancaman,operator); }
    public void tolak(int id,String alasan,Pengguna operator) throws DersException { repository.tolak(id,alasan,operator); }
    public void ubahStatus(int id,StatusKejadian status,Pengguna actor,String catatan) throws DersException { repository.ubahStatus(id,status,actor,catatan); }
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
    public void tautkanLokasi(int idKejadian,int idLokasi,Pengguna actor) throws DersException { repository.tautkanLokasi(idKejadian,idLokasi,actor); }
}
