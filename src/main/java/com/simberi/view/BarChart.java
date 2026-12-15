package com.simberi.view;

import com.simberi.util.Format;
import com.simberi.util.UI;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

public class BarChart extends JPanel {

    private String[] labels = new String[0];
    private double[] values = new double[0];

    public BarChart() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(400, 260));
    }

    public void setData(String[] labels, double[] values) {
        this.labels = labels;
        this.values = values;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (values.length == 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int lebar = getWidth();
        int tinggi = getHeight();
        int kiri = 16;
        int atas = 28;
        int bawah = 34;
        double max = 1;
        for (double v : values) {
            max = Math.max(max, v);
        }
        int slot = (lebar - kiri * 2) / values.length;
        int lebarBatang = Math.max(12, slot / 2);
        g2.setColor(UI.BORDER);
        g2.drawLine(kiri, tinggi - bawah, lebar - kiri, tinggi - bawah);
        Font kecil = new Font("Segoe UI", Font.PLAIN, 11);
        g2.setFont(kecil);
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < values.length; i++) {
            int tinggiBatang = (int) ((tinggi - bawah - atas) * values[i] / max);
            int x = kiri + i * slot + (slot - lebarBatang) / 2;
            int y = tinggi - bawah - tinggiBatang;
            g2.setColor(i == values.length - 1 ? UI.ACCENT : UI.PRIMARY_LIGHT);
            g2.fillRoundRect(x, y, lebarBatang, Math.max(tinggiBatang, 2), 8, 8);
            String nilai = Format.singkat(values[i]);
            g2.setColor(UI.TEXT);
            g2.drawString(nilai, x + (lebarBatang - fm.stringWidth(nilai)) / 2, y - 6);
            g2.setColor(UI.MUTED);
            g2.drawString(labels[i], x + (lebarBatang - fm.stringWidth(labels[i])) / 2, tinggi - bawah + 18);
        }
    }
}
