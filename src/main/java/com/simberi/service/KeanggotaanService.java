package com.simberi.service;

import com.simberi.config.Koneksi;
import com.simberi.util.Session;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class KeanggotaanService {

    public static final String[] METODE_PEMBAYARAN = {"Tunai", "Transfer Bank", "QRIS", "Kartu Debit"};

    public static final String KONDISI_HAMPIR_HABIS = "k.status = 'Aktif' "
            + "AND k.tanggal_berakhir <= DATE_ADD(CURDATE(), INTERVAL 7 DAY) "
            + "AND NOT EXISTS (SELECT 1 FROM keanggotaan k2 WHERE k2.id_member = k.id_member "
            + "AND k2.tanggal_mulai > k.tanggal_berakhir)";

    public static void refreshStatus() throws SQLException {
        String sqlKeanggotaan = "UPDATE keanggotaan SET status = CASE "
                + "WHEN tanggal_berakhir < CURDATE() THEN 'Berakhir' "
                + "WHEN tanggal_mulai > CURDATE() THEN 'Menunggu' "
                + "ELSE 'Aktif' END";
        String sqlMember = "UPDATE member m SET status = CASE "
                + "WHEN EXISTS (SELECT 1 FROM keanggotaan k WHERE k.id_member = m.id_member AND k.status = 'Aktif') "
                + "THEN 'Aktif' ELSE 'Tidak Aktif' END";
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps1 = c.prepareStatement(sqlKeanggotaan);
                PreparedStatement ps2 = c.prepareStatement(sqlMember)) {
            ps1.executeUpdate();
            ps2.executeUpdate();
        }
    }

    public static String simpanTransaksi(String idMember, int idPaket, LocalDate tanggal,
            String metode, String status) throws SQLException {
        String noTransaksi;
        try (Connection c = Koneksi.getConnection()) {
            c.setAutoCommit(false);
            try {
                double harga;
                int durasi;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT harga, durasi_bulan FROM paket WHERE id_paket = ?")) {
                    ps.setInt(1, idPaket);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Paket tidak ditemukan.");
                        }
                        harga = rs.getDouble("harga");
                        durasi = rs.getInt("durasi_bulan");
                    }
                }
                noTransaksi = generateNoTransaksi(c, tanggal);
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO transaksi "
                        + "(no_transaksi, id_member, id_paket, id_admin, tanggal_bayar, total, metode_pembayaran, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                    ps.setString(1, noTransaksi);
                    ps.setString(2, idMember);
                    ps.setInt(3, idPaket);
                    if (Session.getIdAdmin() > 0) {
                        ps.setInt(4, Session.getIdAdmin());
                    } else {
                        ps.setNull(4, Types.INTEGER);
                    }
                    ps.setDate(5, Date.valueOf(tanggal));
                    ps.setDouble(6, harga);
                    ps.setString(7, metode);
                    ps.setString(8, status);
                    ps.executeUpdate();
                }
                if ("Lunas".equals(status)) {
                    buatKeanggotaan(c, noTransaksi, idMember, durasi, tanggal);
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
        refreshStatus();
        return noTransaksi;
    }

    public static void ubahStatus(String noTransaksi, String statusBaru) throws SQLException {
        try (Connection c = Koneksi.getConnection()) {
            c.setAutoCommit(false);
            try {
                String idMember;
                String statusLama;
                int durasi;
                try (PreparedStatement ps = c.prepareStatement("SELECT t.id_member, t.status, p.durasi_bulan "
                        + "FROM transaksi t JOIN paket p ON p.id_paket = t.id_paket WHERE t.no_transaksi = ?")) {
                    ps.setString(1, noTransaksi);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Transaksi tidak ditemukan.");
                        }
                        idMember = rs.getString("id_member");
                        statusLama = rs.getString("status");
                        durasi = rs.getInt("durasi_bulan");
                    }
                }
                if (!"Pending".equals(statusLama)) {
                    throw new SQLException("Hanya transaksi berstatus Pending yang dapat diubah.");
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE transaksi SET status = ? WHERE no_transaksi = ?")) {
                    ps.setString(1, statusBaru);
                    ps.setString(2, noTransaksi);
                    ps.executeUpdate();
                }
                if ("Lunas".equals(statusBaru)) {
                    buatKeanggotaan(c, noTransaksi, idMember, durasi, LocalDate.now());
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
        refreshStatus();
    }

    private static void buatKeanggotaan(Connection c, String noTransaksi, String idMember,
            int durasi, LocalDate tanggalBayar) throws SQLException {
        LocalDate mulai = tanggalBayar;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT MAX(tanggal_berakhir) FROM keanggotaan WHERE id_member = ?")) {
            ps.setString(1, idMember);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getDate(1) != null) {
                    LocalDate akhirTerakhir = rs.getDate(1).toLocalDate();
                    if (!akhirTerakhir.isBefore(mulai)) {
                        mulai = akhirTerakhir.plusDays(1);
                    }
                }
            }
        }
        LocalDate berakhir = mulai.plusMonths(durasi).minusDays(1);
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO keanggotaan "
                + "(id_member, no_transaksi, tanggal_mulai, tanggal_berakhir, status) VALUES (?, ?, ?, ?, ?)")) {
            ps.setString(1, idMember);
            ps.setString(2, noTransaksi);
            ps.setDate(3, Date.valueOf(mulai));
            ps.setDate(4, Date.valueOf(berakhir));
            ps.setString(5, hitungStatus(mulai, berakhir));
            ps.executeUpdate();
        }
    }

    public static String hitungStatus(LocalDate mulai, LocalDate berakhir) {
        LocalDate hariIni = LocalDate.now();
        if (berakhir.isBefore(hariIni)) {
            return "Berakhir";
        }
        if (mulai.isAfter(hariIni)) {
            return "Menunggu";
        }
        return "Aktif";
    }

    private static String generateNoTransaksi(Connection c, LocalDate tanggal) throws SQLException {
        String prefix = "TRX" + tanggal.format(DateTimeFormatter.BASIC_ISO_DATE);
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT MAX(no_transaksi) FROM transaksi WHERE no_transaksi LIKE ?")) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                int urut = 1;
                if (rs.next() && rs.getString(1) != null) {
                    urut = Integer.parseInt(rs.getString(1).substring(prefix.length())) + 1;
                }
                return prefix + String.format("%04d", urut);
            }
        }
    }
}
