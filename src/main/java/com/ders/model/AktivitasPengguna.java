package com.ders.model;

import java.time.LocalDateTime;

/** Aktivitas audit yang ditampilkan pada halaman profil. */
public record AktivitasPengguna(String aksi,String detail,LocalDateTime waktu) { }
