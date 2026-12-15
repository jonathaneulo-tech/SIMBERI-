package com.simberi.view;

import com.simberi.config.Koneksi;
import com.simberi.util.UI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Window;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

public class MemberDialog extends JDialog {

    private final String idMember;
    private boolean saved;
    private final JTextField txtId = UI.textField();
    private final JTextField txtNama = UI.textField();
    private final JComboBox<String> cbJenisKelamin = new JComboBox<>(new String[]{"Laki-laki", "Perempuan"});
    private final JSpinner spTanggalLahir = UI.dateSpinner(LocalDate.now().minusYears(20));
    private final JTextField txtTelepon = UI.textField();
    private final JTextArea txtAlamat = new JTextArea(3, 20);
    private final JSpinner spTanggalDaftar = UI.dateSpinner(LocalDate.now());

    public MemberDialog(Window owner, String idMember) {
        super(owner, idMember == null ? "Tambah Member" : "Edit Member", ModalityType.APPLICATION_MODAL);
        this.idMember = idMember;
        UI.styleCombo(cbJenisKelamin);
        txtId.setEditable(false);
        txtId.setBackground(UI.BG);
        txtAlamat.setFont(UI.NORMAL);
        txtAlamat.setLineWrap(true);
        txtAlamat.setWrapStyleWord(true);
        JScrollPane scrollAlamat = new JScrollPane(txtAlamat);
        scrollAlamat.setBorder(new LineBorder(UI.BORDER));
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Color.WHITE);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));
        root.add(UI.label(getTitle(), UI.TITLE, UI.TEXT), BorderLayout.NORTH);
        root.add(UI.form("ID Member", txtId, "Nama Lengkap", txtNama, "Jenis Kelamin", cbJenisKelamin,
                "Tanggal Lahir", spTanggalLahir, "No. Telepon", txtTelepon, "Alamat", scrollAlamat,
                "Tanggal Daftar", spTanggalDaftar), BorderLayout.CENTER);
        JButton btnSimpan = UI.button("Simpan", UI.SUCCESS);
        JButton btnBatal = UI.button("Batal", UI.MUTED);
        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        aksi.setOpaque(false);
        aksi.add(btnBatal);
        aksi.add(btnSimpan);
        root.add(aksi, BorderLayout.SOUTH);
        setContentPane(root);
        btnSimpan.addActionListener(e -> simpan());
        btnBatal.addActionListener(e -> dispose());
        if (idMember == null) {
            txtId.setText(generateId());
        } else {
            load();
        }
        setSize(500, 520);
        setLocationRelativeTo(owner);
    }

    public boolean isSaved() {
        return saved;
    }

    private String generateId() {
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT MAX(id_member) FROM member WHERE id_member LIKE 'MBR%'");
                ResultSet rs = ps.executeQuery()) {
            int urut = 1;
            if (rs.next() && rs.getString(1) != null) {
                urut = Integer.parseInt(rs.getString(1).substring(3)) + 1;
            }
            return String.format("MBR%04d", urut);
        } catch (SQLException | NumberFormatException e) {
            UI.error(this, "Gagal membuat ID member:\n" + e.getMessage());
            return "";
        }
    }

    private void load() {
        try (Connection c = Koneksi.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT * FROM member WHERE id_member = ?")) {
            ps.setString(1, idMember);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    txtId.setText(rs.getString("id_member"));
                    txtNama.setText(rs.getString("nama_lengkap"));
                    cbJenisKelamin.setSelectedItem(rs.getString("jenis_kelamin"));
                    UI.setDate(spTanggalLahir, rs.getDate("tanggal_lahir").toLocalDate());
                    txtTelepon.setText(rs.getString("no_telepon"));
                    txtAlamat.setText(rs.getString("alamat"));
                    UI.setDate(spTanggalDaftar, rs.getDate("tanggal_daftar").toLocalDate());
                }
            }
        } catch (SQLException e) {
            UI.error(this, "Gagal memuat data member:\n" + e.getMessage());
        }
    }

    private void simpan() {
        String id = txtId.getText().trim();
        String nama = txtNama.getText().trim();
        String telepon = txtTelepon.getText().trim();
        String alamat = txtAlamat.getText().trim();
        LocalDate lahir = UI.getDate(spTanggalLahir);
        LocalDate daftar = UI.getDate(spTanggalDaftar);
        if (id.isEmpty() || nama.isEmpty() || telepon.isEmpty() || alamat.isEmpty()) {
            UI.warning(this, "Semua data wajib diisi.");
            return;
        }
        if (nama.length() > 100 || alamat.length() > 255) {
            UI.warning(this, "Nama maksimal 100 karakter dan alamat maksimal 255 karakter.");
            return;
        }
        if (!nama.matches("[a-zA-Z .,']+")) {
            UI.warning(this, "Nama hanya boleh berisi huruf, spasi, titik, koma, dan apostrof.");
            return;
        }
        if (!telepon.matches("\\d{10,15}")) {
            UI.warning(this, "Nomor telepon harus berupa angka 10 sampai 15 digit.");
            return;
        }
        if (!lahir.isBefore(LocalDate.now())) {
            UI.warning(this, "Tanggal lahir harus sebelum hari ini.");
            return;
        }
        if (daftar.isAfter(LocalDate.now())) {
            UI.warning(this, "Tanggal daftar tidak boleh melebihi hari ini.");
            return;
        }
        String sql = idMember == null
                ? "INSERT INTO member (nama_lengkap, jenis_kelamin, tanggal_lahir, no_telepon, alamat, tanggal_daftar, "
                + "id_member) VALUES (?, ?, ?, ?, ?, ?, ?)"
                : "UPDATE member SET nama_lengkap = ?, jenis_kelamin = ?, tanggal_lahir = ?, no_telepon = ?, "
                + "alamat = ?, tanggal_daftar = ? WHERE id_member = ?";
        try (Connection c = Koneksi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nama);
            ps.setString(2, (String) cbJenisKelamin.getSelectedItem());
            ps.setDate(3, Date.valueOf(lahir));
            ps.setString(4, telepon);
            ps.setString(5, alamat);
            ps.setDate(6, Date.valueOf(daftar));
            ps.setString(7, id);
            ps.executeUpdate();
            saved = true;
            UI.info(this, idMember == null ? "Member baru berhasil ditambahkan." : "Data member berhasil diperbarui.");
            dispose();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                UI.error(this, "ID member sudah digunakan. Tutup form lalu coba lagi.");
            } else {
                UI.error(this, "Gagal menyimpan data member:\n" + e.getMessage());
            }
        }
    }
}
