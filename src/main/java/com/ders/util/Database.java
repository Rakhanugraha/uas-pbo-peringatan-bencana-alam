package com.ders.util;

import com.ders.exception.DersException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Membuka koneksi SQLite, memasang skema, dan mengisi data demo pertama kali. */
public class Database {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final String url;
    private final WaktuProvider waktu;

    public Database() { this(System.getProperty("ders.db.url", "jdbc:sqlite:ders.db"), new WaktuProvider()); }
    public Database(String url) { this(url, new WaktuProvider()); }
    public Database(String url, WaktuProvider waktu) {
        this.url = url;
        this.waktu = waktu;
    }

    public Connection koneksi() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    public void inisialisasi() throws DersException {
        // [PBO: Exception Handling] Resource JDBC selalu ditutup otomatis.
        try (Connection connection = koneksi(); Statement st = connection.createStatement()) {
            for (String sql : SKEMA) st.execute(sql);
            ensurePenggunaColumn(connection, "jabatan", "TEXT NOT NULL DEFAULT ''");
            ensurePenggunaColumn(connection, "email", "TEXT NOT NULL DEFAULT ''");
            ensurePenggunaColumn(connection, "no_telepon", "TEXT NOT NULL DEFAULT ''");
            ensurePenggunaColumn(connection, "unit_instansi", "TEXT NOT NULL DEFAULT ''");
            ensurePenggunaColumn(connection, "login_terakhir", "TEXT");
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM pengguna")) {
                if (rs.next() && rs.getInt(1) == 0) seed(connection);
            }
        } catch (SQLException ex) {
            throw new DersException("Gagal menyiapkan database: " + ex.getMessage(), ex);
        }
    }

    private void ensurePenggunaColumn(Connection connection, String column, String declaration) throws SQLException {
        boolean found = false;
        try (Statement statement = connection.createStatement();
             ResultSet columns = statement.executeQuery("PRAGMA table_info(pengguna)")) {
            while (columns.next()) {
                if (column.equalsIgnoreCase(columns.getString("name"))) {
                    found = true;
                    break;
                }
            }
        }
        if (!found) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("ALTER TABLE pengguna ADD COLUMN " + column + " " + declaration);
            }
        }
    }

    private void seed(Connection c) throws SQLException {
        c.setAutoCommit(false);
        try {
            String[] jenis = {"Banjir", "Gempa Bumi", "Tanah Longsor", "Kebakaran", "Angin Puting Beliung", "Letusan Gunung Api"};
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO jenis_bencana(nama_jenis) VALUES(?)")) {
                for (String nama : jenis) { ps.setString(1, nama); ps.addBatch(); }
                ps.executeBatch();
            }
            String[][] users = {
                {"Admin Sistem","admin","ADMIN"}, {"Rina Operator","rina","OPERATOR"},
                {"Budi Koordinator","budi","KOORDINATOR"}, {"Agus Petugas","agus","PETUGAS"},
                {"Siti Pengelola","siti","PENGELOLA"}, {"Pak Direktur","direktur","PIMPINAN"}
            };
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO pengguna(nama,username,password_hash,peran,aktif,dibuat_pada) VALUES(?,?,?,?,1,?)")) {
                for (String[] user : users) {
                    ps.setString(1, user[0]); ps.setString(2, user[1]); ps.setString(3, PasswordHasher.hash("password123"));
                    ps.setString(4, user[2]); ps.setString(5, fmt(waktu.sekarang())); ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO petugas(id_pengguna,nama,keahlian,no_telepon,status) VALUES(?,?,?,?,?)")) {
                String[][] rows = {
                    {"4","Agus Salim","SAR","081200000004","TERSEDIA"},
                    {null,"Dewi Lestari","Medis","081200000005","TERSEDIA"},
                    {null,"Rudi Hartono","Pemadam","081200000006","TERSEDIA"},
                    {null,"Eko Prasetyo","Logistik","081200000007","BERTUGAS"},
                    {null,"Maya Sari","Dapur Umum","081200000008","TERSEDIA"}
                };
                for (String[] r : rows) {
                    if (r[0] == null) ps.setNull(1, java.sql.Types.INTEGER); else ps.setInt(1, Integer.parseInt(r[0]));
                    ps.setString(2,r[1]); ps.setString(3,r[2]); ps.setString(4,r[3]); ps.setString(5,r[4]); ps.addBatch();
                }
                ps.executeBatch();
            }
            String[][] equipment = {
                {"Perahu Karet","Evakuasi","5","5"},{"Ambulans","Medis","3","2"},
                {"Tenda Darurat","Logistik","50","50"},{"Genset","Listrik","8","6"},
                {"Mobil Pemadam","Pemadam","2","2"}
            };
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO peralatan(nama_peralatan,kategori,stok_total,stok_tersedia) VALUES(?,?,?,?)")) {
                for (String[] r : equipment) {
                    ps.setString(1,r[0]); ps.setString(2,r[1]); ps.setInt(3,Integer.parseInt(r[2])); ps.setInt(4,Integer.parseInt(r[3])); ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO lokasi_pengungsian(nama,alamat,kapasitas,jumlah_pengungsi,kontak) VALUES(?,?,?,?,?)")) {
                Object[][] places = {{"GOR Kecamatan A","Jl. Merdeka No. 1",300,120,"081100000001"},
                    {"Balai Desa B","Jl. Raya Desa B",100,0,"081100000002"},
                    {"SDN 2 Kecamatan C","Jl. Pendidikan No. 5",150,150,"081100000003"}};
                for (Object[] r : places) {
                    ps.setString(1,(String)r[0]); ps.setString(2,(String)r[1]); ps.setInt(3,(int)r[2]); ps.setInt(4,(int)r[3]); ps.setString(5,(String)r[4]); ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO konfigurasi(kunci,nilai) VALUES('strategi_prioritas','STANDAR')")) { ps.executeUpdate(); }
            seedIncident(c,1,"DRS-0001",1,"Hendra","Kampung Cikalang RT 03, Kec. A","Banjir setinggi 1,5 meter merendam 80 rumah",4,2,4,true,"TERVERIFIKASI","TINGGI",25,2,1);
            seedIncident(c,2,"DRS-0002",4,"Lilis","Pasar Induk Blok C, Kec. B","Kebakaran kios pasar, api belum padam",2,30,null,false,"DILAPORKAN",null,null,null,null);
            seedIncident(c,3,"DRS-0003",2,"Yanto","Desa Sukamaju, Kec. C","Gempa kuat, bangunan sekolah runtuh",8,5,5,true,"DALAM_PENANGANAN","KRITIS",39,4,3);
            seedIncident(c,4,"DRS-0004",3,"Anonim","Bukit Sari, Kec. D","Longsor kecil di kebun, tidak ada dampak",0,24,null,false,"DITOLAK",null,null,2,null);
            c.commit();
        } catch (SQLException | RuntimeException ex) {
            c.rollback();
            throw ex;
        } finally {
            c.setAutoCommit(true);
        }
    }

    private void seedIncident(Connection c, int id, String code, int kind, String reporter, String address,
                              String description, int victims, int ageHours, Integer damage, boolean threat,
                              String status, String priority, Integer score, Integer operatorId, Integer related) throws SQLException {
        LocalDateTime now = waktu.sekarang();
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO laporan_kejadian(id_laporan,kode_laporan,id_jenis,nama_pelapor,alamat,deskripsi,jumlah_korban,waktu_kejadian,waktu_lapor) VALUES(?,?,?,?,?,?,?,?,?)")) {
            ps.setInt(1,id); ps.setString(2,code); ps.setInt(3,kind); ps.setString(4,reporter); ps.setString(5,address);
            ps.setString(6,description); ps.setInt(7,victims); ps.setString(8,fmt(now.minusHours(ageHours))); ps.setString(9,fmt(now.minusHours(ageHours))); ps.executeUpdate();
        }
        LocalDateTime verified = operatorId == null || "DITOLAK".equals(status) || "DILAPORKAN".equals(status)
            ? null : now.minusMinutes(id == 1 ? 20 : 240);
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO kejadian(id_kejadian,id_laporan,id_operator,tingkat_kerusakan,ada_ancaman_susulan,skor_prioritas,prioritas,status,alasan_tolak,waktu_verifikasi) VALUES(?,?,?,?,?,?,?,?,?,?)")) {
            ps.setInt(1,id); ps.setInt(2,id);
            if (operatorId == null) ps.setNull(3,java.sql.Types.INTEGER); else ps.setInt(3,operatorId);
            if (damage == null) ps.setNull(4,java.sql.Types.INTEGER); else ps.setInt(4,damage);
            ps.setInt(5,threat ? 1 : 0);
            if (score == null) ps.setNull(6,java.sql.Types.INTEGER); else ps.setInt(6,score);
            ps.setString(7,priority); ps.setString(8,status);
            ps.setString(9,"DITOLAK".equals(status) ? "Laporan duplikat/tidak berdampak" : null);
            if (verified == null) ps.setNull(10,java.sql.Types.VARCHAR); else ps.setString(10,fmt(verified));
            ps.executeUpdate();
        }
        String[] statuses = "TERVERIFIKASI".equals(status) ? new String[]{"DILAPORKAN","TERVERIFIKASI"}
            : "DALAM_PENANGANAN".equals(status) ? new String[]{"DILAPORKAN","TERVERIFIKASI","DALAM_PENANGANAN"}
            : "DITOLAK".equals(status) ? new String[]{"DILAPORKAN","DITOLAK"} : new String[]{"DILAPORKAN"};
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO riwayat_status(id_kejadian,id_pengguna,status_lama,status_baru,catatan,waktu) VALUES(?,?,?,?,?,?)")) {
            for (int i=0;i<statuses.length;i++) {
                ps.setInt(1,id);
                if (i==0) ps.setNull(2,java.sql.Types.INTEGER); else ps.setInt(2, i==1 ? (operatorId == null ? 2 : operatorId) : 3);
                if (i==0) ps.setNull(3,java.sql.Types.VARCHAR); else ps.setString(3,statuses[i-1]);
                ps.setString(4,statuses[i]); ps.setString(5,"Seed data");
                ps.setString(6,fmt(now.minusMinutes((statuses.length-i)*4L))); ps.addBatch();
            }
            ps.executeBatch();
        }
        if (related != null) {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO kejadian_pengungsian(id_kejadian,id_lokasi) VALUES(?,?)")) {
                ps.setInt(1,id); ps.setInt(2,related); ps.executeUpdate();
            }
        }
        if (id == 3) {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO alokasi_petugas(id_kejadian,id_petugas,waktu_tugas) VALUES(3,4,?)")) {
                ps.setString(1,fmt(now.minusHours(3))); ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO alokasi_peralatan(id_kejadian,id_peralatan,jumlah,waktu_alokasi) VALUES(3,2,1,?)")) {
                ps.setString(1,fmt(now.minusHours(3))); ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO alokasi_peralatan(id_kejadian,id_peralatan,jumlah,waktu_alokasi) VALUES(3,4,2,?)")) {
                ps.setString(1,fmt(now.minusHours(3))); ps.executeUpdate();
            }
        }
    }

    public static String fmt(LocalDateTime value) { return value == null ? null : value.format(FORMAT); }
    public static LocalDateTime parse(String value) { return value == null ? null : LocalDateTime.parse(value, FORMAT); }

    private static final List<String> SKEMA = new ArrayList<>(List.of(
        "CREATE TABLE IF NOT EXISTS pengguna(id_pengguna INTEGER PRIMARY KEY AUTOINCREMENT,nama TEXT NOT NULL,username TEXT NOT NULL UNIQUE,password_hash TEXT NOT NULL,peran TEXT NOT NULL CHECK(peran IN ('ADMIN','OPERATOR','KOORDINATOR','PETUGAS','PENGELOLA','PIMPINAN')),aktif INTEGER NOT NULL DEFAULT 1 CHECK(aktif IN (0,1)),dibuat_pada TEXT NOT NULL,jabatan TEXT NOT NULL DEFAULT '',email TEXT NOT NULL DEFAULT '',no_telepon TEXT NOT NULL DEFAULT '',unit_instansi TEXT NOT NULL DEFAULT '',login_terakhir TEXT)",
        "CREATE TABLE IF NOT EXISTS jenis_bencana(id_jenis INTEGER PRIMARY KEY AUTOINCREMENT,nama_jenis TEXT NOT NULL UNIQUE)",
        "CREATE TABLE IF NOT EXISTS laporan_kejadian(id_laporan INTEGER PRIMARY KEY AUTOINCREMENT,kode_laporan TEXT NOT NULL UNIQUE,id_jenis INTEGER NOT NULL,nama_pelapor TEXT NOT NULL,no_telepon TEXT,alamat TEXT,latitude REAL,longitude REAL,deskripsi TEXT NOT NULL,jumlah_korban INTEGER NOT NULL DEFAULT 0 CHECK(jumlah_korban>=0),foto_url TEXT,waktu_kejadian TEXT NOT NULL,waktu_lapor TEXT NOT NULL,FOREIGN KEY(id_jenis) REFERENCES jenis_bencana(id_jenis),CHECK(alamat IS NOT NULL OR (latitude IS NOT NULL AND longitude IS NOT NULL)))",
        "CREATE TABLE IF NOT EXISTS kejadian(id_kejadian INTEGER PRIMARY KEY AUTOINCREMENT,id_laporan INTEGER NOT NULL UNIQUE,id_operator INTEGER,tingkat_kerusakan INTEGER CHECK(tingkat_kerusakan IS NULL OR tingkat_kerusakan BETWEEN 1 AND 5),ada_ancaman_susulan INTEGER NOT NULL DEFAULT 0 CHECK(ada_ancaman_susulan IN (0,1)),skor_prioritas INTEGER,prioritas TEXT CHECK(prioritas IS NULL OR prioritas IN ('RENDAH','SEDANG','TINGGI','KRITIS')),status TEXT NOT NULL DEFAULT 'DILAPORKAN' CHECK(status IN ('DILAPORKAN','TERVERIFIKASI','DALAM_PENANGANAN','SELESAI','DITOLAK')),alasan_tolak TEXT,waktu_verifikasi TEXT,waktu_selesai TEXT,FOREIGN KEY(id_laporan) REFERENCES laporan_kejadian(id_laporan),FOREIGN KEY(id_operator) REFERENCES pengguna(id_pengguna))",
        "CREATE TABLE IF NOT EXISTS petugas(id_petugas INTEGER PRIMARY KEY AUTOINCREMENT,id_pengguna INTEGER,nama TEXT NOT NULL,keahlian TEXT,no_telepon TEXT,status TEXT NOT NULL DEFAULT 'TERSEDIA' CHECK(status IN ('TERSEDIA','BERTUGAS','NONAKTIF')),FOREIGN KEY(id_pengguna) REFERENCES pengguna(id_pengguna))",
        "CREATE TABLE IF NOT EXISTS peralatan(id_peralatan INTEGER PRIMARY KEY AUTOINCREMENT,nama_peralatan TEXT NOT NULL,kategori TEXT,stok_total INTEGER NOT NULL,stok_tersedia INTEGER NOT NULL,CHECK(stok_tersedia>=0 AND stok_tersedia<=stok_total))",
        "CREATE TABLE IF NOT EXISTS alokasi_petugas(id_alokasi INTEGER PRIMARY KEY AUTOINCREMENT,id_kejadian INTEGER NOT NULL,id_petugas INTEGER NOT NULL,waktu_tugas TEXT NOT NULL,waktu_selesai TEXT,FOREIGN KEY(id_kejadian) REFERENCES kejadian(id_kejadian) ON DELETE CASCADE,FOREIGN KEY(id_petugas) REFERENCES petugas(id_petugas))",
        "CREATE UNIQUE INDEX IF NOT EXISTS uq_petugas_aktif ON alokasi_petugas(id_petugas) WHERE waktu_selesai IS NULL",
        "CREATE TABLE IF NOT EXISTS alokasi_peralatan(id_alokasi INTEGER PRIMARY KEY AUTOINCREMENT,id_kejadian INTEGER NOT NULL,id_peralatan INTEGER NOT NULL,jumlah INTEGER NOT NULL CHECK(jumlah>0),waktu_alokasi TEXT NOT NULL,waktu_kembali TEXT,FOREIGN KEY(id_kejadian) REFERENCES kejadian(id_kejadian) ON DELETE CASCADE,FOREIGN KEY(id_peralatan) REFERENCES peralatan(id_peralatan))",
        "CREATE TABLE IF NOT EXISTS lokasi_pengungsian(id_lokasi INTEGER PRIMARY KEY AUTOINCREMENT,nama TEXT NOT NULL,alamat TEXT NOT NULL,latitude REAL,longitude REAL,kapasitas INTEGER NOT NULL CHECK(kapasitas>0),jumlah_pengungsi INTEGER NOT NULL DEFAULT 0,kontak TEXT,CHECK(jumlah_pengungsi>=0 AND jumlah_pengungsi<=kapasitas))",
        "CREATE TABLE IF NOT EXISTS kejadian_pengungsian(id_kejadian INTEGER NOT NULL,id_lokasi INTEGER NOT NULL,PRIMARY KEY(id_kejadian,id_lokasi),FOREIGN KEY(id_kejadian) REFERENCES kejadian(id_kejadian) ON DELETE CASCADE,FOREIGN KEY(id_lokasi) REFERENCES lokasi_pengungsian(id_lokasi))",
        "CREATE TABLE IF NOT EXISTS riwayat_status(id_riwayat INTEGER PRIMARY KEY AUTOINCREMENT,id_kejadian INTEGER NOT NULL,id_pengguna INTEGER,status_lama TEXT,status_baru TEXT NOT NULL,catatan TEXT,waktu TEXT NOT NULL,FOREIGN KEY(id_kejadian) REFERENCES kejadian(id_kejadian) ON DELETE CASCADE,FOREIGN KEY(id_pengguna) REFERENCES pengguna(id_pengguna))",
        "CREATE TABLE IF NOT EXISTS notifikasi(id_notifikasi INTEGER PRIMARY KEY AUTOINCREMENT,id_pengguna INTEGER NOT NULL,pesan TEXT NOT NULL,sudah_dibaca INTEGER NOT NULL DEFAULT 0 CHECK(sudah_dibaca IN (0,1)),waktu TEXT NOT NULL,FOREIGN KEY(id_pengguna) REFERENCES pengguna(id_pengguna))",
        "CREATE TABLE IF NOT EXISTS konfigurasi(kunci TEXT PRIMARY KEY,nilai TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS audit_log(id_audit INTEGER PRIMARY KEY AUTOINCREMENT,actor_user_id INTEGER NOT NULL,target_user_id INTEGER NOT NULL,aksi TEXT NOT NULL,detail TEXT NOT NULL,waktu TEXT NOT NULL,FOREIGN KEY(actor_user_id) REFERENCES pengguna(id_pengguna),FOREIGN KEY(target_user_id) REFERENCES pengguna(id_pengguna))",
        "CREATE INDEX IF NOT EXISTS idx_kejadian_status ON kejadian(status,prioritas)",
        "CREATE INDEX IF NOT EXISTS idx_petugas_status ON petugas(status)",
        "CREATE INDEX IF NOT EXISTS idx_notifikasi_user ON notifikasi(id_pengguna,sudah_dibaca)",
        "CREATE INDEX IF NOT EXISTS idx_audit_actor_time ON audit_log(actor_user_id,waktu DESC)",
        "CREATE INDEX IF NOT EXISTS idx_audit_target_time ON audit_log(target_user_id,waktu DESC)"
    ));
}
