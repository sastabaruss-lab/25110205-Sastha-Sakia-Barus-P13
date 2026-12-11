package dao;

import koneksi.KoneksiDB;
import model.Barang;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * IMPLEMENTASI kontrak BarangDAO memakai MySQL melalui JDBC (Praktikum 12).
 *
 * - Semua nilai dari pengguna dikirim lewat parameter ? (PreparedStatement).
 * - Setiap Connection, PreparedStatement, dan ResultSet dibuka di dalam
 *   try-with-resources, sehingga selalu tertutup, baik berhasil maupun gagal.
 * - Tidak ada catch kosong: SQLException diteruskan ke pemanggil (Controller).
 */
public final class BarangDAOImpl implements BarangDAO {

    /** Kolom yang dibaca oleh semua SELECT barang. Dipakai bersama agar petakan() selalu cocok. */
    private static final String SQL_SELECT =
            "SELECT b.kode_barang, b.nama_barang, b.id_kategori, k.nama_kategori, "
            + "b.jumlah_tersedia, b.keterangan "
            + "FROM barang b LEFT JOIN kategori k ON b.id_kategori = k.id_kategori ";

    private static final String SQL_CARI = SQL_SELECT
            + "WHERE b.kode_barang LIKE ? ESCAPE '!' "
            + "OR b.nama_barang LIKE ? ESCAPE '!' "
            + "OR k.nama_kategori LIKE ? ESCAPE '!' "
            + "ORDER BY b.kode_barang";

    private static final String SQL_KODE = SQL_SELECT
            + "WHERE b.kode_barang = ?";

    private static final String SQL_TAMBAH =
            "INSERT INTO barang "
            + "(kode_barang, nama_barang, id_kategori, jumlah_tersedia, keterangan) "
            + "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_UBAH =
            "UPDATE barang SET nama_barang = ?, id_kategori = ?, "
            + "jumlah_tersedia = ?, keterangan = ? "
            + "WHERE kode_barang = ?";

    private static final String SQL_ADA =
            "SELECT 1 FROM barang WHERE kode_barang = ?";

    private static final String SQL_HAPUS =
            "DELETE FROM barang WHERE kode_barang = ?";

    @Override
    public List<Barang> cari(String kataKunci) throws SQLException {
        String pola = "%" + amankanLike(kataKunci == null ? "" : kataKunci.trim()) + "%";
        List<Barang> hasil = new ArrayList<Barang>();
        try (Connection con = KoneksiDB.getConnection();
                PreparedStatement ps = con.prepareStatement(SQL_CARI)) {
            ps.setString(1, pola);
            ps.setString(2, pola);
            ps.setString(3, pola);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(petakan(rs));
                }
            }
        }
        return hasil;
    }

    @Override
    public Barang cariByKode(String kode) throws SQLException {
        try (Connection con = KoneksiDB.getConnection();
                PreparedStatement ps = con.prepareStatement(SQL_KODE)) {
            ps.setString(1, kode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? petakan(rs) : null;
            }
        }
    }

    @Override
    public int tambah(Barang b) throws SQLException {
        try (Connection con = KoneksiDB.getConnection();
                PreparedStatement ps = con.prepareStatement(SQL_TAMBAH)) {
            ps.setString(1, b.getKode());
            ps.setString(2, b.getNama());
            ps.setInt(3, b.getIdKategori());
            ps.setInt(4, b.getJumlahTersedia());
            ps.setString(5, b.getKeterangan());
            return ps.executeUpdate();
        }
    }

    @Override
    public int ubah(Barang b) throws SQLException {
        try (Connection con = KoneksiDB.getConnection()) {
            int baris;
            try (PreparedStatement ps = con.prepareStatement(SQL_UBAH)) {
                ps.setString(1, b.getNama());
                ps.setInt(2, b.getIdKategori());
                ps.setInt(3, b.getJumlahTersedia());
                ps.setString(4, b.getKeterangan());
                ps.setString(5, b.getKode());
                baris = ps.executeUpdate();
            }
            if (baris > 0) {
                return 1;
            }
            // Sebagian pengaturan driver menghitung 0 jika nilai tidak berubah.
            // Karena itu keberadaan barang diperiksa sekali lagi.
            try (PreparedStatement ps = con.prepareStatement(SQL_ADA)) {
                ps.setString(1, b.getKode());
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? 1 : 0;
                }
            }
        }
    }

    @Override
    public int hapus(String kode) throws SQLException {
        try (Connection con = KoneksiDB.getConnection();
                PreparedStatement ps = con.prepareStatement(SQL_HAPUS)) {
            ps.setString(1, kode);
            return ps.executeUpdate();
        }
    }

    /**
     * Memetakan SATU baris ResultSet menjadi SATU objek Barang.
     * Dipakai ulang oleh cari() dan cariByKode(), sehingga nama kolom
     * hanya ditulis di satu tempat.
     */
    private Barang petakan(ResultSet rs) throws SQLException {
        return new Barang(
                rs.getString("kode_barang"),
                rs.getString("nama_barang"),
                rs.getInt("id_kategori"),
                rs.getString("nama_kategori"),
                rs.getInt("jumlah_tersedia"),
                rs.getString("keterangan"));
    }

    /** Membuat karakter % dan _ dibaca sebagai huruf biasa, bukan pola LIKE. */
    static String amankanLike(String teks) {
        return teks.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}