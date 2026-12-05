package com.ders;

import com.ders.model.Pengguna;
import com.ders.repository.JdbcDersRepository;
import com.ders.service.AuthService;
import com.ders.service.NotifikasiService;
import com.ders.util.Database;
import com.ders.util.WaktuProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SharedComponentsFeatureTest {
    @TempDir Path tempDir;
    private JdbcDersRepository repository;
    private NotifikasiService notifications;
    private Pengguna operator;

    @BeforeEach
    void setUp() throws Exception {
        WaktuProvider clock=new WaktuProvider();
        Database database=new Database("jdbc:sqlite:"+tempDir.resolve("shared-components-test.db"),clock);
        database.inisialisasi();
        repository=new JdbcDersRepository(database,clock);
        operator=new AuthService(repository).login("rina","password123");
        notifications=new NotifikasiService(repository);
    }

    @Test
    void jumlahBadgeSamaDenganUnreadDatabaseSetelahTandaiDibaca() throws Exception {
        notifications.kirimKe(operator.getIdPengguna(),"Notifikasi fase bersama.");
        assertEquals(1,notifications.jumlahBelumDibaca(operator));
        int id=notifications.daftar(operator).stream().filter(item->!item.isSudahDibaca())
            .findFirst().orElseThrow().getIdNotifikasi();
        notifications.tandaiDibaca(id,operator);
        assertEquals(0,notifications.jumlahBelumDibaca(operator));
        assertEquals(0,notifications.daftar(operator).stream().filter(item->!item.isSudahDibaca()).count());
    }
}
