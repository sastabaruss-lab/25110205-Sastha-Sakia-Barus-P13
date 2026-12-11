package dao;

import model.Barang;
import java.sql.SQLException;
import java.util.List;

/**
 * KONTRAK akses data tabel barang (Praktikum 12).
 *
 * Interface ini hanya berisi "janji": nama method, masukan, keluaran, dan kondisi gagal.
 * Isinya ditulis oleh class yang meng-implements interface ini:
 * - BarangDAOImpl   : memakai MySQL melalui JDBC (dipakai aplikasi)
 * - BarangDAOMemori : menyimpan data di memori (dipakai uji kontrak tanpa database)
 *
 * Aturan yang berlaku untuk SEMUA method:
 * 1. Kegagalan database dilaporkan dengan SQLException, tidak pernah disembunyikan.
 * 2. "Tidak ditemukan" BUKAN kegagalan: dijawab dengan null, list kosong, atau angka 0.
 */
public interface BarangDAO {

    /**
     * Mencari barang berdasarkan kode, nama, atau nama kategori.
     * Masukan  : kata kunci; teks kosong berarti semua barang.
     * Keluaran : list berurut kode barang; list kosong jika tidak ada yang cocok (bukan null).
     */
    List<Barang> cari(String kataKunci) throws SQLException;

    /**
     * Mengambil satu barang berdasarkan kode.
     * Keluaran : objek Barang, atau null jika kode tidak ada di database.
     */
    Barang cariByKode(String kode) throws SQLException;

    /**
     * Menambah satu barang.
     * Keluaran : 1 jika tersimpan.
     * Gagal    : SQLException kode 1062 (kode sudah dipakai), 1452 (kategori tidak ada),
     *            4025 atau 3819 (melanggar CHECK, misalnya jumlah negatif).
     */
    int tambah(Barang b) throws SQLException;

    /**
     * Mengubah nama, kategori, jumlah, dan keterangan barang dengan kode b.getKode().
     * Keluaran : 1 jika barang ada (walaupun nilainya sama), 0 jika barang sudah tidak ada.
     */
    int ubah(Barang b) throws SQLException;

    /**
     * Menghapus barang berdasarkan kode.
     * Keluaran : 1 jika terhapus, 0 jika barang sudah tidak ada.
     * Gagal    : SQLException kode 1451 (barang pernah dipinjam).
     */
    int hapus(String kode) throws SQLException;
}