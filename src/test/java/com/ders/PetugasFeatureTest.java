package com.ders;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DataTidakValidException;
import com.ders.exception.DersException;
import com.ders.exception.StatusTidakValidException;
import com.ders.model.Kejadian;
import com.ders.model.Pengguna;
import com.ders.model.PenggunaFactory;
import com.ders.model.Peran;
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

class PetugasFeatureTest {
    @TempDir Path tempDir;
    private WaktuProvider clock;
    private JdbcDersRepository repository;
    private AuthService auth;
    private PenangananService handling;
    private KejadianService incidents;
    private NotifikasiService notifications;
    private Pengguna staff;
    private Pengguna coordinator;
    private Pengguna leader;

    @BeforeEach
    void setUp() throws Exception {
        clock=new WaktuProvider();
        Database database=new Database("jdbc:sqlite:"+tempDir.resolve("petugas-test.db"),clock);
        database.inisialisasi();
        repository=new JdbcDersRepository(database,clock);
        auth=new AuthService(repository);
        handling=new PenangananService(repository);
        incidents=new KejadianService(repository,clock);
        notifications=new NotifikasiService(repository);
        staff=auth.login("agus","password123");
        coordinator=auth.login("budi","password123");
        leader=auth.login("direktur","password123");
    }

    @Test
    void daftarTugasHanyaMenampilkanAlokasiAkunPetugas() throws Exception {
        handling.alokasikan(1,List.of(1),Map.of(),coordinator);
        List<Kejadian> tasks=incidents.tugasSaya(staff);
        assertEquals(List.of(1),tasks.stream().map(Kejadian::getIdKejadian).toList());
        assertTrue(tasks.stream().noneMatch(task->task.getIdKejadian()==3));
    }

    @Test
    void petugasTanpaTautanMendapatDaftarKosongTanpaError() throws Exception {
        Pengguna unlinked=PenggunaFactory.buat(Peran.PETUGAS,99,"Petugas Uji","petugas-uji","hash",true);
        assertFalse(incidents.petugasTertaut(unlinked));
        assertTrue(incidents.tugasSaya(unlinked).isEmpty());
    }

    @Test
    void statusKejadianOrangLainDitolak() {
        assertThrows(AutentikasiGagalException.class,
            ()->incidents.ubahStatus(3,StatusKejadian.SELESAI,staff,"Bukan tugas saya"));
    }

    @Test
    void transisiMundurDitolak() throws Exception {
        handling.alokasikan(1,List.of(1),Map.of(),coordinator);
        assertThrows(StatusTidakValidException.class,
            ()->incidents.ubahStatus(1,StatusKejadian.TERVERIFIKASI,staff,"Status salah"));
    }

    @Test
    void catatanKosongDitolak() throws Exception {
        handling.alokasikan(1,List.of(1),Map.of(),coordinator);
        assertThrows(DataTidakValidException.class,
            ()->incidents.ubahStatus(1,StatusKejadian.SELESAI,staff," "));
    }

    @Test
    void selesaiMelepasAlokasiMencatatRiwayatDanMengirimNotifikasi() throws Exception {
        int coordinatorUnread=notifications.jumlahBelumDibaca(coordinator);
        int leaderUnread=notifications.jumlahBelumDibaca(leader);
        handling.alokasikan(1,List.of(1),Map.of(2,1),coordinator);
        int staffUnread=notifications.jumlahBelumDibaca(staff);
        assertEquals(1,staffUnread);
        assertEquals(1,repository.semuaPeralatan().stream().filter(item->item.getId()==2).findFirst().orElseThrow().getStokTersedia());
        incidents.ubahStatus(1,StatusKejadian.SELESAI,staff,"Evakuasi dan penanganan selesai");
        Kejadian done=incidents.cari(1);
        assertEquals(StatusKejadian.SELESAI,done.getStatus());
        assertNotNull(done.getWaktuSelesai());
        assertEquals(StatusPetugas.TERSEDIA,repository.semuaPetugas().stream().filter(item->item.getId()==1).findFirst().orElseThrow().getStatus());
        assertEquals(2,repository.semuaPeralatan().stream().filter(item->item.getId()==2).findFirst().orElseThrow().getStokTersedia());
        var last=done.getRiwayat().get(done.getRiwayat().size()-1);
        assertEquals(staff.getIdPengguna(),last.getIdPengguna());
        assertEquals(StatusKejadian.DALAM_PENANGANAN,last.getStatusLama());
        assertEquals(StatusKejadian.SELESAI,last.getStatusBaru());
        assertEquals(coordinatorUnread+1,notifications.jumlahBelumDibaca(coordinator));
        assertEquals(leaderUnread+1,notifications.jumlahBelumDibaca(leader));
    }

    @Test
    void kegagalanPengembalianStokRollbackSeluruhPenyelesaian() throws Exception {
        handling.alokasikan(1,List.of(1),Map.of(2,1),coordinator);
        int historyCount=incidents.cari(1).getRiwayat().size();
        try(var connection=repository.getDatabase().koneksi(); var statement=connection.createStatement()) {
            statement.execute("CREATE TRIGGER fail_equipment_return BEFORE UPDATE OF stok_tersedia ON peralatan "
                +"WHEN NEW.stok_tersedia>OLD.stok_tersedia BEGIN SELECT RAISE(ABORT,'test failure'); END");
        }
        assertThrows(DersException.class,()->incidents.ubahStatus(1,StatusKejadian.SELESAI,staff,"Catatan rollback"));
        assertEquals(StatusKejadian.DALAM_PENANGANAN,incidents.cari(1).getStatus());
        assertEquals(historyCount,incidents.cari(1).getRiwayat().size());
        assertEquals(StatusPetugas.BERTUGAS,repository.semuaPetugas().stream().filter(item->item.getId()==1).findFirst().orElseThrow().getStatus());
        assertEquals(1,repository.semuaPeralatan().stream().filter(item->item.getId()==2).findFirst().orElseThrow().getStokTersedia());
        assertNull(incidents.cari(1).getAlokasiPetugas().get(0).getWaktuSelesai());
    }

    @Test
    void bacaNotifikasiMengurangiJumlahBelumDibaca() throws Exception {
        handling.alokasikan(1,List.of(1),Map.of(),coordinator);
        int before=notifications.jumlahBelumDibaca(staff);
        int id=notifications.daftar(staff).stream().filter(message->!message.isSudahDibaca())
            .findFirst().orElseThrow().getIdNotifikasi();
        notifications.tandaiDibaca(id,staff);
        assertEquals(before-1,notifications.jumlahBelumDibaca(staff));
    }
}
