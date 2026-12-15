package com.simberi.view;

import com.simberi.service.KeanggotaanService;
import com.simberi.util.Format;
import com.simberi.util.Session;
import com.simberi.util.UI;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

public class MainFrame extends JFrame {

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel content = new JPanel(cardLayout);
    private final JPanel menuPanel = new JPanel();
    private final Map<String, JPanel> pages = new LinkedHashMap<>();
    private final Map<String, JButton> menus = new LinkedHashMap<>();
    private final JLabel lblJudul = UI.label("", UI.SUBTITLE, UI.TEXT);
    private final JLabel lblAdmin = UI.label("", UI.NORMAL, UI.MUTED);

    public static void open() {
        if (!Session.isLoggedIn()) {
            new LoginFrame().setVisible(true);
            return;
        }
        new MainFrame().setVisible(true);
    }

    private MainFrame() {
        setTitle("SIMBERI - Sistem Informasi Member Gym atau Fitness");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 760);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
        JPanel root = new JPanel(new BorderLayout());
        root.add(buildSidebar(), BorderLayout.WEST);
        JPanel kanan = new JPanel(new BorderLayout());
        kanan.add(buildNavbar(), BorderLayout.NORTH);
        content.setBackground(UI.BG);
        kanan.add(content, BorderLayout.CENTER);
        root.add(kanan, BorderLayout.CENTER);
        setContentPane(root);
        addPage("Dashboard", new DashboardPanel());
        addPage("Member", new MemberPanel());
        addPage("Paket Gym", new PaketPanel());
        addPage("Pembayaran", new PembayaranPanel());
        addPage("Masa Aktif", new MasaAktifPanel());
        addPage("Laporan", new LaporanPanel());
        addPage("Pengaturan", new PengaturanPanel(this));
        updateAdminLabel();
        showPage("Dashboard");
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(UI.PRIMARY);
        side.setPreferredSize(new Dimension(230, 0));
        JPanel brand = new JPanel();
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(24, 22, 24, 22));
        brand.add(UI.label("SIMBERI", new Font("Segoe UI", Font.BOLD, 26), Color.WHITE));
        brand.add(UI.label("Gym & Fitness Admin", UI.NORMAL, new Color(148, 163, 184)));
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setOpaque(false);
        menuPanel.setBorder(new EmptyBorder(0, 12, 0, 12));
        JButton btnLogout = UI.button("Logout", UI.DANGER);
        btnLogout.addActionListener(e -> logout());
        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setOpaque(false);
        bawah.setBorder(new EmptyBorder(12, 12, 20, 12));
        bawah.add(btnLogout);
        side.add(brand, BorderLayout.NORTH);
        side.add(menuPanel, BorderLayout.CENTER);
        side.add(bawah, BorderLayout.SOUTH);
        return side;
    }

    private JPanel buildNavbar() {
        JPanel nav = new JPanel(new BorderLayout());
        nav.setBackground(Color.WHITE);
        nav.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, UI.BORDER), new EmptyBorder(14, 24, 14, 24)));
        nav.add(lblJudul, BorderLayout.WEST);
        nav.add(lblAdmin, BorderLayout.EAST);
        return nav;
    }

    private void addPage(String nama, JPanel page) {
        pages.put(nama, page);
        content.add(page, nama);
        JButton menu = UI.button(nama, UI.PRIMARY);
        menu.setHorizontalAlignment(SwingConstants.LEFT);
        menu.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        menu.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.addActionListener(e -> showPage(nama));
        menus.put(nama, menu);
        menuPanel.add(menu);
        menuPanel.add(Box.createVerticalStrut(6));
    }

    public void showPage(String nama) {
        try {
            KeanggotaanService.refreshStatus();
        } catch (SQLException e) {
            UI.error(this, "Gagal memperbarui status keanggotaan:\n" + e.getMessage());
        }
        cardLayout.show(content, nama);
        lblJudul.setText(nama);
        menus.forEach((key, button) -> button.setBackground(key.equals(nama) ? UI.ACCENT : UI.PRIMARY));
        JPanel page = pages.get(nama);
        if (page instanceof Refreshable) {
            ((Refreshable) page).refresh();
        }
    }

    public void updateAdminLabel() {
        String tanggal = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Format.INDONESIA));
        lblAdmin.setText(Session.getNama() + "  |  " + tanggal);
    }

    public void logout() {
        if (!UI.confirm(this, "Yakin ingin logout?")) {
            return;
        }
        Session.logout();
        dispose();
        new LoginFrame().setVisible(true);
    }
}
