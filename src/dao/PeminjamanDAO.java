package dao;

import model.Peminjaman;
import model.RiwayatPinjam;
import java.sql.SQLException;
import java.util.List;

/**
 * KONTRAK akses data transaksi peminjaman (Praktikum 13).
 *
 * Aturan yang berlaku:
 * 1. simpan() bersifat "semua atau tidak sama sekali" (transaksi database).
 *    Jika satu langkah gagal, seluruh langkah dibatalkan (rollback).
 * 2. Kegagalan dilaporkan dengan SQLException, tidak pernah disembunyikan.
 */
public interface PeminjamanDAO {

    /** Kode error buatan aplikasi: akun petugas tidak aktif atau tidak ditemukan. */
    int KODE_AKUN_TIDAK_AKTIF = 90001;

    /** Kode error buatan aplikasi: stok tidak cukup atau barang tidak ditemukan. */
    int KODE_STOK_KURANG = 90002;

    /**
     * Menyimpan header, semua detail, dan mengurangi stok dalam SATU transaksi.
     * Masukan  : transaksi yang sudah lolos aturan Model; username petugas yang login.
     * Keluaran : id_peminjaman yang baru.
     * Gagal    : SQLException kode KODE_STOK_KURANG, KODE_AKUN_TIDAK_AKTIF,
     *            1062 (nomor transaksi kembar), atau error database lain.
     *            Pada setiap kegagalan TIDAK ADA data yang tersimpan.
     */
    int simpan(Peminjaman p, String usernamePetugas) throws SQLException;

    /**
     * Mengambil transaksi terbaru, yang paling baru di atas.
     * Keluaran : list ringkasan; list kosong jika belum ada transaksi.
     */
    List<RiwayatPinjam> terbaru(int batas) throws SQLException;
}