package com.ders.service;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DersException;
import com.ders.model.Pengguna;
import com.ders.repository.JdbcDersRepository;
import com.ders.util.PasswordHasher;

/** Autentikasi akun dan penutupan sesi. */
public class AuthService {
    private final JdbcDersRepository repository;
    private final ProfilService profil;
    public AuthService(JdbcDersRepository repository) {
        this.repository=repository;
        this.profil=new ProfilService(repository);
    }
    public Pengguna login(String username,String password) throws DersException {
        Pengguna user=repository.pengguna(username==null?"":username.trim());
        if(user==null || !user.isAktif() || !PasswordHasher.verifikasi(password,user.getPasswordHash()))
            throw new AutentikasiGagalException("Username atau password salah, atau akun tidak aktif.");
        if(!PasswordHasher.isBcryptHash(user.getPasswordHash())) {
            String upgraded=PasswordHasher.hash(password);
            if(repository.upgradePasswordHash(user.getIdPengguna(),user.getPasswordHash(),upgraded)) user.setPasswordHash(upgraded);
        }
        user.setLoginTerakhir(repository.catatLogin(user.getIdPengguna()));
        return user;
    }
    public ProfilService profil() { return profil; }
    public void logout() { }
}
