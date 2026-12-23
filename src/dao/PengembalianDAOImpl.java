package dao;

import koneksi.KoneksiDB;
import model.BarangDipinjam;
import model.RiwayatPinjam;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * IMPLEMENTASI kontrak PengembalianDAO memakai MySQL melalui JDBC (Praktikum 14).
 *
 * Inti praktikum ini ada di method kembalikan():
 *   setAutoCommit(false) -> periksa akun -> tutup header (hanya jika masih DIPINJAM)
 *   -> tambah stok setiap barang -> commit()
 *   Jika ada satu langkah gagal -> rollback(), sehingga tidak ada data setengah jadi.
 */
public final class PengembalianDAOImpl implements PengembalianDAO {

    private static final String SQL_DAFTAR =
            "SELECT p.nomor_transaksi, DATE_FORMAT(p.tanggal_pinjam, '%Y-%m-%d') AS tanggal, "
            + "p.nama_peminjam, u.nama_lengkap AS petugas, p.status, "
            + "COUNT(d.id_detail) AS jumlah_jenis, COALESCE(SUM(d.jumlah), 0) AS total_unit "
            + "FROM peminjaman p "
            + "JOIN pengguna u ON u.id_pengguna = p.id_pengguna "
            + "LEFT JOIN detail_peminjaman d ON d.id_peminjaman = p.id_peminjaman "
            + "WHERE p.status = 'DIPINJAM' "
            + "AND (p.nomor_transaksi LIKE ? ESCAPE '!' OR p.nama_peminjam LIKE ? ESCAPE '!') "
            + "GROUP BY p.id_peminjaman, p.nomor_transaksi, p.tanggal_pinjam, "
            + "p.nama_peminjam, u.nama_lengkap, p.status "
            + "ORDER BY p.tanggal_pinjam, p.id_peminjaman LIMIT 100";

    private static final String SQL_DETAIL =
            "SELECT d.kode_barang, b.nama_barang, d.jumlah "
            + "FROM detail_peminjaman d "
            + "JOIN peminjaman p ON p.id_peminjaman = d.id_peminjaman "
            + "JOIN barang b ON b.kode_barang = d.kode_barang "
            + "WHERE p.nomor_transaksi = ? "
            + "ORDER BY d.kode_barang";

    private static final String SQL_AKUN =
            "SELECT id_pengguna FROM pengguna WHERE username = ? AND aktif = 1";

    /**
     * Status hanya berubah jika transaksi MASIH DIPINJAM.
     * Tanggal kembali memakai tanggal server, dan tidak boleh sebelum tanggal pinjam.
     */
    private static final String SQL_TUTUP_HEADER =
            "UPDATE peminjaman SET status = 'DIKEMBALIKAN', "
            + "tanggal_kembali = GREATEST(CURDATE(), tanggal_pinjam) "
            + "WHERE nomor_transaksi = ? AND status = 'DIPINJAM'";

    private static final String SQL_STATUS =
            "SELECT status FROM peminjaman WHERE nomor_transaksi = ?";

    private static final String SQL_ISI_TRANSAKSI =
            "SELECT d.kode_barang, d.jumlah "
            + "FROM detail_peminjaman d "
            + "JOIN peminjaman p ON p.id_peminjaman = d.id_peminjaman "
            + "WHERE p.nomor_transaksi = ? "
            + "ORDER BY d.kode_barang";

    private static final String SQL_TAMBAH_STOK =
            "UPDATE barang SET jumlah_tersedia = jumlah_tersedia + ? WHERE kode_barang = ?";

    @Override
    public List<RiwayatPinjam> masihDipinjam(String kataKunci) throws SQLException {
        String pola = "%" + amankanLike(kataKunci == null ? "" : kataKunci.trim()) + "%";
        List<RiwayatPinjam> hasil = new ArrayList<RiwayatPinjam>();
        try (Connection con = KoneksiDB.getConnection();
                PreparedStatement ps = con.prepareStatement(SQL_DAFTAR)) {
            ps.setString(1, pola);
            ps.setString(2, pola);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new RiwayatPinjam(
                            rs.getString("nomor_transaksi"),
                            rs.getString("tanggal"),
                            rs.getString("nama_peminjam"),
                            rs.getString("petugas"),
                            rs.getInt("jumlah_jenis"),
                            rs.getInt("total_unit"),
                            rs.getString("status")));
                }
            }
        }
        return hasil;
    }

    @Override
    public List<BarangDipinjam> detail(String nomorTransaksi) throws SQLException {
        List<BarangDipinjam> hasil = new ArrayList<BarangDipinjam>();
        try (Connection con = KoneksiDB.getConnection();
                PreparedStatement ps = con.prepareStatement(SQL_DETAIL)) {
            ps.setString(1, nomorTransaksi);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new BarangDipinjam(
                            rs.getString("kode_barang"),
                            rs.getString("nama_barang"),
                            rs.getInt("jumlah")));
                }
            }
        }
        return hasil;
    }

    @Override
    public int kembalikan(String nomorTransaksi, String usernamePetugas) throws SQLException {
        try (Connection con = KoneksiDB.getConnection()) {
            con.setAutoCommit(false);                          // 1. MULAI TRANSAKSI
            try {
                periksaAkun(con, usernamePetugas);             // 2. akun masih aktif?
                tutupHeader(con, nomorTransaksi);              // 3. DIPINJAM -> DIKEMBALIKAN
                int totalUnit = 0;
                for (BarangDipinjam b : isiTransaksi(con, nomorTransaksi)) {
                    tambahStok(con, b);                        // 4. stok bertambah
                    totalUnit += b.getJumlah();
                }
                con.commit();                                  // 5. SEMUA BERHASIL -> permanen
                return totalUnit;
            } catch (SQLException | RuntimeException e) {
                batalkan(con, e);                              // 6. ADA YANG GAGAL -> batalkan semua
                throw e;
            }
        }
    }

    private void periksaAkun(Connection con, String username) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_AKUN)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Akun petugas " + username
                            + " tidak aktif atau tidak ditemukan.", "45000",
                            PeminjamanDAO.KODE_AKUN_TIDAK_AKTIF);
                }
            }
        }
    }

    private void tutupHeader(Connection con, String nomor) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_TUTUP_HEADER)) {
            ps.setString(1, nomor);
            if (ps.executeUpdate() == 1) {
                return;
            }
        }
        // Tidak ada baris yang berubah: cari tahu penyebabnya untuk pesan yang jelas.
        String status = null;
        try (PreparedStatement ps = con.prepareStatement(SQL_STATUS)) {
            ps.setString(1, nomor);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    status = rs.getString("status");
                }
            }
        }
        if (status == null) {
            throw new SQLException("Transaksi " + nomor + " tidak ditemukan.",
                    "45000", KODE_TIDAK_DITEMUKAN);
        }
        throw new SQLException("Transaksi " + nomor + " sudah berstatus " + status + ".",
                "45000", KODE_SUDAH_KEMBALI);
    }

    /** Membaca barang di dalam transaksi, diurutkan menurut kode (sama seperti peminjaman). */
    private List<BarangDipinjam> isiTransaksi(Connection con, String nomor) throws SQLException {
        List<BarangDipinjam> hasil = new ArrayList<BarangDipinjam>();
        try (PreparedStatement ps = con.prepareStatement(SQL_ISI_TRANSAKSI)) {
            ps.setString(1, nomor);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new BarangDipinjam(rs.getString("kode_barang"), "",
                            rs.getInt("jumlah")));
                }
            }
        }
        return hasil;
    }

    private void tambahStok(Connection con, BarangDipinjam b) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_TAMBAH_STOK)) {
            ps.setInt(1, b.getJumlah());
            ps.setString(2, b.getKodeBarang());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Barang " + b.getKodeBarang()
                        + " tidak ditemukan saat menambah stok.", "45000", KODE_TIDAK_DITEMUKAN);
            }
        }
    }

    /** Membatalkan transaksi. Jika rollback ikut gagal, error-nya dititipkan ke error utama. */
    private void batalkan(Connection con, Exception sebabUtama) {
        try {
            con.rollback();
        } catch (SQLException e) {
            sebabUtama.addSuppressed(e);
        }
    }

    /** Membuat karakter % dan _ dibaca sebagai huruf biasa, bukan pola LIKE. */
    private static String amankanLike(String teks) {
        return teks.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}