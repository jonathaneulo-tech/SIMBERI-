package com.simberi.view;

import com.simberi.config.Koneksi;
import com.simberi.service.KeanggotaanService;
import com.simberi.service.MasterData;
import com.simberi.util.ComboItem;
import com.simberi.util.Format;
import com.simberi.util.UI;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class PembayaranPanel extends JPanel implements Refreshable {

    private final JComboBox<ComboItem> cbMember = new JComboBox<>();
    private final JComboBox<ComboItem> cbPaket = new JComboBox<>();
    private final JSpinner spTanggal = UI.dateSpinner(LocalDate.now());
    private final JComboBox<String> cbMetode = new JComboBox<>(KeanggotaanService.METODE_PEMBAYARAN);
    private final JComboBox<String> cbStatus = new JComboBox<>(new String[]{"Lunas", "Pending"});
    private final JLabel lblTotal = UI.label("Rp0", new Font("Segoe UI", Font.BOLD, 20), UI.ACCENT);
    private final DefaultTableModel model = UI.tableModel("No. Transaksi", "Tanggal", "ID Member", "Nama Member",
            "Paket", "Total", "Metode", "Status", "Admin");
    private final JTable table = UI.table(model);
    private final JTextField txtCari = UI.searchField();

    public PembayaranPanel() {
        UI.setupPage(this);
        UI.styleCombo(cbMember);
        UI.styleCombo(cbPaket);
        UI.styleCombo(cbMetode);
        UI.styleCombo(cbStatus);
        JPanel kolom = new JPanel(new GridLayout(1, 2, 28, 0));
        kolom.setOpaque(false);
        kolom.add(UI.form("Member", cbMember, "Paket", cbPaket, "Tanggal Bayar", spTanggal));
        kolom.add(UI.form("Metode Bayar", cbMetode, "Status", cbStatus, "Total Bayar", lblTotal));
        JButton btnSimpan = UI.button("Simpan Transaksi", UI.SUCCESS);
        JPanel aksiForm = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        aksiForm.setOpaque(false);
        aksiForm.add(btnSimpan);
        JPanel formCard = UI.card();
        formCard.add(UI.label("Transaksi Pembayaran Baru", UI.SUBTITLE, UI.TEXT), BorderLayout.NORTH);
        formCard.add(kolom, BorderLayout.CENTER);
        formCard.add(aksiForm, BorderLayout.SOUTH);
        JPanel atas = new JPanel(new BorderLayout(0, 16));
        atas.setOpaque(false);
        atas.add(UI.header("Manajemen Pembayaran", "Catat pembayaran member dan lihat riwayat transaksi"),
                BorderLayout.NORTH);
        atas.add(formCard, BorderLayout.CENTER);
        JButton btnCari = UI.button("Cari", UI.PRIMARY_LIGHT);
        JButton btnLunas = UI.button("Tandai Lunas", UI.SUCCESS);
        JButton btnBatal = UI.button("Batalkan", UI.WARNING);
        JButton btnHapus = UI.button("Hapus", UI.DANGER);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(UI.row(UI.label("Riwayat Pembayaran", UI.SUBTITLE, UI.TEXT), txtCari, btnCari), BorderLayout.WEST);
        bar.add(UI.row(btnLunas, btnBatal, btnHapus), BorderLayout.EAST);
        JPanel riwayat = new JPanel(new BorderLayout(0, 10));
        riwayat.setOpaque(false);
        riwayat.add(bar, BorderLayout.NORTH);
        riwayat.add(UI.scroll(table), BorderLayout.CENTER);
        add(atas, BorderLayout.NORTH);
        add(riwayat, BorderLayout.CENTER);
        UI.statusColumn(table, "Status");
        cbPaket.addActionListener(e -> updateTotal());
        btnSimpan.addActionListener(e -> simpan());
        btnCari.addActionListener(e -> loadRiwayat());
        txtCari.addActionListener(e -> loadRiwayat());
        btnLunas.addActionListener(e -> ubahStatus("Lunas"));
        btnBatal.addActionListener(e -> ubahStatus("Batal"));
        btnHapus.addActionListener(e -> hapus());
    }

    @Override
    public void refresh() {
        loadCombo();
        loadRiwayat();
    }

    private void loadCombo() {
        try {
            cbMember.removeAllItems();
            for (ComboItem item : MasterData.member()) {
                cbMember.addItem(item);
            }
            cbPaket.removeAllItems();
            for (ComboItem item : MasterData.paket()) {
                cbPaket.addItem(item);
            }
            updateTotal();
        } catch (SQLException e) {
            UI.error(this, "Gagal memuat data member dan paket:\n" + e.getMessage());
        }
    }

    private void updateTotal() {
        ComboItem paket = (ComboItem) cbPaket.getSelectedItem();
        lblTotal.setText(Format.rupiah(paket == null ? 0 : paket.getNilai()));
    }

    private void loadRiwayat() {
        model.setRowCount(0);
        String kunci = "%" + txtCari.getText().trim() + "%";
        String sql = "SELECT t.no_transaksi, t.tanggal_bayar, t.id_member, m.nama_lengkap, p.nama_paket, t.total, "
                + "t.metode_pembayaran, t.status, COALESCE(a.nama_admin, '-') AS nama_admin FROM transaksi t "
                + "JOIN member m ON m.id_member = t.id_member JOIN paket p ON p.id_paket = t.id_paket "
                + "LEFT JOIN admin a ON a.id_admin = t.id_admin "
                + "WHERE t.no_transaksi LIKE ? OR m.nama_lengkap LIKE ? OR t.id_member LIKE ? "
                + "ORDER BY t.tanggal_bayar DESC, t.no_transaksi DESC";
        try (Connection c = Koneksi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, kunci);
            ps.setString(2, kunci);
            ps.setString(3, kunci);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getString("no_transaksi"),
                        Format.tanggal(rs.getDate("tanggal_bayar")),
                        rs.getString("id_member"),
                        rs.getString("nama_lengkap"),
                        rs.getString("nama_paket"),
                        Format.rupiah(rs.getDouble("total")),
                        rs.getString("metode_pembayaran"),
                        rs.getString("status"),
                        rs.getString("nama_admin")
                    });
                }
            }
        } catch (SQLException e) {
            UI.error(this, "Gagal memuat riwayat pembayaran:\n" + e.getMessage());
        }
    }

    private void simpan() {
        ComboItem member = (ComboItem) cbMember.getSelectedItem();
        ComboItem paket = (ComboItem) cbPaket.getSelectedItem();
        LocalDate tanggal = UI.getDate(spTanggal);
        String metode = (String) cbMetode.getSelectedItem();
        String status = (String) cbStatus.getSelectedItem();
        if (member == null) {
            UI.warning(this, "Pilih member terlebih dahulu. Tambahkan member jika daftar masih kosong.");
            return;
        }
        if (paket == null) {
            UI.warning(this, "Pilih paket terlebih dahulu. Tambahkan paket jika daftar masih kosong.");
            return;
        }
        if (tanggal.isAfter(LocalDate.now())) {
            UI.warning(this, "Tanggal bayar tidak boleh melebihi hari ini.");
            return;
        }
        if (!UI.confirm(this, "Simpan transaksi berikut?\n\nMember : " + member + "\nPaket  : " + paket
                + "\nMetode : " + metode + "\nStatus : " + status)) {
            return;
        }
        try {
            String no = KeanggotaanService.simpanTransaksi(member.getId(), Integer.parseInt(paket.getId()),
                    tanggal, metode, status);
            UI.info(this, "Transaksi berhasil disimpan.\nNo. Transaksi: " + no
                    + ("Lunas".equals(status) ? "\nMasa aktif member otomatis diperbarui." : ""));
            UI.setDate(spTanggal, LocalDate.now());
            loadRiwayat();
        } catch (SQLException e) {
            UI.error(this, "Gagal menyimpan transaksi:\n" + e.getMessage());
        }
    }

    private void ubahStatus(String statusBaru) {
        String no = UI.selected(table, 0);
        if (no == null) {
            UI.warning(this, "Pilih transaksi pada tabel terlebih dahulu.");
            return;
        }
        if (!"Pending".equals(UI.selected(table, 7))) {
            UI.warning(this, "Hanya transaksi berstatus Pending yang dapat diubah.");
            return;
        }
        if (!UI.confirm(this, "Ubah status transaksi " + no + " menjadi " + statusBaru + "?")) {
            return;
        }
        try {
            KeanggotaanService.ubahStatus(no, statusBaru);
            UI.info(this, "Status transaksi berhasil diubah menjadi " + statusBaru + ".");
            loadRiwayat();
        } catch (SQLException e) {
            UI.error(this, "Gagal mengubah status:\n" + e.getMessage());
        }
    }

    private void hapus() {
        String no = UI.selected(table, 0);
        if (no == null) {
            UI.warning(this, "Pilih transaksi yang akan dihapus.");
            return;
        }
        if (!UI.confirm(this, "Hapus transaksi " + no + "?\nMasa aktif yang berasal dari transaksi ini juga akan terhapus.")) {
            return;
        }
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement("DELETE FROM transaksi WHERE no_transaksi = ?")) {
            ps.setString(1, no);
            ps.executeUpdate();
            KeanggotaanService.refreshStatus();
            UI.info(this, "Transaksi berhasil dihapus.");
            loadRiwayat();
        } catch (SQLException e) {
            UI.error(this, "Gagal menghapus transaksi:\n" + e.getMessage());
        }
    }
}
