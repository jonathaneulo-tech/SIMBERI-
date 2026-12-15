package com.simberi.view;

import com.simberi.config.Koneksi;
import com.simberi.service.MasterData;
import com.simberi.util.Format;
import com.simberi.util.UI;
import java.awt.BorderLayout;
import java.awt.print.PrinterException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.MessageFormat;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

public class LaporanPanel extends JPanel implements Refreshable {

    private final JComboBox<String> cbJenis = new JComboBox<>(new String[]{
        "Data Member", "Member Aktif", "Member Tidak Aktif", "Transaksi", "Pendapatan"});
    private final JSpinner spDari = UI.dateSpinner(LocalDate.now().withDayOfMonth(1));
    private final JSpinner spSampai = UI.dateSpinner(LocalDate.now());
    private final JCheckBox chkSemua = new JCheckBox("Semua tanggal");
    private final JLabel lblRingkasan = UI.label(" ", UI.BOLD, UI.TEXT);
    private final DefaultTableModel model = UI.tableModel();
    private final JTable table = UI.table(model);

    public LaporanPanel() {
        UI.setupPage(this);
        UI.styleCombo(cbJenis);
        chkSemua.setOpaque(false);
        chkSemua.setFont(UI.NORMAL);
        JButton btnTampil = UI.button("Tampilkan", UI.ACCENT);
        JButton btnCetak = UI.button("Cetak", UI.PRIMARY);
        JPanel filterCard = UI.card();
        filterCard.add(UI.row(UI.label("Jenis", UI.BOLD, UI.TEXT), cbJenis,
                UI.label("Dari", UI.BOLD, UI.TEXT), spDari, UI.label("Sampai", UI.BOLD, UI.TEXT), spSampai,
                chkSemua, btnTampil, btnCetak), BorderLayout.CENTER);
        JPanel atas = new JPanel(new BorderLayout(0, 16));
        atas.setOpaque(false);
        atas.add(UI.header("Laporan", "Laporan member, transaksi, dan pendapatan dengan filter tanggal"),
                BorderLayout.NORTH);
        atas.add(filterCard, BorderLayout.CENTER);
        add(atas, BorderLayout.NORTH);
        add(UI.scroll(table), BorderLayout.CENTER);
        add(lblRingkasan, BorderLayout.SOUTH);
        chkSemua.addActionListener(e -> {
            spDari.setEnabled(!chkSemua.isSelected());
            spSampai.setEnabled(!chkSemua.isSelected());
        });
        btnTampil.addActionListener(e -> tampilkan());
        btnCetak.addActionListener(e -> cetak());
    }

    @Override
    public void refresh() {
        tampilkan();
    }

    private void tampilkan() {
        LocalDate dari = UI.getDate(spDari);
        LocalDate sampai = UI.getDate(spSampai);
        boolean pakaiTanggal = !chkSemua.isSelected();
        if (pakaiTanggal && dari.isAfter(sampai)) {
            UI.warning(this, "Tanggal awal tidak boleh melebihi tanggal akhir.");
            return;
        }
        String jenis = (String) cbJenis.getSelectedItem();
        try (Connection c = Koneksi.getConnection()) {
            if ("Transaksi".equals(jenis)) {
                laporanTransaksi(c, pakaiTanggal, dari, sampai);
            } else if ("Pendapatan".equals(jenis)) {
                laporanPendapatan(c, pakaiTanggal, dari, sampai);
            } else {
                laporanMember(c, jenis, pakaiTanggal, dari, sampai);
            }
        } catch (SQLException e) {
            UI.error(this, "Gagal memuat laporan:\n" + e.getMessage());
        }
    }

    private void isiTanggal(PreparedStatement ps, boolean pakaiTanggal, LocalDate dari, LocalDate sampai)
            throws SQLException {
        if (pakaiTanggal) {
            ps.setDate(1, Date.valueOf(dari));
            ps.setDate(2, Date.valueOf(sampai));
        }
    }

    private void laporanMember(Connection c, String jenis, boolean pakaiTanggal, LocalDate dari, LocalDate sampai)
            throws SQLException {
        model.setColumnIdentifiers(new String[]{"ID Member", "Nama Lengkap", "Jenis Kelamin", "No. Telepon",
            "Alamat", "Tanggal Daftar", "Status"});
        model.setRowCount(0);
        StringBuilder sql = new StringBuilder("SELECT id_member, nama_lengkap, jenis_kelamin, no_telepon, alamat, "
                + "tanggal_daftar, status FROM member WHERE 1 = 1");
        if (pakaiTanggal) {
            sql.append(" AND tanggal_daftar BETWEEN ? AND ?");
        }
        if ("Member Aktif".equals(jenis)) {
            sql.append(" AND status = 'Aktif'");
        } else if ("Member Tidak Aktif".equals(jenis)) {
            sql.append(" AND status = 'Tidak Aktif'");
        }
        sql.append(" ORDER BY id_member");
        int jumlah = 0;
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            isiTanggal(ps, pakaiTanggal, dari, sampai);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    jumlah++;
                    model.addRow(new Object[]{
                        rs.getString("id_member"),
                        rs.getString("nama_lengkap"),
                        rs.getString("jenis_kelamin"),
                        rs.getString("no_telepon"),
                        rs.getString("alamat"),
                        Format.tanggal(rs.getDate("tanggal_daftar")),
                        rs.getString("status")
                    });
                }
            }
        }
        UI.statusColumn(table, "Status");
        lblRingkasan.setText("Jumlah data: " + jumlah + " member");
    }

    private void laporanTransaksi(Connection c, boolean pakaiTanggal, LocalDate dari, LocalDate sampai)
            throws SQLException {
        model.setColumnIdentifiers(new String[]{"No. Transaksi", "Tanggal", "Nama Member", "Paket", "Metode",
            "Status", "Total"});
        model.setRowCount(0);
        String sql = "SELECT t.no_transaksi, t.tanggal_bayar, m.nama_lengkap, p.nama_paket, t.metode_pembayaran, "
                + "t.status, t.total FROM transaksi t JOIN member m ON m.id_member = t.id_member "
                + "JOIN paket p ON p.id_paket = t.id_paket WHERE 1 = 1"
                + (pakaiTanggal ? " AND t.tanggal_bayar BETWEEN ? AND ?" : "")
                + " ORDER BY t.tanggal_bayar, t.no_transaksi";
        int jumlah = 0;
        double totalLunas = 0;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            isiTanggal(ps, pakaiTanggal, dari, sampai);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    jumlah++;
                    if ("Lunas".equals(rs.getString("status"))) {
                        totalLunas += rs.getDouble("total");
                    }
                    model.addRow(new Object[]{
                        rs.getString("no_transaksi"),
                        Format.tanggal(rs.getDate("tanggal_bayar")),
                        rs.getString("nama_lengkap"),
                        rs.getString("nama_paket"),
                        rs.getString("metode_pembayaran"),
                        rs.getString("status"),
                        Format.rupiah(rs.getDouble("total"))
                    });
                }
            }
        }
        UI.statusColumn(table, "Status");
        lblRingkasan.setText("Jumlah transaksi: " + jumlah + "   |   Total transaksi lunas: " + Format.rupiah(totalLunas));
    }

    private void laporanPendapatan(Connection c, boolean pakaiTanggal, LocalDate dari, LocalDate sampai)
            throws SQLException {
        model.setColumnIdentifiers(new String[]{"Tanggal", "Jumlah Transaksi Lunas", "Pendapatan"});
        model.setRowCount(0);
        String sql = "SELECT tanggal_bayar, COUNT(*) AS jumlah, SUM(total) AS pendapatan FROM transaksi "
                + "WHERE status = 'Lunas'" + (pakaiTanggal ? " AND tanggal_bayar BETWEEN ? AND ?" : "")
                + " GROUP BY tanggal_bayar ORDER BY tanggal_bayar";
        double total = 0;
        int transaksi = 0;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            isiTanggal(ps, pakaiTanggal, dari, sampai);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    total += rs.getDouble("pendapatan");
                    transaksi += rs.getInt("jumlah");
                    model.addRow(new Object[]{
                        Format.tanggal(rs.getDate("tanggal_bayar")),
                        rs.getInt("jumlah"),
                        Format.rupiah(rs.getDouble("pendapatan"))
                    });
                }
            }
        }
        lblRingkasan.setText("Total transaksi lunas: " + transaksi + "   |   Total pendapatan: " + Format.rupiah(total));
    }

    private String escape(String teks) {
        return teks.replace("'", "''").replace("{", "'{'").replace("}", "'}'");
    }

    private void cetak() {
        if (model.getRowCount() == 0) {
            UI.warning(this, "Tidak ada data untuk dicetak. Tampilkan laporan terlebih dahulu.");
            return;
        }
        String periode = chkSemua.isSelected() ? "Semua Tanggal"
                : Format.tanggal(UI.getDate(spDari)) + " s/d " + Format.tanggal(UI.getDate(spSampai));
        String judul = "Laporan " + cbJenis.getSelectedItem() + " - " + MasterData.namaGym() + " (" + periode + ")";
        MessageFormat header = new MessageFormat(escape(judul));
        MessageFormat footer = new MessageFormat(escape(lblRingkasan.getText()) + "   -   Halaman {0}");
        try {
            boolean selesai = table.print(JTable.PrintMode.FIT_WIDTH, header, footer);
            if (selesai) {
                UI.info(this, "Laporan berhasil dikirim ke printer.");
            }
        } catch (PrinterException e) {
            UI.error(this, "Gagal mencetak laporan:\n" + e.getMessage());
        }
    }
}
