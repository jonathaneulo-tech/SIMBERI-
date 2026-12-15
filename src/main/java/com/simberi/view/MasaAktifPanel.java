package com.simberi.view;

import com.simberi.config.Koneksi;
import com.simberi.service.KeanggotaanService;
import com.simberi.service.MasterData;
import com.simberi.util.ComboItem;
import com.simberi.util.Format;
import com.simberi.util.UI;
import java.awt.BorderLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class MasaAktifPanel extends JPanel implements Refreshable {

    private final JComboBox<String> cbFilter = new JComboBox<>(
            new String[]{"Semua", "Aktif", "Menunggu", "Berakhir", "Hampir Habis"});
    private final JTextField txtCari = UI.searchField();
    private final JLabel lblInfo = UI.label(" ", UI.BOLD, UI.WARNING);
    private final DefaultTableModel model = UI.tableModel("No. Transaksi", "ID Member", "Nama Member", "Paket",
            "Tanggal Mulai", "Tanggal Berakhir", "Sisa Hari", "Status");
    private final JTable table = UI.table(model);

    public MasaAktifPanel() {
        UI.setupPage(this);
        UI.styleCombo(cbFilter);
        JButton btnCari = UI.button("Cari", UI.PRIMARY_LIGHT);
        JButton btnPerpanjang = UI.button("Perpanjang Keanggotaan", UI.SUCCESS);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(UI.row(UI.label("Filter", UI.BOLD, UI.TEXT), cbFilter, txtCari, btnCari), BorderLayout.WEST);
        bar.add(UI.row(btnPerpanjang), BorderLayout.EAST);
        JPanel atas = new JPanel(new BorderLayout(0, 12));
        atas.setOpaque(false);
        atas.add(UI.header("Masa Aktif Member", "Pantau periode keanggotaan dan lakukan perpanjangan"),
                BorderLayout.NORTH);
        atas.add(bar, BorderLayout.CENTER);
        atas.add(lblInfo, BorderLayout.SOUTH);
        add(atas, BorderLayout.NORTH);
        add(UI.scroll(table), BorderLayout.CENTER);
        UI.statusColumn(table, "Status");
        cbFilter.addActionListener(e -> refresh());
        btnCari.addActionListener(e -> refresh());
        txtCari.addActionListener(e -> refresh());
        btnPerpanjang.addActionListener(e -> perpanjang());
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        String filter = (String) cbFilter.getSelectedItem();
        String kondisi;
        switch (filter == null ? "Semua" : filter) {
            case "Aktif":
                kondisi = " AND k.status = 'Aktif'";
                break;
            case "Menunggu":
                kondisi = " AND k.status = 'Menunggu'";
                break;
            case "Berakhir":
                kondisi = " AND k.status = 'Berakhir'";
                break;
            case "Hampir Habis":
                kondisi = " AND " + KeanggotaanService.KONDISI_HAMPIR_HABIS;
                break;
            default:
                kondisi = "";
        }
        String kunci = "%" + txtCari.getText().trim() + "%";
        String sql = "SELECT k.no_transaksi, m.id_member, m.nama_lengkap, p.nama_paket, k.tanggal_mulai, "
                + "k.tanggal_berakhir, DATEDIFF(k.tanggal_berakhir, CURDATE()) AS sisa, k.status FROM keanggotaan k "
                + "JOIN member m ON m.id_member = k.id_member "
                + "JOIN transaksi t ON t.no_transaksi = k.no_transaksi JOIN paket p ON p.id_paket = t.id_paket "
                + "WHERE (m.id_member LIKE ? OR m.nama_lengkap LIKE ?)" + kondisi
                + " ORDER BY k.tanggal_berakhir DESC";
        try (Connection c = Koneksi.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, kunci);
                ps.setString(2, kunci);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        model.addRow(new Object[]{
                            rs.getString("no_transaksi"),
                            rs.getString("id_member"),
                            rs.getString("nama_lengkap"),
                            rs.getString("nama_paket"),
                            Format.tanggal(rs.getDate("tanggal_mulai")),
                            Format.tanggal(rs.getDate("tanggal_berakhir")),
                            Math.max(0, rs.getInt("sisa")) + " hari",
                            rs.getString("status")
                        });
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM keanggotaan k WHERE " + KeanggotaanService.KONDISI_HAMPIR_HABIS);
                    ResultSet rs = ps.executeQuery()) {
                int jumlah = rs.next() ? rs.getInt(1) : 0;
                lblInfo.setText(jumlah > 0
                        ? "Perhatian: " + jumlah + " member akan habis masa aktifnya dalam 7 hari ke depan."
                        : "Tidak ada member yang masa aktifnya habis dalam 7 hari ke depan.");
            }
        } catch (SQLException e) {
            UI.error(this, "Gagal memuat data masa aktif:\n" + e.getMessage());
        }
    }

    private void perpanjang() {
        String idMember = UI.selected(table, 1);
        if (idMember == null) {
            UI.warning(this, "Pilih data member pada tabel yang akan diperpanjang.");
            return;
        }
        String nama = UI.selected(table, 2);
        JComboBox<ComboItem> cbPaket = new JComboBox<>();
        JComboBox<String> cbMetode = new JComboBox<>(KeanggotaanService.METODE_PEMBAYARAN);
        UI.styleCombo(cbPaket);
        UI.styleCombo(cbMetode);
        try {
            for (ComboItem item : MasterData.paket()) {
                cbPaket.addItem(item);
            }
        } catch (SQLException e) {
            UI.error(this, "Gagal memuat paket:\n" + e.getMessage());
            return;
        }
        if (cbPaket.getItemCount() == 0) {
            UI.warning(this, "Belum ada paket. Tambahkan paket terlebih dahulu.");
            return;
        }
        JPanel form = UI.form("Member", UI.label(idMember + " - " + nama, UI.NORMAL, UI.TEXT),
                "Paket", cbPaket, "Metode Bayar", cbMetode);
        int pilihan = JOptionPane.showConfirmDialog(this, form, "Perpanjang Keanggotaan",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (pilihan != JOptionPane.OK_OPTION) {
            return;
        }
        ComboItem paket = (ComboItem) cbPaket.getSelectedItem();
        try {
            String no = KeanggotaanService.simpanTransaksi(idMember, Integer.parseInt(paket.getId()),
                    LocalDate.now(), (String) cbMetode.getSelectedItem(), "Lunas");
            UI.info(this, "Perpanjangan berhasil.\nNo. Transaksi: " + no
                    + "\nPeriode baru dimulai setelah masa aktif sebelumnya berakhir.");
            refresh();
        } catch (SQLException e) {
            UI.error(this, "Gagal memperpanjang keanggotaan:\n" + e.getMessage());
        }
    }
}
