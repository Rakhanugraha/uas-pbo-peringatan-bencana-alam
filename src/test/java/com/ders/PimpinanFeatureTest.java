package com.ders;

import com.ders.exception.AutentikasiGagalException;
import com.ders.model.Prioritas;
import com.ders.model.Pengguna;
import com.ders.model.StatusKejadian;
import com.ders.repository.JdbcDersRepository;
import com.ders.service.AuthService;
import com.ders.service.NotifikasiService;
import com.ders.service.RekapService;
import com.ders.util.Database;
import com.ders.util.WaktuProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PimpinanFeatureTest {
    @TempDir Path tempDir;
    private JdbcDersRepository repository;
    private NotifikasiService notifications;
    private RekapService reports;
    private Pengguna leader;
    private Pengguna operator;

    @BeforeEach
    void setUp() throws Exception {
        WaktuProvider clock=new WaktuProvider();
        Database database=new Database("jdbc:sqlite:"+tempDir.resolve("pimpinan-test.db"),clock);
        database.inisialisasi();
        repository=new JdbcDersRepository(database,clock);
        AuthService auth=new AuthService(repository);
        notifications=new NotifikasiService(repository);
        reports=new RekapService(repository);
        leader=auth.login("direktur","password123");
        operator=auth.login("rina","password123");
    }

    @Test
    void rekapRentangTanpaDataMenghasilkanSemuaHitunganNol() throws Exception {
        LocalDateTime from=LocalDateTime.of(2000,1,1,0,0);
        LocalDateTime until=LocalDateTime.of(2000,1,31,23,59);
        var result=reports.rekap(from,until,leader);
        for(StatusKejadian status:StatusKejadian.values()) assertEquals(0L,result.getPerStatus().getOrDefault(status,0L));
        for(Prioritas priority:Prioritas.values()) assertEquals(0L,result.getPerPrioritas().getOrDefault(priority,0L));
        assertTrue(result.getPerJenis().isEmpty());
    }

    @Test
    void rekapDitolakUntukPenggunaTanpaHakPimpinan() {
        assertThrows(AutentikasiGagalException.class,
            ()->reports.rekap(LocalDateTime.of(2000,1,1,0,0),LocalDateTime.of(2000,1,2,0,0),operator));
    }

    @Test
    void tandaiNotifikasiDibacaMenyinkronkanJumlahBadge() throws Exception {
        notifications.kirimKe(leader.getIdPengguna(),"Notifikasi uji Pimpinan.");
        int before=notifications.jumlahBelumDibaca(leader);
        var unread=notifications.daftar(leader).stream().filter(notification->!notification.isSudahDibaca()).findFirst().orElseThrow();
        notifications.tandaiDibaca(unread.getIdNotifikasi(),leader);
        assertEquals(before-1,notifications.jumlahBelumDibaca(leader));
    }
}
