package com.ders;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DataTidakValidException;
import com.ders.exception.DersException;
import com.ders.model.Pengguna;
import com.ders.model.PenggunaFactory;
import com.ders.model.Peran;
import com.ders.repository.JdbcDersRepository;
import com.ders.service.AuthService;
import com.ders.service.MasterDataService;
import com.ders.service.ProfilService;
import com.ders.util.Database;
import com.ders.util.PasswordHasher;
import com.ders.util.WaktuProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ProfilFeatureTest {
    @TempDir Path tempDir;
    private JdbcDersRepository repository;
    private AuthService auth;
    private ProfilService profil;
    private MasterDataService master;
    private Pengguna admin;
    private Pengguna operator;

    @BeforeEach
    void setUp() throws DersException {
        WaktuProvider waktu=new WaktuProvider();
        Database database=new Database("jdbc:sqlite:"+tempDir.resolve("profile-test.db"),waktu);
        database.inisialisasi();
        repository=new JdbcDersRepository(database,waktu);
        auth=new AuthService(repository);
        profil=auth.profil();
        master=new MasterDataService(repository);
        admin=auth.login("admin","password123");
        operator=auth.login("rina","password123");
    }

    @Test
    void profilPenggunaMemperbaruiSessionDanMenolakJabatanNonAdmin() throws DersException {
        profil.simpanProfil(operator,"Rina Operator Baru","rina-baru","",
            "rina@example.org","+62812345678","Unit Operasi");

        assertEquals("Rina Operator Baru",operator.getNama());
        assertEquals("rina-baru",operator.getUsername());
        assertEquals("Unit Operasi",repository.pengguna(operator.getIdPengguna()).getUnitInstansi());
        assertThrows(AutentikasiGagalException.class,()->profil.simpanProfil(operator,
            "Rina Operator Baru","rina-baru","Kepala Unit","rina@example.org","+62812345678","Unit Operasi"));
    }

    @Test
    void usernameDanKontakDivalidasiDiService() {
        assertThrows(DataTidakValidException.class,()->profil.simpanProfil(operator,
            operator.getNama(),"abc","", "", "", ""));
        assertThrows(DataTidakValidException.class,()->profil.simpanProfil(operator,
            operator.getNama(),"rina baru","", "", "", ""));
        assertThrows(DataTidakValidException.class,()->profil.simpanProfil(operator,
            operator.getNama(),"rina-baru","", "alamat-salah", "", ""));
        assertThrows(DataTidakValidException.class,()->profil.simpanProfil(operator,
            operator.getNama(),"rina-baru","", "", "123", ""));
        assertThrows(DataTidakValidException.class,()->profil.simpanProfil(operator,
            operator.getNama(),"admin","", "", "", ""));
    }

    @Test
    void adminDapatMengubahJabatanDanTidakDapatMenurunkanAdminTerakhir() throws DersException {
        profil.simpanProfil(admin,admin.getNama(),"admin", "Administrator Sistem",
            admin.getEmail(),admin.getNoTelepon(),admin.getUnitInstansi());
        assertEquals("Administrator Sistem",repository.pengguna(admin.getIdPengguna()).getJabatan());

        Pengguna demoted=PenggunaFactory.buat(Peran.OPERATOR,admin.getIdPengguna(),admin.getNama(),
            admin.getUsername(),admin.getPasswordHash(),true);
        assertThrows(DataTidakValidException.class,()->master.simpanPengguna(demoted,null,admin));
    }

    @Test
    void gantiPasswordMemverifikasiPasswordLamaDanKonfirmasi() throws DersException {
        assertThrows(DataTidakValidException.class,()->profil.gantiPassword(operator,
            "salah","password-baru","password-baru"));
        assertThrows(DataTidakValidException.class,()->profil.gantiPassword(operator,
            "password123","password-baru","tidak-sama"));
        assertThrows(DataTidakValidException.class,()->profil.gantiPassword(operator,
            "password123","password123","password123"));

        profil.gantiPassword(operator,"password123","password-baru-aman","password-baru-aman");

        assertTrue(PasswordHasher.isBcryptHash(repository.pengguna(operator.getIdPengguna()).getPasswordHash()));
        assertThrows(AutentikasiGagalException.class,()->auth.login("rina","password123"));
        assertEquals(Peran.OPERATOR,auth.login("rina","password-baru-aman").getPeran());
    }

    @Test
    void loginMencatatWaktuTerakhir() throws DersException {
        Pengguna signedIn=auth.login("rina","password123");
        assertNotNull(signedIn.getLoginTerakhir());
        assertEquals(signedIn.getLoginTerakhir(),repository.pengguna(signedIn.getIdPengguna()).getLoginTerakhir());
    }

    @Test
    void profilPasswordDanLoginDicatatDiAktivitas() throws DersException {
        profil.simpanProfil(operator,"Rina Operator","rina-baru","",
            "rina@example.org","","Unit Operasi");
        profil.gantiPassword(operator,"password123","password-baru-aman","password-baru-aman");

        var actions=profil.aktivitasTerakhir(operator).stream().map(activity->activity.aksi()).toList();
        assertTrue(actions.contains("LOGIN"));
        assertTrue(actions.contains("PROFILE_UPDATED"));
        assertTrue(actions.contains("PASSWORD_CHANGED"));
    }

    @Test
    void perubahanJabatanPeranDanResetPasswordDicatatTanpaMenyimpanPassword() throws DersException {
        Pengguna newUser=PenggunaFactory.buat(Peran.OPERATOR,0,"Petugas Baru","petugas-baru","placeholder",true);
        newUser.setJabatan("Operator");
        master.simpanPengguna(newUser,"password-awal",admin);
        Pengguna stored=repository.pengguna("petugas-baru");
        Pengguna changed=PenggunaFactory.buat(Peran.KOORDINATOR,stored.getIdPengguna(),
            stored.getNama(),stored.getUsername(),stored.getPasswordHash(),true);
        changed.setJabatan("Koordinator");
        master.simpanPengguna(changed,"password-reset",admin);

        var activities=profil.aktivitasTerakhir(admin);
        assertTrue(activities.stream().anyMatch(activity->activity.aksi().equals("USER_CREATED")));
        assertTrue(activities.stream().anyMatch(activity->activity.aksi().equals("USER_UPDATED")
            && activity.detail().contains("Peran")));
        assertTrue(activities.stream().anyMatch(activity->activity.aksi().equals("PASSWORD_RESET_BY_ADMIN")));
        assertTrue(activities.stream().noneMatch(activity->activity.detail().contains("password-reset")));
    }

    @Test
    void migrasiKolomProfilAmanUntukDatabaseLama() throws Exception {
        Path legacyPath=tempDir.resolve("legacy.db");
        String legacyUrl="jdbc:sqlite:"+legacyPath;
        try(Connection connection=DriverManager.getConnection(legacyUrl);
            var statement=connection.createStatement()) {
            statement.execute("CREATE TABLE pengguna(id_pengguna INTEGER PRIMARY KEY AUTOINCREMENT,nama TEXT NOT NULL,username TEXT NOT NULL UNIQUE,password_hash TEXT NOT NULL,peran TEXT NOT NULL,aktif INTEGER NOT NULL DEFAULT 1,dibuat_pada TEXT NOT NULL)");
            try(var insert=connection.prepareStatement(
                "INSERT INTO pengguna(nama,username,password_hash,peran,aktif,dibuat_pada) VALUES(?,?,?,'ADMIN',1,?)")) {
                insert.setString(1,"Admin Lama");
                insert.setString(2,"admin-lama");
                insert.setString(3,PasswordHasher.hash("password123"));
                insert.setString(4,"2024-01-02 03:04:05");
                insert.executeUpdate();
            }
        }

        Database legacy=new Database(legacyUrl,new WaktuProvider());
        legacy.inisialisasi();
        legacy.inisialisasi();
        try(Connection connection=legacy.koneksi();
            var statement=connection.createStatement();
            var result=statement.executeQuery("PRAGMA table_info(pengguna)")) {
            Set<String> columns=new HashSet<>();
            while(result.next()) columns.add(result.getString("name"));
            assertTrue(columns.containsAll(Set.of("jabatan","email","no_telepon","unit_instansi","login_terakhir")));
        }
        JdbcDersRepository legacyRepository=new JdbcDersRepository(legacy,new WaktuProvider());
        Pengguna migrated=legacyRepository.pengguna("admin-lama");
        assertEquals("Admin Lama",migrated.getNama());
        assertEquals("",migrated.getJabatan());
        assertEquals(LocalDateTime.of(2024,1,2,3,4,5),migrated.getDibuatPada());
        assertNull(migrated.getLoginTerakhir());
    }
}
