package com.ders;

import com.ders.exception.*;
import com.ders.model.*;
import com.ders.repository.JdbcDersRepository;
import com.ders.service.*;
import com.ders.strategy.PrioritasStandar;
import com.ders.strategy.PrioritasBencanaBesar;
import com.ders.util.Database;
import com.ders.util.PasswordHasher;
import com.ders.util.WaktuProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Pengujian aturan utama DERS menggunakan SQLite sementara. */
class DersServiceTest {
    @TempDir Path tempDir;
    private WaktuProvider waktu;
    private JdbcDersRepository repository;
    private AuthService auth;
    private LaporanService laporan;
    private KejadianService kejadian;
    private PenangananService penanganan;
    private PengungsianService pengungsian;
    private MasterDataService master;
    private NotifikasiService notifikasi;
    private Pengguna operator;
    private Pengguna koordinator;
    private Pengguna manager;

    @BeforeEach void setUp() throws DersException {
        waktu=new WaktuProvider();
        Database database=new Database("jdbc:sqlite:"+tempDir.resolve("ders-test.db"),waktu);
        database.inisialisasi();
        repository=new JdbcDersRepository(database,waktu);
        auth=new AuthService(repository);
        laporan=new LaporanService(repository,waktu);
        kejadian=new KejadianService(repository,waktu);
        penanganan=new PenangananService(repository);
        pengungsian=new PengungsianService(repository);
        master=new MasterDataService(repository);
        notifikasi=new NotifikasiService(repository);
        operator=auth.login("rina","password123");
        koordinator=auth.login("budi","password123");
        manager=auth.login("siti","password123");
    }

    @Test void hitungPrioritasSkor25HarusTinggi() {
        PrioritasStandar strategy=new PrioritasStandar();
        assertEquals(25,strategy.hitungSkor(4,4,true));
        assertEquals(Prioritas.TINGGI,strategy.hitung(4,4,true));
    }
    @Test void hitungPrioritasSkorMinimal30HarusKritis() {
        PrioritasStandar strategy=new PrioritasStandar();
        assertEquals(Prioritas.KRITIS,strategy.hitung(8,5,true));
        assertEquals(Prioritas.KRITIS,strategy.hitung(8,5,false));
        assertEquals(Prioritas.TINGGI,strategy.hitung(7,4,false));
        assertEquals(Prioritas.SEDANG,strategy.hitung(2,2,true));
        assertEquals(Prioritas.RENDAH,strategy.hitung(1,2,false));
    }
    @Test void buatLaporanTanpaFieldWajibMelemparDataTidakValid() {
        assertThrows(DataTidakValidException.class,()->laporan.buatLaporan(1,"Warga","0812", "Alamat",null,null,
            "  ",0,waktu.sekarang().minusMinutes(1)));
        assertEquals(4,assertDoesNotThrow(()->repository.semuaKejadian()).size());
    }
    @Test void buatLaporanValidMenyimpanKejadianRiwayatDanNotifikasi() throws DersException {
        LaporanKejadian saved=laporan.buatLaporan(1,"Warga","0812","Jalan Mawar",null,null,
            "Banjir mulai memasuki rumah.",2,waktu.sekarang().minusMinutes(5));
        Kejadian event=laporan.cari(saved.getKodeLaporan()).get(0);
        assertEquals("DRS-0005",saved.getKodeLaporan());
        assertEquals(StatusKejadian.DILAPORKAN,event.getStatus());
        assertEquals(1,event.getRiwayat().size());
        assertNull(event.getRiwayat().get(0).getIdPengguna());
        assertEquals(1,repository.jumlahBelumDibaca(operator.getIdPengguna()));
    }
    @Test void kodeLaporanMengikutiNomorTerbesarYangTersimpan() throws Exception {
        try(var connection=repository.getDatabase().koneksi(); var statement=connection.createStatement()) {
            statement.executeUpdate("UPDATE laporan_kejadian SET kode_laporan='DRS-0099' WHERE id_laporan=4");
        }
        LaporanKejadian saved=laporan.buatLaporan(1,"Warga","0812","Jalan Melati",null,null,
            "Banjir lokal.",0,waktu.sekarang().minusMinutes(1));
        assertEquals("DRS-0100",saved.getKodeLaporan());
    }
    @Test void verifikasiMengubahStatusDanMencatatRiwayat() throws DersException {
        Kejadian before=kejadian.cari(2);
        int history=before.getRiwayat().size();
        kejadian.verifikasi(2,3,false,operator);
        Kejadian after=kejadian.cari(2);
        assertEquals(StatusKejadian.TERVERIFIKASI,after.getStatus());
        assertNotNull(after.getPrioritas());
        assertEquals(history+1,after.getRiwayat().size());
        RiwayatStatus last=after.getRiwayat().get(after.getRiwayat().size()-1);
        assertEquals(StatusKejadian.DILAPORKAN,last.getStatusLama());
        assertEquals(StatusKejadian.TERVERIFIKASI,last.getStatusBaru());
    }
    @Test void penolakanMengubahStatusMenjadiDitolak() throws DersException {
        kejadian.tolak(2,"Laporan duplikat",operator);
        Kejadian rejected=kejadian.cari(2);
        assertEquals(StatusKejadian.DITOLAK,rejected.getStatus());
        assertEquals("Laporan duplikat",rejected.getAlasanTolak());
        assertEquals(StatusKejadian.DITOLAK,rejected.getRiwayat().get(rejected.getRiwayat().size()-1).getStatusBaru());
    }
    @Test void alokasiPetugasYangSudahBertugasMelemparException() {
        assertThrows(SumberDayaTidakTersediaException.class,
            ()->penanganan.alokasikan(1,List.of(4),Map.of(),koordinator));
    }
    @Test void alokasiStokMelebihiKetersediaanMelakukanRollback() throws DersException {
        assertThrows(SumberDayaTidakTersediaException.class,
            ()->penanganan.alokasikan(1,List.of(1),Map.of(5,99),koordinator));
        assertEquals(StatusPetugas.TERSEDIA,repository.semuaPetugas().stream().filter(p->p.getId()==1).findFirst().orElseThrow().getStatus());
        assertEquals(0,kejadian.cari(1).getAlokasiPetugas().size());
        assertEquals(2,repository.semuaPeralatan().stream().filter(p->p.getId()==5).findFirst().orElseThrow().getStokTersedia());
        assertEquals(StatusKejadian.TERVERIFIKASI,kejadian.cari(1).getStatus());
    }
    @Test void alokasiTersediaMengubahStatusDanMengurangiStok() throws DersException {
        penanganan.alokasikan(1,List.of(1),Map.of(1,2),koordinator);
        assertEquals(StatusKejadian.DALAM_PENANGANAN,kejadian.cari(1).getStatus());
        assertEquals(StatusPetugas.BERTUGAS,repository.semuaPetugas().stream().filter(p->p.getId()==1).findFirst().orElseThrow().getStatus());
        assertEquals(3,repository.semuaPeralatan().stream().filter(p->p.getId()==1).findFirst().orElseThrow().getStokTersedia());
    }
    @Test void daftarAlokasiHanyaStatusSahDanUrutPrioritas() throws DersException {
        assertEquals(List.of(3,1),penanganan.daftarAlokasi(koordinator).stream().map(Kejadian::getIdKejadian).toList());
        assertTrue(penanganan.petugasTersedia(koordinator).stream().noneMatch(p->p.getId()==4));
    }
    @Test void jumlahPengungsiMelebihiKapasitasMelemparException() {
        assertThrows(KapasitasPenuhException.class,()->pengungsian.updateJumlahPengungsi(2,101,manager));
    }
    @Test void perubahanStatusMundurMelemparException() {
        assertThrows(StatusTidakValidException.class,
            ()->kejadian.ubahStatus(3,StatusKejadian.DALAM_PENANGANAN,koordinator,"Tidak boleh mundur"));
    }
    @Test void statusSelesaiMengembalikanPetugasDanStokPeralatan() throws DersException {
        int priorHistory=kejadian.cari(3).getRiwayat().size();
        kejadian.ubahStatus(3,StatusKejadian.SELESAI,koordinator,"Penanganan selesai");
        assertEquals(StatusPetugas.TERSEDIA,repository.semuaPetugas().stream().filter(p->p.getId()==4).findFirst().orElseThrow().getStatus());
        assertEquals(3,repository.semuaPeralatan().stream().filter(p->p.getId()==2).findFirst().orElseThrow().getStokTersedia());
        assertEquals(8,repository.semuaPeralatan().stream().filter(p->p.getId()==4).findFirst().orElseThrow().getStokTersedia());
        Kejadian done=kejadian.cari(3);
        assertEquals(StatusKejadian.SELESAI,done.getStatus());
        assertNotNull(done.getWaktuSelesai());
        assertEquals(priorHistory+1,done.getRiwayat().size());
    }
    @Test void loginDenganPasswordSalahMelemparException() {
        assertThrows(AutentikasiGagalException.class,()->auth.login("rina","salah"));
    }
    @Test void passwordSeedMenggunakanHashBcrypt() {
        assertNotEquals("password123",operator.getPasswordHash());
        assertTrue(operator.getPasswordHash().startsWith("$2a$"));
        assertTrue(PasswordHasher.verifikasi("password123",operator.getPasswordHash()));
    }
    @Test void loginHashLegacyBerhasilDanDiupgradeKeBcrypt() throws Exception {
        String oldHash=legacyHash("password123");
        try(var connection=repository.getDatabase().koneksi(); var statement=connection.prepareStatement(
            "UPDATE pengguna SET password_hash=? WHERE username='rina'")) {
            statement.setString(1,oldHash);
            statement.executeUpdate();
        }
        Pengguna migrated=auth.login("rina","password123");
        assertTrue(PasswordHasher.isBcryptHash(migrated.getPasswordHash()));
        assertTrue(PasswordHasher.verifikasi("password123",repository.pengguna("rina").getPasswordHash()));
    }
    @Test void penggunaNonaktifTidakDapatLogin() throws DersException {
        Pengguna admin=auth.login("admin","password123");
        Pengguna inactive=PenggunaFactory.buat(Peran.OPERATOR,operator.getIdPengguna(),operator.getNama(),
            operator.getUsername(),operator.getPasswordHash(),false);
        master.simpanPengguna(inactive,null,admin);
        assertThrows(AutentikasiGagalException.class,()->auth.login("rina","password123"));
    }
    @Test void petugasTidakDapatMengubahKejadianYangBukanTugasnya() throws DersException {
        Pengguna staff=auth.login("agus","password123");
        assertThrows(AutentikasiGagalException.class,
            ()->kejadian.ubahStatus(1,StatusKejadian.DALAM_PENANGANAN,staff,"Bukan tugas saya"));
    }
    @Test void strategiBencanaBesarDariKonfigurasiDipakaiSaatVerifikasi() throws DersException {
        Pengguna admin=auth.login("admin","password123");
        master.ubahStrategi("BENCANA_BESAR",admin);
        LaporanKejadian report=laporan.buatLaporan(1,"Warga","0812","Jalan Melati",null,null,
            "Banjir berdampak pada warga.",4,waktu.sekarang().minusMinutes(2));
        int eventId=laporan.cari(report.getKodeLaporan()).get(0).getIdKejadian();
        kejadian.verifikasi(eventId,2,false,operator);
        Kejadian verified=kejadian.cari(eventId);
        assertEquals(24,verified.getSkorPrioritas());
        assertEquals(Prioritas.TINGGI,verified.getPrioritas());
    }
    @Test void hapusLokasiYangMasihBerpengungsiDitolak() {
        assertThrows(DataTidakValidException.class,()->pengungsian.hapus(3,manager));
    }
    @Test void hapusLokasiKosongMenghapusTautanSecaraAtomik() throws DersException {
        kejadian.tautkanLokasi(2,2,koordinator);
        pengungsian.hapus(2,manager);
        assertTrue(kejadian.cari(2).getLokasiPengungsian().isEmpty());
        assertTrue(repository.semuaLokasi().stream().noneMatch(location->location.getIdLokasi()==2));
    }
    @Test void hapusJenisBencanaYangSudahDipakaiDitolak() throws DersException {
        Pengguna admin=auth.login("admin","password123");
        assertThrows(DataTidakValidException.class,()->master.hapus("jenis",1,admin));
        assertThrows(DataTidakValidException.class,()->master.hapus("petugas",4,admin));
        assertThrows(DataTidakValidException.class,()->master.hapus("peralatan",2,admin));
    }
    @Test void dataMasterTidakDapatDibacaOperatorLewatService() {
        assertThrows(AutentikasiGagalException.class,()->master.semuaPengguna(operator));
    }
    @Test void penggunaPetugasNonaktifTidakMenerimaNotifikasiPenugasan() throws DersException {
        Pengguna admin=auth.login("admin","password123");
        Pengguna staff=auth.login("agus","password123");
        Pengguna inactive=PenggunaFactory.buat(Peran.PETUGAS,staff.getIdPengguna(),staff.getNama(),
            staff.getUsername(),staff.getPasswordHash(),false);
        master.simpanPengguna(inactive,null,admin);
        penanganan.alokasikan(1,List.of(1),Map.of(),koordinator);
        assertTrue(repository.notifikasi(staff.getIdPengguna()).isEmpty());
    }
    @Test void notifikasiHanyaDapatDiaksesPenggunaAktif() {
        assertThrows(AutentikasiGagalException.class,()->notifikasi.daftar(null));
        assertThrows(AutentikasiGagalException.class,()->notifikasi.jumlahBelumDibaca(null));
    }
    @Test void tandaiNotifikasiDibacaMengurangiJumlahBelumDibaca() throws DersException {
        laporan.buatLaporan(1,"Warga","0812","Jalan Melati",null,null,"Laporan uji notifikasi.",0,
            waktu.sekarang().minusMinutes(1));
        int before=notifikasi.jumlahBelumDibaca(operator);
        int id=notifikasi.daftar(operator).get(0).getIdNotifikasi();
        notifikasi.tandaiDibaca(id,operator);
        assertEquals(before-1,notifikasi.jumlahBelumDibaca(operator));
    }
    @Test void setiapSubclassPenggunaMemilikiMenuUnik() {
        List<Pengguna> users=new ArrayList<>();
        for(Peran role:Peran.values()) users.add(PenggunaFactory.buat(role,1,"Nama","user","hash",true));
        assertEquals(6,users.stream().map(Pengguna::getDaftarMenu).distinct().count());
        assertEquals(6,users.stream().map(Pengguna::getHakAkses).distinct().count());
        assertTrue(users.get(0) instanceof Admin);
        assertTrue(users.get(1) instanceof Operator);
        assertTrue(users.get(2) instanceof KoordinatorLapangan);
        assertTrue(users.get(3) instanceof PetugasLapangan);
        assertTrue(users.get(4) instanceof PengelolaPengungsian);
        assertTrue(users.get(5) instanceof Pimpinan);
    }
    @Test void priorityQueueMengurutkanPrioritasDanWaktuLapor() {
        PriorityQueue<Kejadian> queue=new PriorityQueue<>(new KejadianComparator());
        queue.add(event(1,Prioritas.TINGGI,LocalDateTime.of(2026,1,1,1,0)));
        queue.add(event(2,Prioritas.KRITIS,LocalDateTime.of(2026,1,1,3,0)));
        queue.add(event(3,Prioritas.KRITIS,LocalDateTime.of(2026,1,1,2,0)));
        queue.add(event(4,Prioritas.RENDAH,LocalDateTime.of(2026,1,1,0,0)));
        queue.add(event(5,null,LocalDateTime.of(2025,1,1,0,0)));
        assertEquals(List.of(3,2,1,4,5),List.of(queue.poll().getIdKejadian(),queue.poll().getIdKejadian(),
            queue.poll().getIdKejadian(),queue.poll().getIdKejadian(),queue.poll().getIdKejadian()));
    }
    @Test void cekTerlambatHanyaBenarSetelah30MenitUntukKritisTerverifikasi() {
        Kejadian event=event(7,Prioritas.KRITIS,LocalDateTime.of(2026,1,1,0,0));
        event.setWaktuVerifikasi(LocalDateTime.of(2026,1,1,0,0));
        assertFalse(event.cekTerlambat(LocalDateTime.of(2026,1,1,0,30)));
        assertTrue(event.cekTerlambat(LocalDateTime.of(2026,1,1,0,31)));
        event.setStatus(StatusKejadian.DALAM_PENANGANAN);
        assertFalse(event.cekTerlambat(LocalDateTime.of(2026,1,1,1,0)));
        event.setStatus(StatusKejadian.TERVERIFIKASI);
        event.setPrioritas(Prioritas.TINGGI);
        assertFalse(event.cekTerlambat(LocalDateTime.of(2026,1,1,1,0)));
    }
    @Test void strategiBencanaBesarMemberiBobotKorbanLebihTinggi() {
        assertTrue(new PrioritasBencanaBesar().hitungSkor(4,3,false)>new PrioritasStandar().hitungSkor(4,3,false));
    }
    @Test void simulasiMembuatLaporanDanPrioritasBeragamUntukKoordinator() throws DersException {
        SimulasiService simulation=new SimulasiService(laporan,kejadian,waktu,new Random(42));
        List<LaporanKejadian> created=simulation.buatContoh(5,koordinator);
        assertEquals(5,created.size());
        assertEquals(9,kejadian.semua().size());
        assertTrue(created.stream().map(LaporanKejadian::getKodeLaporan)
            .map(code->assertDoesNotThrow(()->laporan.cari(code).get(0)))
            .map(Kejadian::getPrioritas).filter(Objects::nonNull).distinct().count()>=2);
    }
    private Kejadian event(int id,Prioritas priority,LocalDateTime at) {
        JenisBencana type=new JenisBencana(1,"Banjir");
        LaporanKejadian report=new LaporanKejadian(type,"Pelapor",null,"Alamat",null,null,"Deskripsi",0,at,at);
        report.setKodeLaporan("DRS-"+id);
        Kejadian event=new Kejadian(id,report,StatusKejadian.TERVERIFIKASI); event.setPrioritas(priority); return event;
    }
    private String legacyHash(String password) throws Exception {
        byte[] salt="test-salt".getBytes(StandardCharsets.UTF_8);
        MessageDigest digest=MessageDigest.getInstance("SHA-256");
        digest.update(salt);
        return Base64.getEncoder().encodeToString(salt)+":"
            +Base64.getEncoder().encodeToString(digest.digest(password.getBytes(StandardCharsets.UTF_8)));
    }
}
