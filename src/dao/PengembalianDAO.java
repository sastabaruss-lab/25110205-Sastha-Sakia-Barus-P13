package dao;

import model.BarangDipinjam;
import model.RiwayatPinjam;
import java.sql.SQLException;
import java.util.List;

/**
 * KONTRAK akses data transaksi pengembalian (Praktikum 14).
 *
 * Aturan yang berlaku:
 * 1. kembalikan() bersifat "semua atau tidak sama sekali" (transaksi database):
 *    status header berubah DAN stok semua barang bertambah, atau tidak ada yang berubah.
 * 2. Satu transaksi peminjaman hanya dapat dikembalikan SATU kali,
 *    walaupun dua petugas di dua komputer menekan tombol bersamaan.
 * 3. Kegagalan dilaporkan dengan SQLException, tidak pernah disembunyikan.
 */
public interface PengembalianDAO {

    /** Kode error buatan aplikasi: nomor transaksi tidak ditemukan. */
    int KODE_TIDAK_DITEMUKAN = 90003;

    /** Kode error buatan aplikasi: transaksi sudah berstatus DIKEMBALIKAN. */
    int KODE_SUDAH_KEMBALI = 90004;

    /**
     * Mengambil transaksi yang masih berstatus DIPINJAM, yang paling lama di atas.
     * Masukan  : kata kunci nomor transaksi atau nama peminjam; teks kosong = semua.
     * Keluaran : list ringkasan; list kosong jika tidak ada yang cocok.
     */
    List<RiwayatPinjam> masihDipinjam(String kataKunci) throws SQLException;

    /**
     * Mengambil barang-barang di dalam satu transaksi.
     * Keluaran : list barang; list kosong jika nomor tidak ditemukan.
     */
    List<BarangDipinjam> detail(String nomorTransaksi) throws SQLException;

    /**
     * Mencatat pengembalian dalam SATU transaksi database:
     * status menjadi DIKEMBALIKAN, tanggal kembali diisi, stok setiap barang bertambah.
     * Masukan  : nomor transaksi; username petugas yang login.
     * Keluaran : jumlah seluruh unit yang kembali ke stok.
     * Gagal    : SQLException kode PeminjamanDAO.KODE_AKUN_TIDAK_AKTIF (90001),
     *            KODE_TIDAK_DITEMUKAN (90003), KODE_SUDAH_KEMBALI (90004),
     *            atau error database lain. Pada setiap kegagalan TIDAK ADA data yang berubah.
     */
    int kembalikan(String nomorTransaksi, String usernamePetugas) throws SQLException;
}