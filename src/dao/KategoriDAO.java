package dao;

import model.Kategori;
import java.sql.SQLException;
import java.util.List;

/**
 * KONTRAK akses data tabel kategori (Praktikum 12).
 *
 * Interface hanya berisi daftar method yang boleh dipanggil.
 * Isi method ditulis di class yang meng-implements interface ini (KategoriDAOImpl).
 */
public interface KategoriDAO {

    /**
     * Mengambil semua kategori, berurut nama.
     * Keluaran : list kategori; list kosong jika tabel kategori belum berisi data.
     * Gagal    : SQLException (misalnya MySQL mati atau hak akun kurang).
     */
    List<Kategori> semua() throws SQLException;
}