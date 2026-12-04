package com.ders.model;

/** Factory untuk memetakan peran database ke kelas pengguna polimorfik. */
public final class PenggunaFactory {
    private PenggunaFactory() { }
    public static Pengguna buat(Peran role, int id, String nama, String username, String hash, boolean aktif) {
        // [PBO: Polymorphism] Referensi Pengguna menjalankan perilaku subclass terpilih.
        return switch (role) {
            case ADMIN -> new Admin(id,nama,username,hash,aktif);
            case OPERATOR -> new Operator(id,nama,username,hash,aktif);
            case KOORDINATOR -> new KoordinatorLapangan(id,nama,username,hash,aktif);
            case PETUGAS -> new PetugasLapangan(id,nama,username,hash,aktif);
            case PENGELOLA -> new PengelolaPengungsian(id,nama,username,hash,aktif);
            case PIMPINAN -> new Pimpinan(id,nama,username,hash,aktif);
        };
    }
}
