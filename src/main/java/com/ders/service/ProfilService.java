package com.ders.service;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DataTidakValidException;
import com.ders.exception.DersException;
import com.ders.model.Pengguna;
import com.ders.model.Peran;
import com.ders.model.AktivitasPengguna;
import com.ders.repository.JdbcDersRepository;
import com.ders.util.PasswordHasher;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/** Aturan perubahan profil dan keamanan akun. */
public class ProfilService {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9][0-9\\s().-]*$");
    private final JdbcDersRepository repository;

    public ProfilService(JdbcDersRepository repository) { this.repository=repository; }

    public Pengguna muat(Pengguna actor) throws DersException {
        return currentActive(actor);
    }

    public List<AktivitasPengguna> aktivitasTerakhir(Pengguna actor) throws DersException {
        Pengguna current=currentActive(actor);
        return repository.aktivitasPengguna(current.getIdPengguna(),8);
    }

    public void simpanProfil(Pengguna actor,String nama,String username,String jabatan,
                             String email,String noTelepon,String unitInstansi) throws DersException {
        Pengguna current=currentActive(actor);
        String normalizedName=nama==null?"":nama.trim();
        String normalizedUsername=username==null?"":username.trim();
        String normalizedJob=jabatan==null?"":jabatan.trim();
        String normalizedEmail=email==null?"":email.trim();
        String normalizedPhone=noTelepon==null?"":noTelepon.trim();
        String normalizedUnit=unitInstansi==null?"":unitInstansi.trim();
        if(normalizedName.isEmpty()) throw new DataTidakValidException("Nama lengkap wajib diisi.");
        if(normalizedUsername.length()<4 || normalizedUsername.chars().anyMatch(Character::isWhitespace))
            throw new DataTidakValidException("Username minimal 4 karakter dan tidak boleh mengandung spasi.");
        if(repository.usernameDipakai(normalizedUsername,current.getIdPengguna()))
            throw new DataTidakValidException("Username sudah digunakan.");
        if(!normalizedEmail.isEmpty() && !EMAIL.matcher(normalizedEmail).matches())
            throw new DataTidakValidException("Format email tidak valid.");
        if(!validPhone(normalizedPhone))
            throw new DataTidakValidException("Format nomor telepon tidak valid.");
        if(current.getPeran()!=Peran.ADMIN && !Objects.equals(current.getJabatan(),normalizedJob))
            throw new AutentikasiGagalException("Hanya Admin yang dapat mengubah jabatan.");

        Pengguna updated=repository.simpanProfil(current.getIdPengguna(),normalizedName,normalizedUsername,
            normalizedJob,normalizedEmail,normalizedPhone,normalizedUnit);
        actor.setNama(updated.getNama());
        actor.setUsername(updated.getUsername());
        actor.setJabatan(updated.getJabatan());
        actor.setEmail(updated.getEmail());
        actor.setNoTelepon(updated.getNoTelepon());
        actor.setUnitInstansi(updated.getUnitInstansi());
        actor.setDibuatPada(updated.getDibuatPada());
        actor.setLoginTerakhir(updated.getLoginTerakhir());
    }

    public void gantiPassword(Pengguna actor,String passwordLama,String passwordBaru,
                              String konfirmasi) throws DersException {
        Pengguna current=currentActive(actor);
        if(passwordLama==null || passwordLama.isEmpty()
            || !PasswordHasher.verifikasi(passwordLama,current.getPasswordHash()))
            throw new DataTidakValidException("Password lama tidak sesuai.");
        if(passwordBaru==null || passwordBaru.length()<8)
            throw new DataTidakValidException("Password baru minimal 8 karakter.");
        if(PasswordHasher.verifikasi(passwordBaru,current.getPasswordHash()))
            throw new DataTidakValidException("Password baru harus berbeda dari password lama.");
        if(!Objects.equals(passwordBaru,konfirmasi))
            throw new DataTidakValidException("Konfirmasi password baru tidak sama.");
        String newHash=PasswordHasher.hash(passwordBaru);
        if(!repository.ubahPasswordHash(current.getIdPengguna(),current.getPasswordHash(),newHash))
            throw new AutentikasiGagalException("Password berubah pada sesi lain. Silakan masuk kembali.");
        actor.setPasswordHash(newHash);
    }

    private Pengguna currentActive(Pengguna actor) throws DersException {
        if(actor==null || actor.getIdPengguna()<=0)
            throw new AutentikasiGagalException("Sesi pengguna tidak valid.");
        Pengguna current=repository.pengguna(actor.getIdPengguna());
        if(current==null || !current.isAktif() || current.getPeran()!=actor.getPeran())
            throw new AutentikasiGagalException("Sesi tidak aktif atau hak akses telah berubah.");
        return current;
    }

    private boolean validPhone(String value) {
        if(value.isEmpty()) return true;
        long digits=value.chars().filter(Character::isDigit).count();
        return PHONE.matcher(value).matches() && digits>=8 && digits<=15;
    }
}
