package com.simberi.util;

public class ComboItem {

    private final String id;
    private final String label;
    private final double nilai;

    public ComboItem(String id, String label, double nilai) {
        this.id = id;
        this.label = label;
        this.nilai = nilai;
    }

    public String getId() {
        return id;
    }

    public double getNilai() {
        return nilai;
    }

    @Override
    public String toString() {
        return label;
    }
}
