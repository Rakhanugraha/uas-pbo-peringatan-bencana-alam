package com.ders;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DataTidakValidException;
import com.ders.exception.KapasitasPenuhException;
import com.ders.exception.DersException;
import com.ders.model.Kejadian;
import com.ders.model.LokasiPengungsian;
import com.ders.model.Pengguna;
import com.ders.model.Peran;
import com.ders.service.AuthService;
import com.ders.service.KejadianService;
import com.ders.service.NotifikasiService;
import com.ders.service.PengungsianService;
import com.ders.repository.JdbcDersRepository;
import com.ders.util.Database;
import com.ders.util.WaktuProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PengelolaFeatureTest {
    @TempDir Path tempDir;
    private JdbcDersRepository repository;
    private PengungsianService shelters;
    private KejadianService incidents;
    private NotifikasiService notifications;
    private Pengguna manager;
    private Pengguna coordinator;
    private Pengguna operator;

    @BeforeEach
    void setUp() throws Exception {
        WaktuProvider clock=new WaktuProvider();
        Database database=new Database("jdbc:sqlite:"+tempDir.resolve("pengelola-test.db"),clock);
        database.inisialisasi();
        repository=new JdbcDersRepository(database,clock);
        AuthService auth=new AuthService(repository);
        shelters=new PengungsianService(repository);
        incidents=new KejadianService(repository,clock);
        notifications=new NotifikasiService(repository);
        manager=auth.login("siti","password123");
        coordinator=auth.login("budi","password123");
        operator=auth.login("rina","password123");
    }

    @Test
    void tambahDanUbahLokasiBerhasil() throws Exception {
        LokasiPengungsian added=new LokasiPengungsian(0,"Posko Uji","Jalan Uji",-6.2,106.8,120,20,"0812");
        shelters.simpan(added,manager);
        assertTrue(added.getIdLokasi()>0);
        assertEquals("Posko Uji",repository.semuaLokasi().stream().filter(l->l.getIdLokasi()==added.getIdLokasi()).findFirst().orElseThrow().getNama());
        LokasiPengungsian changed=new LokasiPengungsian(added.getIdLokasi(),"Posko Perubahan","Jalan Baru",-6.3,106.9,150,20,"0813");
        shelters.simpan(changed,manager);
        LokasiPengungsian saved=repository.semuaLokasi().stream().filter(l->l.getIdLokasi()==added.getIdLokasi()).findFirst().orElseThrow();
        assertEquals("Posko Perubahan",saved.getNama());
        assertEquals(150,saved.getKapasitas());
    }

    @Test
    void kapasitasBaruLebihKecilDariPenghuniDitolak() {
        LokasiPengungsian invalid=new LokasiPengungsian(1,"GOR","Alamat",null,null,300,120,null) {
            @Override public int getKapasitas() { return 100; }
        };
        assertThrows(DataTidakValidException.class,()->shelters.simpan(invalid,manager));
    }

    @Test
    void jumlahNegatifDitolak() {
        assertThrows(DataTidakValidException.class,()->shelters.updateJumlahPengungsi(2,-1,manager));
    }

    @Test
    void jumlahMelebihiKapasitasDitolak() {
        assertThrows(KapasitasPenuhException.class,()->shelters.updateJumlahPengungsi(2,101,manager));
    }

    @Test
    void updateJumlahValidMengubahSisaKapasitas() throws Exception {
        shelters.updateJumlahPengungsi(2,40,manager);
        LokasiPengungsian location=repository.semuaLokasi().stream().filter(l->l.getIdLokasi()==2).findFirst().orElseThrow();
        assertEquals(40,location.getJumlahPengungsi());
        assertEquals(60,location.sisaKapasitas());
    }

    @Test
    void hapusLokasiDenganPenghuniDitolak() {
        assertThrows(DataTidakValidException.class,()->shelters.hapus(3,manager));
    }

    @Test
    void hapusLokasiKosongBerhasilDanHanyaMelepasRelasi() throws Exception {
        LokasiPengungsian location=new LokasiPengungsian(0,"Posko Hapus","Jalan Uji",null,null,80,0,null);
        shelters.simpan(location,manager);
        incidents.tautkanLokasi(2,List.of(location.getIdLokasi()),manager);
        shelters.hapus(location.getIdLokasi(),manager);
        assertTrue(repository.semuaLokasi().stream().noneMatch(l->l.getIdLokasi()==location.getIdLokasi()));
        assertTrue(incidents.cari(2).getLokasiPengungsian().stream().noneMatch(l->l.getIdLokasi()==location.getIdLokasi()));
    }

    @Test
    void nonPengelolaDitolakUntukOperasiLokasi() {
        LokasiPengungsian location=new LokasiPengungsian(0,"Posko Baru","Jalan Uji",null,null,100,0,null);
        assertThrows(AutentikasiGagalException.class,()->shelters.simpan(location,operator));
        assertThrows(AutentikasiGagalException.class,()->shelters.updateJumlahPengungsi(2,10,coordinator));
    }

    @Test
    void lokasiDapatDikaitkanTidakDuplikatDanDilepas() throws Exception {
        incidents.tautkanLokasi(2,List.of(1),manager);
        incidents.tautkanLokasi(2,List.of(1),manager);
        assertEquals(1,incidents.cari(2).getLokasiPengungsian().stream().filter(l->l.getIdLokasi()==1).count());
        incidents.lepasLokasi(2,List.of(1),manager);
        assertEquals(0,incidents.cari(2).getLokasiPengungsian().stream().filter(l->l.getIdLokasi()==1).count());
        assertEquals(3,repository.semuaLokasi().size());
    }

    @Test
    void tandaBacaMengurangiJumlahBelumDibaca() throws Exception {
        notifications.kirimKe(manager.getIdPengguna(),"Notifikasi uji Pengelola.");
        int before=notifications.jumlahBelumDibaca(manager);
        int id=notifications.daftar(manager).stream().filter(n->!n.isSudahDibaca()).findFirst().orElseThrow().getIdNotifikasi();
        notifications.tandaiDibaca(id,manager);
        assertEquals(before-1,notifications.jumlahBelumDibaca(manager));
    }
}
