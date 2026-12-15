package com.simberi.service;

import com.simberi.config.Koneksi;
import com.simberi.util.ComboItem;
import com.simberi.util.Format;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MasterData {

    public static List<ComboItem> member() throws SQLException {
        List<ComboItem> list = new ArrayList<>();
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT id_member, nama_lengkap FROM member ORDER BY nama_lengkap");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString("id_member");
                list.add(new ComboItem(id, id + " - " + rs.getString("nama_lengkap"), 0));
            }
        }
        return list;
    }

    public static List<ComboItem> paket() throws SQLException {
        List<ComboItem> list = new ArrayList<>();
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT id_paket, nama_paket, durasi_bulan, harga FROM paket ORDER BY durasi_bulan");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                double harga = rs.getDouble("harga");
                String label = rs.getString("nama_paket") + " (" + rs.getInt("durasi_bulan") + " bln) - "
                        + Format.rupiah(harga);
                list.add(new ComboItem(String.valueOf(rs.getInt("id_paket")), label, harga));
            }
        }
        return list;
    }

    public static String namaGym() {
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT nama_gym FROM pengaturan_gym WHERE id = 1");
                ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getString("nama_gym");
            }
        } catch (SQLException e) {
            System.err.println("Gagal membaca nama gym: " + e.getMessage());
        }
        return "SIMBERI Fitness Center";
    }
}
