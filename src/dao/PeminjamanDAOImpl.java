package dao;

import koneksi.KoneksiDB;
import model.DetailPinjam;
import model.Peminjaman;
import model.RiwayatPinjam;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * IMPLEMENTASI kontrak PeminjamanDAO memakai MySQL melalui JDBC (Praktikum 13).
 *
 * Inti praktikum ini ada di method simpan():
 *   setAutoCommit(false) -> header -> (kurangi stok + detail) x N -> commit()
 *   Jika ada satu langkah gagal -> rollback(), sehingga tidak ada data setengah jadi.
 */
public final class PeminjamanDAOImpl implements PeminjamanDAO {

    /** Header disimpan hanya jika akun petugas ada DAN masih aktif. */
    private static final String SQL_HEADER =
            "INSERT INTO peminjaman (nomor_transaksi, nama_peminjam, tanggal_pinjam, "
            + "tanggal_kembali, status, id_pengguna) "
            + "SELECT ?, ?, ?, NULL, 'DIPINJAM', id_pengguna FROM pengguna "
            + "WHERE username = ? AND aktif = 1";

    private static final String SQL_ID =
            "SELECT id_peminjaman FROM peminjaman WHERE nomor_transaksi = ?";

    /** Stok hanya dikurangi jika masih cukup. Jika tidak cukup, tidak ada baris yang berubah. */
    private static final String SQL_KURANGI_STOK =
            "UPDATE barang SET jumlah_tersedia = jumlah_tersedia - ? "
            + "WHERE kode_barang = ? AND jumlah_tersedia >= ?";

    private static final String SQL_STOK =
            "SELECT jumlah_tersedia FROM barang WHERE kode_barang = ?";

    private static final String SQL_DETAIL =
            "INSERT INTO detail_peminjaman (id_peminjaman, kode_barang, jumlah) "
            + "VALUES (?, ?, ?)";

    private static final String SQL_TERBARU =
            "SELECT p.nomor_transaksi, DATE_FORMAT(p.tanggal_pinjam, '%Y-%m-%d') AS tanggal, "
            + "p.nama_peminjam, u.nama_lengkap AS petugas, p.status, "
            + "COUNT(d.id_detail) AS jumlah_jenis, COALESCE(SUM(d.jumlah), 0) AS total_unit "
            + "FROM peminjaman p "
            + "JOIN pengguna u ON u.id_pengguna = p.id_pengguna "
            + "LEFT JOIN detail_peminjaman d ON d.id_peminjaman = p.id_peminjaman "
            + "GROUP BY p.id_peminjaman, p.nomor_transaksi, p.tanggal_pinjam, "
            + "p.nama_peminjam, u.nama_lengkap, p.status "
            + "ORDER BY p.id_peminjaman DESC LIMIT ?";

    @Override
    public int simpan(Peminjaman p, String usernamePetugas) throws SQLException {
        try (Connection con = KoneksiDB.getConnection()) {
            con.setAutoCommit(false);                      // 1. MULAI TRANSAKSI
            try {
                int id = simpanHeader(con, p, usernamePetugas);  // 2. header
                for (DetailPinjam d : urutkanMenurutKode(p.getDetail())) {
                    kurangiStok(con, d);                   // 3. stok
                    simpanDetail(con, id, d);              // 4. detail
                }
                con.commit();                              // 5. SEMUA BERHASIL -> permanen
                return id;
            } catch (SQLException | RuntimeException e) {
                batalkan(con, e);                          // 6. ADA YANG GAGAL -> batalkan semua
                throw e;
            }
        }
    }

    private int simpanHeader(Connection con, Peminjaman p, String username)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_HEADER)) {
            ps.setString(1, p.getNomor());
            ps.setString(2, p.getNamaPeminjam());
            ps.setString(3, p.getTanggalPinjam().toString());   // format yyyy-MM-dd
            ps.setString(4, username);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Akun petugas " + username
                        + " tidak aktif atau tidak ditemukan.", "45000", KODE_AKUN_TIDAK_AKTIF);
            }
        }
        try (PreparedStatement ps = con.prepareStatement(SQL_ID)) {
            ps.setString(1, p.getNomor());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Nomor transaksi baru tidak dapat dibaca kembali.");
                }
                return rs.getInt("id_peminjaman");
            }
        }
    }

    private void kurangiStok(Connection con, DetailPinjam d) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_KURANGI_STOK)) {
            ps.setInt(1, d.getJumlah());
            ps.setString(2, d.getKodeBarang());
            ps.setInt(3, d.getJumlah());
            if (ps.executeUpdate() == 1) {
                return;
            }
        }
        // Tidak ada baris yang berubah: cari tahu sisa stok untuk pesan yang jelas.
        Integer sisa = null;
        try (PreparedStatement ps = con.prepareStatement(SQL_STOK)) {
            ps.setString(1, d.getKodeBarang());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    sisa = rs.getInt("jumlah_tersedia");
                }
            }
        }
        String pesan = sisa == null
                ? "Barang " + d.getKodeBarang() + " tidak ditemukan (mungkin sudah dihapus)."
                : "Stok " + d.getKodeBarang() + " tidak cukup: tersisa " + sisa
                        + ", diminta " + d.getJumlah() + ".";
        throw new SQLException(pesan, "45000", KODE_STOK_KURANG);
    }

    private void simpanDetail(Connection con, int idPeminjaman, DetailPinjam d)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_DETAIL)) {
            ps.setInt(1, idPeminjaman);
            ps.setString(2, d.getKodeBarang());
            ps.setInt(3, d.getJumlah());
            ps.executeUpdate();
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

    /**
     * Mengurutkan detail menurut kode barang.
     * Dua klien yang meminjam barang yang sama akan mengunci baris barang
     * dengan urutan yang sama, sehingga mengurangi risiko saling menunggu (deadlock).
     */
    private List<DetailPinjam> urutkanMenurutKode(List<DetailPinjam> detail) {
        List<DetailPinjam> urut = new ArrayList<DetailPinjam>(detail);
        urut.sort((a, b) -> a.getKodeBarang().compareToIgnoreCase(b.getKodeBarang()));
        return urut;
    }

    @Override
    public List<RiwayatPinjam> terbaru(int batas) throws SQLException {
        List<RiwayatPinjam> hasil = new ArrayList<RiwayatPinjam>();
        try (Connection con = KoneksiDB.getConnection();
                PreparedStatement ps = con.prepareStatement(SQL_TERBARU)) {
            ps.setInt(1, Math.max(1, batas));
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
}