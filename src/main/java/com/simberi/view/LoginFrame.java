package com.simberi.view;

import com.simberi.config.Koneksi;
import com.simberi.util.Session;
import com.simberi.util.UI;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public class LoginFrame extends JFrame {

    private final JTextField txtUsername = UI.textField();
    private final JPasswordField txtPassword = UI.passwordField();

    public LoginFrame() {
        setTitle("Login - SIMBERI");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 500);
        setResizable(false);
        setLocationRelativeTo(null);
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(buildBrand());
        root.add(buildForm());
        setContentPane(root);
    }

    private JPanel buildBrand() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UI.PRIMARY);
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);
        addLeft(box, UI.label("SIMBERI", new Font("Segoe UI", Font.BOLD, 42), Color.WHITE));
        addLeft(box, UI.label("Sistem Informasi Member Gym", UI.SUBTITLE, new Color(191, 219, 254)));
        box.add(Box.createVerticalStrut(16));
        addLeft(box, UI.label("<html><div style='width:250px'>Kelola member, paket, pembayaran, "
                + "masa aktif, dan laporan gym dalam satu aplikasi.</div></html>", UI.NORMAL,
                new Color(203, 213, 225)));
        panel.add(box);
        return panel;
    }

    private JPanel buildForm() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);
        Dimension ukuran = new Dimension(300, 38);
        txtUsername.setPreferredSize(ukuran);
        txtUsername.setMaximumSize(ukuran);
        txtPassword.setPreferredSize(ukuran);
        txtPassword.setMaximumSize(ukuran);
        JButton btnLogin = UI.button("LOGIN", UI.ACCENT);
        btnLogin.setPreferredSize(new Dimension(300, 40));
        btnLogin.setMaximumSize(new Dimension(300, 40));
        addLeft(box, UI.label("Selamat Datang", UI.TITLE, UI.TEXT));
        addLeft(box, UI.label("Silakan login sebagai admin", UI.NORMAL, UI.MUTED));
        box.add(Box.createVerticalStrut(24));
        addLeft(box, UI.label("Username", UI.BOLD, UI.TEXT));
        box.add(Box.createVerticalStrut(6));
        addLeft(box, txtUsername);
        box.add(Box.createVerticalStrut(14));
        addLeft(box, UI.label("Password", UI.BOLD, UI.TEXT));
        box.add(Box.createVerticalStrut(6));
        addLeft(box, txtPassword);
        box.add(Box.createVerticalStrut(22));
        addLeft(box, btnLogin);
        box.add(Box.createVerticalStrut(12));
        addLeft(box, UI.label("Akun default: admin / admin123", UI.NORMAL, UI.MUTED));
        btnLogin.addActionListener(e -> login());
        txtUsername.addActionListener(e -> txtPassword.requestFocusInWindow());
        txtPassword.addActionListener(e -> login());
        panel.add(box);
        return panel;
    }

    private void addLeft(JPanel box, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(component);
    }

    private void login() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());
        if (username.isEmpty() || password.isEmpty()) {
            UI.warning(this, "Username dan password wajib diisi.");
            return;
        }
        String sql = "SELECT id_admin, username, nama_admin FROM admin WHERE username = ? AND password = SHA2(?, 256)";
        try (Connection c = Koneksi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Session.login(rs.getInt("id_admin"), rs.getString("username"), rs.getString("nama_admin"));
                    dispose();
                    MainFrame.open();
                } else {
                    UI.error(this, "Username atau password salah.");
                    txtPassword.setText("");
                    txtPassword.requestFocusInWindow();
                }
            }
        } catch (SQLException e) {
            UI.error(this, "Gagal terhubung ke database.\nPastikan MySQL aktif dan database simberi_db sudah di-import.\n\n"
                    + e.getMessage());
        }
    }
}
