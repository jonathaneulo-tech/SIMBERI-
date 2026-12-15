# SIMBERI - Sistem Informasi Member Gym atau Fitness

Aplikasi desktop Java Swing + MySQL (JDBC) untuk Apache NetBeans.

## Struktur Proyek

```
SIMBERI/
├── databases/
│   └── simberi_db.sql              -> skrip database + data contoh
├── pom.xml                         -> konfigurasi Maven (driver MySQL otomatis)
├── nbactions.xml                   -> konfigurasi Run di NetBeans
└── src/main/java/com/simberi/
    ├── Main.java                   -> titik awal aplikasi
    ├── config/Koneksi.java         -> koneksi JDBC ke MySQL
    ├── util/                       -> Session, UI (tema), Format, ComboItem
    ├── service/                    -> KeanggotaanService (transaksi & masa aktif), MasterData
    └── view/                       -> LoginFrame, MainFrame, DashboardPanel, BarChart,
                                       MemberPanel, MemberDialog, PaketPanel, PembayaranPanel,
                                       MasaAktifPanel, LaporanPanel, PengaturanPanel, Refreshable
```

## Relasi Tabel (simberi_db)

| Relasi | Jenis | Keterangan |
|---|---|---|
| admin -> transaksi | 1 : N | admin yang mencatat transaksi (SET NULL jika admin dihapus) |
| member -> transaksi | 1 : N | member bisa membayar berkali-kali (CASCADE) |
| paket -> transaksi | 1 : N | paket tidak bisa dihapus jika sudah dipakai (RESTRICT) |
| member -> keanggotaan | 1 : N | riwayat periode masa aktif member (CASCADE) |
| transaksi -> keanggotaan | 1 : 1 | setiap transaksi **Lunas** membuat satu periode masa aktif |

Tabel tambahan `pengaturan_gym` menyimpan informasi profil gym.

## Cara Menjalankan

1. **Import database**: jalankan XAMPP (MySQL), buka phpMyAdmin → tab **Import** → pilih
   `databases/simberi_db.sql` → **Go**. (Atau buka file di MySQL Workbench lalu Execute.)
2. **Buka proyek**: Apache NetBeans → **File → Open Project** → pilih folder `SIMBERI`
   (ikon Maven). NetBeans akan mengunduh driver `mysql-connector-j` otomatis (butuh internet
   saat pertama kali).
3. Jika password MySQL kamu bukan kosong, ubah `PASSWORD` di `config/Koneksi.java`.
4. Klik kanan proyek → **Clean and Build**, lalu **Run** (F6).
5. Login dengan **admin / admin123**.

## Alur Masa Aktif

- Transaksi berstatus **Lunas** otomatis membuat periode keanggotaan.
- Jika member masih aktif, periode baru dimulai sehari setelah masa aktif lama berakhir
  (perpanjangan tidak memotong sisa hari).
- Transaksi **Pending** belum membuat masa aktif; tekan **Tandai Lunas** di menu Pembayaran.
- Status member (Aktif/Tidak Aktif) diperbarui otomatis setiap kali pindah halaman.

## Troubleshooting

| Masalah | Solusi |
|---|---|
| `Communications link failure` | MySQL belum dijalankan di XAMPP |
| `Unknown database 'simberi_db'` | File SQL belum di-import |
| `Access denied for user 'root'` | Sesuaikan USER/PASSWORD di `Koneksi.java` |
| `No suitable driver found` | Klik kanan proyek → Build with Dependencies (pastikan internet aktif) |
| Tombol Run tidak menemukan main class | Klik kanan proyek → Properties → Run → Main Class: `com.simberi.Main` |
