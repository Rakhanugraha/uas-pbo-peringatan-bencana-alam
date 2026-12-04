package com.ders.model;

/** Kontrak objek yang menerima pesan notifikasi. */
public interface Notifiable {
    void kirimNotifikasi(String pesan);
}
