package com.ders;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DataTidakValidException;
import com.ders.exception.SumberDayaTidakTersediaException;
import com.ders.exception.StatusTidakValidException;
import com.ders.model.Kejadian;
import com.ders.model.LokasiPengungsian;
import com.ders.model.Pengguna;
import com.ders.model.Prioritas;
import com.ders.model.StatusKejadian;
import com.ders.model.StatusPetugas;
import com.ders.repository.JdbcDersRepository;
import com.ders.service.AuthService;
import com.ders.service.KejadianService;
import com.ders.service.NotifikasiService;
import com.ders.service.PenangananService;
import com.ders.util.Database;
import com.ders.util.WaktuProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CoordinatorFeatureTest {
    @TempDir Path tempDir;
    private JdbcDersRepository repository;
    private AuthService auth;
    private PenangananService handling;
    private KejadianService incidents;
    private NotifikasiService notifications;
    private Pengguna coordinator;
    private Pengguna operator;
    private Pengguna admin;
    private Pengguna leader;

    @BeforeEach
    void setUp() throws Exception {
        WaktuProvider clock=new WaktuProvider();
        Database database=new Database("jdbc:sqlite:"+tempDir.resolve("coordinator-test.db"),clock);
        database.inisialisasi();
        repository=new JdbcDersRepository(database,clock);
        auth=new AuthService(repository);
        handling=new PenangananService(repository);
        incidents=new KejadianService(repository,clock);
        notifications=new NotifikasiService(repository);
        coordinator=auth.login("budi","password123");
        operator=auth.login("rina","password123");
        admin=auth.login("admin","password123");
        leader=auth.login("direktur","password123");
    }

    @Test
    void alokasiSuksesMengubahPetugasStokStatusRiwayatDanNotifikasi() throws Exception {
        Pengguna staffAccount=auth.login("agus","password123");
        int unread=notifications.jumlahBelumDibaca(staffAccount);
        handling.alokasikan(1,List.of(1),Map.of(1,2),coordinator);
        Kejadian allocated=incidents.cari(1);
        assertEquals(StatusKejadian.DALAM_PENANGANAN,allocated.getStatus());
        assertEquals(1,allocated.getAlokasiPetugas().size());
        assertEquals(StatusPetugas.BERTUGAS,repository.semuaPetugas().stream().filter(p->p.getId()==1).findFirst().orElseThrow().getStatus());
        assertEquals(3,repository.semuaPeralatan().stream().filter(e->e.getId()==1).findFirst().orElseThrow().getStokTersedia());
        assertEquals(StatusKejadian.DALAM_PENANGANAN,allocated.getRiwayat().get(allocated.getRiwayat().size()-1).getStatusBaru());
        assertEquals(unread+1,notifications.jumlahBelumDibaca(staffAccount));
    }

    @Test
    void alokasiDitolakUntukStatusDilaporkanDitolakDanSelesai() throws Exception {
        assertThrows(StatusTidakValidException.class,()->handling.alokasikan(2,List.of(1),Map.of(),coordinator));
        assertThrows(StatusTidakValidException.class,()->handling.alokasikan(4,List.of(1),Map.of(),coordinator));
        incidents.ubahStatus(3,StatusKejadian.SELESAI,coordinator,"Penanganan selesai");
        assertThrows(StatusTidakValidException.class,()->handling.alokasikan(3,List.of(1),Map.of(),coordinator));
    }

    @Test
    void rollbackTotalSaatPetugasTidakTersedia() throws Exception {
        assertThrows(SumberDayaTidakTersediaException.class,
            ()->handling.alokasikan(1,List.of(1,4),Map.of(),coordinator));
        assertEquals(StatusPetugas.TERSEDIA,repository.semuaPetugas().stream().filter(p->p.getId()==1).findFirst().orElseThrow().getStatus());
        assertTrue(incidents.cari(1).getAlokasiPetugas().isEmpty());
        assertEquals(StatusKejadian.TERVERIFIKASI,incidents.cari(1).getStatus());
    }

    @Test
    void rollbackTotalSaatStokTidakCukup() throws Exception {
        assertThrows(SumberDayaTidakTersediaException.class,
            ()->handling.alokasikan(1,List.of(1),Map.of(5,99),coordinator));
        assertEquals(StatusPetugas.TERSEDIA,repository.semuaPetugas().stream().filter(p->p.getId()==1).findFirst().orElseThrow().getStatus());
        assertTrue(incidents.cari(1).getAlokasiPetugas().isEmpty());
        assertEquals(2,repository.semuaPeralatan().stream().filter(e->e.getId()==5).findFirst().orElseThrow().getStokTersedia());
        assertEquals(StatusKejadian.TERVERIFIKASI,incidents.cari(1).getStatus());
    }

    @Test
    void alokasiMemerlukanHakKoordinator() {
        assertThrows(AutentikasiGagalException.class,()->handling.alokasikan(1,List.of(1),Map.of(),admin));
    }

    @Test
    void stokPeralatanAlokasiBerpetaKeStokTersediaAktual() throws Exception {
        assertEquals(2,handling.daftarPeralatan(coordinator).stream().filter(e->e.getId()==5).findFirst().orElseThrow().getStokTersedia());
    }

    @Test
    void transisiStatusTidakSahDitolak() {
        assertThrows(StatusTidakValidException.class,
            ()->incidents.ubahStatus(1,StatusKejadian.SELESAI,coordinator,"Tidak boleh loncat"));
    }

    @Test
    void updateStatusKoordinatorPerluHakAksesDanCatatan() {
        assertThrows(AutentikasiGagalException.class,
            ()->incidents.ubahStatus(3,StatusKejadian.SELESAI,admin,"Catatan uji"));
        assertThrows(DataTidakValidException.class,
            ()->incidents.ubahStatus(3,StatusKejadian.SELESAI,coordinator," "));
    }

    @Test
    void statusTerverifikasiPerluAlokasiPetugasAktif() {
        assertThrows(StatusTidakValidException.class,
            ()->incidents.ubahStatus(1,StatusKejadian.DALAM_PENANGANAN,coordinator,"Belum ada petugas"));
    }

    @Test
    void selesaiMengembalikanSumberDayaDanMemberiNotifikasi() throws Exception {
        int coordinatorUnread=notifications.jumlahBelumDibaca(coordinator);
        int leaderUnread=notifications.jumlahBelumDibaca(leader);
        incidents.ubahStatus(3,StatusKejadian.SELESAI,coordinator,"Penanganan selesai");
        assertEquals(StatusKejadian.SELESAI,incidents.cari(3).getStatus());
        assertNotNull(incidents.cari(3).getWaktuSelesai());
        assertEquals(StatusPetugas.TERSEDIA,repository.semuaPetugas().stream().filter(p->p.getId()==4).findFirst().orElseThrow().getStatus());
        assertEquals(3,repository.semuaPeralatan().stream().filter(e->e.getId()==2).findFirst().orElseThrow().getStokTersedia());
        assertEquals(8,repository.semuaPeralatan().stream().filter(e->e.getId()==4).findFirst().orElseThrow().getStokTersedia());
        assertEquals(coordinatorUnread+1,notifications.jumlahBelumDibaca(coordinator));
        assertEquals(leaderUnread+1,notifications.jumlahBelumDibaca(leader));
    }

    @Test
    void lokasiDapatDikaitkanDanDilepasTanpaMenghapusMaster() throws Exception {
        incidents.tautkanLokasi(2,List.of(1,2),coordinator);
        assertEquals(2,incidents.cari(2).getLokasiPengungsian().size());
        incidents.lepasLokasi(2,List.of(1),coordinator);
        assertEquals(List.of(2),incidents.cari(2).getLokasiPengungsian().stream().map(LokasiPengungsian::getIdLokasi).toList());
        assertEquals(3,repository.semuaLokasi().size());
    }

    @Test
    void tandaiNotifikasiDibacaSinkronDenganBadge() throws Exception {
        int before=notifications.jumlahBelumDibaca(coordinator);
        notifications.kirimKePeran(com.ders.model.Peran.KOORDINATOR,"Notifikasi uji Koordinator.");
        int unread=notifications.jumlahBelumDibaca(coordinator);
        assertEquals(before+1,unread);
        int id=notifications.daftar(coordinator).stream().filter(n->!n.isSudahDibaca()).findFirst().orElseThrow().getIdNotifikasi();
        notifications.tandaiDibaca(id,coordinator);
        assertEquals(unread-1,notifications.jumlahBelumDibaca(coordinator));
    }
}
