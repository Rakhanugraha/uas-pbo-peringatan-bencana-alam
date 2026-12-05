package com.ders;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DataTidakValidException;
import com.ders.exception.StatusTidakValidException;
import com.ders.model.Kejadian;
import com.ders.model.Prioritas;
import com.ders.model.Pengguna;
import com.ders.model.StatusKejadian;
import com.ders.repository.JdbcDersRepository;
import com.ders.service.AuthService;
import com.ders.service.KejadianService;
import com.ders.service.LaporanService;
import com.ders.service.NotifikasiService;
import com.ders.util.Database;
import com.ders.util.WaktuProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class OperatorFeatureTest {
    @TempDir Path tempDir;
    private WaktuProvider waktu;
    private JdbcDersRepository repository;
    private AuthService auth;
    private LaporanService laporan;
    private KejadianService kejadian;
    private NotifikasiService notifikasi;
    private Pengguna operator;
    private Pengguna coordinator;
    private Pengguna admin;

    @BeforeEach
    void setUp() throws Exception {
        waktu=new WaktuProvider();
        Database database=new Database("jdbc:sqlite:"+tempDir.resolve("operator-test.db"),waktu);
        database.inisialisasi();
        repository=new JdbcDersRepository(database,waktu);
        auth=new AuthService(repository);
        laporan=new LaporanService(repository,waktu);
        kejadian=new KejadianService(repository,waktu);
        notifikasi=new NotifikasiService(repository);
        operator=auth.login("rina","password123");
        coordinator=auth.login("budi","password123");
        admin=auth.login("admin","password123");
    }

    @Test
    void verifikasiMenyimpanStatusPrioritasOperatorRiwayatDanNotifikasi() throws Exception {
        int coordinatorUnread=notifikasi.jumlahBelumDibaca(coordinator);
        kejadian.verifikasi(2,3,false,operator);
        Kejadian verified=kejadian.cari(2);
        assertEquals(StatusKejadian.TERVERIFIKASI,verified.getStatus());
        assertEquals(12,verified.getSkorPrioritas());
        assertEquals(Prioritas.SEDANG,verified.getPrioritas());
        assertEquals(operator.getIdPengguna(),verified.getIdOperator());
        assertEquals(StatusKejadian.DILAPORKAN,verified.getRiwayat().get(verified.getRiwayat().size()-1).getStatusLama());
        assertEquals(StatusKejadian.TERVERIFIKASI,verified.getRiwayat().get(verified.getRiwayat().size()-1).getStatusBaru());
        assertEquals(coordinatorUnread+1,notifikasi.jumlahBelumDibaca(coordinator));
    }

    @Test
    void verifikasiStatusSelainDilaporkanDitolak() {
        assertThrows(StatusTidakValidException.class,()->kejadian.verifikasi(1,3,false,operator));
    }

    @Test
    void tolakTanpaAlasanDitolak() {
        assertThrows(DataTidakValidException.class,()->kejadian.tolak(2,"  ",operator));
    }

    @Test
    void tolakMencatatAlasanDanRiwayat() throws Exception {
        kejadian.tolak(2,"Laporan tidak valid",operator);
        Kejadian rejected=kejadian.cari(2);
        assertEquals(StatusKejadian.DITOLAK,rejected.getStatus());
        assertEquals("Laporan tidak valid",rejected.getAlasanTolak());
        assertEquals("Laporan tidak valid",rejected.getRiwayat().get(rejected.getRiwayat().size()-1).getCatatan());
        assertEquals(StatusKejadian.DITOLAK,rejected.getRiwayat().get(rejected.getRiwayat().size()-1).getStatusBaru());
    }

    @Test
    void hanyaOperatorDenganHakVerifikasiYangDapatMemprosesLaporan() {
        assertThrows(AutentikasiGagalException.class,()->kejadian.verifikasi(2,3,false,admin));
        assertThrows(AutentikasiGagalException.class,()->kejadian.tolak(2,"Alasan",coordinator));
    }

    @Test
    void skorVerifikasiMengikutiStrategiAktif() throws Exception {
        repository.ubahStrategi("STANDAR",admin);
        int standardId=createReport("Laporan strategi standar");
        kejadian.verifikasi(standardId,2,false,operator);
        assertEquals(16,kejadian.cari(standardId).getSkorPrioritas());
        assertEquals(Prioritas.SEDANG,kejadian.cari(standardId).getPrioritas());

        repository.ubahStrategi("BENCANA_BESAR",admin);
        int majorId=createReport("Laporan strategi bencana besar");
        kejadian.verifikasi(majorId,2,false,operator);
        assertEquals(24,kejadian.cari(majorId).getSkorPrioritas());
        assertEquals(Prioritas.TINGGI,kejadian.cari(majorId).getPrioritas());
    }

    @Test
    void tandaiNotifikasiDibacaMengurangiJumlahBelumDibaca() throws Exception {
        laporan.buatLaporan(1,"Pelapor Uji","0812","Jalan Uji",null,null,
            "Laporan untuk notifikasi operator.",1,waktu.sekarang().minusMinutes(1));
        int before=notifikasi.jumlahBelumDibaca(operator);
        int unreadId=notifikasi.daftar(operator).stream().filter(n->!n.isSudahDibaca())
            .findFirst().orElseThrow().getIdNotifikasi();
        notifikasi.tandaiDibaca(unreadId,operator);
        assertEquals(before-1,notifikasi.jumlahBelumDibaca(operator));
    }

    private int createReport(String description) throws Exception {
        var report=laporan.buatLaporan(1,"Pelapor Uji","0812","Jalan Uji",null,null,
            description,4,waktu.sekarang().minusMinutes(1));
        return laporan.cari(report.getKodeLaporan()).get(0).getIdKejadian();
    }
}
