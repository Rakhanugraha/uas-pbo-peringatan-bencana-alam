package com.ders;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DataTidakValidException;
import com.ders.exception.DersException;
import com.ders.model.JenisBencana;
import com.ders.model.Pengguna;
import com.ders.model.PenggunaFactory;
import com.ders.model.Peran;
import com.ders.model.Petugas;
import com.ders.model.Peralatan;
import com.ders.model.Prioritas;
import com.ders.model.StatusPetugas;
import com.ders.repository.JdbcDersRepository;
import com.ders.service.AuthService;
import com.ders.service.KejadianService;
import com.ders.service.LaporanService;
import com.ders.service.MasterDataService;
import com.ders.service.NotifikasiService;
import com.ders.util.Database;
import com.ders.util.WaktuProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AdminFeatureTest {
    @TempDir Path tempDir;
    private JdbcDersRepository repository;
    private MasterDataService master;
    private NotifikasiService notifications;
    private AuthService auth;
    private WaktuProvider waktu;
    private Pengguna admin;
    private Pengguna operator;

    @BeforeEach
    void setUp() throws DersException {
        waktu=new WaktuProvider();
        Database database=new Database("jdbc:sqlite:"+tempDir.resolve("admin-test.db"),waktu);
        database.inisialisasi();
        repository=new JdbcDersRepository(database,waktu);
        master=new MasterDataService(repository);
        notifications=new NotifikasiService(repository);
        auth=new AuthService(repository);
        admin=auth.login("admin","password123");
        operator=auth.login("rina","password123");
    }

    @Test
    void nonAdminDitolakUntukOperasiDataMaster() {
        assertThrows(AutentikasiGagalException.class,
            ()->master.simpanJenis(new JenisBencana(0,"Jenis Uji"),operator));
        assertThrows(AutentikasiGagalException.class,()->master.semuaPengguna(operator));
    }

    @Test
    void hapusDataMasterTerpakaiDitolak() {
        assertThrows(DataTidakValidException.class,()->master.hapus("petugas",4,admin));
        assertThrows(DataTidakValidException.class,()->master.hapus("peralatan",2,admin));
        assertThrows(DataTidakValidException.class,()->master.hapus("jenis",1,admin));
    }

    @Test
    void stokPeralatanHarusValid() {
        Peralatan invalid=new Peralatan(0,"Peralatan Uji","Uji",5,2) {
            @Override public int getStokTersedia() { return 6; }
        };
        assertThrows(DataTidakValidException.class,()->master.simpanPeralatan(invalid,admin));
        assertThrows(IllegalArgumentException.class,()->new Peralatan(0,"Peralatan Uji","Uji",-1,0));
    }

    @Test
    void adminDapatMenonaktifkanPenggunaLain() throws DersException {
        Pengguna rina=repository.pengguna("rina");
        master.nonaktifkanPengguna(rina.getIdPengguna(),admin);
        assertFalse(repository.pengguna("rina").isAktif());
        assertThrows(AutentikasiGagalException.class,()->auth.login("rina","password123"));
    }

    @Test
    void adminTidakDapatMenghapusAksesAkunnyaSendiri() {
        assertThrows(DataTidakValidException.class,()->master.nonaktifkanPengguna(admin.getIdPengguna(),admin));
    }

    @Test
    void adminTidakDapatMenonaktifkanAkunSendiri() {
        Pengguna inactive=PenggunaFactory.buat(Peran.ADMIN,admin.getIdPengguna(),admin.getNama(),
            admin.getUsername(),admin.getPasswordHash(),false);
        assertThrows(DataTidakValidException.class,()->master.simpanPengguna(inactive,null,admin));
    }

    @Test
    void usernameDuplikatDitolak() {
        Pengguna duplicate=PenggunaFactory.buat(Peran.OPERATOR,0,"Nama Baru","rina","placeholder",true);
        assertThrows(DataTidakValidException.class,()->master.simpanPengguna(duplicate,"password-baru",admin));
    }

    @Test
    void passwordPenggunaDapatDireset() throws DersException {
        Pengguna rina=repository.pengguna("rina");
        master.simpanPengguna(rina,"password-baru",admin);
        assertEquals(Peran.OPERATOR,auth.login("rina","password-baru").getPeran());
        assertThrows(AutentikasiGagalException.class,()->auth.login("rina","password123"));
    }

    @Test
    void akunTertautPetugasHarusBerperanPetugas() {
        Petugas staff=new Petugas(0,"Petugas Uji","SAR","0812",StatusPetugas.TERSEDIA,operator.getIdPengguna());
        assertThrows(DataTidakValidException.class,()->master.simpanPetugas(staff,admin));
    }

    @Test
    void strategiPrioritasDisimpanDanDibacaDenganHakKhusus() throws DersException {
        master.ubahStrategi("BENCANA_BESAR",admin);
        assertEquals("BENCANA_BESAR",master.strategiAktif(admin));
        master.ubahStrategi("STANDAR",admin);
        assertEquals("STANDAR",master.strategiAktif(admin));
        assertThrows(AutentikasiGagalException.class,
            ()->master.ubahStrategi("BENCANA_BESAR",operator));
    }

    @Test
    void strategiAktifDipakaiSaatVerifikasiLaporanBerikutnya() throws DersException {
        master.ubahStrategi("BENCANA_BESAR",admin);
        LaporanService reports=new LaporanService(repository,waktu);
        KejadianService incidents=new KejadianService(repository,waktu);
        var report=reports.buatLaporan(1,"Pelapor Uji","0812","Jalan Uji",null,null,
            "Dampak bencana untuk uji konfigurasi.",4,waktu.sekarang().minusMinutes(1));
        int incidentId=reports.cari(report.getKodeLaporan()).get(0).getIdKejadian();
        incidents.verifikasi(incidentId,2,false,operator);
        assertEquals(24,incidents.cari(incidentId).getSkorPrioritas());
        assertEquals(Prioritas.TINGGI,incidents.cari(incidentId).getPrioritas());
    }

    @Test
    void tandaiSemuaHanyaMengubahNotifikasiAkunAdmin() throws Exception {
        int adminId=admin.getIdPengguna();
        int operatorId=operator.getIdPengguna();
        try(var connection=repository.getDatabase().koneksi(); var statement=connection.prepareStatement(
            "INSERT INTO notifikasi(id_pengguna,pesan,sudah_dibaca,waktu) VALUES(?,?,0,?)")) {
            for(int userId:new int[]{adminId,adminId,operatorId}) {
                statement.setInt(1,userId);
                statement.setString(2,"Notifikasi uji");
                statement.setString(3,Database.fmt(waktu.sekarang()));
                statement.executeUpdate();
            }
        }
        notifications.tandaiSemuaDibaca(admin);
        assertEquals(0,notifications.jumlahBelumDibaca(admin));
        assertEquals(1,notifications.jumlahBelumDibaca(operator));
    }
}
