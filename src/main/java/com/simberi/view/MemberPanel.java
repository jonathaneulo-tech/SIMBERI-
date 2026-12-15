package com.simberi.view;

import com.simberi.config.Koneksi;
import com.simberi.util.Format;
import com.simberi.util.UI;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class MemberPanel extends JPanel implements Refreshable {

    private final DefaultTableModel model = UI.tableModel("ID Member", "Nama Lengkap", "Jenis Kelamin",
            "Tanggal Lahir", "No. Telepon", "Alamat", "Tanggal Daftar", "Status");
    private final JTable table = UI.table(model);
    private final JTextField txtCari = UI.searchField();

    public MemberPanel() {
        UI.setupPage(this);
        JButton btnCari = UI.button("Cari", UI.PRIMARY_LIGHT);
        JButton btnTambah = UI.button("+ Tambah", UI.SUCCESS);
        JButton btnEdit = UI.button("Edit", UI.ACCENT);
        JButton btnHapus = UI.button("Hapus", UI.DANGER);
        JButton btnDetail = UI.button("Detail", UI.PRIMARY_LIGHT);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(UI.row(txtCari, btnCari), BorderLayout.WEST);
        bar.add(UI.row(btnTambah, btnEdit, btnHapus, btnDetail), BorderLayout.EAST);
        JPanel atas = new JPanel(new BorderLayout(0, 12));
        atas.setOpaque(false);
        atas.add(UI.header("Manajemen Member", "Tambah, ubah, hapus, cari, dan lihat detail member gym"),
                BorderLayout.NORTH);
        atas.add(bar, BorderLayout.CENTER);
        add(atas, BorderLayout.NORTH);
        add(UI.scroll(table), BorderLayout.CENTER);
        UI.statusColumn(table, "Status");
        btnCari.addActionListener(e -> refresh());
        txtCari.addActionListener(e -> refresh());
        btnTambah.addActionListener(e -> tambah());
        btnEdit.addActionListener(e -> edit());
        btnHapus.addActionListener(e -> hapus());
        btnDetail.addActionListener(e -> detail());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    detail();
                }
            }
        });
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        String kunci = "%" + txtCari.getText().trim() + "%";
        String sql = "SELECT * FROM member WHERE id_member LIKE ? OR nama_lengkap LIKE ? OR no_telepon LIKE ? "
                + "ORDER BY id_member";
        try (Connection c = Koneksi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, kunci);
            ps.setString(2, kunci);
            ps.setString(3, kunci);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getString("id_member"),
                        rs.getString("nama_lengkap"),
                        rs.getString("jenis_kelamin"),
                        Format.tanggal(rs.getDate("tanggal_lahir")),
                        rs.getString("no_telepon"),
                        rs.getString("alamat"),
                        Format.tanggal(rs.getDate("tanggal_daftar")),
                        rs.getString("status")
                    });
                }
            }
        } catch (SQLException e) {
            UI.error(this, "Gagal memuat data member:\n" + e.getMessage());
        }
    }

    private void tambah() {
        MemberDialog dialog = new MemberDialog(SwingUtilities.getWindowAncestor(this), null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
        }
    }

    private void edit() {
        String id = UI.selected(table, 0);
        if (id == null) {
            UI.warning(this, "Pilih member yang akan diedit pada tabel.");
            return;
        }
        MemberDialog dialog = new MemberDialog(SwingUtilities.getWindowAncestor(this), id);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
        }
    }

    private void hapus() {
        String id = UI.selected(table, 0);
        if (id == null) {
            UI.warning(this, "Pilih member yang akan dihapus pada tabel.");
            return;
        }
        if (!UI.confirm(this, "Hapus member " + id + " - " + UI.selected(table, 1) + "?\n"
                + "Seluruh transaksi dan riwayat masa aktif member ini juga akan terhapus.")) {
            return;
        }
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement("DELETE FROM member WHERE id_member = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
            UI.info(this, "Data member berhasil dihapus.");
            refresh();
        } catch (SQLException e) {
            UI.error(this, "Gagal menghapus member:\n" + e.getMessage());
        }
    }

    private void detail() {
        String id = UI.selected(table, 0);
        if (id == null) {
            UI.warning(this, "Pilih member yang ingin dilihat detailnya.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        try (Connection c = Koneksi.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM member WHERE id_member = ?")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        UI.warning(this, "Data member tidak ditemukan.");
                        return;
                    }
                    sb.append("DATA MEMBER\n");
                    sb.append(baris("ID Member", rs.getString("id_member")));
                    sb.append(baris("Nama Lengkap", rs.getString("nama_lengkap")));
                    sb.append(baris("Jenis Kelamin", rs.getString("jenis_kelamin")));
                    sb.append(baris("Tanggal Lahir", Format.tanggal(rs.getDate("tanggal_lahir"))));
                    sb.append(baris("No. Telepon", rs.getString("no_telepon")));
                    sb.append(baris("Alamat", rs.getString("alamat")));
                    sb.append(baris("Tanggal Daftar", Format.tanggal(rs.getDate("tanggal_daftar"))));
                    sb.append(baris("Status", rs.getString("status")));
                }
            }
            sb.append("\nRIWAYAT MASA AKTIF\n");
            String sqlRiwayat = "SELECT p.nama_paket, k.tanggal_mulai, k.tanggal_berakhir, k.status FROM keanggotaan k "
                    + "JOIN transaksi t ON t.no_transaksi = k.no_transaksi JOIN paket p ON p.id_paket = t.id_paket "
                    + "WHERE k.id_member = ? ORDER BY k.tanggal_mulai";
            try (PreparedStatement ps = c.prepareStatement(sqlRiwayat)) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    int no = 0;
                    while (rs.next()) {
                        no++;
                        sb.append(String.format("%d. %-15s %s s/d %s  [%s]%n", no, rs.getString("nama_paket"),
                                Format.tanggal(rs.getDate("tanggal_mulai")),
                                Format.tanggal(rs.getDate("tanggal_berakhir")), rs.getString("status")));
                    }
                    if (no == 0) {
                        sb.append("Belum ada riwayat keanggotaan.\n");
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*), COALESCE(SUM(total), 0) FROM transaksi WHERE id_member = ? AND status = 'Lunas'")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        sb.append("\n");
                        sb.append(baris("Transaksi Lunas", rs.getInt(1) + " kali"));
                        sb.append(baris("Total Pembayaran", Format.rupiah(rs.getDouble(2))));
                    }
                }
            }
        } catch (SQLException e) {
            UI.error(this, "Gagal memuat detail member:\n" + e.getMessage());
            return;
        }
        JTextArea area = new JTextArea(sb.toString(), 20, 52);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Detail Member", JOptionPane.PLAIN_MESSAGE);
    }

    private String baris(String label, String nilai) {
        return String.format("%-17s: %s%n", label, nilai);
    }
}
