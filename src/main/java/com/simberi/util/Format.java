package com.simberi.util;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class Format {

    public static final Locale INDONESIA = Locale.forLanguageTag("id-ID");
    private static final NumberFormat RUPIAH = NumberFormat.getCurrencyInstance(INDONESIA);
    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    static {
        RUPIAH.setMaximumFractionDigits(0);
        RUPIAH.setMinimumFractionDigits(0);
    }

    public static String rupiah(double nilai) {
        return RUPIAH.format(nilai);
    }

    public static String tanggal(LocalDate tanggal) {
        return tanggal == null ? "-" : tanggal.format(TANGGAL);
    }

    public static String tanggal(java.sql.Date tanggal) {
        return tanggal == null ? "-" : tanggal(tanggal.toLocalDate());
    }

    public static String singkat(double nilai) {
        if (nilai >= 1_000_000) {
            return String.format(INDONESIA, "%.1f jt", nilai / 1_000_000);
        }
        if (nilai >= 1_000) {
            return String.format(INDONESIA, "%.0f rb", nilai / 1_000);
        }
        return String.format(INDONESIA, "%.0f", nilai);
    }

    public static double parseAngka(String teks) {
        String bersih = teks.replace("Rp", "").replace(".", "").replace(" ", "").replace(",", ".").trim();
        return Double.parseDouble(bersih);
    }
}
