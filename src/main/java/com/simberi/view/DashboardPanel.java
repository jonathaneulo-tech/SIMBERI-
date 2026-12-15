package com.simberi.view;

import com.simberi.config.Koneksi;
import com.simberi.service.KeanggotaanService;
import com.simberi.util.Format;
import com.simberi.util.UI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;

public class DashboardPanel extends JPanel implements Refreshable {

    private final JLabel lblTotal = new JLabel("0");
    private final JLabel lblAktif = new JLabel("0");
    private final JLabel lblTidakAktif = new JLabel("0");
    private final JLabel lblTransaksi = new JLabel("0");
    private final JLabel lblPendapatan = new JLabel("Rp0");
    private final DefaultTableModel model = UI.tableModel("ID Member", "Nama", "Telepon", "Berakhir", "Sisa Hari");
    private final BarChart chart = new BarChart();

    public DashboardPanel() {
        UI.setupPage(this);
        JPanel atas = new JPanel(new BorderLayout(0, 16));
        atas.setOpaque(false);
        atas.add(UI.header("Dashboard", "Ringkasan data keanggotaan dan pendapatan gym"), BorderLayout.NORTH);
        JPanel cards = new JPanel(new GridLayout(1, 5, 14, 0));
        cards.setOpaque(false);
        cards.add(card("Total Member", lblTotal, UI.ACCENT));
        cards.add(card("Member Aktif", lblAktif, UI.SUCCESS));
        cards.add(card("Member Tidak Aktif", lblTidakAktif, UI.DANGER));
        cards.add(card("Total Transaksi", lblTransaksi, UI.WARNING));
        cards.add(card("Total Pendapatan", lblPendapatan, UI.PRIMARY));
        atas.add(cards, BorderLayout.CENTER);
        JPanel bawah = new JPanel(new GridLayout(1, 2, 16, 0));
        bawah.setOpaque(false);
        JPanel chartCard = UI.card();
        chartCard.add(UI.label("Pendapatan 6 Bulan Terakhir", UI.SUBTITLE, UI.TEXT), BorderLayout.NORTH);
        chartCard.add(chart, BorderLayout.CENTER);
        JPanel habisCard = UI.card();
        habisCard.add(UI.label("Masa Aktif Habis dalam 7 Hari", UI.SUBTITLE, UI.TEXT), BorderLayout.NORTH);
        habisCard.add(UI.scroll(UI.table(model)), BorderLayout.CENTER);
        bawah.add(chartCard);
        bawah.add(habisCard);
        add(atas, BorderLayout.NORTH);
        add(bawah, BorderLayout.CENTER);
    }

    private JPanel card(String judul, JLabel nilai, Color warna) {
        JPanel card = new JPanel(new GridLayout(2, 1, 0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(new CompoundBorder(new MatteBorder(0, 5, 0, 0, warna),
                new CompoundBorder(new LineBorder(UI.BORDER), new EmptyBorder(14, 16, 14, 16))));
        card.add(UI.label(judul, UI.NORMAL, UI.MUTED));
        nilai.setFont(new Font("Segoe UI", Font.BOLD, 20));
        nilai.setForeground(UI.TEXT);
        card.add(nilai);
        return card;
    }

    @Override
    public void refresh() {
        try (Connection c = Koneksi.getConnection()) {
            lblTotal.setText(String.valueOf((long) scalar(c, "SELECT COUNT(*) FROM member")));
            lblAktif.setText(String.valueOf((long) scalar(c, "SELECT COUNT(*) FROM member WHERE status = 'Aktif'")));
            lblTidakAktif.setText(String.valueOf((long) scalar(c,
                    "SELECT COUNT(*) FROM member WHERE status = 'Tidak Aktif'")));
            lblTransaksi.setText(String.valueOf((long) scalar(c, "SELECT COUNT(*) FROM transaksi")));
            lblPendapatan.setText(Format.rupiah(scalar(c,
                    "SELECT COALESCE(SUM(total), 0) FROM transaksi WHERE status = 'Lunas'")));
            loadHampirHabis(c);
            loadChart(c);
        } catch (SQLException e) {
            UI.error(this, "Gagal memuat dashboard:\n" + e.getMessage());
        }
    }

    private double scalar(Connection c, String sql) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    private void loadHampirHabis(Connection c) throws SQLException {
        model.setRowCount(0);
        String sql = "SELECT m.id_member, m.nama_lengkap, m.no_telepon, k.tanggal_berakhir, "
                + "DATEDIFF(k.tanggal_berakhir, CURDATE()) AS sisa FROM keanggotaan k "
                + "JOIN member m ON m.id_member = k.id_member WHERE "
                + KeanggotaanService.KONDISI_HAMPIR_HABIS + " ORDER BY k.tanggal_berakhir";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getString("id_member"),
                    rs.getString("nama_lengkap"),
                    rs.getString("no_telepon"),
                    Format.tanggal(rs.getDate("tanggal_berakhir")),
                    rs.getInt("sisa") + " hari"
                });
            }
        }
    }

    private void loadChart(Connection c) throws SQLException {
        LocalDate awal = LocalDate.now().withDayOfMonth(1).minusMonths(5);
        Map<String, Double> data = new HashMap<>();
        String sql = "SELECT DATE_FORMAT(tanggal_bayar, '%Y-%m') AS bulan, SUM(total) AS jumlah FROM transaksi "
                + "WHERE status = 'Lunas' AND tanggal_bayar >= ? GROUP BY bulan";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(awal));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    data.put(rs.getString("bulan"), rs.getDouble("jumlah"));
                }
            }
        }
        DateTimeFormatter kunci = DateTimeFormatter.ofPattern("yyyy-MM");
        DateTimeFormatter label = DateTimeFormatter.ofPattern("MMM yy", Format.INDONESIA);
        String[] labels = new String[6];
        double[] values = new double[6];
        for (int i = 0; i < 6; i++) {
            LocalDate bulan = awal.plusMonths(i);
            labels[i] = bulan.format(label);
            values[i] = data.getOrDefault(bulan.format(kunci), 0.0);
        }
        chart.setData(labels, values);
    }
}
