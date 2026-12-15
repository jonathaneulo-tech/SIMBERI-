package com.simberi.view;

import com.simberi.config.Koneksi;
import com.simberi.util.Format;
import com.simberi.util.UI;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;

public class PaketPanel extends JPanel implements Refreshable {

    private final DefaultTableModel model = UI.tableModel("ID", "Nama Paket", "Durasi (Bulan)", "Harga", "Deskripsi");
    private final JTable table = UI.table(model);
    private final JTextField txtNama = UI.textField();
    private final JSpinner spDurasi = new JSpinner(new SpinnerNumberModel(1, 1, 60, 1));
    private final JTextField txtHarga = UI.textField();
    private final JTextArea txtDeskripsi = new JTextArea(4, 20);
    private String selectedId;

    public PaketPanel() {
        UI.setupPage(this);
        add(UI.header("Manajemen Paket Gym", "Kelola nama, durasi, harga, dan deskripsi paket keanggotaan"),
                BorderLayout.NORTH);
        spDurasi.setFont(UI.NORMAL);
        spDurasi.setPreferredSize(new Dimension(100, 34));
        txtDeskripsi.setFont(UI.NORMAL);
        txtDeskripsi.setLineWrap(true);
        txtDeskripsi.setWrapStyleWord(true);
        JScrollPane scrollDeskripsi = new JScrollPane(txtDeskripsi);
        scrollDeskripsi.setBorder(new LineBorder(UI.BORDER));
        JButton btnSimpan = UI.button("Simpan", UI.SUCCESS);
        JButton btnUbah = UI.button("Ubah", UI.ACCENT);
        JButton btnHapus = UI.button("Hapus", UI.DANGER);
        JButton btnBersih = UI.button("Bersihkan", UI.MUTED);
        JPanel tombol = new JPanel(new GridLayout(2, 2, 8, 8));
        tombol.setOpaque(false);
        tombol.add(btnSimpan);
        tombol.add(btnUbah);
        tombol.add(btnHapus);
        tombol.add(btnBersih);
        JPanel formWrap = new JPanel(new BorderLayout());
        formWrap.setOpaque(false);
        formWrap.add(UI.form("Nama Paket", txtNama, "Durasi (Bulan)", spDurasi, "Harga (Rp)", txtHarga,
                "Deskripsi", scrollDeskripsi), BorderLayout.NORTH);
        JPanel formCard = UI.card();
        formCard.setPreferredSize(new Dimension(360, 0));
        formCard.add(UI.label("Form Paket", UI.SUBTITLE, UI.TEXT), BorderLayout.NORTH);
        formCard.add(formWrap, BorderLayout.CENTER);
        formCard.add(tombol, BorderLayout.SOUTH);
        JPanel isi = new JPanel(new BorderLayout(16, 0));
        isi.setOpaque(false);
        isi.add(formCard, BorderLayout.WEST);
        isi.add(UI.scroll(table), BorderLayout.CENTER);
        add(isi, BorderLayout.CENTER);
        btnSimpan.addActionListener(e -> simpan());
        btnUbah.addActionListener(e -> ubah());
        btnHapus.addActionListener(e -> hapus());
        btnBersih.addActionListener(e -> bersihkan());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                pilihBaris();
            }
        });
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT * FROM paket ORDER BY durasi_bulan, id_paket");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("id_paket"),
                    rs.getString("nama_paket"),
                    rs.getInt("durasi_bulan"),
                    Format.rupiah(rs.getDouble("harga")),
                    rs.getString("deskripsi")
                });
            }
        } catch (SQLException e) {
            UI.error(this, "Gagal memuat data paket:\n" + e.getMessage());
        }
    }

    private void pilihBaris() {
        String id = UI.selected(table, 0);
        if (id == null) {
            return;
        }
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT * FROM paket WHERE id_paket = ?")) {
            ps.setInt(1, Integer.parseInt(id));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    selectedId = id;
                    txtNama.setText(rs.getString("nama_paket"));
                    spDurasi.setValue(rs.getInt("durasi_bulan"));
                    txtHarga.setText(String.valueOf(rs.getLong("harga")));
                    txtDeskripsi.setText(rs.getString("deskripsi"));
                }
            }
        } catch (SQLException e) {
            UI.error(this, "Gagal membaca paket:\n" + e.getMessage());
        }
    }

    private Double bacaHarga() {
        try {
            double harga = Format.parseAngka(txtHarga.getText());
            if (harga <= 0) {
                UI.warning(this, "Harga harus lebih dari 0.");
                return null;
            }
            return harga;
        } catch (NumberFormatException e) {
            UI.warning(this, "Harga harus berupa angka, contoh: 150000");
            return null;
        }
    }

    private boolean validasi() {
        if (txtNama.getText().trim().isEmpty()) {
            UI.warning(this, "Nama paket wajib diisi.");
            return false;
        }
        if (txtNama.getText().trim().length() > 50) {
            UI.warning(this, "Nama paket maksimal 50 karakter.");
            return false;
        }
        if (txtDeskripsi.getText().trim().length() > 255) {
            UI.warning(this, "Deskripsi maksimal 255 karakter.");
            return false;
        }
        return true;
    }

    private void simpan() {
        if (!validasi()) {
            return;
        }
        Double harga = bacaHarga();
        if (harga == null) {
            return;
        }
        String sql = "INSERT INTO paket (nama_paket, durasi_bulan, harga, deskripsi) VALUES (?, ?, ?, ?)";
        jalankanSimpan(sql, harga, null, "Paket berhasil ditambahkan.");
    }

    private void ubah() {
        if (selectedId == null) {
            UI.warning(this, "Pilih paket yang akan diubah pada tabel.");
            return;
        }
        if (!validasi()) {
            return;
        }
        Double harga = bacaHarga();
        if (harga == null) {
            return;
        }
        String sql = "UPDATE paket SET nama_paket = ?, durasi_bulan = ?, harga = ?, deskripsi = ? WHERE id_paket = ?";
        jalankanSimpan(sql, harga, selectedId, "Paket berhasil diperbarui.");
    }

    private void jalankanSimpan(String sql, double harga, String id, String pesan) {
        try (Connection c = Koneksi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, txtNama.getText().trim());
            ps.setInt(2, (Integer) spDurasi.getValue());
            ps.setDouble(3, harga);
            ps.setString(4, txtDeskripsi.getText().trim());
            if (id != null) {
                ps.setInt(5, Integer.parseInt(id));
            }
            ps.executeUpdate();
            UI.info(this, pesan);
            bersihkan();
            refresh();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                UI.error(this, "Nama paket sudah ada. Gunakan nama lain.");
            } else {
                UI.error(this, "Gagal menyimpan paket:\n" + e.getMessage());
            }
        }
    }

    private void hapus() {
        if (selectedId == null) {
            UI.warning(this, "Pilih paket yang akan dihapus pada tabel.");
            return;
        }
        if (!UI.confirm(this, "Hapus paket " + txtNama.getText() + "?")) {
            return;
        }
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement("DELETE FROM paket WHERE id_paket = ?")) {
            ps.setInt(1, Integer.parseInt(selectedId));
            ps.executeUpdate();
            UI.info(this, "Paket berhasil dihapus.");
            bersihkan();
            refresh();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1451) {
                UI.error(this, "Paket tidak dapat dihapus karena sudah digunakan pada transaksi.");
            } else {
                UI.error(this, "Gagal menghapus paket:\n" + e.getMessage());
            }
        }
    }

    private void bersihkan() {
        selectedId = null;
        txtNama.setText("");
        spDurasi.setValue(1);
        txtHarga.setText("");
        txtDeskripsi.setText("");
        table.clearSelection();
    }
}
