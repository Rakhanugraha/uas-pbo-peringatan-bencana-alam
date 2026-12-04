# D05 Disaster Emergency Response System (DERS), Dokumen OOA & OOD

> Dokumen acuan utama untuk coding. Versi ini sudah **diselaraskan dengan prompt pembangunan** (Java 17, Maven, Swing, SQLite, JUnit 5).
> Diagram memakai sintaks PlantUML.
> **Aturan prioritas:** jika ada perbedaan antara dokumen ini dan prompt, **prompt menang**. Bagian 0 merangkum keputusan desain yang menyelesaikan ketidakkonsistenan dokumen asli.

---

## BAGIAN 0: KEPUTUSAN DESAIN (BACA PERTAMA)

Dokumen asli (PDF) menulis MySQL, lapisan controller, dan beberapa istilah yang berbeda dari prompt. Berikut keputusan yang **wajib diikuti** saat coding.

| # | Topik | Dokumen asli | Keputusan implementasi (WAJIB) |
|---|-------|--------------|--------------------------------|
| 1 | Database | MySQL/PostgreSQL | **SQLite** (xerial `sqlite-jdbc`), file `ders.db`, dibuat otomatis + seed saat tabel kosong. Sintaks SQL di Bagian 2e sudah versi SQLite. |
| 2 | Layering | model, repository, service, controller, view | **Tanpa controller.** Alur: `ui` → `service` → `repository`. UI tidak boleh berisi logika bisnis. |
| 3 | Status awal laporan | BR-02 menulis `MENUNGGU_VERIFIKASI` | Pakai **`DILAPORKAN`** (enum `StatusKejadian`). Nilai `MENUNGGU_VERIFIKASI` tidak ada di kode. |
| 4 | Kapan baris `Kejadian` dibuat | Saat verifikasi (sequence 2) | **Saat laporan disimpan**, dalam satu transaksi: insert `laporan_kejadian` + insert `kejadian` (status `DILAPORKAN`, prioritas/skor masih `NULL`) + insert riwayat pertama (status_lama `NULL` → `DILAPORKAN`). Alasannya: DITOLAK dan riwayat (BR-10) butuh `id_kejadian`. Verifikasi hanya meng-UPDATE baris yang sudah ada. |
| 5 | Pelapor | Aktor Pelapor | Pelapor **tidak punya akun**. Form lapor bisa dibuka dari layar login lewat tombol "Lapor Bencana (tanpa login)". Enum `Peran` hanya 6 nilai (tidak ada PELAPOR). |
| 6 | `login()/logout()` di `Pengguna` | Method di entitas | Autentikasi ada di `AuthService`. `Pengguna` hanya entitas abstrak dengan `getHakAkses()` dan `getDaftarMenu()`. |
| 7 | Hierarki Petugas/Peralatan | Kelas terpisah | `abstract class SumberDaya` dengan subclass `Petugas` dan `Peralatan` (lihat 2a). |
| 8 | Hierarki Pengguna | Satu kelas + enum `Peran` | `abstract class Pengguna` dengan 6 subclass. `PenggunaFactory.buat(Peran, ...)` memilih subclass dari kolom `peran`. |
| 9 | Hash password | bcrypt | **BCrypt** (dependency `org.mindrot:jbcrypt:0.4`), atau SHA-256 + salt jika ingin tanpa dependency. Hash seed dibuat **saat runtime** dari `password123`, jangan ditulis statis di SQL. Jar harus dibuat dengan `maven-shade-plugin` (nama hasil `target/ders.jar`, `Main-Class: com.ders.Main`) agar `java -jar` jalan. |
| 10 | Waktu | `TIMESTAMP DEFAULT CURRENT_TIMESTAMP` | Semua waktu diisi **dari Java** lewat `WaktuProvider` (bukan default SQL), supaya simulasi waktu BR-06 bisa dipakai. Disimpan sebagai `TEXT` format `yyyy-MM-dd HH:mm:ss`. |
| 11 | BR-06 TERLAMBAT | Ditandai sistem | **Bukan status baru** di enum. `Kejadian.cekTerlambat(LocalDateTime sekarang)` mengembalikan `true` jika prioritas KRITIS, status masih `TERVERIFIKASI`, dan `sekarang − waktuVerifikasi > 30 menit`. Dashboard menampilkan badge/ikon TERLAMBAT. `WaktuProvider` punya offset yang bisa dimajukan lewat tombol "Majukan Waktu +31 menit". |
| 12 | Peta, ekspor PDF, grafik | Ada di wireframe | **Di luar cakupan wajib.** Ganti peta dengan tabel sebaran lokasi/kejadian. Ekspor opsional ke CSV. Grafik opsional (bar sederhana Java2D). Catat sebagai asumsi di README. |
| 13 | Foto laporan | Unggah foto opsional | Opsional: `JFileChooser` hanya menyimpan **path teks** ke `foto_url`, tanpa menyalin berkas. |
| 14 | Strategi prioritas | Hanya rumus BR-03 | Dua implementasi `StrategiPrioritas`, dipilih lewat tabel `konfigurasi` (kunci `strategi_prioritas`, nilai `STANDAR` atau `BENCANA_BESAR`). Admin bisa mengubahnya lewat menu Pengaturan. |
| 15 | Aggregation lokasi | Relasi `Kejadian`–`LokasiPengungsian` | Tabel `kejadian_pengungsian` dipakai. Pengelola/Koordinator bisa "Tautkan lokasi ke kejadian". Menghapus kejadian menghapus tautan, **bukan** lokasinya. |
| 16 | Hapus lokasi | Activity 2 | Ditolak (`DataTidakValidException`) jika `jumlahPengungsi > 0`. |
| 17 | Notifikasi | Class `Notifikasi.kirim()` | `Pengguna implements Notifiable`. `NotifikasiService` menyimpan ke DB. Penerima: lihat tabel 1f. |
| 18 | Hapus data master | Tidak disebut | Petugas/peralatan/jenis yang sudah dipakai di alokasi/laporan **tidak boleh dihapus** (`DataTidakValidException`). Pengguna cukup dinonaktifkan (`aktif=0`) dan pengguna nonaktif tidak bisa login. |

---

## BAGIAN 1: OBJECT-ORIENTED ANALYSIS (OOA)

### 1a. Permasalahan dan Tujuan

**Permasalahan**
1. Laporan bencana masuk lewat banyak kanal (telepon, WhatsApp, media sosial), sehingga tercecer dan tidak terdokumentasi.
2. Tidak ada penentuan prioritas yang seragam, sehingga kejadian parah bisa terlambat ditangani.
3. Alokasi petugas dan peralatan manual, rawan tumpang tindih atau ada kejadian tanpa bantuan.
4. Informasi lokasi pengungsian dan kapasitasnya tidak terpusat.
5. Status penanganan tidak bisa dipantau real-time oleh koordinator maupun pimpinan.

**Tujuan**
1. Memusatkan pencatatan laporan bencana dalam satu sistem.
2. Menentukan prioritas secara terukur (RENDAH, SEDANG, TINGGI, KRITIS).
3. Mengalokasikan petugas dan peralatan tanpa konflik ketersediaan.
4. Mengelola lokasi pengungsian beserta kapasitas dan jumlah pengungsi.
5. Memantau status penanganan sampai selesai, lengkap dengan riwayat.

### 1b. Aktor dan Aturan Bisnis

| Aktor | Peran di kode | Deskripsi |
|-------|---------------|-----------|
| Pelapor | (tanpa akun) | Warga/relawan yang melapor lewat form publik |
| Operator | `OPERATOR` | Memverifikasi/menolak laporan, menentukan prioritas |
| Koordinator Lapangan | `KOORDINATOR` | Alokasi petugas & peralatan, update status |
| Petugas Lapangan | `PETUGAS` | Menerima penugasan, update progres/status kejadian yang ditugaskan padanya |
| Pengelola Pengungsian | `PENGELOLA` | CRUD lokasi pengungsian, update jumlah pengungsi |
| Administrator | `ADMIN` | CRUD data master (pengguna, petugas, peralatan, jenis bencana), pengaturan strategi prioritas |
| Pimpinan | `PIMPINAN` | Dashboard dan rekapitulasi |

**Aturan bisnis (diimplementasikan di `service`, bukan di UI)**

| Kode | Aturan | Catatan implementasi |
|------|--------|----------------------|
| BR-01 | Laporan wajib: jenis bencana, alamat **atau** koordinat, deskripsi, waktu kejadian | Kurang dari itu → `DataTidakValidException`. Nama pelapor wajib. Korban ≥ 0. Waktu kejadian tidak boleh di masa depan. |
| BR-02 | Laporan baru berstatus `DILAPORKAN`, harus diverifikasi Operator sebelum ditangani | Alokasi ditolak jika status bukan `TERVERIFIKASI`/`DALAM_PENANGANAN`. |
| BR-03 | Skor = (korban × 3) + (kerusakan 1–5 × 2) + (ancaman ? 5 : 0). 0–9 RENDAH, 10–19 SEDANG, 20–29 TINGGI, ≥30 KRITIS | `PrioritasStandar`. Kerusakan harus 1–5. |
| BR-04 | Petugas hanya bisa dialokasikan jika `TERSEDIA` | Selain itu → `SumberDayaTidakTersediaException`. |
| BR-05 | Peralatan hanya bisa dialokasikan jika `stokTersedia >= jumlah` | Jumlah harus > 0. Stok kurang → `SumberDayaTidakTersediaException`. |
| BR-06 | KRITIS yang belum ditangani > 30 menit sejak verifikasi ditandai TERLAMBAT | `cekTerlambat()`, lihat keputusan #11. |
| BR-07 | Alur satu arah: `DILAPORKAN → TERVERIFIKASI → DALAM_PENANGANAN → SELESAI`. `DITOLAK` hanya dari `DILAPORKAN`. Tidak boleh mundur atau loncat | Pelanggaran → `StatusTidakValidException`. Tabel transisi sah: lihat 1f. |
| BR-08 | `jumlahPengungsi` ≤ kapasitas | Pelanggaran → `KapasitasPenuhException`. Nilai negatif → `DataTidakValidException`. Kapasitas baru tidak boleh < jumlah pengungsi saat ini. |
| BR-09 | Saat `SELESAI`, petugas kembali `TERSEDIA` dan stok peralatan dikembalikan otomatis | Dalam transaksi yang sama dengan perubahan status. Isi `waktu_selesai` dan `waktu_kembali`. |
| BR-10 | Setiap perubahan status dicatat di riwayat (siapa, kapan, status lama, status baru, catatan) | Termasuk pembuatan laporan (siapa = `NULL` untuk pelapor publik) dan penolakan (catatan = alasan). |
| NFR-05 | Alokasi atomik | `setAutoCommit(false)`, `commit`/`rollback`. Satu `Connection` dipakai bersama oleh semua repository dalam satu transaksi. |

### 1c. Kebutuhan Sistem

**Fungsional → fitur prompt**

| Kode | Kebutuhan | Fitur prompt | Layar UI |
|------|-----------|--------------|----------|
| FR-01 | Login/logout per peran | 1 | `LoginFrame`, `MainFrame` |
| FR-02 | Pelapor membuat laporan | 2 | `FormLaporanDialog` |
| FR-03 | Operator verifikasi/tolak | 3 | `LaporanMasukPanel` |
| FR-04 | Hitung & tetapkan prioritas | 3 | (service) |
| FR-05, FR-06 | Alokasi petugas & peralatan | 4 | `AlokasiDialog` |
| FR-07, FR-08 | CRUD lokasi + update pengungsi | 5 | `LokasiPengungsianPanel` |
| FR-09 | Update status + riwayat | 6 | `UpdateStatusPanel` |
| FR-10, FR-11 | Dashboard + riwayat | 7 | `DashboardPanel` |
| FR-12 | Data master (Admin) | 8 | `DataMasterPanel` |
| FR-13 | Rekapitulasi per periode | 9 | `RekapPanel` |
| (tambahan) | Notifikasi | 10 | `NotifikasiPanel` |
| (tambahan) | Simulasi | 11 | tombol di `DashboardPanel` |

**Nonfungsional yang berlaku untuk aplikasi desktop ini**

| Kode | Kebutuhan | Penerapan |
|------|-----------|-----------|
| NFR-02 | Password di-hash, RBAC | BCrypt, menu dan aksi dibatasi `getHakAkses()` dan dicek lagi di service |
| NFR-04 | Form < 2 menit | Form ringkas, validasi inline |
| NFR-05 | Alokasi atomik | Transaksi JDBC |
| NFR-01, NFR-03 | Kinerja 100 pengguna, ketersediaan 99%, mobile | **Tidak berlaku** untuk aplikasi desktop tunggal, catat sebagai di luar cakupan di README |

### 1d. Use Case

```plantuml
@startuml
left to right direction
actor Pelapor
actor Operator
actor "Koordinator Lapangan" as Koor
actor "Petugas Lapangan" as Petugas
actor "Pengelola Pengungsian" as Pengelola
actor Administrator as Admin
actor Pimpinan

rectangle "Disaster Emergency Response System" {
  usecase UC01 as "Login"
  usecase UC02 as "Buat Laporan Kejadian"
  usecase UC03 as "Verifikasi / Tolak Laporan"
  usecase UC04 as "Tentukan Prioritas"
  usecase UC05 as "Alokasikan Petugas"
  usecase UC06 as "Alokasikan Peralatan"
  usecase UC07 as "Kelola Lokasi Pengungsian"
  usecase UC08 as "Update Jumlah Pengungsi"
  usecase UC09 as "Update Status Penanganan"
  usecase UC10 as "Pantau Dashboard"
  usecase UC11 as "Kelola Data Master"
  usecase UC12 as "Lihat Rekapitulasi"
  usecase UC13 as "Lihat Notifikasi"
  usecase UC14 as "Simulasi Kejadian"
}
Pelapor --> UC02
Operator --> UC03
Operator --> UC10
Koor --> UC05
Koor --> UC06
Koor --> UC09
Koor --> UC10
Petugas --> UC09
Pengelola --> UC07
Pengelola --> UC08
Admin --> UC11
Pimpinan --> UC10
Pimpinan --> UC12
Operator --> UC13
Koor --> UC13
Petugas --> UC13
UC10 ..> UC14 : <<extend>>
UC03 ..> UC04 : <<include>>
UC05 ..> UC01 : <<include>>
UC03 ..> UC01 : <<include>>
UC06 ..> UC05 : <<extend>>
@enduml
```

Catatan: UC02 tidak memerlukan login (include UC01 tidak berlaku untuknya).

**Skenario 1: Buat Laporan (UC02)**

| Elemen | Isi |
|--------|-----|
| Aktor | Pelapor |
| Prasyarat | Aplikasi terbuka di layar login |
| Pascakondisi | Laporan + Kejadian tersimpan (status `DILAPORKAN`), riwayat pertama tercatat, notifikasi terkirim ke **semua Operator aktif** |

| # | Aktor | Sistem |
|---|-------|--------|
| 1 | Klik "Lapor Bencana (tanpa login)" | Menampilkan form |
| 2 | Isi jenis, nama pelapor, telepon, alamat/koordinat, waktu kejadian, jumlah korban, deskripsi, foto (opsional) | — |
| 3 | Klik Kirim | Validasi BR-01. Jika gagal: tampil pesan, kembali ke langkah 2 |
| 4 | — | Simpan (satu transaksi), buat kode unik `DRS-####`, status `DILAPORKAN` |
| 5 | — | Tampilkan kode laporan sebagai bukti |

**Skenario 2: Verifikasi/Tolak (UC03 + UC04)**

| # | Aktor (Operator) | Sistem |
|---|------------------|--------|
| 1 | Buka "Laporan Masuk" | Tampilkan laporan status `DILAPORKAN` |
| 2 | Pilih laporan | Tampilkan detail |
| 3 | Isi kerusakan (1–5) + centang ancaman susulan, klik **Verifikasi** | Hitung skor memakai strategi aktif (BR-03) |
| 4 | — | Set prioritas/skor/operator/`waktuVerifikasi`, status `TERVERIFIKASI`, catat riwayat |
| 5 | — | Notifikasi ke semua Koordinator |

Alternatif: di langkah 3 Operator klik **Tolak** dan wajib mengisi alasan. Status menjadi `DITOLAK`, alasan disimpan di `alasan_tolak` dan di catatan riwayat.

**Skenario 3: Alokasi (UC05 + UC06)**

| # | Aktor (Koordinator) | Sistem |
|---|---------------------|--------|
| 1 | Pilih kejadian `TERVERIFIKASI` (atau `DALAM_PENANGANAN` untuk tambahan) dari daftar terurut prioritas | Tampilkan detail |
| 2 | Klik "Alokasi Sumber Daya" | Tampilkan petugas `TERSEDIA` dan peralatan + stok tersedia |
| 3 | Centang petugas, isi jumlah peralatan, klik Simpan | Mulai transaksi, validasi BR-04 dan BR-05 |
| 4 | — | Insert alokasi, petugas → `BERTUGAS`, stok berkurang |
| 5 | — | Jika status `TERVERIFIKASI` → `DALAM_PENANGANAN` + riwayat. Commit |
| 6 | — | Notifikasi ke pengguna yang terkait petugas (jika petugas punya `id_pengguna`) |

Alternatif: petugas tidak tersedia atau stok kurang → **rollback total** (tidak ada perubahan sebagian), tampilkan pesan dari exception, Koordinator memilih ulang.

**Skenario 4: Update Status (UC09)**

| # | Aktor | Sistem |
|---|-------|--------|
| 1 | Buka kejadian (Petugas: hanya kejadian yang ia ditugaskan) | Tampilkan detail + riwayat |
| 2 | Pilih status baru + catatan | Validasi urutan BR-07 |
| 3 | — | Simpan status, catat riwayat. Jika `SELESAI`: petugas `TERSEDIA`, stok peralatan kembali, isi `waktu_selesai`/`waktu_kembali` (BR-09), semuanya satu transaksi |

### 1e. Kelas Konseptual

| Kelas | Tanggung jawab |
|-------|----------------|
| Pengguna | Akun login dengan peran |
| LaporanKejadian | Laporan awal dari pelapor |
| Kejadian | Kejadian yang ditangani (prioritas, status) |
| JenisBencana | Master jenis bencana |
| SumberDaya (abstrak) | Generalisasi petugas & peralatan |
| Petugas, Peralatan | Sumber daya penanganan |
| AlokasiPetugas, AlokasiPeralatan | Penugasan ke kejadian |
| LokasiPengungsian | Tempat pengungsian + kapasitas |
| RiwayatStatus | Catatan perubahan status |
| Notifikasi | Pesan ke pengguna |

### 1f. Tabel Pendukung

**Transisi status sah (BR-07)**

| Dari \ Ke | TERVERIFIKASI | DALAM_PENANGANAN | SELESAI | DITOLAK |
|-----------|:---:|:---:|:---:|:---:|
| DILAPORKAN | ✔ (Operator) | ✘ | ✘ | ✔ (Operator) |
| TERVERIFIKASI | — | ✔ (via alokasi, atau manual jika sudah ada alokasi petugas) | ✘ | ✘ |
| DALAM_PENANGANAN | ✘ | — | ✔ | ✘ |
| SELESAI, DITOLAK | ✘ | ✘ | ✘ | ✘ (status akhir) |

Transisi yang sama (mis. `SELESAI → SELESAI`) juga ditolak. Semua transisi yang tidak ✔ melempar `StatusTidakValidException`.

**Penerima notifikasi**

| Peristiwa | Penerima |
|-----------|----------|
| Laporan baru | Semua `OPERATOR` aktif |
| Laporan terverifikasi | Semua `KOORDINATOR` aktif |
| Penugasan petugas | Pengguna yang `id_pengguna`-nya tertaut ke petugas |
| Kejadian SELESAI | Semua `KOORDINATOR` dan `PIMPINAN` aktif |

---

## BAGIAN 2: OBJECT-ORIENTED DESIGN (OOD)

### 2a & 2b. Design Class Diagram

Semua atribut **private**. Akses lewat getter/setter dan setter memvalidasi. Waktu memakai `java.time.LocalDateTime`.

```plantuml
@startuml
skinparam classAttributeIconSize 0

enum StatusKejadian { DILAPORKAN
 TERVERIFIKASI
 DALAM_PENANGANAN
 SELESAI
 DITOLAK }
enum Prioritas { RENDAH
 SEDANG
 TINGGI
 KRITIS }
enum StatusPetugas { TERSEDIA
 BERTUGAS
 NONAKTIF }
enum Peran { ADMIN
 OPERATOR
 KOORDINATOR
 PETUGAS
 PENGELOLA
 PIMPINAN }

interface Notifiable { + kirimNotifikasi(pesan : String) : void }
interface StrategiPrioritas {
  + hitung(korban : int, kerusakan : int, ancaman : boolean) : Prioritas
  + hitungSkor(korban : int, kerusakan : int, ancaman : boolean) : int
  + getNama() : String
}
interface "Repository<T, ID>" as Repository {
  + simpan(entitas : T) : T
  + cariById(id : ID) : Optional<T>
  + semua() : List<T>
  + ubah(entitas : T) : void
  + hapus(id : ID) : void
}

abstract class Pengguna implements Notifiable {
  - idPengguna : int
  - nama : String
  - username : String
  - passwordHash : String
  - aktif : boolean
  - notifikasi : List<Notifikasi>
  + {abstract} getPeran() : Peran
  + {abstract} getHakAkses() : Set<String>
  + {abstract} getDaftarMenu() : List<String>
  + kirimNotifikasi(pesan : String) : void
}
class Admin
class Operator
class KoordinatorLapangan
class PetugasLapangan
class PengelolaPengungsian
class Pimpinan
Pengguna <|-- Admin
Pengguna <|-- Operator
Pengguna <|-- KoordinatorLapangan
Pengguna <|-- PetugasLapangan
Pengguna <|-- PengelolaPengungsian
Pengguna <|-- Pimpinan

abstract class SumberDaya {
  - id : int
  - nama : String
  + {abstract} isTersedia() : boolean
  + {abstract} alokasikan(jumlah : int) : void
  + {abstract} lepaskan(jumlah : int) : void
}
class Petugas {
  - keahlian : String
  - noTelepon : String
  - status : StatusPetugas
  - idPengguna : Integer
}
class Peralatan {
  - kategori : String
  - stokTotal : int
  - stokTersedia : int
  + cekStok(jumlah : int) : boolean
}
SumberDaya <|-- Petugas
SumberDaya <|-- Peralatan

class JenisBencana { - idJenis : int
 - namaJenis : String }

class LaporanKejadian {
  - idLaporan : int
  - kodeLaporan : String
  - jenisBencana : JenisBencana
  - namaPelapor : String
  - noTelepon : String
  - alamat : String
  - latitude : Double
  - longitude : Double
  - deskripsi : String
  - jumlahKorban : int
  - fotoUrl : String
  - waktuKejadian : LocalDateTime
  - waktuLapor : LocalDateTime
  + validasiInput() : void
}

class Kejadian {
  - idKejadian : int
  - laporan : LaporanKejadian
  - idOperator : Integer
  - tingkatKerusakan : Integer
  - adaAncamanSusulan : boolean
  - skorPrioritas : Integer
  - prioritas : Prioritas
  - status : StatusKejadian
  - alasanTolak : String
  - waktuVerifikasi : LocalDateTime
  - waktuSelesai : LocalDateTime
  - riwayat : List<RiwayatStatus>
  - alokasiPetugas : List<AlokasiPetugas>
  - alokasiPeralatan : List<AlokasiPeralatan>
  - lokasiPengungsian : List<LokasiPengungsian>
  + cekTerlambat(sekarang : LocalDateTime) : boolean
  + getWaktuLapor() : LocalDateTime
}
class AlokasiPetugas { - idAlokasi : int
 - petugas : Petugas
 - waktuTugas : LocalDateTime
 - waktuSelesai : LocalDateTime }
class AlokasiPeralatan { - idAlokasi : int
 - peralatan : Peralatan
 - jumlah : int
 - waktuAlokasi : LocalDateTime
 - waktuKembali : LocalDateTime }
class RiwayatStatus { - idRiwayat : int
 - idPengguna : Integer
 - statusLama : StatusKejadian
 - statusBaru : StatusKejadian
 - catatan : String
 - waktu : LocalDateTime }
class LokasiPengungsian {
  - idLokasi : int
  - nama : String
  - alamat : String
  - latitude : Double
  - longitude : Double
  - kapasitas : int
  - jumlahPengungsi : int
  - kontak : String
  + sisaKapasitas() : int
}
class Notifikasi { - idNotifikasi : int
 - pesan : String
 - sudahDibaca : boolean
 - waktu : LocalDateTime }

JenisBencana "1" --> "0..*" LaporanKejadian
LaporanKejadian "1" --> "1" Kejadian : menjadi
Kejadian "1" *-- "1..*" RiwayatStatus : komposisi
Kejadian "1" *-- "0..*" AlokasiPetugas : komposisi
Kejadian "1" *-- "0..*" AlokasiPeralatan : komposisi
Kejadian "0..*" o-- "0..*" LokasiPengungsian : agregasi
Petugas "1" --> "0..*" AlokasiPetugas
Peralatan "1" --> "0..*" AlokasiPeralatan
Pengguna "1" --> "0..*" Notifikasi : asosiasi
@enduml
```

**Kelas service, strategy, util (tanpa diagram)**

| Package | Kelas | Tanggung jawab utama |
|---------|-------|----------------------|
| strategy | `StrategiPrioritas`, `PrioritasStandar` (BR-03), `PrioritasBencanaBesar` (korban × 5, kerusakan × 2, ancaman +5, ambang sama), `StrategiFactory` | Perhitungan prioritas, dipilih dari `konfigurasi` |
| service | `AuthService` | `login(username, password)` → `Pengguna`, jika salah/nonaktif `AutentikasiGagalException`. Cek BCrypt. |
| service | `LaporanService` | `buatLaporan(...)` (BR-01, simpan + kejadian + riwayat + notifikasi), `cari(String)`, `cari(Prioritas)` (overloading) |
| service | `KejadianService` | `verifikasi(idKejadian, kerusakan, ancaman, operator)`, `tolak(...)`, `ubahStatus(idKejadian, statusBaru, pengguna, catatan)`, `antreanPrioritas()` → `PriorityQueue<Kejadian>`, `daftarTerlambat()`, `tautkanLokasi(...)` |
| service | `PenangananService` | `alokasikan(idKejadian, List<Integer> idPetugas, Map<Integer,Integer> peralatanJumlah, pengguna)`, transaksi atomik. `selesaikan(...)` dipanggil dari `KejadianService.ubahStatus` pada status SELESAI. |
| service | `PengungsianService` | CRUD lokasi, `updateJumlahPengungsi(idLokasi, jumlah)` (BR-08) |
| service | `MasterDataService` | CRUD pengguna, petugas, peralatan, jenis bencana (Admin) |
| service | `RekapService` | `rekap(dari, sampai)` → `Rekap` (EnumMap per prioritas dan per status, `Map<String,Long>` per jenis, Stream API) |
| service | `NotifikasiService` | `kirimKe(idPengguna, pesan)`, `kirimKePeran(peran, pesan)`, `daftar(idPengguna)`, `tandaiDibaca(id)`, `jumlahBelumDibaca(idPengguna)` |
| service | `SimulasiService` | Membuat N kejadian acak (prioritas beragam), lewat jalur service normal |
| util | `Database` | Membuka koneksi (URL bisa dikonfigurasi, `PRAGMA foreign_keys=ON`), membuat skema, seed jika kosong, `inTransaction(...)` helper |
| util | `PasswordHasher`, `Validator`, `WaktuProvider` | Hash/verifikasi, validasi input, waktu sekarang + offset simulasi |
| model | `PenggunaFactory` | Membuat subclass `Pengguna` dari `Peran` |
| exception | `DersException` (checked, extends `Exception`) | Induk semua. Dipakai juga untuk membungkus `SQLException`. |

**Hak akses dan menu per peran (polimorfisme; setiap subclass harus berbeda)**

| Subclass | `getHakAkses()` (string konstanta) | `getDaftarMenu()` |
|----------|-------------------------------------|-------------------|
| Admin | `MASTER_KELOLA`, `PENGATURAN_UBAH` | Data Master, Pengaturan, Notifikasi |
| Operator | `LAPORAN_LIHAT`, `LAPORAN_VERIFIKASI`, `DASHBOARD_LIHAT` | Dashboard, Laporan Masuk, Notifikasi |
| KoordinatorLapangan | `DASHBOARD_LIHAT`, `ALOKASI_KELOLA`, `STATUS_UBAH`, `LOKASI_TAUTKAN` | Dashboard, Alokasi Sumber Daya, Update Status, Notifikasi |
| PetugasLapangan | `STATUS_UBAH_TUGAS_SENDIRI` | Tugas Saya, Update Status, Notifikasi |
| PengelolaPengungsian | `LOKASI_KELOLA`, `PENGUNGSI_UBAH`, `LOKASI_TAUTKAN` | Lokasi Pengungsian, Notifikasi |
| Pimpinan | `DASHBOARD_LIHAT`, `REKAP_LIHAT` | Dashboard, Rekapitulasi, Notifikasi |

`MainFrame` membangun tab dari `getDaftarMenu()`. Service tetap memeriksa hak akses sebelum aksi sensitif, dan melempar `AutentikasiGagalException` jika tidak berhak.

### 2c. Sequence Diagram (disesuaikan: UI → Service → Repository)

**Sequence 1: Buat Laporan**
```plantuml
@startuml
actor Pelapor
participant "FormLaporanDialog" as UI
participant LaporanService as S
participant LaporanKejadian as L
participant "LaporanRepository" as LR
participant "KejadianRepository" as KR
participant NotifikasiService as N
database DB

Pelapor -> UI : isi form & klik Kirim
UI -> S : buatLaporan(data)
S -> L : new LaporanKejadian(data)
S -> L : validasiInput()
alt data tidak valid
  L --> S : DataTidakValidException
  S --> UI : exception
  UI --> Pelapor : JOptionPane error
else data valid
  S -> DB : BEGIN
  S -> LR : simpan(laporan, conn)
  S -> KR : simpan(kejadian DILAPORKAN, conn)
  S -> KR : simpanRiwayat(null -> DILAPORKAN, conn)
  S -> DB : COMMIT
  S -> N : kirimKePeran(OPERATOR, pesan)
  S --> UI : kodeLaporan
  UI --> Pelapor : tampilkan kode
end
@enduml
```

**Sequence 2: Verifikasi dan Prioritas**
```plantuml
@startuml
actor Operator
participant "LaporanMasukPanel" as UI
participant KejadianService as S
participant StrategiPrioritas as SP
participant KejadianRepository as R
participant NotifikasiService as N
database DB

Operator -> UI : pilih laporan, isi kerusakan & ancaman
UI -> S : verifikasi(idKejadian, kerusakan, ancaman, operator)
S -> S : validasi status (DILAPORKAN -> TERVERIFIKASI)
S -> SP : hitung(korban, kerusakan, ancaman)
SP --> S : prioritas
S -> DB : BEGIN
S -> R : update kejadian (skor, prioritas, waktuVerifikasi, status)
S -> R : simpanRiwayat(DILAPORKAN -> TERVERIFIKASI)
S -> DB : COMMIT
S -> N : kirimKePeran(KOORDINATOR, pesan)
S --> UI : Kejadian
UI --> Operator : tampilkan prioritas
@enduml
```

**Sequence 3: Alokasi (atomik)**
```plantuml
@startuml
actor Koordinator
participant "AlokasiDialog" as UI
participant PenangananService as S
participant PetugasRepository as PR
participant PeralatanRepository as ER
participant KejadianRepository as KR
database DB

Koordinator -> UI : pilih petugas, peralatan, jumlah
UI -> S : alokasikan(idKejadian, idPetugas, peralatan, pengguna)
S -> DB : BEGIN (autoCommit=false)
loop setiap petugas
  S -> PR : cari(id, conn)
  alt status bukan TERSEDIA
    S -> DB : ROLLBACK
    S --> UI : SumberDayaTidakTersediaException
  else tersedia
    S -> PR : insert alokasi_petugas + status BERTUGAS
  end
end
loop setiap peralatan
  S -> ER : cari(id, conn)
  alt stok kurang
    S -> DB : ROLLBACK
    S --> UI : SumberDayaTidakTersediaException
  else cukup
    S -> ER : insert alokasi_peralatan + kurangi stok
  end
end
S -> KR : status DALAM_PENANGANAN + riwayat (jika masih TERVERIFIKASI)
S -> DB : COMMIT
S --> UI : sukses
@enduml
```

**Sequence 4: Update status SELESAI**
```plantuml
@startuml
actor Petugas
participant "UpdateStatusPanel" as UI
participant KejadianService as S
database DB

Petugas -> UI : pilih SELESAI + catatan
UI -> S : ubahStatus(idKejadian, SELESAI, pengguna, catatan)
S -> S : validasi transisi (BR-07) & hak akses
S -> DB : BEGIN
S -> DB : UPDATE kejadian (status, waktu_selesai), INSERT riwayat_status
S -> DB : UPDATE alokasi_petugas.waktu_selesai, petugas.status = TERSEDIA
S -> DB : UPDATE alokasi_peralatan.waktu_kembali, peralatan.stok_tersedia += jumlah
S -> DB : COMMIT
S --> UI : sukses
@enduml
```

### 2c. Activity Diagram

**Activity 1: Proses penanganan sampai selesai**
```plantuml
@startuml
start
:Pelapor mengirim laporan;
:Sistem menyimpan, status DILAPORKAN;
:Operator memeriksa laporan;
if (Laporan valid?) then (ya)
  :Hitung skor, tentukan prioritas;
  :Status TERVERIFIKASI;
  :Koordinator memilih petugas dan peralatan;
  if (Sumber daya tersedia?) then (ya)
    :Simpan alokasi (transaksi);
    :Status DALAM_PENANGANAN;
    :Petugas menangani dan update progres;
    :Status SELESAI;
    :Bebaskan petugas dan peralatan;
  else (tidak)
    :Rollback, tampilkan pesan, pilih ulang;
    stop
  endif
else (tidak)
  :Status DITOLAK dengan alasan;
  stop
endif
stop
@enduml
```

**Activity 2: Pengelolaan lokasi pengungsian**
```plantuml
@startuml
start
:Pengelola login;
:Pilih menu Lokasi Pengungsian;
switch (Aksi?)
case (Tambah/Ubah)
  :Isi nama, alamat, koordinat, kapasitas;
  :Validasi input;
  :Simpan lokasi;
case (Update pengungsi)
  :Pilih lokasi, input jumlah;
  if (jumlah <= kapasitas?) then (ya)
    :Simpan jumlah;
  else (tidak)
    :Tampilkan pesan kapasitas penuh;
  endif
case (Hapus)
  :Pilih lokasi;
  if (Masih ada pengungsi?) then (ya)
    :Tolak penghapusan;
  else (tidak)
    :Hapus lokasi;
  endif
endswitch
:Tampilkan daftar terbaru;
stop
@enduml
```

### 2d. Perancangan Antarmuka (Swing)

| # | Layar | Pengguna | Komponen utama |
|---|-------|----------|----------------|
| 1 | `LoginFrame` | Semua | username, password, tombol Masuk, tombol "Lapor Bencana (tanpa login)" |
| 2 | `FormLaporanDialog` | Pelapor | combo jenis, nama, telepon, alamat, lat/lng (opsional), waktu kejadian (tanggal + jam, validasi format), jumlah korban, deskripsi, foto (opsional), Kirim |
| 3 | `LaporanMasukPanel` | Operator | JTable laporan DILAPORKAN (kode, jenis, lokasi, waktu), detail, input kerusakan 1–5, checkbox ancaman, tombol Verifikasi dan Tolak (dialog alasan) |
| 4 | `AlokasiDialog` | Koordinator | ringkasan kejadian, daftar petugas TERSEDIA (checkbox), daftar peralatan (spinner jumlah, tampil stok), Simpan |
| 5 | `UpdateStatusPanel` | Petugas, Koordinator | status saat ini, combo status berikutnya yang sah, catatan, tabel riwayat |
| 6 | `LokasiPengungsianPanel` | Pengelola | tabel (kapasitas, terisi, sisa), Tambah/Ubah/Hapus/Update Jumlah, Tautkan ke Kejadian |
| 7 | `DashboardPanel` | Operator, Koordinator, Pimpinan | kartu jumlah per status, tabel terurut prioritas (badge warna), filter status/prioritas/jenis + cari, tombol **Simulasi** dan **Majukan Waktu +31 menit**, penanda TERLAMBAT, tabel sebaran lokasi pengungsian (pengganti peta) |
| 8 | `DataMasterPanel` | Admin | sub-tab CRUD pengguna (reset password, aktif/nonaktif), petugas, peralatan, jenis bencana |
| 9 | `RekapPanel` | Pimpinan | filter periode, tabel ringkasan per jenis/prioritas/status, (opsional) ekspor CSV/grafik |
| 10 | `NotifikasiPanel` | Semua peran login | daftar pesan, penanda belum dibaca (bold/ikon), tombol Tandai Dibaca; jumlah belum dibaca tampil di header |
| 11 | `PengaturanPanel` | Admin | pilih strategi prioritas (STANDAR / BENCANA_BESAR) |

**Warna badge prioritas:** KRITIS merah, TINGGI oranye, SEDANG kuning, RENDAH hijau. `DILAPORKAN` yang belum berprioritas tampil abu-abu.

```
+--------------------------------------------------------------------------+
| DERS Dashboard         [Notifikasi (3)]  [Simulasi] [+31 mnt] [Nama|Keluar]|
+--------------------------------------------------------------------------+
| [Dilaporkan: 1] [Terverifikasi: 1] [Penanganan: 1] [Selesai: 0] [Ditolak: 1]|
+--------------------------------------------------------------------------+
| Filter: [Prioritas v] [Jenis v] [Status v] [Cari...]                     |
+--------------------------------------------------------------------------+
| Kode     | Jenis  | Lokasi | Prioritas | Status       | Terlambat | Aksi   |
| DRS-0003 | Gempa  | ...    | KRITIS    | Penanganan   |           | Detail |
| DRS-0001 | Banjir | ...    | TINGGI    | Terverifikasi|           | Alokasi|
+--------------------------------------------------------------------------+
| Sebaran lokasi pengungsian (tabel: nama, kapasitas, terisi, sisa)        |
+--------------------------------------------------------------------------+
```

### 2e. Perancangan Penyimpanan Data (SQLite)

Mekanisme: SQLite via JDBC + pola Repository. Aturan koneksi: jalankan `PRAGMA foreign_keys = ON;` pada **setiap** koneksi baru. Transaksi dengan `setAutoCommit(false)`. Tabel dibuat dengan `CREATE TABLE IF NOT EXISTS`. Seed dijalankan jika tabel `pengguna` kosong.

**ERD**
```plantuml
@startuml
entity pengguna
entity jenis_bencana
entity laporan_kejadian
entity kejadian
entity petugas
entity peralatan
entity alokasi_petugas
entity alokasi_peralatan
entity lokasi_pengungsian
entity kejadian_pengungsian
entity riwayat_status
entity notifikasi
entity konfigurasi

jenis_bencana ||--o{ laporan_kejadian
laporan_kejadian ||--|| kejadian
kejadian ||--o{ alokasi_petugas
petugas ||--o{ alokasi_petugas
kejadian ||--o{ alokasi_peralatan
peralatan ||--o{ alokasi_peralatan
kejadian ||--o{ kejadian_pengungsian
lokasi_pengungsian ||--o{ kejadian_pengungsian
kejadian ||--|{ riwayat_status
pengguna ||--o{ riwayat_status
pengguna ||--o{ notifikasi
pengguna ||--o| petugas
@enduml
```

**Skema SQL (SQLite)**
```sql
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS pengguna (
  id_pengguna   INTEGER PRIMARY KEY AUTOINCREMENT,
  nama          TEXT NOT NULL,
  username      TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  peran         TEXT NOT NULL CHECK (peran IN
                ('ADMIN','OPERATOR','KOORDINATOR','PETUGAS','PENGELOLA','PIMPINAN')),
  aktif         INTEGER NOT NULL DEFAULT 1 CHECK (aktif IN (0,1)),
  dibuat_pada   TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS jenis_bencana (
  id_jenis   INTEGER PRIMARY KEY AUTOINCREMENT,
  nama_jenis TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS laporan_kejadian (
  id_laporan     INTEGER PRIMARY KEY AUTOINCREMENT,
  kode_laporan   TEXT NOT NULL UNIQUE,
  id_jenis       INTEGER NOT NULL,
  nama_pelapor   TEXT NOT NULL,
  no_telepon     TEXT,
  alamat         TEXT,
  latitude       REAL,
  longitude      REAL,
  deskripsi      TEXT NOT NULL,
  jumlah_korban  INTEGER NOT NULL DEFAULT 0 CHECK (jumlah_korban >= 0),
  foto_url       TEXT,
  waktu_kejadian TEXT NOT NULL,
  waktu_lapor    TEXT NOT NULL,
  FOREIGN KEY (id_jenis) REFERENCES jenis_bencana(id_jenis),
  CHECK (alamat IS NOT NULL OR (latitude IS NOT NULL AND longitude IS NOT NULL))
);

CREATE TABLE IF NOT EXISTS kejadian (
  id_kejadian         INTEGER PRIMARY KEY AUTOINCREMENT,
  id_laporan          INTEGER NOT NULL UNIQUE,
  id_operator         INTEGER,
  tingkat_kerusakan   INTEGER CHECK (tingkat_kerusakan IS NULL OR tingkat_kerusakan BETWEEN 1 AND 5),
  ada_ancaman_susulan INTEGER NOT NULL DEFAULT 0 CHECK (ada_ancaman_susulan IN (0,1)),
  skor_prioritas      INTEGER,
  prioritas           TEXT CHECK (prioritas IS NULL OR prioritas IN ('RENDAH','SEDANG','TINGGI','KRITIS')),
  status              TEXT NOT NULL DEFAULT 'DILAPORKAN' CHECK (status IN
                      ('DILAPORKAN','TERVERIFIKASI','DALAM_PENANGANAN','SELESAI','DITOLAK')),
  alasan_tolak        TEXT,
  waktu_verifikasi    TEXT,
  waktu_selesai       TEXT,
  FOREIGN KEY (id_laporan)  REFERENCES laporan_kejadian(id_laporan),
  FOREIGN KEY (id_operator) REFERENCES pengguna(id_pengguna)
);

CREATE TABLE IF NOT EXISTS petugas (
  id_petugas  INTEGER PRIMARY KEY AUTOINCREMENT,
  id_pengguna INTEGER,
  nama        TEXT NOT NULL,
  keahlian    TEXT,
  no_telepon  TEXT,
  status      TEXT NOT NULL DEFAULT 'TERSEDIA' CHECK (status IN ('TERSEDIA','BERTUGAS','NONAKTIF')),
  FOREIGN KEY (id_pengguna) REFERENCES pengguna(id_pengguna)
);

CREATE TABLE IF NOT EXISTS peralatan (
  id_peralatan   INTEGER PRIMARY KEY AUTOINCREMENT,
  nama_peralatan TEXT NOT NULL,
  kategori       TEXT,
  stok_total     INTEGER NOT NULL,
  stok_tersedia  INTEGER NOT NULL,
  CHECK (stok_tersedia >= 0 AND stok_tersedia <= stok_total)
);

CREATE TABLE IF NOT EXISTS alokasi_petugas (
  id_alokasi    INTEGER PRIMARY KEY AUTOINCREMENT,
  id_kejadian   INTEGER NOT NULL,
  id_petugas    INTEGER NOT NULL,
  waktu_tugas   TEXT NOT NULL,
  waktu_selesai TEXT,
  FOREIGN KEY (id_kejadian) REFERENCES kejadian(id_kejadian) ON DELETE CASCADE,
  FOREIGN KEY (id_petugas)  REFERENCES petugas(id_petugas)
);
-- satu petugas hanya boleh punya satu tugas aktif (BR-04, pengaman tambahan di level DB)
CREATE UNIQUE INDEX IF NOT EXISTS uq_petugas_aktif
  ON alokasi_petugas(id_petugas) WHERE waktu_selesai IS NULL;

CREATE TABLE IF NOT EXISTS alokasi_peralatan (
  id_alokasi    INTEGER PRIMARY KEY AUTOINCREMENT,
  id_kejadian   INTEGER NOT NULL,
  id_peralatan  INTEGER NOT NULL,
  jumlah        INTEGER NOT NULL CHECK (jumlah > 0),
  waktu_alokasi TEXT NOT NULL,
  waktu_kembali TEXT,
  FOREIGN KEY (id_kejadian)  REFERENCES kejadian(id_kejadian) ON DELETE CASCADE,
  FOREIGN KEY (id_peralatan) REFERENCES peralatan(id_peralatan)
);

CREATE TABLE IF NOT EXISTS lokasi_pengungsian (
  id_lokasi        INTEGER PRIMARY KEY AUTOINCREMENT,
  nama             TEXT NOT NULL,
  alamat           TEXT NOT NULL,
  latitude         REAL,
  longitude        REAL,
  kapasitas        INTEGER NOT NULL CHECK (kapasitas > 0),
  jumlah_pengungsi INTEGER NOT NULL DEFAULT 0,
  kontak           TEXT,
  CHECK (jumlah_pengungsi >= 0 AND jumlah_pengungsi <= kapasitas)
);

-- Aggregation: lokasi tetap ada walau kejadian dihapus
CREATE TABLE IF NOT EXISTS kejadian_pengungsian (
  id_kejadian INTEGER NOT NULL,
  id_lokasi   INTEGER NOT NULL,
  PRIMARY KEY (id_kejadian, id_lokasi),
  FOREIGN KEY (id_kejadian) REFERENCES kejadian(id_kejadian) ON DELETE CASCADE,
  FOREIGN KEY (id_lokasi)   REFERENCES lokasi_pengungsian(id_lokasi)
);

CREATE TABLE IF NOT EXISTS riwayat_status (
  id_riwayat  INTEGER PRIMARY KEY AUTOINCREMENT,
  id_kejadian INTEGER NOT NULL,
  id_pengguna INTEGER,            -- NULL = pelapor publik / sistem
  status_lama TEXT,               -- NULL pada riwayat pertama
  status_baru TEXT NOT NULL,
  catatan     TEXT,
  waktu       TEXT NOT NULL,
  FOREIGN KEY (id_kejadian) REFERENCES kejadian(id_kejadian) ON DELETE CASCADE,
  FOREIGN KEY (id_pengguna) REFERENCES pengguna(id_pengguna)
);

CREATE TABLE IF NOT EXISTS notifikasi (
  id_notifikasi INTEGER PRIMARY KEY AUTOINCREMENT,
  id_pengguna   INTEGER NOT NULL,
  pesan         TEXT NOT NULL,
  sudah_dibaca  INTEGER NOT NULL DEFAULT 0 CHECK (sudah_dibaca IN (0,1)),
  waktu         TEXT NOT NULL,
  FOREIGN KEY (id_pengguna) REFERENCES pengguna(id_pengguna)
);

CREATE TABLE IF NOT EXISTS konfigurasi (
  kunci TEXT PRIMARY KEY,
  nilai TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_kejadian_status ON kejadian(status, prioritas);
CREATE INDEX IF NOT EXISTS idx_petugas_status  ON petugas(status);
CREATE INDEX IF NOT EXISTS idx_notifikasi_user ON notifikasi(id_pengguna, sudah_dibaca);
```

**Catatan pemetaan untuk coding**
- Kode laporan: `DRS-` + nomor 4 digit (`String.format("DRS-%04d", n)`), `n` = nomor terbesar yang ada + 1 (di dalam transaksi).
- Waktu: `DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")` lewat `WaktuProvider`.
- Enum disimpan sebagai `name()` string, boolean sebagai 0/1.
- Repository memiliki overload yang menerima `Connection` (untuk transaksi) dan versi tanpa `Connection` (membuka sendiri dengan try-with-resources).
- `Kejadian` dimuat lengkap (riwayat, alokasi, lokasi) oleh `KejadianRepository.cariLengkap(id)`.
- **Pengujian:** `Database` menerima URL JDBC. Gunakan file sementara (`@TempDir`) atau `jdbc:sqlite:file:<nama>?mode=memory&cache=shared`. Jangan memakai `jdbc:sqlite::memory:` dengan koneksi baru tiap panggilan, karena tiap koneksi mendapat database kosong yang berbeda. Test **tidak boleh** menyentuh `ders.db`.

---

## DATA AWAL (SEED), otomatis jika tabel kosong

Semua waktu seed dihitung **relatif terhadap `WaktuProvider.sekarang()`** saat seed dijalankan, agar demo selalu masuk akal.

### Jenis bencana
| id | nama_jenis |
|----|------------|
| 1 | Banjir |
| 2 | Gempa Bumi |
| 3 | Tanah Longsor |
| 4 | Kebakaran |
| 5 | Angin Puting Beliung |
| 6 | Letusan Gunung Api |

### Pengguna (password awal semua: `password123`, di-hash saat seed)
| id | nama | username | peran |
|----|------|----------|-------|
| 1 | Admin Sistem | admin | ADMIN |
| 2 | Rina Operator | rina | OPERATOR |
| 3 | Budi Koordinator | budi | KOORDINATOR |
| 4 | Agus Petugas | agus | PETUGAS |
| 5 | Siti Pengelola | siti | PENGELOLA |
| 6 | Pak Direktur | direktur | PIMPINAN |

### Petugas
| id | nama | keahlian | status | id_pengguna |
|----|------|----------|--------|-------------|
| 1 | Agus Salim | SAR | TERSEDIA | 4 (agus) |
| 2 | Dewi Lestari | Medis | TERSEDIA | — |
| 3 | Rudi Hartono | Pemadam | TERSEDIA | — |
| 4 | Eko Prasetyo | Logistik | BERTUGAS | — (sedang bertugas di DRS-0003) |
| 5 | Maya Sari | Dapur Umum | TERSEDIA | — |

### Peralatan
| id | nama_peralatan | kategori | stok_total | stok_tersedia |
|----|----------------|----------|-----------|---------------|
| 1 | Perahu Karet | Evakuasi | 5 | 5 |
| 2 | Ambulans | Medis | 3 | 2 |
| 3 | Tenda Darurat | Logistik | 50 | 50 |
| 4 | Genset | Listrik | 8 | 6 |
| 5 | Mobil Pemadam | Pemadam | 2 | 2 |

(Stok sudah konsisten dengan alokasi aktif DRS-0003 di bawah: 1 ambulans dan 2 genset sedang dipakai.)

### Lokasi pengungsian
| id | nama | alamat | kapasitas | jumlah_pengungsi |
|----|------|--------|-----------|------------------|
| 1 | GOR Kecamatan A | Jl. Merdeka No. 1 | 300 | 120 |
| 2 | Balai Desa B | Jl. Raya Desa B | 100 | 0 |
| 3 | SDN 2 Kecamatan C | Jl. Pendidikan No. 5 | 150 | 150 |

Lokasi 3 sengaja penuh untuk demo `KapasitasPenuhException`. Tautan awal `kejadian_pengungsian`: DRS-0001 → lokasi 1, DRS-0003 → lokasi 3.

### Konfigurasi
| kunci | nilai |
|-------|-------|
| strategi_prioritas | STANDAR |

### Laporan contoh (4 laporan, berbagai status)

| Kode | Jenis | Pelapor | Alamat | Deskripsi | Korban | Waktu kejadian | Kerusakan | Ancaman | Skor | Prioritas | Status | Verifikasi | Riwayat |
|------|-------|---------|--------|-----------|-------|----------------|-----------|---------|------|-----------|--------|------------|---------|
| DRS-0001 | Banjir (1) | Hendra | Kampung Cikalang RT 03, Kec. A | Banjir setinggi 1,5 meter merendam 80 rumah | 4 | sekarang − 2 jam | 4 | ya | **25** | TINGGI | TERVERIFIKASI | oleh rina, sekarang − 20 mnt | (baru) → DILAPORKAN → TERVERIFIKASI |
| DRS-0002 | Kebakaran (4) | Lilis | Pasar Induk Blok C, Kec. B | Kebakaran kios pasar, api belum padam | 2 | sekarang − 30 mnt | — | — | — | — | DILAPORKAN | — | (baru) → DILAPORKAN |
| DRS-0003 | Gempa Bumi (2) | Yanto | Desa Sukamaju, Kec. C | Gempa kuat, bangunan sekolah runtuh | 8 | sekarang − 5 jam | 5 | ya | **39** | KRITIS | DALAM_PENANGANAN | oleh rina, sekarang − 4 jam | … → TERVERIFIKASI → DALAM_PENANGANAN (oleh budi) |
| DRS-0004 | Tanah Longsor (3) | Anonim | Bukit Sari, Kec. D | Longsor kecil di kebun, tidak ada dampak | 0 | sekarang − 1 hari | — | — | — | — | DITOLAK | alasan: "Laporan duplikat/tidak berdampak" | (baru) → DILAPORKAN → DITOLAK (oleh rina) |

Alokasi aktif DRS-0003: petugas 4 (Eko Prasetyo), Ambulans × 1, Genset × 2.

Perhitungan DRS-0001 (contoh dokumen): (4 × 3) + (4 × 2) + 5 = **25 → TINGGI**.
Perhitungan DRS-0003: (8 × 3) + (5 × 2) + 5 = **39 → KRITIS**.

Demo TERLAMBAT: buat/simulasikan kejadian KRITIS lalu verifikasi, klik "Majukan Waktu +31 menit". Kejadian yang masih `TERVERIFIKASI` akan ditandai TERLAMBAT.

### Pseudocode hitung prioritas (BR-03)
```
function hitung(korban, kerusakan, ancaman):
    skor = (korban * 3) + (kerusakan * 2) + (ancaman ? 5 : 0)
    if skor >= 30: return KRITIS
    if skor >= 20: return TINGGI
    if skor >= 10: return SEDANG
    return RENDAH
```
`PrioritasBencanaBesar`: sama, tetapi `skor = (korban * 5) + (kerusakan * 2) + (ancaman ? 5 : 0)`.

---

## PENGUJIAN: spesifikasi data uji (JUnit 5)

Semua test service memakai database sementara (lihat catatan 2e) yang di-seed ulang di `@BeforeEach`. Contoh data merujuk ke seed di atas.

| # | Nama method (saran) | Kondisi awal | Aksi | Hasil yang diharapkan |
|---|---------------------|--------------|------|------------------------|
| 1 | `hitungPrioritas_skor25_harusTinggi` | `PrioritasStandar` | `hitung(4, 4, true)` | `TINGGI` (skor 25) |
| 2 | `hitungPrioritas_skorDiAtas30_harusKritis` | `PrioritasStandar` | `hitung(8, 5, true)` | `KRITIS` (skor 39). Tambahkan batas: skor 30 → KRITIS, 29 → TINGGI, 9 → RENDAH, 10 → SEDANG |
| 3 | `buatLaporan_tanpaFieldWajib_lemparDataTidakValid` | — | `buatLaporan` dengan deskripsi kosong (atau jenis null, atau tanpa alamat dan koordinat) | `DataTidakValidException`, tidak ada baris baru di DB |
| 4 | `verifikasi_ubahStatusTerverifikasi_danCatatRiwayat` | DRS-0002 (DILAPORKAN) | `verifikasi(id, 3, false, rina)` | status `TERVERIFIKASI`, prioritas terisi, `waktuVerifikasi` terisi, riwayat bertambah 1 dengan DILAPORKAN → TERVERIFIKASI |
| 5 | `tolak_laporan_ubahStatusDitolak` | DRS-0002 | `tolak(id, "duplikat", rina)` | status `DITOLAK`, `alasanTolak` terisi, riwayat tercatat |
| 6 | `alokasiPetugas_sudahBertugas_lemparSumberDayaTidakTersedia` | DRS-0001 TERVERIFIKASI, petugas 4 BERTUGAS | alokasi petugas 4 | `SumberDayaTidakTersediaException` |
| 7 | `alokasiPeralatan_melebihiStok_rollback` | DRS-0001 TERVERIFIKASI | alokasi petugas 1 **dan** Mobil Pemadam × 99 | `SumberDayaTidakTersediaException`; setelah itu petugas 1 masih `TERSEDIA`, tidak ada baris alokasi, stok tidak berubah, status kejadian tetap TERVERIFIKASI |
| 8 | `updatePengungsi_melebihiKapasitas_lemparKapasitasPenuh` | lokasi 2 (kapasitas 100) | `updateJumlahPengungsi(2, 101)` | `KapasitasPenuhException`, jumlah tetap 0 |
| 9 | `ubahStatus_mundur_lemparStatusTidakValid` | kejadian SELESAI (buat lewat alur normal) | ubah ke `DALAM_PENANGANAN` | `StatusTidakValidException` |
| 10 | `selesai_kembalikanPetugasDanStok` | DRS-0003 (DALAM_PENANGANAN, petugas 4, ambulans × 1, genset × 2) | `ubahStatus(SELESAI)` | petugas 4 `TERSEDIA`, stok ambulans 3, genset 8, `waktuSelesai` terisi, riwayat bertambah |
| 11 | `login_passwordSalah_lemparAutentikasiGagal` | user `rina` | `login("rina","salah")` | `AutentikasiGagalException`. Tambahan: login benar mengembalikan `Operator` |
| 12 | `daftarMenu_tiapSubclass_berbeda` | 6 objek `Pengguna` dari `PenggunaFactory` | bandingkan `getDaftarMenu()` dan `getHakAkses()` | keenam daftar menu berbeda satu sama lain; tiap objek bertipe subclass yang sesuai |
| 13 | `priorityQueue_urutKritisDulu_lalu_waktuAwal` | objek `Kejadian` in-memory: TINGGI (t1), KRITIS (t3), KRITIS (t2), RENDAH (t0), DILAPORKAN tanpa prioritas | masukkan ke `PriorityQueue` dengan comparator `KejadianComparator` | `poll()` berurutan: KRITIS(t2), KRITIS(t3), TINGGI, RENDAH, lalu yang tanpa prioritas. Komparator: prioritas turun, lalu `getWaktuLapor()` naik, prioritas `null` paling akhir |

Test tambahan yang disarankan: `cekTerlambat` (KRITIS terverifikasi 31 menit lalu → true, 29 menit → false, bukan KRITIS → false); hash password tidak sama dengan plaintext; `PrioritasBencanaBesar` memberi skor lebih tinggi untuk korban yang sama.

---

## STRUKTUR PROYEK (acuan)

```
ders/
├── pom.xml                       (Java 17, sqlite-jdbc, jbcrypt, junit-jupiter, maven-shade-plugin → target/ders.jar)
├── README.md
├── docs/OOA_OOD.md               (dokumen ini)
└── src/
    ├── main/java/com/ders/
    │   ├── Main.java
    │   ├── model/       Pengguna, Admin, Operator, KoordinatorLapangan, PetugasLapangan,
    │   │                PengelolaPengungsian, Pimpinan, PenggunaFactory, SumberDaya, Petugas, Peralatan,
    │   │                JenisBencana, LaporanKejadian, Kejadian, KejadianComparator, AlokasiPetugas,
    │   │                AlokasiPeralatan, LokasiPengungsian, RiwayatStatus, Notifikasi, Rekap,
    │   │                Notifiable, StatusKejadian, Prioritas, StatusPetugas, Peran
    │   ├── exception/   DersException, DataTidakValidException, AutentikasiGagalException,
    │   │                SumberDayaTidakTersediaException, KapasitasPenuhException, StatusTidakValidException
    │   ├── repository/  Repository<T,ID>, + *Repository (interface) dan Jdbc*Repository (implementasi)
    │   ├── service/     AuthService, LaporanService, KejadianService, PenangananService,
    │   │                PengungsianService, MasterDataService, RekapService, NotifikasiService, SimulasiService
    │   ├── strategy/    StrategiPrioritas, PrioritasStandar, PrioritasBencanaBesar, StrategiFactory
    │   ├── ui/          LoginFrame, MainFrame, FormLaporanDialog, LaporanMasukPanel, AlokasiDialog,
    │   │                UpdateStatusPanel, LokasiPengungsianPanel, DashboardPanel, DataMasterPanel,
    │   │                RekapPanel, NotifikasiPanel, PengaturanPanel, PrioritasBadgeRenderer
    │   └── util/        Database, PasswordHasher, Validator, WaktuProvider
    └── test/java/com/ders/   test service, strategy, model (13 skenario di atas)
```

**Pemetaan konsep PBO → lokasi kode (untuk komentar `// [PBO: ...]` dan README)**

| Konsep | Lokasi |
|--------|--------|
| Encapsulation | Semua entitas di `model` (atribut private, setter validasi) |
| Abstraction | `Pengguna`, `SumberDaya`, `StrategiPrioritas`, `Notifiable`, `Repository<T,ID>` |
| Inheritance | `Pengguna` → 6 subclass. `SumberDaya` → `Petugas`, `Peralatan` |
| Polymorphism | `getDaftarMenu()`/`getHakAkses()`, `StrategiPrioritas` (2 implementasi), overloading `cari(String)`/`cari(Prioritas)` di `LaporanService` serta overload constructor |
| Class/Object/Constructor | constructor default + berparameter, `toString`, `equals`/`hashCode` di semua entitas |
| Composition | `Kejadian` ↔ `RiwayatStatus`, `AlokasiPetugas`, `AlokasiPeralatan` |
| Aggregation | `Kejadian` → `LokasiPengungsian` (`kejadian_pengungsian`) |
| Association | `LaporanKejadian` → `JenisBencana`, `Pengguna` → `Notifikasi` |
| Exception Handling | 5 exception turunan `DersException`, try-with-resources di repository, `JOptionPane` di UI |
| Collection | `ArrayList`, `HashMap`, `EnumMap` (`Rekap`, dashboard), `PriorityQueue` + `Comparator` (`KejadianService.antreanPrioritas`), Stream API (filter dan rekap) |
