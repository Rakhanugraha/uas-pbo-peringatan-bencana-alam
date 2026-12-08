# DERS — Disaster Emergency Response System

Aplikasi desktop Java untuk pencatatan laporan bencana, verifikasi, alokasi sumber daya, pemantauan, pengungsian, notifikasi, dan rekapitulasi.

## Menjalankan aplikasi

Persyaratan: JDK 25 dan Maven 3.8+.

```powershell
mvn clean package
java -jar target\ders.jar
```

Database SQLite `ders.db` dibuat pada direktori kerja saat aplikasi pertama kali dijalankan. Skema dan seed data dipasang otomatis bila belum ada pengguna. Lokasi database dapat diganti dengan properti `-Dders.db.url`, misalnya `java -Dders.db.url=jdbc:sqlite:demo.db -jar target\ders.jar`.

### Akun demo

Semua akun menggunakan password awal `password123`.

| Username | Peran |
|---|---|
| `admin` | Administrator |
| `rina` | Operator |
| `budi` | Koordinator |
| `agus` | Petugas lapangan |
| `siti` | Pengelola pengungsian |
| `direktur` | Pimpinan |

Pelapor dapat membuat laporan dari tombol **Lapor Bencana (tanpa login)**. Untuk demo penanganan, login sebagai Operator, verifikasi laporan, lalu login sebagai Koordinator untuk mengalokasikan personel/peralatan.

## Fitur

- Login/logout dan tab yang ditentukan oleh peran.
- Form laporan publik, verifikasi/penolakan dengan prioritas, dan riwayat status.
- Dashboard berfilter, urutan prioritas, indikator kejadian terlambat, simulasi laporan, dan pemajuan waktu demo.
- Alokasi petugas/peralatan atomik; saat kejadian selesai, semua sumber daya dikembalikan dalam transaksi.
- CRUD lokasi pengungsian, jumlah penghuni, dan tautan lokasi-kejadian.
- CRUD data master (akun dinonaktifkan, bukan dihapus), strategi prioritas, serta notifikasi.
- Rekap per tanggal menurut jenis bencana, prioritas, dan status.

## Pengujian

```powershell
mvn test
```

JUnit memakai database SQLite sementara dan tidak membaca atau mengubah `ders.db`. Pengujian mencakup rumus prioritas, validasi laporan, verifikasi/penolakan, rollback alokasi, kapasitas pengungsian, transisi status, pengembalian sumber daya, autentikasi, menu polimorfik, antrean prioritas, dan keterlambatan BR-06.

## Penerapan konsep PBO

| Konsep | Implementasi |
|---|---|
| Encapsulation | Atribut privat dan validasi setter pada entitas `model`. |
| Abstraction | `Pengguna`, `SumberDaya`, `StrategiPrioritas`, `Notifiable`, dan `Repository<T, ID>`. |
| Inheritance | `Pengguna` dengan enam peran; `SumberDaya` dengan `Petugas` dan `Peralatan`. |
| Polymorphism | Menu/hak akses per pengguna, `PrioritasStandar` dan `PrioritasBencanaBesar`, serta overload pencarian laporan. |
| Composition / aggregation / association | Riwayat dan alokasi pada `Kejadian`; referensi lokasi pengungsian; laporan ke jenis bencana dan pengguna ke notifikasi. |
| Exception handling | `DersException` dan turunannya, penanganan pesan di UI, serta try-with-resources JDBC. |
| Collections | `ArrayList` untuk relasi, `HashMap` untuk pemetaan jenis, `EnumMap` untuk rekap, `PriorityQueue` + `Comparator` untuk antrean, dan Stream API untuk filter. |

## Struktur

- `com.ders.model`, `exception`, `repository`, `service`, `strategy`, `ui`, dan `util`: domain dan lapisan aplikasi.
- `com.ders.Main`: bootstrap SQLite dan Swing.
- `docs/OOA_OOD.md`: dokumen analisis dan desain acuan.

## Asumsi dan batasan demo

- Aplikasi ditujukan untuk demonstrasi desktop satu pengguna/perangkat; kebutuhan mobile, ketersediaan 99%, dan pemakaian serentak skala besar tidak dicakup.
- Peta diganti tabel kejadian/lokasi; ekspor PDF dan grafik khusus tidak disertakan.
- Foto laporan bersifat opsional; aplikasi hanya menyimpan path berkas di kolom `foto_url`, tidak menyalin lampiran.
- Strategi prioritas awal adalah `STANDAR`. Strategi `BENCANA_BESAR` menaikkan bobot korban, dengan ambang kategori yang sama.
- Semua waktu yang dipakai layanan mengacu pada `WaktuProvider`; tombol dashboard memajukan waktu demo 31 menit.
- Baris lokasi yang masih berpenghuni atau sudah tertaut pada kejadian tidak dapat dihapus. Data petugas/peralatan/jenis yang pernah digunakan juga tidak dapat dihapus; akun cukup dinonaktifkan.

## Kelompok

Kelompok 21 — Kelas C (D05 Disaster Emergency Response System)

- Rakha Fauzan Nugraha — 257006111083
- Gemmy Dwirismariyan Hagi — 257006111074
- Nathanael Firla Putra Lumbantobing — 257006111075


test
