package uji;

import dao.BarangDAO;
import dao.BarangDAOImpl;
import dao.KategoriDAOImpl;
import koneksi.KoneksiDB;
import model.Barang;
import model.Kategori;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * DEMO MASALAH (Praktikum 13): menyimpan peminjaman TANPA transaksi database.
 *
 * Skenario: satu peminjaman berisi dua barang.
 *   Barang A stoknya 5 (cukup), barang B stoknya 0 (tidak cukup).
 * Program menyimpan langkah demi langkah dengan autoCommit bawaan (true),
 * sehingga setiap perintah LANGSUNG permanen. Saat barang B gagal,
 * langkah-langkah sebelumnya sudah terlanjur tersimpan: data setengah jadi.
 *
 * Program ini SENGAJA SALAH. Jangan meniru polanya.
 * Jalankan: klik kanan file ini > Run File (Shift+F6).
 */
public final class DemoTanpaTransaksi {

    private DemoTanpaTransaksi() {
    }

    public static void main(String[] args) {
        System.out.println("=== DEMO TANPA TRANSAKSI - PRAKTIKUM 13 ===");
        String akhiran = String.valueOf(System.currentTimeMillis() % 100000000L);
        String nomor = "DM13-" + akhiran;
        String kodeA = "DM13-" + akhiran + "A";
        String kodeB = "DM13-" + akhiran + "B";

        try {
            // Persiapan: dua barang khusus demo.
            List<Kategori> kategori = new KategoriDAOImpl().semua();
            if (kategori.isEmpty()) {
                System.out.println("GAGAL: tabel kategori kosong.");
                return;
            }
            Kategori kat = kategori.get(0);
            BarangDAO barangDao = new BarangDAOImpl();
            barangDao.tambah(new Barang(kodeA, "Barang Demo A", kat.getId(), kat.getNama(), 5, "Demo P13"));
            barangDao.tambah(new Barang(kodeB, "Barang Demo B", kat.getId(), kat.getNama(), 0, "Demo P13"));
            System.out.println("Persiapan  : " + kodeA + " stok 5, " + kodeB + " stok 0");
            System.out.println("Transaksi  : " + nomor + " meminjam 1 " + kodeA + " dan 1 " + kodeB);
            System.out.println();

            try (Connection con = KoneksiDB.getConnection()) {
                // autoCommit TIDAK dimatikan: setiap executeUpdate langsung permanen.
                System.out.println("autoCommit = " + con.getAutoCommit()
                        + "  (setiap perintah langsung permanen)");

                int baris = jalankan(con, "INSERT INTO peminjaman (nomor_transaksi, nama_peminjam, "
                        + "tanggal_pinjam, status, id_pengguna) "
                        + "SELECT ?, 'Peminjam Demo', CURDATE(), 'DIPINJAM', id_pengguna "
                        + "FROM pengguna WHERE username = 'p09_admin'", nomor);
                System.out.println("[1] Simpan header peminjaman      -> " + baris + " baris");

                baris = jalankan(con, "UPDATE barang SET jumlah_tersedia = jumlah_tersedia - 1 "
                        + "WHERE kode_barang = ? AND jumlah_tersedia >= 1", kodeA);
                System.out.println("[2] Kurangi stok " + kodeA + "  -> " + baris + " baris");

                baris = jalankan(con, "INSERT INTO detail_peminjaman (id_peminjaman, kode_barang, jumlah) "
                        + "SELECT id_peminjaman, ?, 1 FROM peminjaman "
                        + "WHERE nomor_transaksi = ?", kodeA, nomor);
                System.out.println("[3] Simpan detail " + kodeA + " -> " + baris + " baris");

                baris = jalankan(con, "UPDATE barang SET jumlah_tersedia = jumlah_tersedia - 1 "
                        + "WHERE kode_barang = ? AND jumlah_tersedia >= 1", kodeB);
                System.out.println("[4] Kurangi stok " + kodeB + "  -> " + baris
                        + " baris  <- STOK TIDAK CUKUP, proses berhenti");
            }

            System.out.println();
            System.out.println("Pemeriksaan setelah proses berhenti:");
            System.out.println("    Header " + nomor + " ada di database? "
                    + (hitung("SELECT COUNT(*) FROM peminjaman WHERE nomor_transaksi = ?", nomor) == 1
                    ? "YA   <- seharusnya TIDAK" : "tidak"));
            System.out.println("    Jumlah detail transaksi ini      : "
                    + hitung("SELECT COUNT(*) FROM detail_peminjaman d JOIN peminjaman p "
                    + "ON p.id_peminjaman = d.id_peminjaman WHERE p.nomor_transaksi = ?", nomor)
                    + "    <- seharusnya 0");
            System.out.println("    Stok " + kodeA + " sekarang      : "
                    + barangDao.cariByKode(kodeA).getJumlahTersedia() + "    <- seharusnya tetap 5");
            System.out.println();
            System.out.println("KESIMPULAN: tanpa transaksi, kegagalan di tengah jalan meninggalkan");
            System.out.println("data setengah jadi. Data demo dibersihkan pada Langkah F4.");
        } catch (SQLException e) {
            System.out.println("GAGAL: SQLState " + e.getSQLState() + ", kode " + e.getErrorCode()
                    + ": " + e.getMessage());
            System.out.println("Jalankan koneksi/UjiKoneksi.java untuk memeriksa koneksi.");
        }
    }

    /** Menjalankan satu perintah; nilai dikirim berurutan ke parameter ?. */
    private static int jalankan(Connection con, String sql, String... nilai) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < nilai.length; i++) {
                ps.setString(i + 1, nilai[i]);
            }
            return ps.executeUpdate();
        }
    }

    private static int hitung(String sql, String nilai) throws SQLException {
        try (Connection con = KoneksiDB.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nilai);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }
}