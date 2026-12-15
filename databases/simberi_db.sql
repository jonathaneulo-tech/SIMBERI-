-- =====================================================================
-- SIMBERI - Sistem Informasi Member Gym atau Fitness
-- Database : simberi_db
--
-- RELASI ANTAR TABEL
-- admin       1 --- N transaksi    (admin yang mencatat transaksi)
-- member      1 --- N transaksi    (satu member bisa membayar berkali-kali)
-- paket       1 --- N transaksi    (satu paket dipakai di banyak transaksi)
-- member      1 --- N keanggotaan  (riwayat periode masa aktif member)
-- transaksi   1 --- 1 keanggotaan  (setiap transaksi LUNAS menghasilkan
--                                   satu periode masa aktif)
-- pengaturan_gym berdiri sendiri (informasi profil gym, 1 baris)
--
-- Aturan hapus:
-- - Hapus member  -> transaksi & keanggotaannya ikut terhapus (CASCADE)
-- - Hapus paket   -> ditolak jika paket sudah dipakai (RESTRICT)
-- - Hapus admin   -> id_admin di transaksi menjadi NULL (SET NULL)
-- - Hapus transaksi -> keanggotaan terkait ikut terhapus (CASCADE)
-- =====================================================================

DROP DATABASE IF EXISTS simberi_db;
CREATE DATABASE simberi_db CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE simberi_db;

CREATE TABLE admin (
    id_admin    INT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    password    CHAR(64)     NOT NULL,
    nama_admin  VARCHAR(100) NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE pengaturan_gym (
    id        INT PRIMARY KEY,
    nama_gym  VARCHAR(100) NOT NULL,
    alamat    VARCHAR(255),
    telepon   VARCHAR(20),
    email     VARCHAR(100)
) ENGINE=InnoDB;

CREATE TABLE member (
    id_member       VARCHAR(10)  PRIMARY KEY,
    nama_lengkap    VARCHAR(100) NOT NULL,
    jenis_kelamin   ENUM('Laki-laki','Perempuan') NOT NULL,
    tanggal_lahir   DATE         NOT NULL,
    no_telepon      VARCHAR(15)  NOT NULL,
    alamat          VARCHAR(255) NOT NULL,
    tanggal_daftar  DATE         NOT NULL,
    status          ENUM('Aktif','Tidak Aktif') NOT NULL DEFAULT 'Tidak Aktif'
) ENGINE=InnoDB;

CREATE TABLE paket (
    id_paket      INT AUTO_INCREMENT PRIMARY KEY,
    nama_paket    VARCHAR(50)   NOT NULL UNIQUE,
    durasi_bulan  INT           NOT NULL,
    harga         DECIMAL(12,2) NOT NULL,
    deskripsi     VARCHAR(255),
    CONSTRAINT chk_durasi CHECK (durasi_bulan > 0),
    CONSTRAINT chk_harga  CHECK (harga >= 0)
) ENGINE=InnoDB;

CREATE TABLE transaksi (
    no_transaksi       VARCHAR(20)   PRIMARY KEY,
    id_member          VARCHAR(10)   NOT NULL,
    id_paket           INT           NOT NULL,
    id_admin           INT           NULL,
    tanggal_bayar      DATE          NOT NULL,
    total              DECIMAL(12,2) NOT NULL,
    metode_pembayaran  ENUM('Tunai','Transfer Bank','QRIS','Kartu Debit') NOT NULL,
    status             ENUM('Lunas','Pending','Batal') NOT NULL DEFAULT 'Lunas',
    CONSTRAINT fk_transaksi_member FOREIGN KEY (id_member) REFERENCES member(id_member)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_transaksi_paket FOREIGN KEY (id_paket) REFERENCES paket(id_paket)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_transaksi_admin FOREIGN KEY (id_admin) REFERENCES admin(id_admin)
        ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE keanggotaan (
    id_keanggotaan    INT AUTO_INCREMENT PRIMARY KEY,
    id_member         VARCHAR(10) NOT NULL,
    no_transaksi      VARCHAR(20) NOT NULL UNIQUE,
    tanggal_mulai     DATE        NOT NULL,
    tanggal_berakhir  DATE        NOT NULL,
    status            ENUM('Aktif','Menunggu','Berakhir') NOT NULL DEFAULT 'Menunggu',
    CONSTRAINT fk_keanggotaan_member FOREIGN KEY (id_member) REFERENCES member(id_member)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_keanggotaan_transaksi FOREIGN KEY (no_transaksi) REFERENCES transaksi(no_transaksi)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_periode CHECK (tanggal_berakhir >= tanggal_mulai)
) ENGINE=InnoDB;

-- ============================ DATA AWAL ==============================
-- Login default: username = admin | password = admin123

INSERT INTO admin (username, password, nama_admin)
VALUES ('admin', SHA2('admin123', 256), 'Administrator');

INSERT INTO pengaturan_gym (id, nama_gym, alamat, telepon, email)
VALUES (1, 'SIMBERI Fitness Center', 'Jl. Almamater No. 1, Medan', '061123456', 'info@simberi.com');

INSERT INTO paket (nama_paket, durasi_bulan, harga, deskripsi) VALUES
('Paket 1 Bulan', 1, 150000, 'Akses gym penuh selama 1 bulan'),
('Paket 3 Bulan', 3, 400000, 'Akses gym penuh selama 3 bulan, hemat Rp50.000'),
('Paket 6 Bulan', 6, 750000, 'Akses gym penuh selama 6 bulan + 1x konsultasi trainer'),
('Paket 12 Bulan', 12, 1350000, 'Akses gym penuh selama 12 bulan + 4x konsultasi trainer');

INSERT INTO member (id_member, nama_lengkap, jenis_kelamin, tanggal_lahir, no_telepon, alamat, tanggal_daftar) VALUES
('MBR0001', 'Budi Santoso',    'Laki-laki', '2000-05-12', '081234567801', 'Jl. Gatot Subroto No. 10, Medan', DATE_SUB(CURDATE(), INTERVAL 25 DAY)),
('MBR0002', 'Siti Rahmawati',  'Perempuan', '1999-08-21', '081234567802', 'Jl. Setia Budi No. 22, Medan',    DATE_SUB(CURDATE(), INTERVAL 20 DAY)),
('MBR0003', 'Andi Pratama',    'Laki-laki', '2001-01-30', '081234567803', 'Jl. Sisingamangaraja No. 5, Medan', DATE_SUB(CURDATE(), INTERVAL 60 DAY)),
('MBR0004', 'Dewi Lestari',    'Perempuan', '1998-11-02', '081234567804', 'Jl. Iskandar Muda No. 8, Medan',  DATE_SUB(CURDATE(), INTERVAL 100 DAY)),
('MBR0005', 'Rizky Hidayat',   'Laki-laki', '2002-03-17', '081234567805', 'Jl. Dr. Mansyur No. 3, Medan',    CURDATE());

INSERT INTO transaksi (no_transaksi, id_member, id_paket, id_admin, tanggal_bayar, total, metode_pembayaran, status) VALUES
('TRX-DEMO-0001', 'MBR0001', 1, 1, DATE_SUB(CURDATE(), INTERVAL 25 DAY),  150000, 'Tunai',         'Lunas'),
('TRX-DEMO-0002', 'MBR0002', 2, 1, DATE_SUB(CURDATE(), INTERVAL 20 DAY),  400000, 'QRIS',          'Lunas'),
('TRX-DEMO-0003', 'MBR0003', 1, 1, DATE_SUB(CURDATE(), INTERVAL 60 DAY),  150000, 'Transfer Bank', 'Lunas'),
('TRX-DEMO-0004', 'MBR0004', 3, 1, DATE_SUB(CURDATE(), INTERVAL 100 DAY), 750000, 'Kartu Debit',   'Lunas');

INSERT INTO keanggotaan (id_member, no_transaksi, tanggal_mulai, tanggal_berakhir) VALUES
('MBR0001', 'TRX-DEMO-0001', DATE_SUB(CURDATE(), INTERVAL 25 DAY),
    DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 25 DAY), INTERVAL 1 MONTH), INTERVAL 1 DAY)),
('MBR0002', 'TRX-DEMO-0002', DATE_SUB(CURDATE(), INTERVAL 20 DAY),
    DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 20 DAY), INTERVAL 3 MONTH), INTERVAL 1 DAY)),
('MBR0003', 'TRX-DEMO-0003', DATE_SUB(CURDATE(), INTERVAL 60 DAY),
    DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 60 DAY), INTERVAL 1 MONTH), INTERVAL 1 DAY)),
('MBR0004', 'TRX-DEMO-0004', DATE_SUB(CURDATE(), INTERVAL 100 DAY),
    DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 100 DAY), INTERVAL 6 MONTH), INTERVAL 1 DAY));

UPDATE keanggotaan SET status = CASE
    WHEN tanggal_berakhir < CURDATE() THEN 'Berakhir'
    WHEN tanggal_mulai > CURDATE() THEN 'Menunggu'
    ELSE 'Aktif' END;

UPDATE member m SET status = CASE
    WHEN EXISTS (SELECT 1 FROM keanggotaan k WHERE k.id_member = m.id_member AND k.status = 'Aktif')
    THEN 'Aktif' ELSE 'Tidak Aktif' END;
