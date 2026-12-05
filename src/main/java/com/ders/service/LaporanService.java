package com.ders.service;

import com.ders.exception.DataTidakValidException;
import com.ders.exception.DersException;
import com.ders.exception.AutentikasiGagalException;
import com.ders.model.JenisBencana;
import com.ders.model.Kejadian;
import com.ders.model.LaporanKejadian;
import com.ders.model.Prioritas;
import com.ders.model.Pengguna;
import com.ders.model.Peran;
import com.ders.repository.JdbcDersRepository;
import com.ders.util.WaktuProvider;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/** Validasi dan alur publik pembuatan laporan bencana. */
public class LaporanService {
    private final JdbcDersRepository repository;
    private final WaktuProvider waktu;
    public LaporanService(JdbcDersRepository repository,WaktuProvider waktu) { this.repository=repository; this.waktu=waktu; }
    public LaporanKejadian buatLaporan(int idJenis,String pelapor,String telepon,String alamat,Double lat,Double lon,
                                      String deskripsi,int korban,LocalDateTime waktuKejadian) throws DersException {
        return buatLaporan(idJenis,pelapor,telepon,alamat,lat,lon,deskripsi,korban,waktuKejadian,null);
    }
    public LaporanKejadian buatLaporan(int idJenis,String pelapor,String telepon,String alamat,Double lat,Double lon,
                                      String deskripsi,int korban,LocalDateTime waktuKejadian,String fotoUrl) throws DersException {
        JenisBencana jenis=repository.semuaJenis().stream().filter(j->j.getIdJenis()==idJenis).findFirst().orElse(null);
        LaporanKejadian report=new LaporanKejadian(jenis,pelapor,telepon,alamat,lat,lon,deskripsi,korban,waktuKejadian,waktu.sekarang());
        report.setFotoUrl(fotoUrl);
        report.validasiInput();
        return repository.simpan(report);
    }
    public LaporanKejadian buatLaporan(LaporanKejadian report) throws DersException {
        if(report==null) throw new DataTidakValidException("Laporan wajib diisi.");
        report.setWaktuLapor(waktu.sekarang()); report.validasiInput(); return repository.simpan(report);
    }
    public List<Kejadian> cari(String text) throws DersException {
        String query=text==null?"":text.trim().toLowerCase(Locale.ROOT);
        return repository.semuaKejadian().stream().filter(k->query.isEmpty()
            || k.getLaporan().getKodeLaporan().toLowerCase(Locale.ROOT).contains(query)
            || k.getLaporan().getDeskripsi().toLowerCase(Locale.ROOT).contains(query)
            || Objects.toString(k.getLaporan().getAlamat(),"").toLowerCase(Locale.ROOT).contains(query)
            || k.getLaporan().getJenisBencana().getNamaJenis().toLowerCase(Locale.ROOT).contains(query))
            .collect(Collectors.toList());
    }
    /** Overload pencarian untuk filter prioritas. */
    public List<Kejadian> cari(Prioritas priority) throws DersException {
        return repository.semuaKejadian().stream().filter(k->k.getPrioritas()==priority).collect(Collectors.toList());
    }
    public List<JenisBencana> jenisBencana() throws DersException { return repository.semuaJenis(); }
    public List<Kejadian> laporanMasuk(Pengguna actor) throws DersException {
        if(actor==null || !actor.isAktif() || actor.getPeran()!=Peran.OPERATOR)
            throw new AutentikasiGagalException("Daftar laporan masuk hanya untuk Operator.");
        return repository.semuaKejadian().stream()
            .filter(k->k.getStatus()==com.ders.model.StatusKejadian.DILAPORKAN)
            .collect(Collectors.toList());
    }
    public Pengguna operatorAktif() throws DersException {
        return repository.semuaPengguna().stream().filter(u->u.isAktif()&&u.getPeran()==Peran.OPERATOR).findFirst().orElse(null);
    }
}
