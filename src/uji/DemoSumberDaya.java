package uji;

import koneksi.KoneksiDB;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Membuktikan mengapa Connection WAJIB ditutup (Praktikum 12).
 *
 * Angka "Threads_connected" adalah jumlah koneksi yang sedang terbuka di server MySQL.
 * [A] 10 kali buka-tutup dengan try-with-resources  -> angka tidak naik.
 * [B] 10 kali buka TANPA menutup (sengaja salah)    -> angka naik 10 (koneksi bocor).
 * [C] koneksi bocor ditutup                          -> angka kembali seperti awal.
 *
 * Jalankan: klik kanan file ini > Run File (Shift+F6).
 */
public final class DemoSumberDaya {

    private static final int ULANG = 10;
    private static final String SQL_HITUNG = "SHOW GLOBAL STATUS LIKE 'Threads_connected'";

    private DemoSumberDaya() {
    }

    public static void main(String[] args) {
        System.out.println("=== DEMO SUMBER DAYA JDBC - PRAKTIKUM 12 ===");
        List<Connection> bocor = new ArrayList<Connection>();
        try {
            int awal = hitungKoneksi();
            System.out.println("Koneksi terbuka di server saat mulai : " + awal);

            System.out.println();
            System.out.println("[A] " + ULANG + " kali buka-tutup DENGAN try-with-resources");
            for (int i = 0; i < ULANG; i++) {
                try (Connection con = KoneksiDB.getConnection()) {
                    con.isValid(2);
                }
            }
            tampilkan(awal);

            System.out.println();
            System.out.println("[B] " + ULANG + " kali buka TANPA menutup (kesalahan yang disengaja)");
            for (int i = 0; i < ULANG; i++) {
                Connection con = KoneksiDB.getConnection();
                con.isValid(2);
                bocor.add(con);
            }
            tampilkan(awal);

            System.out.println();
            System.out.println("[C] Menutup " + bocor.size() + " koneksi yang bocor");
            tutupSemua(bocor);
            tampilkan(awal);

            System.out.println();
            System.out.println("KESIMPULAN: koneksi yang tidak ditutup tetap memakai tempat di server.");
            System.out.println("Karena itu setiap DAO membuka koneksi di dalam try (...) { }.");
        } catch (SQLException e) {
            System.out.println("GAGAL: SQLState " + e.getSQLState() + ", kode " + e.getErrorCode()
                    + ": " + e.getMessage());
            System.out.println("Jalankan koneksi/UjiKoneksi.java untuk memeriksa koneksi.");
        } finally {
            tutupSemua(bocor);
        }
    }

    private static void tampilkan(int awal) throws SQLException {
        int sekarang = hitungKoneksi();
        int selisih = sekarang - awal;
        System.out.println("    Koneksi terbuka sekarang       : " + sekarang
                + "   (selisih " + (selisih >= 0 ? "+" : "") + selisih + ")"
                + (selisih >= ULANG ? "   <- BOCOR" : ""));
    }

    /**
     * Menanyakan jumlah koneksi terbuka kepada server.
     * Program menunggu sebentar agar server selesai mencatat koneksi yang baru ditutup.
     */
    private static int hitungKoneksi() throws SQLException {
        try {
            Thread.sleep(700);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        try (Connection con = KoneksiDB.getConnection();
                PreparedStatement ps = con.prepareStatement(SQL_HITUNG);
                ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(2) : -1;
        }
    }

    private static void tutupSemua(List<Connection> daftar) {
        for (Connection con : daftar) {
            try {
                con.close();
            } catch (SQLException e) {
                System.out.println("    (gagal menutup satu koneksi: " + e.getMessage() + ")");
            }
        }
        daftar.clear();
    }
}