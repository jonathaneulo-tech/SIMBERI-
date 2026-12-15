package com.simberi.util;

public class Session {

    private static int idAdmin;
    private static String username;
    private static String nama;

    public static void login(int id, String user, String namaAdmin) {
        idAdmin = id;
        username = user;
        nama = namaAdmin;
    }

    public static void logout() {
        idAdmin = 0;
        username = null;
        nama = null;
    }

    public static boolean isLoggedIn() {
        return idAdmin > 0;
    }

    public static int getIdAdmin() {
        return idAdmin;
    }

    public static String getUsername() {
        return username;
    }

    public static void setUsername(String user) {
        username = user;
    }

    public static String getNama() {
        return nama;
    }

    public static void setNama(String namaAdmin) {
        nama = namaAdmin;
    }
}
