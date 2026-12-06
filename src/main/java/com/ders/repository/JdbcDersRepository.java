package com.ders.repository;

import com.ders.exception.*;
import com.ders.model.*;
import com.ders.util.Database;
import com.ders.util.PasswordHasher;
import com.ders.util.WaktuProvider;
import com.ders.strategy.StrategiFactory;
import com.ders.strategy.StrategiPrioritas;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/** Repository JDBC central untuk query agregat dan transaksi DERS. */
public class JdbcDersRepository implements Repository<LaporanKejadian,Integer> {
    @FunctionalInterface private interface Tx<T> { T run(Connection c) throws Exception; }
    @FunctionalInterface public interface SelesaikanAction {
        void run(Connection connection,int idKejadian,LocalDateTime now) throws Exception;
    }
    private final Database database;
    private final WaktuProvider waktu;
    public JdbcDersRepository(Database database, WaktuProvider waktu) { this.database=database; this.waktu=waktu; }
    public Database getDatabase() { return database; }
    private <T> T transaksi(Tx<T> action) throws DersException {
        try (Connection c=database.koneksi()) {
            c.setAutoCommit(false);
            try {
                T result=action.run(c); c.commit(); return result;
            } catch (DersException ex) {
                c.rollback(); throw ex;
            } catch (Exception ex) {
                c.rollback();
                if(ex instanceof SQLException sql) throw new DersException("Operasi database gagal: "+sql.getMessage(),sql);
                throw new DersException("Operasi gagal: "+ex.getMessage(),ex);
            } finally { c.setAutoCommit(true); }
        } catch (SQLException ex) { throw new DersException("Koneksi database gagal: "+ex.getMessage(),ex); }
    }
    private void run(ConnectionWork work) throws DersException {
        try(Connection c=database.koneksi()) { work.run(c); }
        catch(SQLException ex) { throw new DersException("Operasi database gagal: "+ex.getMessage(),ex); }
    }
    @FunctionalInterface private interface ConnectionWork { void run(Connection c) throws SQLException, DersException; }

    @Override public LaporanKejadian simpan(LaporanKejadian laporan) throws DersException {
        return transaksi(c -> {
            int seq=1;
            try(Statement st=c.createStatement(); ResultSet rs=st.executeQuery("SELECT COALESCE(MAX(CAST(SUBSTR(kode_laporan,5) AS INTEGER)),0)+1 FROM laporan_kejadian")) { rs.next(); seq=rs.getInt(1); }
            String code=String.format(Locale.ROOT,"DRS-%04d",seq);
            laporan.setKodeLaporan(code);
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO laporan_kejadian(kode_laporan,id_jenis,nama_pelapor,no_telepon,alamat,latitude,longitude,deskripsi,jumlah_korban,foto_url,waktu_kejadian,waktu_lapor) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1,code); bindReport(ps,laporan,2); ps.executeUpdate();
                try(ResultSet keys=ps.getGeneratedKeys()) { if(keys.next()) laporan.setIdLaporan(keys.getInt(1)); }
            }
            int incidentId;
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO kejadian(id_laporan,status) VALUES(?,'DILAPORKAN')",Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1,laporan.getIdLaporan()); ps.executeUpdate();
                try(ResultSet keys=ps.getGeneratedKeys()) { keys.next(); incidentId=keys.getInt(1); }
            }
            addHistory(c,incidentId,null,null,StatusKejadian.DILAPORKAN,"Laporan dibuat",waktu.sekarang());
            notifyRoles(c,Set.of(Peran.OPERATOR),"Laporan baru "+code+" menunggu verifikasi.");
            return laporan;
        });
    }
    private void bindReport(PreparedStatement ps,LaporanKejadian l,int start) throws SQLException {
        ps.setInt(start,l.getJenisBencana().getIdJenis()); ps.setString(start+1,l.getNamaPelapor()); ps.setString(start+2,l.getNoTelepon());
        ps.setString(start+3,l.getAlamat()); nullableDouble(ps,start+4,l.getLatitude()); nullableDouble(ps,start+5,l.getLongitude());
        ps.setString(start+6,l.getDeskripsi()); ps.setInt(start+7,l.getJumlahKorban()); ps.setString(start+8,l.getFotoUrl());
        ps.setString(start+9,Database.fmt(l.getWaktuKejadian())); ps.setString(start+10,Database.fmt(l.getWaktuLapor()));
    }
    private void nullableDouble(PreparedStatement ps,int n,Double v) throws SQLException { if(v==null) ps.setNull(n,Types.DOUBLE); else ps.setDouble(n,v); }
    @Override public Optional<LaporanKejadian> cariById(Integer id) throws DersException {
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement("SELECT * FROM laporan_kejadian WHERE id_laporan=?")) {
            ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()) { return rs.next()?Optional.of(readReport(c,rs)):Optional.empty(); }
        } catch(SQLException ex) { throw new DersException("Gagal membaca laporan: "+ex.getMessage(),ex); }
    }
    @Override public List<LaporanKejadian> semua() throws DersException {
        List<LaporanKejadian> result=new ArrayList<>();
        try(Connection c=database.koneksi(); Statement st=c.createStatement(); ResultSet rs=st.executeQuery("SELECT * FROM laporan_kejadian ORDER BY id_laporan DESC")) {
            while(rs.next()) result.add(readReport(c,rs)); return result;
        } catch(SQLException ex) { throw new DersException("Gagal membaca laporan: "+ex.getMessage(),ex); }
    }
    @Override public void ubah(LaporanKejadian l) throws DersException {
        run(c->{try(PreparedStatement ps=c.prepareStatement("UPDATE laporan_kejadian SET id_jenis=?,nama_pelapor=?,no_telepon=?,alamat=?,latitude=?,longitude=?,deskripsi=?,jumlah_korban=?,foto_url=?,waktu_kejadian=?,waktu_lapor=? WHERE id_laporan=?")) {
            bindReport(ps,l,1); ps.setInt(12,l.getIdLaporan()); ps.executeUpdate(); }});
    }
    @Override public void hapus(Integer id) throws DersException {
        run(c->{try(PreparedStatement ps=c.prepareStatement("DELETE FROM laporan_kejadian WHERE id_laporan=?")){ps.setInt(1,id);ps.executeUpdate();}});
    }
    private LaporanKejadian readReport(Connection c,ResultSet rs) throws SQLException {
        LaporanKejadian l=new LaporanKejadian();
        l.setIdLaporan(rs.getInt("id_laporan")); l.setKodeLaporan(rs.getString("kode_laporan"));
        l.setJenisBencana(jenis(c,rs.getInt("id_jenis"))); l.setNamaPelapor(rs.getString("nama_pelapor"));
        l.setNoTelepon(rs.getString("no_telepon")); l.setAlamat(rs.getString("alamat"));
        double lat=rs.getDouble("latitude"); if(!rs.wasNull()) l.setLatitude(lat);
        double lon=rs.getDouble("longitude"); if(!rs.wasNull()) l.setLongitude(lon);
        l.setDeskripsi(rs.getString("deskripsi")); l.setJumlahKorban(rs.getInt("jumlah_korban")); l.setFotoUrl(rs.getString("foto_url"));
        l.setWaktuKejadian(Database.parse(rs.getString("waktu_kejadian"))); l.setWaktuLapor(Database.parse(rs.getString("waktu_lapor")));
        return l;
    }
    private JenisBencana jenis(Connection c,int id) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement("SELECT * FROM jenis_bencana WHERE id_jenis=?")) {
            ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()){if(!rs.next()) return new JenisBencana(id,"Tidak diketahui"); return new JenisBencana(id,rs.getString("nama_jenis"));}
        }
    }

    public Pengguna pengguna(String username) throws DersException {
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement("SELECT * FROM pengguna WHERE username=?")) {
            ps.setString(1,username); try(ResultSet rs=ps.executeQuery()) {
                if(!rs.next()) return null;
                return readPengguna(rs);
            }
        } catch(SQLException|IllegalArgumentException ex) { throw new DersException("Gagal membaca pengguna: "+ex.getMessage(),ex); }
    }
    public Pengguna pengguna(int id) throws DersException {
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement("SELECT * FROM pengguna WHERE id_pengguna=?")) {
            ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()) {
                if(!rs.next()) return null;
                return readPengguna(rs);
            }
        } catch(SQLException|IllegalArgumentException ex) { throw new DersException("Gagal membaca pengguna: "+ex.getMessage(),ex); }
    }
    private Pengguna readPengguna(ResultSet rs) throws SQLException {
        Pengguna user=PenggunaFactory.buat(Peran.valueOf(rs.getString("peran")),rs.getInt("id_pengguna"),
            rs.getString("nama"),rs.getString("username"),rs.getString("password_hash"),rs.getInt("aktif")==1);
        user.setJabatan(rs.getString("jabatan"));
        user.setEmail(rs.getString("email"));
        user.setNoTelepon(rs.getString("no_telepon"));
        user.setUnitInstansi(rs.getString("unit_instansi"));
        user.setDibuatPada(Database.parse(rs.getString("dibuat_pada")));
        user.setLoginTerakhir(Database.parse(rs.getString("login_terakhir")));
        return user;
    }
    public boolean usernameDipakai(String username,int exceptId) throws DersException {
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement(
            "SELECT COUNT(*) FROM pengguna WHERE lower(username)=lower(?) AND id_pengguna<>?")) {
            ps.setString(1,username); ps.setInt(2,exceptId);
            try(ResultSet rs=ps.executeQuery()){rs.next();return rs.getInt(1)>0;}
        } catch(SQLException ex) { throw new DersException("Gagal memeriksa username: "+ex.getMessage(),ex); }
    }
    public int jumlahAdminAktifSelain(int exceptId) throws DersException {
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement(
            "SELECT COUNT(*) FROM pengguna WHERE peran='ADMIN' AND aktif=1 AND id_pengguna<>?")) {
            ps.setInt(1,exceptId); try(ResultSet rs=ps.executeQuery()){rs.next();return rs.getInt(1);}
        } catch(SQLException ex) { throw new DersException("Gagal memeriksa administrator aktif: "+ex.getMessage(),ex); }
    }
    public Pengguna simpanProfil(int id,String nama,String username,String jabatan,String email,
                                 String noTelepon,String unitInstansi) throws DersException {
        return transaksi(c->{
            Pengguna current=pengguna(c,id);
            if(current==null || !current.isAktif()) throw new AutentikasiGagalException("Akun tidak ditemukan atau tidak aktif.");
            try(PreparedStatement ps=c.prepareStatement(
                "SELECT COUNT(*) FROM pengguna WHERE lower(username)=lower(?) AND id_pengguna<>?")) {
                ps.setString(1,username); ps.setInt(2,id);
                try(ResultSet rs=ps.executeQuery()){rs.next();if(rs.getInt(1)>0) throw new DataTidakValidException("Username sudah digunakan.");}
            }
            List<String> changes=new ArrayList<>();
            if(!Objects.equals(current.getNama(),nama)) changes.add("Nama");
            if(!Objects.equals(current.getUsername(),username)) changes.add("Username");
            if(!Objects.equals(current.getJabatan(),jabatan)) changes.add("Jabatan");
            if(!Objects.equals(current.getEmail(),email)) changes.add("Email");
            if(!Objects.equals(current.getNoTelepon(),noTelepon)) changes.add("Nomor telepon");
            if(!Objects.equals(current.getUnitInstansi(),unitInstansi)) changes.add("Unit/instansi");
            try(PreparedStatement ps=c.prepareStatement(
                "UPDATE pengguna SET nama=?,username=?,jabatan=?,email=?,no_telepon=?,unit_instansi=? WHERE id_pengguna=?")) {
                ps.setString(1,nama); ps.setString(2,username); ps.setString(3,jabatan);
                ps.setString(4,email); ps.setString(5,noTelepon); ps.setString(6,unitInstansi); ps.setInt(7,id);
                if(ps.executeUpdate()!=1) throw new AutentikasiGagalException("Akun tidak ditemukan atau tidak aktif.");
            }
            if(!changes.isEmpty()) auditLog(c,id,id,"PROFILE_UPDATED",String.join(", ",changes),waktu.sekarang());
            return pengguna(c,id);
        });
    }
    private Pengguna pengguna(Connection c,int id) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement("SELECT * FROM pengguna WHERE id_pengguna=?")) {
            ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()){return rs.next()?readPengguna(rs):null;}
        }
    }
    public boolean ubahPasswordHash(int id,String currentHash,String newHash) throws DersException {
        return transaksi(c->{
            try(PreparedStatement ps=c.prepareStatement(
                "UPDATE pengguna SET password_hash=? WHERE id_pengguna=? AND password_hash=? AND aktif=1")) {
                ps.setString(1,newHash); ps.setInt(2,id); ps.setString(3,currentHash);
                boolean updated=ps.executeUpdate()==1;
                if(updated) auditLog(c,id,id,"PASSWORD_CHANGED","Password diperbarui",waktu.sekarang());
                return updated;
            }
        });
    }
    public LocalDateTime catatLogin(int id) throws DersException {
        LocalDateTime loginTime=Database.parse(Database.fmt(waktu.sekarang()));
        transaksi(c->{
            try(PreparedStatement ps=c.prepareStatement("UPDATE pengguna SET login_terakhir=? WHERE id_pengguna=? AND aktif=1")) {
                ps.setString(1,Database.fmt(loginTime)); ps.setInt(2,id);
                if(ps.executeUpdate()!=1) throw new AutentikasiGagalException("Akun tidak ditemukan atau tidak aktif.");
            }
            auditLog(c,id,id,"LOGIN","Login berhasil",loginTime);
            return null;
        });
        return loginTime;
    }
    private void auditLog(Connection c,int actorId,int targetId,String action,String detail,
                          LocalDateTime timestamp) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement(
            "INSERT INTO audit_log(actor_user_id,target_user_id,aksi,detail,waktu) VALUES(?,?,?,?,?)")) {
            ps.setInt(1,actorId); ps.setInt(2,targetId); ps.setString(3,action);
            ps.setString(4,detail); ps.setString(5,Database.fmt(timestamp)); ps.executeUpdate();
        }
    }
    public List<AktivitasPengguna> aktivitasPengguna(int userId,int limit) throws DersException {
        List<AktivitasPengguna> activities=new ArrayList<>();
        int boundedLimit=Math.max(1,Math.min(limit,10));
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement(
            "SELECT aksi,detail,waktu FROM audit_log WHERE actor_user_id=? OR target_user_id=? ORDER BY waktu DESC,id_audit DESC LIMIT ?")) {
            ps.setInt(1,userId); ps.setInt(2,userId); ps.setInt(3,boundedLimit);
            try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) activities.add(new AktivitasPengguna(
                    rs.getString("aksi"),rs.getString("detail"),Database.parse(rs.getString("waktu"))));
            }
            return activities;
        } catch(SQLException ex) { throw new DersException("Gagal membaca aktivitas pengguna: "+ex.getMessage(),ex); }
    }
    public boolean upgradePasswordHash(int id,String previousHash,String upgradedHash) throws DersException {
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement(
            "UPDATE pengguna SET password_hash=? WHERE id_pengguna=? AND password_hash=?")) {
            ps.setString(1,upgradedHash); ps.setInt(2,id); ps.setString(3,previousHash);
            return ps.executeUpdate()==1;
        } catch(SQLException ex) { throw new DersException("Gagal memperbarui hash password: "+ex.getMessage(),ex); }
    }
    public List<Pengguna> semuaPengguna() throws DersException {
        List<Pengguna> users=new ArrayList<>();
        try(Connection c=database.koneksi(); Statement st=c.createStatement(); ResultSet rs=st.executeQuery("SELECT * FROM pengguna ORDER BY nama")) {
            while(rs.next()) users.add(readPengguna(rs));
            return users;
        } catch(SQLException|IllegalArgumentException ex) { throw new DersException("Gagal membaca pengguna: "+ex.getMessage(),ex); }
    }
    public List<JenisBencana> semuaJenis() throws DersException {
        List<JenisBencana> items=new ArrayList<>();
        try(Connection c=database.koneksi(); Statement st=c.createStatement(); ResultSet rs=st.executeQuery("SELECT * FROM jenis_bencana ORDER BY nama_jenis")) {
            while(rs.next()) items.add(new JenisBencana(rs.getInt(1),rs.getString(2))); return items;
        } catch(SQLException ex) { throw new DersException("Gagal membaca jenis bencana: "+ex.getMessage(),ex); }
    }
    public List<Petugas> semuaPetugas() throws DersException {
        List<Petugas> result=new ArrayList<>();
        try(Connection c=database.koneksi(); Statement st=c.createStatement(); ResultSet rs=st.executeQuery("SELECT * FROM petugas ORDER BY nama")) {
            while(rs.next()) { int u=rs.getInt("id_pengguna"); result.add(new Petugas(rs.getInt("id_petugas"),rs.getString("nama"),rs.getString("keahlian"),rs.getString("no_telepon"),StatusPetugas.valueOf(rs.getString("status")),rs.wasNull()?null:u)); }
            return result;
        } catch(SQLException|IllegalArgumentException ex) { throw new DersException("Gagal membaca petugas: "+ex.getMessage(),ex); }
    }
    public List<Peralatan> semuaPeralatan() throws DersException {
        List<Peralatan> result=new ArrayList<>();
        try(Connection c=database.koneksi(); Statement st=c.createStatement(); ResultSet rs=st.executeQuery("SELECT * FROM peralatan ORDER BY nama_peralatan")) {
            while(rs.next()) result.add(new Peralatan(rs.getInt("id_peralatan"),rs.getString("nama_peralatan"),rs.getString("kategori"),rs.getInt("stok_total"),rs.getInt("stok_tersedia")));
            return result;
        } catch(SQLException|IllegalArgumentException ex) { throw new DersException("Gagal membaca peralatan: "+ex.getMessage(),ex); }
    }
    public List<LokasiPengungsian> semuaLokasi() throws DersException {
        List<LokasiPengungsian> result=new ArrayList<>();
        try(Connection c=database.koneksi(); Statement st=c.createStatement(); ResultSet rs=st.executeQuery("SELECT * FROM lokasi_pengungsian ORDER BY nama")) {
            while(rs.next()) { double lat=rs.getDouble("latitude"); Double latitude=rs.wasNull()?null:lat; double lon=rs.getDouble("longitude"); Double longitude=rs.wasNull()?null:lon;
                result.add(new LokasiPengungsian(rs.getInt("id_lokasi"),rs.getString("nama"),rs.getString("alamat"),latitude,longitude,rs.getInt("kapasitas"),rs.getInt("jumlah_pengungsi"),rs.getString("kontak"))); }
            return result;
        } catch(SQLException|IllegalArgumentException ex) { throw new DersException("Gagal membaca lokasi: "+ex.getMessage(),ex); }
    }

    public List<Kejadian> semuaKejadian() throws DersException {
        List<Kejadian> result=new ArrayList<>();
        try(Connection c=database.koneksi(); Statement st=c.createStatement();
            ResultSet rs=st.executeQuery("SELECT k.id_kejadian,k.id_laporan FROM kejadian k ORDER BY k.id_kejadian DESC")) {
            while(rs.next()) result.add(kejadian(c,rs.getInt(1)));
            return result;
        } catch(SQLException ex) { throw new DersException("Gagal membaca kejadian: "+ex.getMessage(),ex); }
    }
    public Kejadian kejadian(int id) throws DersException {
        try(Connection c=database.koneksi()) { return kejadian(c,id); }
        catch(SQLException ex) { throw new DersException("Gagal membaca kejadian: "+ex.getMessage(),ex); }
    }
    private Kejadian kejadian(Connection c,int id) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement("SELECT k.*,l.* FROM kejadian k JOIN laporan_kejadian l ON l.id_laporan=k.id_laporan WHERE k.id_kejadian=?")) {
            ps.setInt(1,id);
            try(ResultSet rs=ps.executeQuery()) {
                if(!rs.next()) return null;
                LaporanKejadian report=readReport(c,rs);
                Kejadian k=new Kejadian(id,report,StatusKejadian.valueOf(rs.getString("status")));
                int op=rs.getInt("id_operator"); k.setIdOperator(rs.wasNull()?null:op);
                int damage=rs.getInt("tingkat_kerusakan"); k.setTingkatKerusakan(rs.wasNull()?null:damage);
                k.setAdaAncamanSusulan(rs.getInt("ada_ancaman_susulan")==1);
                int score=rs.getInt("skor_prioritas"); k.setSkorPrioritas(rs.wasNull()?null:score);
                String p=rs.getString("prioritas"); k.setPrioritas(p==null?null:Prioritas.valueOf(p));
                k.setAlasanTolak(rs.getString("alasan_tolak")); k.setWaktuVerifikasi(Database.parse(rs.getString("waktu_verifikasi")));
                k.setWaktuSelesai(Database.parse(rs.getString("waktu_selesai")));
                loadChildren(c,k);
                return k;
            }
        }
    }
    private void loadChildren(Connection c,Kejadian k) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement("SELECT * FROM riwayat_status WHERE id_kejadian=? ORDER BY id_riwayat")) {
            ps.setInt(1,k.getIdKejadian()); try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) {
                    int user=rs.getInt("id_pengguna"); Integer userId=rs.wasNull()?null:user;
                    String old=rs.getString("status_lama");
                    k.tambahRiwayat(new RiwayatStatus(rs.getInt("id_riwayat"),userId,old==null?null:StatusKejadian.valueOf(old),
                        StatusKejadian.valueOf(rs.getString("status_baru")),rs.getString("catatan"),Database.parse(rs.getString("waktu"))));
                }
            }
        }
        try(PreparedStatement ps=c.prepareStatement("SELECT a.*,p.* FROM alokasi_petugas a JOIN petugas p ON p.id_petugas=a.id_petugas WHERE a.id_kejadian=?")) {
            ps.setInt(1,k.getIdKejadian()); try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) {
                    int user=rs.getInt("id_pengguna"); Integer userId=rs.wasNull()?null:user;
                    Petugas p=new Petugas(rs.getInt("id_petugas"),rs.getString("nama"),rs.getString("keahlian"),rs.getString("no_telepon"),StatusPetugas.valueOf(rs.getString("status")),userId);
                    k.tambahAlokasiPetugas(new AlokasiPetugas(rs.getInt("id_alokasi"),p,Database.parse(rs.getString("waktu_tugas")),Database.parse(rs.getString("waktu_selesai"))));
                }
            }
        }
        try(PreparedStatement ps=c.prepareStatement("SELECT a.*,p.* FROM alokasi_peralatan a JOIN peralatan p ON p.id_peralatan=a.id_peralatan WHERE a.id_kejadian=?")) {
            ps.setInt(1,k.getIdKejadian()); try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) {
                    Peralatan p=new Peralatan(rs.getInt("id_peralatan"),rs.getString("nama_peralatan"),rs.getString("kategori"),rs.getInt("stok_total"),rs.getInt("stok_tersedia"));
                    k.tambahAlokasiPeralatan(new AlokasiPeralatan(rs.getInt("id_alokasi"),p,rs.getInt("jumlah"),Database.parse(rs.getString("waktu_alokasi")),Database.parse(rs.getString("waktu_kembali"))));
                }
            }
        }
        try(PreparedStatement ps=c.prepareStatement("SELECT l.* FROM kejadian_pengungsian kl JOIN lokasi_pengungsian l ON l.id_lokasi=kl.id_lokasi WHERE kl.id_kejadian=?")) {
            ps.setInt(1,k.getIdKejadian()); try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) {
                    double lat=rs.getDouble("latitude"); Double latitude=rs.wasNull()?null:lat;
                    double lon=rs.getDouble("longitude"); Double longitude=rs.wasNull()?null:lon;
                    k.tautkanLokasi(new LokasiPengungsian(rs.getInt("id_lokasi"),rs.getString("nama"),rs.getString("alamat"),latitude,longitude,rs.getInt("kapasitas"),rs.getInt("jumlah_pengungsi"),rs.getString("kontak")));
                }
            }
        }
    }
    public void verifikasi(int id,int damage,boolean threat,Pengguna actor) throws DersException {
        cekAkses(actor,Peran.OPERATOR);
        if(damage<1 || damage>5) throw new DataTidakValidException("Tingkat kerusakan harus 1 sampai 5.");
        transaksi(c->{
            Kejadian k=kejadian(c,id);
            if(k==null) throw new DataTidakValidException("Kejadian tidak ditemukan.");
            if(k.getStatus()!=StatusKejadian.DILAPORKAN) throw new StatusTidakValidException("Hanya laporan baru yang dapat diverifikasi.");
            String config="STANDAR";
            try(PreparedStatement ps=c.prepareStatement("SELECT nilai FROM konfigurasi WHERE kunci='strategi_prioritas'"); ResultSet rs=ps.executeQuery()) { if(rs.next()) config=rs.getString(1); }
            StrategiPrioritas strategy=StrategiFactory.buat(config);
            int score=strategy.hitungSkor(k.getLaporan().getJumlahKorban(),damage,threat);
            Prioritas priority=strategy.hitung(k.getLaporan().getJumlahKorban(),damage,threat);
            try(PreparedStatement ps=c.prepareStatement("UPDATE kejadian SET id_operator=?,tingkat_kerusakan=?,ada_ancaman_susulan=?,skor_prioritas=?,prioritas=?,status='TERVERIFIKASI',waktu_verifikasi=? WHERE id_kejadian=?")) {
                ps.setInt(1,actor.getIdPengguna()); ps.setInt(2,damage); ps.setInt(3,threat?1:0); ps.setInt(4,score);
                ps.setString(5,priority.name()); ps.setString(6,Database.fmt(waktu.sekarang())); ps.setInt(7,id); ps.executeUpdate();
            }
            addHistory(c,id,actor.getIdPengguna(),StatusKejadian.DILAPORKAN,StatusKejadian.TERVERIFIKASI,"Laporan diverifikasi",waktu.sekarang());
            return null;
        });
    }
    public void tolak(int id,String alasan,Pengguna actor) throws DersException {
        cekAkses(actor,Peran.OPERATOR);
        if(alasan==null || alasan.isBlank()) throw new DataTidakValidException("Alasan penolakan wajib diisi.");
        transaksi(c->{
            Kejadian k=kejadian(c,id);
            if(k==null) throw new DataTidakValidException("Kejadian tidak ditemukan.");
            if(k.getStatus()!=StatusKejadian.DILAPORKAN) throw new StatusTidakValidException("Hanya laporan baru yang dapat ditolak.");
            try(PreparedStatement ps=c.prepareStatement("UPDATE kejadian SET status='DITOLAK',id_operator=?,alasan_tolak=? WHERE id_kejadian=?")) {
                ps.setInt(1,actor.getIdPengguna()); ps.setString(2,alasan.trim()); ps.setInt(3,id); ps.executeUpdate();
            }
            addHistory(c,id,actor.getIdPengguna(),StatusKejadian.DILAPORKAN,StatusKejadian.DITOLAK,alasan.trim(),waktu.sekarang());
            return null;
        });
    }
    public void alokasikan(int id,List<Integer> petugasIds,Map<Integer,Integer> equipment,Pengguna actor) throws DersException {
        alokasikanInternal(id,petugasIds,equipment,actor,true);
    }
    public void alokasikanKoordinator(int id,List<Integer> petugasIds,Map<Integer,Integer> equipment,Pengguna actor) throws DersException {
        alokasikanInternal(id,petugasIds,equipment,actor,false);
    }
    private void alokasikanInternal(int id,List<Integer> petugasIds,Map<Integer,Integer> equipment,Pengguna actor,boolean notifyInTransaction) throws DersException {
        cekAkses(actor,Peran.KOORDINATOR);
        if((petugasIds==null||petugasIds.isEmpty()) && (equipment==null||equipment.isEmpty())) throw new DataTidakValidException("Pilih minimal satu petugas atau peralatan.");
        transaksi(c->{
            Kejadian k=kejadian(c,id);
            if(k==null) throw new DataTidakValidException("Kejadian tidak ditemukan.");
            if(k.getStatus()!=StatusKejadian.TERVERIFIKASI && k.getStatus()!=StatusKejadian.DALAM_PENANGANAN)
                throw new StatusTidakValidException("Sumber daya hanya dapat dialokasikan ke kejadian terverifikasi.");
            Set<Integer> uniqueStaff=new HashSet<>(petugasIds==null?List.of():petugasIds);
            if(petugasIds!=null && uniqueStaff.size()!=petugasIds.size()) throw new DataTidakValidException("Petugas duplikat dalam alokasi.");
            for(int staffId:uniqueStaff) {
                try(PreparedStatement ps=c.prepareStatement("SELECT status FROM petugas WHERE id_petugas=?")) {
                    ps.setInt(1,staffId); try(ResultSet rs=ps.executeQuery()) {
                        if(!rs.next() || !"TERSEDIA".equals(rs.getString(1))) throw new SumberDayaTidakTersediaException("Petugas #"+staffId+" tidak tersedia.");
                    }
                }
                try(PreparedStatement ps=c.prepareStatement("INSERT INTO alokasi_petugas(id_kejadian,id_petugas,waktu_tugas) VALUES(?,?,?)")) {
                    ps.setInt(1,id); ps.setInt(2,staffId); ps.setString(3,Database.fmt(waktu.sekarang())); ps.executeUpdate();
                }
                try(PreparedStatement ps=c.prepareStatement("UPDATE petugas SET status='BERTUGAS' WHERE id_petugas=? AND status='TERSEDIA'")) {
                    ps.setInt(1,staffId); if(ps.executeUpdate()!=1) throw new SumberDayaTidakTersediaException("Petugas sudah dialokasikan.");
                }
                Integer linkedUser=null;
                try(PreparedStatement ps=c.prepareStatement("SELECT id_pengguna FROM petugas WHERE id_petugas=?")) {
                    ps.setInt(1,staffId); try(ResultSet rs=ps.executeQuery()){if(rs.next()){int u=rs.getInt(1); if(!rs.wasNull()) linkedUser=u;}}
                }
                if(notifyInTransaction && linkedUser!=null) notifyUser(c,linkedUser,"Anda ditugaskan pada kejadian "+k.getLaporan().getKodeLaporan()+".");
            }
            if(equipment!=null) for(Map.Entry<Integer,Integer> e:equipment.entrySet()) {
                int quantity=e.getValue()==null?0:e.getValue();
                if(quantity<=0) throw new DataTidakValidException("Jumlah peralatan harus lebih dari nol.");
                try(PreparedStatement ps=c.prepareStatement("UPDATE peralatan SET stok_tersedia=stok_tersedia-? WHERE id_peralatan=? AND stok_tersedia>=?")) {
                    ps.setInt(1,quantity); ps.setInt(2,e.getKey()); ps.setInt(3,quantity);
                    if(ps.executeUpdate()!=1) throw new SumberDayaTidakTersediaException("Stok peralatan #"+e.getKey()+" tidak mencukupi.");
                }
                try(PreparedStatement ps=c.prepareStatement("INSERT INTO alokasi_peralatan(id_kejadian,id_peralatan,jumlah,waktu_alokasi) VALUES(?,?,?,?)")) {
                    ps.setInt(1,id); ps.setInt(2,e.getKey()); ps.setInt(3,quantity); ps.setString(4,Database.fmt(waktu.sekarang())); ps.executeUpdate();
                }
            }
            if(k.getStatus()==StatusKejadian.TERVERIFIKASI) {
                try(PreparedStatement ps=c.prepareStatement("UPDATE kejadian SET status='DALAM_PENANGANAN' WHERE id_kejadian=?")){ps.setInt(1,id);ps.executeUpdate();}
                addHistory(c,id,actor.getIdPengguna(),StatusKejadian.TERVERIFIKASI,StatusKejadian.DALAM_PENANGANAN,"Sumber daya dialokasikan",waktu.sekarang());
            }
            return null;
        });
    }
    public void ubahStatus(int id,StatusKejadian next,Pengguna actor,String note) throws DersException {
        ubahStatusInternal(id,next,actor,note,null,true);
    }
    public void ubahStatusDenganSelesaikan(int id,StatusKejadian next,Pengguna actor,String note,SelesaikanAction completion) throws DersException {
        ubahStatusInternal(id,next,actor,note,completion,true);
    }
    public void ubahStatusPetugas(int id,StatusKejadian next,Pengguna actor,String note) throws DersException {
        ubahStatusInternal(id,next,actor,note,null,false);
    }
    private void ubahStatusInternal(int id,StatusKejadian next,Pengguna actor,String note,SelesaikanAction completion,boolean notifyInTransaction) throws DersException {
        if(actor==null) throw new AutentikasiGagalException("Sesi pengguna tidak valid.");
        if(actor.getPeran()!=Peran.KOORDINATOR && actor.getPeran()!=Peran.PETUGAS)
            throw new AutentikasiGagalException("Peran ini tidak dapat memperbarui status penanganan.");
        transaksi(c->{
            Kejadian k=kejadian(c,id);
            if(k==null) throw new DataTidakValidException("Kejadian tidak ditemukan.");
            StatusKejadian old=k.getStatus();
            boolean valid=(old==StatusKejadian.TERVERIFIKASI && next==StatusKejadian.DALAM_PENANGANAN)
                || (old==StatusKejadian.DALAM_PENANGANAN && next==StatusKejadian.SELESAI);
            if(!valid) throw new StatusTidakValidException("Transisi status "+old+" ke "+next+" tidak diizinkan.");
            if(actor.getPeran()==Peran.PETUGAS) {
                try(PreparedStatement ps=c.prepareStatement("SELECT COUNT(*) FROM alokasi_petugas a JOIN petugas p ON p.id_petugas=a.id_petugas WHERE a.id_kejadian=? AND p.id_pengguna=? AND a.waktu_selesai IS NULL")) {
                    ps.setInt(1,id); ps.setInt(2,actor.getIdPengguna());
                    try(ResultSet rs=ps.executeQuery()){rs.next(); if(rs.getInt(1)==0) throw new AutentikasiGagalException("Petugas hanya dapat memperbarui kejadian yang ditugaskan kepadanya.");}
                }
            }
            if(old==StatusKejadian.TERVERIFIKASI) {
                try(PreparedStatement ps=c.prepareStatement("SELECT COUNT(*) FROM alokasi_petugas WHERE id_kejadian=? AND waktu_selesai IS NULL")) {
                    ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()){rs.next(); if(rs.getInt(1)==0) throw new StatusTidakValidException("Kejadian harus memiliki alokasi petugas sebelum ditangani.");}
                }
            }
            LocalDateTime now=waktu.sekarang();
            try(PreparedStatement ps=c.prepareStatement("UPDATE kejadian SET status=?,waktu_selesai=? WHERE id_kejadian=?")) {
                ps.setString(1,next.name()); if(next==StatusKejadian.SELESAI) ps.setString(2,Database.fmt(now)); else ps.setNull(2,Types.VARCHAR); ps.setInt(3,id); ps.executeUpdate();
            }
            addHistory(c,id,actor.getIdPengguna(),old,next,note,now);
            if(next==StatusKejadian.SELESAI) {
                if(completion!=null) completion.run(c,id,now);
                else {
                try(PreparedStatement ps=c.prepareStatement("SELECT id_petugas FROM alokasi_petugas WHERE id_kejadian=? AND waktu_selesai IS NULL")) {
                    ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()){while(rs.next()) try(PreparedStatement up=c.prepareStatement("UPDATE petugas SET status='TERSEDIA' WHERE id_petugas=?")){up.setInt(1,rs.getInt(1));up.executeUpdate();}}
                }
                try(PreparedStatement ps=c.prepareStatement("UPDATE alokasi_petugas SET waktu_selesai=? WHERE id_kejadian=? AND waktu_selesai IS NULL")){ps.setString(1,Database.fmt(now));ps.setInt(2,id);ps.executeUpdate();}
                try(PreparedStatement ps=c.prepareStatement("SELECT id_peralatan,jumlah FROM alokasi_peralatan WHERE id_kejadian=? AND waktu_kembali IS NULL")) {
                    ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()){while(rs.next()) try(PreparedStatement up=c.prepareStatement("UPDATE peralatan SET stok_tersedia=MIN(stok_total,stok_tersedia+?) WHERE id_peralatan=?")){up.setInt(1,rs.getInt("jumlah"));up.setInt(2,rs.getInt("id_peralatan"));up.executeUpdate();}}
                }
                try(PreparedStatement ps=c.prepareStatement("UPDATE alokasi_peralatan SET waktu_kembali=? WHERE id_kejadian=? AND waktu_kembali IS NULL")){ps.setString(1,Database.fmt(now));ps.setInt(2,id);ps.executeUpdate();}
                }
                if(notifyInTransaction) notifyRoles(c,Set.of(Peran.KOORDINATOR,Peran.PIMPINAN),"Kejadian "+k.getLaporan().getKodeLaporan()+" telah selesai.");
            }
            return null;
        });
    }
    private void addHistory(Connection c,int event,Integer user,StatusKejadian old,StatusKejadian next,String note,LocalDateTime at) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement("INSERT INTO riwayat_status(id_kejadian,id_pengguna,status_lama,status_baru,catatan,waktu) VALUES(?,?,?,?,?,?)")) {
            ps.setInt(1,event); if(user==null) ps.setNull(2,Types.INTEGER); else ps.setInt(2,user);
            ps.setString(3,old==null?null:old.name()); ps.setString(4,next.name()); ps.setString(5,note); ps.setString(6,Database.fmt(at)); ps.executeUpdate();
        }
    }
    public void selesaikanSumberDaya(Connection c,int idKejadian,LocalDateTime now) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement("SELECT id_petugas FROM alokasi_petugas WHERE id_kejadian=? AND waktu_selesai IS NULL")) {
            ps.setInt(1,idKejadian);
            try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) try(PreparedStatement up=c.prepareStatement("UPDATE petugas SET status='TERSEDIA' WHERE id_petugas=?")) {
                    up.setInt(1,rs.getInt(1)); up.executeUpdate();
                }
            }
        }
        try(PreparedStatement ps=c.prepareStatement("UPDATE alokasi_petugas SET waktu_selesai=? WHERE id_kejadian=? AND waktu_selesai IS NULL")) {
            ps.setString(1,Database.fmt(now)); ps.setInt(2,idKejadian); ps.executeUpdate();
        }
        try(PreparedStatement ps=c.prepareStatement("SELECT id_peralatan,jumlah FROM alokasi_peralatan WHERE id_kejadian=? AND waktu_kembali IS NULL")) {
            ps.setInt(1,idKejadian);
            try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) try(PreparedStatement up=c.prepareStatement("UPDATE peralatan SET stok_tersedia=MIN(stok_total,stok_tersedia+?) WHERE id_peralatan=?")) {
                    up.setInt(1,rs.getInt("jumlah")); up.setInt(2,rs.getInt("id_peralatan")); up.executeUpdate();
                }
            }
        }
        try(PreparedStatement ps=c.prepareStatement("UPDATE alokasi_peralatan SET waktu_kembali=? WHERE id_kejadian=? AND waktu_kembali IS NULL")) {
            ps.setString(1,Database.fmt(now)); ps.setInt(2,idKejadian); ps.executeUpdate();
        }
    }
    private void cekAkses(Pengguna user,Peran role) throws AutentikasiGagalException {
        if(user==null || !user.isAktif() || user.getPeran()!=role) throw new AutentikasiGagalException("Aksi hanya dapat dilakukan oleh pengguna berperan "+role+".");
    }
    private void notifyRoles(Connection c,Set<Peran> roles,String message) throws SQLException {
        String query="SELECT id_pengguna FROM pengguna WHERE aktif=1 AND peran IN ("+String.join(",",Collections.nCopies(roles.size(),"?"))+")";
        try(PreparedStatement ps=c.prepareStatement(query)) {
            int i=1; for(Peran role:roles) ps.setString(i++,role.name());
            try(ResultSet rs=ps.executeQuery()){while(rs.next()) notifyUser(c,rs.getInt(1),message);}
        }
    }
    private void notifyUser(Connection c,int userId,String message) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement("INSERT INTO notifikasi(id_pengguna,pesan,sudah_dibaca,waktu) "
            +"SELECT ?,?,0,? WHERE EXISTS(SELECT 1 FROM pengguna WHERE id_pengguna=? AND aktif=1)")) {
            ps.setInt(1,userId); ps.setString(2,message); ps.setString(3,Database.fmt(waktu.sekarang())); ps.setInt(4,userId); ps.executeUpdate();
        }
    }
    public void simpanLokasi(LokasiPengungsian l) throws DersException {
        run(c->{ if(l.getIdLokasi()==0) {
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO lokasi_pengungsian(nama,alamat,latitude,longitude,kapasitas,jumlah_pengungsi,kontak) VALUES(?,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
                bindLokasi(ps,l); ps.executeUpdate(); try(ResultSet rs=ps.getGeneratedKeys()){if(rs.next()) l.setIdLokasi(rs.getInt(1));}
            }
        } else try(PreparedStatement ps=c.prepareStatement("UPDATE lokasi_pengungsian SET nama=?,alamat=?,latitude=?,longitude=?,kapasitas=?,jumlah_pengungsi=?,kontak=? WHERE id_lokasi=?")) {
            bindLokasi(ps,l); ps.setInt(8,l.getIdLokasi()); ps.executeUpdate();
        }});
    }
    private void bindLokasi(PreparedStatement ps,LokasiPengungsian l) throws SQLException {
        ps.setString(1,l.getNama()); ps.setString(2,l.getAlamat()); nullableDouble(ps,3,l.getLatitude()); nullableDouble(ps,4,l.getLongitude());
        ps.setInt(5,l.getKapasitas()); ps.setInt(6,l.getJumlahPengungsi()); ps.setString(7,l.getKontak());
    }
    public void updatePengungsi(int id,int jumlah) throws DersException {
        if(jumlah<0) throw new DataTidakValidException("Jumlah pengungsi tidak boleh negatif.");
        run(c->{
            try(PreparedStatement ps=c.prepareStatement("UPDATE lokasi_pengungsian SET jumlah_pengungsi=? WHERE id_lokasi=? AND kapasitas>=?")) {
                ps.setInt(1,jumlah); ps.setInt(2,id); ps.setInt(3,jumlah);
                if(ps.executeUpdate()!=1) {
                    try(PreparedStatement check=c.prepareStatement("SELECT COUNT(*) FROM lokasi_pengungsian WHERE id_lokasi=?")) {
                        check.setInt(1,id); try(ResultSet rs=check.executeQuery()){rs.next(); if(rs.getInt(1)==0) throw new DataTidakValidException("Lokasi tidak ditemukan.");}
                    }
                    throw new KapasitasPenuhException("Jumlah pengungsi melebihi kapasitas lokasi.");
                }
            }
        });
    }
    public void hapusLokasi(int id) throws DersException {
        transaksi(c->{
            try(PreparedStatement check=c.prepareStatement("SELECT jumlah_pengungsi FROM lokasi_pengungsian WHERE id_lokasi=?")) {
                check.setInt(1,id); try(ResultSet rs=check.executeQuery()){
                    if(!rs.next()) throw new DataTidakValidException("Lokasi tidak ditemukan.");
                    if(rs.getInt(1)>0) throw new DataTidakValidException("Lokasi yang masih memiliki pengungsi tidak dapat dihapus.");
                }
            }
            try(PreparedStatement links=c.prepareStatement("DELETE FROM kejadian_pengungsian WHERE id_lokasi=?")) {
                links.setInt(1,id); links.executeUpdate();
            }
            try(PreparedStatement ps=c.prepareStatement("DELETE FROM lokasi_pengungsian WHERE id_lokasi=?")) {
                ps.setInt(1,id); ps.executeUpdate();
            }
            return null;
        });
    }
    public void tautkanLokasi(int incidentId,int locationId,Pengguna actor) throws DersException {
        if(actor==null || !actor.isAktif() || !(actor.getPeran()==Peran.KOORDINATOR || actor.getPeran()==Peran.PENGELOLA))
            throw new AutentikasiGagalException("Aksi hanya untuk Koordinator atau Pengelola.");
        run(c->{try(PreparedStatement ps=c.prepareStatement("INSERT OR IGNORE INTO kejadian_pengungsian(id_kejadian,id_lokasi) VALUES(?,?)")) {
            ps.setInt(1,incidentId); ps.setInt(2,locationId);
            try { if(ps.executeUpdate()==0) { /* tautan sudah ada */ } }
            catch(SQLException ex) { throw new DataTidakValidException("Kejadian atau lokasi tidak ditemukan."); }
        }});
    }
    public void tautkanLokasi(int incidentId,List<Integer> locationIds) throws DersException {
        if(locationIds==null || locationIds.isEmpty()) throw new DataTidakValidException("Pilih minimal satu lokasi pengungsian.");
        transaksi(c->{
            try(PreparedStatement ps=c.prepareStatement("INSERT OR IGNORE INTO kejadian_pengungsian(id_kejadian,id_lokasi) VALUES(?,?)")) {
                for(int locationId:new LinkedHashSet<>(locationIds)) {
                    ps.setInt(1,incidentId); ps.setInt(2,locationId); ps.addBatch();
                }
                ps.executeBatch();
            }
            return null;
        });
    }
    public void lepasLokasi(int incidentId,List<Integer> locationIds) throws DersException {
        if(locationIds==null || locationIds.isEmpty()) throw new DataTidakValidException("Pilih minimal satu tautan lokasi untuk dilepas.");
        transaksi(c->{
            try(PreparedStatement ps=c.prepareStatement("DELETE FROM kejadian_pengungsian WHERE id_kejadian=? AND id_lokasi=?")) {
                for(int locationId:new LinkedHashSet<>(locationIds)) {
                    ps.setInt(1,incidentId); ps.setInt(2,locationId); ps.addBatch();
                }
                ps.executeBatch();
            }
            return null;
        });
    }
    public List<Notifikasi> notifikasi(int userId) throws DersException {
        List<Notifikasi> result=new ArrayList<>();
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement("SELECT * FROM notifikasi WHERE id_pengguna=? ORDER BY waktu DESC,id_notifikasi DESC")) {
            ps.setInt(1,userId); try(ResultSet rs=ps.executeQuery()){while(rs.next()) result.add(new Notifikasi(rs.getInt("id_notifikasi"),rs.getString("pesan"),rs.getInt("sudah_dibaca")==1,Database.parse(rs.getString("waktu"))));}
            return result;
        } catch(SQLException ex) { throw new DersException("Gagal membaca notifikasi: "+ex.getMessage(),ex); }
    }
    public int jumlahBelumDibaca(int userId) throws DersException {
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement("SELECT COUNT(*) FROM notifikasi WHERE id_pengguna=? AND sudah_dibaca=0")) {
            ps.setInt(1,userId); try(ResultSet rs=ps.executeQuery()){rs.next();return rs.getInt(1);}
        } catch(SQLException ex) { throw new DersException("Gagal menghitung notifikasi: "+ex.getMessage(),ex); }
    }
    public void tandaiDibaca(int id,int userId) throws DersException {
        run(c->{try(PreparedStatement ps=c.prepareStatement("UPDATE notifikasi SET sudah_dibaca=1 WHERE id_notifikasi=? AND id_pengguna=?")){ps.setInt(1,id);ps.setInt(2,userId);ps.executeUpdate();}});
    }
    public void tandaiSemuaDibaca(int userId) throws DersException {
        run(c->{try(PreparedStatement ps=c.prepareStatement("UPDATE notifikasi SET sudah_dibaca=1 WHERE id_pengguna=? AND sudah_dibaca=0")){
            ps.setInt(1,userId); ps.executeUpdate();
        }});
    }
    public void kirimKe(int userId,String message) throws DersException {
        if(userId<=0 || message==null || message.isBlank()) throw new DataTidakValidException("Penerima dan pesan notifikasi wajib diisi.");
        transaksi(c->{notifyUser(c,userId,message); return null;});
    }
    public void kirimKePeran(Peran role,String message) throws DersException {
        if(role==null || message==null || message.isBlank()) throw new DataTidakValidException("Peran dan pesan notifikasi wajib diisi.");
        transaksi(c->{notifyRoles(c,Set.of(role),message); return null;});
    }

    public void simpanPengguna(Pengguna u,String plainPassword,Pengguna actor) throws DersException {
        cekAkses(actor,Peran.ADMIN);
        if(u==null) throw new DataTidakValidException("Pengguna wajib diisi.");
        if(u.getIdPengguna()==0 && (plainPassword==null || plainPassword.isBlank()))
            throw new DataTidakValidException("Password awal wajib diisi.");
        transaksi(c->{
            if(u.getIdPengguna()==0) {
                    try(PreparedStatement ps=c.prepareStatement("INSERT INTO pengguna(nama,username,password_hash,peran,aktif,dibuat_pada,jabatan) VALUES(?,?,?,?,?,?,?)")) {
                    ps.setString(1,u.getNama()); ps.setString(2,u.getUsername()); ps.setString(3,PasswordHasher.hash(plainPassword));
                        ps.setString(4,u.getPeran().name()); ps.setInt(5,u.isAktif()?1:0); ps.setString(6,Database.fmt(waktu.sekarang()));
                        ps.setString(7,u.getJabatan()); ps.executeUpdate();
                }
                    int targetId;
                    try(PreparedStatement ps=c.prepareStatement("SELECT id_pengguna FROM pengguna WHERE lower(username)=lower(?)")) {
                        ps.setString(1,u.getUsername()); try(ResultSet rs=ps.executeQuery()){rs.next();targetId=rs.getInt(1);}
                    }
                    auditLog(c,actor.getIdPengguna(),targetId,"USER_CREATED",
                        "Akun dibuat dengan peran "+u.getPeran().name()+"; password awal ditetapkan",waktu.sekarang());
            } else {
                    Pengguna existing=pengguna(c,u.getIdPengguna());
                    if(existing==null) throw new DataTidakValidException("Pengguna tidak ditemukan.");
                    if(existing.getPeran()==Peran.ADMIN && existing.isAktif()
                        && (u.getPeran()!=Peran.ADMIN || !u.isAktif())
                        && jumlahAdminAktifSelain(c,u.getIdPengguna())==0)
                        throw new DataTidakValidException("Administrator aktif terakhir tidak dapat dinonaktifkan atau diturunkan perannya.");
                    try(PreparedStatement ps=c.prepareStatement("SELECT COUNT(*) FROM pengguna WHERE lower(username)=lower(?) AND id_pengguna<>?")) {
                        ps.setString(1,u.getUsername()); ps.setInt(2,u.getIdPengguna());
                        try(ResultSet rs=ps.executeQuery()){rs.next();if(rs.getInt(1)>0) throw new DataTidakValidException("Username sudah digunakan.");}
                    }
                    try(PreparedStatement ps=c.prepareStatement("UPDATE pengguna SET nama=?,username=?,peran=?,aktif=?,jabatan=? WHERE id_pengguna=?")) {
                        ps.setString(1,u.getNama()); ps.setString(2,u.getUsername()); ps.setString(3,u.getPeran().name());
                        ps.setInt(4,u.isAktif()?1:0); ps.setString(5,u.getJabatan()); ps.setInt(6,u.getIdPengguna());
                        if(ps.executeUpdate()!=1) throw new DataTidakValidException("Pengguna tidak ditemukan.");
                }
                List<String> changes=new ArrayList<>();
                if(!Objects.equals(existing.getNama(),u.getNama())) changes.add("Nama");
                if(!Objects.equals(existing.getUsername(),u.getUsername())) changes.add("Username");
                if(!Objects.equals(existing.getJabatan(),u.getJabatan())) changes.add("Jabatan");
                if(existing.getPeran()!=u.getPeran()) changes.add("Peran: "+existing.getPeran()+" -> "+u.getPeran());
                if(existing.isAktif()!=u.isAktif()) changes.add("Status akun");
                if(!changes.isEmpty())
                        auditLog(c,actor.getIdPengguna(),u.getIdPengguna(),"USER_UPDATED",String.join(", ",changes),waktu.sekarang());
                if(plainPassword!=null && !plainPassword.isBlank()) try(PreparedStatement ps=c.prepareStatement("UPDATE pengguna SET password_hash=? WHERE id_pengguna=?")) {
                    ps.setString(1,PasswordHasher.hash(plainPassword)); ps.setInt(2,u.getIdPengguna()); ps.executeUpdate();
                        auditLog(c,actor.getIdPengguna(),u.getIdPengguna(),"PASSWORD_RESET_BY_ADMIN",
                            "Password direset oleh Admin",waktu.sekarang());
                }
            }
                return null;
        });
    }
    private int jumlahAdminAktifSelain(Connection c,int exceptId) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement(
                "SELECT COUNT(*) FROM pengguna WHERE peran='ADMIN' AND aktif=1 AND id_pengguna<>?")) {
                ps.setInt(1,exceptId); try(ResultSet rs=ps.executeQuery()){rs.next();return rs.getInt(1);}
        }
    }
    public void simpanPetugas(Petugas p,Pengguna actor) throws DersException {
        cekAkses(actor,Peran.ADMIN);
        run(c->{if(p.getId()==0) {
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO petugas(id_pengguna,nama,keahlian,no_telepon,status) VALUES(?,?,?,?,?)")) {
                if(p.getIdPengguna()==null) ps.setNull(1,Types.INTEGER); else ps.setInt(1,p.getIdPengguna());
                ps.setString(2,p.getNama()); ps.setString(3,p.getKeahlian()); ps.setString(4,p.getNoTelepon()); ps.setString(5,p.getStatus().name()); ps.executeUpdate();
            }
        } else try(PreparedStatement ps=c.prepareStatement("UPDATE petugas SET id_pengguna=?,nama=?,keahlian=?,no_telepon=?,status=? WHERE id_petugas=?")) {
            if(p.getIdPengguna()==null) ps.setNull(1,Types.INTEGER); else ps.setInt(1,p.getIdPengguna());
            ps.setString(2,p.getNama()); ps.setString(3,p.getKeahlian()); ps.setString(4,p.getNoTelepon()); ps.setString(5,p.getStatus().name()); ps.setInt(6,p.getId()); ps.executeUpdate();
        }});
    }
    public void simpanPeralatan(Peralatan p,Pengguna actor) throws DersException {
        cekAkses(actor,Peran.ADMIN);
        run(c->{if(p.getId()==0) {
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO peralatan(nama_peralatan,kategori,stok_total,stok_tersedia) VALUES(?,?,?,?)")) {
                ps.setString(1,p.getNama()); ps.setString(2,p.getKategori()); ps.setInt(3,p.getStokTotal()); ps.setInt(4,p.getStokTersedia()); ps.executeUpdate();
            }
        } else try(PreparedStatement ps=c.prepareStatement("UPDATE peralatan SET nama_peralatan=?,kategori=?,stok_total=?,stok_tersedia=? WHERE id_peralatan=?")) {
            ps.setString(1,p.getNama()); ps.setString(2,p.getKategori()); ps.setInt(3,p.getStokTotal()); ps.setInt(4,p.getStokTersedia()); ps.setInt(5,p.getId()); ps.executeUpdate();
        }});
    }
    public void simpanJenis(JenisBencana item,Pengguna actor) throws DersException {
        cekAkses(actor,Peran.ADMIN);
        run(c->{if(item.getIdJenis()==0) try(PreparedStatement ps=c.prepareStatement("INSERT INTO jenis_bencana(nama_jenis) VALUES(?)")) {ps.setString(1,item.getNamaJenis());ps.executeUpdate();}
            else try(PreparedStatement ps=c.prepareStatement("UPDATE jenis_bencana SET nama_jenis=? WHERE id_jenis=?")) {ps.setString(1,item.getNamaJenis());ps.setInt(2,item.getIdJenis());ps.executeUpdate();}});
    }
    public void hapusMaster(String table,int id,Pengguna actor) throws DersException {
        cekAkses(actor,Peran.ADMIN);
        Map<String,String> allow=Map.of("petugas","id_petugas","peralatan","id_peralatan","jenis_bencana","id_jenis","jenis","id_jenis");
        String col=allow.get(table);
        if(col==null) throw new DataTidakValidException("Jenis data master tidak valid.");
        String tableName="jenis".equals(table)?"jenis_bencana":table;
        transaksi(c->{
            String check=switch(tableName) {
                case "petugas" -> "SELECT COUNT(*) FROM alokasi_petugas WHERE id_petugas=?";
                case "peralatan" -> "SELECT COUNT(*) FROM alokasi_peralatan WHERE id_peralatan=?";
                default -> "SELECT COUNT(*) FROM laporan_kejadian WHERE id_jenis=?";
            };
            try(PreparedStatement ps=c.prepareStatement(check)){ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){rs.next();if(rs.getInt(1)>0)throw new DataTidakValidException("Data master yang sudah digunakan tidak dapat dihapus.");}}
            try(PreparedStatement ps=c.prepareStatement("DELETE FROM "+tableName+" WHERE "+col+"=?")){ps.setInt(1,id);ps.executeUpdate();}
            return null;
        });
    }
    public String strategiAktif() throws DersException {
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement("SELECT nilai FROM konfigurasi WHERE kunci='strategi_prioritas'"); ResultSet rs=ps.executeQuery()) { return rs.next()?rs.getString(1):"STANDAR"; }
        catch(SQLException ex) { throw new DersException("Gagal membaca strategi: "+ex.getMessage(),ex); }
    }
    public void ubahStrategi(String value,Pengguna actor) throws DersException {
        cekAkses(actor,Peran.ADMIN);
        if(!"STANDAR".equals(value) && !"BENCANA_BESAR".equals(value)) throw new DataTidakValidException("Strategi tidak dikenal.");
        run(c->{try(PreparedStatement ps=c.prepareStatement("INSERT INTO konfigurasi(kunci,nilai) VALUES('strategi_prioritas',?) ON CONFLICT(kunci) DO UPDATE SET nilai=excluded.nilai")){ps.setString(1,value);ps.executeUpdate();}});
    }
    public Rekap rekap(LocalDateTime from,LocalDateTime until) throws DersException {
        Rekap result=new Rekap();
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement("SELECT k.status,k.prioritas,j.nama_jenis,COUNT(*) jumlah FROM kejadian k JOIN laporan_kejadian l ON l.id_laporan=k.id_laporan JOIN jenis_bencana j ON j.id_jenis=l.id_jenis WHERE l.waktu_lapor>=? AND l.waktu_lapor<=? GROUP BY k.status,k.prioritas,j.nama_jenis")) {
            ps.setString(1,Database.fmt(from)); ps.setString(2,Database.fmt(until));
            try(ResultSet rs=ps.executeQuery()) { while(rs.next()) {
                long n=rs.getLong("jumlah"); StatusKejadian status=StatusKejadian.valueOf(rs.getString("status"));
                result.setStatus(status,result.getPerStatus().getOrDefault(status,0L)+n);
                String p=rs.getString("prioritas");
                if(p!=null) { Prioritas priority=Prioritas.valueOf(p); result.setPrioritas(priority,result.getPerPrioritas().getOrDefault(priority,0L)+n); }
                String type=rs.getString("nama_jenis"); result.setJenis(type,result.getPerJenis().getOrDefault(type,0L)+n);
            }}
            return result;
        } catch(SQLException|IllegalArgumentException ex) { throw new DersException("Gagal membuat rekap: "+ex.getMessage(),ex); }
    }
    public List<Kejadian> tugasPetugas(int userId) throws DersException {
        List<Kejadian> result=new ArrayList<>();
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement("SELECT DISTINCT k.id_kejadian FROM kejadian k JOIN alokasi_petugas a ON a.id_kejadian=k.id_kejadian JOIN petugas p ON p.id_petugas=a.id_petugas WHERE p.id_pengguna=? AND a.waktu_selesai IS NULL AND k.status NOT IN ('SELESAI','DITOLAK') ORDER BY k.id_kejadian DESC")) {
            ps.setInt(1,userId); try(ResultSet rs=ps.executeQuery()){while(rs.next())result.add(kejadian(c,rs.getInt(1)));} return result;
        } catch(SQLException ex) { throw new DersException("Gagal membaca tugas petugas: "+ex.getMessage(),ex); }
    }
    public boolean petugasTertaut(int userId) throws DersException {
        try(Connection c=database.koneksi(); PreparedStatement ps=c.prepareStatement("SELECT EXISTS(SELECT 1 FROM petugas WHERE id_pengguna=?)")) {
            ps.setInt(1,userId);
            try(ResultSet rs=ps.executeQuery()) { return rs.next() && rs.getInt(1)==1; }
        } catch(SQLException ex) { throw new DersException("Gagal memeriksa tautan data petugas: "+ex.getMessage(),ex); }
    }
}
