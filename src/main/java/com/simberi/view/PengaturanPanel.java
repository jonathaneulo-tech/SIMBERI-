package com.simberi.view;

import com.simberi.config.Koneksi;
import com.simberi.util.Session;
import com.simberi.util.UI;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public class PengaturanPanel extends JPanel implements Refreshable {

    private final MainFrame frame;
    private final JTextField txtNamaGym = UI.textField();
    private final JTextField txtAlamatGym = UI.textField();
    private final JTextField txtTeleponGym = UI.textField();
    private final JTextField txtEmailGym = UI.textField();
    private final JTextField txtNamaAdmin = UI.textField();
    private final JTextField txtUsername = UI.textField();
    private final JPasswordField txtPasswordLama = UI.passwordField();
    private final JPasswordField txtPasswordBaru = UI.passwordField();
    private final JPasswordField txtKonfirmasi = UI.passwordField();

    public PengaturanPanel(MainFrame frame) {
        this.frame = frame;
        UI.setupPage(this);
        add(UI.header("Pengaturan", "Informasi gym, akun admin, dan keamanan"), BorderLayout.NORTH);
        JButton btnGym = UI.button("Simpan Informasi", UI.SUCCESS);
        JButton btnAkun = UI.button("Simpan Akun", UI.SUCCESS);
        JButton btnPassword = UI.button("Ubah Password", UI.ACCENT);
        JButton btnLogout = UI.button("Logout", UI.DANGER);
        JPanel grid = new JPanel(new GridLayout(2, 2, 16, 16));
        grid.setOpaque(false);
        grid.add(section("Informasi Gym", UI.form("Nama Gym", txtNamaGym, "Alamat", txtAlamatGym,
                "Telepon", txtTeleponGym, "Email", txtEmailGym), btnGym));
        grid.add(section("Akun Admin", UI.form("Nama Admin", txtNamaAdmin, "Username", txtUsername), btnAkun));
        grid.add(section("Ubah Password", UI.form("Password Lama", txtPasswordLama, "Password Baru", txtPasswordBaru,
                "Konfirmasi", txtKonfirmasi), btnPassword));
        grid.add(section("Keluar Aplikasi", UI.label("<html>Akhiri sesi admin dan kembali ke halaman login.</html>",
                UI.NORMAL, UI.MUTED), btnLogout));
        add(grid, BorderLayout.CENTER);
        btnGym.addActionListener(e -> simpanGym());
        btnAkun.addActionListener(e -> simpanAkun());
        btnPassword.addActionListener(e -> ubahPassword());
        btnLogout.addActionListener(e -> frame.logout());
    }

    private JPanel section(String judul, JComponent isi, JButton tombol) {
        JPanel card = UI.card();
        card.add(UI.label(judul, UI.SUBTITLE, UI.TEXT), BorderLayout.NORTH);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(isi, BorderLayout.NORTH);
        card.add(wrap, BorderLayout.CENTER);
        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        aksi.setOpaque(false);
        aksi.add(tombol);
        card.add(aksi, BorderLayout.SOUTH);
        return card;
    }

    @Override
    public void refresh() {
        try (Connection c = Koneksi.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM pengaturan_gym WHERE id = 1");
                    ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    txtNamaGym.setText(rs.getString("nama_gym"));
                    txtAlamatGym.setText(rs.getString("alamat"));
                    txtTeleponGym.setText(rs.getString("telepon"));
                    txtEmailGym.setText(rs.getString("email"));
                }
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT nama_admin, username FROM admin WHERE id_admin = ?")) {
                ps.setInt(1, Session.getIdAdmin());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        txtNamaAdmin.setText(rs.getString("nama_admin"));
                        txtUsername.setText(rs.getString("username"));
                    }
                }
            }
        } catch (SQLException e) {
            UI.error(this, "Gagal memuat pengaturan:\n" + e.getMessage());
        }
        txtPasswordLama.setText("");
        txtPasswordBaru.setText("");
        txtKonfirmasi.setText("");
    }

    private void simpanGym() {
        String nama = txtNamaGym.getText().trim();
        String alamat = txtAlamatGym.getText().trim();
        String telepon = txtTeleponGym.getText().trim();
        String email = txtEmailGym.getText().trim();
        if (nama.isEmpty()) {
            UI.warning(this, "Nama gym wajib diisi.");
            return;
        }
        if (!telepon.isEmpty() && !telepon.matches("\\d{6,20}")) {
            UI.warning(this, "Telepon gym harus berupa angka 6 sampai 20 digit.");
            return;
        }
        if (!email.isEmpty() && !email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            UI.warning(this, "Format email tidak valid.");
            return;
        }
        String sql = "INSERT INTO pengaturan_gym (id, nama_gym, alamat, telepon, email) VALUES (1, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE nama_gym = VALUES(nama_gym), alamat = VALUES(alamat), "
                + "telepon = VALUES(telepon), email = VALUES(email)";
        try (Connection c = Koneksi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nama);
            ps.setString(2, alamat);
            ps.setString(3, telepon);
            ps.setString(4, email);
            ps.executeUpdate();
            UI.info(this, "Informasi gym berhasil disimpan.");
        } catch (SQLException e) {
            UI.error(this, "Gagal menyimpan informasi gym:\n" + e.getMessage());
        }
    }

    private void simpanAkun() {
        String nama = txtNamaAdmin.getText().trim();
        String username = txtUsername.getText().trim();
        if (nama.isEmpty() || username.isEmpty()) {
            UI.warning(this, "Nama admin dan username wajib diisi.");
            return;
        }
        if (!username.matches("\\w{4,50}")) {
            UI.warning(this, "Username 4-50 karakter, hanya huruf, angka, dan garis bawah.");
            return;
        }
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "UPDATE admin SET nama_admin = ?, username = ? WHERE id_admin = ?")) {
            ps.setString(1, nama);
            ps.setString(2, username);
            ps.setInt(3, Session.getIdAdmin());
            ps.executeUpdate();
            Session.setNama(nama);
            Session.setUsername(username);
            frame.updateAdminLabel();
            UI.info(this, "Akun admin berhasil diperbarui.");
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                UI.error(this, "Username sudah digunakan admin lain.");
            } else {
                UI.error(this, "Gagal memperbarui akun:\n" + e.getMessage());
            }
        }
    }

    private void ubahPassword() {
        String lama = new String(txtPasswordLama.getPassword());
        String baru = new String(txtPasswordBaru.getPassword());
        String konfirmasi = new String(txtKonfirmasi.getPassword());
        if (lama.isEmpty() || baru.isEmpty() || konfirmasi.isEmpty()) {
            UI.warning(this, "Semua kolom password wajib diisi.");
            return;
        }
        if (baru.length() < 6) {
            UI.warning(this, "Password baru minimal 6 karakter.");
            return;
        }
        if (!baru.equals(konfirmasi)) {
            UI.warning(this, "Konfirmasi password tidak sama dengan password baru.");
            return;
        }
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement("UPDATE admin SET password = SHA2(?, 256) "
                        + "WHERE id_admin = ? AND password = SHA2(?, 256)")) {
            ps.setString(1, baru);
            ps.setInt(2, Session.getIdAdmin());
            ps.setString(3, lama);
            if (ps.executeUpdate() == 0) {
                UI.error(this, "Password lama salah.");
                return;
            }
            txtPasswordLama.setText("");
            txtPasswordBaru.setText("");
            txtKonfirmasi.setText("");
            UI.info(this, "Password berhasil diubah. Gunakan password baru saat login berikutnya.");
        } catch (SQLException e) {
            UI.error(this, "Gagal mengubah password:\n" + e.getMessage());
        }
    }
}
